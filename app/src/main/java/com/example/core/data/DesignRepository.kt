package com.example.core.data

import android.content.Context
import android.graphics.Bitmap
import com.example.core.engine.DesignConfig
import com.example.core.engine.DesignConfigJson
import com.example.core.engine.DesignVectorRenderer
import com.example.core.engine.ProceduralDesignGenerator
import com.example.core.engine.StudioDrawingState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline-first repository contract for storing, organizing, and retrieving
 * generated and user-created Tricolour artwork & rangoli designs.
 */
interface DesignRepository {
    val allDesigns: Flow<List<Design>>
    val favoriteDesigns: Flow<List<Design>>
    val recentDesigns: Flow<List<Design>>
    val userCreatedDesigns: Flow<List<Design>>
    val generatedDesigns: Flow<List<Design>>

    fun getDesignsByCategory(categoryId: Long): Flow<List<Design>>
    fun getDesignsByPalette(paletteId: Long): Flow<List<Design>>
    fun searchDesigns(query: String): Flow<List<Design>>

    suspend fun upsertDesign(design: Design): Long

    suspend fun saveVectorDesign(
        config: DesignConfig,
        studioState: StudioDrawingState = StudioDrawingState(),
        existingId: Long = 0L,
        isFavorite: Boolean = false,
        isUserCreated: Boolean = false
    ): Long

    suspend fun saveAiDesign(
        title: String,
        prompt: String,
        categoryName: String,
        bitmap: Bitmap
    ): Long

    suspend fun getDesignById(id: Long): Design?
    suspend fun toggleFavorite(design: Design)
    suspend fun renameDesign(id: Long, newTitle: String)
    suspend fun duplicateDesign(design: Design): Long
    suspend fun deleteDesign(design: Design)
    suspend fun clearExportCache(): Long
}

@Singleton
class OfflineFirstDesignRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val designDao: DesignDao,
    private val categoryDao: CategoryDao,
    private val paletteDao: PaletteDao
) : DesignRepository {

    override val allDesigns: Flow<List<Design>> = designDao.getAllDesigns()
    override val favoriteDesigns: Flow<List<Design>> = designDao.getFavoriteDesigns()
    override val recentDesigns: Flow<List<Design>> = designDao.getRecentDesigns(8)
    override val userCreatedDesigns: Flow<List<Design>> = designDao.getUserCreatedDesigns()
    override val generatedDesigns: Flow<List<Design>> = designDao.getGeneratedDesigns()

    private val artworksDir: File
        get() = File(context.filesDir, "artworks").apply { if (!exists()) mkdirs() }

    override fun getDesignsByCategory(categoryId: Long): Flow<List<Design>> =
        designDao.getDesignsByCategoryId(categoryId)

    override fun getDesignsByPalette(paletteId: Long): Flow<List<Design>> =
        designDao.getDesignsByPaletteId(paletteId)

    override fun searchDesigns(query: String): Flow<List<Design>> =
        designDao.searchDesigns(query.trim())

    override suspend fun upsertDesign(design: Design): Long = designDao.upsertDesign(design)

    override suspend fun saveVectorDesign(
        config: DesignConfig,
        studioState: StudioDrawingState,
        existingId: Long,
        isFavorite: Boolean,
        isUserCreated: Boolean
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val thumbFile = File(artworksDir, "thumb_${config.designId}_${now}.png")
        val thumbBmp = DesignVectorRenderer.renderToBitmap(
            widthPx = 512,
            heightPx = 512,
            config = config,
            studioState = studioState
        )
        FileOutputStream(thumbFile).use { out ->
            thumbBmp.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        thumbBmp.recycle()

        val existing = if (existingId > 0L) designDao.getDesignById(existingId) else designDao.getDesignByCode(config.designId)
        val resolvedCategoryName = config.competitionCategory?.displayName ?: config.style.displayName
        val linkedCategory = categoryDao.getCategoryByName(resolvedCategoryName)
        val linkedPalette = paletteDao.getPaletteByName(config.palettePreset.displayName)
        val hasStudioAnnotations = isUserCreated ||
            studioState.strokes.isNotEmpty() ||
            studioState.shapes.isNotEmpty() ||
            studioState.texts.isNotEmpty() ||
            studioState.stickers.isNotEmpty() ||
            !studioState.importedImagePath.isNullOrBlank()

        val entity = Design(
            id = existing?.id ?: 0L,
            designCode = config.designId,
            title = config.title,
            styleName = config.style.displayName,
            categoryName = resolvedCategoryName,
            categoryId = linkedCategory?.id ?: existing?.categoryId,
            paletteId = linkedPalette?.id ?: existing?.paletteId,
            isUserCreated = existing?.isUserCreated ?: hasStudioAnnotations,
            isAiGenerated = false,
            isFavorite = existing?.isFavorite ?: isFavorite,
            designConfigJson = DesignConfigJson.encodeDesign(config),
            studioStateJson = DesignConfigJson.encodeStudioState(studioState),
            previewImagePath = thumbFile.absolutePath,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        designDao.upsertDesign(entity)
    }

    override suspend fun saveAiDesign(
        title: String,
        prompt: String,
        categoryName: String,
        bitmap: Bitmap
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val code = "AI-${(now and 0xFFFF).toString(16).uppercase().padStart(4, '0')}"
        val imageFile = File(artworksDir, "ai_${code}_${now}.png")
        FileOutputStream(imageFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val placeholderConfig = ProceduralDesignGenerator.generateDesign(seed = now)
        val linkedCategory = categoryDao.getCategoryByName(categoryName)
        val officialPalette = paletteDao.getPaletteByName("Classic Tricolour")
        val entity = Design(
            designCode = code,
            title = title,
            styleName = "AI Raster Concept",
            categoryName = categoryName,
            categoryId = linkedCategory?.id,
            paletteId = officialPalette?.id,
            isUserCreated = false,
            isAiGenerated = true,
            isFavorite = false,
            designConfigJson = DesignConfigJson.encodeDesign(placeholderConfig.copy(title = title, designId = code)),
            studioStateJson = "",
            previewImagePath = imageFile.absolutePath,
            aiPrompt = prompt,
            createdAt = now,
            updatedAt = now
        )
        designDao.upsertDesign(entity)
    }

    override suspend fun getDesignById(id: Long): Design? = designDao.getDesignById(id)

    override suspend fun toggleFavorite(design: Design) {
        designDao.setFavorite(design.id, !design.isFavorite)
    }

    override suspend fun renameDesign(id: Long, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isNotEmpty()) {
            val current = designDao.getDesignById(id)
            if (current != null) {
                val decoded = DesignConfigJson.decodeDesign(current.designConfigJson)
                val updatedJson = if (decoded != null) {
                    DesignConfigJson.encodeDesign(decoded.copy(title = trimmed))
                } else current.designConfigJson
                designDao.updateDesign(
                    current.copy(
                        title = trimmed,
                        designConfigJson = updatedJson,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else {
                designDao.renameDesign(id, trimmed)
            }
        }
    }

    override suspend fun duplicateDesign(design: Design): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val newCode = ProceduralDesignGenerator.createDesignId(now)
        val newTitle = "${design.title} (Copy)"
        val decoded = DesignConfigJson.decodeDesign(design.designConfigJson)
        val newConfigJson = if (decoded != null) {
            DesignConfigJson.encodeDesign(decoded.copy(designId = newCode, title = newTitle))
        } else design.designConfigJson

        var newThumbPath = design.previewImagePath
        if (!design.previewImagePath.isNullOrBlank()) {
            val src = File(design.previewImagePath)
            if (src.exists()) {
                val dst = File(artworksDir, "copy_${newCode}_${now}.png")
                src.copyTo(dst, overwrite = true)
                newThumbPath = dst.absolutePath
            }
        }
        designDao.upsertDesign(
            design.copy(
                id = 0L,
                designCode = newCode,
                title = newTitle,
                designConfigJson = newConfigJson,
                previewImagePath = newThumbPath,
                isFavorite = false,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    override suspend fun deleteDesign(design: Design) {
        withContext(Dispatchers.IO) {
            designDao.deleteDesignById(design.id)
            design.previewImagePath?.let { path ->
                runCatching { File(path).delete() }
            }
        }
    }

    override suspend fun clearExportCache(): Long = withContext(Dispatchers.IO) {
        var bytesFreed = 0L
        val exportDir = File(context.cacheDir, "exports")
        if (exportDir.exists()) {
            exportDir.walkBottomUp().forEach { file ->
                if (file.isFile) {
                    bytesFreed += file.length()
                    file.delete()
                }
            }
        }
        bytesFreed
    }
}
