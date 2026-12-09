package com.example.core.data

import com.example.core.engine.PalettePreset
import com.example.core.engine.TricolourPalette
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline-first repository contract for storing official Indian Tricolour palettes
 * and user-customized color palettes locally in Room.
 */
interface PaletteRepository {
    val allPalettes: Flow<List<Palette>>
    val presetPalettes: Flow<List<Palette>>
    val customPalettes: Flow<List<Palette>>

    suspend fun getPaletteById(id: Long): Palette?
    suspend fun getPaletteByName(name: String): Palette?
    suspend fun upsertPalette(palette: Palette): Long
    suspend fun saveCustomPalette(name: String, colors: TricolourPalette): Long
    suspend fun deletePaletteById(id: Long)
    suspend fun ensureDefaultPalettesSeeded()
}

@Singleton
class OfflineFirstPaletteRepository @Inject constructor(
    private val paletteDao: PaletteDao
) : PaletteRepository {

    override val allPalettes: Flow<List<Palette>> = paletteDao.getAllPalettes()
    override val presetPalettes: Flow<List<Palette>> = paletteDao.getPresetPalettes()
    override val customPalettes: Flow<List<Palette>> = paletteDao.getCustomPalettes()

    override suspend fun getPaletteById(id: Long): Palette? = paletteDao.getPaletteById(id)

    override suspend fun getPaletteByName(name: String): Palette? = paletteDao.getPaletteByName(name)

    override suspend fun upsertPalette(palette: Palette): Long = paletteDao.upsertPalette(palette)

    override suspend fun saveCustomPalette(name: String, colors: TricolourPalette): Long {
        val trimmed = name.trim().ifBlank { "Custom Tricolour ${System.currentTimeMillis() % 1000}" }
        val existing = paletteDao.getPaletteByName(trimmed)
        return paletteDao.upsertPalette(
            Palette(
                id = existing?.id ?: 0L,
                name = trimmed,
                saffronColorArgb = colors.saffron,
                whiteColorArgb = colors.white,
                greenColorArgb = colors.green,
                navyColorArgb = colors.chakra,
                accentColorArgb = colors.accent,
                backgroundColorArgb = colors.background,
                isOfficialTricolour = false,
                isCustom = true
            )
        )
    }

    override suspend fun deletePaletteById(id: Long) = paletteDao.deletePaletteById(id)

    override suspend fun ensureDefaultPalettesSeeded() {
        val defaults = PalettePreset.entries
            .filter { it != PalettePreset.CUSTOM }
            .map { preset ->
                val colors = TricolourPalette.forPreset(preset)
                Palette(
                    name = preset.displayName,
                    saffronColorArgb = colors.saffron,
                    whiteColorArgb = colors.white,
                    greenColorArgb = colors.green,
                    navyColorArgb = colors.chakra,
                    accentColorArgb = colors.accent,
                    backgroundColorArgb = colors.background,
                    isOfficialTricolour = preset == PalettePreset.CLASSIC_TRICOLOUR,
                    isCustom = false
                )
            }
        paletteDao.insertPalettesIfAbsent(defaults)
    }
}
