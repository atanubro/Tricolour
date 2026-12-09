package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.engine.GeometricStructureEngine
import com.example.ui.theme.FlagAshokaNavy
import com.example.ui.theme.FlagIndiaGreen
import com.example.ui.theme.FlagSaffron
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Real-time interactive radial symmetry guide overlay for the Rangoli Generator canvas.
 * Renders N-fold symmetry axes, optional concentric alignment rings, outer degree ticks,
 * and live mirrored pointer reticles across all symmetry sectors as the user touches or drags.
 */
@Composable
fun RadialSymmetryOverlay(
    symmetryFold: Int,
    rotationDeg: Float,
    guideOpacity: Float = 0.78f,
    showConcentricRings: Boolean = true,
    modifier: Modifier = Modifier
) {
    val safeFold = symmetryFold.coerceIn(4, 32)
    val axesAngles = remember(safeFold, rotationDeg) {
        GeometricStructureEngine().computeRadialAxisAngles(safeFold, rotationDeg)
    }
    var activePointer by remember(safeFold) { mutableStateOf<Offset?>(null) }
    var activeRadiusPct by remember(safeFold) { mutableStateOf<Int?>(null) }
    var activeAngleDeg by remember(safeFold) { mutableStateOf<Int?>(null) }

    val dashPrimary = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) }
    val dashSecondary = remember { PathEffect.dashPathEffect(floatArrayOf(5f, 8f), 0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("radial_symmetry_guide_overlay")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(safeFold, rotationDeg) {
                    detectTapGestures(
                        onTap = { pos ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxR = min(size.width, size.height) * 0.48f
                            val r = hypot((pos.x - cx).toDouble(), (pos.y - cy).toDouble()).toFloat()
                            val deg = ((atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble()) * 180.0 / PI) + 360.0) % 360.0
                            activePointer = pos
                            activeRadiusPct = ((r / maxR).coerceIn(0f, 1f) * 100f).roundToInt()
                            activeAngleDeg = deg.roundToInt()
                        }
                    )
                }
                .pointerInput(safeFold, rotationDeg) {
                    detectDragGestures(
                        onDragStart = { pos ->
                            activePointer = pos
                        },
                        onDragEnd = {
                            // Keep last alignment marker briefly visible so user can inspect symmetry alignment
                        },
                        onDragCancel = {
                            activePointer = null
                            activeRadiusPct = null
                            activeAngleDeg = null
                        },
                        onDrag = { change, _ ->
                            val pos = change.position
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxR = min(size.width, size.height) * 0.48f
                            val r = hypot((pos.x - cx).toDouble(), (pos.y - cy).toDouble()).toFloat()
                            val deg = ((atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble()) * 180.0 / PI) + 360.0) % 360.0
                            activePointer = pos
                            activeRadiusPct = ((r / maxR).coerceIn(0f, 1f) * 100f).roundToInt()
                            activeAngleDeg = deg.roundToInt()
                        }
                    )
                }
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val center = Offset(cx, cy)
            val maxR = min(size.width, size.height) * 0.48f
            val alpha = guideOpacity.coerceIn(0.2f, 1f)
            val sectorSweep = 360f / safeFold

            // Highlight active radial wedge when user touches/drags
            val pointer = activePointer
            if (pointer != null) {
                val pointerAngle = ((atan2((pointer.y - cy).toDouble(), (pointer.x - cx).toDouble()) * 180.0 / PI) + 360.0) % 360.0
                val normalized = ((pointerAngle - rotationDeg) % 360.0 + 360.0) % 360.0
                val sectorIndex = (normalized / sectorSweep).toInt().coerceIn(0, safeFold - 1)
                val startAngle = rotationDeg + sectorIndex * sectorSweep
                drawArc(
                    color = FlagSaffron.copy(alpha = 0.14f * alpha),
                    startAngle = startAngle,
                    sweepAngle = sectorSweep,
                    useCenter = true,
                    topLeft = Offset(cx - maxR, cy - maxR),
                    size = Size(maxR * 2f, maxR * 2f)
                )
            }

            // Concentric alignment rings
            if (showConcentricRings) {
                listOf(0.22f, 0.42f, 0.62f, 0.80f, 0.96f).forEachIndexed { idx, frac ->
                    val r = maxR * frac
                    drawCircle(
                        color = if (idx == 4) {
                            FlagAshokaNavy.copy(alpha = 0.50f * alpha)
                        } else {
                            FlagAshokaNavy.copy(alpha = 0.28f * alpha)
                        },
                        radius = r,
                        center = center,
                        style = Stroke(
                            width = if (idx == 4) 2.2f else 1.4f,
                            pathEffect = if (idx == 4) null else dashSecondary
                        )
                    )
                }
            }

            // N-fold radial symmetry axes & perimeter degree ticks
            axesAngles.forEachIndexed { index, deg ->
                val rad = Math.toRadians(deg.toDouble())
                val cosA = cos(rad).toFloat()
                val sinA = sin(rad).toFloat()
                val isMajorAxis = index % (safeFold / 4).coerceAtLeast(1) == 0
                val axisColor = if (isMajorAxis) {
                    FlagAshokaNavy.copy(alpha = 0.62f * alpha)
                } else {
                    FlagSaffron.copy(alpha = 0.48f * alpha)
                }
                drawLine(
                    color = axisColor,
                    start = center,
                    end = Offset(cx + cosA * maxR, cy + sinA * maxR),
                    strokeWidth = if (isMajorAxis) 2.2f else 1.4f,
                    pathEffect = if (isMajorAxis) dashPrimary else dashSecondary
                )

                // Outer perimeter alignment tick
                val tickStart = Offset(cx + cosA * (maxR * 0.94f), cy + sinA * (maxR * 0.94f))
                val tickEnd = Offset(cx + cosA * (maxR * 1.01f), cy + sinA * (maxR * 1.01f))
                drawLine(
                    color = FlagAshokaNavy.copy(alpha = 0.72f * alpha),
                    start = tickStart,
                    end = tickEnd,
                    strokeWidth = if (isMajorAxis) 3f else 1.8f
                )
            }

            // Center precision crosshair
            val cross = 10f
            drawLine(
                color = FlagAshokaNavy.copy(alpha = 0.85f * alpha),
                start = Offset(cx - cross, cy),
                end = Offset(cx + cross, cy),
                strokeWidth = 2.5f
            )
            drawLine(
                color = FlagAshokaNavy.copy(alpha = 0.85f * alpha),
                start = Offset(cx, cy - cross),
                end = Offset(cx, cy + cross),
                strokeWidth = 2.5f
            )
            drawCircle(
                color = FlagSaffron.copy(alpha = 0.9f * alpha),
                radius = 4.5f,
                center = center
            )

            // Real-time mirrored radial cursors across all symmetry folds
            if (pointer != null) {
                val dist = hypot((pointer.x - cx).toDouble(), (pointer.y - cy).toDouble()).toFloat()
                    .coerceAtMost(maxR)
                val baseRad = atan2((pointer.y - cy).toDouble(), (pointer.x - cx).toDouble())

                // Radius guide circle at pointer distance
                drawCircle(
                    color = FlagIndiaGreen.copy(alpha = 0.55f * alpha),
                    radius = dist,
                    center = center,
                    style = Stroke(width = 1.8f, pathEffect = dashPrimary)
                )

                for (i in 0 until safeFold) {
                    val theta = baseRad + (2.0 * PI * i / safeFold)
                    val mx = cx + (cos(theta) * dist).toFloat()
                    val my = cy + (sin(theta) * dist).toFloat()
                    val mirrorPoint = Offset(mx, my)
                    val isPrimary = i == 0

                    // Alignment ray from center to mirrored point
                    drawLine(
                        color = if (isPrimary) {
                            FlagSaffron.copy(alpha = 0.85f * alpha)
                        } else {
                            FlagIndiaGreen.copy(alpha = 0.35f * alpha)
                        },
                        start = center,
                        end = mirrorPoint,
                        strokeWidth = if (isPrimary) 2.2f else 1.1f
                    )

                    // Mirrored reticle dot
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f * alpha),
                        radius = if (isPrimary) 9.5f else 6.5f,
                        center = mirrorPoint
                    )
                    drawCircle(
                        color = if (isPrimary) FlagSaffron else FlagIndiaGreen,
                        radius = if (isPrimary) 6.5f else 4.2f,
                        center = mirrorPoint
                    )
                    if (isPrimary) {
                        drawCircle(
                            color = FlagAshokaNavy,
                            radius = 12f,
                            center = mirrorPoint,
                            style = Stroke(width = 2f)
                        )
                    }
                }
            }
        }

        // Live symmetry badge & real-time polar readout
        val badgeText = if (activeRadiusPct != null && activeAngleDeg != null) {
            "${safeFold}-fold • r ${activeRadiusPct}% • ${activeAngleDeg}°"
        } else {
            "${safeFold}-fold Radial Guide • Drag to align"
        }
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            tonalElevation = 2.dp
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}
