package com.example.feature.tutorial

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.engine.DesignConfig
import com.example.core.engine.ProceduralDesignGenerator
import com.example.core.engine.RenderOptions
import com.example.ui.components.DesignVectorCanvas

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConstructionGuideScreen(
    config: DesignConfig,
    initialFeet: Int = 4,
    onBack: () -> Unit,
    onExportOutlinePdf: () -> Unit
) {
    BackHandler(onBack = onBack)

    var physicalFeet by remember { mutableIntStateOf(initialFeet) }
    var currentStepIndex by remember { mutableIntStateOf(0) }
    var tracingMode by remember { mutableStateOf(false) }
    var showGridOverlay by remember { mutableStateOf(true) }

    val steps = remember(config, physicalFeet) {
        ProceduralDesignGenerator.buildConstructionSteps(config, physicalFeet)
    }
    val activeStep = steps[currentStepIndex.coerceIn(0, steps.lastIndex)]
    val diameterCm = (physicalFeet * 30.48f).toInt()
    val radiusCm = diameterCm / 2

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Step-by-Step Rangoli Guide", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${config.title} • ${config.designId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("guide_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onExportOutlinePdf) {
                        Icon(Icons.Default.Print, contentDescription = "Export Printable Outline")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .padding(bottom = 24.dp)
                .testTag("construction_guide_screen"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Interactive Zoomable Stage Preview
            DesignVectorCanvas(
                config = config,
                options = RenderOptions(
                    forceWhiteBackground = tracingMode,
                    outlineOnly = tracingMode,
                    showConstructionGrid = showGridOverlay,
                    showSymmetryAxes = showGridOverlay,
                    maxStage = if (tracingMode) 8 else activeStep.stageCutoff
                ),
                enableGestures = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guide_stage_canvas")
            )

            Text(
                text = "Pinch to zoom into details • Double-tap to reset view",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Tracing Mode, Grid Overlay & Floor Scale Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = tracingMode,
                    onClick = { tracingMode = !tracingMode },
                    leadingIcon = { Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Tracing Outline") },
                    modifier = Modifier.testTag("guide_tracing_toggle")
                )
                FilterChip(
                    selected = showGridOverlay,
                    onClick = { showGridOverlay = !showGridOverlay },
                    leadingIcon = { Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Floor Grid") }
                )
            }

            // Scalable Physical Floor Dimensions
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Physical Floor Scale", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 4, 6, 8).forEach { ft ->
                            FilterChip(
                                selected = physicalFeet == ft,
                                onClick = { physicalFeet = ft },
                                label = { Text("${ft}×${ft} ft") }
                            )
                        }
                    }
                    Text(
                        text = "Total Diameter: $diameterCm cm (${physicalFeet * 12} in)  •  Center Radius: $radiusCm cm  •  Symmetry: ${config.symmetryFold} axes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Numbered Stage Strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                itemsIndexed(steps) { idx, st ->
                    FilterChip(
                        selected = idx == currentStepIndex,
                        onClick = { currentStepIndex = idx },
                        label = { Text("Step ${st.stepNumber}") }
                    )
                }
            }

            // Active Stage Detailed Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Stage ${activeStep.stepNumber} of ${steps.size}: ${activeStep.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = activeStep.description,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Materials: ${activeStep.materialsHint}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Artisan Tip: ${activeStep.tip}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Previous / Next Step Navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { if (currentStepIndex > 0) currentStepIndex-- },
                    enabled = currentStepIndex > 0,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Previous")
                }
                Button(
                    onClick = { if (currentStepIndex < steps.lastIndex) currentStepIndex++ },
                    enabled = currentStepIndex < steps.lastIndex,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("guide_next_step_button")
                ) {
                    Text("Next Stage")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            OutlinedButton(
                onClick = onExportOutlinePdf,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export Printable Outline Template (PDF)")
            }
        }
    }
}
