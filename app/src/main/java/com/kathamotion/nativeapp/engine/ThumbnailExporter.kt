package com.kathamotion.nativeapp.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.kathamotion.nativeapp.model.KathaProject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

data class ThumbnailConfig(
    val headline: String = "THE MIDNIGHT SECRET!",
    val badgeText: String = "EPISODE 1",
    val style: String = "bold_left", // bold_left | center_impact | comic_split | mystery_dark
    val accentColor: Int = Color.parseColor("#FACC15"),
    val badgeColor: Int = Color.parseColor("#DC2626"),
    val showArrow: Boolean = true
)

/**
 * Native 1280x720 YouTube Thumbnail Studio renderer & PNG exporter.
 */
object ThumbnailExporter {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    fun renderThumbnail(
        canvas: Canvas,
        width: Int,
        height: Int,
        project: KathaProject,
        timeSec: Float,
        config: ThumbnailConfig
    ) {
        // 1. Render live scene frame underneath
        KathaCanvasRenderer.renderFrame(canvas, width, height, project, timeSec)

        val wf = width.toFloat()
        val hf = height.toFloat()

        // 2. Contrast gradient scrim for YouTube readability
        fillPaint.shader = when (config.style) {
            "bold_left" -> LinearGradient(
                0f, 0f, wf * 0.72f, 0f,
                intArrayOf(Color.argb(220, 8, 10, 16), Color.argb(110, 8, 10, 16), Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
            )
            "mystery_dark" -> LinearGradient(
                0f, hf * 0.25f, 0f, hf,
                intArrayOf(Color.TRANSPARENT, Color.argb(230, 5, 7, 12)),
                null, Shader.TileMode.CLAMP
            )
            else -> LinearGradient(
                0f, 0f, 0f, hf,
                intArrayOf(Color.argb(120, 8, 10, 16), Color.argb(55, 8, 10, 16), Color.argb(215, 8, 10, 16)),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, wf, hf, fillPaint)
        fillPaint.shader = null

        // Comic Split diagonal accent border
        if (config.style == "comic_split") {
            strokePaint.color = config.accentColor
            strokePaint.strokeWidth = (min(width, height) * 0.022f).coerceAtLeast(6f)
            canvas.drawRect(10f, 10f, wf - 10f, hf - 10f, strokePaint)
        }

        // 3. Top Badge Pill
        if (config.badgeText.isNotBlank()) {
            val bSize = (min(width, height) * 0.055f).coerceIn(14f, 44f)
            textPaint.textSize = bSize
            textPaint.textAlign = Paint.Align.LEFT
            val bw = textPaint.measureText(config.badgeText.uppercase()) + bSize * 1.4f
            val bh = bSize * 1.65f
            val bx = if (config.style == "center_impact") (wf - bw) * 0.5f else wf * 0.05f
            val by = hf * 0.07f
            val rect = RectF(bx, by, bx + bw, by + bh)

            fillPaint.color = config.badgeColor
            canvas.drawRoundRect(rect, 12f, 12f, fillPaint)
            strokePaint.color = Color.WHITE
            strokePaint.strokeWidth = 3f
            canvas.drawRoundRect(rect, 12f, 12f, strokePaint)

            textPaint.color = Color.WHITE
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(config.badgeText.uppercase(), rect.centerX(), rect.centerY() + bSize * 0.35f, textPaint)
        }

        // 4. Big Impact Headline (auto-wrapped up to 3 lines with thick black stroke)
        if (config.headline.isNotBlank()) {
            val hSize = (min(width, height) * 0.135f).coerceIn(26f, 108f)
            textPaint.textSize = hSize
            val maxW = if (config.style == "bold_left") wf * 0.62f else wf * 0.88f
            val words = config.headline.uppercase().split(" ")
            val lines = ArrayList<String>()
            var cur = ""
            for (w in words) {
                val test = if (cur.isEmpty()) w else "$cur $w"
                if (textPaint.measureText(test) <= maxW) cur = test
                else {
                    if (cur.isNotEmpty()) lines.add(cur)
                    cur = w
                }
            }
            if (cur.isNotEmpty()) lines.add(cur)
            val displayLines = lines.take(3)

            val align = if (config.style == "bold_left") Paint.Align.LEFT else Paint.Align.CENTER
            textPaint.textAlign = align
            strokePaint.textAlign = align
            strokePaint.textSize = hSize
            strokePaint.typeface = textPaint.typeface
            strokePaint.color = Color.parseColor("#0B0D12")
            strokePaint.strokeWidth = (hSize * 0.16f).coerceAtLeast(6f)

            val x = if (config.style == "bold_left") wf * 0.05f else wf * 0.5f
            val lineH = hSize * 1.12f
            var y = when (config.style) {
                "bold_left" -> hf * 0.44f
                "mystery_dark" -> hf - (displayLines.size * lineH) + hSize * 0.55f
                else -> hf * 0.56f
            }

            displayLines.forEachIndexed { i, line ->
                canvas.drawText(line, x + 4f, y + 4f, strokePaint)
                textPaint.color = if (i == displayLines.lastIndex) config.accentColor else Color.WHITE
                canvas.drawText(line, x, y, textPaint)
                y += lineH
            }
        }

        // 5. Optional Red YouTube Callout Arrow
        if (config.showArrow) {
            val ax1 = wf * 0.58f
            val ay1 = hf * 0.34f
            val ax2 = wf * 0.74f
            val ay2 = hf * 0.46f
            strokePaint.color = Color.parseColor("#0B0D12")
            strokePaint.strokeWidth = (min(width, height) * 0.032f).coerceAtLeast(10f)
            canvas.drawLine(ax1, ay1, ax2, ay2, strokePaint)
            strokePaint.color = Color.parseColor("#EF4444")
            strokePaint.strokeWidth = (min(width, height) * 0.022f).coerceAtLeast(7f)
            canvas.drawLine(ax1, ay1, ax2, ay2, strokePaint)

            val head = Path().apply {
                moveTo(ax2 + 10f, ay2 + 8f)
                lineTo(ax2 - 28f, ay2 - 2f)
                lineTo(ax2 - 12f, ay2 - 26f)
                close()
            }
            fillPaint.color = Color.parseColor("#EF4444")
            canvas.drawPath(head, fillPaint)
            strokePaint.color = Color.parseColor("#0B0D12")
            strokePaint.strokeWidth = 3f
            canvas.drawPath(head, strokePaint)
        }
    }

    fun saveThumbnailPng(
        context: Context,
        project: KathaProject,
        timeSec: Float,
        config: ThumbnailConfig
    ): String {
        val w = 1280
        val h = 720
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(bmp)
            renderThumbnail(canvas, w, h, project, timeSec, config)

            val safeTitle = project.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "KathaMotion" }
            val fileName = "${safeTitle}_Thumbnail_1280x720.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/KathaMotion")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Could not create MediaStore entry")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "KathaMotion")
                dir.mkdirs()
                FileOutputStream(File(dir, fileName)).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }
            "Saved $fileName to Downloads/KathaMotion"
        } catch (e: Exception) {
            "Thumbnail save error: ${e.message ?: "Unknown"}"
        } finally {
            bmp.recycle()
        }
    }
}
