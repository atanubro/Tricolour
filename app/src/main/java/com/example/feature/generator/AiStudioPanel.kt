package com.example.feature.generator

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ai.AiArtStyle
import com.example.core.engine.CompetitionCategory
import com.example.feature.studio.AiImageUiState
import com.example.feature.studio.AiLabState
import com.example.feature.studio.AiTextUiState
import com.example.ui.components.DesignTypeBadge

private val samplePrompts = listOf(
    "Intricate circular Tricolour rangoli with 24-spoke Ashoka Chakra, lotus petals & geometric borders",
    "Peacock-inspired Independence Day floor rangoli in saffron, white, and India green powder",
    "Republic Day minimalist mandala poster with crisp 24-spoke Chakra centerpiece"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiStudioPanel(
    aiState: AiLabState,
    onPromptChange: (String) -> Unit,
    onStyleChange: (AiArtStyle) -> Unit,
    onCompetitionChange: (CompetitionCategory?) -> Unit,
    onReferenceBitmapSelected: (Bitmap?) -> Unit,
    onEnhancePrompt: () -> Unit,
    onGenerateImage: (isVariation: Boolean) -> Unit,
    onRunQualityCheck: () -> Unit,
    onSaveAiArtwork: () -> Unit,
    onExportAiBitmap: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val maxDim = 1024
                    val w = info.size.width
                    val h = info.size.height
                    if (w > maxDim || h > maxDim) {
                        val scale = maxDim.toFloat() / maxOf(w, h)
                        decoder.setTargetSize((w * scale).toInt(), (h * scale).toInt())
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
                onReferenceBitmapSelected(decoded)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clear distinction: Optional online AI Raster vs Offline Editable Vector
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DesignTypeBadge(isAiRaster = true)
                    Text(
                        text = "Optional Online Module",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
                Text(
                    text = "AI generates raster artistic concepts when online. Your offline procedural vector generator remains 100% available without internet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }

        // Prompt Input
        OutlinedTextField(
            value = aiState.prompt,
            onValueChange = onPromptChange,
            label = { Text("Describe your Tricolour artwork or rangoli") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_prompt_input")
        )

        // Quick Prompt Ideas
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            samplePrompts.forEachIndexed { idx, sample ->
                AssistChip(
                    onClick = { onPromptChange(sample) },
                    label = { Text("Idea ${idx + 1}") }
                )
            }
        }

        // Artistic Style
        Text("Artistic Style", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AiArtStyle.entries.forEach { style ->
                FilterChip(
                    selected = aiState.selectedStyle == style,
                    onClick = { onStyleChange(style) },
                    label = { Text(style.displayName) }
                )
            }
        }

        // Competition Context
        Text("Competition Focus (Optional)", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = aiState.selectedCompetition == null,
                onClick = { onCompetitionChange(null) },
                label = { Text("General") }
            )
            listOf(
                CompetitionCategory.REPUBLIC_DAY_ART,
                CompetitionCategory.INDEPENDENCE_DAY_ART,
                CompetitionCategory.COLLEGE_RANGOLI,
                CompetitionCategory.POSTER_MAKING,
                CompetitionCategory.ADVANCED_MANDALA
            ).forEach { cat ->
                FilterChip(
                    selected = aiState.selectedCompetition == cat,
                    onClick = { onCompetitionChange(cat) },
                    label = { Text(cat.displayName) }
                )
            }
        }

        // Optional Image-to-Design Inspiration Reference via Photo Picker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (aiState.referenceInspirationBitmap == null) "Reference Photo" else "Change Photo")
            }
            OutlinedButton(
                onClick = onEnhancePrompt,
                enabled = aiState.conceptState !is AiTextUiState.Loading,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_enhance_prompt_button")
            ) {
                Icon(Icons.Default.TipsAndUpdates, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Enhance Prompt")
            }
        }

        if (aiState.referenceInspirationBitmap != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        bitmap = aiState.referenceInspirationBitmap.asImageBitmap(),
                        contentDescription = "Selected inspiration reference photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Text(
                        text = "Image-to-Design inspiration attached. AI will reinterpret its motifs in Indian Tricolour.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onReferenceBitmapSelected(null) }) {
                        Icon(Icons.Default.Close, contentDescription = "Remove reference photo")
                    }
                }
            }
        }

        // Concept / Prompt Enhancement Output
        when (val cState = aiState.conceptState) {
            is AiTextUiState.Idle -> Unit
            is AiTextUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Enhancing concept & composition guidance...", style = MaterialTheme.typography.bodySmall)
                }
            }
            is AiTextUiState.Error -> {
                Text(
                    text = "Concept Error: ${cState.message}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            is AiTextUiState.Success -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(cState.data.title, style = MaterialTheme.typography.titleSmall)
                        Text(cState.data.compositionNotes, style = MaterialTheme.typography.bodySmall)
                        if (cState.data.suggestedMaterials.isNotEmpty()) {
                            Text(
                                text = "Materials: ${cState.data.suggestedMaterials.joinToString(" • ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Generate Primary CTA
        Button(
            onClick = { onGenerateImage(false) },
            enabled = aiState.imageState !is AiImageUiState.Loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("ai_generate_image_button")
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Generate AI Tricolour Artwork")
        }

        // Generated AI Artwork Area
        when (val imgState = aiState.imageState) {
            is AiImageUiState.Idle -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Tap Generate to synthesize an original AI raster artwork, then run Competition Readiness Check to verify Tricolour accuracy, symmetry & Chakra structure.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            is AiImageUiState.Loading -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Synthesizing AI Tricolour Artwork...",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "High-detail image generation typically takes 25–60 seconds.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            is AiImageUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "AI Generation Unavailable",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = imgState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            is AiImageUiState.Success -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        Image(
                            bitmap = imgState.bitmap.asImageBitmap(),
                            contentDescription = "AI Generated Tricolour Artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth()
                        )
                        DesignTypeBadge(
                            isAiRaster = true,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onGenerateImage(true) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Variation")
                        }
                        OutlinedButton(
                            onClick = onSaveAiArtwork,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = { onExportAiBitmap(imgState.bitmap) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export")
                        }
                    }

                    // Competition Quality Verification (Colour, Symmetry & Chakra structure)
                    Button(
                        onClick = onRunQualityCheck,
                        enabled = aiState.reviewState !is AiTextUiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_quality_check_button")
                    ) {
                        Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Verify Competition Readiness (Colour, Symmetry & Chakra)")
                    }

                    when (val rState = aiState.reviewState) {
                        is AiTextUiState.Idle -> Unit
                        is AiTextUiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Inspecting Tricolour accuracy, symmetry & Ashoka Chakra...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is AiTextUiState.Error -> {
                            Text(
                                text = "Inspection failed: ${rState.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        is AiTextUiState.Success -> {
                            val rev = rState.data
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (rev.isCompetitionReady) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = if (rev.isCompetitionReady) "Competition-Ready Verified" else "Needs Refinement Before Submission",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(rev.verdict, style = MaterialTheme.typography.bodySmall)
                                    ScoreBar("Tricolour Accuracy", rev.colorAccuracyScore)
                                    ScoreBar("Symmetry & Balance", rev.symmetryScore)
                                    ScoreBar("Ashoka Chakra Structure", rev.chakraStructureScore)
                                    rev.recommendations.forEach { rec ->
                                        Text("• $rec", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreBar(label: String, score: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("$score / 100", style = MaterialTheme.typography.labelSmall)
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}
