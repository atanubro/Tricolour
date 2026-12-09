package com.example.feature.generator

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ai.AiArtStyle
import com.example.core.engine.AshokaChakraConfig
import com.example.core.engine.AshokaChakraGeometry
import com.example.core.engine.ChakraFrameStyle
import com.example.core.engine.ChakraPlacement
import com.example.core.engine.CompetitionCategory
import com.example.core.engine.ComplexityLevel
import com.example.core.engine.CompositionShape
import com.example.core.engine.DesignConfig
import com.example.core.engine.FlagColorValidator
import com.example.core.engine.LayerSettings
import com.example.core.engine.OfficialFlagColors
import com.example.core.engine.PalettePreset
import com.example.core.engine.ProceduralDesignGenerator
import com.example.core.engine.RangoliStyle
import com.example.core.engine.RangoliTechnique
import com.example.core.engine.RenderOptions
import com.example.core.engine.StudioDrawingState
import com.example.core.export.ExportFormat
import com.example.core.i18n.LocalStudioStrings
import com.example.feature.studio.AiLabState
import com.example.feature.studio.GeneratorSection
import com.example.ui.components.DesignTypeBadge
import com.example.ui.components.DesignVectorCanvas
import com.example.ui.components.FlagComplianceBanner
import com.example.ui.components.RadialSymmetryOverlay
import com.example.ui.theme.FlagAshokaNavy
import com.example.ui.theme.FlagIndiaGreen
import com.example.ui.theme.FlagSaffron
import com.example.ui.theme.FlagWhite
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeneratorScreen(
    section: GeneratorSection,
    config: DesignConfig,
    studioState: StudioDrawingState,
    competitionCategory: CompetitionCategory,
    competitionFeet: Int,
    aiState: AiLabState,
    onSelectSection: (GeneratorSection) -> Unit,
    onGenerateAnother: () -> Unit,
    onGenerateWithParams: (RangoliStyle, CompositionShape, RangoliTechnique, Int, ComplexityLevel, PalettePreset) -> Unit,
    onUpdateDesign: ((DesignConfig) -> DesignConfig) -> Unit,
    onUpdateChakra: ((AshokaChakraConfig) -> AshokaChakraConfig) -> Unit,
    onApplyPalettePreset: (PalettePreset) -> Unit,
    onCustomColorChange: (Int?, Int?, Int?, Int?) -> Unit,
    onRestoreOfficialColors: () -> Unit,
    onUpdateLayers: ((LayerSettings) -> LayerSettings) -> Unit,
    onGenerateCompetition: (CompetitionCategory, ComplexityLevel) -> Unit,
    onCompetitionFeetChange: (Int) -> Unit,
    onSaveDesign: () -> Unit,
    onOpenInStudio: () -> Unit,
    onOpenConstructionGuide: () -> Unit,
    onOpenExport: (ExportFormat, Bitmap?) -> Unit,
    // AI callbacks
    onAiPromptChange: (String) -> Unit,
    onAiStyleChange: (AiArtStyle) -> Unit,
    onAiCompetitionChange: (CompetitionCategory?) -> Unit,
    onAiReferenceBitmap: (Bitmap?) -> Unit,
    onAiEnhancePrompt: () -> Unit,
    onAiGenerateImage: (Boolean) -> Unit,
    onAiRunQualityCheck: () -> Unit,
    onAiSaveArtwork: () -> Unit
) {
    val strings = LocalStudioStrings.current
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showOutlinePreview by remember { mutableStateOf(false) }
    var showSymmetryOverlay by remember { mutableStateOf(false) }
    var symmetryGuideOpacity by remember { mutableFloatStateOf(0.8f) }
    var showGuideConcentricRings by remember { mutableStateOf(true) }

    val compliance = remember(config.palette, config.palettePreset) {
        FlagColorValidator.validate(config.palette, config.palettePreset)
    }

    val previewOptions = RenderOptions(
        outlineOnly = showOutlinePreview,
        showConstructionGrid = config.showDotGrid,
        showSymmetryAxes = section == GeneratorSection.CHAKRA_LAB && config.chakraConfig.showSymmetryGuide
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("generator_screen")
    ) {
        // Mode Selector Strip (Rangoli & Art | Chakra Lab | Competition | AI Studio)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(GeneratorSection.entries) { item ->
                FilterChip(
                    selected = section == item,
                    onClick = { onSelectSection(item) },
                    label = { Text(item.label) },
                    modifier = Modifier.testTag("gen_section_${item.name.lowercase()}")
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val isWide = maxWidth >= 720.dp && section != GeneratorSection.AI_STUDIO

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LivePreviewCard(
                            config = config,
                            studioState = studioState,
                            options = previewOptions,
                            showOutline = showOutlinePreview,
                            showAxes = showSymmetryOverlay,
                            guideOpacity = symmetryGuideOpacity,
                            showConcentricRings = showGuideConcentricRings,
                            onToggleDotGrid = { onUpdateDesign { it.copy(showDotGrid = !it.showDotGrid) } },
                            onToggleAxes = { showSymmetryOverlay = !showSymmetryOverlay },
                            onToggleOutline = { showOutlinePreview = !showOutlinePreview },
                            onGuideOpacityChange = { symmetryGuideOpacity = it },
                            onToggleConcentricRings = { showGuideConcentricRings = !showGuideConcentricRings }
                        )
                        GeneratorActionRow(
                            generateLabel = strings.generateAnother,
                            onGenerateAnother = {
                                if (section == GeneratorSection.COMPETITION) {
                                    onGenerateCompetition(competitionCategory, config.complexity)
                                } else {
                                    onGenerateAnother()
                                }
                            },
                            onCustomize = { showCustomizeSheet = true },
                            onGuide = onOpenConstructionGuide,
                            onStudio = onOpenInStudio,
                            onSave = onSaveDesign,
                            onExport = { onOpenExport(ExportFormat.PNG_WHITE, null) }
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SectionControlsContent(
                            section = section,
                            config = config,
                            compliance = compliance,
                            competitionCategory = competitionCategory,
                            competitionFeet = competitionFeet,
                            aiState = aiState,
                            onGenerateWithParams = onGenerateWithParams,
                            onUpdateDesign = onUpdateDesign,
                            onUpdateChakra = onUpdateChakra,
                            onApplyPalettePreset = onApplyPalettePreset,
                            onRestoreOfficialColors = onRestoreOfficialColors,
                            onGenerateCompetition = onGenerateCompetition,
                            onCompetitionFeetChange = onCompetitionFeetChange,
                            onOpenConstructionGuide = onOpenConstructionGuide,
                            onExportCompetitionSheet = { onOpenExport(ExportFormat.COMPETITION_SHEET_PDF, null) },
                            onAiPromptChange = onAiPromptChange,
                            onAiStyleChange = onAiStyleChange,
                            onAiCompetitionChange = onAiCompetitionChange,
                            onAiReferenceBitmap = onAiReferenceBitmap,
                            onAiEnhancePrompt = onAiEnhancePrompt,
                            onAiGenerateImage = onAiGenerateImage,
                            onAiRunQualityCheck = onAiRunQualityCheck,
                            onAiSaveArtwork = onAiSaveArtwork,
                            onExportAiBitmap = { bmp -> onOpenExport(ExportFormat.PNG_WHITE, bmp) }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (section != GeneratorSection.AI_STUDIO) {
                        LivePreviewCard(
                            config = config,
                            studioState = studioState,
                            options = previewOptions,
                            showOutline = showOutlinePreview,
                            showAxes = showSymmetryOverlay,
                            guideOpacity = symmetryGuideOpacity,
                            showConcentricRings = showGuideConcentricRings,
                            onToggleDotGrid = { onUpdateDesign { it.copy(showDotGrid = !it.showDotGrid) } },
                            onToggleAxes = { showSymmetryOverlay = !showSymmetryOverlay },
                            onToggleOutline = { showOutlinePreview = !showOutlinePreview },
                            onGuideOpacityChange = { symmetryGuideOpacity = it },
                            onToggleConcentricRings = { showGuideConcentricRings = !showGuideConcentricRings }
                        )
                        GeneratorActionRow(
                            generateLabel = strings.generateAnother,
                            onGenerateAnother = {
                                if (section == GeneratorSection.COMPETITION) {
                                    onGenerateCompetition(competitionCategory, config.complexity)
                                } else {
                                    onGenerateAnother()
                                }
                            },
                            onCustomize = { showCustomizeSheet = true },
                            onGuide = onOpenConstructionGuide,
                            onStudio = onOpenInStudio,
                            onSave = onSaveDesign,
                            onExport = { onOpenExport(ExportFormat.PNG_WHITE, null) }
                        )
                    }

                    SectionControlsContent(
                        section = section,
                        config = config,
                        compliance = compliance,
                        competitionCategory = competitionCategory,
                        competitionFeet = competitionFeet,
                        aiState = aiState,
                        onGenerateWithParams = onGenerateWithParams,
                        onUpdateDesign = onUpdateDesign,
                        onUpdateChakra = onUpdateChakra,
                        onApplyPalettePreset = onApplyPalettePreset,
                        onRestoreOfficialColors = onRestoreOfficialColors,
                        onGenerateCompetition = onGenerateCompetition,
                        onCompetitionFeetChange = onCompetitionFeetChange,
                        onOpenConstructionGuide = onOpenConstructionGuide,
                        onExportCompetitionSheet = { onOpenExport(ExportFormat.COMPETITION_SHEET_PDF, null) },
                        onAiPromptChange = onAiPromptChange,
                        onAiStyleChange = onAiStyleChange,
                        onAiCompetitionChange = onAiCompetitionChange,
                        onAiReferenceBitmap = onAiReferenceBitmap,
                        onAiEnhancePrompt = onAiEnhancePrompt,
                        onAiGenerateImage = onAiGenerateImage,
                        onAiRunQualityCheck = onAiRunQualityCheck,
                        onAiSaveArtwork = onAiSaveArtwork,
                        onExportAiBitmap = { bmp -> onOpenExport(ExportFormat.PNG_WHITE, bmp) }
                    )
                }
            }
        }
    }

    if (showCustomizeSheet) {
        CustomizationSheet(
            config = config,
            onApplyPalettePreset = onApplyPalettePreset,
            onCustomColorChange = onCustomColorChange,
            onRestoreOfficialColors = onRestoreOfficialColors,
            onUpdateDesign = onUpdateDesign,
            onUpdateLayers = onUpdateLayers,
            onDismiss = { showCustomizeSheet = false }
        )
    }
}

@Composable
private fun LivePreviewCard(
    config: DesignConfig,
    studioState: StudioDrawingState,
    options: RenderOptions,
    showOutline: Boolean,
    showAxes: Boolean,
    guideOpacity: Float,
    showConcentricRings: Boolean,
    onToggleDotGrid: () -> Unit,
    onToggleAxes: () -> Unit,
    onToggleOutline: () -> Unit,
    onGuideOpacityChange: (Float) -> Unit,
    onToggleConcentricRings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = config.title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.testTag("design_title_text")
                )
                Text(
                    text = "${config.designId}  •  Seed ${config.seed.toString().takeLast(6)}  •  ${config.symmetryFold}-fold",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("design_id_text")
                )
            }
            DesignTypeBadge(isAiRaster = false)
        }

        DesignVectorCanvas(
            config = config,
            studioState = studioState,
            options = options,
            enableGestures = !showAxes,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("generator_live_canvas"),
            overlayContent = if (showAxes) {
                {
                    RadialSymmetryOverlay(
                        symmetryFold = config.symmetryFold,
                        rotationDeg = config.rotationDeg,
                        guideOpacity = guideOpacity,
                        showConcentricRings = showConcentricRings
                    )
                }
            } else {
                null
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = config.showDotGrid,
                onClick = onToggleDotGrid,
                leadingIcon = { Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Dot Grid") }
            )
            FilterChip(
                selected = showAxes,
                onClick = onToggleAxes,
                leadingIcon = { Icon(Icons.Default.Adjust, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Symmetry Guide") },
                modifier = Modifier.testTag("generator_symmetry_guide_chip")
            )
            FilterChip(
                selected = showOutline,
                onClick = onToggleOutline,
                label = { Text("Outline") }
            )
        }

        if (showAxes) {
            val sectorDeg = (360f / config.symmetryFold.coerceAtLeast(4)).roundToInt()
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("symmetry_guide_controls")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${config.symmetryFold}-fold • ${sectorDeg}° sectors • Opacity ${(guideOpacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FilterChip(
                            selected = showConcentricRings,
                            onClick = onToggleConcentricRings,
                            label = { Text("Rings") }
                        )
                    }
                    Slider(
                        value = guideOpacity,
                        onValueChange = onGuideOpacityChange,
                        valueRange = 0.25f..1f
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneratorActionRow(
    generateLabel: String,
    onGenerateAnother: () -> Unit,
    onCustomize: () -> Unit,
    onGuide: () -> Unit,
    onStudio: () -> Unit,
    onSave: () -> Unit,
    onExport: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onGenerateAnother,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("generate_another_button")
        ) {
            Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(generateLabel, fontWeight = FontWeight.Bold)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onCustomize,
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("generator_customize_button")
            ) {
                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Customize", maxLines = 1)
            }
            FilledTonalButton(
                onClick = onGuide,
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("generator_guide_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Steps", maxLines = 1)
            }
            FilledTonalButton(
                onClick = onStudio,
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("generator_open_studio_button")
            ) {
                Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Studio", maxLines = 1)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSave,
                modifier = Modifier
                    .weight(1f)
                    .testTag("generator_save_button")
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Save Offline")
            }
            OutlinedButton(
                onClick = onExport,
                modifier = Modifier
                    .weight(1f)
                    .testTag("generator_export_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Export / Share")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SectionControlsContent(
    section: GeneratorSection,
    config: DesignConfig,
    compliance: com.example.core.engine.FlagColorCompliance,
    competitionCategory: CompetitionCategory,
    competitionFeet: Int,
    aiState: AiLabState,
    onGenerateWithParams: (RangoliStyle, CompositionShape, RangoliTechnique, Int, ComplexityLevel, PalettePreset) -> Unit,
    onUpdateDesign: ((DesignConfig) -> DesignConfig) -> Unit,
    onUpdateChakra: ((AshokaChakraConfig) -> AshokaChakraConfig) -> Unit,
    onApplyPalettePreset: (PalettePreset) -> Unit,
    onRestoreOfficialColors: () -> Unit,
    onGenerateCompetition: (CompetitionCategory, ComplexityLevel) -> Unit,
    onCompetitionFeetChange: (Int) -> Unit,
    onOpenConstructionGuide: () -> Unit,
    onExportCompetitionSheet: () -> Unit,
    onAiPromptChange: (String) -> Unit,
    onAiStyleChange: (AiArtStyle) -> Unit,
    onAiCompetitionChange: (CompetitionCategory?) -> Unit,
    onAiReferenceBitmap: (Bitmap?) -> Unit,
    onAiEnhancePrompt: () -> Unit,
    onAiGenerateImage: (Boolean) -> Unit,
    onAiRunQualityCheck: () -> Unit,
    onAiSaveArtwork: () -> Unit,
    onExportAiBitmap: (Bitmap) -> Unit
) {
    when (section) {
        GeneratorSection.RANGOLI -> {
            FlagComplianceBanner(
                compliance = compliance,
                onResetOfficialColors = onRestoreOfficialColors
            )

            Text("Rangoli Style", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RangoliStyle.entries.forEach { st ->
                    FilterChip(
                        selected = config.style == st,
                        onClick = {
                            onGenerateWithParams(st, config.shape, config.technique, config.symmetryFold, config.complexity, config.palettePreset)
                        },
                        label = { Text(st.displayName) }
                    )
                }
            }

            Text("Symmetry Fold", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProceduralDesignGenerator.supportedSymmetries.forEach { fold ->
                    FilterChip(
                        selected = config.symmetryFold == fold,
                        onClick = { onUpdateDesign { it.copy(symmetryFold = fold) } },
                        label = { Text("${fold}-fold") }
                    )
                }
            }

            Text("Complexity", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ComplexityLevel.entries.forEach { level ->
                    FilterChip(
                        selected = config.complexity == level,
                        onClick = {
                            onGenerateWithParams(config.style, config.shape, config.technique, config.symmetryFold, level, config.palettePreset)
                        },
                        label = { Text(level.displayName) }
                    )
                }
            }

            Text("Traditional Technique", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RangoliTechnique.entries.forEach { tech ->
                    FilterChip(
                        selected = config.technique == tech,
                        onClick = {
                            onGenerateWithParams(config.style, config.shape, tech, config.symmetryFold, config.complexity, config.palettePreset)
                        },
                        label = { Text(tech.displayName) }
                    )
                }
            }

            Text("Composition Shape", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompositionShape.entries.forEach { sh ->
                    FilterChip(
                        selected = config.shape == sh,
                        onClick = { onUpdateDesign { it.copy(shape = sh) } },
                        label = { Text(sh.displayName) }
                    )
                }
            }

            Text("Tricolour Palette", style = MaterialTheme.typography.titleSmall)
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
        }

        GeneratorSection.CHAKRA_LAB -> {
            val cc = config.chakraConfig
            val authentic = AshokaChakraGeometry.isAuthentic(cc)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (authentic) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (authentic) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (authentic) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = if (authentic) {
                            "Authentic 24-Spoke Ashoka Chakra Geometry (${AshokaChakraGeometry.angularSeparationDeg(cc.spokes).toInt()}° spacing)"
                        } else {
                            "Custom geometry active (${cc.spokes} spokes). Standard Indian National Flag Chakra uses exactly 24 spokes."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show Ashoka Chakra", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = cc.enabled,
                    onCheckedChange = { enabled ->
                        onUpdateChakra {
                            it.copy(
                                enabled = enabled,
                                placement = if (enabled && it.placement == ChakraPlacement.NONE) ChakraPlacement.CENTER else it.placement
                            )
                        }
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Circular Symmetry Guide", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = cc.showSymmetryGuide,
                    onCheckedChange = { g -> onUpdateChakra { it.copy(showSymmetryGuide = g) } }
                )
            }

            LabeledSlider(
                label = "Chakra Size",
                valueText = "${(cc.scale * 100).roundToInt()}%",
                value = cc.scale,
                range = 0.12f..0.62f,
                onValueChange = { s -> onUpdateChakra { it.copy(scale = s) } }
            )
            LabeledSlider(
                label = "Number of Spokes (24 Authentic)",
                valueText = "${cc.spokes}",
                value = cc.spokes.toFloat(),
                range = 8f..36f,
                onValueChange = { sp -> onUpdateChakra { it.copy(spokes = sp.roundToInt()) } }
            )
            LabeledSlider(
                label = "Spoke Thickness",
                valueText = "${(cc.spokeThickness * 100).roundToInt()}%",
                value = cc.spokeThickness,
                range = 0.6f..1.6f,
                onValueChange = { t -> onUpdateChakra { it.copy(spokeThickness = t) } }
            )
            LabeledSlider(
                label = "Outer Ring Thickness",
                valueText = "${(cc.outerRingThickness * 100).roundToInt()}%",
                value = cc.outerRingThickness,
                range = 0.6f..1.6f,
                onValueChange = { t -> onUpdateChakra { it.copy(outerRingThickness = t) } }
            )
            LabeledSlider(
                label = "Inner Hub Size",
                valueText = "${(cc.hubSize * 100).roundToInt()}%",
                value = cc.hubSize,
                range = 0.12f..0.32f,
                onValueChange = { h -> onUpdateChakra { it.copy(hubSize = h) } }
            )
            LabeledSlider(
                label = "Chakra Rotation",
                valueText = "${cc.rotationDeg.roundToInt()}°",
                value = cc.rotationDeg,
                range = 0f..360f,
                onValueChange = { r -> onUpdateChakra { it.copy(rotationDeg = r) } }
            )

            Text("Chakra Colour (Official Navy #000080)", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    OfficialFlagColors.ASHOKA_NAVY,
                    0xFF14277A.toInt(),
                    0xFF0A144A.toInt(),
                    0xFFD4AF37.toInt(),
                    0xFF1C1C1C.toInt()
                ).forEach { col ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(col))
                            .border(
                                width = if (cc.colorArgb == col) 3.dp else 1.dp,
                                color = if (cc.colorArgb == col) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .clickable { onUpdateChakra { it.copy(colorArgb = col) } }
                    )
                }
            }

            Text("Decorative Framing", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChakraFrameStyle.entries.forEach { frame ->
                    FilterChip(
                        selected = cc.decorativeFrame == frame,
                        onClick = { onUpdateChakra { it.copy(decorativeFrame = frame) } },
                        label = { Text(frame.displayName) }
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    onUpdateChakra {
                        it.copy(
                            spokes = AshokaChakraGeometry.AUTHENTIC_SPOKE_COUNT,
                            spokeThickness = 1f,
                            outerRingThickness = 1f,
                            hubSize = 0.20f,
                            colorArgb = OfficialFlagColors.ASHOKA_NAVY,
                            rotationDeg = 0f
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reset to Official IS:1 24-Spoke Proportions")
            }
        }

        GeneratorSection.COMPETITION -> {
            val brief = remember(config, competitionFeet) {
                ProceduralDesignGenerator.buildCompetitionBrief(config, competitionFeet)
            }

            Text("Competition Category", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompetitionCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = competitionCategory == cat,
                        onClick = { onGenerateCompetition(cat, config.complexity) },
                        label = { Text(cat.displayName) }
                    )
                }
            }

            Text("Competition Difficulty Tier", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ComplexityLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = config.complexity == lvl,
                        onClick = { onGenerateCompetition(competitionCategory, lvl) },
                        label = { Text(lvl.displayName) }
                    )
                }
            }

            Text("Scalable Floor Size", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3, 4, 6, 8).forEach { ft ->
                    FilterChip(
                        selected = competitionFeet == ft,
                        onClick = { onCompetitionFeetChange(ft) },
                        label = { Text("${ft}×${ft} ft") }
                    )
                }
            }

            // Competition Brief Summary Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Competition Design Brief", style = MaterialTheme.typography.titleMedium)
                        Text(brief.designId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                    Text(
                        text = "${brief.categoryName}  •  ${brief.difficultyLabel}  •  ${brief.suggestedPhysicalSize}  •  ~${brief.estimatedMinutes} min",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Colour Distribution Bar
                    Text("Tricolour Powder Distribution Guide", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                    ) {
                        Box(modifier = Modifier.weight(brief.saffronPercent.toFloat()).fillMaxSize().background(FlagSaffron))
                        Box(modifier = Modifier.weight(brief.whitePercent.toFloat()).fillMaxSize().background(FlagWhite))
                        Box(modifier = Modifier.weight(brief.greenPercent.toFloat()).fillMaxSize().background(FlagIndiaGreen))
                        Box(modifier = Modifier.weight(brief.navyPercent.toFloat()).fillMaxSize().background(FlagAshokaNavy))
                    }
                    Text(
                        text = "Saffron ${brief.saffronPercent}%  •  White ${brief.whitePercent}%  •  Green ${brief.greenPercent}%  •  Navy ${brief.navyPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text("Suggested Materials", style = MaterialTheme.typography.labelLarge)
                    brief.suggestedMaterials.forEach { m ->
                        Text("• $m", style = MaterialTheme.typography.bodySmall)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenConstructionGuide,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("8-Step Guide")
                        }
                        Button(
                            onClick = onExportCompetitionSheet,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_competition_sheet_button")
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Jury Sheet PDF")
                        }
                    }
                }
            }
        }

        GeneratorSection.AI_STUDIO -> {
            AiStudioPanel(
                aiState = aiState,
                onPromptChange = onAiPromptChange,
                onStyleChange = onAiStyleChange,
                onCompetitionChange = onAiCompetitionChange,
                onReferenceBitmapSelected = onAiReferenceBitmap,
                onEnhancePrompt = onAiEnhancePrompt,
                onGenerateImage = onAiGenerateImage,
                onRunQualityCheck = onAiRunQualityCheck,
                onSaveAiArtwork = onAiSaveArtwork,
                onExportAiBitmap = onExportAiBitmap
            )
        }
    }
}
