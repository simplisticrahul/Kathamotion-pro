package com.kathamotion.nativeapp.engine

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Surface
import com.kathamotion.nativeapp.model.KathaProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import kotlin.math.ceil

object NativeMp4Exporter {

    data class ExportResult(
        val success: Boolean,
        val fileName: String,
        val locationLabel: String,
        val message: String
    )

    suspend fun exportMp4(
        context: Context,
        project: KathaProject,
        width: Int,
        height: Int,
        fps: Int,
        audioUri: Uri? = null,
        isCancelled: () -> Boolean,
        onProgress: (Float, String) -> Unit
    ): ExportResult = withContext(Dispatchers.Default) {
        val safeW = (width / 2) * 2
        val safeH = (height / 2) * 2
        val safeFps = fps.coerceIn(15, 60)
        val totalSec = project.totalDurationSec
        val totalFrames = ceil(totalSec * safeFps).toInt().coerceAtLeast(1)
        val maxDurationUs = (totalSec * 1_000_000L).toLong()

        val tempFile = File(context.cacheDir, "katha_native_${System.currentTimeMillis()}.mp4")
        var encoder: MediaCodec? = null
        var inputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var audioExtractor: MediaExtractor? = null
        var muxerStarted = false
        var videoTrackIndex = -1
        var audioTrackIndex = -1
        var audioMuxed = false

        try {
            // Optional compatible audio track (M4A/AAC/MP4)
            var audioFormat: MediaFormat? = null
            if (audioUri != null) {
                runCatching {
                    val ext = MediaExtractor()
                    ext.setDataSource(context, audioUri, null)
                    for (i in 0 until ext.trackCount) {
                        val fmt = ext.getTrackFormat(i)
                        val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                        if (mime.startsWith("audio/mp4a") || mime == "audio/aac") {
                            ext.selectTrack(i)
                            audioExtractor = ext
                            audioFormat = fmt
                            break
                        }
                    }
                    if (audioFormat == null) {
                        ext.release()
                    }
                }
            }

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, safeW, safeH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, if (safeW >= 1920 || safeH >= 1920) 8_000_000 else 5_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, safeFps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()
            var writtenVideoFrames = 0L

            fun drainEncoder(endOfStream: Boolean) {
                val enc = encoder ?: return
                val mx = muxer ?: return
                if (endOfStream) {
                    enc.signalEndOfInputStream()
                }
                while (true) {
                    val outIndex = enc.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            videoTrackIndex = mx.addTrack(enc.outputFormat)
                            if (audioFormat != null) {
                                runCatching {
                                    audioTrackIndex = mx.addTrack(audioFormat!!)
                                    audioMuxed = true
                                }
                            }
                            mx.start()
                            muxerStarted = true
                        }
                        outIndex >= 0 -> {
                            val encodedData = enc.getOutputBuffer(outIndex)
                            if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                    encodedData.position(bufferInfo.offset)
                                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                    bufferInfo.presentationTimeUs = (writtenVideoFrames * 1_000_000L) / safeFps
                                    mx.writeSampleData(videoTrackIndex, encodedData, bufferInfo)
                                    writtenVideoFrames++
                                }
                            }
                            enc.releaseOutputBuffer(outIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            for (frameIdx in 0 until totalFrames) {
                if (isCancelled()) {
                    return@withContext ExportResult(false, "", "", "Export cancelled.")
                }
                val timeSec = frameIdx.toFloat() / safeFps.toFloat()
                val canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    inputSurface.lockHardwareCanvas()
                } else {
                    inputSurface.lockCanvas(null)
                }
                try {
                    KathaCanvasRenderer.renderFrame(canvas, safeW, safeH, project, timeSec)
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(false)

                if (frameIdx % 4 == 0 || frameIdx == totalFrames - 1) {
                    val pct = ((frameIdx + 1).toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f)
                    onProgress(pct, "Encoding frame ${frameIdx + 1}/$totalFrames")
                }
            }

            drainEncoder(true)

            // Mux optional AAC/M4A audio samples up to video duration
            if (muxerStarted && audioMuxed && audioTrackIndex >= 0 && audioExtractor != null) {
                onProgress(0.98f, "Muxing native audio track...")
                val ext = audioExtractor!!
                val mx = muxer!!
                val audioBuf = ByteBuffer.allocate(256 * 1024)
                val audioInfo = MediaCodec.BufferInfo()
                while (true) {
                    val sampleSize = ext.readSampleData(audioBuf, 0)
                    if (sampleSize < 0) break
                    val pts = ext.sampleTime
                    if (pts > maxDurationUs) break
                    audioInfo.offset = 0
                    audioInfo.size = sampleSize
                    audioInfo.presentationTimeUs = pts
                    audioInfo.flags = ext.sampleFlags
                    mx.writeSampleData(audioTrackIndex, audioBuf, audioInfo)
                    ext.advance()
                }
            }

            val safeTitle = project.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(28).ifBlank { "KathaMotion" }
            val finalName = "${safeTitle}_${safeW}x${safeH}_${safeFps}fps.mp4"
            val location = saveToDownloads(context, tempFile, finalName)

            val audioNote = when {
                audioUri == null -> ""
                audioMuxed -> " (with synced AAC audio)"
                else -> " (video only — use M4A/AAC audio for muxing)"
            }
            ExportResult(
                success = true,
                fileName = finalName,
                locationLabel = location,
                message = "Saved $finalName to $location$audioNote"
            )
        } catch (e: Exception) {
            ExportResult(false, "", "", "Export error: ${e.message ?: "Unknown error"}")
        } finally {
            runCatching { audioExtractor?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { inputSurface?.release() }
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { tempFile.delete() }
        }
    }

    private fun saveToDownloads(context: Context, source: File, fileName: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/KathaMotion")
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create MediaStore entry")
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(source).use { it.copyTo(out) }
            }
            return "Downloads/KathaMotion"
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "KathaMotion")
            dir.mkdirs()
            val outFile = File(dir, fileName)
            source.copyTo(outFile, overwrite = true)
            return "Downloads/KathaMotion"
        }
    }
}
