package com.kathamotion.nativeapp.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kathamotion.nativeapp.engine.AutoDirectorEngine
import com.kathamotion.nativeapp.engine.ThumbnailConfig
import com.kathamotion.nativeapp.engine.ThumbnailExporter
import com.kathamotion.nativeapp.model.CinemaLooks
import com.kathamotion.nativeapp.model.KathaProject

@Composable
fun Phase3StudioTab(
    project: KathaProject,
    currentTimeSec: Float,
    aspectVertical: Boolean,
    onApplyProject: (KathaProject) -> Unit,
    onOpenJsonBrain: () -> Unit,
    onJumpToShots: () -> Unit,
    onJumpToExport: () -> Unit
) {
    val context = LocalContext.current
    var subMode by remember { mutableIntStateOf(0) } // 0 = Auto-Direct, 1 = Thumbnail, 2 = 6-Step Guide

    var storyTitle by remember { mutableStateOf(project.title) }
    var storyScript by remember {
        mutableStateOf(
            "At midnight, the old lantern flickered on the empty veranda.\n" +
                "Aarav: Look at this WhatsApp message. Someone knows about the lockbox!\n" +
                "Meera: Grab the keys, we have to drive before the storm hits.\n" +
                "They sped down the rainy highway as lightning split the sky."
        )
    }
    var selectedLookId by remember { mutableStateOf("midnight_thriller") }

    var thumbConfig by remember {
        mutableStateOf(
            ThumbnailConfig(
                headline = project.title.uppercase(),
                badgeText = "EPISODE 1",
                style = "bold_left",
                showArrow = true
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Mode Switcher
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = subMode == 0,
                onClick = { subMode = 0 },
                label = { Text("Auto-Direct Story", fontSize = 12.sp) }
            )
            FilterChip(
                selected = subMode == 1,
                onClick = { subMode = 1 },
                label = { Text("YouTube Thumbnail", fontSize = 12.sp) }
            )
            FilterChip(
                selected = subMode == 2,
                onClick = { subMode = 2 },
                label = { Text("6-Step AI Guide", fontSize = 12.sp) }
            )
        }

        when (subMode) {
            0 -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111622)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Auto-Direct Story (100% Offline)", color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            "Paste any story or 'Speaker: Line' script. Auto-Direct creates paced shots, camera cuts, lip-sync, expressions, WhatsApp/Call/News inserts, and Driver POV automatically.",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )

                        OutlinedTextField(
                            value = storyTitle,
                            onValueChange = { storyTitle = it },
                            label = { Text("Story Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Cinema Look Preset", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CinemaLooks.all.forEach { look ->
                                FilterChip(
                                    selected = selectedLookId == look.id,
                                    onClick = { selectedLookId = look.id },
                                    label = { Text(look.label, fontSize = 11.sp) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = storyScript,
                            onValueChange = { storyScript = it },
                            label = { Text("Story / Script (1 line per scene)") },
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                val generated = AutoDirectorEngine.autoDirect(
                                    storyTitle = storyTitle,
                                    storyText = storyScript,
                                    lookId = selectedLookId,
                                    aspect = if (aspectVertical) "9:16" else "16:9",
                                    baseProject = project
                                )
                                onApplyProject(generated)
                                Toast.makeText(context, "Auto-Directed ${generated.shots.size} cinematic shots!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color(0xFF0B0D12)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AutoFixHigh, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Auto-Direct Story Now", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            1 -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111622)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("YouTube Thumbnail Studio (1280×720 PNG)", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 14.sp)

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                        ) {
                            ThumbnailExporter.renderThumbnail(
                                canvas = drawContext.canvas.nativeCanvas,
                                width = size.width.toInt().coerceAtLeast(1),
                                height = size.height.toInt().coerceAtLeast(1),
                                project = project,
                                timeSec = currentTimeSec,
                                config = thumbConfig
                            )
                        }

                        val styles = listOf("bold_left" to "Bold Left", "center_impact" to "Center Impact", "comic_split" to "Comic Split", "mystery_dark" to "Mystery Dark")
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            styles.forEach { (id, label) ->
                                FilterChip(
                                    selected = thumbConfig.style == id,
                                    onClick = { thumbConfig = thumbConfig.copy(style = id) },
                                    label = { Text(label, fontSize = 11.sp) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = thumbConfig.headline,
                            onValueChange = { thumbConfig = thumbConfig.copy(headline = it) },
                            label = { Text("Thumbnail Headline") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = thumbConfig.badgeText,
                            onValueChange = { thumbConfig = thumbConfig.copy(badgeText = it) },
                            label = { Text("Top Badge (e.g. EPISODE 1, TRUE STORY)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Red Callout Arrow", color = Color.White, fontSize = 12.sp)
                            Switch(
                                checked = thumbConfig.showArrow,
                                onCheckedChange = { thumbConfig = thumbConfig.copy(showArrow = it) }
                            )
                        }

                        Button(
                            onClick = {
                                val msg = ThumbnailExporter.saveThumbnailPng(context, project, currentTimeSec, thumbConfig)
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF0B0D12)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Download, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Save 1280×720 PNG Thumbnail", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            2 -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111622)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Guided 6-Step AI Studio Workflow", color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold, fontSize = 14.sp)

                        StepCard("1. Write Story or Auto-Direct", "Draft your script in Auto-Direct Story for instant offline shots, or copy the Master AI Prompt below for custom vector scenes.") {
                            OutlinedButton(onClick = { subMode = 0 }) { Text("Open Auto-Direct", fontSize = 12.sp) }
                        }

                        StepCard("2. Copy Master AI JSON Prompt", "Copies the full KathaMotion schema prompt pre-filled with your story to paste into Gemini/ChatGPT.") {
                            Button(
                                onClick = {
                                    val lookName = CinemaLooks.all.firstOrNull { it.id == selectedLookId }?.label ?: "Midnight Thriller"
                                    val prompt = AutoDirectorEngine.buildMasterAiPrompt(
                                        storyTitle, storyScript, if (aspectVertical) "9:16" else "16:9", lookName
                                    )
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("KathaMotion Master Prompt", prompt))
                                    Toast.makeText(context, "Master AI Prompt copied to clipboard!", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color(0xFF0B0D12))
                            ) {
                                Icon(Icons.Default.ContentCopy, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Copy Master AI Prompt", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        StepCard("3. Paste or Import JSON Brain", "Paste AI-generated JSON or import any .json file from your phone with automatic error fixing.") {
                            OutlinedButton(onClick = onOpenJsonBrain) { Text("Open JSON Brain", fontSize = 12.sp) }
                        }

                        StepCard("4. Polish Shots, Cast & Inserts", "Tune camera moves, expressions, WhatsApp/CCTV inserts, Comic SFX, and Driver POV in real time.") {
                            OutlinedButton(onClick = onJumpToShots) { Text("Open Shots Editor", fontSize = 12.sp) }
                        }

                        StepCard("5. Design YouTube Thumbnail", "Capture any live frame as a 1280×720 HD PNG with bold headlines and callout badges.") {
                            OutlinedButton(onClick = { subMode = 1 }) { Text("Open Thumbnail Studio", fontSize = 12.sp) }
                        }

                        StepCard("6. Export Hardware H.264 MP4", "Attach optional M4A/AAC audio and render locked-FPS 720p/1080p MP4 directly to Downloads/KathaMotion.") {
                            OutlinedButton(onClick = onJumpToExport) { Text("Go to MP4 Export", fontSize = 12.sp) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepCard(title: String, desc: String, action: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(desc, color = Color(0xFF94A3B8), fontSize = 11.sp)
        Spacer(Modifier.height(2.dp))
        action()
    }
}
