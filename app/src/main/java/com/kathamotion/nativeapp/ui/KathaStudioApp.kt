package com.kathamotion.nativeapp.ui

import android.content.ContentValues
import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kathamotion.nativeapp.engine.KathaCanvasRenderer
import com.kathamotion.nativeapp.engine.NativeMp4Exporter
import com.kathamotion.nativeapp.engine.NativeTtsManager
import com.kathamotion.nativeapp.model.CastMember
import com.kathamotion.nativeapp.model.CinemaLooks
import com.kathamotion.nativeapp.model.ComicSfxDef
import com.kathamotion.nativeapp.model.StoryInsertDef
import com.kathamotion.nativeapp.model.DemoStory
import com.kathamotion.nativeapp.model.KathaJsonParser
import com.kathamotion.nativeapp.model.KathaJsonSerializer
import com.kathamotion.nativeapp.model.KathaProject
import com.kathamotion.nativeapp.model.ShotDef
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun KathaStudioApp(
    initialJson: String,
    onSaveJsonPref: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var jsonText by remember { mutableStateOf(initialJson) }
    var project by remember {
        mutableStateOf(
            KathaJsonParser.parse(initialJson).getOrElse {
                KathaJsonParser.parse(DemoStory.defaultJson).getThrowOrDefault()
            }
        )
    }
    var parseError by remember { mutableStateOf<String?>(null) }

    var activeTab by remember { mutableIntStateOf(0) }
    var showJsonBrain by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentTimeSec by remember { mutableFloatStateOf(0f) }
    var ttsEnabled by remember { mutableStateOf(true) }
    var aspectVertical by remember { mutableStateOf(project.aspect == "9:16") }
    var selectedShotIdx by remember { mutableIntStateOf(0) }

    var audioUri by remember { mutableStateOf<Uri?>(null) }
    var audioLabel by remember { mutableStateOf("None (TTS / Silent)") }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var exportStatus by remember { mutableStateOf("Ready for native hardware H.264 export") }
    var exportRes1080 by remember { mutableStateOf(false) }
    var exportFps by remember { mutableIntStateOf(30) }
    val cancelFlag = remember { AtomicBoolean(false) }

    val tts = remember { NativeTtsManager(context) }

    fun updateProject(newProj: KathaProject) {
        project = newProj
        val serialized = KathaJsonSerializer.toJson(newProj)
        jsonText = serialized
        onSaveJsonPref(serialized)
        if (selectedShotIdx >= newProj.shots.size) {
            selectedShotIdx = (newProj.shots.size - 1).coerceAtLeast(0)
        }
    }

    fun jumpToShot(index: Int) {
        if (project.shots.isEmpty()) return
        val idx = index.coerceIn(0, project.shots.lastIndex)
        selectedShotIdx = idx
        var start = 0f
        for (i in 0 until idx) start += project.shots[i].duration
        currentTimeSec = start
        mediaPlayer?.let { mp ->
            runCatching { mp.seekTo((start * 1000f).toInt()) }
        }
    }

    val jsonFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                KathaJsonParser.parse(raw).onSuccess { parsed ->
                    project = parsed
                    jsonText = raw
                    parseError = null
                    aspectVertical = parsed.aspect == "9:16"
                    currentTimeSec = 0f
                    selectedShotIdx = 0
                    onSaveJsonPref(raw)
                    Toast.makeText(context, "Loaded ${parsed.title} (${parsed.shots.size} shots)", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    parseError = err.message
                }
            }.onFailure { err ->
                parseError = "File read error: ${err.message}"
            }
        }
    }

    val audioFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            audioUri = uri
            audioLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected Audio"
            runCatching {
                mediaPlayer?.release()
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(context, uri)
                    prepare()
                }
            }.onFailure {
                mediaPlayer = null
            }
            Toast.makeText(context, "Audio attached: $audioLabel", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.shutdown()
            runCatching { mediaPlayer?.release() }
        }
    }

    // 60 FPS native playback loop
    var lastSpokenShotId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(isPlaying, project) {
        if (!isPlaying) {
            tts.stop()
            runCatching { if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause() }
            return@LaunchedEffect
        }
        runCatching {
            mediaPlayer?.let { mp ->
                mp.seekTo((currentTimeSec * 1000f).toInt())
                mp.start()
            }
        }
        var lastNs = System.nanoTime()
        while (isPlaying) {
            val now = System.nanoTime()
            val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNs = now
            currentTimeSec += dt
            val total = project.totalDurationSec
            if (currentTimeSec >= total) {
                currentTimeSec = 0f
                isPlaying = false
                lastSpokenShotId = null
                runCatching { mediaPlayer?.pause(); mediaPlayer?.seekTo(0) }
                break
            }
            val shotIdx = KathaCanvasRenderer.findShotIndexAtTime(project, currentTimeSec)
            selectedShotIdx = shotIdx
            val shot = project.shots.getOrNull(shotIdx)
            if (shot != null && shot.id != lastSpokenShotId) {
                lastSpokenShotId = shot.id
                if (ttsEnabled && audioUri == null && shot.ttsText.isNotBlank()) {
                    val speakerActor = project.actors.values.firstOrNull {
                        it.name.equals(shot.speaker, ignoreCase = true) || it.id.equals(shot.speaker, ignoreCase = true)
                    }
                    tts.speak(
                        shot.ttsText,
                        pitch = speakerActor?.voicePitch ?: 1.0f,
                        rate = speakerActor?.voiceRate ?: 1.0f
                    )
                }
            }
            delay(16L)
        }
    }

    Scaffold(
        containerColor = Color(0xFF0B0D12),
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF111622)) {
                NavigationBarItem(
                    selected = !showJsonBrain && activeTab == 0,
                    onClick = { showJsonBrain = false; activeTab = 0 },
                    icon = { Icon(Icons.Default.AutoFixHigh, null) },
                    label = { Text("Studio") }
                )
                NavigationBarItem(
                    selected = !showJsonBrain && activeTab == 1,
                    onClick = { showJsonBrain = false; activeTab = 1 },
                    icon = { Icon(Icons.Default.Movie, null) },
                    label = { Text("Shots") }
                )
                NavigationBarItem(
                    selected = !showJsonBrain && activeTab == 2,
                    onClick = { showJsonBrain = false; activeTab = 2 },
                    icon = { Icon(Icons.Default.People, null) },
                    label = { Text("Cast") }
                )
                NavigationBarItem(
                    selected = !showJsonBrain && activeTab == 3,
                    onClick = { showJsonBrain = false; activeTab = 3 },
                    icon = { Icon(Icons.Default.AutoAwesome, null) },
                    label = { Text("FX") }
                )
                NavigationBarItem(
                    selected = !showJsonBrain && activeTab == 4,
                    onClick = { showJsonBrain = false; activeTab = 4 },
                    icon = { Icon(Icons.Default.Download, null) },
                    label = { Text("Export") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Native Full Studio • ${project.shots.size} shots • ${"%.1f".format(project.totalDurationSec)}s",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = showJsonBrain,
                        onClick = { showJsonBrain = !showJsonBrain },
                        label = { Text("JSON", fontSize = 11.sp) }
                    )
                    Spacer(Modifier.width(4.dp))
                    FilterChip(
                        selected = !aspectVertical,
                        onClick = {
                            aspectVertical = false
                            updateProject(project.copy(aspect = "16:9"))
                        },
                        label = { Text("16:9", fontSize = 11.sp) }
                    )
                    Spacer(Modifier.width(4.dp))
                    FilterChip(
                        selected = aspectVertical,
                        onClick = {
                            aspectVertical = true
                            updateProject(project.copy(aspect = "9:16"))
                        },
                        label = { Text("9:16", fontSize = 11.sp) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Native 60 FPS Preview Stage
            PreviewStageCard(
                project = project,
                timeSec = currentTimeSec,
                aspectVertical = aspectVertical,
                isPlaying = isPlaying,
                ttsEnabled = ttsEnabled,
                onTogglePlay = { isPlaying = !isPlaying },
                onPrevShot = { jumpToShot(selectedShotIdx - 1) },
                onNextShot = { jumpToShot(selectedShotIdx + 1) },
                onToggleTts = { ttsEnabled = !ttsEnabled },
                onSeek = { t ->
                    currentTimeSec = t
                    selectedShotIdx = KathaCanvasRenderer.findShotIndexAtTime(project, t)
                }
            )

            Spacer(Modifier.height(8.dp))

            // Tab Body
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (showJsonBrain) {
                    JsonBrainTab(
                        jsonText = jsonText,
                        parseError = parseError,
                        onJsonChange = { jsonText = it },
                        onImportFile = { jsonFilePicker.launch(arrayOf("application/json", "text/*")) },
                        onSaveJsonFile = {
                            val saved = saveJsonToDownloads(context, project.title, jsonText)
                            Toast.makeText(context, saved, Toast.LENGTH_SHORT).show()
                        },
                        onApply = {
                            KathaJsonParser.parse(jsonText).onSuccess { parsed ->
                                project = parsed
                                parseError = null
                                aspectVertical = parsed.aspect == "9:16"
                                currentTimeSec = 0f
                                selectedShotIdx = 0
                                onSaveJsonPref(jsonText)
                                showJsonBrain = false
                                Toast.makeText(context, "Applied ${parsed.shots.size} shots", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                parseError = err.message
                            }
                        },
                        onLoadDemo = {
                            jsonText = DemoStory.defaultJson
                            KathaJsonParser.parse(DemoStory.defaultJson).onSuccess { parsed ->
                                project = parsed
                                parseError = null
                                currentTimeSec = 0f
                                selectedShotIdx = 0
                                onSaveJsonPref(DemoStory.defaultJson)
                            }
                        }
                    )
                } else when (activeTab) {
                    0 -> Phase3StudioTab(
                        project = project,
                        currentTimeSec = currentTimeSec,
                        aspectVertical = aspectVertical,
                        onApplyProject = { newProj ->
                            updateProject(newProj)
                            currentTimeSec = 0f
                            selectedShotIdx = 0
                        },
                        onOpenJsonBrain = { showJsonBrain = true },
                        onJumpToShots = { activeTab = 1 },
                        onJumpToExport = { activeTab = 4 }
                    )
                    1 -> ShotsEditorTab(
                        project = project,
                        selectedShotIdx = selectedShotIdx,
                        onSelectShot = { jumpToShot(it) },
                        onUpdateProject = { updateProject(it) }
                    )
                    2 -> CastEditorTab(
                        project = project,
                        selectedShotIdx = selectedShotIdx,
                        onUpdateProject = { updateProject(it) }
                    )
                    3 -> Phase2FxAndInsertsTab(
                        project = project,
                        selectedShotIdx = selectedShotIdx,
                        onUpdateProject = { updateProject(it) }
                    )
                    4 -> NativeExportTab(
                        aspectVertical = aspectVertical,
                        exportRes1080 = exportRes1080,
                        exportFps = exportFps,
                        audioLabel = audioLabel,
                        hasAudio = audioUri != null,
                        isExporting = isExporting,
                        exportProgress = exportProgress,
                        exportStatus = exportStatus,
                        onToggleRes = { exportRes1080 = it },
                        onChangeFps = { exportFps = it },
                        onPickAudio = { audioFilePicker.launch(arrayOf("audio/*")) },
                        onClearAudio = {
                            audioUri = null
                            audioLabel = "None (TTS / Silent)"
                            runCatching { mediaPlayer?.release() }
                            mediaPlayer = null
                        },
                        onStartExport = {
                            isPlaying = false
                            isExporting = true
                            exportProgress = 0f
                            exportStatus = "Initializing hardware H.264 encoder..."
                            cancelFlag.set(false)
                            val w = if (aspectVertical) (if (exportRes1080) 1080 else 720) else (if (exportRes1080) 1920 else 1280)
                            val h = if (aspectVertical) (if (exportRes1080) 1920 else 1280) else (if (exportRes1080) 1080 else 720)
                            scope.launch {
                                val res = NativeMp4Exporter.exportMp4(
                                    context = context,
                                    project = project,
                                    width = w,
                                    height = h,
                                    fps = exportFps,
                                    audioUri = audioUri,
                                    isCancelled = { cancelFlag.get() },
                                    onProgress = { pct, msg ->
                                        exportProgress = pct
                                        exportStatus = msg
                                    }
                                )
                                isExporting = false
                                exportProgress = if (res.success) 1f else 0f
                                exportStatus = res.message
                                Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                            }
                        },
                        onCancelExport = {
                            cancelFlag.set(true)
                            exportStatus = "Cancelling export..."
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewStageCard(
    project: KathaProject,
    timeSec: Float,
    aspectVertical: Boolean,
    isPlaying: Boolean,
    ttsEnabled: Boolean,
    onTogglePlay: () -> Unit,
    onPrevShot: () -> Unit,
    onNextShot: () -> Unit,
    onToggleTts: () -> Unit,
    onSeek: (Float) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111622)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (aspectVertical) 235.dp else 195.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .aspectRatio(if (aspectVertical) 9f / 16f else 16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                ) {
                    KathaCanvasRenderer.renderFrame(
                        canvas = drawContext.canvas.nativeCanvas,
                        width = size.width.toInt().coerceAtLeast(1),
                        height = size.height.toInt().coerceAtLeast(1),
                        project = project,
                        timeSec = timeSec
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevShot, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.SkipPrevious, null, tint = Color.White)
                }
                IconButton(onClick = onTogglePlay, modifier = Modifier.size(38.dp)) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        null,
                        tint = Color(0xFFF59E0B)
                    )
                }
                IconButton(onClick = onNextShot, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.SkipNext, null, tint = Color.White)
                }
                Slider(
                    value = timeSec.coerceIn(0f, project.totalDurationSec),
                    onValueChange = onSeek,
                    valueRange = 0f..project.totalDurationSec,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${"%.1f".format(timeSec)}s",
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(onClick = onToggleTts, modifier = Modifier.size(34.dp)) {
                    Icon(
                        if (ttsEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        null,
                        tint = if (ttsEnabled) Color(0xFF38BDF8) else Color(0xFF64748B)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShotsEditorTab(
    project: KathaProject,
    selectedShotIdx: Int,
    onSelectShot: (Int) -> Unit,
    onUpdateProject: (KathaProject) -> Unit
) {
    val shot = project.shots.getOrNull(selectedShotIdx)
    val scroll = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize().verticalScroll(scroll)) {
        // Horizontal Shot Strip + Add/Dup/Del
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Timeline Shots", color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row {
                IconButton(
                    onClick = {
                        val base = shot ?: ShotDef(
                            id = "shot_${project.shots.size + 1}",
                            scene = project.scenes.keys.firstOrNull() ?: "default",
                            palette = project.palettes.keys.firstOrNull() ?: "default"
                        )
                        val added = base.copy(id = "shot_${project.shots.size + 1}")
                        onUpdateProject(project.copy(shots = project.shots + added))
                        onSelectShot(project.shots.size)
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Default.Add, "Add Shot", tint = Color(0xFF38BDF8))
                }
                if (shot != null) {
                    IconButton(
                        onClick = {
                            val dup = shot.copy(id = "${shot.id}_copy")
                            val list = project.shots.toMutableList()
                            list.add(selectedShotIdx + 1, dup)
                            onUpdateProject(project.copy(shots = list))
                            onSelectShot(selectedShotIdx + 1)
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, "Duplicate Shot", tint = Color(0xFFCBD5E1))
                    }
                    if (project.shots.size > 1) {
                        IconButton(
                            onClick = {
                                val list = project.shots.toMutableList()
                                list.removeAt(selectedShotIdx)
                                onUpdateProject(project.copy(shots = list))
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.Delete, "Delete Shot", tint = Color(0xFFEF4444))
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            project.shots.forEachIndexed { idx, s ->
                val selected = idx == selectedShotIdx
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) Color(0xFF1E293B) else Color(0xFF111622)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .width(126.dp)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) Color(0xFFF59E0B) else Color(0xFF1E293B),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectShot(idx) }
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            "#${idx + 1} ${s.camera.shotType}",
                            color = Color(0xFFF59E0B),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text("${"%.1f".format(s.duration)}s • ${s.transitionIn}", color = Color(0xFF94A3B8), fontSize = 10.sp)
                        Text(
                            s.caption.ifBlank { s.id },
                            color = Color.White,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (shot != null) {
            fun patchShot(transform: (ShotDef) -> ShotDef) {
                val list = project.shots.toMutableList()
                list[selectedShotIdx] = transform(shot)
                onUpdateProject(project.copy(shots = list))
            }

            Spacer(Modifier.height(10.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111622)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Shot #${selectedShotIdx + 1} Settings", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    // Duration slider
                    Text("Duration: ${"%.1f".format(shot.duration)}s", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    Slider(
                        value = shot.duration,
                        onValueChange = { d -> patchShot { it.copy(duration = (Math.round(d * 10f) / 10f).coerceIn(1f, 20f)) } },
                        valueRange = 1f..20f
                    )

                    // Camera Shot Type chips
                    Text("Camera Framing", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    val shotTypes = listOf("establishing", "wide", "two_shot", "medium", "close_up", "extreme_close_up", "ots", "dutch")
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        shotTypes.forEach { st ->
                            FilterChip(
                                selected = shot.camera.shotType == st,
                                onClick = { patchShot { it.copy(camera = it.camera.copy(shotType = st)) } },
                                label = { Text(st, fontSize = 11.sp) }
                            )
                        }
                    }

                    // Camera Feel chips
                    Text("Camera Feel", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    val feels = listOf("steady", "handheld", "impact_shake", "heartbeat_zoom", "whip_zoom")
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        feels.forEach { cf ->
                            FilterChip(
                                selected = shot.camera.camFeel == cf,
                                onClick = { patchShot { it.copy(camera = it.camera.copy(camFeel = cf)) } },
                                label = { Text(cf, fontSize = 11.sp) }
                            )
                        }
                    }

                    // Transition In chips
                    Text("Transition In", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    val transitions = listOf("cut", "dissolve", "fade_black", "flash_white", "whip_left", "whip_right", "wipe_left", "iris_wipe")
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        transitions.forEach { tr ->
                            FilterChip(
                                selected = shot.transitionIn == tr,
                                onClick = { patchShot { it.copy(transitionIn = tr) } },
                                label = { Text(tr, fontSize = 11.sp) }
                            )
                        }
                    }

                    // Color Grade chips
                    Text("Color Grade", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    val grades = listOf("warm_storybook", "midnight_thriller", "golden_hour", "flashback_sepia", "noir")
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        grades.forEach { gr ->
                            FilterChip(
                                selected = shot.grade == gr,
                                onClick = { patchShot { it.copy(grade = gr) } },
                                label = { Text(gr, fontSize = 11.sp) }
                            )
                        }
                    }

                    // Atmosphere FX multi-toggle
                    Text("Atmosphere FX", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    val fxOptions = listOf("dust_motes", "fireflies", "sunbeams", "snow", "petals", "lightning", "speed_lines")
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        fxOptions.forEach { fx ->
                            val active = fx in shot.fx
                            FilterChip(
                                selected = active,
                                onClick = {
                                    val next = if (active) shot.fx - fx else shot.fx + fx
                                    patchShot { it.copy(fx = next) }
                                },
                                label = { Text(fx, fontSize = 11.sp) }
                            )
                        }
                    }

                    // Speaker, Caption, TTS
                    OutlinedTextField(
                        value = shot.speaker,
                        onValueChange = { v -> patchShot { it.copy(speaker = v) } },
                        label = { Text("Speaker") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = shot.caption,
                        onValueChange = { v -> patchShot { it.copy(caption = v) } },
                        label = { Text("Subtitle Caption") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = shot.ttsText,
                        onValueChange = { v -> patchShot { it.copy(ttsText = v) } },
                        label = { Text("TTS Spoken Line") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CastEditorTab(
    project: KathaProject,
    selectedShotIdx: Int,
    onUpdateProject: (KathaProject) -> Unit
) {
    val shot = project.shots.getOrNull(selectedShotIdx)
    val scroll = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize().verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (shot == null) {
            Text("No shot selected.", color = Color(0xFF94A3B8))
            return
        }

        fun patchCast(castIdx: Int, transform: (CastMember) -> CastMember) {
            val newCast = shot.cast.toMutableList()
            newCast[castIdx] = transform(newCast[castIdx])
            val newShots = project.shots.toMutableList()
            newShots[selectedShotIdx] = shot.copy(cast = newCast)
            onUpdateProject(project.copy(shots = newShots))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Cast in Shot #${selectedShotIdx + 1}", color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            if (project.actors.isNotEmpty()) {
                OutlinedButton(onClick = {
                    val firstActorId = project.actors.keys.first()
                    val newMember = CastMember(actor = firstActorId, x = 0.5f, x1 = 0.5f, y = 0.84f, y1 = 0.84f)
                    val newShots = project.shots.toMutableList()
                    newShots[selectedShotIdx] = shot.copy(cast = shot.cast + newMember)
                    onUpdateProject(project.copy(shots = newShots))
                }) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Actor", fontSize = 12.sp)
                }
            }
        }

        val motions = project.motions.keys.toList()
        val expressions = project.expressions.keys.toList()
        val vfxList = listOf("", "excl", "quest", "shock", "anger", "sparkle", "hearts", "lightbulb", "sweat_drop", "zzz")

        shot.cast.forEachIndexed { idx, member ->
            val actorName = project.actors[member.actor]?.name ?: member.actor
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111622)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(actorName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Talking", color = Color(0xFF94A3B8), fontSize = 11.sp)
                            Spacer(Modifier.width(4.dp))
                            Switch(
                                checked = member.talking,
                                onCheckedChange = { t -> patchCast(idx) { it.copy(talking = t) } }
                            )
                            IconButton(onClick = {
                                val newCast = shot.cast.toMutableList()
                                newCast.removeAt(idx)
                                val newShots = project.shots.toMutableList()
                                newShots[selectedShotIdx] = shot.copy(cast = newCast)
                                onUpdateProject(project.copy(shots = newShots))
                            }) {
                                Icon(Icons.Default.Delete, null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Position X
                    Text("Position X: ${"%.2f".format(member.x)} -> ${"%.2f".format(member.x1)}", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                    Slider(
                        value = member.x,
                        onValueChange = { nx -> patchCast(idx) { it.copy(x = nx, x1 = nx) } },
                        valueRange = 0.08f..0.92f
                    )

                    // Facing toggle
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = member.facing > 0,
                            onClick = { patchCast(idx) { it.copy(facing = 1) } },
                            label = { Text("Face Right", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = member.facing < 0,
                            onClick = { patchCast(idx) { it.copy(facing = -1) } },
                            label = { Text("Face Left", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = member.posture == "sit",
                            onClick = { patchCast(idx) { it.copy(posture = if (it.posture == "sit") "stand" else "sit") } },
                            label = { Text(if (member.posture == "sit") "Seated" else "Standing", fontSize = 11.sp) }
                        )
                    }

                    // Motion chips
                    Text("Motion", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        motions.forEach { m ->
                            FilterChip(
                                selected = member.motion == m,
                                onClick = { patchCast(idx) { it.copy(motion = m) } },
                                label = { Text(m, fontSize = 11.sp) }
                            )
                        }
                    }

                    // Expression chips
                    Text("Expression", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        expressions.forEach { e ->
                            FilterChip(
                                selected = member.expression == e,
                                onClick = { patchCast(idx) { it.copy(expression = e) } },
                                label = { Text(e, fontSize = 11.sp) }
                            )
                        }
                    }

                    // VFX chips
                    Text("Character VFX", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        vfxList.forEach { v ->
                            FilterChip(
                                selected = member.vfx == v,
                                onClick = { patchCast(idx) { it.copy(vfx = v) } },
                                label = { Text(v.ifBlank { "none" }, fontSize = 11.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = member.bubbleText,
                        onValueChange = { txt ->
                            patchCast(idx) { it.copy(bubbleText = txt, bubble = if (txt.isNotBlank() && it.bubble.isBlank()) "speech" else it.bubble) }
                        },
                        label = { Text("Speech Bubble Text") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun JsonBrainTab(
    jsonText: String,
    parseError: String?,
    onJsonChange: (String) -> Unit,
    onImportFile: () -> Unit,
    onSaveJsonFile: () -> Unit,
    onApply: () -> Unit,
    onLoadDemo: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onApply,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color(0xFF0B0D12))
            ) {
                Text("Apply JSON", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            OutlinedButton(onClick = onImportFile) {
                Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import .json", fontSize = 12.sp)
            }
            OutlinedButton(onClick = onSaveJsonFile) {
                Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save .json", fontSize = 12.sp)
            }
            OutlinedButton(onClick = onLoadDemo) {
                Text("Demo", fontSize = 12.sp)
            }
        }

        if (parseError != null) {
            Text(
                text = "JSON Error: $parseError",
                color = Color(0xFFF87171),
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2B1216), RoundedCornerShape(8.dp))
                    .padding(8.dp)
            )
        }

        OutlinedTextField(
            value = jsonText,
            onValueChange = onJsonChange,
            modifier = Modifier.fillMaxWidth().weight(1f),
            textStyle = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFE2E8F0),
                fontSize = 11.sp
            ),
            label = { Text("KathaMotion JSON Brain (2-Way Synced)") }
        )
    }
}

@Composable
private fun NativeExportTab(
    aspectVertical: Boolean,
    exportRes1080: Boolean,
    exportFps: Int,
    audioLabel: String,
    hasAudio: Boolean,
    isExporting: Boolean,
    exportProgress: Float,
    exportStatus: String,
    onToggleRes: (Boolean) -> Unit,
    onChangeFps: (Int) -> Unit,
    onPickAudio: () -> Unit,
    onClearAudio: () -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111622)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Native Hardware H.264 MP4 Exporter",
                    color = Color(0xFFF59E0B),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    "Renders frame-by-frame directly on Android's hardware MediaCodec encoder with locked FPS and saves straight to Downloads/KathaMotion.",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                )

                Text("Resolution (${if (aspectVertical) "9:16 Vertical" else "16:9 Widescreen"})", color = Color.White, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !exportRes1080,
                        onClick = { onToggleRes(false) },
                        label = { Text(if (aspectVertical) "720×1280 (Fast)" else "1280×720 (Fast)") }
                    )
                    FilterChip(
                        selected = exportRes1080,
                        onClick = { onToggleRes(true) },
                        label = { Text(if (aspectVertical) "1080×1920 (Full HD)" else "1920×1080 (Full HD)") }
                    )
                }

                Text("Frame Rate", color = Color.White, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = exportFps == 24, onClick = { onChangeFps(24) }, label = { Text("24 FPS (Cinema)") })
                    FilterChip(selected = exportFps == 30, onClick = { onChangeFps(30) }, label = { Text("30 FPS (Smooth)") })
                }

                Text("Narration / BGM Audio Track (Optional M4A/AAC)", color = Color.White, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPickAudio, enabled = !isExporting) {
                        Icon(Icons.Default.AudioFile, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pick Audio", fontSize = 12.sp)
                    }
                    if (hasAudio) {
                        OutlinedButton(onClick = onClearAudio, enabled = !isExporting) {
                            Text("Remove", fontSize = 12.sp, color = Color(0xFFF87171))
                        }
                    }
                }
                Text("Attached: $audioLabel", color = Color(0xFF38BDF8), fontSize = 11.sp)

                if (isExporting) {
                    LinearProgressIndicator(
                        progress = { exportProgress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFFF59E0B)
                    )
                }
                Text(exportStatus, color = Color(0xFFE2E8F0), fontSize = 12.sp)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onStartExport,
                        enabled = !isExporting,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color(0xFF0B0D12)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Download, null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isExporting) "Exporting..." else "Export Native MP4", fontWeight = FontWeight.Bold)
                    }
                    if (isExporting) {
                        OutlinedButton(onClick = onCancelExport) {
                            Text("Cancel", color = Color(0xFFF87171))
                        }
                    }
                }
            }
        }
    }
}

private fun saveJsonToDownloads(context: Context, title: String, content: String): String {
    val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(28).ifBlank { "KathaMotion" } + ".json"
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/KathaMotion")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("MediaStore insert failed")
            context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
            "Saved $safeName to Downloads/KathaMotion"
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "KathaMotion")
            dir.mkdirs()
            File(dir, safeName).writeText(content)
            "Saved $safeName to Downloads/KathaMotion"
        }
    }.getOrElse { "Save failed: ${it.message}" }
}

private fun Result<KathaProject>.getThrowOrDefault(): KathaProject = getOrElse { KathaProject() }


@Composable
private fun Phase2FxAndInsertsTab(
    project: KathaProject,
    selectedShotIdx: Int,
    onUpdateProject: (KathaProject) -> Unit
) {
    val shot = project.shots.getOrNull(selectedShotIdx)
    if (shot == null) {
        Text("No shot selected.", color = Color(0xFF94A3B8))
        return
    }

    fun patchShot(transform: (ShotDef) -> ShotDef) {
        val list = project.shots.toMutableList()
        list[selectedShotIdx] = transform(shot)
        onUpdateProject(project.copy(shots = list))
    }

    val scroll = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize().verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. 1-Click Cinema Looks
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111622)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1-Click Cinema Looks (Shot #${selectedShotIdx + 1})", color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CinemaLooks.all.forEach { look ->
                        FilterChip(
                            selected = shot.cinemaLook == look.id,
                            onClick = {
                                patchShot {
                                    it.copy(
                                        cinemaLook = look.id,
                                        grade = look.grade,
                                        vignette = look.vignette,
                                        practicalLight = look.practicalLight,
                                        fx = look.fx
                                    )
                                }
                            },
                            label = { Text(look.label, fontSize = 11.sp) }
                        )
                    }
                }

                // Driver POV toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("First-Person Driver POV", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Windshield, moving steering wheel & wipers", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                    Switch(
                        checked = shot.driverPov,
                        onCheckedChange = { on -> patchShot { it.copy(driverPov = on) } }
                    )
                }
            }
        }

        // 2. Story Inserts
        val curIns = shot.storyInsert ?: StoryInsertDef()
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111622)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Story Inserts", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                val insertTypes = listOf("none", "whatsapp_chat", "incoming_call", "handwritten_note", "breaking_news", "cctv_hud")
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    insertTypes.forEach { itype ->
                        FilterChip(
                            selected = curIns.type == itype,
                            onClick = {
                                patchShot {
                                    it.copy(
                                        storyInsert = if (itype == "none") null else curIns.copy(
                                            type = itype,
                                            title = curIns.title.ifBlank {
                                                when (itype) {
                                                    "whatsapp_chat" -> "Unknown Contact"
                                                    "incoming_call" -> "UNKNOWN CALLER"
                                                    "handwritten_note" -> "Secret Note,"
                                                    "breaking_news" -> "LATE NIGHT MYSTERY"
                                                    "cctv_hud" -> "CAM-04"
                                                    else -> ""
                                                }
                                            }
                                        )
                                    )
                                }
                            },
                            label = { Text(itype, fontSize = 11.sp) }
                        )
                    }
                }

                if (curIns.type != "none" && shot.storyInsert != null) {
                    OutlinedTextField(
                        value = curIns.title,
                        onValueChange = { v -> patchShot { it.copy(storyInsert = curIns.copy(title = v)) } },
                        label = { Text("Insert Title / Caller / Cam ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = curIns.subtitle,
                        onValueChange = { v -> patchShot { it.copy(storyInsert = curIns.copy(subtitle = v)) } },
                        label = { Text("Subtitle / Status") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = curIns.lines.joinToString("\n"),
                        onValueChange = { v ->
                            val lines = v.lines().map { it.trim() }.filter { it.isNotBlank() }
                            patchShot { it.copy(storyInsert = curIns.copy(lines = lines)) }
                        },
                        label = { Text("Lines (1 per line; prefix > for outgoing WhatsApp)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 3. Comic SFX Onomatopoeia
        val curSfx = shot.comicSfx ?: ComicSfxDef()
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111622)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Comic SFX Onomatopoeia", color = Color(0xFFFACC15), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                val presets = listOf("", "BOOM!", "CRACK!", "WHOOSH!", "PING!", "SHOCK!", "VROOM!", "BAM!", "RING!")
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { word ->
                        FilterChip(
                            selected = curSfx.text == word,
                            onClick = {
                                patchShot {
                                    it.copy(comicSfx = if (word.isBlank()) null else curSfx.copy(text = word))
                                }
                            },
                            label = { Text(word.ifBlank { "None" }, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = curSfx.text,
                    onValueChange = { txt ->
                        patchShot { it.copy(comicSfx = if (txt.isBlank()) null else curSfx.copy(text = txt)) }
                    },
                    label = { Text("Custom Impact Word") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (curSfx.text.isNotBlank()) {
                    Text("X: ${"%.2f".format(curSfx.x)}  •  Y: ${"%.2f".format(curSfx.y)}  •  Scale: ${"%.2f".format(curSfx.scale)}", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                    Slider(
                        value = curSfx.x,
                        onValueChange = { nx -> patchShot { it.copy(comicSfx = curSfx.copy(x = nx)) } },
                        valueRange = 0.12f..0.88f
                    )
                    Slider(
                        value = curSfx.y,
                        onValueChange = { ny -> patchShot { it.copy(comicSfx = curSfx.copy(y = ny)) } },
                        valueRange = 0.14f..0.82f
                    )
                    Slider(
                        value = curSfx.scale,
                        onValueChange = { ns -> patchShot { it.copy(comicSfx = curSfx.copy(scale = ns)) } },
                        valueRange = 0.5f..1.6f
                    )
                }
            }
        }
    }
}
