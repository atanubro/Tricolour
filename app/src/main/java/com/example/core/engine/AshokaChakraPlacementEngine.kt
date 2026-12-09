package com.example.core.engine

import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlin.random.Random

/**
 * Resolved canvas placement anchor for an Ashoka Chakra instance.
 */
data class ChakraPlacementAnchor(
    val centerX: Float,
    val centerY: Float,
    val outerRadius: Float
)

/**
 * Offline-first Ashoka Chakra placement and proportion engine.
 * Guarantees authentic 24-spoke geometry defaults, balanced decorative framing,
 * and safe non-clipping placement coordinates across all composition layouts.
 */
@Singleton
class AshokaChakraPlacementEngine @Inject constructor() {

    fun resolveChakraConfig(
        style: RangoliStyle,
        shape: CompositionShape,
        palette: TricolourPalette,
        rng: Random
    ): AshokaChakraConfig {
        val enabled = when (style) {
            RangoliStyle.ASHOKA_CHAKRA_INSPIRED -> true
            RangoliStyle.MODERN_MINIMALIST -> rng.nextFloat() < 0.75f
            else -> rng.nextFloat() < 0.88f
        }
        val placement = when {
            !enabled -> ChakraPlacement.NONE
            style == RangoliStyle.ASHOKA_CHAKRA_INSPIRED -> ChakraPlacement.CENTER
            style == RangoliStyle.FREEFORM_ARTISTIC && rng.nextFloat() < 0.45f -> ChakraPlacement.OFFSET_WATERMARK
            shape == CompositionShape.RECTANGULAR && rng.nextFloat() < 0.5f -> ChakraPlacement.TOP_CENTER
            else -> ChakraPlacement.CENTER
        }

        val scale = when (style) {
            RangoliStyle.ASHOKA_CHAKRA_INSPIRED -> 0.28f + rng.nextFloat() * 0.08f
            RangoliStyle.MODERN_MINIMALIST -> 0.22f + rng.nextFloat() * 0.07f
            RangoliStyle.COMPETITION_INTRICATE -> 0.17f + rng.nextFloat() * 0.05f
            else -> 0.18f + rng.nextFloat() * 0.07f
        }

        val frame = when (style) {
            RangoliStyle.ASHOKA_CHAKRA_INSPIRED -> listOf(
                ChakraFrameStyle.TRICOLOUR_RING,
                ChakraFrameStyle.SUNBURST,
                ChakraFrameStyle.LOTUS_HALO
            ).random(rng)
            RangoliStyle.MODERN_MINIMALIST -> ChakraFrameStyle.NONE
            else -> ChakraFrameStyle.entries[rng.nextInt(ChakraFrameStyle.entries.size)]
        }

        return AshokaChakraConfig(
            enabled = enabled,
            placement = placement,
            scale = scale,
            spokes = AshokaChakraGeometry.AUTHENTIC_SPOKE_COUNT,
            spokeThickness = 0.92f + rng.nextFloat() * 0.20f,
            outerRingThickness = 0.90f + rng.nextFloat() * 0.22f,
            hubSize = 0.18f + rng.nextFloat() * 0.04f,
            colorArgb = palette.chakra,
            rotationDeg = 0f,
            decorativeFrame = frame,
            showSymmetryGuide = false
        )
    }

    /**
     * Computes exact pixel-space placement anchors for one or four Ashoka Chakras
     * while preserving circular aspect ratios and safe bounds inside the canvas.
     */
    fun computePlacementAnchors(
        config: AshokaChakraConfig,
        canvasWidth: Float,
        canvasHeight: Float
    ): List<ChakraPlacementAnchor> {
        if (!config.enabled || config.placement == ChakraPlacement.NONE) return emptyList()
        if (canvasWidth <= 0f || canvasHeight <= 0f) return emptyList()

        val cx = canvasWidth / 2f
        val cy = canvasHeight / 2f
        val canvasRadius = min(canvasWidth, canvasHeight) * 0.47f
        val baseRadius = canvasRadius * config.scale.coerceIn(0.10f, 0.72f)

        val rawAnchors = when (config.placement) {
            ChakraPlacement.CENTER -> listOf(ChakraPlacementAnchor(cx, cy, baseRadius))
            ChakraPlacement.TOP_CENTER -> listOf(
                ChakraPlacementAnchor(cx, (canvasHeight * 0.28f).coerceAtLeast(baseRadius * 1.12f), baseRadius)
            )
            ChakraPlacement.OFFSET_WATERMARK -> listOf(
                ChakraPlacementAnchor(cx - canvasRadius * 0.20f, cy - canvasRadius * 0.16f, baseRadius)
            )
            ChakraPlacement.QUAD_CORNERS -> {
                val cornerRadius = baseRadius * 0.52f
                val offset = canvasRadius * 0.56f
                listOf(
                    ChakraPlacementAnchor(cx - offset, cy - offset, cornerRadius),
                    ChakraPlacementAnchor(cx + offset, cy - offset, cornerRadius),
                    ChakraPlacementAnchor(cx - offset, cy + offset, cornerRadius),
                    ChakraPlacementAnchor(cx + offset, cy + offset, cornerRadius)
                )
            }
            ChakraPlacement.NONE -> emptyList()
        }

        // Clamp every anchor so the outer rim never clips past canvas edges
        return rawAnchors.map { anchor ->
            val maxR = min(canvasWidth, canvasHeight) * 0.48f
            val safeR = anchor.outerRadius.coerceAtMost(maxR)
            val safeX = anchor.centerX.coerceIn(safeR, (canvasWidth - safeR).coerceAtLeast(safeR))
            val safeY = anchor.centerY.coerceIn(safeR, (canvasHeight - safeR).coerceAtLeast(safeR))
            ChakraPlacementAnchor(safeX, safeY, safeR)
        }
    }

    /**
     * Returns full parametric AshokaChakraGeometry models for every resolved placement anchor.
     */
    fun buildPlacedChakras(
        config: AshokaChakraConfig,
        canvasWidth: Float,
        canvasHeight: Float
    ): List<AshokaChakraGeometry.ChakraGeometryData> {
        return computePlacementAnchors(config, canvasWidth, canvasHeight).map { anchor ->
            AshokaChakraGeometry.buildGeometry(
                centerX = anchor.centerX,
                centerY = anchor.centerY,
                outerRadius = anchor.outerRadius,
                config = config
            )
        }
    }

    /**
     * Returns the inner safe ring start radius to avoid overlapping a centered Ashoka Chakra.
     */
    fun innerPatternClearanceRadius(config: AshokaChakraConfig): Float {
        return if (config.enabled && config.placement == ChakraPlacement.CENTER) {
            config.scale.coerceIn(0.10f, 0.42f)
        } else {
            0.06f
        }
    }
}
