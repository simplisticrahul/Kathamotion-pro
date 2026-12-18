package com.kathamotion.nativeapp.engine

import com.kathamotion.nativeapp.model.BeatDef
import com.kathamotion.nativeapp.model.CameraDef
import com.kathamotion.nativeapp.model.CastMember
import com.kathamotion.nativeapp.model.CinemaLooks
import com.kathamotion.nativeapp.model.ComicSfxDef
import com.kathamotion.nativeapp.model.DemoStory
import com.kathamotion.nativeapp.model.KathaJsonParser
import com.kathamotion.nativeapp.model.KathaProject
import com.kathamotion.nativeapp.model.ShotDef
import com.kathamotion.nativeapp.model.StoryInsertDef

/**
 * Offline Auto-Direct Story engine & Master AI Prompt builder.
 * Converts any plain-text story or "Speaker: dialogue" script into a paced,
 * multi-angle KathaMotion project with automatic expressions, camera variety,
 * mid-shot beats, and contextual Story Inserts / Driver POV / Comic SFX.
 */
object AutoDirectorEngine {

    fun autoDirect(
        storyTitle: String,
        storyText: String,
        lookId: String,
        aspect: String,
        baseProject: KathaProject
    ): KathaProject {
        val base = if (baseProject.actors.isNotEmpty() && baseProject.scenes.isNotEmpty()) {
            baseProject
        } else {
            KathaJsonParser.parse(DemoStory.defaultJson).getOrElse { baseProject }
        }

        val look = CinemaLooks.all.firstOrNull { it.id == lookId } ?: CinemaLooks.all.first()
        val sceneId = base.scenes.keys.firstOrNull() ?: "default"
        val paletteId = when (look.id) {
            "warm_storybook", "golden_hour" -> base.palettes.keys.firstOrNull { it.contains("gold") || it.contains("warm") }
                ?: base.palettes.keys.firstOrNull() ?: "default"
            else -> base.palettes.keys.firstOrNull() ?: "default"
        }

        val actorIds = base.actors.keys.toList()
        val leadId = actorIds.getOrNull(0) ?: "aarav"
        val secondId = actorIds.getOrNull(1) ?: leadId

        // Split story into clean beats (by newline or sentences)
        val rawSegments = storyText
            .replace("\r\n", "\n")
            .split("\n")
            .flatMap { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) emptyList()
                else if (trimmed.length > 135 && !trimmed.contains(":")) {
                    trimmed.split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }
                } else {
                    listOf(trimmed)
                }
            }
            .filter { it.isNotBlank() }
            .ifEmpty {
                listOf(
                    "The night was silent until a strange glow appeared outside the window.",
                    "Aarav: Did you hear that? Someone just sent a message.",
                    "Meera: Look at the street—we need to leave right now."
                )
            }

        val shotTypes = listOf("establishing", "two_shot", "medium", "close_up", "ots", "wide")
        val transitions = listOf("fade_black", "dissolve", "cut", "whip_left", "cut", "dissolve")

        val shots = ArrayList<ShotDef>(rawSegments.size)
        rawSegments.forEachIndexed { idx, segment ->
            val colonIdx = segment.indexOf(':')
            val hasSpeaker = colonIdx in 1..22 && !segment.substring(0, colonIdx).contains("http")
            val speaker = if (hasSpeaker) segment.substring(0, colonIdx).trim() else "Narrator"
            val spoken = if (hasSpeaker) segment.substring(colonIdx + 1).trim() else segment
            val lower = spoken.lowercase()

            val words = spoken.split(Regex("\\s+")).count { it.isNotBlank() }
            val duration = (words / 2.6f + 1.2f).coerceIn(2.6f, 8.5f)
            val shotType = if (idx == 0) "establishing" else shotTypes[idx % shotTypes.size]
            val transition = if (idx == 0) "fade_black" else transitions[idx % transitions.size]

            // Pick expression & motion from story tone keywords
            val (expr, motion, vfx) = when {
                lower.containsAny("shock", "gasp", "scream", "sudden", "ghost", "blood", "danger", "explode") ->
                    Triple("shocked", "shocked", "shock")
                lower.containsAny("angry", "furious", "shout", "yell", "stop", "betray") ->
                    Triple("angry", "point", "anger")
                lower.containsAny("sad", "cry", "tear", "alone", "lost", "sorry", "goodbye") ->
                    Triple("sad", "idle", "")
                lower.containsAny("happy", "smile", "laugh", "won", "joy", "celebrate") ->
                    Triple("happy", "wave", "sparkle")
                lower.containsAny("think", "secret", "clue", "mystery", "wonder", "why", "?") ->
                    Triple("worried", "think", "quest")
                lower.containsAny("run", "walk", "leave", "escape", "hurry", "follow") ->
                    Triple("determined", "walk", "excl")
                else ->
                    Triple(if (hasSpeaker) "determined" else "neutral", if (hasSpeaker) "talk_gesturing" else "idle", "")
            }

            // Contextual Phase 2 Story Inserts, Driver POV & Comic SFX
            val driverPov = lower.containsAny("car", "drive", "driving", "road", "highway", "steering", "windshield")
            val insert: StoryInsertDef? = when {
                lower.containsAny("whatsapp", "message", "texted", "chat", "sms") ->
                    StoryInsertDef("whatsapp_chat", "Unknown Number", "online", listOf(spoken.take(36), ">Who is this?!"))
                lower.containsAny("calling", "phone rang", "incoming call", "ringing") ->
                    StoryInsertDef("incoming_call", "UNKNOWN CALLER", "Incoming mobile call...", emptyList())
                lower.containsAny("note", "letter", "diary", "written", "paper") ->
                    StoryInsertDef("handwritten_note", "Found Note,", "", listOf(spoken.take(36)))
                lower.containsAny("breaking news", "headline", "tv", "broadcast", "reporter") ->
                    StoryInsertDef("breaking_news", spoken.take(32).uppercase(), "LIVE REPORT", listOf(spoken))
                lower.containsAny("cctv", "camera", "footage", "surveillance") ->
                    StoryInsertDef("cctv_hud", "CAM-0${(idx % 4) + 1}", "", emptyList())
                else -> null
            }

            val comicSfx: ComicSfxDef? = when {
                lower.containsAny("boom", "explode", "blast") -> ComicSfxDef("BOOM!", 0.72f, 0.25f, 1.0f, -10f)
                lower.containsAny("crack", "break", "shatter") -> ComicSfxDef("CRACK!", 0.68f, 0.26f, 0.95f, 12f)
                lower.containsAny("ring", "call", "phone") -> ComicSfxDef("RING!", 0.74f, 0.24f, 0.88f, -8f)
                lower.containsAny("car", "sped", "drive") -> ComicSfxDef("VROOM!", 0.72f, 0.25f, 0.9f, 9f)
                lower.containsAny("shock", "sudden", "gasp") -> ComicSfxDef("SHOCK!", 0.28f, 0.25f, 0.9f, -12f)
                else -> null
            }

            // Determine speaking actor vs listener
            val speakingActorId = when {
                !hasSpeaker -> ""
                base.actors[leadId]?.name.equals(speaker, ignoreCase = true) || leadId.equals(speaker, ignoreCase = true) -> leadId
                base.actors[secondId]?.name.equals(speaker, ignoreCase = true) || secondId.equals(speaker, ignoreCase = true) -> secondId
                else -> if (idx % 2 == 0) leadId else secondId
            }

            val cast = if (driverPov) {
                emptyList()
            } else {
                val list = ArrayList<CastMember>()
                val leadTalking = speakingActorId == leadId
                val secondTalking = speakingActorId == secondId && secondId != leadId
                val leadBeats = if (duration >= 4.0f && leadTalking) {
                    listOf(BeatDef(at = duration * 0.55f, motion = "point", expression = "determined", talking = true))
                } else emptyList()

                list.add(
                    CastMember(
                        actor = leadId,
                        x = if (motion == "walk") 0.28f else 0.36f,
                        x1 = if (motion == "walk") 0.42f else 0.38f,
                        y = 0.84f,
                        y1 = 0.84f,
                        facing = 1,
                        motion = if (leadTalking) "talk_gesturing" else motion,
                        expression = if (leadTalking) expr else "neutral",
                        lookAt = if (leadTalking) "" else secondId,
                        vfx = if (leadTalking || !hasSpeaker) vfx else "",
                        talking = leadTalking,
                        beats = leadBeats
                    )
                )
                if (secondId != leadId) {
                    list.add(
                        CastMember(
                            actor = secondId,
                            x = 0.64f,
                            x1 = 0.62f,
                            y = 0.84f,
                            y1 = 0.84f,
                            facing = -1,
                            motion = if (secondTalking) "talk" else "idle",
                            expression = if (secondTalking) expr else if (vfx == "shock") "surprised" else "neutral",
                            lookAt = if (secondTalking) "" else leadId,
                            vfx = if (secondTalking) vfx else "",
                            talking = secondTalking
                        )
                    )
                }
                list
            }

            shots.add(
                ShotDef(
                    id = "shot_${idx + 1}",
                    scene = sceneId,
                    palette = paletteId,
                    duration = (Math.round(duration * 10f) / 10f),
                    transitionIn = transition,
                    grade = look.grade,
                    vignette = look.vignette,
                    practicalLight = look.practicalLight,
                    fx = look.fx,
                    cinemaLook = look.id,
                    driverPov = driverPov,
                    storyInsert = insert,
                    comicSfx = comicSfx,
                    camera = CameraDef(
                        shotType = shotType,
                        focus = speakingActorId.ifBlank { leadId },
                        zoom0 = 1.0f,
                        zoom1 = if (shotType == "close_up") 1.12f else 1.07f,
                        camFeel = if (vfx == "shock") "impact_shake" else if (driverPov) "handheld" else "steady"
                    ),
                    speaker = speaker,
                    ttsText = spoken,
                    caption = spoken.take(88),
                    titleCardText = if (idx == 0) storyTitle.ifBlank { "UNTITLED STORY" }.uppercase() else "",
                    titleCardSub = if (idx == 0) look.label else "",
                    titleCardStyle = "center",
                    cast = cast
                )
            )
        }

        return base.copy(
            title = storyTitle.ifBlank { "Auto-Directed Story" },
            aspect = aspect,
            shots = shots
        )
    }

    fun buildMasterAiPrompt(storyTitle: String, storyText: String, aspect: String, lookLabel: String): String {
        val cleanStory = storyText.ifBlank { "[PASTE YOUR STORY HERE]" }
        return """
Return ONLY a valid KathaMotion JSON object (no markdown fences, no commentary) for a $aspect cinematic 2D animated story titled "${storyTitle.ifBlank { "My Story" }}" in "$lookLabel" style.

Include these top-level keys:
- "title", "aspect": "$aspect", "fps": 30
- "palettes": sky gradients, rimCool, rimWarm, tint, vignette
- "scenes": floorY, floorGrad, rich 1920x1080 "bg" & "fg" primitives (rect, round_rect, circle, ellipse, glow, poly, line, path, text)
- "actors": custom silhouettes with "customBackHair", "customHair", "customFace", "customOutfit", "attachments", and "voice" (pitch, rate)
- "shots": array of paced shots (~2.7 words/sec) with "scene", "palette", "duration", "transition_in", "grade", "cinema_look", "driver_pov", optional "story_insert" (whatsapp_chat|incoming_call|handwritten_note|breaking_news|cctv_hud), optional "comic_sfx" ({text,x,y,scale,angle}), "fx", "camera" ({shot_type,focus,zoom0,zoom1,cam_feel}), "speaker", "tts_text", "caption", and "cast" (with mid-shot "beats[]").

STORY TO CONVERT:
$cleanStory
        """.trimIndent()
    }

    private fun String.containsAny(vararg words: String): Boolean = words.any { this.contains(it) }
}
