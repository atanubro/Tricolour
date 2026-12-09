package com.example.core.engine

import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Pure geometric layout specification computed offline for a Tricolour rangoli or artwork.
 */
data class GeometricStructureSpec(
    val shape: CompositionShape,
    val technique: RangoliTechnique,
    val symmetryFold: Int,
    val borderStyle: BorderStyle,
    val dotGridRows: Int,
    val baseRotationDeg: Float,
    val canvasWidthPx: Int,
    val canvasHeightPx: Int,
    val radialAxisAnglesDeg: List<Float>,
    val concentricGuideRadii: List<Float>
)

/**
 * Offline-first geometric structure engine managing composition shapes, symmetry folds (4–32),
 * border geometry, radial symmetry axes, concentric guide rings, and Sikku/Kolam dot grids.
 * Pure Kotlin with zero Android or network dependencies.
 */
@Singleton
class GeometricStructureEngine @Inject constructor() {

    val supportedSymmetries: List<Int> = listOf(4, 6, 8, 12, 16, 24, 32)

    fun resolveStructure(
        style: RangoliStyle,
        complexity: ComplexityLevel,
        rng: Random,
        shapeOverride: CompositionShape? = null,
        techniqueOverride: RangoliTechnique? = null,
        symmetryOverride: Int? = null
    ): GeometricStructureSpec {
        val shape = shapeOverride ?: pickShapeForStyle(style, rng)
        val technique = techniqueOverride ?: pickTechniqueForStyle(style, rng)
        val symmetryFold = (symmetryOverride ?: pickSymmetryForStyle(style, complexity, rng))
            .let { fold -> supportedSymmetries.minByOrNull { kotlin.math.abs(it - fold) } ?: 12 }
        val borderStyle = pickBorderForStyle(style, rng)
        val dotGridRows = dotGridRowsForComplexity(complexity)
        val baseRotation = if (symmetryFold % 2 == 0 && rng.nextBoolean()) (180f / symmetryFold) else 0f
        val (widthPx, heightPx) = canvasDimensionsForShape(shape)

        return GeometricStructureSpec(
            shape = shape,
            technique = technique,
            symmetryFold = symmetryFold,
            borderStyle = borderStyle,
            dotGridRows = dotGridRows,
            baseRotationDeg = baseRotation,
            canvasWidthPx = widthPx,
            canvasHeightPx = heightPx,
            radialAxisAnglesDeg = computeRadialAxisAngles(symmetryFold, baseRotation),
            concentricGuideRadii = computeConcentricGuideRadii(
                innerStart = 0.22f,
                outerEnd = 0.87f,
                ringCount = complexity.ringCountRange.last
            )
        )
    }

    fun pickShapeForStyle(style: RangoliStyle, rng: Random): CompositionShape = when (style) {
        RangoliStyle.TRADITIONAL_CIRCULAR,
        RangoliStyle.MANDALA,
        RangoliStyle.ASHOKA_CHAKRA_INSPIRED -> CompositionShape.CIRCULAR
        RangoliStyle.GEOMETRIC -> listOf(CompositionShape.CIRCULAR, CompositionShape.SQUARE).random(rng)
        RangoliStyle.FREEFORM_ARTISTIC -> listOf(
            CompositionShape.FREEFORM,
            CompositionShape.RECTANGULAR,
            CompositionShape.CIRCULAR
        ).random(rng)
        else -> listOf(CompositionShape.CIRCULAR, CompositionShape.CIRCULAR, CompositionShape.SQUARE).random(rng)
    }

    fun pickTechniqueForStyle(style: RangoliStyle, rng: Random): RangoliTechnique = when (style) {
        RangoliStyle.TRADITIONAL_CIRCULAR -> listOf(
            RangoliTechnique.DOT_GRID,
            RangoliTechnique.CONTINUOUS_LINE,
            RangoliTechnique.PETAL_BASED
        ).random(rng)
        RangoliStyle.GEOMETRIC -> listOf(RangoliTechnique.LAYERED, RangoliTechnique.DOT_GRID).random(rng)
        RangoliStyle.FLORAL, RangoliStyle.LOTUS_INSPIRED -> listOf(
            RangoliTechnique.PETAL_BASED,
            RangoliTechnique.FLORAL_LEAF
        ).random(rng)
        RangoliStyle.MANDALA, RangoliStyle.COMPETITION_INTRICATE -> RangoliTechnique.MULTI_RING_MANDALA
        RangoliStyle.PEACOCK_INSPIRED -> listOf(RangoliTechnique.FLORAL_LEAF, RangoliTechnique.LAYERED).random(rng)
        RangoliStyle.ASHOKA_CHAKRA_INSPIRED -> RangoliTechnique.MULTI_RING_MANDALA
        RangoliStyle.MODERN_MINIMALIST -> listOf(
            RangoliTechnique.CONTINUOUS_LINE,
            RangoliTechnique.LAYERED
        ).random(rng)
        RangoliStyle.FREEFORM_ARTISTIC -> listOf(
            RangoliTechnique.CONTINUOUS_LINE,
            RangoliTechnique.FLORAL_LEAF
        ).random(rng)
    }

    fun pickSymmetryForStyle(
        style: RangoliStyle,
        complexity: ComplexityLevel,
        rng: Random
    ): Int = when (style) {
        RangoliStyle.ASHOKA_CHAKRA_INSPIRED -> listOf(12, 24).random(rng)
        RangoliStyle.MODERN_MINIMALIST -> listOf(6, 8, 12).random(rng)
        RangoliStyle.PEACOCK_INSPIRED -> listOf(6, 8, 12).random(rng)
        RangoliStyle.COMPETITION_INTRICATE -> listOf(12, 16, 24, 32).random(rng)
        else -> when (complexity) {
            ComplexityLevel.BEGINNER -> listOf(4, 6, 8).random(rng)
            ComplexityLevel.INTERMEDIATE -> listOf(8, 12).random(rng)
            ComplexityLevel.ADVANCED -> listOf(12, 16).random(rng)
            ComplexityLevel.EXPERT -> listOf(16, 24, 32).random(rng)
        }
    }

    fun pickBorderForStyle(style: RangoliStyle, rng: Random): BorderStyle = when (style) {
        RangoliStyle.MODERN_MINIMALIST -> listOf(BorderStyle.NONE, BorderStyle.TRICOLOUR_RIBBON).random(rng)
        RangoliStyle.GEOMETRIC -> listOf(
            BorderStyle.GEOMETRIC_DIAMOND,
            BorderStyle.TRICOLOUR_RIBBON,
            BorderStyle.TRADITIONAL_KOLLAM
        ).random(rng)
        RangoliStyle.PEACOCK_INSPIRED -> listOf(BorderStyle.PEACOCK_FEATHER, BorderStyle.SCALLOPED_PETALS).random(rng)
        RangoliStyle.LOTUS_INSPIRED, RangoliStyle.FLORAL -> listOf(
            BorderStyle.LOTUS_GARLAND,
            BorderStyle.SCALLOPED_PETALS
        ).random(rng)
        RangoliStyle.TRADITIONAL_CIRCULAR -> listOf(
            BorderStyle.TRADITIONAL_KOLLAM,
            BorderStyle.DOT_LACE,
            BorderStyle.SCALLOPED_PETALS
        ).random(rng)
        else -> BorderStyle.entries.filter { it != BorderStyle.NONE }.random(rng)
    }

    fun dotGridRowsForComplexity(complexity: ComplexityLevel): Int = when (complexity) {
        ComplexityLevel.BEGINNER -> 7
        ComplexityLevel.INTERMEDIATE -> 9
        ComplexityLevel.ADVANCED -> 13
        ComplexityLevel.EXPERT -> 15
    }

    fun canvasDimensionsForShape(shape: CompositionShape): Pair<Int, Int> = when (shape) {
        CompositionShape.RECTANGULAR -> 1600 to 2134
        else -> 2048 to 2048
    }

    fun computeRadialAxisAngles(symmetryFold: Int, baseRotationDeg: Float = 0f): List<Float> {
        val safeFold = symmetryFold.coerceAtLeast(4)
        val step = 360f / safeFold
        return List(safeFold) { idx -> (baseRotationDeg + idx * step) % 360f }
    }

    fun computeConcentricGuideRadii(
        innerStart: Float,
        outerEnd: Float,
        ringCount: Int
    ): List<Float> {
        val safeCount = ringCount.coerceAtLeast(1)
        val start = innerStart.coerceIn(0.05f, 0.85f)
        val end = outerEnd.coerceIn(start + 0.05f, 0.98f)
        val step = (end - start) / safeCount
        return List(safeCount + 1) { idx -> start + idx * step }
    }

    /**
     * Generates normalized (0f..1f) traditional Sikku / Kolam dot-grid construction points
     * clipped cleanly to circular or rectangular rangoli boundaries.
     */
    fun computeDotGridPoints(
        rows: Int,
        shape: CompositionShape = CompositionShape.CIRCULAR
    ): List<NormalizedPoint> {
        val safeRows = rows.coerceIn(5, 21)
        val margin = 0.08f
        val span = 1f - 2f * margin
        val step = span / (safeRows - 1).coerceAtLeast(1)
        val points = mutableListOf<NormalizedPoint>()
        for (r in 0 until safeRows) {
            for (c in 0 until safeRows) {
                val x = margin + c * step
                val y = margin + r * step
                if (shape == CompositionShape.CIRCULAR) {
                    if (hypot((x - 0.5f).toDouble(), (y - 0.5f).toDouble()) <= 0.46) {
                        points.add(NormalizedPoint(x, y))
                    }
                } else {
                    points.add(NormalizedPoint(x, y))
                }
            }
        }
        return points
    }
}
