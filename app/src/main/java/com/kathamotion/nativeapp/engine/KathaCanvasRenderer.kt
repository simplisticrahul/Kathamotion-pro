package com.kathamotion.nativeapp.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.kathamotion.nativeapp.model.ActorDef
import com.kathamotion.nativeapp.model.BuiltinRigs
import com.kathamotion.nativeapp.model.CastMember
import com.kathamotion.nativeapp.model.ExpressionDef
import com.kathamotion.nativeapp.model.KathaProject
import com.kathamotion.nativeapp.model.MotionDef
import com.kathamotion.nativeapp.model.PaletteDef
import com.kathamotion.nativeapp.model.PrimitiveDef
import com.kathamotion.nativeapp.model.SceneDef
import com.kathamotion.nativeapp.model.ShotDef
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object KathaCanvasRenderer {
    private const val WORLD_W = 1920f
    private const val WORLD_H = 1080f

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    fun findShotAtTime(project: KathaProject, timeSec: Float): Pair<ShotDef, Float>? {
        if (project.shots.isEmpty()) return null
        var acc = 0f
        for (shot in project.shots) {
            val end = acc + shot.duration
            if (timeSec < end) return shot to (timeSec - acc).coerceAtLeast(0f)
            acc = end
        }
        val last = project.shots.last()
        return last to last.duration
    }

    fun findShotIndexAtTime(project: KathaProject, timeSec: Float): Int {
        if (project.shots.isEmpty()) return 0
        var acc = 0f
        for (i in project.shots.indices) {
            val end = acc + project.shots[i].duration
            if (timeSec < end) return i
            acc = end
        }
        return project.shots.lastIndex
    }

    fun renderFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        project: KathaProject,
        timeSec: Float
    ) {
        canvas.drawColor(Color.parseColor("#0B0D12"))
        val pair = findShotAtTime(project, timeSec) ?: return
        val (shot, localT) = pair
        val normT = (localT / shot.duration.coerceAtLeast(0.1f)).coerceIn(0f, 1f)

        val palette = project.palettes[shot.palette] ?: project.palettes.values.firstOrNull() ?: PaletteDef("default")
        val baseScene = project.scenes[shot.scene] ?: project.scenes.values.firstOrNull() ?: SceneDef("default")
        val scene = baseScene.angles[shot.camera.shotType] ?: baseScene

        // Camera framing & zoom
        val easedT = applyEase(normT, shot.camera.zoomEase)
        var zoom = lerp(shot.camera.zoom0, shot.camera.zoom1, easedT)
        zoom *= shotTypeBaseZoom(shot.camera.shotType)

        var camX = WORLD_W * 0.5f
        var camY = WORLD_H * 0.5f
        var camRot = shot.camera.tilt

        // Focus actor tracking
        val focusCast = shot.cast.firstOrNull { it.actor == shot.camera.focus }
            ?: if (shot.camera.shotType in setOf("close_up", "extreme_close_up", "medium", "ots")) {
                shot.cast.firstOrNull { it.talking } ?: shot.cast.firstOrNull()
            } else null

        if (focusCast != null && shot.camera.shotType != "establishing" && shot.camera.shotType != "wide") {
            val fx = lerp(focusCast.x, focusCast.x1, normT) * WORLD_W
            val fy = lerp(focusCast.y, focusCast.y1, normT) * WORLD_H
            camX = lerp(WORLD_W * 0.5f, fx, 0.72f)
            camY = when (shot.camera.shotType) {
                "close_up", "extreme_close_up" -> (fy - 235f).coerceIn(220f, 760f)
                "medium", "ots" -> (fy - 165f).coerceIn(260f, 760f)
                else -> (fy - 110f).coerceIn(300f, 760f)
            }
        }

        // Camera feel dynamics
        when (shot.camera.camFeel) {
            "handheld" -> {
                camX += sin(timeSec * 2.1f) * 9f + cos(timeSec * 3.7f) * 4f
                camY += cos(timeSec * 1.9f) * 6f
                camRot += sin(timeSec * 1.4f) * 0.6f
            }
            "impact_shake" -> {
                val decay = (1f - (localT / 0.6f)).coerceIn(0f, 1f)
                camX += sin(timeSec * 52f) * 24f * decay
                camY += cos(timeSec * 47f) * 18f * decay
            }
            "heartbeat_zoom" -> {
                val pulse = max(0f, sin(timeSec * 5.2f))
                zoom += pulse * pulse * 0.035f
            }
            "whip_zoom" -> {
                val whip = (1f - (localT / 0.35f)).coerceIn(0f, 1f)
                zoom += whip * 0.25f
            }
        }
        if (shot.camera.shake > 0.01f) {
            camX += sin(timeSec * 44f) * 14f * shot.camera.shake
            camY += cos(timeSec * 39f) * 12f * shot.camera.shake
        }
        if (shot.camera.shotType == "dutch" && abs(camRot) < 0.5f) {
            camRot = 6.5f
        }

        // Transition-in transform offset
        val transDur = 0.45f
        val transProgress = (localT / transDur).coerceIn(0f, 1f)
        var whipOffsetX = 0f
        if (shot.transitionIn == "whip_left" && transProgress < 1f) {
            whipOffsetX = (1f - transProgress) * (1f - transProgress) * width
        } else if (shot.transitionIn == "whip_right" && transProgress < 1f) {
            whipOffsetX = -(1f - transProgress) * (1f - transProgress) * width
        }

        val scaleBase = max(width / WORLD_W, height / WORLD_H)

        canvas.save()
        if (shot.transitionIn == "wipe_left" && transProgress < 1f) {
            canvas.clipRect(0f, 0f, width * transProgress, height.toFloat())
        } else if (shot.transitionIn == "iris_wipe" && transProgress < 1f) {
            val irisPath = Path().apply {
                val maxR = kotlin.math.hypot(width.toDouble(), height.toDouble()).toFloat() * 0.65f
                addCircle(width * 0.5f, height * 0.5f, maxR * transProgress, Path.Direction.CW)
            }
            canvas.clipPath(irisPath)
        }

        canvas.translate(width * 0.5f + whipOffsetX, height * 0.5f)
        canvas.rotate(camRot)
        canvas.scale(scaleBase * zoom, scaleBase * zoom)
        canvas.translate(-camX, -camY)

        // 1. Sky + Floor
        drawSky(canvas, palette)
        drawFloor(canvas, scene)

        // 2. Background primitives
        for (p in scene.bg) {
            drawPrimitive(canvas, p, timeSec)
        }

        // 3. Cast sorted by depth z then y
        val sortedCast = shot.cast.sortedWith(compareBy<CastMember> { it.z }.thenBy { lerp(it.y, it.y1, normT) })
        for (member in sortedCast) {
            val actor = project.actors[member.actor] ?: ActorDef(id = member.actor, name = member.actor)
            drawActorRig(canvas, actor, member, project, shot, palette, normT, localT, timeSec)
        }

        // 4. Foreground parallax primitives
        for (p in scene.fg) {
            drawPrimitive(canvas, p, timeSec)
        }

        // 5. Practical lighting & atmosphere FX in world space
        drawPracticalLight(canvas, shot.practicalLight, timeSec)
        drawWorldFx(canvas, shot.fx, timeSec)

        canvas.restore()

        // 6. Screen-space color grade, tint, vignette, transitions
        drawColorGrade(canvas, width, height, shot.grade, palette, shot.vignette)
        Phase2OverlaysRenderer.renderOverlays(canvas, width, height, shot, localT, timeSec)
        drawTransitionOverlay(canvas, width, height, shot.transitionIn, transProgress)

        // 7. Title card & captions
        if (shot.titleCardText.isNotBlank() || shot.titleCardSub.isNotBlank()) {
            drawTitleCard(canvas, width, height, shot.titleCardText, shot.titleCardSub, shot.titleCardStyle, localT, shot.duration)
        }
        if (shot.caption.isNotBlank()) {
            drawCaptions(canvas, width, height, shot.speaker, shot.caption)
        }
    }

    private fun drawSky(canvas: Canvas, palette: PaletteDef) {
        val cols = if (palette.sky.size >= 2) palette.sky.toIntArray()
        else intArrayOf(Color.parseColor("#0f172a"), Color.parseColor("#1e293b"))
        fillPaint.shader = LinearGradient(0f, 0f, 0f, WORLD_H, cols, null, Shader.TileMode.CLAMP)
        fillPaint.alpha = 255
        canvas.drawRect(0f, 0f, WORLD_W, WORLD_H, fillPaint)
        fillPaint.shader = null
    }

    private fun drawFloor(canvas: Canvas, scene: SceneDef) {
        val cols = if (scene.floorGrad.size >= 2) scene.floorGrad.toIntArray()
        else intArrayOf(Color.parseColor("#1e293b"), Color.parseColor("#0f172a"))
        fillPaint.shader = LinearGradient(0f, scene.floorY, 0f, WORLD_H, cols, null, Shader.TileMode.CLAMP)
        fillPaint.alpha = 255
        canvas.drawRect(0f, scene.floorY, WORLD_W, WORLD_H, fillPaint)
        fillPaint.shader = null
    }

    private fun drawPrimitive(canvas: Canvas, p: PrimitiveDef, t: Float, xOffset: Float = 0f, yOffset: Float = 0f) {
        var alpha = p.alpha
        if (p.animProp == "flicker" || p.animProp == "alpha") {
            alpha = (alpha + sin(t * p.animFreq) * p.animAmp).coerceIn(0.02f, 1f)
        }
        val aInt = (alpha * 255f).toInt().coerceIn(0, 255)

        when (p.type) {
            "repeat" -> {
                val tpl = p.template ?: return
                val count = p.repeatCount.coerceIn(1, 48)
                for (i in 0 until count) {
                    val rx = p.repeatStartX + i * p.repeatStepX
                    var ry = ((i * 73) % max(1, p.repeatVarY.toInt().coerceAtLeast(1))).toFloat()
                    if (p.animProp == "rain") {
                        ry = (ry + t * p.animSpeed) % WORLD_H
                    }
                    drawPrimitive(canvas, tpl, t, xOffset + rx, yOffset + ry)
                }
            }
            "rect", "round_rect" -> {
                val rect = RectF(p.x + xOffset, p.y + yOffset, p.x + xOffset + p.w, p.y + yOffset + p.h)
                if (p.grad.size >= 2) {
                    fillPaint.shader = LinearGradient(rect.left, rect.top, rect.left, rect.bottom, p.grad.toIntArray(), null, Shader.TileMode.CLAMP)
                    fillPaint.alpha = aInt
                    if (p.type == "round_rect") canvas.drawRoundRect(rect, p.r, p.r, fillPaint)
                    else canvas.drawRect(rect, fillPaint)
                    fillPaint.shader = null
                } else if (p.fill != null) {
                    fillPaint.color = applyAlpha(p.fill, aInt)
                    if (p.type == "round_rect") canvas.drawRoundRect(rect, p.r, p.r, fillPaint)
                    else canvas.drawRect(rect, fillPaint)
                }
                if (p.stroke != null) {
                    strokePaint.color = applyAlpha(p.stroke, aInt)
                    strokePaint.strokeWidth = p.lw
                    strokePaint.pathEffect = null
                    if (p.type == "round_rect") canvas.drawRoundRect(rect, p.r, p.r, strokePaint)
                    else canvas.drawRect(rect, strokePaint)
                }
            }
            "circle" -> {
                val cx = p.x + xOffset
                val cy = p.y + yOffset
                if (p.fill != null) {
                    fillPaint.color = applyAlpha(p.fill, aInt)
                    canvas.drawCircle(cx, cy, p.r, fillPaint)
                }
                if (p.stroke != null) {
                    strokePaint.color = applyAlpha(p.stroke, aInt)
                    strokePaint.strokeWidth = p.lw
                    strokePaint.pathEffect = null
                    canvas.drawCircle(cx, cy, p.r, strokePaint)
                }
            }
            "ellipse" -> {
                val rect = RectF(p.x + xOffset - p.rx, p.y + yOffset - p.ry, p.x + xOffset + p.rx, p.y + yOffset + p.ry)
                if (p.fill != null) {
                    fillPaint.color = applyAlpha(p.fill, aInt)
                    canvas.drawOval(rect, fillPaint)
                }
                if (p.stroke != null) {
                    strokePaint.color = applyAlpha(p.stroke, aInt)
                    strokePaint.strokeWidth = p.lw
                    strokePaint.pathEffect = null
                    canvas.drawOval(rect, strokePaint)
                }
            }
            "glow" -> {
                val cx = p.x + xOffset
                val cy = p.y + yOffset
                val r = p.r.coerceAtLeast(10f)
                val baseCol = p.color ?: p.fill ?: Color.YELLOW
                fillPaint.shader = RadialGradient(
                    cx, cy, r,
                    intArrayOf(applyAlpha(baseCol, aInt), applyAlpha(baseCol, 0)),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, r, fillPaint)
                fillPaint.shader = null
            }
            "poly" -> {
                if (p.pts.size >= 3) {
                    val path = Path()
                    path.moveTo(p.pts[0].first + xOffset, p.pts[0].second + yOffset)
                    for (i in 1 until p.pts.size) {
                        path.lineTo(p.pts[i].first + xOffset, p.pts[i].second + yOffset)
                    }
                    path.close()
                    if (p.fill != null) {
                        fillPaint.color = applyAlpha(p.fill, aInt)
                        canvas.drawPath(path, fillPaint)
                    }
                    if (p.stroke != null) {
                        strokePaint.color = applyAlpha(p.stroke, aInt)
                        strokePaint.strokeWidth = p.lw
                        strokePaint.pathEffect = null
                        canvas.drawPath(path, strokePaint)
                    }
                }
            }
            "line", "dashed_line" -> {
                strokePaint.color = applyAlpha(p.stroke ?: p.color ?: Color.WHITE, aInt)
                strokePaint.strokeWidth = p.lw
                strokePaint.pathEffect = if (p.type == "dashed_line") DashPathEffect(floatArrayOf(14f, 10f), 0f) else null
                canvas.drawLine(p.x1 + xOffset, p.y1 + yOffset, p.x2 + xOffset, p.y2 + yOffset, strokePaint)
                strokePaint.pathEffect = null
            }
            "path" -> {
                if (p.pathData.isNotBlank()) {
                    val path = SvgPathParser.parse(p.pathData)
                    canvas.save()
                    if (xOffset != 0f || yOffset != 0f) canvas.translate(xOffset, yOffset)
                    if (p.fill != null) {
                        fillPaint.color = applyAlpha(p.fill, aInt)
                        canvas.drawPath(path, fillPaint)
                    }
                    if (p.stroke != null) {
                        strokePaint.color = applyAlpha(p.stroke, aInt)
                        strokePaint.strokeWidth = p.lw
                        strokePaint.pathEffect = null
                        canvas.drawPath(path, strokePaint)
                    }
                    canvas.restore()
                }
            }
            "text" -> {
                textPaint.color = applyAlpha(p.color ?: p.fill ?: Color.WHITE, aInt)
                textPaint.textSize = p.size
                textPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(p.text, p.x + xOffset, p.y + yOffset, textPaint)
            }
        }
    }

    private fun drawActorRig(
        canvas: Canvas,
        actor: ActorDef,
        member: CastMember,
        project: KathaProject,
        shot: ShotDef,
        palette: PaletteDef,
        normT: Float,
        localT: Float,
        timeSec: Float
    ) {
        // Resolve active mid-shot beat
        var activeMotionId = member.motion
        var activeExprId = member.expression
        var activeVfx = member.vfx
        var activeTalking = member.talking
        var activeLookAt = member.lookAt
        for (beat in member.beats) {
            if (localT >= beat.at) {
                if (beat.motion.isNotBlank()) activeMotionId = beat.motion
                if (beat.expression.isNotBlank()) activeExprId = beat.expression
                if (beat.vfx.isNotBlank()) activeVfx = beat.vfx
                if (beat.lookAt.isNotBlank()) activeLookAt = beat.lookAt
                beat.talking?.let { activeTalking = it }
            }
        }

        val isMoving = member.autoWalk && (abs(member.x1 - member.x) > 0.015f || abs(member.y1 - member.y) > 0.015f)
        val motion = project.motions[activeMotionId]
            ?: BuiltinRigs.defaultMotions[activeMotionId]
            ?: if (isMoving) BuiltinRigs.defaultMotions["walk"]!! else MotionDef()
        val expr = project.expressions[activeExprId]
            ?: BuiltinRigs.defaultExpressions[activeExprId]
            ?: ExpressionDef()

        val worldX = lerp(member.x, member.x1, normT) * WORLD_W
        val worldY = lerp(member.y, member.y1, normT) * WORLD_H
        val finalScale = actor.scale * lerp(1.0f, member.scale1, normT) * 2.15f * actor.morph.height

        val phase = timeSec * motion.freq
        val breathBob = sin(phase) * motion.bobAmp
        val sitOffset = if (member.posture == "sit") 42f else motion.bobY
        val shiverX = if (motion.shiver > 0f) sin(timeSec * 45f) * motion.shiver else 0f

        val walkStride = if (isMoving || activeMotionId == "walk") sin(timeSec * 6.2f) * 0.45f else sin(phase) * motion.ampLegL
        val armSwingL = sin(phase) * motion.ampArmL + (if (isMoving) -walkStride * 0.6f else 0f)
        val armSwingR = cos(phase * 1.15f) * motion.ampArmR + (if (isMoving) walkStride * 0.6f else 0f)

        val ink = Color.parseColor("#0B0D12")
        val rimCol = shot.rimColor ?: palette.rimCool

        canvas.save()
        canvas.translate(worldX + shiverX, worldY)
        canvas.scale(member.facing.toFloat() * finalScale, finalScale)

        // Ground contact shadow
        fillPaint.color = Color.argb(105, 0, 0, 0)
        canvas.drawOval(RectF(-34f, -8f, 34f, 10f), fillPaint)

        // Move up by sitOffset + breathBob for upper body / hips
        val hipY = -74f + sitOffset + breathBob
        val torsoTopY = hipY - 76f
        val headY = torsoTopY - 34f

        // --- LEGS ---
        drawLimb(
            canvas, -11f, hipY,
            angle1 = motion.hipL + walkStride,
            angle2 = motion.kneeL,
            len1 = 38f, len2 = 38f,
            width = 13f * actor.morph.limbs,
            col1 = actor.secondary, col2 = actor.secondary,
            endColor = actor.shoeColor, ink = ink
        )
        drawLimb(
            canvas, 11f, hipY,
            angle1 = motion.hipR - walkStride,
            angle2 = motion.kneeR,
            len1 = 38f, len2 = 38f,
            width = 13f * actor.morph.limbs,
            col1 = actor.secondary, col2 = actor.secondary,
            endColor = actor.shoeColor, ink = ink
        )

        // --- TORSO + ARMS + HEAD (with torsoLean) ---
        canvas.save()
        canvas.translate(0f, hipY)
        canvas.rotate(Math.toDegrees(motion.torsoLean.toDouble()).toFloat())

        // Back arm (Left)
        val handLPos = drawLimb(
            canvas, -21f * actor.morph.shoulders, -68f,
            angle1 = motion.shoulderL + armSwingL,
            angle2 = motion.elbowL,
            len1 = 32f, len2 = 30f,
            width = 10.5f * actor.morph.limbs,
            col1 = actor.primary, col2 = actor.skin,
            endColor = actor.skin, ink = ink
        )

        // Torso body
        val torsoW = 24f * actor.morph.bodyW
        val torsoRect = RectF(-torsoW, -76f, torsoW, 6f)
        fillPaint.color = actor.primary
        canvas.drawRoundRect(torsoRect, 14f, 14f, fillPaint)
        strokePaint.color = ink
        strokePaint.strokeWidth = 2.4f
        canvas.drawRoundRect(torsoRect, 14f, 14f, strokePaint)

        // Rim light highlight on torso
        if (shot.rimSide != "none") {
            strokePaint.color = applyAlpha(rimCol, 150)
            strokePaint.strokeWidth = 2.2f
            val rx = if (shot.rimSide == "left") -torsoW + 2f else torsoW - 2f
            canvas.drawLine(rx, -68f, rx, -6f, strokePaint)
        }

        // Custom Outfit primitives (local torso coords)
        if (actor.customOutfit.isNotEmpty()) {
            canvas.save()
            canvas.translate(0f, 14f)
            for (op in actor.customOutfit) drawPrimitive(canvas, op, timeSec)
            canvas.restore()
        } else {
            // Collar accent
            fillPaint.color = actor.accent
            val collar = Path().apply {
                moveTo(-10f, -76f); lineTo(0f, -60f); lineTo(10f, -76f); close()
            }
            canvas.drawPath(collar, fillPaint)
        }

        // Torso attachments
        for (att in actor.attachments) {
            if (att.bone == "torso") drawPrimitive(canvas, att, timeSec)
        }

        // Neck
        fillPaint.color = actor.skin
        canvas.drawRoundRect(RectF(-7f, -90f, 7f, -72f), 4f, 4f, fillPaint)
        strokePaint.color = ink
        strokePaint.strokeWidth = 2f
        canvas.drawRoundRect(RectF(-7f, -90f, 7f, -72f), 4f, 4f, strokePaint)

        // --- HEAD ---
        canvas.save()
        canvas.translate(0f, -112f)
        canvas.rotate(Math.toDegrees(motion.headTilt.toDouble()).toFloat())
        canvas.scale(actor.morph.headSize, actor.morph.headSize)

        // Custom back hair
        for (bh in actor.customBackHair) drawPrimitive(canvas, bh, timeSec)

        // Head shape
        val hw = 24f * actor.morph.faceW
        val headRect = RectF(-hw, -28f, hw, 26f)
        fillPaint.color = actor.skin
        canvas.drawRoundRect(headRect, 20f, 22f, fillPaint)
        strokePaint.color = ink
        strokePaint.strokeWidth = 2.4f
        canvas.drawRoundRect(headRect, 20f, 22f, strokePaint)

        // Blush
        if (expr.blush > 0.05f) {
            fillPaint.color = Color.argb((expr.blush * 110f).toInt().coerceIn(0, 140), 239, 68, 68)
            canvas.drawOval(RectF(-17f, 2f, -6f, 9f), fillPaint)
            canvas.drawOval(RectF(6f, 2f, 17f, 9f), fillPaint)
        }

        // Eyes & periodic blinking
        val blinkCycle = (timeSec % 3.8f)
        val isBlinking = blinkCycle > 3.66f
        val eyeScaleY = if (isBlinking) 0.1f else (expr.eyeOpen * (1f - expr.eyeSquint * 0.45f)).coerceIn(0.15f, 1.35f)
        val gazeX = when (activeLookAt) {
            "left" -> -2.2f
            "right" -> 2.2f
            else -> 1.2f
        }
        val eyeXs = floatArrayOf(-8.5f, 9.5f)
        for (ex in eyeXs) {
            fillPaint.color = Color.WHITE
            canvas.drawOval(RectF(ex - 4.6f, -6f - 4.2f * eyeScaleY, ex + 4.6f, -6f + 4.2f * eyeScaleY), fillPaint)
            if (!isBlinking) {
                fillPaint.color = actor.irisColor
                canvas.drawCircle(ex + gazeX, -6f, 2.5f * actor.morph.eyeSize, fillPaint)
                fillPaint.color = Color.BLACK
                canvas.drawCircle(ex + gazeX, -6f, 1.3f, fillPaint)
                fillPaint.color = Color.WHITE
                canvas.drawCircle(ex + gazeX + 0.8f, -7.2f, 0.7f, fillPaint)
            }
            strokePaint.color = ink
            strokePaint.strokeWidth = 1.6f
            canvas.drawLine(ex - 5f, -6f - 4.2f * eyeScaleY, ex + 5f, -6f - 4.2f * eyeScaleY, strokePaint)
        }

        // Eyebrows
        strokePaint.color = actor.hair
        strokePaint.strokeWidth = 2.6f
        val browY = -14.5f - expr.browLift * 4.5f
        val tilt = expr.browTilt * 4.0f
        canvas.drawLine(-14f, browY - tilt, -3.5f, browY + tilt, strokePaint)
        canvas.drawLine(4.5f, browY + tilt, 15f, browY - tilt, strokePaint)

        // Nose
        strokePaint.color = applyAlpha(ink, 140)
        strokePaint.strokeWidth = 1.6f
        canvas.drawLine(1f, -3f, 3.5f, 4f, strokePaint)
        canvas.drawLine(3.5f, 4f, 0f, 5.5f, strokePaint)

        // Mouth & Lip-sync
        val talkOpen = if (activeTalking) {
            (abs(sin(timeSec * 14f)) * 0.65f + abs(cos(timeSec * 9f)) * 0.35f) * 7.5f
        } else {
            expr.mouthOpen * 7.0f
        }
        val mw = 8.5f * expr.mouthWidth
        if (talkOpen > 1.3f) {
            fillPaint.color = Color.parseColor("#5c1a1b")
            canvas.drawOval(RectF(-mw, 10f, mw, 10f + talkOpen), fillPaint)
            if (expr.teeth || talkOpen > 4.2f) {
                fillPaint.color = Color.WHITE
                canvas.drawRect(-mw * 0.65f, 10.6f, mw * 0.65f, 12.6f, fillPaint)
            }
            strokePaint.color = ink
            strokePaint.strokeWidth = 1.6f
            canvas.drawOval(RectF(-mw, 10f, mw, 10f + talkOpen), strokePaint)
        } else {
            strokePaint.color = actor.lipColor
            strokePaint.strokeWidth = 2.2f
            val mPath = Path().apply {
                moveTo(-mw, 13f)
                quadTo(0f, 13f + expr.mouthCurve * 7.5f, mw, 13f)
            }
            canvas.drawPath(mPath, strokePaint)
        }

        // Tears & Sweat
        if (expr.tears) {
            fillPaint.color = Color.argb(200, 125, 211, 252)
            val tearY = ((timeSec * 24f) % 16f)
            canvas.drawCircle(-9f, 0f + tearY, 2.2f, fillPaint)
            canvas.drawCircle(9f, 2f + tearY * 0.8f, 2.2f, fillPaint)
        }
        if (expr.sweat) {
            fillPaint.color = Color.argb(215, 56, 189, 248)
            canvas.drawOval(RectF(16f, -18f, 21f, -9f), fillPaint)
        }

        // Custom Face & Hair
        for (fp in actor.customFace) drawPrimitive(canvas, fp, timeSec)
        if (actor.customHair.isNotEmpty()) {
            for (hp in actor.customHair) drawPrimitive(canvas, hp, timeSec)
        } else {
            fillPaint.color = actor.hair
            val hPath = Path().apply {
                moveTo(-hw - 1f, -10f)
                quadTo(-hw, -34f, 0f, -34f)
                quadTo(hw + 2f, -34f, hw + 1f, -10f)
                quadTo(0f, -20f, -hw - 1f, -10f)
                close()
            }
            canvas.drawPath(hPath, fillPaint)
            strokePaint.color = ink
            strokePaint.strokeWidth = 2.2f
            canvas.drawPath(hPath, strokePaint)
        }

        // Head attachments
        for (att in actor.attachments) {
            if (att.bone == "head") drawPrimitive(canvas, att, timeSec)
        }

        canvas.restore() // end head

        // Front arm (Right)
        val handRPos = drawLimb(
            canvas, 21f * actor.morph.shoulders, -68f,
            angle1 = motion.shoulderR + armSwingR,
            angle2 = motion.elbowR,
            len1 = 32f, len2 = 30f,
            width = 10.5f * actor.morph.limbs,
            col1 = actor.primary, col2 = actor.skin,
            endColor = actor.skin, ink = ink
        )

        // Hand attachments
        for (att in actor.attachments) {
            if (att.bone == "handL") {
                canvas.save()
                canvas.translate(handLPos.first, handLPos.second)
                drawPrimitive(canvas, att, timeSec)
                canvas.restore()
            } else if (att.bone == "handR") {
                canvas.save()
                canvas.translate(handRPos.first, handRPos.second)
                drawPrimitive(canvas, att, timeSec)
                canvas.restore()
            }
        }

        canvas.restore() // end torsoLean
        canvas.restore() // end actor transform

        // Character VFX & Speech Bubble in upright world space above head
        val headWorldY = worldY + (headY - 45f) * finalScale
        if (activeVfx.isNotBlank()) {
            drawCharacterVfx(canvas, worldX + member.facing * 55f, headWorldY - 24f, activeVfx, timeSec)
        }
        if (member.bubble.isNotBlank() && member.bubbleText.isNotBlank()) {
            drawSpeechBubble(canvas, worldX, headWorldY - 56f, member.bubble, member.bubbleText)
        }
    }

    private fun drawLimb(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        angle1: Float,
        angle2: Float,
        len1: Float,
        len2: Float,
        width: Float,
        col1: Int,
        col2: Int,
        endColor: Int,
        ink: Int
    ): Pair<Float, Float> {
        val midX = startX + sin(angle1) * len1
        val midY = startY + cos(angle1) * len1
        val endX = midX + sin(angle1 + angle2) * len2
        val endY = midY + cos(angle1 + angle2) * len2

        // Outline pass
        strokePaint.color = ink
        strokePaint.strokeWidth = width + 4.4f
        strokePaint.pathEffect = null
        canvas.drawLine(startX, startY, midX, midY, strokePaint)
        canvas.drawLine(midX, midY, endX, endY, strokePaint)

        // Upper segment
        strokePaint.color = col1
        strokePaint.strokeWidth = width
        canvas.drawLine(startX, startY, midX, midY, strokePaint)

        // Lower segment
        strokePaint.color = col2
        strokePaint.strokeWidth = width * 0.9f
        canvas.drawLine(midX, midY, endX, endY, strokePaint)

        // Hand / Shoe
        fillPaint.color = endColor
        canvas.drawCircle(endX, endY, width * 0.56f, fillPaint)
        strokePaint.color = ink
        strokePaint.strokeWidth = 2f
        canvas.drawCircle(endX, endY, width * 0.56f, strokePaint)

        return endX to endY
    }

    private fun drawCharacterVfx(canvas: Canvas, x: Float, y: Float, vfx: String, t: Float) {
        val bob = sin(t * 9f) * 6f
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 48f
        val (symbol, col) = when (vfx) {
            "excl" -> "!" to Color.parseColor("#FACC15")
            "quest" -> "?" to Color.parseColor("#38BDF8")
            "shock" -> "⚡" to Color.parseColor("#F59E0B")
            "anger" -> "💢" to Color.parseColor("#EF4444")
            "sparkle" -> "✦" to Color.parseColor("#FDE047")
            "hearts" -> "♥" to Color.parseColor("#F43F5E")
            "lightbulb" -> "💡" to Color.parseColor("#FDE047")
            "sweat_drop" -> "💧" to Color.parseColor("#38BDF8")
            "zzz" -> "Zzz" to Color.parseColor("#94A3B8")
            else -> return
        }
        textPaint.color = Color.parseColor("#0B0D12")
        canvas.drawText(symbol, x + 3f, y + bob + 3f, textPaint)
        textPaint.color = col
        canvas.drawText(symbol, x, y + bob, textPaint)
    }

    private fun drawSpeechBubble(canvas: Canvas, x: Float, y: Float, style: String, text: String) {
        textPaint.textSize = 30f
        textPaint.textAlign = Paint.Align.CENTER
        val tw = textPaint.measureText(text).coerceIn(140f, 460f)
        val rect = RectF(x - tw * 0.5f - 28f, y - 54f, x + tw * 0.5f + 28f, y + 14f)

        fillPaint.color = when (style) {
            "shout" -> Color.parseColor("#FEF08A")
            "whisper" -> Color.argb(220, 226, 232, 240)
            else -> Color.WHITE
        }
        val radius = if (style == "thought") 34f else 18f
        canvas.drawRoundRect(rect, radius, radius, fillPaint)

        strokePaint.color = Color.parseColor("#0B0D12")
        strokePaint.strokeWidth = if (style == "shout") 4.5f else 3f
        strokePaint.pathEffect = if (style == "whisper") DashPathEffect(floatArrayOf(10f, 8f), 0f) else null
        canvas.drawRoundRect(rect, radius, radius, strokePaint)
        strokePaint.pathEffect = null

        textPaint.color = Color.parseColor("#0B0D12")
        canvas.drawText(text, x, y - 10f, textPaint)
    }

    private fun drawPracticalLight(canvas: Canvas, light: String, t: Float) {
        if (light.isBlank()) return
        when (light) {
            "spotlight" -> {
                fillPaint.shader = RadialGradient(
                    WORLD_W * 0.5f, 180f, 760f,
                    intArrayOf(Color.argb(72, 254, 243, 199), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, WORLD_W, WORLD_H, fillPaint)
                fillPaint.shader = null
            }
            "fire_flicker" -> {
                val a = (48 + sin(t * 14f) * 20).toInt().coerceIn(16, 90)
                fillPaint.color = Color.argb(a, 249, 115, 22)
                canvas.drawRect(0f, 0f, WORLD_W, WORLD_H, fillPaint)
            }
            "tv_glow" -> {
                val a = (38 + sin(t * 9f) * 14).toInt().coerceIn(14, 70)
                fillPaint.color = Color.argb(a, 56, 189, 248)
                canvas.drawRect(0f, 0f, WORLD_W, WORLD_H, fillPaint)
            }
            "police_flash" -> {
                val red = (sin(t * 10f) > 0f)
                fillPaint.color = if (red) Color.argb(46, 239, 68, 68) else Color.argb(46, 59, 130, 246)
                canvas.drawRect(0f, 0f, WORLD_W, WORLD_H, fillPaint)
            }
        }
    }

    private fun drawWorldFx(canvas: Canvas, fxList: List<String>, t: Float) {
        for (fx in fxList) {
            when (fx) {
                "dust_motes" -> {
                    fillPaint.color = Color.argb(95, 254, 240, 138)
                    for (i in 0 until 26) {
                        val px = ((i * 193f + t * (16f + (i % 5) * 6f)) % WORLD_W)
                        val py = ((i * 131f + sin(t * 1.1f + i) * 34f + WORLD_H) % WORLD_H)
                        canvas.drawCircle(px, py, 2.5f + (i % 3) * 1.5f, fillPaint)
                    }
                }
                "fireflies" -> {
                    for (i in 0 until 18) {
                        val px = ((i * 227f + sin(t * 0.9f + i) * 90f + WORLD_W) % WORLD_W)
                        val py = 360f + ((i * 97f + cos(t * 1.2f + i) * 45f) % 520f)
                        val pulse = ((sin(t * 4f + i * 1.7f) + 1f) * 0.5f)
                        fillPaint.color = Color.argb((pulse * 210f).toInt(), 250, 204, 21)
                        canvas.drawCircle(px, py, 4.5f, fillPaint)
                    }
                }
                "snow", "petals" -> {
                    fillPaint.color = if (fx == "petals") Color.argb(180, 244, 114, 182) else Color.argb(190, 241, 245, 249)
                    for (i in 0 until 32) {
                        val px = ((i * 149f + sin(t * 1.5f + i) * 40f + WORLD_W) % WORLD_W)
                        val py = ((i * 89f + t * (90f + (i % 4) * 28f)) % WORLD_H)
                        canvas.drawCircle(px, py, if (fx == "petals") 6f else 4f, fillPaint)
                    }
                }
                "sunbeams" -> {
                    fillPaint.color = Color.argb(26, 254, 243, 199)
                    for (i in 0 until 3) {
                        val bx = 240f + i * 480f
                        val path = Path().apply {
                            moveTo(bx, 0f); lineTo(bx + 180f, 0f)
                            lineTo(bx + 460f, WORLD_H); lineTo(bx + 180f, WORLD_H); close()
                        }
                        canvas.drawPath(path, fillPaint)
                    }
                }
                "speed_lines" -> {
                    strokePaint.color = Color.argb(110, 255, 255, 255)
                    strokePaint.strokeWidth = 3f
                    for (i in 0 until 24) {
                        val ang = (i / 24f) * (Math.PI * 2.0) + sin(t * 20f) * 0.02
                        val r0 = 560f + (i % 3) * 90f
                        val r1 = 1150f
                        canvas.drawLine(
                            (WORLD_W * 0.5f + cos(ang) * r0).toFloat(),
                            (WORLD_H * 0.5f + sin(ang) * r0).toFloat(),
                            (WORLD_W * 0.5f + cos(ang) * r1).toFloat(),
                            (WORLD_H * 0.5f + sin(ang) * r1).toFloat(),
                            strokePaint
                        )
                    }
                }
                "rain" -> {
                    strokePaint.color = Color.argb(125, 186, 230, 253)
                    strokePaint.strokeWidth = 2.6f
                    for (i in 0 until 44) {
                        val px = ((i * 113f + t * 140f) % WORLD_W)
                        val py = ((i * 79f + t * 920f) % WORLD_H)
                        canvas.drawLine(px, py, px - 10f, py + 34f, strokePaint)
                    }
                }
                "lightning" -> {
                    if ((t % 3.2f) < 0.12f) {
                        fillPaint.color = Color.argb(110, 224, 242, 254)
                        canvas.drawRect(0f, 0f, WORLD_W, WORLD_H, fillPaint)
                    }
                }
            }
        }
    }

    private fun drawColorGrade(canvas: Canvas, w: Int, h: Int, grade: String, palette: PaletteDef, vignette: Float) {
        val gradeTint = when (grade) {
            "warm_storybook" -> Color.argb(28, 245, 158, 11)
            "midnight_thriller" -> Color.argb(38, 15, 23, 62)
            "golden_hour" -> Color.argb(42, 234, 88, 12)
            "flashback_sepia" -> Color.argb(58, 120, 82, 38)
            "noir" -> Color.argb(72, 15, 18, 24)
            "motion_comic" -> Color.argb(34, 18, 12, 32)
            else -> palette.tint
        }
        fillPaint.color = gradeTint
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), fillPaint)

        val vig = max(vignette, palette.vignette).coerceIn(0f, 0.85f)
        if (vig > 0.02f) {
            val radius = max(w, h) * 0.78f
            fillPaint.shader = RadialGradient(
                w * 0.5f, h * 0.5f, radius,
                intArrayOf(Color.TRANSPARENT, Color.argb((vig * 230f).toInt(), 4, 6, 12)),
                floatArrayOf(0.55f, 1.0f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), fillPaint)
            fillPaint.shader = null
        }
    }

    private fun drawTransitionOverlay(canvas: Canvas, w: Int, h: Int, transition: String, progress: Float) {
        if (progress >= 1f) return
        val inv = 1f - progress
        when (transition) {
            "fade_black", "dissolve" -> {
                fillPaint.color = Color.argb((inv * 245f).toInt().coerceIn(0, 255), 0, 0, 0)
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), fillPaint)
            }
            "flash_white" -> {
                fillPaint.color = Color.argb((inv * 235f).toInt().coerceIn(0, 255), 255, 255, 255)
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), fillPaint)
            }
        }
    }

    private fun drawTitleCard(
        canvas: Canvas,
        w: Int,
        h: Int,
        title: String,
        sub: String,
        style: String,
        localT: Float,
        duration: Float
    ) {
        val fadeIn = (localT / 0.5f).coerceIn(0f, 1f)
        val fadeOut = ((duration - localT) / 0.5f).coerceIn(0f, 1f)
        val alpha = (min(fadeIn, fadeOut) * 255f).toInt().coerceIn(0, 255)
        if (alpha < 5) return

        val baseSize = (min(w, h) * 0.062f).coerceIn(22f, 62f)
        val cy = when (style) {
            "lower_third" -> h * 0.72f
            else -> h * 0.24f
        }
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = baseSize
        textPaint.color = Color.argb(alpha, 254, 243, 199)
        canvas.drawText(title, w * 0.5f, cy, textPaint)

        if (sub.isNotBlank()) {
            textPaint.textSize = baseSize * 0.48f
            textPaint.color = Color.argb((alpha * 0.85f).toInt(), 203, 213, 225)
            canvas.drawText(sub, w * 0.5f, cy + baseSize * 0.85f, textPaint)
        }
    }

    private fun drawCaptions(canvas: Canvas, w: Int, h: Int, speaker: String, caption: String) {
        val label = if (speaker.isNotBlank()) "$speaker: $caption" else caption
        val textSize = (min(w, h) * 0.036f).coerceIn(16f, 36f)
        textPaint.textSize = textSize
        textPaint.textAlign = Paint.Align.CENTER

        val maxW = w * 0.88f
        val words = label.split(" ")
        val lines = ArrayList<String>()
        var current = ""
        for (word in words) {
            val test = if (current.isEmpty()) word else "$current $word"
            if (textPaint.measureText(test) <= maxW) current = test
            else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)

        val lineH = textSize * 1.28f
        val boxH = lines.size * lineH + textSize * 0.85f
        val boxW = (lines.maxOfOrNull { textPaint.measureText(it) } ?: 0f) + textSize * 1.6f
        val bottom = h - (h * 0.045f)
        val rect = RectF((w - boxW) * 0.5f, bottom - boxH, (w + boxW) * 0.5f, bottom)

        fillPaint.color = Color.argb(190, 9, 11, 16)
        canvas.drawRoundRect(rect, 14f, 14f, fillPaint)
        strokePaint.color = Color.argb(95, 245, 158, 11)
        strokePaint.strokeWidth = 2f
        canvas.drawRoundRect(rect, 14f, 14f, strokePaint)

        textPaint.color = Color.WHITE
        var y = rect.top + textSize * 1.15f
        for (line in lines) {
            canvas.drawText(line, w * 0.5f, y, textPaint)
            y += lineH
        }
    }

    private fun shotTypeBaseZoom(shotType: String): Float = when (shotType) {
        "establishing" -> 0.96f
        "wide" -> 1.0f
        "two_shot" -> 1.08f
        "medium" -> 1.25f
        "ots" -> 1.32f
        "close_up" -> 1.65f
        "extreme_close_up" -> 2.05f
        else -> 1.0f
    }

    private fun applyEase(t: Float, ease: String): Float = when (ease) {
        "ease_in_out" -> t * t * (3f - 2f * t)
        "ease_out" -> 1f - (1f - t) * (1f - t)
        "snap" -> if (t < 0.2f) t * 5f else 1f
        else -> t
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun applyAlpha(color: Int, alpha: Int): Int {
        val baseA = Color.alpha(color)
        val finalA = ((baseA * alpha) / 255).coerceIn(0, 255)
        return Color.argb(finalA, Color.red(color), Color.green(color), Color.blue(color))
    }
}
