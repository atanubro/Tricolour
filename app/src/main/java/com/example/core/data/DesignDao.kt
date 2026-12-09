package com.example.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DesignDao {
    @Query("SELECT * FROM designs ORDER BY updatedAt DESC")
    fun getAllDesigns(): Flow<List<Design>>

    @Query("SELECT * FROM designs WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun getFavoriteDesigns(): Flow<List<Design>>

    @Query("SELECT * FROM designs ORDER BY updatedAt DESC LIMIT :limit")
    fun getRecentDesigns(limit: Int = 8): Flow<List<Design>>

    @Query("SELECT * FROM designs WHERE categoryId = :categoryId ORDER BY updatedAt DESC")
    fun getDesignsByCategoryId(categoryId: Long): Flow<List<Design>>

    @Query("SELECT * FROM designs WHERE categoryName = :categoryName ORDER BY updatedAt DESC")
    fun getDesignsByCategoryName(categoryName: String): Flow<List<Design>>

    @Query("SELECT * FROM designs WHERE paletteId = :paletteId ORDER BY updatedAt DESC")
    fun getDesignsByPaletteId(paletteId: Long): Flow<List<Design>>

    @Query("SELECT * FROM designs WHERE isUserCreated = 1 ORDER BY updatedAt DESC")
    fun getUserCreatedDesigns(): Flow<List<Design>>

    @Query("SELECT * FROM designs WHERE isUserCreated = 0 ORDER BY updatedAt DESC")
    fun getGeneratedDesigns(): Flow<List<Design>>

    @Query(
        "SELECT * FROM designs WHERE title LIKE '%' || :query || '%' " +
            "OR styleName LIKE '%' || :query || '%' " +
            "OR categoryName LIKE '%' || :query || '%' " +
            "OR designCode LIKE '%' || :query || '%' " +
            "ORDER BY updatedAt DESC"
    )
    fun searchDesigns(query: String): Flow<List<Design>>

    @Query("SELECT * FROM designs WHERE id = :id LIMIT 1")
    suspend fun getDesignById(id: Long): Design?

    @Query("SELECT * FROM designs WHERE designCode = :code LIMIT 1")
    suspend fun getDesignByCode(code: String): Design?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDesign(design: Design): Long

    @Update
    suspend fun updateDesign(design: Design)

    @Query("UPDATE designs SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE designs SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameDesign(id: Long, title: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM designs WHERE id = :id")
    suspend fun deleteDesignById(id: Long)
}
