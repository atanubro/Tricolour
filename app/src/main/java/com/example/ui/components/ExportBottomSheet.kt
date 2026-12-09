package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.engine.DesignConfig
import com.example.core.engine.StudioDrawingState
import com.example.core.export.ArtworkExportManager
import com.example.core.export.ExportFormat
import com.example.core.export.ExportRequest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExportBottomSheet(
    config: DesignConfig,
    studioState: StudioDrawingState,
    exportManager: ArtworkExportManager,
    defaultResolution: Int,
    defaultCreatorName: String,
    aiRasterBitmap: Bitmap? = null,
    initialFormat: ExportFormat = ExportFormat.PNG_WHITE,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedFormat by remember { mutableStateOf(initialFormat) }
    var selectedResMode by remember { mutableStateOf(defaultResolution.toString()) }
    var customWidth by remember { mutableStateOf(defaultResolution.toString()) }
    var customHeight by remember { mutableStateOf(defaultResolution.toString()) }
    var creatorName by remember { mutableStateOf(defaultCreatorName) }
    var physicalFeet by remember { mutableIntStateOf(4) }
    var isExporting by remember { mutableStateOf(false) }

    val resolvedWidth = when (selectedResMode) {
        "1080" -> 1080
        "2048" -> 2048
        "4096" -> 4096
        else -> customWidth.toIntOrNull()?.coerceIn(512, 4096) ?: 2048
    }
    val resolvedHeight = when (selectedResMode) {
        "1080" -> 1080
        "2048" -> 2048
        "4096" -> 4096
        else -> customHeight.toIntOrNull()?.coerceIn(512, 4096) ?: 2048
    }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExporting = true
                try {
                    val ok = exportManager.exportToUri(
                        destinationUri = uri,
                        config = config,
                        studioState = studioState,
                        request = ExportRequest(
                            format = selectedFormat,
                            widthPx = resolvedWidth,
                            heightPx = resolvedHeight,
                            creatorName = creatorName,
                            physicalFeet = physicalFeet,
                            aiRasterBitmap = aiRasterBitmap
                        )
                    )
                    onMessage(if (ok) "Exported ${selectedFormat.displayName} successfully." else "Could not write file.")
                    onDismiss()
                } catch (e: Exception) {
                    onMessage("Export failed: ${e.localizedMessage ?: "Unknown error"}")
                } finally {
                    isExporting = false
                }
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Export & Share Artwork",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Clean, watermark-free high-resolution export for printing, competitions, and sharing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("Export Format", style = MaterialTheme.typography.titleSmall)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportFormat.entries.forEach { format ->
                    val isSelected = selectedFormat == format
                    Surface(
                        onClick = { selectedFormat = format },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_format_${format.name.lowercase()}")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = format.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = format.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (selectedFormat == ExportFormat.PNG_TRANSPARENT ||
                selectedFormat == ExportFormat.PNG_WHITE ||
                selectedFormat == ExportFormat.JPEG
            ) {
                Text("Output Resolution (px)", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("1080" to "1080 × 1080", "2048" to "2048 × 2048", "4096" to "4096 × 4096", "custom" to "Custom").forEach { (key, label) ->
                        FilterChip(
                            selected = selectedResMode == key,
                            onClick = { selectedResMode = key },
                            label = { Text(label) }
                        )
                    }
                }
                if (selectedResMode == "custom") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = customWidth,
                            onValueChange = { customWidth = it.filter(Char::isDigit).take(4) },
                            label = { Text("Width px") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customHeight,
                            onValueChange = { customHeight = it.filter(Char::isDigit).take(4) },
                            label = { Text("Height px") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (selectedFormat == ExportFormat.COMPETITION_SHEET_PDF) {
                OutlinedTextField(
                    value = creatorName,
                    onValueChange = { creatorName = it },
                    label = { Text("Creator / Participant Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Suggested Physical Rangoli Floor Size", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 4, 6, 8).forEach { ft ->
                        FilterChip(
                            selected = physicalFeet == ft,
                            onClick = { physicalFeet = ft },
                            label = { Text("${ft}×${ft} ft") }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (isExporting) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Rendering high-resolution export...", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val suggested = exportManager.suggestedFileName(config, selectedFormat)
                            createDocLauncher.launch(suggested)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("export_save_device_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save File")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                isExporting = true
                                try {
                                    val artifact = exportManager.exportToCache(
                                        config = config,
                                        studioState = studioState,
                                        request = ExportRequest(
                                            format = selectedFormat,
                                            widthPx = resolvedWidth,
                                            heightPx = resolvedHeight,
                                            creatorName = creatorName,
                                            physicalFeet = physicalFeet,
                                            aiRasterBitmap = aiRasterBitmap
                                        )
                                    )
                                    context.startActivity(exportManager.buildShareIntent(artifact, config.title))
                                    onMessage("Ready to share ${artifact.fileName}")
                                    onDismiss()
                                } catch (e: Exception) {
                                    onMessage("Share failed: ${e.localizedMessage ?: "Unknown error"}")
                                } finally {
                                    isExporting = false
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("export_share_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }
        }
    }
}
