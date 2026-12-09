package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.engine.DesignConfig
import com.example.core.engine.DesignVectorRenderer
import com.example.core.engine.FlagColorCompliance
import com.example.core.engine.RenderOptions
import com.example.core.engine.StudioDrawingState
import com.example.ui.theme.FlagIndiaGreen
import com.example.ui.theme.FlagSaffron
import com.example.ui.theme.FlagWhite

@Composable
fun DesignVectorCanvas(
    config: DesignConfig,
    modifier: Modifier = Modifier,
    studioState: StudioDrawingState = StudioDrawingState(),
    options: RenderOptions = RenderOptions(),
    enableGestures: Boolean = true,
    importedBitmap: Bitmap? = null,
    aspectRatioValue: Float? = null,
    overlayContent: (@Composable BoxScope.() -> Unit)? = null
) {
    var scale by remember(config.designId) { mutableFloatStateOf(1f) }
    var offset by remember(config.designId) { mutableStateOf(Offset.Zero) }
    var rotation by remember(config.designId) { mutableFloatStateOf(0f) }

    val ratio = aspectRatioValue ?: (config.canvasWidthPx.toFloat() / config.canvasHeightPx.toFloat().coerceAtLeast(1f))
        .coerceIn(0.65f, 1.55f)

    val effectiveOptions = remember(options, importedBitmap) {
        if (importedBitmap != null) options.copy(importedBitmap = importedBitmap) else options
    }

    val gestureModifier = if (enableGestures) {
        Modifier
            .pointerInput(config.designId) {
                detectTransformGestures { _, pan, zoom, rot ->
                    scale = (scale * zoom).coerceIn(0.8f, 5.5f)
                    rotation = (rotation + rot) % 360f
                    offset = if (scale > 1.02f) offset + pan else Offset.Zero
                }
            }
            .pointerInput(config.designId) {
                detectTapGestures(
                    onDoubleTap = {
                        scale = 1f
                        offset = Offset.Zero
                        rotation = 0f
                    }
                )
            }
    } else Modifier

    Box(
        modifier = modifier
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(config.palette.background))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .then(gestureModifier)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y,
                    rotationZ = rotation
                )
        ) {
            drawIntoCanvas { canvas ->
                DesignVectorRenderer.render(
                    canvas = canvas.nativeCanvas,
                    width = size.width,
                    height = size.height,
                    config = config,
                    studioState = studioState,
                    options = effectiveOptions
                )
            }
        }
        overlayContent?.invoke(this)
    }
}

@Composable
fun TricolourAccentBar(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(CircleShape)
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxSize().background(FlagSaffron))
        Box(modifier = Modifier.weight(1f).fillMaxSize().background(FlagWhite))
        Box(modifier = Modifier.weight(1f).fillMaxSize().background(FlagIndiaGreen))
    }
}

@Composable
fun DesignTypeBadge(
    isAiRaster: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (isAiRaster) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val fg = if (isAiRaster) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isAiRaster) Icons.Default.AutoAwesome else Icons.Default.Palette,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (isAiRaster) "AI Raster Image" else "Editable Vector",
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun FlagComplianceBanner(
    compliance: FlagColorCompliance,
    onResetOfficialColors: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (compliance.isCompliant) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Official colours verified",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Official Indian Tricolour harmony verified (#FF9933 • #FFFFFF • #138808 • #000080)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Flag colour deviation warning",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tricolour Colour Deviation Warning",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                compliance.warnings.forEach { warning ->
                    Text(
                        text = "• $warning",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onResetOfficialColors) {
                        Text("Restore Official Flag Colours")
                    }
                }
            }
        }
    }
}
