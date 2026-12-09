package com.example.core.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure parametric geometry for the authentic Indian Ashoka Chakra (Bureau of Indian Standards IS:1).
 * Independent of Android UI classes so every geometric invariant can be unit-tested on JVM.
 */
object AshokaChakraGeometry {
    const val AUTHENTIC_SPOKE_COUNT = 24
    const val DEFAULT_INNER_RIM_RATIO = 0.875f
    const val DEFAULT_HUB_RATIO = 0.20f
    const val SPOKE_WIDEST_RADIUS_RATIO = 0.42f
    const val RIM_BEAD_RADIUS_RATIO = 0.036f

    data class Point2D(val x: Float, val y: Float)

    data class SpokePolygon(
        val spokeIndex: Int,
        val angleDeg: Double,
        val vertices: List<Point2D>
    )

    data class RimBead(
        val index: Int,
        val center: Point2D,
        val radius: Float
    )

    data class ChakraGeometryData(
        val centerX: Float,
        val centerY: Float,
        val outerRadius: Float,
        val innerRimRadius: Float,
        val hubRadius: Float,
        val spokes: List<SpokePolygon>,
        val rimBeads: List<RimBead>
    )

    fun angularSeparationDeg(spokeCount: Int): Double {
        val safeCount = spokeCount.coerceIn(4, 48)
        return 360.0 / safeCount.toDouble()
    }

    fun isAuthentic(config: AshokaChakraConfig): Boolean {
        return config.spokes == AUTHENTIC_SPOKE_COUNT &&
            config.hubSize in 0.14f..0.28f &&
            config.outerRingThickness in 0.6f..1.6f
    }

    fun buildGeometry(
        centerX: Float,
        centerY: Float,
        outerRadius: Float,
        config: AshokaChakraConfig
    ): ChakraGeometryData {
        val spokeCount = config.spokes.coerceIn(4, 48)
        val ringThickness = (outerRadius * 0.125f * config.outerRingThickness).coerceIn(
            outerRadius * 0.05f,
            outerRadius * 0.24f
        )
        val innerRimRadius = (outerRadius - ringThickness).coerceAtLeast(outerRadius * 0.65f)
        val hubRadius = (outerRadius * config.hubSize).coerceIn(
            outerRadius * 0.10f,
            innerRimRadius * 0.45f
        )

        val stepDeg = angularSeparationDeg(spokeCount)
        val baseAngleOffset = config.rotationDeg.toDouble() - 90.0
        val spokeSpan = innerRimRadius - hubRadius

        // Base width & mid bulge scaled proportionally to spoke count and user thickness
        val countScale = (AUTHENTIC_SPOKE_COUNT.toFloat() / spokeCount.toFloat()).coerceIn(0.6f, 1.5f)
        val baseHalfWidth = outerRadius * 0.014f * config.spokeThickness * countScale
        val midHalfWidth = outerRadius * 0.036f * config.spokeThickness * countScale
        val tipHalfWidth = outerRadius * 0.009f * config.spokeThickness * countScale

        val spokes = List(spokeCount) { i ->
            val deg = baseAngleOffset + i * stepDeg
            val rad = deg * PI / 180.0
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            // Perpendicular unit vector
            val perpX = -sinA
            val perpY = cosA

            val rBase = hubRadius * 0.94f
            val rMid = hubRadius + spokeSpan * SPOKE_WIDEST_RADIUS_RATIO
            val rTip = innerRimRadius + ringThickness * 0.12f

            val vertices = listOf(
                Point2D(centerX + rBase * cosA - baseHalfWidth * perpX, centerY + rBase * sinA - baseHalfWidth * perpY),
                Point2D(centerX + rMid * cosA - midHalfWidth * perpX, centerY + rMid * sinA - midHalfWidth * perpY),
                Point2D(centerX + rTip * cosA - tipHalfWidth * perpX, centerY + rTip * sinA - tipHalfWidth * perpY),
                Point2D(centerX + rTip * cosA + tipHalfWidth * perpX, centerY + rTip * sinA + tipHalfWidth * perpY),
                Point2D(centerX + rMid * cosA + midHalfWidth * perpX, centerY + rMid * sinA + midHalfWidth * perpY),
                Point2D(centerX + rBase * cosA + baseHalfWidth * perpX, centerY + rBase * sinA + baseHalfWidth * perpY)
            )
            SpokePolygon(spokeIndex = i, angleDeg = deg, vertices = vertices)
        }

        // Authentic scalloped beads sit midway between adjacent spokes along the inner rim
        val beadRadius = outerRadius * RIM_BEAD_RADIUS_RATIO * countScale.coerceAtMost(1.25f)
        val rimBeads = List(spokeCount) { i ->
            val midDeg = baseAngleOffset + (i + 0.5) * stepDeg
            val rad = midDeg * PI / 180.0
            val bx = centerX + innerRimRadius * cos(rad).toFloat()
            val by = centerY + innerRimRadius * sin(rad).toFloat()
            RimBead(index = i, center = Point2D(bx, by), radius = beadRadius)
        }

        return ChakraGeometryData(
            centerX = centerX,
            centerY = centerY,
            outerRadius = outerRadius,
            innerRimRadius = innerRimRadius,
            hubRadius = hubRadius,
            spokes = spokes,
            rimBeads = rimBeads
        )
    }
}
