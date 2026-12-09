package com.example.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.data.UserPreferences
import com.example.core.engine.ComplexityLevel
import com.example.core.engine.PalettePreset
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalStudioStrings
import com.example.ui.theme.AppThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onThemeChange: (AppThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onCreatorNameChange: (String) -> Unit,
    onDefaultCanvasSizeChange: (Int) -> Unit,
    onDefaultComplexityChange: (ComplexityLevel) -> Unit,
    onDefaultPaletteChange: (PalettePreset) -> Unit,
    onDefaultExportResChange: (Int) -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    onClearCache: () -> Unit
) {
    val strings = LocalStudioStrings.current
    var creatorDraft by remember(preferences.creatorName) { mutableStateOf(preferences.creatorName) }
    var activeInfoDialog by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.settingsTitle, style = MaterialTheme.typography.headlineMedium)
        }

        // Theme & Language Card
        item {
            SettingsCard {
                Text(strings.themeLabel, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            label = { Text(mode.name.lowercase().replaceFirstChar(Char::uppercase)) },
                            modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = preferences.language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.nativeLabel) },
                            modifier = Modifier.testTag("settings_lang_${lang.code}")
                        )
                    }
                }
            }
        }

        // Artist Identity
        item {
            SettingsCard {
                Text(strings.creatorNameLabel, style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = creatorDraft,
                        onValueChange = { creatorDraft = it.take(36) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = { onCreatorNameChange(creatorDraft) }) {
                        Text("Apply")
                    }
                }
                Text(
                    text = "Appears automatically on exported Competition Submission Sheets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Defaults Card
        item {
            SettingsCard {
                Text(strings.defaultCanvasLabel, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1080, 2048, 4096).forEach { sz ->
                        FilterChip(
                            selected = preferences.defaultCanvasSize == sz,
                            onClick = { onDefaultCanvasSizeChange(sz) },
                            label = { Text("${sz}px") }
                        )
                    }
                }

                Text(strings.defaultComplexityLabel, style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ComplexityLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = preferences.defaultComplexity == lvl,
                            onClick = { onDefaultComplexityChange(lvl) },
                            label = { Text(lvl.displayName) }
                        )
                    }
                }

                Text(strings.defaultPaletteLabel, style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PalettePreset.entries.filter { it != PalettePreset.CUSTOM }.forEach { preset ->
                        FilterChip(
                            selected = preferences.defaultPalette == preset,
                            onClick = { onDefaultPaletteChange(preset) },
                            label = { Text(preset.displayName) }
                        )
                    }
                }

                Text(strings.defaultExportResLabel, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1080, 2048, 4096).forEach { res ->
                        FilterChip(
                            selected = preferences.defaultExportResolution == res,
                            onClick = { onDefaultExportResChange(res) },
                            label = { Text("${res}×${res}") }
                        )
                    }
                }
            }
        }

        // Storage & Auto-Save Card
        item {
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.autoSaveLabel, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Continuously persist Studio edits to local offline storage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = preferences.autoSaveEnabled, onCheckedChange = onAutoSaveChange)
                }

                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_clear_cache_button")
                ) {
                    Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.clearCacheLabel)
                }
            }
        }

        // Legal & About Card
        item {
            SettingsCard {
                OutlinedButton(
                    onClick = { activeInfoDialog = "about" },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.aboutLabel)
                }
                OutlinedButton(
                    onClick = { activeInfoDialog = "privacy" },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.privacyPolicyLabel)
                }
                OutlinedButton(
                    onClick = { activeInfoDialog = "terms" },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.termsOfUseLabel)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    activeInfoDialog?.let { kind ->
        val (title, body) = when (kind) {
            "about" -> "About Tricolour Art & Rangoli Studio" to
                "Version 1.0\n\nA complete offline-first Indian National Tricolour artwork & rangoli creation suite. Features a procedural vector geometry engine, authentic IS:1 24-spoke Ashoka Chakra lab, layered Artwork Studio, 8-stage physical construction guides, competition submission PDF sheets, and optional online AI concept generation."
            "privacy" -> "Privacy Policy" to
                "All procedural designs, Studio projects, preferences, and exports are stored locally on your device using Room and DataStore. No personal data is collected or sold. Photo imports use Android's zero-permission system Photo Picker. Optional online AI generation transmits only the prompt or reference photo you explicitly submit."
            else -> "Terms of Use" to
                "Exported designs are watermark-free and yours to use for school, college, office, cultural, and national festival competitions. Please honour the dignity and official proportions of the Indian National Tricolour (#FF9933, #FFFFFF, #138808) and the 24-spoke Navy Blue (#000080) Ashoka Chakra."
        }
        AlertDialog(
            onDismissRequest = { activeInfoDialog = null },
            title = { Text(title) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { activeInfoDialog = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}
