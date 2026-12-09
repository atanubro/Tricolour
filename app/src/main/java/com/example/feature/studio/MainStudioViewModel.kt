package com.example.feature.studio

import android.graphics.Bitmap
import androidx.lifecycle.viewModelScope
import com.example.core.ai.AiArtStyle
import com.example.core.ai.AiCompetitionReview
import com.example.core.ai.AiDesignConcept
import com.example.core.ai.AiResult
import com.example.core.ai.TricolourAiService
import com.example.core.base.BaseViewModel
import com.example.core.base.UiEvent
import com.example.core.base.UiState
import com.example.core.data.Category
import com.example.core.data.CategoryRepository
import com.example.core.data.Design
import com.example.core.data.DesignRepository
import com.example.core.data.Palette
import com.example.core.data.PaletteRepository
import com.example.core.data.UserPreferences
import com.example.core.data.UserPreferencesRepository
import com.example.core.engine.AshokaChakraConfig
import com.example.core.engine.BorderStyle
import com.example.core.engine.CompetitionCategory
import com.example.core.engine.ComplexityLevel
import com.example.core.engine.CompositionShape
import com.example.core.engine.DesignConfig
import com.example.core.engine.DesignConfigJson
import com.example.core.engine.FlagCompositionTemplate
import com.example.core.engine.LayerSettings
import com.example.core.engine.OfficialFlagColors
import com.example.core.engine.PalettePreset
import com.example.core.engine.ProceduralDesignEngine
import com.example.core.engine.ProceduralDesignGenerator
import com.example.core.engine.RangoliStyle
import com.example.core.engine.RangoliTechnique
import com.example.core.engine.StudioDrawingState
import com.example.core.engine.StudioShapeItem
import com.example.core.engine.StudioStickerItem
import com.example.core.engine.StudioStroke
import com.example.core.engine.StudioTextItem
import com.example.core.engine.TricolourPalette
import com.example.core.export.ArtworkExportManager
import com.example.core.i18n.AppLanguage
import com.example.ui.theme.AppThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class GeneratorSection(val label: String) {
    RANGOLI("Rangoli & Art"),
    CHAKRA_LAB("Chakra Lab"),
    COMPETITION("Competition"),
    AI_STUDIO("AI Studio")
}

sealed interface AiImageUiState {
    data object Idle : AiImageUiState
    data object Loading : AiImageUiState
    data class Success(val bitmap: Bitmap, val promptUsed: String) : AiImageUiState
    data class Error(val message: String) : AiImageUiState
}

sealed interface AiTextUiState<out T> {
    data object Idle : AiTextUiState<Nothing>
    data object Loading : AiTextUiState<Nothing>
    data class Success<T>(val data: T) : AiTextUiState<T>
    data class Error(val message: String) : AiTextUiState<Nothing>
}

data class AiLabState(
    val prompt: String = "Create an intricate circular Tricolour rangoli with a 24-spoke Ashoka Chakra in the centre, lotus petals, geometric borders, and symmetrical floral patterns.",
    val selectedStyle: AiArtStyle = AiArtStyle.TRADITIONAL_POWDER,
    val selectedCompetition: CompetitionCategory? = CompetitionCategory.REPUBLIC_DAY_ART,
    val conceptState: AiTextUiState<AiDesignConcept> = AiTextUiState.Idle,
    val imageState: AiImageUiState = AiImageUiState.Idle,
    val reviewState: AiTextUiState<AiCompetitionReview> = AiTextUiState.Idle,
    val referenceInspirationBitmap: Bitmap? = null
)

data class StudioWorkspaceSnapshot(
    val design: DesignConfig,
    val studioState: StudioDrawingState
)

data class MainStudioUiState(
    val currentDesign: DesignConfig = ProceduralDesignGenerator.generateDesign(
        seed = 20260815L,
        style = RangoliStyle.LOTUS_INSPIRED,
        complexity = ComplexityLevel.ADVANCED,
        palettePreset = PalettePreset.CLASSIC_TRICOLOUR
    ),
    val currentEntityId: Long = 0L,
    val studioState: StudioDrawingState = StudioDrawingState(),
    val generatorSection: GeneratorSection = GeneratorSection.RANGOLI,
    val competitionCategory: CompetitionCategory = CompetitionCategory.REPUBLIC_DAY_ART,
    val competitionFeet: Int = 4,
    val aiState: AiLabState = AiLabState(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
) : UiState

sealed interface MainStudioUiEvent : UiEvent {
    data class ShowMessage(val message: String) : MainStudioUiEvent
}

@HiltViewModel
class MainStudioViewModel @Inject constructor(
    private val designRepository: DesignRepository,
    private val categoryRepository: CategoryRepository,
    private val paletteRepository: PaletteRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val proceduralEngine: ProceduralDesignEngine,
    private val aiService: TricolourAiService,
    val exportManager: ArtworkExportManager
) : BaseViewModel<MainStudioUiState, MainStudioUiEvent>(MainStudioUiState()) {

    init {
        launchSafely {
            categoryRepository.ensureDefaultCategoriesSeeded()
            paletteRepository.ensureDefaultPalettesSeeded()
        }
    }

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    val allDesigns: StateFlow<List<Design>> = designRepository.allDesigns.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val favoriteDesigns: StateFlow<List<Design>> = designRepository.favoriteDesigns.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recentDesigns: StateFlow<List<Design>> = designRepository.recentDesigns.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allCategories: StateFlow<List<Category>> = categoryRepository.allCategories.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allPalettes: StateFlow<List<Palette>> = paletteRepository.allPalettes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val dailyInspiration: DesignConfig = proceduralEngine.dailyInspirationDesign()
    val featuredArtworks: List<DesignConfig> = proceduralEngine.featuredShowcaseDesigns()

    private val undoStack = ArrayDeque<StudioWorkspaceSnapshot>()
    private val redoStack = ArrayDeque<StudioWorkspaceSnapshot>()

    fun postMessage(msg: String) {
        emitEvent(MainStudioUiEvent.ShowMessage(msg))
    }

    fun selectGeneratorSection(section: GeneratorSection) {
        updateState { copy(generatorSection = section) }
    }

    private fun pushUndoSnapshot() {
        val st = currentState
        undoStack.addLast(StudioWorkspaceSnapshot(st.currentDesign, st.studioState))
        if (undoStack.size > 35) undoStack.removeFirst()
        redoStack.clear()
        updateState { copy(canUndo = undoStack.isNotEmpty(), canRedo = false) }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val st = currentState
        redoStack.addLast(StudioWorkspaceSnapshot(st.currentDesign, st.studioState))
        val prev = undoStack.removeLast()
        updateState {
            copy(
                currentDesign = prev.design,
                studioState = prev.studioState,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val st = currentState
        undoStack.addLast(StudioWorkspaceSnapshot(st.currentDesign, st.studioState))
        val next = redoStack.removeLast()
        updateState {
            copy(
                currentDesign = next.design,
                studioState = next.studioState,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    // --- Procedural Generation ---

    fun generateCompletelyNewDesign(
        preserveStyle: Boolean = false,
        styleOverride: RangoliStyle? = null,
        complexityOverride: ComplexityLevel? = null
    ) {
        pushUndoSnapshot()
        val cur = currentState.currentDesign
        val prefs = preferences.value
        val next = proceduralEngine.generateRandomDesign(
            previousSeed = cur.seed,
            style = styleOverride ?: if (preserveStyle) cur.style else null,
            complexity = complexityOverride ?: cur.complexity,
            palettePreset = cur.palettePreset.takeIf { it != PalettePreset.CUSTOM } ?: prefs.defaultPalette
        ).copy(canvasWidthPx = prefs.defaultCanvasSize, canvasHeightPx = prefs.defaultCanvasSize)
        updateState {
            copy(
                currentDesign = next,
                currentEntityId = 0L,
                studioState = StudioDrawingState()
            )
        }
    }

    fun generateWithParameters(
        style: RangoliStyle = currentState.currentDesign.style,
        shape: CompositionShape = currentState.currentDesign.shape,
        technique: RangoliTechnique = currentState.currentDesign.technique,
        symmetryFold: Int = currentState.currentDesign.symmetryFold,
        complexity: ComplexityLevel = currentState.currentDesign.complexity,
        palettePreset: PalettePreset = currentState.currentDesign.palettePreset
    ) {
        pushUndoSnapshot()
        val next = proceduralEngine.generateRandomDesign(
            previousSeed = currentState.currentDesign.seed,
            style = style,
            shape = shape,
            technique = technique,
            symmetryFold = symmetryFold,
            complexity = complexity,
            palettePreset = palettePreset
        )
        updateState { copy(currentDesign = next, currentEntityId = 0L) }
    }

    fun generateCompetitionDesign(
        category: CompetitionCategory = currentState.competitionCategory,
        complexity: ComplexityLevel = currentState.currentDesign.complexity
    ) {
        pushUndoSnapshot()
        val next = proceduralEngine.generateForCompetition(
            category = category,
            complexity = complexity,
            palettePreset = currentState.currentDesign.palettePreset
        )
        updateState {
            copy(
                competitionCategory = category,
                currentDesign = next,
                currentEntityId = 0L,
                studioState = StudioDrawingState()
            )
        }
    }

    fun setCompetitionFeet(feet: Int) {
        updateState { copy(competitionFeet = feet.coerceIn(2, 12)) }
    }

    fun loadDesignConfig(
        config: DesignConfig,
        entityId: Long = 0L,
        studio: StudioDrawingState = StudioDrawingState()
    ) {
        pushUndoSnapshot()
        updateState {
            copy(
                currentDesign = config,
                currentEntityId = entityId,
                studioState = studio
            )
        }
    }

    fun updateDesign(recordUndo: Boolean = false, transform: (DesignConfig) -> DesignConfig) {
        if (recordUndo) pushUndoSnapshot()
        updateState { copy(currentDesign = transform(currentDesign)) }
        maybeAutoSave()
    }

    fun updateChakra(transform: (AshokaChakraConfig) -> AshokaChakraConfig) {
        updateState {
            copy(currentDesign = currentDesign.copy(chakraConfig = transform(currentDesign.chakraConfig)))
        }
    }

    fun applyPalettePreset(preset: PalettePreset) {
        pushUndoSnapshot()
        val pal = TricolourPalette.forPreset(preset)
        updateState {
            copy(
                currentDesign = currentDesign.copy(
                    palettePreset = preset,
                    palette = pal,
                    chakraConfig = currentDesign.chakraConfig.copy(colorArgb = pal.chakra)
                )
            )
        }
    }

    fun restoreOfficialFlagColors() {
        applyPalettePreset(PalettePreset.CLASSIC_TRICOLOUR)
        postMessage("Restored official Indian Tricolour palette (#FF9933 • #FFFFFF • #138808 • #000080)")
    }

    fun updateCustomPaletteColor(
        saffron: Int? = null,
        green: Int? = null,
        background: Int? = null,
        chakra: Int? = null
    ) {
        updateState {
            val cur = currentDesign
            val newPal = cur.palette.copy(
                saffron = saffron ?: cur.palette.saffron,
                green = green ?: cur.palette.green,
                background = background ?: cur.palette.background,
                chakra = chakra ?: cur.palette.chakra
            )
            copy(
                currentDesign = cur.copy(
                    palettePreset = PalettePreset.CUSTOM,
                    palette = newPal,
                    chakraConfig = cur.chakraConfig.copy(colorArgb = newPal.chakra)
                )
            )
        }
    }

    fun updateLayers(transform: (LayerSettings) -> LayerSettings) {
        updateState {
            copy(currentDesign = currentDesign.copy(layers = transform(currentDesign.layers)))
        }
    }

    // --- Artwork Studio Operations ---

    fun addStroke(stroke: StudioStroke) {
        pushUndoSnapshot()
        updateState { copy(studioState = studioState.copy(strokes = studioState.strokes + stroke)) }
        maybeAutoSave()
    }

    fun addShape(shape: StudioShapeItem) {
        pushUndoSnapshot()
        updateState { copy(studioState = studioState.copy(shapes = studioState.shapes + shape)) }
        maybeAutoSave()
    }

    fun addText(textItem: StudioTextItem) {
        pushUndoSnapshot()
        updateState { copy(studioState = studioState.copy(texts = studioState.texts + textItem)) }
        maybeAutoSave()
    }

    fun addSticker(sticker: StudioStickerItem) {
        pushUndoSnapshot()
        updateState { copy(studioState = studioState.copy(stickers = studioState.stickers + sticker)) }
        maybeAutoSave()
    }

    fun removeLastSticker() {
        if (currentState.studioState.stickers.isEmpty()) return
        pushUndoSnapshot()
        updateState { copy(studioState = studioState.copy(stickers = studioState.stickers.dropLast(1))) }
        maybeAutoSave()
    }

    fun clearStudioAnnotations() {
        pushUndoSnapshot()
        updateState { copy(studioState = StudioDrawingState(flagTemplate = studioState.flagTemplate)) }
    }

    fun startBlankStudioCanvas(template: FlagCompositionTemplate = FlagCompositionTemplate.TRICOLOUR_WAVE) {
        pushUndoSnapshot()
        val seed = System.nanoTime()
        val blank = DesignConfig(
            designId = ProceduralDesignGenerator.createDesignId(seed),
            seed = seed,
            title = "Studio Artwork",
            style = RangoliStyle.FREEFORM_ARTISTIC,
            borderStyle = BorderStyle.TRICOLOUR_RIBBON,
            chakraConfig = AshokaChakraConfig(enabled = true, scale = 0.22f, colorArgb = OfficialFlagColors.ASHOKA_NAVY),
            rings = emptyList()
        )
        updateState {
            copy(
                currentDesign = blank,
                currentEntityId = 0L,
                studioState = StudioDrawingState(flagTemplate = template)
            )
        }
    }

    fun setFlagTemplate(template: FlagCompositionTemplate) {
        pushUndoSnapshot()
        updateState { copy(studioState = studioState.copy(flagTemplate = template)) }
    }

    fun setStudioBackgroundColor(colorArgb: Int) {
        pushUndoSnapshot()
        updateState {
            copy(
                studioState = studioState.copy(backgroundOverrideArgb = colorArgb),
                currentDesign = currentDesign.copy(palette = currentDesign.palette.copy(background = colorArgb))
            )
        }
    }

    fun setImportedImage(path: String?, alpha: Float = 0.35f) {
        pushUndoSnapshot()
        updateState { copy(studioState = studioState.copy(importedImagePath = path, importedImageAlpha = alpha)) }
    }

    fun setCanvasAspectSize(widthPx: Int, heightPx: Int) {
        pushUndoSnapshot()
        updateState {
            copy(currentDesign = currentDesign.copy(canvasWidthPx = widthPx, canvasHeightPx = heightPx))
        }
    }

    // --- Offline Room Persistence ---

    fun saveCurrentDesign(showToast: Boolean = true) {
        launchSafely(
            onError = { e -> if (showToast) postMessage("Save failed: ${e.localizedMessage ?: "Error"}") }
        ) {
            val st = currentState
            val id = designRepository.saveVectorDesign(
                config = st.currentDesign,
                studioState = st.studioState,
                existingId = st.currentEntityId
            )
            updateState { copy(currentEntityId = id) }
            if (showToast) postMessage("Saved \"${st.currentDesign.title}\" offline.")
        }
    }

    private fun maybeAutoSave() {
        if (preferences.value.autoSaveEnabled && currentState.currentEntityId > 0L) {
            saveCurrentDesign(showToast = false)
        }
    }

    fun openSavedEntity(entity: Design): Boolean {
        val decoded = DesignConfigJson.decodeDesign(entity.designConfigJson) ?: return false
        val studio = DesignConfigJson.decodeStudioState(entity.studioStateJson)
        loadDesignConfig(decoded, entityId = entity.id, studio = studio)
        return true
    }

    fun toggleFavorite(entity: Design) = launchSafely {
        designRepository.toggleFavorite(entity)
    }

    fun renameSavedDesign(id: Long, newTitle: String) = launchSafely {
        designRepository.renameDesign(id, newTitle)
        if (currentState.currentEntityId == id) {
            updateState { copy(currentDesign = currentDesign.copy(title = newTitle.trim())) }
        }
        postMessage("Renamed design.")
    }

    fun duplicateSavedDesign(entity: Design) = launchSafely {
        designRepository.duplicateDesign(entity)
        postMessage("Duplicated \"${entity.title}\".")
    }

    fun deleteSavedDesign(entity: Design) = launchSafely {
        designRepository.deleteDesign(entity)
        if (currentState.currentEntityId == entity.id) {
            updateState { copy(currentEntityId = 0L) }
        }
        postMessage("Deleted \"${entity.title}\".")
    }

    fun saveCurrentPaletteToLibrary(name: String) = launchSafely {
        paletteRepository.saveCustomPalette(name, currentState.currentDesign.palette)
        postMessage("Saved palette \"$name\" offline.")
    }

    fun createCustomCategory(name: String, description: String = "") = launchSafely {
        if (name.isNotBlank()) {
            categoryRepository.createCustomCategory(name, description)
            postMessage("Created category \"${name.trim()}\".")
        }
    }

    // --- Optional Online Firebase AI Logic Studio ---

    fun updateAiPrompt(prompt: String) = updateState { copy(aiState = aiState.copy(prompt = prompt)) }
    fun updateAiStyle(style: AiArtStyle) = updateState { copy(aiState = aiState.copy(selectedStyle = style)) }
    fun updateAiCompetition(category: CompetitionCategory?) = updateState {
        copy(aiState = aiState.copy(selectedCompetition = category))
    }
    fun setAiReferenceBitmap(bitmap: Bitmap?) = updateState {
        copy(aiState = aiState.copy(referenceInspirationBitmap = bitmap))
    }

    fun enhanceAiPrompt() {
        val current = currentState.aiState
        if (current.prompt.isBlank()) {
            postMessage("Enter an idea or prompt first.")
            return
        }
        launchSafely {
            updateState { copy(aiState = aiState.copy(conceptState = AiTextUiState.Loading)) }
            when (val res = aiService.enhancePromptAndConcept(
                userPrompt = current.prompt,
                style = current.selectedStyle,
                competitionContext = current.selectedCompetition?.displayName
            )) {
                is AiResult.Success -> updateState {
                    copy(
                        aiState = aiState.copy(
                            prompt = res.data.enhancedPrompt,
                            conceptState = AiTextUiState.Success(res.data)
                        )
                    )
                }
                is AiResult.Error -> updateState {
                    copy(aiState = aiState.copy(conceptState = AiTextUiState.Error(res.message)))
                }
            }
        }
    }

    fun generateAiArtwork(isVariation: Boolean = false) {
        val current = currentState.aiState
        if (current.prompt.isBlank()) {
            postMessage("Please enter a prompt to generate AI artwork.")
            return
        }
        val refBitmap = when {
            isVariation && current.imageState is AiImageUiState.Success -> current.imageState.bitmap
            else -> current.referenceInspirationBitmap
        }
        launchSafely {
            updateState {
                copy(
                    aiState = aiState.copy(
                        imageState = AiImageUiState.Loading,
                        reviewState = AiTextUiState.Idle
                    )
                )
            }
            when (val res = aiService.generateArtworkImage(
                promptText = current.prompt,
                style = current.selectedStyle,
                competitionCategory = current.selectedCompetition?.displayName,
                referenceBitmap = refBitmap,
                isVariation = isVariation
            )) {
                is AiResult.Success -> updateState {
                    copy(aiState = aiState.copy(imageState = AiImageUiState.Success(res.data, current.prompt)))
                }
                is AiResult.Error -> updateState {
                    copy(aiState = aiState.copy(imageState = AiImageUiState.Error(res.message)))
                }
            }
        }
    }

    fun runAiCompetitionQualityCheck() {
        val imgState = currentState.aiState.imageState
        if (imgState !is AiImageUiState.Success) return
        launchSafely {
            updateState { copy(aiState = aiState.copy(reviewState = AiTextUiState.Loading)) }
            when (val res = aiService.evaluateCompetitionReadiness(imgState.bitmap)) {
                is AiResult.Success -> updateState {
                    copy(aiState = aiState.copy(reviewState = AiTextUiState.Success(res.data)))
                }
                is AiResult.Error -> updateState {
                    copy(aiState = aiState.copy(reviewState = AiTextUiState.Error(res.message)))
                }
            }
        }
    }

    fun saveAiArtworkToGallery() {
        val state = currentState.aiState
        val imgState = state.imageState as? AiImageUiState.Success ?: return
        val conceptTitle = (state.conceptState as? AiTextUiState.Success)?.data?.title
            ?: "AI ${state.selectedStyle.displayName}"
        launchSafely {
            designRepository.saveAiDesign(
                title = conceptTitle,
                prompt = imgState.promptUsed,
                categoryName = state.selectedCompetition?.displayName ?: "AI Artwork",
                bitmap = imgState.bitmap
            )
            postMessage("Saved AI raster concept to My Designs.")
        }
    }

    // --- Settings Preferences ---

    fun setThemeMode(mode: AppThemeMode) = launchSafely { preferencesRepository.setThemeMode(mode) }
    fun setLanguage(lang: AppLanguage) = launchSafely { preferencesRepository.setLanguage(lang) }
    fun setCreatorName(name: String) = launchSafely { preferencesRepository.setCreatorName(name) }
    fun setDefaultCanvasSize(size: Int) = launchSafely { preferencesRepository.setDefaultCanvasSize(size) }
    fun setDefaultComplexity(level: ComplexityLevel) = launchSafely { preferencesRepository.setDefaultComplexity(level) }
    fun setDefaultPalette(preset: PalettePreset) = launchSafely { preferencesRepository.setDefaultPalette(preset) }
    fun setDefaultExportRes(res: Int) = launchSafely { preferencesRepository.setDefaultExportResolution(res) }
    fun setAutoSave(enabled: Boolean) = launchSafely { preferencesRepository.setAutoSaveEnabled(enabled) }

    fun clearExportCache() = launchSafely {
        val bytes = designRepository.clearExportCache()
        val kb = bytes / 1024L
        postMessage("Cleared export cache (${kb} KB freed).")
    }
}
