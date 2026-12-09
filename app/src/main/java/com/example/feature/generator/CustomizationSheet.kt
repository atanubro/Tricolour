package com.example.feature.generator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.engine.BorderStyle
import com.example.core.engine.ChakraPlacement
import com.example.core.engine.DesignConfig
import com.example.core.engine.FlagColorValidator
import com.example.core.engine.LayerBlendMode
import com.example.core.engine.LayerSettings
import com.example.core.engine.OfficialFlagColors
import com.example.core.engine.PalettePreset
import com.example.ui.components.FlagComplianceBanner
import kotlin.math.roundToInt

private val customPrimarySwatches = listOf(
    OfficialFlagColors.SAFFRON,
    0xFFFF7A00.toInt(),
    0xFFE66712.toInt(),
    0xFFFFB76B.toInt(),
    0xFFD9381E.toInt(),
    0xFFC2185B.toInt()
)

private val customSecondarySwatches = listOf(
    OfficialFlagColors.INDIA_GREEN,
    0xFF0A9900.toInt(),
    0xFF1B7F18.toInt(),
    0xFF4CAF50.toInt(),
    0xFF00796B.toInt(),
    0xFF3F51B5.toInt()
)

private val customBackgroundSwatches = listOf(
    0xFFFFFDF8.toInt(),
    0xFFFFFFFF.toInt(),
    0xFFF7F2E8.toInt(),
    0xFF13192C.toInt(),
    0xFF1E1B18.toInt(),
    0xFFEBF3EC.toInt()
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomizationSheet(
    config: DesignConfig,
    onApplyPalettePreset: (PalettePreset) -> Unit,
    onCustomColorChange: (saffron: Int?, green: Int?, bg: Int?, chakra: Int?) -> Unit,
    onRestoreOfficialColors: () -> Unit,
    onUpdateDesign: ((DesignConfig) -> DesignConfig) -> Unit,
    onUpdateLayers: ((LayerSettings) -> LayerSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val compliance = remember(config.palette, config.palettePreset) {
        FlagColorValidator.validate(config.palette, config.palettePreset)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Design Customization", style = MaterialTheme.typography.headlineSmall)

            FlagComplianceBanner(
                compliance = compliance,
                onResetOfficialColors = onRestoreOfficialColors
            )

            // Palette Presets
            Text("Preset Palettes", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PalettePreset.entries.filter { it != PalettePreset.CUSTOM }.forEach { preset ->
                    FilterChip(
                        selected = config.palettePreset == preset,
                        onClick = { onApplyPalettePreset(preset) },
                        label = { Text(preset.displayName) }
                    )
                }
            }

            // Custom Primary / Secondary / Background Swatches
            SwatchSelectorRow(
                label = "Primary Colour (Official Saffron #FF9933)",
                swatches = customPrimarySwatches,
                selected = config.palette.saffron,
                onSelect = { onCustomColorChange(it, null, null, null) }
            )
            SwatchSelectorRow(
                label = "Secondary Colour (Official Green #138808)",
                swatches = customSecondarySwatches,
                selected = config.palette.green,
                onSelect = { onCustomColorChange(null, it, null, null) }
            )
            SwatchSelectorRow(
                label = "Background Canvas Colour",
                swatches = customBackgroundSwatches,
                selected = config.palette.background,
                onSelect = { onCustomColorChange(null, null, it, null) }
            )

            HorizontalDivider()

            // Geometry & Intensity Sliders
            LabeledSlider(
                label = "Colour Intensity",
                valueText = "${(config.colorIntensity * 100).roundToInt()}%",
                value = config.colorIntensity,
                range = 0.55f..1.30f,
                onValueChange = { v -> onUpdateDesign { it.copy(colorIntensity = v) } }
            )
            LabeledSlider(
                label = "Pattern Density",
                valueText = "${(config.patternDensity * 100).roundToInt()}%",
                value = config.patternDensity,
                range = 0.35f..1.15f,
                onValueChange = { v -> onUpdateDesign { it.copy(patternDensity = v) } }
            )
            LabeledSlider(
                label = "Ring Spacing",
                valueText = "${(config.spacing * 1000).roundToInt()}",
                value = config.spacing,
                range = 0.0f..0.05f,
                onValueChange = { v -> onUpdateDesign { it.copy(spacing = v) } }
            )
            LabeledSlider(
                label = "Global Rotation",
                valueText = "${config.rotationDeg.roundToInt()}°",
                value = config.rotationDeg,
                range = 0f..360f,
                onValueChange = { v -> onUpdateDesign { it.copy(rotationDeg = v) } }
            )

            // Border Style
            Text("Decorative Border Style", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BorderStyle.entries.forEach { border ->
                    FilterChip(
                        selected = config.borderStyle == border,
                        onClick = { onUpdateDesign { it.copy(borderStyle = border) } },
                        label = { Text(border.displayName) }
                    )
                }
            }

            // Chakra Placement
            Text("Ashoka Chakra Placement", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChakraPlacement.entries.forEach { placement ->
                    FilterChip(
                        selected = config.chakraConfig.placement == placement,
                        onClick = {
                            onUpdateDesign {
                                it.copy(
                                    chakraConfig = it.chakraConfig.copy(
                                        enabled = placement != ChakraPlacement.NONE,
                                        placement = placement
                                    )
                                )
                            }
                        },
                        label = { Text(placement.displayName) }
                    )
                }
            }

            // Ceremonial Overlay Banner Text
            OutlinedTextField(
                value = config.overlayText,
                onValueChange = { txt -> onUpdateDesign { it.copy(overlayText = txt.take(40)) } },
                label = { Text("Optional Festival Caption (e.g. Happy Republic Day)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider()

            // Independent Layered Controls
            Text("Layer Visibility, Opacity & Blend Modes", style = MaterialTheme.typography.titleSmall)
            LayerControlRow(
                name = "Main Pattern Rings",
                visible = config.layers.mainPatternVisible,
                opacity = config.layers.mainPatternOpacity,
                blendMode = config.layers.mainPatternBlend,
                onVisibleChange = { v -> onUpdateLayers { it.copy(mainPatternVisible = v) } },
                onOpacityChange = { o -> onUpdateLayers { it.copy(mainPatternOpacity = o) } },
                onBlendModeChange = { b -> onUpdateLayers { it.copy(mainPatternBlend = b) } }
            )
            LayerControlRow(
                name = "Ashoka Chakra",
                visible = config.layers.chakraVisible,
                opacity = config.layers.chakraOpacity,
                blendMode = config.layers.chakraBlend,
                onVisibleChange = { v -> onUpdateLayers { it.copy(chakraVisible = v) } },
                onOpacityChange = { o -> onUpdateLayers { it.copy(chakraOpacity = o) } },
                onBlendModeChange = { b -> onUpdateLayers { it.copy(chakraBlend = b) } }
            )
            LayerControlRow(
                name = "Decorative Borders",
                visible = config.layers.bordersVisible,
                opacity = config.layers.bordersOpacity,
                blendMode = config.layers.bordersBlend,
                onVisibleChange = { v -> onUpdateLayers { it.copy(bordersVisible = v) } },
                onOpacityChange = { o -> onUpdateLayers { it.copy(bordersOpacity = o) } },
                onBlendModeChange = { b -> onUpdateLayers { it.copy(bordersBlend = b) } }
            )
            LayerControlRow(
                name = "Decorative Corner Elements",
                visible = config.layers.decorativeVisible,
                opacity = config.layers.decorativeOpacity,
                blendMode = config.layers.decorativeBlend,
                onVisibleChange = { v -> onUpdateLayers { it.copy(decorativeVisible = v) } },
                onOpacityChange = { o -> onUpdateLayers { it.copy(decorativeOpacity = o) } },
                onBlendModeChange = { b -> onUpdateLayers { it.copy(decorativeBlend = b) } }
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SwatchSelectorRow(
    label: String,
    swatches: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            swatches.forEach { argb ->
                val isSelected = selected == argb
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onSelect(argb) }
                )
            }
        }
    }
}

@Composable
internal fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

@Composable
internal fun LayerControlRow(
    name: String,
    visible: Boolean,
    opacity: Float,
    blendMode: LayerBlendMode? = null,
    testTagPrefix: String? = null,
    onVisibleChange: (Boolean) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onBlendModeChange: ((LayerBlendMode) -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyMedium)
                if (visible) {
                    val subtitle = buildString {
                        append("Opacity ${(opacity * 100).roundToInt()}%")
                        if (blendMode != null) {
                            append("  •  Blend: ${blendMode.displayName}")
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(checked = visible, onCheckedChange = onVisibleChange)
        }
        if (visible) {
            Slider(
                value = opacity.coerceIn(0.05f, 1f),
                onValueChange = onOpacityChange,
                valueRange = 0.05f..1f
            )
            if (blendMode != null && onBlendModeChange != null) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LayerBlendMode.entries) { mode ->
                        FilterChip(
                            selected = blendMode == mode,
                            onClick = { onBlendModeChange(mode) },
                            label = { Text(mode.displayName) },
                            modifier = if (testTagPrefix != null) {
                                Modifier.testTag("${testTagPrefix}_blend_${mode.name.lowercase()}")
                            } else {
                                Modifier
                            }
                        )
                    }
                }
            }
        }
    }
}
