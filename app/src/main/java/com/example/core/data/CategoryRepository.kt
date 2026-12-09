package com.example.core.data

import com.example.core.engine.CompetitionCategory
import com.example.core.engine.RangoliStyle
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline-first repository contract for rangoli styles, competition tracks,
 * and custom user artwork categories.
 */
interface CategoryRepository {
    val allCategories: Flow<List<Category>>
    val competitionCategories: Flow<List<Category>>
    val artStyleCategories: Flow<List<Category>>

    suspend fun getCategoryById(id: Long): Category?
    suspend fun getCategoryBySlug(slug: String): Category?
    suspend fun getCategoryByName(name: String): Category?
    suspend fun upsertCategory(category: Category): Long
    suspend fun createCustomCategory(name: String, description: String = "", isCompetition: Boolean = false): Long
    suspend fun deleteCategoryById(id: Long)
    suspend fun ensureDefaultCategoriesSeeded()
}

@Singleton
class OfflineFirstCategoryRepository @Inject constructor(
    private val categoryDao: CategoryDao
) : CategoryRepository {

    override val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()
    override val competitionCategories: Flow<List<Category>> = categoryDao.getCompetitionCategories()
    override val artStyleCategories: Flow<List<Category>> = categoryDao.getArtStyleCategories()

    override suspend fun getCategoryById(id: Long): Category? = categoryDao.getCategoryById(id)

    override suspend fun getCategoryBySlug(slug: String): Category? = categoryDao.getCategoryBySlug(slug)

    override suspend fun getCategoryByName(name: String): Category? = categoryDao.getCategoryByName(name)

    override suspend fun upsertCategory(category: Category): Long = categoryDao.upsertCategory(category)

    override suspend fun createCustomCategory(
        name: String,
        description: String,
        isCompetition: Boolean
    ): Long {
        val trimmed = name.trim()
        val slug = "custom-" + trimmed.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        val existing = categoryDao.getCategoryBySlug(slug)
        if (existing != null) return existing.id
        return categoryDao.upsertCategory(
            Category(
                slug = slug.ifBlank { "custom-${System.currentTimeMillis()}" },
                name = trimmed,
                description = description.trim(),
                isCompetition = isCompetition,
                isSystemDefault = false,
                sortOrder = 100
            )
        )
    }

    override suspend fun deleteCategoryById(id: Long) = categoryDao.deleteCategoryById(id)

    override suspend fun ensureDefaultCategoriesSeeded() {
        val defaults = buildList {
            var order = 0
            RangoliStyle.entries.forEach { style ->
                add(
                    Category(
                        slug = "style-${style.name.lowercase().replace('_', '-')}",
                        name = style.displayName,
                        description = style.subtitle,
                        isCompetition = false,
                        isSystemDefault = true,
                        sortOrder = order++
                    )
                )
            }
            CompetitionCategory.entries.forEach { comp ->
                add(
                    Category(
                        slug = "competition-${comp.name.lowercase().replace('_', '-')}",
                        name = comp.displayName,
                        description = "Recommended ${comp.defaultSizeLabel} • ~${comp.baseMinutes} min",
                        isCompetition = true,
                        isSystemDefault = true,
                        sortOrder = order++
                    )
                )
            }
        }
        categoryDao.insertCategoriesIfAbsent(defaults)
    }
}
