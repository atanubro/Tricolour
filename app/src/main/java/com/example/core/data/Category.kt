package com.example.core.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["slug"], unique = true),
        Index(value = ["name"])
    ]
)
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val slug: String,
    val name: String,
    val description: String = "",
    val isCompetition: Boolean = false,
    val isSystemDefault: Boolean = true,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
