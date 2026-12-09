package com.example.core.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "palettes",
    indices = [
        Index(value = ["name"], unique = true)
    ]
)
data class Palette(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val saffronColorArgb: Int = 0xFFFF9933.toInt(),
    val whiteColorArgb: Int = 0xFFFFFFFF.toInt(),
    val greenColorArgb: Int = 0xFF138808.toInt(),
    val navyColorArgb: Int = 0xFF000080.toInt(),
    val accentColorArgb: Int = 0xFFC79B2A.toInt(),
    val backgroundColorArgb: Int = 0xFFFFFFFF.toInt(),
    val isOfficialTricolour: Boolean = false,
    val isCustom: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
