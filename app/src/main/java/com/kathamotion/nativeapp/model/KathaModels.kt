package com.kathamotion.nativeapp.model

import android.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

data class KathaProject(
    val title: String = "KathaMotion Story",
    val aspect: String = "16:9",
    val fps: Int = 30,
    val palettes: Map<String, PaletteDef> = emptyMap(),
    val scenes: Map<String, SceneDef> = emptyMap(),
    val actors: Map<String, ActorDef> = emptyMap(),
    val expressions: Map<String, ExpressionDef> = emptyMap(),
    val motions: Map<String, MotionDef> = emptyMap(),
    val shots: List<ShotDef> = emptyList()
) {
    val totalDurationSec: Float
        get() = shots.sumOf { it.duration.toDouble() }.toFloat().coerceAtLeast(0.5f)
}

data class PaletteDef(
    val id: String,
    val sky: List<Int> = listOf(Color.parseColor("#0f172a"), Color.parseColor("#1e293b"), Color.parseColor("#334155")),
    val rimCool: Int = Color.parseColor("#8fd3e8"),
    val rimWarm: Int = Color.parseColor("#f59e0b"),
    val tint: Int = Color.argb(38, 15, 23, 42),
    val vignette: Float = 0.36f
)

data class PrimitiveDef(
    val type: String = "rect",
    val bone: String = "",
    val x: Float = 0f,
    val y: Float = 0f,
    val w: Float = 0f,
    val h: Float = 0f,
    val r: Float = 0f,
    val rx: Float = 0f,
    val ry: Float = 0f,
    val x1: Float = 0f,
    val y1: Float = 0f,
    val x2: Float = 0f,
    val y2: Float = 0f,
    val fill: Int? = null,
    val grad: List<Int> = emptyList(),
    val stroke: Int? = null,
    val lw: Float = 2f,
    val alpha: Float = 1f,
    val color: Int? = null,
    val text: String = "",
    val size: Float = 28f,
    val pathData: String = "",
    val pts: List<Pair<Float, Float>> = emptyList(),
    val animProp: String = "",
    val animFreq: Float = 4f,
    val animAmp: Float = 0.08f,
    val animSpeed: Float = 400f,
    val repeatCount: Int = 0,
    val repeatStartX: Float = 0f,
    val repeatStepX: Float = 100f,
    val repeatVarY: Float = 0f,
    val template: PrimitiveDef? = null
)

data class SceneDef(
    val id: String,
    val floorY: Float = 860f,
    val floorGrad: List<Int> = listOf(Color.parseColor("#1e293b"), Color.parseColor("#0f172a")),
    val bg: List<PrimitiveDef> = emptyList(),
    val fg: List<PrimitiveDef> = emptyList(),
    val angles: Map<String, SceneDef> = emptyMap()
)

data class ActorMorph(
    val height: Float = 1f,
    val bodyW: Float = 1f,
    val shoulders: Float = 1f,
    val waist: Float = 1f,
    val limbs: Float = 1f,
    val headSize: Float = 1f,
    val faceW: Float = 1f,
    val eyeSize: Float = 1f
)

data class ActorDef(
    val id: String,
    val name: String = "Actor",
    val gender: String = "male",
    val age: Int = 28,
    val build: String = "average",
    val scale: Float = 1.0f,
    val hairStyle: String = "short",
    val outfit: String = "shirt",
    val skin: Int = Color.parseColor("#d49b72"),
    val hair: Int = Color.parseColor("#1b1614"),
    val primary: Int = Color.parseColor("#2f4e78"),
    val secondary: Int = Color.parseColor("#1e2633"),
    val accent: Int = Color.parseColor("#e2e8f0"),
    val shoeColor: Int = Color.parseColor("#14161a"),
    val irisColor: Int = Color.parseColor("#3b2314"),
    val lipColor: Int = Color.parseColor("#b56a5a"),
    val voicePitch: Float = 1.0f,
    val voiceRate: Float = 1.0f,
    val morph: ActorMorph = ActorMorph(),
    val customBackHair: List<PrimitiveDef> = emptyList(),
    val customHair: List<PrimitiveDef> = emptyList(),
    val customFace: List<PrimitiveDef> = emptyList(),
    val customOutfit: List<PrimitiveDef> = emptyList(),
    val attachments: List<PrimitiveDef> = emptyList()
)

data class ExpressionDef(
    val id: String = "neutral",
    val eyeOpen: Float = 1.0f,
    val eyeSquint: Float = 0.0f,
    val browTilt: Float = 0.0f,
    val browLift: Float = 0.0f,
    val mouthCurve: Float = 0.0f,
    val mouthOpen: Float = 0.0f,
    val mouthWidth: Float = 1.0f,
    val teeth: Boolean = false,
    val blush: Float = 0.0f,
    val sweat: Boolean = false,
    val tears: Boolean = false
)

data class MotionDef(
    val id: String = "idle",
    val torsoLean: Float = 0.02f,
    val headTilt: Float = 0.0f,
    val bobY: Float = 0f,
    val bobAmp: Float = 2.2f,
    val freq: Float = 2.4f,
    val shoulderL: Float = 0.16f,
    val elbowL: Float = -0.18f,
    val shoulderR: Float = -0.16f,
    val elbowR: Float = -0.22f,
    val hipL: Float = 0.02f,
    val kneeL: Float = 0.02f,
    val hipR: Float = -0.02f,
    val kneeR: Float = 0.02f,
    val ampArmL: Float = 0.04f,
    val ampArmR: Float = 0.06f,
    val ampLegL: Float = 0.0f,
    val shiver: Float = 0f
)

data class BeatDef(
    val at: Float = 1.5f,
    val view: String = "",
    val motion: String = "",
    val expression: String = "",
    val handPose: String = "",
    val lookAt: String = "",
    val vfx: String = "",
    val talking: Boolean? = null
)

data class CameraDef(
    val shotType: String = "wide",
    val focus: String = "",
    val zoom0: Float = 1.0f,
    val zoom1: Float = 1.05f,
    val zoomEase: String = "ease_in_out",
    val camFeel: String = "steady",
    val tilt: Float = 0f,
    val shake: Float = 0f
)

data class CastMember(
    val actor: String,
    val x: Float = 0.5f,
    val x1: Float = 0.5f,
    val y: Float = 0.84f,
    val y1: Float = 0.84f,
    val z: Float = 0f,
    val scale1: Float = 1.0f,
    val autoWalk: Boolean = true,
    val posture: String = "stand",
    val view: String = "three_quarter",
    val facing: Int = 1,
    val motion: String = "idle",
    val expression: String = "neutral",
    val handPose: String = "open",
    val lookAt: String = "",
    val vfx: String = "",
    val bubble: String = "",
    val bubbleText: String = "",
    val talking: Boolean = false,
    val beats: List<BeatDef> = emptyList()
)


data class StoryInsertDef(
    val type: String = "none", // none | whatsapp_chat | incoming_call | handwritten_note | breaking_news | cctv_hud
    val title: String = "",
    val subtitle: String = "",
    val lines: List<String> = emptyList()
)

data class ComicSfxDef(
    val text: String = "",
    val x: Float = 0.5f,
    val y: Float = 0.28f,
    val scale: Float = 1.0f,
    val angle: Float = -10f,
    val color: Int = Color.parseColor("#FACC15"),
    val bgColor: Int = Color.parseColor("#EF4444")
)

data class CinemaLookPreset(
    val id: String,
    val label: String,
    val grade: String,
    val vignette: Float,
    val practicalLight: String,
    val fx: List<String>
)

object CinemaLooks {
    val all: List<CinemaLookPreset> = listOf(
        CinemaLookPreset("warm_storybook", "Warm Storybook", "warm_storybook", 0.34f, "", listOf("dust_motes", "sunbeams")),
        CinemaLookPreset("midnight_thriller", "Midnight Thriller", "midnight_thriller", 0.48f, "", listOf("dust_motes", "fireflies")),
        CinemaLookPreset("motion_comic", "Motion-Comic Cinema", "motion_comic", 0.42f, "", listOf("speed_lines")),
        CinemaLookPreset("golden_hour", "Golden Hour Drama", "golden_hour", 0.36f, "spotlight", listOf("sunbeams", "dust_motes")),
        CinemaLookPreset("noir_detective", "Noir Detective", "noir", 0.58f, "spotlight", listOf("dust_motes")),
        CinemaLookPreset("rainy_mystery", "Rainy Mystery", "midnight_thriller", 0.50f, "tv_glow", listOf("rain", "lightning")),
        CinemaLookPreset("flashback_sepia", "Flashback Sepia", "flashback_sepia", 0.46f, "", listOf("dust_motes"))
    )
}

data class ShotDef(
    val id: String = "shot_1",
    val scene: String = "default",
    val palette: String = "default",
    val duration: Float = 4.0f,
    val transitionIn: String = "cut",
    val grade: String = "warm_storybook",
    val bloom: Float = 0.2f,
    val vignette: Float = 0.36f,
    val rimSide: String = "right",
    val rimColor: Int? = null,
    val practicalLight: String = "",
    val fx: List<String> = emptyList(),
    val camera: CameraDef = CameraDef(),
    val speaker: String = "",
    val ttsText: String = "",
    val caption: String = "",
    val titleCardText: String = "",
    val titleCardSub: String = "",
    val titleCardStyle: String = "center",
    val cinemaLook: String = "",
    val driverPov: Boolean = false,
    val storyInsert: StoryInsertDef? = null,
    val comicSfx: ComicSfxDef? = null,
    val cast: List<CastMember> = emptyList()
)

object BuiltinRigs {
    val defaultExpressions: Map<String, ExpressionDef> = mapOf(
        "neutral" to ExpressionDef("neutral", eyeOpen = 1f, mouthCurve = 0.08f),
        "happy" to ExpressionDef("happy", eyeOpen = 0.92f, browLift = 0.2f, mouthCurve = 0.75f, teeth = true, blush = 0.25f),
        "smile" to ExpressionDef("smile", eyeOpen = 0.95f, browLift = 0.1f, mouthCurve = 0.55f),
        "sad" to ExpressionDef("sad", eyeOpen = 0.75f, browTilt = -0.35f, browLift = 0.2f, mouthCurve = -0.55f, tears = true),
        "angry" to ExpressionDef("angry", eyeOpen = 0.85f, eyeSquint = 0.35f, browTilt = 0.55f, browLift = -0.25f, mouthCurve = -0.45f, teeth = true),
        "surprised" to ExpressionDef("surprised", eyeOpen = 1.25f, browLift = 0.55f, mouthOpen = 0.65f, mouthWidth = 0.7f),
        "worried" to ExpressionDef("worried", eyeOpen = 0.95f, browTilt = -0.3f, browLift = 0.25f, mouthCurve = -0.35f, sweat = true),
        "shocked" to ExpressionDef("shocked", eyeOpen = 1.3f, browLift = 0.6f, mouthOpen = 0.8f, sweat = true),
        "determined" to ExpressionDef("determined", eyeOpen = 0.9f, eyeSquint = 0.25f, browTilt = 0.3f, mouthCurve = 0.1f)
    )

    val defaultMotions: Map<String, MotionDef> = mapOf(
        "idle" to MotionDef("idle"),
        "talk" to MotionDef("talk", torsoLean = 0.04f, bobAmp = 2.6f, freq = 3.6f, shoulderR = -0.45f, elbowR = -1.1f, ampArmR = 0.22f, ampArmL = 0.08f),
        "talk_gesturing" to MotionDef("talk_gesturing", torsoLean = 0.05f, bobAmp = 3.0f, freq = 4.0f, shoulderL = 0.42f, elbowL = -0.95f, shoulderR = -0.55f, elbowR = -1.15f, ampArmL = 0.20f, ampArmR = 0.28f),
        "walk" to MotionDef("walk", torsoLean = 0.08f, bobAmp = 6.0f, freq = 5.4f, shoulderL = 0.3f, shoulderR = -0.3f, ampArmL = 0.45f, ampArmR = 0.45f, ampLegL = 0.55f),
        "sit" to MotionDef("sit", torsoLean = 0.02f, bobY = 42f, bobAmp = 1.5f, hipL = -1.35f, hipR = -1.35f, kneeL = 1.35f, kneeR = 1.35f, shoulderL = 0.22f, elbowL = -0.55f, shoulderR = -0.22f, elbowR = -0.55f),
        "wave" to MotionDef("wave", torsoLean = -0.02f, bobAmp = 2.5f, freq = 6.2f, shoulderR = -2.2f, elbowR = -0.7f, ampArmR = 0.35f),
        "think" to MotionDef("think", torsoLean = 0.04f, headTilt = -0.12f, bobAmp = 1.4f, shoulderR = -0.75f, elbowR = -1.85f, ampArmR = 0.04f),
        "shocked" to MotionDef("shocked", torsoLean = -0.10f, headTilt = -0.08f, bobAmp = 2.0f, shoulderL = 0.9f, elbowL = -1.2f, shoulderR = -0.9f, elbowR = -1.2f, shiver = 3.5f),
        "point" to MotionDef("point", torsoLean = 0.08f, shoulderR = -1.25f, elbowR = -0.15f, ampArmR = 0.06f)
    )
}

object KathaJsonParser {

    fun autoFixJson(raw: String): String {
        var s = raw.trim()
        if (s.startsWith("```")) {
            s = s.replace(Regex("^```[a-zA-Z]*\\s*"), "").replace(Regex("```\\s*$"), "").trim()
        }
        val firstBrace = s.indexOf('{')
        val lastBrace = s.lastIndexOf('}')
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            s = s.substring(firstBrace, lastBrace + 1)
        }
        s = s.replace(Regex("(?m)^\\s*//.*$"), "")
        s = s.replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
        s = s.replace(Regex(",\\s*([}\\]])"), "$1")
        return s.trim()
    }

    fun parse(rawJson: String): Result<KathaProject> = runCatching {
        val cleaned = autoFixJson(rawJson)
        val root = JSONObject(cleaned)

        val meta = root.optJSONObject("meta") ?: root.optJSONObject("project")
        val title = meta?.optString("title")?.takeIf { it.isNotBlank() }
            ?: root.optString("title", "KathaMotion Story")
        val aspect = meta?.optString("aspect")?.takeIf { it.isNotBlank() }
            ?: root.optString("aspect", "16:9")
        val fps = (meta?.optInt("fps", 0)?.takeIf { it > 0 } ?: root.optInt("fps", 30)).coerceIn(15, 60)

        val palettes = LinkedHashMap<String, PaletteDef>()
        root.optJSONObject("palettes")?.let { pObj ->
            val keys = pObj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val o = pObj.optJSONObject(id) ?: continue
                palettes[id] = PaletteDef(
                    id = id,
                    sky = parseColorList(o.optJSONArray("sky"), listOf(Color.parseColor("#0f172a"), Color.parseColor("#1e293b"), Color.parseColor("#334155"))),
                    rimCool = parseColorSafe(o.optString("rimCool"), Color.parseColor("#8fd3e8")),
                    rimWarm = parseColorSafe(o.optString("rimWarm"), Color.parseColor("#f59e0b")),
                    tint = parseColorSafe(o.optString("tint"), Color.argb(38, 15, 23, 42)),
                    vignette = o.optDouble("vignette", 0.36).toFloat()
                )
            }
        }
        if (palettes.isEmpty()) palettes["default"] = PaletteDef("default")

        val scenes = LinkedHashMap<String, SceneDef>()
        root.optJSONObject("scenes")?.let { sObj ->
            val keys = sObj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val o = sObj.optJSONObject(id) ?: continue
                scenes[id] = parseScene(id, o)
            }
        }
        if (scenes.isEmpty()) scenes["default"] = SceneDef("default")

        val actors = LinkedHashMap<String, ActorDef>()
        root.optJSONObject("actors")?.let { aObj ->
            val keys = aObj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val o = aObj.optJSONObject(id) ?: continue
                val morphObj = o.optJSONObject("morph")
                val voiceObj = o.optJSONObject("voice")
                actors[id] = ActorDef(
                    id = id,
                    name = o.optString("name", id),
                    gender = o.optString("gender", "male"),
                    age = o.optInt("age", 28),
                    build = o.optString("build", "average"),
                    scale = o.optDouble("scale", 1.0).toFloat(),
                    hairStyle = o.optString("hairStyle", "short"),
                    outfit = o.optString("outfit", "shirt"),
                    skin = parseColorSafe(o.optString("skin"), Color.parseColor("#d49b72")),
                    hair = parseColorSafe(o.optString("hair"), Color.parseColor("#1b1614")),
                    primary = parseColorSafe(o.optString("primary"), Color.parseColor("#2f4e78")),
                    secondary = parseColorSafe(o.optString("secondary"), Color.parseColor("#1e2633")),
                    accent = parseColorSafe(o.optString("accent"), Color.parseColor("#e2e8f0")),
                    shoeColor = parseColorSafe(o.optString("shoeColor"), Color.parseColor("#14161a")),
                    irisColor = parseColorSafe(o.optString("irisColor"), Color.parseColor("#3b2314")),
                    lipColor = parseColorSafe(o.optString("lipColor"), Color.parseColor("#b56a5a")),
                    voicePitch = voiceObj?.optDouble("pitch", 1.0)?.toFloat() ?: 1.0f,
                    voiceRate = voiceObj?.optDouble("rate", 1.0)?.toFloat() ?: 1.0f,
                    morph = ActorMorph(
                        height = morphObj?.optDouble("height", 1.0)?.toFloat() ?: 1f,
                        bodyW = morphObj?.optDouble("body_w", 1.0)?.toFloat() ?: 1f,
                        shoulders = morphObj?.optDouble("shoulders", 1.0)?.toFloat() ?: 1f,
                        waist = morphObj?.optDouble("waist", 1.0)?.toFloat() ?: 1f,
                        limbs = morphObj?.optDouble("limbs", 1.0)?.toFloat() ?: 1f,
                        headSize = morphObj?.optDouble("head_size", 1.0)?.toFloat() ?: 1f,
                        faceW = morphObj?.optDouble("face_w", 1.0)?.toFloat() ?: 1f,
                        eyeSize = morphObj?.optDouble("eye_size", 1.0)?.toFloat() ?: 1f
                    ),
                    customBackHair = parsePrimitives(o.optJSONArray("customBackHair")),
                    customHair = parsePrimitives(o.optJSONArray("customHair")),
                    customFace = parsePrimitives(o.optJSONArray("customFace")),
                    customOutfit = parsePrimitives(o.optJSONArray("customOutfit")),
                    attachments = parsePrimitives(o.optJSONArray("attachments"))
                )
            }
        }

        val expressions = LinkedHashMap<String, ExpressionDef>(BuiltinRigs.defaultExpressions)
        root.optJSONObject("expressions")?.let { eObj ->
            val keys = eObj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val o = eObj.optJSONObject(id) ?: continue
                expressions[id] = ExpressionDef(
                    id = id,
                    eyeOpen = o.optDouble("eyeOpen", 1.0).toFloat(),
                    eyeSquint = o.optDouble("eyeSquint", 0.0).toFloat(),
                    browTilt = o.optDouble("browTilt", 0.0).toFloat(),
                    browLift = o.optDouble("browLift", 0.0).toFloat(),
                    mouthCurve = o.optDouble("mouthCurve", 0.0).toFloat(),
                    mouthOpen = o.optDouble("mouthOpen", 0.0).toFloat(),
                    mouthWidth = o.optDouble("mouthWidth", 1.0).toFloat(),
                    teeth = o.optBoolean("teeth", false),
                    blush = o.optDouble("blush", 0.0).toFloat(),
                    sweat = o.optBoolean("sweat", false),
                    tears = o.optBoolean("tears", false)
                )
            }
        }

        val motions = LinkedHashMap<String, MotionDef>(BuiltinRigs.defaultMotions)
        root.optJSONObject("motions")?.let { mObj ->
            val keys = mObj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val o = mObj.optJSONObject(id) ?: continue
                motions[id] = MotionDef(
                    id = id,
                    torsoLean = o.optDouble("torsoLean", 0.02).toFloat(),
                    headTilt = o.optDouble("headTilt", 0.0).toFloat(),
                    bobY = o.optDouble("bobY", 0.0).toFloat(),
                    bobAmp = o.optDouble("bobAmp", 2.2).toFloat(),
                    freq = o.optDouble("freq", 2.6).toFloat(),
                    shoulderL = o.optDouble("shoulderL", 0.16).toFloat(),
                    elbowL = o.optDouble("elbowL", -0.18).toFloat(),
                    shoulderR = o.optDouble("shoulderR", -0.16).toFloat(),
                    elbowR = o.optDouble("elbowR", -0.22).toFloat(),
                    hipL = o.optDouble("hipL", 0.02).toFloat(),
                    kneeL = o.optDouble("kneeL", 0.02).toFloat(),
                    hipR = o.optDouble("hipR", -0.02).toFloat(),
                    kneeR = o.optDouble("kneeR", 0.02).toFloat(),
                    ampArmL = o.optDouble("ampArmL", 0.04).toFloat(),
                    ampArmR = o.optDouble("ampArmR", 0.06).toFloat(),
                    ampLegL = o.optDouble("ampLegL", 0.0).toFloat(),
                    shiver = o.optDouble("shiver", 0.0).toFloat()
                )
            }
        }

        val shots = ArrayList<ShotDef>()
        val shotsArr = root.optJSONArray("shots")
        if (shotsArr != null) {
            for (i in 0 until shotsArr.length()) {
                val so = shotsArr.optJSONObject(i) ?: continue
                val camObj = so.optJSONObject("camera")
                val tcObj = so.optJSONObject("title_card")
                val fxArr = so.optJSONArray("fx")
                val fxList = ArrayList<String>()
                if (fxArr != null) {
                    for (k in 0 until fxArr.length()) {
                        fxArr.optString(k).takeIf { it.isNotBlank() }?.let { fxList.add(it) }
                    }
                }
                val castArr = so.optJSONArray("cast")
                val castList = ArrayList<CastMember>()
                if (castArr != null) {
                    for (j in 0 until castArr.length()) {
                        val co = castArr.optJSONObject(j) ?: continue
                        val x0 = co.optDouble("x", 0.5).toFloat()
                        val y0 = co.optDouble("y", 0.84).toFloat()
                        val beatsList = ArrayList<BeatDef>()
                        val bArr = co.optJSONArray("beats")
                        if (bArr != null) {
                            for (b in 0 until bArr.length()) {
                                val bo = bArr.optJSONObject(b) ?: continue
                                beatsList.add(
                                    BeatDef(
                                        at = bo.optDouble("at", 1.5).toFloat(),
                                        view = bo.optString("view", ""),
                                        motion = bo.optString("motion", ""),
                                        expression = bo.optString("expression", ""),
                                        handPose = bo.optString("hand_pose", ""),
                                        lookAt = bo.optString("look_at", ""),
                                        vfx = bo.optString("vfx", ""),
                                        talking = if (bo.has("talking")) bo.optBoolean("talking") else null
                                    )
                                )
                            }
                        }
                        castList.add(
                            CastMember(
                                actor = co.optString("actor", actors.keys.firstOrNull() ?: "actor_1"),
                                x = x0,
                                x1 = co.optDouble("x1", x0.toDouble()).toFloat(),
                                y = y0,
                                y1 = co.optDouble("y1", y0.toDouble()).toFloat(),
                                z = co.optDouble("z", 0.0).toFloat(),
                                scale1 = co.optDouble("scale1", 1.0).toFloat(),
                                autoWalk = co.optBoolean("autoWalk", true),
                                posture = co.optString("posture", "stand"),
                                view = co.optString("view", "three_quarter"),
                                facing = if (co.optInt("facing", 1) < 0) -1 else 1,
                                motion = co.optString("motion", "idle"),
                                expression = co.optString("expression", "neutral"),
                                handPose = co.optString("hand_pose", "open"),
                                lookAt = co.optString("look_at", ""),
                                vfx = co.optString("vfx", ""),
                                bubble = co.optString("bubble", ""),
                                bubbleText = co.optString("bubble_text", ""),
                                talking = co.optBoolean("talking", false),
                                beats = beatsList.sortedBy { it.at }
                            )
                        )
                    }
                }
                shots.add(
                    ShotDef(
                        id = so.optString("id", "shot_${i + 1}"),
                        scene = so.optString("scene", scenes.keys.first()),
                        palette = so.optString("palette", palettes.keys.first()),
                        duration = so.optDouble("duration", 4.0).toFloat().coerceIn(0.6f, 60f),
                        transitionIn = so.optString("transition_in", "cut"),
                        grade = so.optString("grade", "warm_storybook"),
                        bloom = so.optDouble("bloom", 0.2).toFloat(),
                        vignette = so.optDouble("vignette", 0.36).toFloat(),
                        rimSide = so.optString("rim_side", "right"),
                        rimColor = so.optString("rim_color").takeIf { it.isNotBlank() }?.let { parseColorSafe(it, Color.CYAN) },
                        practicalLight = so.optString("practical_light", ""),
                        fx = fxList,
                        camera = CameraDef(
                            shotType = camObj?.optString("shot_type", "wide") ?: "wide",
                            focus = camObj?.optString("focus", "") ?: "",
                            zoom0 = camObj?.optDouble("zoom0", 1.0)?.toFloat() ?: 1.0f,
                            zoom1 = camObj?.optDouble("zoom1", 1.05)?.toFloat() ?: 1.05f,
                            zoomEase = camObj?.optString("zoom_ease", "ease_in_out") ?: "ease_in_out",
                            camFeel = camObj?.optString("cam_feel", "steady") ?: "steady",
                            tilt = camObj?.optDouble("tilt", 0.0)?.toFloat() ?: 0f,
                            shake = camObj?.optDouble("shake", 0.0)?.toFloat() ?: 0f
                        ),
                        speaker = so.optString("speaker", ""),
                        ttsText = so.optString("tts_text", ""),
                        caption = so.optString("caption", ""),
                        titleCardText = tcObj?.optString("text", "") ?: "",
                        titleCardSub = tcObj?.optString("sub", "") ?: "",
                        titleCardStyle = tcObj?.optString("style", "center") ?: "center",
                        cinemaLook = so.optString("cinema_look", ""),
                        driverPov = so.optBoolean("driver_pov", false),
                        storyInsert = so.optJSONObject("story_insert")?.let { io ->
                            val lArr = io.optJSONArray("lines")
                            val lines = ArrayList<String>()
                            if (lArr != null) {
                                for (li in 0 until lArr.length()) {
                                    lArr.optString(li).takeIf { it.isNotBlank() }?.let { lines.add(it) }
                                }
                            }
                            StoryInsertDef(
                                type = io.optString("type", "none"),
                                title = io.optString("title", ""),
                                subtitle = io.optString("subtitle", ""),
                                lines = lines
                            )
                        },
                        comicSfx = so.optJSONObject("comic_sfx")?.let { sx ->
                            ComicSfxDef(
                                text = sx.optString("text", ""),
                                x = sx.optDouble("x", 0.5).toFloat(),
                                y = sx.optDouble("y", 0.28).toFloat(),
                                scale = sx.optDouble("scale", 1.0).toFloat(),
                                angle = sx.optDouble("angle", -10.0).toFloat(),
                                color = parseColorSafe(sx.optString("color"), Color.parseColor("#FACC15")),
                                bgColor = parseColorSafe(sx.optString("bgColor"), Color.parseColor("#EF4444"))
                            )
                        },
                        cast = castList
                    )
                )
            }
        }

        KathaProject(
            title = title,
            aspect = aspect,
            fps = fps,
            palettes = palettes,
            scenes = scenes,
            actors = actors,
            expressions = expressions,
            motions = motions,
            shots = shots
        )
    }

    private fun parseScene(id: String, obj: JSONObject): SceneDef {
        val anglesMap = LinkedHashMap<String, SceneDef>()
        obj.optJSONObject("angles")?.let { aObj ->
            val keys = aObj.keys()
            while (keys.hasNext()) {
                val angleName = keys.next()
                val ao = aObj.optJSONObject(angleName) ?: continue
                anglesMap[angleName] = parseScene("${id}_$angleName", ao)
            }
        }
        return SceneDef(
            id = id,
            floorY = obj.optDouble("floorY", 860.0).toFloat(),
            floorGrad = parseColorList(obj.optJSONArray("floorGrad"), listOf(Color.parseColor("#1e293b"), Color.parseColor("#0f172a"))),
            bg = parsePrimitives(obj.optJSONArray("bg")),
            fg = parsePrimitives(obj.optJSONArray("fg")),
            angles = anglesMap
        )
    }

    private fun parsePrimitives(arr: JSONArray?): List<PrimitiveDef> {
        if (arr == null) return emptyList()
        val list = ArrayList<PrimitiveDef>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(parsePrimitive(o))
        }
        return list
    }

    private fun parsePrimitive(o: JSONObject): PrimitiveDef {
        val anim = o.optJSONObject("anim")
        val ptsArr = o.optJSONArray("pts")
        val pts = ArrayList<Pair<Float, Float>>()
        if (ptsArr != null) {
            for (i in 0 until ptsArr.length()) {
                val pair = ptsArr.optJSONArray(i) ?: continue
                if (pair.length() >= 2) {
                    pts.add(pair.optDouble(0).toFloat() to pair.optDouble(1).toFloat())
                }
            }
        }
        val fillStr = o.optString("fill")
        val strokeStr = o.optString("stroke")
        val colorStr = o.optString("color")
        return PrimitiveDef(
            type = o.optString("type", "rect"),
            bone = o.optString("bone", ""),
            x = o.optDouble("x", 0.0).toFloat(),
            y = o.optDouble("y", 0.0).toFloat(),
            w = o.optDouble("w", 0.0).toFloat(),
            h = o.optDouble("h", 0.0).toFloat(),
            r = o.optDouble("r", 0.0).toFloat(),
            rx = o.optDouble("rx", 0.0).toFloat(),
            ry = o.optDouble("ry", 0.0).toFloat(),
            x1 = o.optDouble("x1", 0.0).toFloat(),
            y1 = o.optDouble("y1", 0.0).toFloat(),
            x2 = o.optDouble("x2", 0.0).toFloat(),
            y2 = o.optDouble("y2", 0.0).toFloat(),
            fill = if (fillStr.isNotBlank() && fillStr != "none") parseColorSafe(fillStr, Color.DKGRAY) else null,
            grad = parseColorList(o.optJSONArray("grad"), emptyList()),
            stroke = if (strokeStr.isNotBlank() && strokeStr != "none") parseColorSafe(strokeStr, Color.BLACK) else null,
            lw = o.optDouble("lw", 2.0).toFloat(),
            alpha = o.optDouble("alpha", 1.0).toFloat().coerceIn(0f, 1f),
            color = if (colorStr.isNotBlank()) parseColorSafe(colorStr, Color.WHITE) else null,
            text = o.optString("text", ""),
            size = o.optDouble("size", 28.0).toFloat(),
            pathData = o.optString("d", ""),
            pts = pts,
            animProp = anim?.optString("prop", "") ?: "",
            animFreq = anim?.optDouble("freq", 4.0)?.toFloat() ?: 4f,
            animAmp = anim?.optDouble("amp", 0.08)?.toFloat() ?: 0.08f,
            animSpeed = anim?.optDouble("speed", 400.0)?.toFloat() ?: 400f,
            repeatCount = o.optInt("count", 0),
            repeatStartX = o.optDouble("startX", 0.0).toFloat(),
            repeatStepX = o.optDouble("stepX", 100.0).toFloat(),
            repeatVarY = o.optDouble("varY", 0.0).toFloat(),
            template = o.optJSONObject("template")?.let { parsePrimitive(it) }
        )
    }

    private fun parseColorList(arr: JSONArray?, fallback: List<Int>): List<Int> {
        if (arr == null || arr.length() == 0) return fallback
        val list = ArrayList<Int>(arr.length())
        for (i in 0 until arr.length()) {
            list.add(parseColorSafe(arr.optString(i), Color.DKGRAY))
        }
        return list
    }

    fun parseColorSafe(raw: String?, fallback: Int): Int {
        if (raw.isNullOrBlank()) return fallback
        val s = raw.trim()
        if (s.startsWith("rgba(") || s.startsWith("rgb(")) {
            val nums = s.substringAfter("(").substringBefore(")").split(",").mapNotNull { it.trim().toFloatOrNull() }
            if (nums.size >= 3) {
                val r = nums[0].toInt().coerceIn(0, 255)
                val g = nums[1].toInt().coerceIn(0, 255)
                val b = nums[2].toInt().coerceIn(0, 255)
                val a = if (nums.size >= 4) (nums[3] * 255f).toInt().coerceIn(0, 255) else 255
                return Color.argb(a, r, g, b)
            }
        }
        return runCatching { Color.parseColor(s) }.getOrDefault(fallback)
    }

    fun colorToHex(color: Int): String {
        val a = Color.alpha(color)
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        return if (a < 255) {
            "rgba($r,$g,$b,${"%.2f".format(a / 255f)})"
        } else {
            String.format("#%02x%02x%02x", r, g, b)
        }
    }
}

object KathaJsonSerializer {
    fun toJson(project: KathaProject): String {
        val root = JSONObject()
        root.put("title", project.title)
        root.put("aspect", project.aspect)
        root.put("fps", project.fps)

        val palObj = JSONObject()
        project.palettes.forEach { (id, p) ->
            palObj.put(id, JSONObject().apply {
                put("sky", JSONArray(p.sky.map { KathaJsonParser.colorToHex(it) }))
                put("rimCool", KathaJsonParser.colorToHex(p.rimCool))
                put("rimWarm", KathaJsonParser.colorToHex(p.rimWarm))
                put("tint", KathaJsonParser.colorToHex(p.tint))
                put("vignette", p.vignette.toDouble())
            })
        }
        root.put("palettes", palObj)

        val scenesObj = JSONObject()
        project.scenes.forEach { (id, sc) -> scenesObj.put(id, sceneToJson(sc)) }
        root.put("scenes", scenesObj)

        val actorsObj = JSONObject()
        project.actors.forEach { (id, a) ->
            actorsObj.put(id, JSONObject().apply {
                put("name", a.name)
                put("gender", a.gender)
                put("age", a.age)
                put("build", a.build)
                put("scale", a.scale.toDouble())
                put("hairStyle", a.hairStyle)
                put("outfit", a.outfit)
                put("skin", KathaJsonParser.colorToHex(a.skin))
                put("hair", KathaJsonParser.colorToHex(a.hair))
                put("primary", KathaJsonParser.colorToHex(a.primary))
                put("secondary", KathaJsonParser.colorToHex(a.secondary))
                put("accent", KathaJsonParser.colorToHex(a.accent))
                put("shoeColor", KathaJsonParser.colorToHex(a.shoeColor))
                put("irisColor", KathaJsonParser.colorToHex(a.irisColor))
                put("lipColor", KathaJsonParser.colorToHex(a.lipColor))
                put("voice", JSONObject().apply {
                    put("pitch", a.voicePitch.toDouble())
                    put("rate", a.voiceRate.toDouble())
                })
                if (a.customBackHair.isNotEmpty()) put("customBackHair", primitivesToJson(a.customBackHair))
                if (a.customHair.isNotEmpty()) put("customHair", primitivesToJson(a.customHair))
                if (a.customFace.isNotEmpty()) put("customFace", primitivesToJson(a.customFace))
                if (a.customOutfit.isNotEmpty()) put("customOutfit", primitivesToJson(a.customOutfit))
                if (a.attachments.isNotEmpty()) put("attachments", primitivesToJson(a.attachments))
            })
        }
        root.put("actors", actorsObj)

        val shotsArr = JSONArray()
        project.shots.forEach { s ->
            shotsArr.put(JSONObject().apply {
                put("id", s.id)
                put("scene", s.scene)
                put("palette", s.palette)
                put("duration", s.duration.toDouble())
                put("transition_in", s.transitionIn)
                put("grade", s.grade)
                put("bloom", s.bloom.toDouble())
                put("vignette", s.vignette.toDouble())
                put("rim_side", s.rimSide)
                s.rimColor?.let { put("rim_color", KathaJsonParser.colorToHex(it)) }
                if (s.practicalLight.isNotBlank()) put("practical_light", s.practicalLight)
                if (s.fx.isNotEmpty()) put("fx", JSONArray(s.fx))
                put("camera", JSONObject().apply {
                    put("shot_type", s.camera.shotType)
                    if (s.camera.focus.isNotBlank()) put("focus", s.camera.focus)
                    put("zoom0", s.camera.zoom0.toDouble())
                    put("zoom1", s.camera.zoom1.toDouble())
                    put("zoom_ease", s.camera.zoomEase)
                    put("cam_feel", s.camera.camFeel)
                    put("tilt", s.camera.tilt.toDouble())
                    put("shake", s.camera.shake.toDouble())
                })
                put("speaker", s.speaker)
                put("tts_text", s.ttsText)
                put("caption", s.caption)
                if (s.titleCardText.isNotBlank() || s.titleCardSub.isNotBlank()) {
                    put("title_card", JSONObject().apply {
                        put("text", s.titleCardText)
                        put("sub", s.titleCardSub)
                        put("style", s.titleCardStyle)
                    })
                }
                if (s.cinemaLook.isNotBlank()) put("cinema_look", s.cinemaLook)
                if (s.driverPov) put("driver_pov", true)
                s.storyInsert?.takeIf { it.type.isNotBlank() && it.type != "none" }?.let { ins ->
                    put("story_insert", JSONObject().apply {
                        put("type", ins.type)
                        put("title", ins.title)
                        put("subtitle", ins.subtitle)
                        if (ins.lines.isNotEmpty()) put("lines", JSONArray(ins.lines))
                    })
                }
                s.comicSfx?.takeIf { it.text.isNotBlank() }?.let { sfx ->
                    put("comic_sfx", JSONObject().apply {
                        put("text", sfx.text)
                        put("x", sfx.x.toDouble())
                        put("y", sfx.y.toDouble())
                        put("scale", sfx.scale.toDouble())
                        put("angle", sfx.angle.toDouble())
                        put("color", KathaJsonParser.colorToHex(sfx.color))
                        put("bgColor", KathaJsonParser.colorToHex(sfx.bgColor))
                    })
                }
                val cArr = JSONArray()
                s.cast.forEach { c ->
                    cArr.put(JSONObject().apply {
                        put("actor", c.actor)
                        put("x", c.x.toDouble())
                        put("x1", c.x1.toDouble())
                        put("y", c.y.toDouble())
                        put("y1", c.y1.toDouble())
                        put("z", c.z.toDouble())
                        put("scale1", c.scale1.toDouble())
                        put("autoWalk", c.autoWalk)
                        put("posture", c.posture)
                        put("view", c.view)
                        put("facing", c.facing)
                        put("motion", c.motion)
                        put("expression", c.expression)
                        put("hand_pose", c.handPose)
                        if (c.lookAt.isNotBlank()) put("look_at", c.lookAt)
                        if (c.vfx.isNotBlank()) put("vfx", c.vfx)
                        if (c.bubble.isNotBlank()) put("bubble", c.bubble)
                        if (c.bubbleText.isNotBlank()) put("bubble_text", c.bubbleText)
                        put("talking", c.talking)
                        if (c.beats.isNotEmpty()) {
                            val bArr = JSONArray()
                            c.beats.forEach { b ->
                                bArr.put(JSONObject().apply {
                                    put("at", b.at.toDouble())
                                    if (b.view.isNotBlank()) put("view", b.view)
                                    if (b.motion.isNotBlank()) put("motion", b.motion)
                                    if (b.expression.isNotBlank()) put("expression", b.expression)
                                    if (b.handPose.isNotBlank()) put("hand_pose", b.handPose)
                                    if (b.lookAt.isNotBlank()) put("look_at", b.lookAt)
                                    if (b.vfx.isNotBlank()) put("vfx", b.vfx)
                                    b.talking?.let { put("talking", it) }
                                })
                            }
                            put("beats", bArr)
                        }
                    })
                }
                put("cast", cArr)
            })
        }
        root.put("shots", shotsArr)
        return root.toString(2)
    }

    private fun sceneToJson(sc: SceneDef): JSONObject = JSONObject().apply {
        put("floorY", sc.floorY.toDouble())
        put("floorGrad", JSONArray(sc.floorGrad.map { KathaJsonParser.colorToHex(it) }))
        put("bg", primitivesToJson(sc.bg))
        put("fg", primitivesToJson(sc.fg))
        if (sc.angles.isNotEmpty()) {
            val aObj = JSONObject()
            sc.angles.forEach { (k, v) -> aObj.put(k, sceneToJson(v)) }
            put("angles", aObj)
        }
    }

    private fun primitivesToJson(list: List<PrimitiveDef>): JSONArray {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("type", p.type)
                if (p.bone.isNotBlank()) put("bone", p.bone)
                if (p.x != 0f) put("x", p.x.toDouble())
                if (p.y != 0f) put("y", p.y.toDouble())
                if (p.w != 0f) put("w", p.w.toDouble())
                if (p.h != 0f) put("h", p.h.toDouble())
                if (p.r != 0f) put("r", p.r.toDouble())
                if (p.rx != 0f) put("rx", p.rx.toDouble())
                if (p.ry != 0f) put("ry", p.ry.toDouble())
                if (p.x1 != 0f) put("x1", p.x1.toDouble())
                if (p.y1 != 0f) put("y1", p.y1.toDouble())
                if (p.x2 != 0f) put("x2", p.x2.toDouble())
                if (p.y2 != 0f) put("y2", p.y2.toDouble())
                p.fill?.let { put("fill", KathaJsonParser.colorToHex(it)) }
                if (p.grad.isNotEmpty()) put("grad", JSONArray(p.grad.map { KathaJsonParser.colorToHex(it) }))
                p.stroke?.let { put("stroke", KathaJsonParser.colorToHex(it)) }
                if (p.lw != 2f) put("lw", p.lw.toDouble())
                if (p.alpha != 1f) put("alpha", p.alpha.toDouble())
                p.color?.let { put("color", KathaJsonParser.colorToHex(it)) }
                if (p.text.isNotBlank()) put("text", p.text)
                if (p.size != 28f) put("size", p.size.toDouble())
                if (p.pathData.isNotBlank()) put("d", p.pathData)
                if (p.pts.isNotEmpty()) {
                    val pa = JSONArray()
                    p.pts.forEach { (px, py) -> pa.put(JSONArray(listOf(px.toDouble(), py.toDouble()))) }
                    put("pts", pa)
                }
            })
        }
        return arr
    }
}

object DemoStory {
    val defaultJson: String = """
{
  "title": "The Midnight Lantern",
  "aspect": "16:9",
  "fps": 30,
  "palettes": {
    "midnight_warm": {
      "sky": ["#080d1a", "#13203d", "#243656"],
      "rimCool": "#7dd3fc",
      "rimWarm": "#f59e0b",
      "tint": "rgba(12,18,34,0.16)",
      "vignette": 0.42
    },
    "golden_courtyard": {
      "sky": ["#2a1810", "#6e381c", "#c87832"],
      "rimCool": "#fde68a",
      "rimWarm": "#fb923c",
      "tint": "rgba(40,20,8,0.12)",
      "vignette": 0.34
    }
  },
  "scenes": {
    "old_veranda": {
      "floorY": 860,
      "floorGrad": ["#27222b", "#141118"],
      "bg": [
        { "type": "rect", "x": 0, "y": 540, "w": 1920, "h": 320, "grad": ["#1e263b", "#141a29"] },
        { "type": "circle", "x": 1520, "y": 210, "r": 76, "fill": "#fef3c7", "alpha": 0.92 },
        { "type": "glow", "x": 1520, "y": 210, "r": 250, "color": "#fde68a", "alpha": 0.25 },
        { "type": "round_rect", "x": 220, "y": 240, "w": 460, "h": 420, "r": 16, "fill": "#0f172a", "stroke": "#334155", "lw": 6 },
        { "type": "line", "x1": 450, "y1": 240, "x2": 450, "y2": 660, "stroke": "#334155", "lw": 6 },
        { "type": "line", "x1": 220, "y1": 450, "x2": 680, "y2": 450, "stroke": "#334155", "lw": 6 },
        { "type": "poly", "pts": [[240,660],[660,660],[820,860],[120,860]], "fill": "#fde68a", "alpha": 0.08 },
        { "type": "round_rect", "x": 920, "y": 320, "w": 36, "h": 540, "r": 8, "fill": "#2c221e", "stroke": "#0b0d12", "lw": 3 },
        { "type": "circle", "x": 938, "y": 360, "r": 26, "fill": "#fbbf24", "stroke": "#0b0d12", "lw": 3 },
        { "type": "glow", "x": 938, "y": 360, "r": 260, "color": "#f59e0b", "alpha": 0.34, "anim": { "prop": "flicker", "freq": 8, "amp": 0.08 } },
        { "type": "ellipse", "x": 680, "y": 872, "rx": 140, "ry": 22, "fill": "rgba(0,0,0,0.45)" },
        { "type": "ellipse", "x": 1240, "y": 872, "rx": 140, "ry": 22, "fill": "rgba(0,0,0,0.45)" }
      ],
      "fg": [
        { "type": "rect", "x": 0, "y": 0, "w": 110, "h": 1080, "fill": "#090b10", "alpha": 0.72 },
        { "type": "rect", "x": 1810, "y": 0, "w": 110, "h": 1080, "fill": "#090b10", "alpha": 0.72 }
      ]
    }
  },
  "actors": {
    "aarav": {
      "name": "Aarav",
      "gender": "male",
      "age": 27,
      "scale": 1.03,
      "hairStyle": "custom",
      "skin": "#c98f6b",
      "hair": "#171412",
      "primary": "#2f5282",
      "secondary": "#1c2433",
      "accent": "#e2e8f0",
      "voice": { "pitch": 0.94, "rate": 1.0 },
      "customHair": [
        { "type": "path", "d": "M -26 -14 Q -18 -42 6 -40 Q 28 -36 26 -12 Q 10 -22 -6 -20 Q -18 -22 -26 -14 Z", "fill": "#171412", "stroke": "#0b0d12", "lw": 2 }
      ],
      "customOutfit": [
        { "type": "poly", "pts": [[-12,-92],[0,-66],[12,-92]], "fill": "#e2e8f0", "stroke": "#0b0d12", "lw": 2 }
      ],
      "attachments": [
        { "bone": "handR", "type": "round_rect", "x": -8, "y": -6, "w": 16, "h": 28, "r": 4, "fill": "#0f172a", "stroke": "#38bdf8", "lw": 2 }
      ]
    },
    "meera": {
      "name": "Meera",
      "gender": "female",
      "age": 25,
      "scale": 0.97,
      "hairStyle": "custom",
      "skin": "#d6a07d",
      "hair": "#1b1412",
      "primary": "#9f2b4b",
      "secondary": "#3b1725",
      "accent": "#fde68a",
      "voice": { "pitch": 1.16, "rate": 1.02 },
      "customBackHair": [
        { "type": "path", "d": "M -26 -10 Q -34 18 -26 48 L 26 48 Q 34 18 26 -10 Z", "fill": "#1b1412", "stroke": "#0b0d12", "lw": 2 }
      ],
      "customHair": [
        { "type": "path", "d": "M -25 -14 Q -14 -40 12 -38 Q 26 -30 25 -12 Q 8 -24 -10 -22 Z", "fill": "#1b1412", "stroke": "#0b0d12", "lw": 2 }
      ],
      "customOutfit": [
        { "type": "poly", "pts": [[-22,-88],[22,-88],[10,-32],[-16,-32]], "fill": "#fde68a", "alpha": 0.35 }
      ]
    }
  },
  "shots": [
    {
      "id": "shot_1",
      "scene": "old_veranda",
      "palette": "midnight_warm",
      "duration": 4.2,
      "transition_in": "fade_black",
      "grade": "midnight_thriller",
      "fx": ["dust_motes", "fireflies"],
      "camera": { "shot_type": "establishing", "zoom0": 1.0, "zoom1": 1.08, "cam_feel": "steady" },
      "speaker": "Narrator",
      "tts_text": "At midnight, the old lantern on the veranda flickered to life by itself.",
      "caption": "At midnight, the old lantern flickered to life by itself.",
      "title_card": { "text": "THE MIDNIGHT LANTERN", "sub": "KathaMotion Native — Phase 2", "style": "center" },
      "cast": [
        { "actor": "aarav", "x": 0.30, "x1": 0.38, "y": 0.84, "facing": 1, "motion": "walk", "expression": "worried", "talking": false },
        { "actor": "meera", "x": 0.66, "x1": 0.64, "y": 0.84, "facing": -1, "motion": "idle", "expression": "surprised", "look_at": "aarav", "vfx": "excl", "talking": false }
      ]
    },
    {
      "id": "shot_2",
      "scene": "old_veranda",
      "palette": "midnight_warm",
      "duration": 4.5,
      "transition_in": "dissolve",
      "grade": "midnight_thriller",
      "fx": ["dust_motes"],
      "cinema_look": "midnight_thriller",
      "story_insert": { "type": "whatsapp_chat", "title": "Unknown Number", "subtitle": "online", "lines": ["I saw you open the lockbox.", ">Who is this?!", "Leave the lantern before 1 AM."] },
      "comic_sfx": { "text": "PING!", "x": 0.28, "y": 0.24, "scale": 0.85, "angle": -12 },
      "camera": { "shot_type": "medium", "focus": "aarav", "zoom0": 1.08, "zoom1": 1.16, "cam_feel": "handheld" },
      "speaker": "Aarav",
      "tts_text": "Look at the message on my phone. Someone knows we opened the lockbox.",
      "caption": "Someone knows we opened the lockbox.",
      "cast": [
        {
          "actor": "aarav", "x": 0.40, "x1": 0.40, "y": 0.84, "facing": 1,
          "motion": "talk_gesturing", "expression": "worried", "talking": true,
          "bubble": "speech", "bubble_text": "Someone knows!",
          "beats": [
            { "at": 2.2, "motion": "point", "expression": "determined", "vfx": "shock", "talking": true }
          ]
        },
        { "actor": "meera", "x": 0.64, "x1": 0.64, "y": 0.84, "facing": -1, "motion": "think", "expression": "shocked", "look_at": "aarav", "talking": false }
      ]
    },
    {
      "id": "shot_3",
      "scene": "old_veranda",
      "palette": "golden_courtyard",
      "duration": 4.2,
      "transition_in": "whip_left",
      "grade": "warm_storybook",
      "fx": ["sunbeams", "dust_motes"],
      "camera": { "shot_type": "two_shot", "zoom0": 1.02, "zoom1": 1.12, "cam_feel": "heartbeat_zoom" },
      "speaker": "Meera",
      "tts_text": "Then we leave before sunrise. Everything we need is right here.",
      "caption": "Then we leave before sunrise.",
      "cast": [
        { "actor": "aarav", "x": 0.38, "x1": 0.38, "y": 0.84, "facing": 1, "motion": "idle", "expression": "determined", "look_at": "meera", "talking": false },
        { "actor": "meera", "x": 0.62, "x1": 0.60, "y": 0.84, "facing": -1, "motion": "talk", "expression": "determined", "talking": true, "bubble": "speech", "bubble_text": "Before sunrise!" }
      ]
    },
    {
      "id": "shot_4",
      "scene": "old_veranda",
      "palette": "midnight_warm",
      "duration": 4.0,
      "transition_in": "flash_white",
      "grade": "midnight_thriller",
      "cinema_look": "rainy_mystery",
      "driver_pov": true,
      "fx": ["rain", "lightning"],
      "story_insert": { "type": "cctv_hud", "title": "DASH-CAM 01" },
      "comic_sfx": { "text": "VROOM!", "x": 0.72, "y": 0.26, "scale": 0.9, "angle": 10 },
      "camera": { "shot_type": "wide", "zoom0": 1.0, "zoom1": 1.12, "cam_feel": "handheld" },
      "speaker": "Narrator",
      "tts_text": "They sped down the rain-slick road into the storm.",
      "caption": "They sped down the rain-slick road into the storm.",
      "cast": []
    }
  ]
}
""".trimIndent()
}
