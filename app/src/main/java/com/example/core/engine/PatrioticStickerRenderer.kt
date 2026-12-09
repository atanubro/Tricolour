package com.example.core.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure vector Canvas renderer for the Tricolour Studio Patriotic Sticker Library:
 * Indian national monuments, waving Tricolour flags & ribbons, and festive badges.
 * Renders cleanly at any resolution (live preview, 4096px PNG/JPEG, or vector PDF).
 */
object PatrioticStickerRenderer {

    fun drawSticker(
        canvas: Canvas,
        sticker: StudioStickerItem,
        canvasWidth: Float,
        canvasHeight: Float,
        palette: TricolourPalette,
        layerAlpha: Float = 1f,
        outlineOnly: Boolean = false
    ) {
        val baseSize = min(canvasWidth, canvasHeight) * sticker.scale.coerceIn(0.08f, 0.72f)
        val cx = sticker.x * canvasWidth
        val cy = sticker.y * canvasHeight
        val effectiveAlpha = (layerAlpha * sticker.opacity).coerceIn(0f, 1f)

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(sticker.rotationDeg)
        drawStickerCentered(
            canvas = canvas,
            kind = sticker.kind,
            size = baseSize,
            palette = palette,
            alpha = effectiveAlpha,
            outlineOnly = outlineOnly,
            tintOverride = sticker.tintOverrideArgb
        )
        canvas.restore()
    }

    fun drawStickerCentered(
        canvas: Canvas,
        kind: PatrioticStickerKind,
        size: Float,
        palette: TricolourPalette = TricolourPalette(),
        alpha: Float = 1f,
        outlineOnly: Boolean = false,
        tintOverride: Int? = null
    ) {
        val r = size * 0.5f
        when (kind) {
            PatrioticStickerKind.INDIA_GATE -> drawIndiaGate(canvas, r, palette, alpha, outlineOnly, tintOverride)
            PatrioticStickerKind.RED_FORT -> drawRedFort(canvas, r, palette, alpha, outlineOnly, tintOverride)
            PatrioticStickerKind.TAJ_MAHAL -> drawTajMahal(canvas, r, palette, alpha, outlineOnly, tintOverride)
            PatrioticStickerKind.ASHOKA_PILLAR -> drawAshokaPillar(canvas, r, palette, alpha, outlineOnly, tintOverride)
            PatrioticStickerKind.WAVING_TRICOLOUR_FLAG -> drawWavingFlag(canvas, r, palette, alpha, outlineOnly)
            PatrioticStickerKind.TRICOLOUR_RIBBON -> drawTricolourRibbon(canvas, r, palette, alpha, outlineOnly)
            PatrioticStickerKind.FLAG_SHIELD -> drawFlagShield(canvas, r, palette, alpha, outlineOnly)
            PatrioticStickerKind.REPUBLIC_DAY_BADGE -> drawPatrioticBadge(canvas, r, "26 JAN", "REPUBLIC DAY", palette, alpha, outlineOnly)
            PatrioticStickerKind.INDEPENDENCE_DAY_BADGE -> drawPatrioticBadge(canvas, r, "15 AUG", "JAI HIND", palette, alpha, outlineOnly)
            PatrioticStickerKind.LOTUS_HERITAGE_CREST -> drawLotusCrest(canvas, r, palette, alpha, outlineOnly)
        }
    }

    private fun drawIndiaGate(
        canvas: Canvas,
        r: Float,
        palette: TricolourPalette,
        alpha: Float,
        outlineOnly: Boolean,
        tint: Int?
    ) {
        val fill = fillPaint(tint ?: palette.saffron, alpha, outlineOnly)
        val accent = fillPaint(palette.chakra, alpha, outlineOnly)
        val stroke = strokePaint(palette.chakra, r * 0.04f, alpha)

        // Plinth base & green ceremonial lawn band
        canvas.drawRoundRect(RectF(-r * 0.85f, r * 0.68f, r * 0.85f, r * 0.84f), r * 0.06f, r * 0.06f, fillPaint(palette.green, alpha, outlineOnly))
        // Main arch body
        canvas.drawRect(-r * 0.66f, -r * 0.44f, r * 0.66f, r * 0.68f, fill)
        // Stepped cornice roof
        canvas.drawRect(-r * 0.74f, -r * 0.60f, r * 0.74f, -r * 0.44f, fill)
        canvas.drawRect(-r * 0.56f, -r * 0.74f, r * 0.56f, -r * 0.60f, fill)
        canvas.drawRect(-r * 0.34f, -r * 0.84f, r * 0.34f, -r * 0.74f, accent)

        // Central grand arch cutout
        val archPath = Path().apply {
            moveTo(-r * 0.28f, r * 0.68f)
            lineTo(-r * 0.28f, r * 0.06f)
            arcTo(RectF(-r * 0.28f, -r * 0.24f, r * 0.28f, r * 0.34f), 180f, 180f, false)
            lineTo(r * 0.28f, r * 0.68f)
            close()
        }
        canvas.drawPath(archPath, fillPaint(palette.white, alpha, outlineOnly))
        canvas.drawPath(archPath, stroke)

        // Amar Jawan flame motif in center
        val flame = Path().apply {
            moveTo(0f, r * 0.22f)
            cubicTo(-r * 0.10f, r * 0.38f, -r * 0.06f, r * 0.56f, 0f, r * 0.62f)
            cubicTo(r * 0.06f, r * 0.56f, r * 0.10f, r * 0.38f, 0f, r * 0.22f)
            close()
        }
        canvas.drawPath(flame, fillPaint(palette.saffron, alpha, outlineOnly))
        canvas.drawRect(-r * 0.66f, -r * 0.44f, r * 0.66f, r * 0.68f, stroke)
    }

    private fun drawRedFort(
        canvas: Canvas,
        r: Float,
        palette: TricolourPalette,
        alpha: Float,
        outlineOnly: Boolean,
        tint: Int?
    ) {
        val sandstone = fillPaint(tint ?: Color.parseColor("#C84B28"), alpha, outlineOnly)
        val whiteFill = fillPaint(palette.white, alpha, outlineOnly)
        val stroke = strokePaint(palette.chakra, r * 0.035f, alpha)

        // Lower rampart walls
        canvas.drawRect(-r * 0.86f, r * 0.06f, r * 0.86f, r * 0.78f, sandstone)
        // Two flanking octagonal towers
        canvas.drawRect(-r * 0.78f, -r * 0.36f, -r * 0.44f, r * 0.78f, sandstone)
        canvas.drawRect(r * 0.44f, -r * 0.36f, r * 0.78f, r * 0.78f, sandstone)
        // Central Lahori Gate pavilion
        canvas.drawRect(-r * 0.34f, -r * 0.24f, r * 0.34f, r * 0.78f, sandstone)

        // White chhatri domes atop towers & center
        listOf(-r * 0.61f, 0f, r * 0.61f).forEachIndexed { idx, cx ->
            val domeR = if (idx == 1) r * 0.20f else r * 0.16f
            val domeY = if (idx == 1) -r * 0.34f else -r * 0.44f
            canvas.drawArc(RectF(cx - domeR, domeY - domeR, cx + domeR, domeY + domeR), 180f, 180f, true, whiteFill)
            canvas.drawArc(RectF(cx - domeR, domeY - domeR, cx + domeR, domeY + domeR), 180f, 180f, false, stroke)
        }

        // Miniature Tricolour flag flying atop center mast
        canvas.drawLine(0f, -r * 0.54f, 0f, -r * 0.88f, stroke)
        val fw = r * 0.34f
        val fh = r * 0.22f
        canvas.drawRect(0f, -r * 0.88f, fw, -r * 0.88f + fh / 3f, fillPaint(palette.saffron, alpha, outlineOnly))
        canvas.drawRect(0f, -r * 0.88f + fh / 3f, fw, -r * 0.88f + 2f * fh / 3f, whiteFill)
        canvas.drawRect(0f, -r * 0.88f + 2f * fh / 3f, fw, -r * 0.88f + fh, fillPaint(palette.green, alpha, outlineOnly))

        // Central pointed arch entrance
        val gate = Path().apply {
            moveTo(-r * 0.18f, r * 0.78f)
            lineTo(-r * 0.18f, r * 0.32f)
            quadTo(0f, r * 0.08f, r * 0.18f, r * 0.32f)
            lineTo(r * 0.18f, r * 0.78f)
            close()
        }
        canvas.drawPath(gate, whiteFill)
        canvas.drawPath(gate, stroke)
    }

    private fun drawTajMahal(
        canvas: Canvas,
        r: Float,
        palette: TricolourPalette,
        alpha: Float,
        outlineOnly: Boolean,
        tint: Int?
    ) {
        val marble = fillPaint(tint ?: palette.white, alpha, outlineOnly)
        val stroke = strokePaint(palette.chakra, r * 0.036f, alpha)

        // Reflecting pool & green terrace
        canvas.drawRoundRect(RectF(-r * 0.88f, r * 0.62f, r * 0.88f, r * 0.80f), r * 0.06f, r * 0.06f, fillPaint(palette.green, alpha, outlineOnly))

        // Side minarets
        listOf(-r * 0.78f, r * 0.70f).forEach { mx ->
            canvas.drawRect(mx, -r * 0.22f, mx + r * 0.08f, r * 0.62f, marble)
            canvas.drawRect(mx, -r * 0.22f, mx + r * 0.08f, r * 0.62f, stroke)
        }

        // Main mausoleum facade
        canvas.drawRect(-r * 0.56f, 0f, r * 0.56f, r * 0.62f, marble)
        canvas.drawRect(-r * 0.56f, 0f, r * 0.56f, r * 0.62f, stroke)

        // Central bulbous onion dome
        val dome = Path().apply {
            moveTo(-r * 0.34f, 0f)
            cubicTo(-r * 0.42f, -r * 0.38f, -r * 0.14f, -r * 0.58f, 0f, -r * 0.76f)
            cubicTo(r * 0.14f, -r * 0.58f, r * 0.42f, -r * 0.38f, r * 0.34f, 0f)
            close()
        }
        canvas.drawPath(dome, marble)
        canvas.drawPath(dome, stroke)
        // Spire finial
        canvas.drawLine(0f, -r * 0.76f, 0f, -r * 0.90f, strokePaint(palette.saffron, r * 0.04f, alpha))

        // Central Pishtaq arch
        val arch = Path().apply {
            moveTo(-r * 0.22f, r * 0.62f)
            lineTo(-r * 0.22f, r * 0.22f)
            quadTo(0f, r * 0.04f, r * 0.22f, r * 0.22f)
            lineTo(r * 0.22f, r * 0.62f)
            close()
        }
        canvas.drawPath(arch, fillPaint(palette.saffron, alpha * 0.28f, outlineOnly))
        canvas.drawPath(arch, stroke)
    }

    private fun drawAshokaPillar(
        canvas: Canvas,
        r: Float,
        palette: TricolourPalette,
        alpha: Float,
        outlineOnly: Boolean,
        tint: Int?
    ) {
        val gold = fillPaint(tint ?: palette.accent, alpha, outlineOnly)
        val stroke = strokePaint(palette.chakra, r * 0.038f, alpha)

        // Shaft & stepped base
        canvas.drawRect(-r * 0.16f, -r * 0.02f, r * 0.16f, r * 0.74f, gold)
        canvas.drawRoundRect(RectF(-r * 0.46f, r * 0.68f, r * 0.46f, r * 0.86f), r * 0.06f, r * 0.06f, fillPaint(palette.green, alpha, outlineOnly))

        // Inverted bell lotus capital
        val bell = Path().apply {
            moveTo(-r * 0.32f, r * 0.02f)
            quadTo(-r * 0.22f, -r * 0.18f, -r * 0.20f, -r * 0.26f)
            lineTo(r * 0.20f, -r * 0.26f)
            quadTo(r * 0.22f, -r * 0.18f, r * 0.32f, r * 0.02f)
            close()
        }
        canvas.drawPath(bell, fillPaint(palette.saffron, alpha, outlineOnly))
        canvas.drawPath(bell, stroke)

        // Abacus drum with mini Chakra
        canvas.drawRoundRect(RectF(-r * 0.36f, -r * 0.48f, r * 0.36f, -r * 0.24f), r * 0.06f, r * 0.06f, fillPaint(palette.white, alpha, outlineOnly))
        canvas.drawRoundRect(RectF(-r * 0.36f, -r * 0.48f, r * 0.36f, -r * 0.24f), r * 0.06f, r * 0.06f, stroke)
        drawMiniChakra(canvas, 0f, -r * 0.36f, r * 0.10f, palette.chakra, alpha)

        // Stylized Lion Capital crown silhouette
        val crown = Path().apply {
            moveTo(-r * 0.30f, -r * 0.48f)
            lineTo(-r * 0.26f, -r * 0.78f)
            quadTo(-r * 0.12f, -r * 0.88f, 0f, -r * 0.80f)
            quadTo(r * 0.12f, -r * 0.88f, r * 0.26f, -r * 0.78f)
            lineTo(r * 0.30f, -r * 0.48f)
            close()
        }
        canvas.drawPath(crown, gold)
        canvas.drawPath(crown, stroke)
    }

    private fun drawWavingFlag(
        canvas: Canvas,
        r: Float,
        palette: TricolourPalette,
        alpha: Float,
        outlineOnly: Boolean
    ) {
        val poleX = -r * 0.68f
        val polePaint = strokePaint(palette.chakra, r * 0.065f, alpha)
        canvas.drawLine(poleX, -r * 0.82f, poleX, r * 0.84f, polePaint)
        canvas.drawCircle(poleX, -r * 0.84f, r * 0.07f, fillPaint(palette.accent, alpha, outlineOnly))

        val left = poleX + r * 0.04f
        val right = r * 0.78f
        val top = -r * 0.72f
        val bandH = r * 0.34f
        val wave = r * 0.10f

        fun drawBand(y0: Float, color: Int) {
            val y1 = y0 + bandH
            val path = Path().apply {
                moveTo(left, y0)
                cubicTo(left + (right - left) * 0.35f, y0 - wave, left + (right - left) * 0.65f, y0 + wave, right, y0)
                lineTo(right, y1)
                cubicTo(left + (right - left) * 0.65f, y1 + wave, left + (right - left) * 0.35f, y1 - wave, left, y1)
                close()
            }
            canvas.drawPath(path, fillPaint(color, alpha, outlineOnly))
            canvas.drawPath(path, strokePaint(palette.chakra, r * 0.018f, alpha * 0.6f))
        }

        drawBand(top, palette.saffron)
        drawBand(top + bandH, palette.white)
        drawBand(top + bandH * 2f, palette.green)

        // Authentic 24-spoke Chakra centered in white band
        drawMiniChakra(
            canvas = canvas,
            cx = (left + right) / 2f,
            cy = top + bandH * 1.5f,
            radius = bandH * 0.42f,
            colorArgb = palette.chakra,
            alpha = alpha
        )
    }

    private fun drawTricolourRibbon(
        canvas: Canvas,
        r: Float,
        palette: TricolourPalette,
        alpha: Float,
        outlineOnly: Boolean
    ) {
        val bandH = r * 0.24f
        val colors = listOf(palette.saffron, palette.white, palette.green)
        colors.forEachIndexed { idx, col ->
            val y0 = -bandH * 1.5f + idx * bandH
            val y1 = y0 + bandH
            val path = Path().apply {
                moveTo(-r * 0.88f, y0 + r * 0.14f)
                cubicTo(-r * 0.30f, y0 - r * 0.28f, r * 0.30f, y0 + r * 0.28f, r * 0.88f, y0 - r * 0.14f)
                lineTo(r * 0.88f, y1 - r * 0.14f)
                cubicTo(r * 0.30f, y1 + r * 0.28f, -r * 0.30f, y1 - r * 0.28f, -r * 0.88f, y1 + r * 0.14f)
                close()
            }
            canvas.drawPath(path, fillPaint(col, alpha, outlineOnly))
            canvas.drawPath(path, strokePaint(palette.chakra, r * 0.018f, alpha * 0.5f))
        }
        drawMiniChakra(canvas, 0f, 0f, r * 0.18f, palette.chakra, alpha)
    }

    private fun drawFlagShield(
        canvas: Canvas,
        r: Float,
        palette: TricolourPalette,
        alpha: Float,
        outlineOnly: Boolean
    ) {
        val shieldPath = Path().apply {
            moveTo(0f, -r * 0.84f)
            lineTo(r * 0.72f, -r * 0.56f)
            lineTo(r * 0.66f, r * 0.12f)
            cubicTo(r * 0.58f, r * 0.56f, r * 0.24f, r * 0.76f, 0f, r * 0.88f)
            cubicTo(-r * 0.24f, r * 0.76f, -r * 0.58f, r * 0.56f, -r * 0.66f, r * 0.12f)
            lineTo(-r * 0.72f, -r * 0.56f)
            close()
        }
        canvas.save()
        canvas.clipPath(shieldPath)
        canvas.drawRect(-r, -r, r, -r * 0.24f, fillPaint(palette.saffron, alpha, outlineOnly))
        canvas.drawRect(-r, -r * 0.24f, r, r * 0.26f, fillPaint(palette.white, alpha, outlineOnly))
        canvas.drawRect(-r, r * 0.26f, r, r, fillPaint(palette.green, alpha, outlineOnly))
        drawMiniChakra(canvas, 0f, 0.01f * r, r * 0.21f, palette.chakra, alpha)
        canvas.restore()

        canvas.drawPath(shieldPath, strokePaint(palette.accent, r * 0.07f, alpha))
        canvas.drawPath(shieldPath, strokePaint(palette.chakra, r * 0.03f, alpha))
    }

    private fun drawPatrioticBadge(
        canvas: Canvas,
        r: Float,
        headline: String,
        subtitle: String,
        palette: TricolourPalette,
        alpha: Float,
        outlineOnly: Boolean
    ) {
        // Scalloped ceremonial rosette outer seal
        val rosette = Path()
        val points = 24
        for (i in 0 until points * 2) {
            val angle = i * PI / points
            val rad = if (i % 2 == 0) r * 0.88f else r * 0.76f
            val x = (rad * cos(angle)).toFloat()
            val y = (rad * sin(angle)).toFloat()
            if (i == 0) rosette.moveTo(x, y) else rosette.lineTo(x, y)
        }
        rosette.close()
        canvas.drawPath(rosette, fillPaint(palette.saffron, alpha, outlineOnly))
        canvas.drawCircle(0f, 0f, r * 0.70f, fillPaint(palette.white, alpha, outlineOnly))
        canvas.drawCircle(0f, 0f, r * 0.62f, strokePaint(palette.green, r * 0.07f, alpha))
        canvas.drawCircle(0f, 0f, r * 0.52f, strokePaint(palette.chakra, r * 0.025f, alpha))

        drawMiniChakra(canvas, 0f, -r * 0.24f, r * 0.16f, palette.chakra, alpha)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = applyAlpha(palette.chakra, alpha)
            textAlign = Paint.Align.CENTER
            textSize = r * 0.26f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = applyAlpha(palette.green, alpha)
            textAlign = Paint.Align.CENTER
            textSize = r * 0.145f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(headline, 0f, r * 0.22f, headPaint)
        canvas.drawText(subtitle, 0f, r * 0.42f, subPaint)
    }

    private fun drawLotusCrest(
        canvas: Canvas,
        r: Float,
        palette: TricolourPalette,
        alpha: Float,
        outlineOnly: Boolean
    ) {
        val stroke = strokePaint(palette.chakra, r * 0.028f, alpha)
        val petalAngles = listOf(-62f, -34f, 0f, 34f, 62f)
        petalAngles.forEachIndexed { idx, deg ->
            canvas.save()
            canvas.rotate(deg, 0f, r * 0.44f)
            val len = if (idx == 2) r * 1.10f else if (idx == 1 || idx == 3) r * 0.96f else r * 0.80f
            val wid = r * 0.24f
            val p = Path().apply {
                moveTo(0f, r * 0.44f)
                cubicTo(-wid, r * 0.44f - len * 0.42f, -wid * 0.72f, r * 0.44f - len * 0.85f, 0f, r * 0.44f - len)
                cubicTo(wid * 0.72f, r * 0.44f - len * 0.85f, wid, r * 0.44f - len * 0.42f, 0f, r * 0.44f)
                close()
            }
            val color = when (idx) {
                0, 4 -> palette.green
                1, 3 -> palette.saffron
                else -> palette.white
            }
            canvas.drawPath(p, fillPaint(color, alpha, outlineOnly))
            canvas.drawPath(p, stroke)
            canvas.restore()
        }
        drawMiniChakra(canvas, 0f, r * 0.08f, r * 0.16f, palette.chakra, alpha)
        // Base green lotus leaves
        canvas.drawArc(RectF(-r * 0.65f, r * 0.36f, r * 0.65f, r * 0.76f), 0f, 180f, true, fillPaint(palette.green, alpha, outlineOnly))
    }

    private fun drawMiniChakra(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        colorArgb: Int,
        alpha: Float
    ) {
        val geom = AshokaChakraGeometry.buildGeometry(
            centerX = cx,
            centerY = cy,
            outerRadius = radius,
            config = AshokaChakraConfig(spokes = 24, colorArgb = colorArgb)
        )
        val rimStroke = (geom.outerRadius - geom.innerRimRadius).coerceAtLeast(1.4f)
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = rimStroke
            color = applyAlpha(colorArgb, alpha)
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = applyAlpha(colorArgb, alpha)
        }
        canvas.drawCircle(cx, cy, (geom.outerRadius + geom.innerRimRadius) / 2f, rimPaint)
        canvas.drawCircle(cx, cy, geom.hubRadius, fill)
        val spokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (radius * 0.055f).coerceAtLeast(0.8f)
            color = applyAlpha(colorArgb, alpha)
        }
        geom.spokes.forEach { sp ->
            val tip = sp.vertices[2]
            canvas.drawLine(cx, cy, tip.x, tip.y, spokePaint)
        }
    }

    private fun fillPaint(colorArgb: Int, alpha: Float, outlineOnly: Boolean): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = if (outlineOnly) Paint.Style.STROKE else Paint.Style.FILL
            strokeWidth = if (outlineOnly) 2f else 0f
            color = if (outlineOnly) applyAlpha(Color.parseColor("#1D2440"), alpha) else applyAlpha(colorArgb, alpha)
        }

    private fun strokePaint(colorArgb: Int, width: Float, alpha: Float): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = width.coerceAtLeast(1.2f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = applyAlpha(colorArgb, alpha)
        }

    private fun applyAlpha(colorArgb: Int, factor: Float): Int {
        val baseAlpha = Color.alpha(colorArgb)
        val newAlpha = (baseAlpha * factor.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return Color.argb(newAlpha, Color.red(colorArgb), Color.green(colorArgb), Color.blue(colorArgb))
    }
}
