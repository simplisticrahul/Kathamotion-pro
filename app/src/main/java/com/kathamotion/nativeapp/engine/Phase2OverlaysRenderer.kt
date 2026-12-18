package com.kathamotion.nativeapp.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.kathamotion.nativeapp.model.ComicSfxDef
import com.kathamotion.nativeapp.model.ShotDef
import com.kathamotion.nativeapp.model.StoryInsertDef
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Phase 2 Visual Packs & Overlays Renderer:
 * - First-Person Driver POV (car_windshield)
 * - Motion-Comic Cinema halftone & panel-border overlay
 * - Story Inserts: whatsapp_chat, incoming_call, handwritten_note, breaking_news, cctv_hud
 * - Comic SFX Onomatopoeia with starburst pop-in
 */
object Phase2OverlaysRenderer {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }

    fun renderOverlays(
        canvas: Canvas,
        w: Int,
        h: Int,
        shot: ShotDef,
        localT: Float,
        timeSec: Float
    ) {
        if (shot.driverPov) {
            drawDriverPovWindshield(canvas, w, h, timeSec, "rain" in shot.fx || shot.cinemaLook == "rainy_mystery")
        }

        if (shot.cinemaLook == "motion_comic" || shot.grade == "motion_comic") {
            drawMotionComicFrame(canvas, w, h)
        }

        shot.storyInsert?.let { ins ->
            if (ins.type.isNotBlank() && ins.type != "none") {
                drawStoryInsert(canvas, w, h, ins, localT, timeSec)
            }
        }

        shot.comicSfx?.let { sfx ->
            if (sfx.text.isNotBlank()) {
                drawComicSfx(canvas, w, h, sfx, localT)
            }
        }
    }

    private fun drawDriverPovWindshield(canvas: Canvas, w: Int, h: Int, t: Float, rainy: Boolean) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        val sway = sin(t * 2.2f) * (wf * 0.005f)

        // Subtle glass tint
        fillPaint.color = Color.argb(26, 14, 24, 38)
        canvas.drawRect(0f, 0f, wf, hf, fillPaint)

        // Optional windshield rain + sweeping wipers
        if (rainy) {
            strokePaint.color = Color.argb(130, 186, 230, 253)
            strokePaint.strokeWidth = (min(w, h) * 0.003f).coerceAtLeast(2f)
            for (i in 0 until 36) {
                val rx = ((i * 97f + sin(t + i) * 20f) % wf + wf) % wf
                val ry = ((i * 61f + t * (260f + (i % 4) * 70f)) % (hf * 0.72f))
                canvas.drawLine(rx, ry, rx - 4f, ry + 18f, strokePaint)
            }
            val wiperAngle = -25f + sin(t * 3.4f) * 48f
            val baseY = hf * 0.72f
            strokePaint.color = Color.parseColor("#0B0D12")
            strokePaint.strokeWidth = (min(w, h) * 0.011f).coerceAtLeast(5f)
            for (bx in floatArrayOf(wf * 0.28f, wf * 0.68f)) {
                val rad = Math.toRadians(wiperAngle.toDouble() - 90.0)
                val len = hf * 0.44f
                canvas.drawLine(bx, baseY, (bx + cos(rad) * len).toFloat(), (baseY + sin(rad) * len).toFloat(), strokePaint)
            }
        }

        // Roof & A-Pillars
        fillPaint.color = Color.parseColor("#0D1017")
        canvas.drawRect(0f, 0f, wf, hf * 0.08f, fillPaint)

        val leftPillar = Path().apply {
            moveTo(0f, 0f); lineTo(wf * 0.14f, 0f)
            lineTo(wf * 0.05f, hf * 0.75f); lineTo(0f, hf * 0.75f); close()
        }
        val rightPillar = Path().apply {
            moveTo(wf, 0f); lineTo(wf * 0.86f, 0f)
            lineTo(wf * 0.95f, hf * 0.75f); lineTo(wf, hf * 0.75f); close()
        }
        canvas.drawPath(leftPillar, fillPaint)
        canvas.drawPath(rightPillar, fillPaint)

        // Rearview mirror
        val mrW = wf * 0.22f
        val mrH = hf * 0.075f
        val mrRect = RectF(wf * 0.5f - mrW * 0.5f, hf * 0.095f, wf * 0.5f + mrW * 0.5f, hf * 0.095f + mrH)
        fillPaint.color = Color.parseColor("#111622")
        canvas.drawRect(wf * 0.5f - 6f, hf * 0.06f, wf * 0.5f + 6f, mrRect.top + 4f, fillPaint)
        fillPaint.color = Color.parseColor("#1E293B")
        canvas.drawRoundRect(mrRect, 12f, 12f, fillPaint)
        strokePaint.color = Color.parseColor("#0B0D12")
        strokePaint.strokeWidth = 5f
        canvas.drawRoundRect(mrRect, 12f, 12f, strokePaint)

        // Dashboard
        val dashPath = Path().apply {
            moveTo(0f, hf * 0.74f)
            quadTo(wf * 0.5f, hf * 0.67f, wf, hf * 0.74f)
            lineTo(wf, hf); lineTo(0f, hf); close()
        }
        fillPaint.shader = LinearGradient(
            0f, hf * 0.68f, 0f, hf,
            intArrayOf(Color.parseColor("#1C2230"), Color.parseColor("#0A0C12")),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawPath(dashPath, fillPaint)
        fillPaint.shader = null

        // Glowing instrument cluster
        val clusterR = min(w, h) * 0.055f
        val wheelCx = wf * 0.30f + sway
        val wheelCy = hf * 0.88f
        fillPaint.color = Color.argb(180, 15, 23, 42)
        canvas.drawCircle(wheelCx - clusterR * 0.8f, hf * 0.80f, clusterR * 0.65f, fillPaint)
        canvas.drawCircle(wheelCx + clusterR * 0.8f, hf * 0.80f, clusterR * 0.65f, fillPaint)
        strokePaint.color = Color.parseColor("#38BDF8")
        strokePaint.strokeWidth = 3f
        canvas.drawCircle(wheelCx - clusterR * 0.8f, hf * 0.80f, clusterR * 0.55f, strokePaint)
        canvas.drawCircle(wheelCx + clusterR * 0.8f, hf * 0.80f, clusterR * 0.55f, strokePaint)

        // Steering wheel
        val wheelR = min(w, h) * 0.21f
        val steerAngle = sin(t * 1.6f) * 9f
        canvas.save()
        canvas.translate(wheelCx, wheelCy)
        canvas.rotate(steerAngle)
        strokePaint.color = Color.parseColor("#111318")
        strokePaint.strokeWidth = (wheelR * 0.16f).coerceAtLeast(10f)
        canvas.drawCircle(0f, 0f, wheelR, strokePaint)
        strokePaint.color = Color.parseColor("#2A303D")
        strokePaint.strokeWidth = (wheelR * 0.07f).coerceAtLeast(4f)
        canvas.drawCircle(0f, 0f, wheelR * 0.96f, strokePaint)
        // Spokes
        strokePaint.color = Color.parseColor("#1B202A")
        strokePaint.strokeWidth = wheelR * 0.14f
        canvas.drawLine(-wheelR * 0.92f, 0f, wheelR * 0.92f, 0f, strokePaint)
        canvas.drawLine(0f, 0f, 0f, wheelR * 0.92f, strokePaint)
        fillPaint.color = Color.parseColor("#141821")
        canvas.drawCircle(0f, 0f, wheelR * 0.32f, fillPaint)
        canvas.restore()
    }

    private fun drawMotionComicFrame(canvas: Canvas, w: Int, h: Int) {
        val margin = min(w, h) * 0.025f
        strokePaint.color = Color.parseColor("#0B0D12")
        strokePaint.strokeWidth = (min(w, h) * 0.018f).coerceAtLeast(6f)
        canvas.drawRect(margin, margin, w - margin, h - margin, strokePaint)
        strokePaint.color = Color.argb(140, 245, 158, 11)
        strokePaint.strokeWidth = 2.5f
        canvas.drawRect(margin + 6f, margin + 6f, w - margin - 6f, h - margin - 6f, strokePaint)
    }

    private fun drawStoryInsert(
        canvas: Canvas,
        w: Int,
        h: Int,
        ins: StoryInsertDef,
        localT: Float,
        timeSec: Float
    ) {
        when (ins.type) {
            "whatsapp_chat" -> drawWhatsAppInsert(canvas, w, h, ins, localT)
            "incoming_call" -> drawIncomingCallInsert(canvas, w, h, ins, timeSec)
            "handwritten_note" -> drawHandwrittenNoteInsert(canvas, w, h, ins, localT)
            "breaking_news" -> drawBreakingNewsInsert(canvas, w, h, ins, timeSec)
            "cctv_hud" -> drawCctvHudInsert(canvas, w, h, ins, timeSec)
        }
    }

    private fun drawWhatsAppInsert(canvas: Canvas, w: Int, h: Int, ins: StoryInsertDef, localT: Float) {
        val cardW = (min(w, h) * 0.56f).coerceIn(220f, w * 0.82f)
        val cardH = (h * 0.62f).coerceIn(240f, h * 0.78f)
        val slide = (1f - (localT / 0.35f).coerceIn(0f, 1f))
        val left = w - cardW - w * 0.05f + slide * cardW * 0.5f
        val top = (h - cardH) * 0.42f
        val rect = RectF(left, top, left + cardW, top + cardH)

        // Phone bezel
        fillPaint.color = Color.parseColor("#0B141A")
        canvas.drawRoundRect(rect, 26f, 26f, fillPaint)
        strokePaint.color = Color.parseColor("#334155")
        strokePaint.strokeWidth = 5f
        canvas.drawRoundRect(rect, 26f, 26f, strokePaint)

        // Green header
        val headerH = cardH * 0.16f
        val hdrRect = RectF(rect.left + 3f, rect.top + 3f, rect.right - 3f, rect.top + headerH)
        fillPaint.color = Color.parseColor("#075E54")
        canvas.drawRoundRect(hdrRect, 22f, 22f, fillPaint)
        canvas.drawRect(hdrRect.left, hdrRect.bottom - 18f, hdrRect.right, hdrRect.bottom, fillPaint)

        val titleSize = (cardW * 0.068f).coerceIn(13f, 28f)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = titleSize
        textPaint.color = Color.WHITE
        canvas.drawText(ins.title.ifBlank { "Unknown Contact" }, hdrRect.left + 18f, hdrRect.top + headerH * 0.52f, textPaint)

        textPaint.textSize = titleSize * 0.62f
        textPaint.color = Color.parseColor("#A7F3D0")
        canvas.drawText(ins.subtitle.ifBlank { "online" }, hdrRect.left + 18f, hdrRect.top + headerH * 0.84f, textPaint)

        // Chat bubbles (reveal progressively)
        val msgs = if (ins.lines.isNotEmpty()) ins.lines else listOf("Did you open the lockbox?", "Don't trust anyone tonight.")
        var y = hdrRect.bottom + 18f
        val msgSize = (cardW * 0.058f).coerceIn(12f, 24f)
        textPaint.textSize = msgSize
        msgs.forEachIndexed { idx, line ->
            if (localT < idx * 0.7f) return@forEachIndexed
            val isOutgoing = line.startsWith(">")
            val clean = line.removePrefix(">").trim()
            val bw = (cardW * 0.78f)
            val bh = msgSize * 2.3f
            val bx = if (isOutgoing) rect.right - bw - 14f else rect.left + 14f
            val bRect = RectF(bx, y, bx + bw, y + bh)
            fillPaint.color = if (isOutgoing) Color.parseColor("#005C4B") else Color.parseColor("#202C33")
            canvas.drawRoundRect(bRect, 14f, 14f, fillPaint)
            textPaint.color = Color.WHITE
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(clean.take(30), bRect.left + 12f, bRect.top + msgSize * 1.35f, textPaint)
            textPaint.textSize = msgSize * 0.58f
            textPaint.color = Color.parseColor("#94A3B8")
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(if (isOutgoing) "12:04 AM ✓✓" else "12:04 AM", bRect.right - 10f, bRect.bottom - 6f, textPaint)
            textPaint.textSize = msgSize
            y += bh + 12f
        }
    }

    private fun drawIncomingCallInsert(canvas: Canvas, w: Int, h: Int, ins: StoryInsertDef, t: Float) {
        val cardW = (min(w, h) * 0.52f).coerceIn(210f, w * 0.78f)
        val cardH = (h * 0.62f).coerceIn(240f, h * 0.78f)
        val left = (w - cardW) * 0.5f
        val top = (h - cardH) * 0.42f
        val rect = RectF(left, top, left + cardW, top + cardH)

        fillPaint.color = Color.argb(238, 12, 18, 30)
        canvas.drawRoundRect(rect, 28f, 28f, fillPaint)
        strokePaint.color = Color.parseColor("#38BDF8")
        strokePaint.strokeWidth = 4f
        canvas.drawRoundRect(rect, 28f, 28f, strokePaint)

        val cx = rect.centerX()
        val avY = rect.top + cardH * 0.30f
        val pulse = 1f + sin(t * 7f) * 0.14f
        val avR = cardW * 0.16f

        fillPaint.color = Color.argb(65, 56, 189, 248)
        canvas.drawCircle(cx, avY, avR * pulse * 1.35f, fillPaint)
        fillPaint.color = Color.parseColor("#1E293B")
        canvas.drawCircle(cx, avY, avR, fillPaint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = (cardW * 0.082f).coerceIn(15f, 32f)
        textPaint.color = Color.WHITE
        canvas.drawText(ins.title.ifBlank { "UNKNOWN CALLER" }, cx, avY + avR + 36f, textPaint)

        textPaint.textSize = (cardW * 0.056f).coerceIn(12f, 22f)
        textPaint.color = Color.parseColor("#94A3B8")
        canvas.drawText(ins.subtitle.ifBlank { "Incoming mobile call..." }, cx, avY + avR + 64f, textPaint)

        // Decline / Accept circles
        val btnY = rect.bottom - cardH * 0.18f
        val btnR = cardW * 0.11f
        fillPaint.color = Color.parseColor("#EF4444")
        canvas.drawCircle(cx - cardW * 0.24f, btnY, btnR, fillPaint)
        fillPaint.color = Color.parseColor("#22C55E")
        canvas.drawCircle(cx + cardW * 0.24f, btnY, btnR * (1f + abs(sin(t * 6f)) * 0.08f), fillPaint)

        textPaint.textSize = (btnR * 0.55f).coerceIn(11f, 20f)
        textPaint.color = Color.WHITE
        canvas.drawText("✕", cx - cardW * 0.24f, btnY + btnR * 0.2f, textPaint)
        canvas.drawText("✓", cx + cardW * 0.24f, btnY + btnR * 0.2f, textPaint)
    }

    private fun drawHandwrittenNoteInsert(canvas: Canvas, w: Int, h: Int, ins: StoryInsertDef, localT: Float) {
        val cardW = (min(w, h) * 0.64f).coerceIn(240f, w * 0.84f)
        val cardH = (h * 0.50f).coerceIn(200f, h * 0.68f)
        val cx = w * 0.5f
        val cy = h * 0.44f
        val pop = (localT / 0.28f).coerceIn(0f, 1f)

        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(0.85f + 0.15f * pop, 0.85f + 0.15f * pop)
        canvas.rotate(-2.8f)

        val rect = RectF(-cardW * 0.5f, -cardH * 0.5f, cardW * 0.5f, cardH * 0.5f)
        // Shadow
        fillPaint.color = Color.argb(120, 0, 0, 0)
        canvas.drawRoundRect(RectF(rect.left + 8f, rect.top + 10f, rect.right + 8f, rect.bottom + 10f), 10f, 10f, fillPaint)

        // Parchment paper
        fillPaint.color = Color.parseColor("#F5E6C8")
        canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
        strokePaint.color = Color.parseColor("#92400E")
        strokePaint.strokeWidth = 3f
        canvas.drawRoundRect(rect, 8f, 8f, strokePaint)

        // Ruled lines
        strokePaint.color = Color.argb(55, 146, 64, 14)
        strokePaint.strokeWidth = 1.5f
        var ly = rect.top + cardH * 0.22f
        while (ly < rect.bottom - 20f) {
            canvas.drawLine(rect.left + 18f, ly, rect.right - 18f, ly, strokePaint)
            ly += cardH * 0.14f
        }

        // Tape strip at top
        fillPaint.color = Color.argb(150, 254, 243, 199)
        canvas.drawRect(-45f, rect.top - 12f, 45f, rect.top + 16f, fillPaint)

        val oldType = textPaint.typeface
        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        textPaint.textAlign = Paint.Align.LEFT
        val tSize = (cardW * 0.068f).coerceIn(14f, 30f)
        textPaint.textSize = tSize
        textPaint.color = Color.parseColor("#3E2723")
        canvas.drawText(ins.title.ifBlank { "Secret Note," }, rect.left + 22f, rect.top + cardH * 0.20f, textPaint)

        val lines = if (ins.lines.isNotEmpty()) ins.lines else listOf("Meet me behind the old station", "before the clock strikes twelve.")
        var ty = rect.top + cardH * 0.36f
        textPaint.textSize = tSize * 0.82f
        for (line in lines.take(4)) {
            canvas.drawText(line.take(36), rect.left + 22f, ty, textPaint)
            ty += cardH * 0.14f
        }
        textPaint.typeface = oldType
        canvas.restore()
    }

    private fun drawBreakingNewsInsert(canvas: Canvas, w: Int, h: Int, ins: StoryInsertDef, t: Float) {
        val wf = w.toFloat()
        val hf = h.toFloat()

        // Top-left LIVE badge
        val badgeW = wf * 0.16f
        val badgeH = hf * 0.065f
        val bRect = RectF(wf * 0.04f, hf * 0.05f, wf * 0.04f + badgeW, hf * 0.05f + badgeH)
        fillPaint.color = Color.parseColor("#DC2626")
        canvas.drawRoundRect(bRect, 8f, 8f, fillPaint)
        val blink = sin(t * 7f) > -0.2f
        if (blink) {
            fillPaint.color = Color.WHITE
            canvas.drawCircle(bRect.left + badgeH * 0.36f, bRect.centerY(), badgeH * 0.16f, fillPaint)
        }
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = (badgeH * 0.56f).coerceIn(12f, 28f)
        textPaint.color = Color.WHITE
        canvas.drawText("LIVE", bRect.left + badgeH * 0.65f, bRect.centerY() + textPaint.textSize * 0.35f, textPaint)

        // Lower-third banner
        val barH = hf * 0.14f
        val barTop = hf - barH - hf * 0.03f
        fillPaint.color = Color.parseColor("#B91C1C")
        canvas.drawRect(0f, barTop, wf * 0.34f, barTop + barH * 0.55f, fillPaint)
        fillPaint.color = Color.argb(235, 15, 23, 42)
        canvas.drawRect(wf * 0.34f, barTop, wf, barTop + barH * 0.55f, fillPaint)
        fillPaint.color = Color.parseColor("#FACC15")
        canvas.drawRect(0f, barTop + barH * 0.55f, wf, barTop + barH, fillPaint)

        textPaint.textSize = (barH * 0.30f).coerceIn(13f, 28f)
        textPaint.color = Color.WHITE
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("BREAKING NEWS", wf * 0.03f, barTop + barH * 0.39f, textPaint)
        canvas.drawText(ins.title.ifBlank { "MYSTERIOUS INCIDENT REPORTED" }.take(38), wf * 0.36f, barTop + barH * 0.39f, textPaint)

        // Scrolling ticker
        val ticker = (ins.lines.joinToString("  •  ").ifBlank { ins.subtitle.ifBlank { "Authorities investigating late-night report • Stay tuned for live updates" } })
        textPaint.textSize = (barH * 0.26f).coerceIn(11f, 24f)
        textPaint.color = Color.parseColor("#0B0D12")
        val tw = textPaint.measureText(ticker).coerceAtLeast(wf * 0.5f)
        val scrollX = wf - ((t * 140f) % (wf + tw))
        canvas.drawText(ticker, scrollX, barTop + barH * 0.86f, textPaint)
    }

    private fun drawCctvHudInsert(canvas: Canvas, w: Int, h: Int, ins: StoryInsertDef, t: Float) {
        val wf = w.toFloat()
        val hf = h.toFloat()

        // Night-vision green tint + scanlines
        fillPaint.color = Color.argb(38, 16, 185, 129)
        canvas.drawRect(0f, 0f, wf, hf, fillPaint)
        fillPaint.color = Color.argb(24, 0, 0, 0)
        var sy = 0f
        while (sy < hf) {
            canvas.drawRect(0f, sy, wf, sy + 2f, fillPaint)
            sy += 8f
        }

        // Corner brackets
        val m = min(w, h) * 0.045f
        val arm = min(w, h) * 0.08f
        strokePaint.color = Color.argb(210, 167, 243, 208)
        strokePaint.strokeWidth = 4f
        // TL
        canvas.drawLine(m, m, m + arm, m, strokePaint); canvas.drawLine(m, m, m, m + arm, strokePaint)
        // TR
        canvas.drawLine(wf - m, m, wf - m - arm, m, strokePaint); canvas.drawLine(wf - m, m, wf - m, m + arm, strokePaint)
        // BL
        canvas.drawLine(m, hf - m, m + arm, hf - m, strokePaint); canvas.drawLine(m, hf - m, m, hf - m - arm, strokePaint)
        // BR
        canvas.drawLine(wf - m, hf - m, wf - m - arm, hf - m, strokePaint); canvas.drawLine(wf - m, hf - m, wf - m, hf - m - arm, strokePaint)

        // Blinking REC dot
        val ts = (min(w, h) * 0.036f).coerceIn(13f, 30f)
        monoPaint.textSize = ts
        monoPaint.textAlign = Paint.Align.LEFT
        if (sin(t * 6f) > 0f) {
            fillPaint.color = Color.parseColor("#EF4444")
            canvas.drawCircle(m + 20f, m + 30f, ts * 0.34f, fillPaint)
        }
        monoPaint.color = Color.WHITE
        canvas.drawText("REC  ${ins.title.ifBlank { "CAM-04" }}", m + 42f, m + 30f + ts * 0.34f, monoPaint)

        val secInt = t.toInt()
        val ms = ((t - secInt) * 30).toInt().coerceIn(0, 29)
        val tc = String.format("00:%02d:%02d:%02d", secInt / 60, secInt % 60, ms)
        monoPaint.textAlign = Paint.Align.RIGHT
        monoPaint.color = Color.parseColor("#A7F3D0")
        canvas.drawText(tc, wf - m - 16f, m + 30f + ts * 0.34f, monoPaint)
    }

    private fun drawComicSfx(canvas: Canvas, w: Int, h: Int, sfx: ComicSfxDef, localT: Float) {
        val cx = sfx.x * w
        val cy = sfx.y * h
        val pop = (localT / 0.18f).coerceIn(0f, 1f)
        val overshoot = if (pop < 1f) 0.4f + pop * 0.72f else 1.0f + sin(localT * 10f) * 0.03f
        val baseSize = (min(w, h) * 0.11f * sfx.scale).coerceIn(28f, 120f)

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(sfx.angle)
        canvas.scale(overshoot, overshoot)

        // Starburst backing
        val burstPath = Path()
        val spikes = 14
        val outerR = baseSize * 1.35f
        val innerR = baseSize * 0.78f
        for (i in 0 until spikes * 2) {
            val r = if (i % 2 == 0) outerR else innerR
            val a = (i * Math.PI) / spikes
            val px = (cos(a) * r * 1.35f).toFloat()
            val py = (sin(a) * r * 0.75f).toFloat()
            if (i == 0) burstPath.moveTo(px, py) else burstPath.lineTo(px, py)
        }
        burstPath.close()

        fillPaint.color = sfx.bgColor
        canvas.drawPath(burstPath, fillPaint)
        strokePaint.color = Color.parseColor("#0B0D12")
        strokePaint.strokeWidth = 6f
        canvas.drawPath(burstPath, strokePaint)

        // Bold impact text with ink outline
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = baseSize
        strokePaint.color = Color.parseColor("#0B0D12")
        strokePaint.strokeWidth = (baseSize * 0.16f).coerceAtLeast(6f)
        canvas.drawText(sfx.text.uppercase(), 4f, baseSize * 0.34f + 4f, strokePaint)
        textPaint.color = sfx.color
        canvas.drawText(sfx.text.uppercase(), 0f, baseSize * 0.34f, textPaint)

        canvas.restore()
    }
}
