package com.example.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.engine.ComplexityLevel
import com.example.core.engine.PalettePreset
import com.example.core.i18n.AppLanguage
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "tricolour_studio_prefs")

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val creatorName: String = "Artist",
    val defaultCanvasSize: Int = 2048,
    val defaultComplexity: ComplexityLevel = ComplexityLevel.INTERMEDIATE,
    val defaultPalette: PalettePreset = PalettePreset.CLASSIC_TRICOLOUR,
    val defaultExportResolution: Int = 2048,
    val autoSaveEnabled: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val CREATOR_NAME = stringPreferencesKey("creator_name")
        val DEFAULT_CANVAS_SIZE = intPreferencesKey("default_canvas_size")
        val DEFAULT_COMPLEXITY = stringPreferencesKey("default_complexity")
        val DEFAULT_PALETTE = stringPreferencesKey("default_palette")
        val DEFAULT_EXPORT_RES = intPreferencesKey("default_export_res")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
    }

    val preferences: Flow<UserPreferences> = context.studioDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = runCatching {
                AppThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.name)
            }.getOrDefault(AppThemeMode.SYSTEM),
            language = AppLanguage.entries.firstOrNull {
                it.code == prefs[Keys.LANGUAGE]
            } ?: AppLanguage.ENGLISH,
            creatorName = prefs[Keys.CREATOR_NAME] ?: "Artist",
            defaultCanvasSize = prefs[Keys.DEFAULT_CANVAS_SIZE] ?: 2048,
            defaultComplexity = runCatching {
                ComplexityLevel.valueOf(prefs[Keys.DEFAULT_COMPLEXITY] ?: ComplexityLevel.INTERMEDIATE.name)
            }.getOrDefault(ComplexityLevel.INTERMEDIATE),
            defaultPalette = runCatching {
                PalettePreset.valueOf(prefs[Keys.DEFAULT_PALETTE] ?: PalettePreset.CLASSIC_TRICOLOUR.name)
            }.getOrDefault(PalettePreset.CLASSIC_TRICOLOUR),
            defaultExportResolution = prefs[Keys.DEFAULT_EXPORT_RES] ?: 2048,
            autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.studioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.studioDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setCreatorName(name: String) {
        context.studioDataStore.edit { it[Keys.CREATOR_NAME] = name.trim().ifEmpty { "Artist" } }
    }

    suspend fun setDefaultCanvasSize(size: Int) {
        context.studioDataStore.edit { it[Keys.DEFAULT_CANVAS_SIZE] = size }
    }

    suspend fun setDefaultComplexity(level: ComplexityLevel) {
        context.studioDataStore.edit { it[Keys.DEFAULT_COMPLEXITY] = level.name }
    }

    suspend fun setDefaultPalette(preset: PalettePreset) {
        context.studioDataStore.edit { it[Keys.DEFAULT_PALETTE] = preset.name }
    }

    suspend fun setDefaultExportResolution(res: Int) {
        context.studioDataStore.edit { it[Keys.DEFAULT_EXPORT_RES] = res }
    }

    suspend fun setAutoSaveEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.AUTO_SAVE] = enabled }
    }
}
