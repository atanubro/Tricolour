package com.example.core.engine

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class RenderOptions(
    val transparentBackground: Boolean = false,
    val forceWhiteBackground: Boolean = false,
    val outlineOnly: Boolean = false,
    val showConstructionGrid: Boolean = false,
    val showSymmetryAxes: Boolean = false,
    val maxStage: Int = 8, // 1..8 progressive stage rendering for Step-by-Step Construction Guide
    val importedBitmap: Bitmap? = null
)

/**
 * Resolution-independent vector Canvas renderer for Tricolour Art & Rangoli Studio.
 * Uses smooth Bézier paths, polar coordinates, and radial transforms so live previews,
 * interactive zoom/pan, 4096×4096 PNG exports, and vector PDFs render razor-sharp.
 */
object DesignVectorRenderer {

    fun render(
        canvas: Canvas,
        width: Float,
        height: Float,
        config: DesignConfig,
        studioState: StudioDrawingState = StudioDrawingState(),
        options: RenderOptions = RenderOptions()
    ) {
        val cx = width / 2f
        val cy = height / 2f
        val radius = min(width, height) * 0.47f
        val layers = config.layers

        // Stage 0: Background
        if (!options.transparentBackground && layers.backgroundVisible) {
            val bgColor = when {
                options.outlineOnly || options.forceWhiteBackground -> Color.WHITE
                studioState.backgroundOverrideArgb != null -> studioState.backgroundOverrideArgb
                else -> config.palette.background
            }
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = applyAlpha(bgColor, layers.backgroundOpacity)
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, width, height, bgPaint)

            if (!options.outlineOnly && studioState.flagTemplate != FlagCompositionTemplate.NONE) {
                drawFlagCompositionTemplate(canvas, width, height, config, studioState.flagTemplate, layers.backgroundOpacity)
            }
        }

        // Optional Imported Reference Image underlay (Studio Image Import)
        if (options.importedBitmap != null && !options.outlineOnly) {
            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (studioState.importedImageAlpha.coerceIn(0.05f, 1f) * 255).toInt()
            }
            val dst = fitCenterRect(options.importedBitmap.width.toFloat(), options.importedBitmap.height.toFloat(), width, height)
            canvas.drawBitmap(options.importedBitmap, null, dst, imgPaint)
        }

        // Stage 1: Construction Dot Grid & Radial Symmetry Guides
        val drawGrid = options.showConstructionGrid || config.showDotGrid || options.maxStage == 1
        if (drawGrid) {
            drawDotGrid(canvas, cx, cy, radius, config.dotGridRows, options.outlineOnly)
        }
        val drawAxes = options.showSymmetryAxes || config.chakraConfig.showSymmetryGuide || options.maxStage <= 2
        if (drawAxes) {
            drawSymmetryGuides(canvas, cx, cy, radius, config.symmetryFold, config.rings)
        }

        if (options.maxStage < 2) {
            // Draw center point marker for stage 1
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C85A0A")
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, radius * 0.018f, dotPaint)
            return
        }

        // Determine how many rings to draw based on progressive tutorial stage
        val ringsTotal = config.rings.size
        val visibleRingCount = when {
            options.maxStage <= 2 -> 0
            options.maxStage == 3 -> (ringsTotal / 3).coerceAtLeast(1).coerceAtMost(ringsTotal)
            options.maxStage == 4 -> ((ringsTotal * 2) / 3).coerceAtLeast(1).coerceAtMost(ringsTotal)
            else -> ringsTotal
        }
        val outlineStageMode = options.outlineOnly || options.maxStage in 3..6

        // Global design rotation
        canvas.save()
        canvas.rotate(config.rotationDeg, cx, cy)

        // Stage 3..5 & 7..8: Main Procedural Pattern Rings (outer-to-inner for clean layered overlap)
        if (layers.mainPatternVisible && visibleRingCount > 0) {
            withLayerBlend(canvas, width, height, layers.mainPatternBlend) {
                val activeRings = config.rings.take(visibleRingCount)
                for (ring in activeRings.asReversed()) {
                    drawRingLayer(
                        canvas = canvas,
                        cx = cx,
                        cy = cy,
                        maxRadius = radius,
                        ring = ring,
                        config = config,
                        layerAlpha = layers.mainPatternOpacity * ring.opacity,
                        outlineOnly = outlineStageMode,
                        drawFinishingDetails = !outlineStageMode && options.maxStage >= 8
                    )
                }
            }
        }

        // Freeform / Square Corner Flourishes (Decorative Elements layer)
        if (layers.decorativeVisible && options.maxStage >= 5) {
            withLayerBlend(canvas, width, height, layers.decorativeBlend) {
                drawDecorativeElements(
                    canvas = canvas,
                    width = width,
                    height = height,
                    cx = cx,
                    cy = cy,
                    radius = radius,
                    config = config,
                    alpha = layers.decorativeOpacity,
                    outlineOnly = outlineStageMode
                )
            }
        }

        // Stage 6: Decorative Border Frame
        if (layers.bordersVisible && options.maxStage >= 6 && config.borderStyle != BorderStyle.NONE) {
            withLayerBlend(canvas, width, height, layers.bordersBlend) {
                drawBorder(
                    canvas = canvas,
                    width = width,
                    height = height,
                    cx = cx,
                    cy = cy,
                    radius = radius,
                    config = config,
                    alpha = layers.bordersOpacity,
                    outlineOnly = outlineStageMode
                )
            }
        }

        // Stage 2: Ashoka Chakra Layer (drawn crisp on top of center!)
        if (layers.chakraVisible && config.chakraConfig.enabled && config.chakraConfig.placement != ChakraPlacement.NONE) {
            withLayerBlend(canvas, width, height, layers.chakraBlend) {
                drawChakraLayer(
                    canvas = canvas,
                    width = width,
                    height = height,
                    cx = cx,
                    cy = cy,
                    radius = radius,
                    config = config,
                    alpha = layers.chakraOpacity,
                    outlineOnly = options.outlineOnly
                )
            }
        }

        canvas.restore()

        // Studio Vector Shapes & Freehand Artwork Layer
        if (layers.freehandVisible) {
            withLayerBlend(canvas, width, height, layers.freehandBlend) {
                drawStudioShapes(canvas, width, height, studioState.shapes, layers.freehandOpacity, options.outlineOnly)
                drawStudioStrokes(canvas, width, height, studioState.strokes, layers.freehandOpacity)
            }
        }

        // Studio Vector Stickers Layer (Monuments, Flags & Patriotic Badges)
        if (layers.stickersVisible && studioState.stickers.isNotEmpty()) {
            withLayerBlend(canvas, width, height, layers.stickersBlend) {
                studioState.stickers.forEach { sticker ->
                    PatrioticStickerRenderer.drawSticker(
                        canvas = canvas,
                        sticker = sticker,
                        canvasWidth = width,
                        canvasHeight = height,
                        palette = config.palette,
                        layerAlpha = layers.stickersOpacity,
                        outlineOnly = options.outlineOnly
                    )
                }
            }
        }

        // Text & Typography Layer
        if (layers.textVisible) {
            withLayerBlend(canvas, width, height, layers.textBlend) {
                if (config.overlayText.isNotBlank()) {
                    drawOverlayBannerText(canvas, width, height, config, layers.textOpacity, options.outlineOnly)
                }
                drawStudioTexts(canvas, width, height, studioState.texts, layers.textOpacity, options.outlineOnly)
            }
        }
    }

    private inline fun withLayerBlend(
        canvas: Canvas,
        width: Float,
        height: Float,
        blendMode: LayerBlendMode,
        block: () -> Unit
    ) {
        if (blendMode == LayerBlendMode.NORMAL) {
            block()
            return
        }
        val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            layerPaint.blendMode = when (blendMode) {
                LayerBlendMode.NORMAL -> BlendMode.SRC_OVER
                LayerBlendMode.MULTIPLY -> BlendMode.MULTIPLY
                LayerBlendMode.SCREEN -> BlendMode.SCREEN
                LayerBlendMode.OVERLAY -> BlendMode.OVERLAY
                LayerBlendMode.DARKEN -> BlendMode.DARKEN
                LayerBlendMode.LIGHTEN -> BlendMode.LIGHTEN
                LayerBlendMode.SOFT_LIGHT -> BlendMode.SOFT_LIGHT
                LayerBlendMode.ADD -> BlendMode.PLUS
            }
        } else {
            val mode = when (blendMode) {
                LayerBlendMode.NORMAL -> PorterDuff.Mode.SRC_OVER
                LayerBlendMode.MULTIPLY -> PorterDuff.Mode.MULTIPLY
                LayerBlendMode.SCREEN -> PorterDuff.Mode.SCREEN
                LayerBlendMode.OVERLAY, LayerBlendMode.SOFT_LIGHT -> PorterDuff.Mode.OVERLAY
                LayerBlendMode.DARKEN -> PorterDuff.Mode.DARKEN
                LayerBlendMode.LIGHTEN -> PorterDuff.Mode.LIGHTEN
                LayerBlendMode.ADD -> PorterDuff.Mode.ADD
            }
            layerPaint.xfermode = PorterDuffXfermode(mode)
        }
        val saveId = canvas.saveLayer(0f, 0f, width, height, layerPaint)
        try {
            block()
        } finally {
            canvas.restoreToCount(saveId)
        }
    }

    private fun drawFlagCompositionTemplate(
        canvas: Canvas,
        width: Float,
        height: Float,
        config: DesignConfig,
        template: FlagCompositionTemplate,
        alpha: Float
    ) {
        val saffron = adjustIntensity(config.palette.saffron, config.colorIntensity)
        val white = config.palette.white
        val green = adjustIntensity(config.palette.green, config.colorIntensity)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        when (template) {
            FlagCompositionTemplate.NONE -> Unit
            FlagCompositionTemplate.TRICOLOUR_WAVE -> {
                val topPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(width, 0f)
                    lineTo(width, height * 0.30f)
                    cubicTo(width * 0.68f, height * 0.42f, width * 0.32f, height * 0.22f, 0f, height * 0.34f)
                    close()
                }
                paint.color = applyAlpha(saffron, alpha * 0.28f)
                canvas.drawPath(topPath, paint)

                val bottomPath = Path().apply {
                    moveTo(0f, height)
                    lineTo(width, height)
                    lineTo(width, height * 0.66f)
                    cubicTo(width * 0.68f, height * 0.78f, width * 0.32f, height * 0.58f, 0f, height * 0.70f)
                    close()
                }
                paint.color = applyAlpha(green, alpha * 0.28f)
                canvas.drawPath(bottomPath, paint)
            }
            FlagCompositionTemplate.RADIAL_SUNBURST -> {
                val cx = width / 2f
                val cy = height / 2f
                val maxR = min(width, height) * 0.75f
                paint.shader = RadialGradient(
                    cx, cy, maxR,
                    intArrayOf(
                        applyAlpha(white, alpha),
                        applyAlpha(saffron, alpha * 0.22f),
                        applyAlpha(green, alpha * 0.22f)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width, height, paint)
                paint.shader = null
            }
            FlagCompositionTemplate.DIAGONAL_RIBBON -> {
                val p1 = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(width * 0.52f, 0f)
                    lineTo(0f, height * 0.52f)
                    close()
                }
                paint.color = applyAlpha(saffron, alpha * 0.26f)
                canvas.drawPath(p1, paint)

                val p2 = Path().apply {
                    moveTo(width, height)
                    lineTo(width * 0.48f, height)
                    lineTo(width, height * 0.48f)
                    close()
                }
                paint.color = applyAlpha(green, alpha * 0.26f)
                canvas.drawPath(p2, paint)
            }
            FlagCompositionTemplate.POSTER_FRAME -> {
                val m = min(width, height) * 0.04f
                val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = m * 0.35f
                    color = applyAlpha(saffron, alpha * 0.75f)
                }
                canvas.drawRect(m, m, width - m, height - m, strokeP)
                strokeP.color = applyAlpha(green, alpha * 0.75f)
                canvas.drawRect(m * 1.7f, m * 1.7f, width - m * 1.7f, height - m * 1.7f, strokeP)
            }
            FlagCompositionTemplate.MANDALA_MEDALLION -> {
                val cx = width / 2f
                val cy = height / 2f
                val r = min(width, height) * 0.48f
                paint.shader = LinearGradient(
                    0f, cy - r, 0f, cy + r,
                    intArrayOf(
                        applyAlpha(saffron, alpha * 0.18f),
                        applyAlpha(white, alpha * 0.4f),
                        applyAlpha(green, alpha * 0.18f)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, r, paint)
                paint.shader = null
            }
        }
    }

    private fun drawRingLayer(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        maxRadius: Float,
        ring: RingLayerSpec,
        config: DesignConfig,
        layerAlpha: Float,
        outlineOnly: Boolean,
        drawFinishingDetails: Boolean
    ) {
        val rInner = ring.innerRadius * maxRadius
        val rOuter = (ring.outerRadius - config.spacing * 0.35f).coerceAtLeast(ring.innerRadius + 0.02f) * maxRadius
        val bandH = (rOuter - rInner).coerceAtLeast(4f)
        val count = (config.symmetryFold * ring.foldMultiplier).coerceIn(4, 64)
        val stepDeg = 360f / count
        val halfStepRad = (PI / count).toFloat()

        val primaryColor = resolveSlotColor(ring.colorSlot, config)
        val secondaryColor = resolveSlotColor(ring.secondaryColorSlot, config)
        val accentColor = resolveSlotColor(ColorSlot.ACCENT, config)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (outlineOnly) Color.TRANSPARENT else applyAlpha(primaryColor, layerAlpha)
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (maxRadius * 0.0055f).coerceAtLeast(1.4f)
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            color = if (outlineOnly) {
                Color.parseColor("#2A2F45")
            } else {
                applyAlpha(if (ring.strokeOnly) primaryColor else secondaryColor, layerAlpha * 0.92f)
            }
        }
        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (maxRadius * 0.0038f).coerceAtLeast(1.0f)
            color = if (outlineOnly) Color.parseColor("#6B7280") else applyAlpha(secondaryColor, layerAlpha * 0.85f)
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(accentColor, layerAlpha)
        }

        // Subtle base separator ring for crisp Mandala structure
        if (!outlineOnly && ring.motifType != MotifType.DOT_CLUSTER) {
            val baseGuide = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (maxRadius * 0.004f).coerceAtLeast(1.2f)
                color = applyAlpha(secondaryColor, layerAlpha * 0.55f)
            }
            canvas.drawCircle(cx, cy, rInner, baseGuide)
        }

        val sectorHalfWidth = (rInner + bandH * 0.45f) * sin(halfStepRad.toDouble()).toFloat() *
            (0.72f + config.patternDensity * 0.38f)

        val unitPath = buildMotifPath(ring.motifType, rInner, rOuter, sectorHalfWidth)

        canvas.save()
        canvas.translate(cx, cy)
        val phaseDeg = ring.phaseOffsetDeg * stepDeg
        for (i in 0 until count) {
            canvas.save()
            canvas.rotate(i * stepDeg + phaseDeg)

            if (ring.motifType == MotifType.DOT_CLUSTER) {
                val dotR = (bandH * 0.22f * (0.65f + ring.detailDensity * 0.45f)).coerceIn(2f, maxRadius * 0.03f)
                val midR = (rInner + rOuter) / 2f
                if (outlineOnly) {
                    canvas.drawCircle(0f, -midR, dotR, strokePaint)
                } else {
                    canvas.drawCircle(0f, -midR, dotR, fillPaint)
                    canvas.drawCircle(0f, -midR, dotR * 0.48f, dotPaint)
                }
                if (ring.detailDensity > 0.65f) {
                    val sideR = dotR * 0.55f
                    val sx = sectorHalfWidth * 0.48f
                    canvas.drawCircle(-sx, -(rInner + bandH * 0.35f), sideR, if (outlineOnly) strokePaint else dotPaint)
                    canvas.drawCircle(sx, -(rInner + bandH * 0.35f), sideR, if (outlineOnly) strokePaint else dotPaint)
                }
            } else {
                if (!outlineOnly && !ring.strokeOnly) {
                    canvas.drawPath(unitPath, fillPaint)
                }
                canvas.drawPath(unitPath, strokePaint)

                // Peacock eye-spot for PEACOCK_PLUME
                if (ring.motifType == MotifType.PEACOCK_PLUME && !outlineOnly) {
                    val eyeY = -(rInner + bandH * 0.64f)
                    val eyeR = (bandH * 0.18f).coerceAtMost(sectorHalfWidth * 0.52f)
                    val eyeOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        color = applyAlpha(config.palette.accent, layerAlpha)
                    }
                    val eyeInner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        color = applyAlpha(config.palette.chakra, layerAlpha)
                    }
                    canvas.drawCircle(0f, eyeY, eyeR, eyeOuter)
                    canvas.drawCircle(0f, eyeY, eyeR * 0.55f, eyeInner)
                }

                // Stage 8 finishing veins & crown beads
                if (drawFinishingDetails) {
                    if (ring.hasInnerVein && bandH > maxRadius * 0.04f) {
                        val veinPath = buildInnerVeinPath(ring.motifType, rInner, rOuter, sectorHalfWidth * 0.52f)
                        canvas.drawPath(veinPath, detailPaint)
                    }
                    if (ring.hasTipDots) {
                        val tipDotR = (maxRadius * 0.0095f).coerceAtLeast(1.8f)
                        canvas.drawCircle(0f, -(rOuter + tipDotR * 0.65f), tipDotR, dotPaint)
                    }
                }
            }

            canvas.restore()
        }
        canvas.restore()
    }

    private fun buildMotifPath(
        motif: MotifType,
        rInner: Float,
        rOuter: Float,
        halfW: Float
    ): Path {
        val path = Path()
        val band = rOuter - rInner
        when (motif) {
            MotifType.LOTUS_PETAL -> {
                path.moveTo(0f, -rInner)
                path.cubicTo(
                    -halfW * 1.12f, -(rInner + band * 0.28f),
                    -halfW * 0.92f, -(rInner + band * 0.78f),
                    0f, -rOuter
                )
                path.cubicTo(
                    halfW * 0.92f, -(rInner + band * 0.78f),
                    halfW * 1.12f, -(rInner + band * 0.28f),
                    0f, -rInner
                )
                path.close()
            }
            MotifType.POINTED_PETAL -> {
                path.moveTo(-halfW * 0.55f, -rInner)
                path.quadTo(-halfW * 0.85f, -(rInner + band * 0.55f), 0f, -rOuter)
                path.quadTo(halfW * 0.85f, -(rInner + band * 0.55f), halfW * 0.55f, -rInner)
                path.close()
            }
            MotifType.PEACOCK_PLUME -> {
                path.moveTo(0f, -rInner)
                path.cubicTo(
                    -halfW * 0.45f, -(rInner + band * 0.22f),
                    -halfW * 1.20f, -(rInner + band * 0.62f),
                    -halfW * 0.55f, -(rInner + band * 0.90f)
                )
                path.quadTo(0f, -(rOuter + band * 0.06f), halfW * 0.55f, -(rInner + band * 0.90f))
                path.cubicTo(
                    halfW * 1.20f, -(rInner + band * 0.62f),
                    halfW * 0.45f, -(rInner + band * 0.22f),
                    0f, -rInner
                )
                path.close()
            }
            MotifType.DIAMOND_LATTICE -> {
                val midR = (rInner + rOuter) * 0.5f
                path.moveTo(0f, -rInner)
                path.lineTo(-halfW * 0.92f, -midR)
                path.lineTo(0f, -rOuter)
                path.lineTo(halfW * 0.92f, -midR)
                path.close()
            }
            MotifType.TEARDROP_PAISLEY -> {
                path.moveTo(0f, -rInner)
                path.cubicTo(
                    -halfW * 1.1f, -(rInner + band * 0.20f),
                    -halfW * 0.75f, -(rInner + band * 0.85f),
                    halfW * 0.28f, -rOuter
                )
                path.cubicTo(
                    halfW * 0.95f, -(rInner + band * 0.75f),
                    halfW * 0.70f, -(rInner + band * 0.20f),
                    0f, -rInner
                )
                path.close()
            }
            MotifType.CONTINUOUS_WAVE -> {
                path.moveTo(-halfW, -(rInner + band * 0.25f))
                path.cubicTo(
                    -halfW * 0.45f, -(rInner - band * 0.1f),
                    -halfW * 0.35f, -(rOuter + band * 0.05f),
                    0f, -rOuter
                )
                path.cubicTo(
                    halfW * 0.35f, -(rOuter + band * 0.05f),
                    halfW * 0.45f, -(rInner - band * 0.1f),
                    halfW, -(rInner + band * 0.25f)
                )
            }
            MotifType.CHEVRON_STAR -> {
                path.moveTo(-halfW, -rInner)
                path.lineTo(0f, -rOuter)
                path.lineTo(halfW, -rInner)
                path.lineTo(0f, -(rInner + band * 0.32f))
                path.close()
            }
            MotifType.LEAF_VINE -> {
                path.moveTo(0f, -rInner)
                path.quadTo(-halfW * 1.05f, -(rInner + band * 0.48f), 0f, -rOuter)
                path.quadTo(halfW * 0.65f, -(rInner + band * 0.42f), 0f, -rInner)
                path.close()
            }
            MotifType.SCALLOP_ARCH -> {
                path.moveTo(-halfW, -rInner)
                path.cubicTo(
                    -halfW * 0.95f, -rOuter,
                    halfW * 0.95f, -rOuter,
                    halfW, -rInner
                )
                path.close()
            }
            MotifType.INTERLOCKING_LOOPS -> {
                val midR = (rInner + rOuter) * 0.5f
                path.moveTo(-halfW * 0.9f, -midR)
                path.cubicTo(-halfW * 0.9f, -rOuter, halfW * 0.9f, -rOuter, halfW * 0.9f, -midR)
                path.cubicTo(halfW * 0.9f, -rInner, -halfW * 0.9f, -rInner, -halfW * 0.9f, -midR)
                path.close()
            }
            MotifType.SUN_RAYS -> {
                path.moveTo(-halfW * 0.35f, -rInner)
                path.lineTo(0f, -rOuter)
                path.lineTo(halfW * 0.35f, -rInner)
                path.close()
            }
            MotifType.DOT_CLUSTER -> Unit
        }
        return path
    }

    private fun buildInnerVeinPath(
        motif: MotifType,
        rInner: Float,
        rOuter: Float,
        innerHalfW: Float
    ): Path {
        val path = Path()
        val band = rOuter - rInner
        return when (motif) {
            MotifType.LOTUS_PETAL, MotifType.POINTED_PETAL, MotifType.LEAF_VINE -> {
                path.moveTo(0f, -(rInner + band * 0.12f))
                path.lineTo(0f, -(rOuter - band * 0.18f))
                path.moveTo(0f, -(rInner + band * 0.25f))
                path.quadTo(-innerHalfW, -(rInner + band * 0.55f), 0f, -(rOuter - band * 0.22f))
                path.quadTo(innerHalfW, -(rInner + band * 0.55f), 0f, -(rInner + band * 0.25f))
                path
            }
            MotifType.DIAMOND_LATTICE, MotifType.CHEVRON_STAR -> {
                val mid = (rInner + rOuter) * 0.5f
                path.moveTo(0f, -(rInner + band * 0.22f))
                path.lineTo(-innerHalfW * 0.8f, -mid)
                path.lineTo(0f, -(rOuter - band * 0.22f))
                path.lineTo(innerHalfW * 0.8f, -mid)
                path.close()
                path
            }
            else -> {
                path.moveTo(0f, -(rInner + band * 0.18f))
                path.lineTo(0f, -(rOuter - band * 0.20f))
                path
            }
        }
    }

    private fun drawDecorativeElements(
        canvas: Canvas,
        width: Float,
        height: Float,
        cx: Float,
        cy: Float,
        radius: Float,
        config: DesignConfig,
        alpha: Float,
        outlineOnly: Boolean
    ) {
        if (config.shape == CompositionShape.SQUARE || config.shape == CompositionShape.RECTANGULAR) {
            // Draw symmetrical Tricolour lotus corner motifs in all 4 corners
            val inset = min(width, height) * 0.08f
            val cornerSize = min(width, height) * 0.14f
            val corners = listOf(
                Triple(inset, inset, 135f),
                Triple(width - inset, inset, 225f),
                Triple(width - inset, height - inset, 315f),
                Triple(inset, height - inset, 45f)
            )
            val saffronPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = if (outlineOnly) Paint.Style.STROKE else Paint.Style.FILL
                strokeWidth = 2.5f
                color = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(config.palette.saffron, alpha * 0.9f)
            }
            val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = if (outlineOnly) Paint.Style.STROKE else Paint.Style.FILL
                strokeWidth = 2.5f
                color = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(config.palette.green, alpha * 0.9f)
            }
            val petal = buildMotifPath(MotifType.LOTUS_PETAL, 0f, cornerSize, cornerSize * 0.34f)
            corners.forEach { (x, y, angle) ->
                canvas.save()
                canvas.translate(x, y)
                canvas.rotate(angle)
                canvas.drawPath(petal, saffronPaint)
                canvas.rotate(-28f)
                canvas.drawPath(petal, greenPaint)
                canvas.rotate(56f)
                canvas.drawPath(petal, greenPaint)
                canvas.restore()
            }
        }

        if (config.asymmetricAccent) {
            // Flowing Tricolour ribbon arcs for Freeform Artistic style
            val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeWidth = radius * 0.032f
                color = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(config.palette.saffron, alpha * 0.85f)
            }
            val arcRect = RectF(cx - radius * 0.96f, cy - radius * 0.96f, cx + radius * 0.96f, cy + radius * 0.96f)
            canvas.drawArc(arcRect, -145f, 110f, false, ribbonPaint)
            ribbonPaint.color = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(config.palette.green, alpha * 0.85f)
            canvas.drawArc(arcRect, 35f, 110f, false, ribbonPaint)
        }
    }

    private fun drawBorder(
        canvas: Canvas,
        width: Float,
        height: Float,
        cx: Float,
        cy: Float,
        radius: Float,
        config: DesignConfig,
        alpha: Float,
        outlineOnly: Boolean
    ) {
        val saffron = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(config.palette.saffron, alpha)
        val white = if (outlineOnly) Color.WHITE else applyAlpha(config.palette.white, alpha)
        val green = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(config.palette.green, alpha)
        val accent = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(config.palette.accent, alpha)

        val outerR = radius * 0.955f
        val innerR = radius * 0.885f

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (radius * 0.011f).coerceAtLeast(2f)
            color = saffron
        }

        when (config.borderStyle) {
            BorderStyle.NONE -> Unit
            BorderStyle.TRICOLOUR_RIBBON -> {
                if (config.shape == CompositionShape.SQUARE || config.shape == CompositionShape.RECTANGULAR) {
                    val m = min(width, height) * 0.035f
                    val bw = m * 0.34f
                    strokePaint.strokeWidth = bw
                    strokePaint.color = saffron
                    canvas.drawRect(m, m, width - m, height - m, strokePaint)
                    strokePaint.color = white
                    canvas.drawRect(m + bw * 1.1f, m + bw * 1.1f, width - m - bw * 1.1f, height - m - bw * 1.1f, strokePaint)
                    strokePaint.color = green
                    canvas.drawRect(m + bw * 2.2f, m + bw * 2.2f, width - m - bw * 2.2f, height - m - bw * 2.2f, strokePaint)
                } else {
                    val bw = (outerR - innerR) * 0.32f
                    strokePaint.strokeWidth = bw
                    strokePaint.color = saffron
                    canvas.drawCircle(cx, cy, outerR, strokePaint)
                    strokePaint.color = white
                    canvas.drawCircle(cx, cy, outerR - bw * 1.05f, strokePaint)
                    strokePaint.color = green
                    canvas.drawCircle(cx, cy, outerR - bw * 2.1f, strokePaint)
                }
            }
            BorderStyle.SCALLOPED_PETALS, BorderStyle.LOTUS_GARLAND -> {
                val count = (config.symmetryFold * 2).coerceIn(16, 48)
                val step = 360f / count
                val halfW = innerR * sin(PI / count).toFloat()
                val motif = if (config.borderStyle == BorderStyle.LOTUS_GARLAND) MotifType.LOTUS_PETAL else MotifType.SCALLOP_ARCH
                val p = buildMotifPath(motif, innerR, outerR + radius * 0.025f, halfW)
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                canvas.save()
                canvas.translate(cx, cy)
                for (i in 0 until count) {
                    canvas.save()
                    canvas.rotate(i * step)
                    if (!outlineOnly) {
                        fill.color = if (i % 2 == 0) saffron else green
                        canvas.drawPath(p, fill)
                    }
                    strokePaint.color = if (outlineOnly) Color.parseColor("#2A2F45") else accent
                    strokePaint.strokeWidth = (radius * 0.0045f).coerceAtLeast(1.2f)
                    canvas.drawPath(p, strokePaint)
                    canvas.restore()
                }
                canvas.restore()
            }
            BorderStyle.GEOMETRIC_DIAMOND -> {
                val count = (config.symmetryFold * 2).coerceIn(16, 48)
                val step = 360f / count
                val halfW = innerR * sin(PI / count).toFloat() * 0.85f
                val p = buildMotifPath(MotifType.DIAMOND_LATTICE, innerR, outerR + radius * 0.02f, halfW)
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                canvas.save()
                canvas.translate(cx, cy)
                for (i in 0 until count) {
                    canvas.save()
                    canvas.rotate(i * step)
                    if (!outlineOnly) {
                        fill.color = when (i % 3) {
                            0 -> saffron
                            1 -> white
                            else -> green
                        }
                        canvas.drawPath(p, fill)
                    }
                    strokePaint.color = if (outlineOnly) Color.parseColor("#2A2F45") else accent
                    strokePaint.strokeWidth = (radius * 0.004f).coerceAtLeast(1.2f)
                    canvas.drawPath(p, strokePaint)
                    canvas.restore()
                }
                canvas.restore()
            }
            BorderStyle.TRADITIONAL_KOLLAM -> {
                val count = (config.symmetryFold * 2).coerceIn(16, 36)
                val step = 360f / count
                val halfW = innerR * sin(PI / count).toFloat() * 1.1f
                val p = buildMotifPath(MotifType.INTERLOCKING_LOOPS, innerR, outerR, halfW)
                strokePaint.color = if (outlineOnly) Color.parseColor("#2A2F45") else white
                strokePaint.strokeWidth = (radius * 0.007f).coerceAtLeast(1.8f)
                val underStroke = Paint(strokePaint).apply {
                    color = saffron
                    strokeWidth = strokePaint.strokeWidth * 1.9f
                }
                canvas.save()
                canvas.translate(cx, cy)
                for (i in 0 until count) {
                    canvas.save()
                    canvas.rotate(i * step)
                    if (!outlineOnly) canvas.drawPath(p, underStroke)
                    canvas.drawPath(p, strokePaint)
                    canvas.restore()
                }
                canvas.restore()
            }
            BorderStyle.DOT_LACE -> {
                val count = (config.symmetryFold * 3).coerceIn(24, 72)
                val step = 360.0 / count
                val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                val r1 = innerR + (outerR - innerR) * 0.35f
                val r2 = outerR + radius * 0.015f
                for (i in 0 until count) {
                    val rad = i * step * PI / 180.0
                    val x1 = cx + r1 * cos(rad).toFloat()
                    val y1 = cy + r1 * sin(rad).toFloat()
                    dotP.color = when (i % 3) {
                        0 -> saffron
                        1 -> accent
                        else -> green
                    }
                    canvas.drawCircle(x1, y1, radius * 0.014f, dotP)
                    if (i % 2 == 0) {
                        val x2 = cx + r2 * cos(rad).toFloat()
                        val y2 = cy + r2 * sin(rad).toFloat()
                        dotP.color = if (outlineOnly) Color.parseColor("#2A2F45") else white
                        canvas.drawCircle(x2, y2, radius * 0.009f, dotP)
                    }
                }
            }
            BorderStyle.PEACOCK_FEATHER -> {
                val count = config.symmetryFold.coerceIn(8, 24)
                val step = 360f / count
                val halfW = innerR * sin(PI / count).toFloat() * 0.72f
                val p = buildMotifPath(MotifType.PEACOCK_PLUME, innerR, outerR + radius * 0.03f, halfW)
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = green
                }
                val eyeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(config.palette.chakra, alpha)
                }
                canvas.save()
                canvas.translate(cx, cy)
                for (i in 0 until count) {
                    canvas.save()
                    canvas.rotate(i * step)
                    if (!outlineOnly) canvas.drawPath(p, fill)
                    strokePaint.color = accent
                    strokePaint.strokeWidth = (radius * 0.0045f).coerceAtLeast(1.2f)
                    canvas.drawPath(p, strokePaint)
                    canvas.drawCircle(0f, -(innerR + (outerR - innerR) * 0.7f), radius * 0.014f, eyeP)
                    canvas.restore()
                }
                canvas.restore()
            }
        }
    }

    private val chakraPlacementEngine = AshokaChakraPlacementEngine()

    private fun drawChakraLayer(
        canvas: Canvas,
        width: Float,
        height: Float,
        cx: Float,
        cy: Float,
        radius: Float,
        config: DesignConfig,
        alpha: Float,
        outlineOnly: Boolean
    ) {
        val cc = config.chakraConfig
        val anchors = chakraPlacementEngine.computePlacementAnchors(
            config = cc,
            canvasWidth = width,
            canvasHeight = height
        )
        anchors.forEach { anchor ->
            drawSingleAshokaChakra(
                canvas = canvas,
                cx = anchor.centerX,
                cy = anchor.centerY,
                outerRadius = anchor.outerRadius,
                config = cc,
                palette = config.palette,
                alpha = alpha,
                outlineOnly = outlineOnly
            )
        }
    }

    fun drawSingleAshokaChakra(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outerRadius: Float,
        config: AshokaChakraConfig,
        palette: TricolourPalette,
        alpha: Float = 1f,
        outlineOnly: Boolean = false
    ) {
        val geom = AshokaChakraGeometry.buildGeometry(cx, cy, outerRadius, config)

        // Optional Decorative Framing around the Chakra
        if (config.decorativeFrame != ChakraFrameStyle.NONE) {
            drawChakraFrame(canvas, cx, cy, outerRadius, config.decorativeFrame, palette, alpha, outlineOnly)
        }

        // Crisp white backdrop disc inside the Chakra so spokes always have unmistakable contrast
        if (!outlineOnly) {
            val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = applyAlpha(palette.white, alpha)
            }
            canvas.drawCircle(cx, cy, outerRadius * 1.03f, discPaint)
        }

        val chakraColor = if (outlineOnly) Color.parseColor("#1D2440") else applyAlpha(config.colorArgb, alpha)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = chakraColor
        }
        val ringStrokeWidth = (geom.outerRadius - geom.innerRimRadius).coerceAtLeast(2f)
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (outlineOnly) (ringStrokeWidth * 0.35f).coerceAtLeast(1.8f) else ringStrokeWidth
            color = chakraColor
        }

        // Outer ring
        val midRimRadius = (geom.outerRadius + geom.innerRimRadius) * 0.5f
        if (outlineOnly) {
            canvas.drawCircle(cx, cy, geom.outerRadius, rimPaint)
            canvas.drawCircle(cx, cy, geom.innerRimRadius, rimPaint)
        } else {
            canvas.drawCircle(cx, cy, midRimRadius, rimPaint)
        }

        // Authentic tapered leaf-spindle spokes
        val spokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = if (outlineOnly) Paint.Style.STROKE else Paint.Style.FILL
            strokeWidth = (outerRadius * 0.012f).coerceAtLeast(1.1f)
            color = chakraColor
        }
        val path = Path()
        geom.spokes.forEach { spoke ->
            path.reset()
            val v = spoke.vertices
            if (v.isNotEmpty()) {
                path.moveTo(v[0].x, v[0].y)
                for (k in 1 until v.size) {
                    path.lineTo(v[k].x, v[k].y)
                }
                path.close()
                canvas.drawPath(path, spokePaint)
            }
        }

        // Authentic semi-circular scalloped beads between spokes along the inner rim
        geom.rimBeads.forEach { bead ->
            canvas.drawCircle(bead.center.x, bead.center.y, bead.radius, spokePaint)
        }

        // Central Hub
        if (outlineOnly) {
            canvas.drawCircle(cx, cy, geom.hubRadius, rimPaint)
        } else {
            canvas.drawCircle(cx, cy, geom.hubRadius, fillPaint)
            val innerDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = applyAlpha(palette.white, alpha * 0.32f)
            }
            canvas.drawCircle(cx, cy, geom.hubRadius * 0.32f, innerDot)
        }

        // Circular symmetry guide when enabled in Chakra Lab
        if (config.showSymmetryGuide) {
            val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                color = Color.parseColor("#80C85A0A")
                pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
            }
            canvas.drawCircle(cx, cy, outerRadius * 1.18f, guidePaint)
            val step = AshokaChakraGeometry.angularSeparationDeg(config.spokes)
            for (i in 0 until config.spokes) {
                val rad = (config.rotationDeg - 90.0 + i * step) * PI / 180.0
                canvas.drawLine(
                    cx,
                    cy,
                    cx + outerRadius * 1.22f * cos(rad).toFloat(),
                    cy + outerRadius * 1.22f * sin(rad).toFloat(),
                    guidePaint
                )
            }
        }
    }

    private fun drawChakraFrame(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outerRadius: Float,
        frame: ChakraFrameStyle,
        palette: TricolourPalette,
        alpha: Float,
        outlineOnly: Boolean
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (frame) {
            ChakraFrameStyle.NONE -> Unit
            ChakraFrameStyle.TRICOLOUR_RING -> {
                p.style = Paint.Style.STROKE
                val bw = outerRadius * 0.085f
                p.strokeWidth = bw
                p.color = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(palette.saffron, alpha)
                canvas.drawCircle(cx, cy, outerRadius * 1.24f, p)
                p.color = if (outlineOnly) Color.WHITE else applyAlpha(palette.white, alpha)
                canvas.drawCircle(cx, cy, outerRadius * 1.15f, p)
                p.color = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(palette.green, alpha)
                canvas.drawCircle(cx, cy, outerRadius * 1.07f, p)
            }
            ChakraFrameStyle.GOLD_BEADS -> {
                p.style = Paint.Style.FILL
                p.color = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(palette.accent, alpha)
                val count = 24
                val ringR = outerRadius * 1.13f
                val beadR = outerRadius * 0.042f
                for (i in 0 until count) {
                    val rad = (i * 360.0 / count) * PI / 180.0
                    canvas.drawCircle(cx + ringR * cos(rad).toFloat(), cy + ringR * sin(rad).toFloat(), beadR, p)
                }
            }
            ChakraFrameStyle.LOTUS_HALO -> {
                val count = 16
                val step = 360f / count
                val petal = buildMotifPath(MotifType.LOTUS_PETAL, outerRadius * 1.01f, outerRadius * 1.28f, outerRadius * 0.22f)
                p.style = if (outlineOnly) Paint.Style.STROKE else Paint.Style.FILL
                p.strokeWidth = 2f
                canvas.save()
                canvas.translate(cx, cy)
                for (i in 0 until count) {
                    canvas.save()
                    canvas.rotate(i * step)
                    p.color = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(
                        if (i % 2 == 0) palette.saffron else palette.green,
                        alpha * 0.92f
                    )
                    canvas.drawPath(petal, p)
                    canvas.restore()
                }
                canvas.restore()
            }
            ChakraFrameStyle.SUNBURST -> {
                val count = 24
                val step = 360f / count
                val ray = buildMotifPath(MotifType.SUN_RAYS, outerRadius * 1.02f, outerRadius * 1.32f, outerRadius * 0.14f)
                p.style = if (outlineOnly) Paint.Style.STROKE else Paint.Style.FILL
                p.strokeWidth = 2f
                p.color = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(palette.accent, alpha * 0.88f)
                canvas.save()
                canvas.translate(cx, cy)
                for (i in 0 until count) {
                    canvas.save()
                    canvas.rotate(i * step)
                    canvas.drawPath(ray, p)
                    canvas.restore()
                }
                canvas.restore()
            }
        }
    }

    private fun drawDotGrid(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        rows: Int,
        outlineOnly: Boolean
    ) {
        val count = rows.coerceIn(5, 19)
        val spacing = (radius * 1.85f) / (count - 1).coerceAtLeast(1)
        val startX = cx - (spacing * (count - 1)) / 2f
        val startY = cy - (spacing * (count - 1)) / 2f
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (outlineOnly) Color.parseColor("#661E293B") else Color.parseColor("#55887C6F")
        }
        val dotR = (radius * 0.0085f).coerceIn(2f, 6f)
        for (r in 0 until count) {
            for (c in 0 until count) {
                val x = startX + c * spacing
                val y = startY + r * spacing
                val dx = x - cx
                val dy = y - cy
                if (dx * dx + dy * dy <= radius * radius * 1.08f) {
                    canvas.drawCircle(x, y, dotR, dotPaint)
                }
            }
        }
    }

    private fun drawSymmetryGuides(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        symmetryFold: Int,
        rings: List<RingLayerSpec>
    ) {
        val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = Color.parseColor("#55162C75")
            pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
        }
        val lines = symmetryFold.coerceIn(4, 32)
        for (i in 0 until lines) {
            val rad = (i * 360.0 / lines) * PI / 180.0
            canvas.drawLine(
                cx,
                cy,
                cx + radius * 1.02f * cos(rad).toFloat(),
                cy + radius * 1.02f * sin(rad).toFloat(),
                guidePaint
            )
        }
        rings.forEach { ring ->
            canvas.drawCircle(cx, cy, ring.outerRadius * radius, guidePaint)
        }
    }

    private fun drawStudioShapes(
        canvas: Canvas,
        width: Float,
        height: Float,
        shapes: List<StudioShapeItem>,
        alpha: Float,
        outlineOnly: Boolean
    ) {
        val minDim = min(width, height)
        shapes.forEach { item ->
            val sx = item.startX * width
            val sy = item.startY * height
            val ex = item.endX * width
            val ey = item.endY * height
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (outlineOnly) Color.parseColor("#2A2F45") else applyAlpha(item.colorArgb, alpha)
                style = if (item.filled && !outlineOnly && item.kind != StudioShapeKind.LINE) Paint.Style.FILL else Paint.Style.STROKE
                strokeWidth = (item.strokeWidthFraction * minDim).coerceAtLeast(2f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val midX = (sx + ex) / 2f
            val midY = (sy + ey) / 2f
            val rx = kotlin.math.abs(ex - sx) / 2f
            val ry = kotlin.math.abs(ey - sy) / 2f
            val r = kotlin.math.hypot((ex - sx).toDouble(), (ey - sy).toDouble()).toFloat() / 2f

            when (item.kind) {
                StudioShapeKind.CIRCLE -> canvas.drawCircle(midX, midY, r.coerceAtLeast(6f), paint)
                StudioShapeKind.RECTANGLE -> canvas.drawRect(
                    min(sx, ex), min(sy, ey), kotlin.math.max(sx, ex), kotlin.math.max(sy, ey), paint
                )
                StudioShapeKind.LINE -> canvas.drawLine(sx, sy, ex, ey, paint)
                StudioShapeKind.DIAMOND -> {
                    val path = Path().apply {
                        moveTo(midX, midY - ry)
                        lineTo(midX + rx, midY)
                        lineTo(midX, midY + ry)
                        lineTo(midX - rx, midY)
                        close()
                    }
                    canvas.drawPath(path, paint)
                }
                StudioShapeKind.STAR_8 -> {
                    val outer = r.coerceAtLeast(10f)
                    val inner = outer * 0.44f
                    val path = Path()
                    for (i in 0 until 16) {
                        val rad = (i * 22.5 - 90.0) * PI / 180.0
                        val radLen = if (i % 2 == 0) outer else inner
                        val px = midX + radLen * cos(rad).toFloat()
                        val py = midY + radLen * sin(rad).toFloat()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    canvas.drawPath(path, paint)
                }
                StudioShapeKind.LOTUS_PETAL -> {
                    val h = (ry * 2f).coerceAtLeast(18f)
                    val w = (rx).coerceAtLeast(12f)
                    val path = Path().apply {
                        moveTo(midX, midY + h * 0.5f)
                        cubicTo(midX - w * 1.1f, midY + h * 0.15f, midX - w * 0.8f, midY - h * 0.3f, midX, midY - h * 0.5f)
                        cubicTo(midX + w * 0.8f, midY - h * 0.3f, midX + w * 1.1f, midY + h * 0.15f, midX, midY + h * 0.5f)
                        close()
                    }
                    canvas.drawPath(path, paint)
                }
            }
        }
    }

    private fun drawStudioStrokes(
        canvas: Canvas,
        width: Float,
        height: Float,
        strokes: List<StudioStroke>,
        alpha: Float
    ) {
        val minDim = min(width, height)
        val cx = width / 2f
        val cy = height / 2f
        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = (stroke.strokeWidthFraction * minDim).coerceAtLeast(2f)
                color = applyAlpha(stroke.colorArgb, stroke.alpha * alpha * if (stroke.isPencil) 0.78f else 1f)
            }
            val path = Path()
            stroke.points.forEachIndexed { idx, pt ->
                val x = pt.x * width
                val y = pt.y * height
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            val fold = stroke.mirrorSymmetryFold.coerceIn(1, 24)
            if (fold <= 1) {
                if (stroke.points.size == 1) {
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(stroke.points[0].x * width, stroke.points[0].y * height, paint.strokeWidth * 0.5f, paint)
                } else {
                    canvas.drawPath(path, paint)
                }
            } else {
                val step = 360f / fold
                for (k in 0 until fold) {
                    canvas.save()
                    canvas.rotate(k * step, cx, cy)
                    if (stroke.points.size == 1) {
                        paint.style = Paint.Style.FILL
                        canvas.drawCircle(stroke.points[0].x * width, stroke.points[0].y * height, paint.strokeWidth * 0.5f, paint)
                    } else {
                        canvas.drawPath(path, paint)
                    }
                    canvas.restore()
                }
            }
        }
    }

    private fun drawStudioTexts(
        canvas: Canvas,
        width: Float,
        height: Float,
        texts: List<StudioTextItem>,
        alpha: Float,
        outlineOnly: Boolean
    ) {
        val minDim = min(width, height)
        texts.forEach { item ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (outlineOnly) Color.parseColor("#1D2440") else applyAlpha(item.colorArgb, alpha)
                textSize = (item.sizeFraction * minDim).coerceIn(14f, minDim * 0.16f)
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(
                    if (item.serif) Typeface.SERIF else Typeface.SANS_SERIF,
                    if (item.bold) Typeface.BOLD else Typeface.NORMAL
                )
            }
            canvas.drawText(item.text, item.x * width, item.y * height, paint)
        }
    }

    private fun drawOverlayBannerText(
        canvas: Canvas,
        width: Float,
        height: Float,
        config: DesignConfig,
        alpha: Float,
        outlineOnly: Boolean
    ) {
        val minDim = min(width, height)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (outlineOnly) Color.parseColor("#1D2440") else applyAlpha(config.palette.chakra, alpha)
            textSize = minDim * 0.048f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val pillPadX = minDim * 0.04f
        val textW = textPaint.measureText(config.overlayText)
        val pillY = height * 0.935f
        if (!outlineOnly) {
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = applyAlpha(config.palette.white, alpha * 0.92f)
                style = Paint.Style.FILL
            }
            val rect = RectF(
                width / 2f - textW / 2f - pillPadX,
                pillY - textPaint.textSize * 0.95f,
                width / 2f + textW / 2f + pillPadX,
                pillY + textPaint.textSize * 0.35f
            )
            canvas.drawRoundRect(rect, 24f, 24f, pillPaint)
        }
        canvas.drawText(config.overlayText, width / 2f, pillY, textPaint)
    }

    private fun resolveSlotColor(slot: ColorSlot, config: DesignConfig): Int {
        val raw = when (slot) {
            ColorSlot.SAFFRON -> config.palette.saffron
            ColorSlot.WHITE -> config.palette.white
            ColorSlot.GREEN -> config.palette.green
            ColorSlot.CHAKRA -> config.palette.chakra
            ColorSlot.ACCENT -> config.palette.accent
        }
        return if (slot == ColorSlot.WHITE) raw else adjustIntensity(raw, config.colorIntensity)
    }

    private fun adjustIntensity(argb: Int, intensity: Float): Int {
        val factor = intensity.coerceIn(0.45f, 1.35f)
        val hsv = FloatArray(3)
        Color.colorToHSV(argb, hsv)
        hsv[1] = (hsv[1] * factor).coerceIn(0f, 1f)
        return Color.HSVToColor(Color.alpha(argb), hsv)
    }

    private fun applyAlpha(argb: Int, alpha: Float): Int {
        val a = (Color.alpha(argb) * alpha.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return (a shl 24) or (argb and 0x00FFFFFF)
    }

    private fun fitCenterRect(srcW: Float, srcH: Float, dstW: Float, dstH: Float): RectF {
        val scale = min(dstW / srcW.coerceAtLeast(1f), dstH / srcH.coerceAtLeast(1f))
        val w = srcW * scale
        val h = srcH * scale
        val left = (dstW - w) / 2f
        val top = (dstH - h) / 2f
        return RectF(left, top, left + w, top + h)
    }

    fun renderToBitmap(
        widthPx: Int,
        heightPx: Int,
        config: DesignConfig,
        studioState: StudioDrawingState = StudioDrawingState(),
        options: RenderOptions = RenderOptions()
    ): Bitmap {
        val safeW = widthPx.coerceIn(128, 4096)
        val safeH = heightPx.coerceIn(128, 4096)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        render(canvas, safeW.toFloat(), safeH.toFloat(), config, studioState, options)
        return bitmap
    }
}
