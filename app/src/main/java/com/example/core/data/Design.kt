package com.example.core.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "designs",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Palette::class,
            parentColumns = ["id"],
            childColumns = ["paletteId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["designCode"]),
        Index(value = ["categoryId"]),
        Index(value = ["paletteId"]),
        Index(value = ["updatedAt"])
    ]
)
data class Design(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val designCode: String,
    val title: String,
    val styleName: String,
    val categoryName: String,
    val categoryId: Long? = null,
    val paletteId: Long? = null,
    val isUserCreated: Boolean = false,
    val isAiGenerated: Boolean = false,
    val isFavorite: Boolean = false,
    val designConfigJson: String,
    val studioStateJson: String = "",
    val previewImagePath: String? = null,
    val aiPrompt: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
