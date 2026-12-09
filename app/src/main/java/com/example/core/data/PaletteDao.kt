package com.example.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PaletteDao {
    @Query("SELECT * FROM palettes ORDER BY isOfficialTricolour DESC, isCustom ASC, createdAt DESC")
    fun getAllPalettes(): Flow<List<Palette>>

    @Query("SELECT * FROM palettes WHERE isCustom = 0 ORDER BY isOfficialTricolour DESC, id ASC")
    fun getPresetPalettes(): Flow<List<Palette>>

    @Query("SELECT * FROM palettes WHERE isCustom = 1 ORDER BY createdAt DESC")
    fun getCustomPalettes(): Flow<List<Palette>>

    @Query("SELECT * FROM palettes WHERE id = :id LIMIT 1")
    suspend fun getPaletteById(id: Long): Palette?

    @Query("SELECT * FROM palettes WHERE name = :name LIMIT 1")
    suspend fun getPaletteByName(name: String): Palette?

    @Query("SELECT COUNT(*) FROM palettes")
    suspend fun getPaletteCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPalette(palette: Palette): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPalettesIfAbsent(palettes: List<Palette>): List<Long>

    @Update
    suspend fun updatePalette(palette: Palette)

    @Query("DELETE FROM palettes WHERE id = :id")
    suspend fun deletePaletteById(id: Long)
}
