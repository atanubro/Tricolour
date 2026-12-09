package com.example.navigation

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.core.data.Design
import com.example.core.data.UserPreferences
import com.example.core.engine.DesignConfigJson
import com.example.core.export.ExportFormat
import com.example.feature.designs.MyDesignsScreen
import com.example.feature.generator.GeneratorScreen
import com.example.feature.home.HomeScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.studio.GeneratorSection
import com.example.feature.studio.MainStudioUiState
import com.example.feature.studio.MainStudioViewModel
import com.example.feature.studio.StudioScreen
import com.example.feature.tutorial.ConstructionGuideScreen
import java.io.File

/**
 * Helper to switch between top-level navigation tabs while preserving tab state
 * and keeping a clean single-top backstack.
 */
fun NavHostController.navigateToTopLevelTab(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Main Jetpack Compose Navigation graph connecting Home, Generate, Studio,
 * My Designs, Settings, and the Step-by-Step Construction Guide.
 */
@Composable
fun AppNavHost(
    navController: NavHostController,
    uiState: MainStudioUiState,
    preferences: UserPreferences,
    allDesigns: List<Design>,
    recentDesigns: List<Design>,
    favoriteDesigns: List<Design>,
    viewModel: MainStudioViewModel,
    onOpenExport: (ExportFormat, Bitmap?) -> Unit,
    onBatchExport: (List<Design>) -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = modifier
    ) {
        composable<HomeRoute> {
            HomeScreen(
                creatorName = preferences.creatorName,
                dailyInspiration = viewModel.dailyInspiration,
                featuredArtworks = viewModel.featuredArtworks,
                recentDesigns = recentDesigns,
                favoriteDesigns = favoriteDesigns,
                onQuickGenerate = {
                    viewModel.generateCompletelyNewDesign()
                    viewModel.selectGeneratorSection(GeneratorSection.RANGOLI)
                    navController.navigateToTopLevelTab(TopLevelDestination.GENERATE)
                },
                onOpenGeneratorSection = { section ->
                    viewModel.selectGeneratorSection(section)
                    navController.navigateToTopLevelTab(TopLevelDestination.GENERATE)
                },
                onSelectStyle = { style ->
                    viewModel.generateCompletelyNewDesign(styleOverride = style)
                    viewModel.selectGeneratorSection(GeneratorSection.RANGOLI)
                    navController.navigateToTopLevelTab(TopLevelDestination.GENERATE)
                },
                onOpenStudio = {
                    navController.navigateToTopLevelTab(TopLevelDestination.STUDIO)
                },
                onLoadDailyInspiration = {
                    viewModel.loadDesignConfig(viewModel.dailyInspiration)
                    viewModel.selectGeneratorSection(GeneratorSection.RANGOLI)
                    navController.navigateToTopLevelTab(TopLevelDestination.GENERATE)
                },
                onOpenDailyGuide = {
                    viewModel.loadDesignConfig(viewModel.dailyInspiration)
                    navController.navigate(ConstructionGuideRoute)
                },
                onSelectFeaturedArtwork = { featured ->
                    viewModel.loadDesignConfig(featured)
                    viewModel.selectGeneratorSection(GeneratorSection.RANGOLI)
                    navController.navigateToTopLevelTab(TopLevelDestination.GENERATE)
                },
                onOpenSavedDesign = { entity ->
                    if (viewModel.openSavedEntity(entity)) {
                        navController.navigateToTopLevelTab(TopLevelDestination.GENERATE)
                    }
                }
            )
        }

        composable<GenerateRoute> {
            GeneratorScreen(
                section = uiState.generatorSection,
                config = uiState.currentDesign,
                studioState = uiState.studioState,
                competitionCategory = uiState.competitionCategory,
                competitionFeet = uiState.competitionFeet,
                aiState = uiState.aiState,
                onSelectSection = viewModel::selectGeneratorSection,
                onGenerateAnother = { viewModel.generateCompletelyNewDesign() },
                onGenerateWithParams = viewModel::generateWithParameters,
                onUpdateDesign = { fn -> viewModel.updateDesign(recordUndo = false, transform = fn) },
                onUpdateChakra = viewModel::updateChakra,
                onApplyPalettePreset = viewModel::applyPalettePreset,
                onCustomColorChange = viewModel::updateCustomPaletteColor,
                onRestoreOfficialColors = viewModel::restoreOfficialFlagColors,
                onUpdateLayers = viewModel::updateLayers,
                onGenerateCompetition = viewModel::generateCompetitionDesign,
                onCompetitionFeetChange = viewModel::setCompetitionFeet,
                onSaveDesign = { viewModel.saveCurrentDesign() },
                onOpenInStudio = {
                    navController.navigateToTopLevelTab(TopLevelDestination.STUDIO)
                },
                onOpenConstructionGuide = {
                    navController.navigate(ConstructionGuideRoute)
                },
                onOpenExport = onOpenExport,
                onAiPromptChange = viewModel::updateAiPrompt,
                onAiStyleChange = viewModel::updateAiStyle,
                onAiCompetitionChange = viewModel::updateAiCompetition,
                onAiReferenceBitmap = viewModel::setAiReferenceBitmap,
                onAiEnhancePrompt = viewModel::enhanceAiPrompt,
                onAiGenerateImage = viewModel::generateAiArtwork,
                onAiRunQualityCheck = viewModel::runAiCompetitionQualityCheck,
                onAiSaveArtwork = viewModel::saveAiArtworkToGallery
            )
        }

        composable<StudioRoute> {
            StudioScreen(
                config = uiState.currentDesign,
                studioState = uiState.studioState,
                canUndo = uiState.canUndo,
                canRedo = uiState.canRedo,
                onUndo = viewModel::undo,
                onRedo = viewModel::redo,
                onAddStroke = viewModel::addStroke,
                onAddShape = viewModel::addShape,
                onAddText = viewModel::addText,
                onAddSticker = viewModel::addSticker,
                onRemoveLastSticker = viewModel::removeLastSticker,
                onClearAnnotations = viewModel::clearStudioAnnotations,
                onStartBlankCanvas = viewModel::startBlankStudioCanvas,
                onSetFlagTemplate = viewModel::setFlagTemplate,
                onSetBackgroundColor = viewModel::setStudioBackgroundColor,
                onSetImportedImage = viewModel::setImportedImage,
                onSetCanvasSize = viewModel::setCanvasAspectSize,
                onUpdateDesign = { fn -> viewModel.updateDesign(recordUndo = true, transform = fn) },
                onUpdateChakra = viewModel::updateChakra,
                onUpdateLayers = viewModel::updateLayers,
                onSave = { viewModel.saveCurrentDesign() },
                onExport = { onOpenExport(ExportFormat.PNG_WHITE, null) }
            )
        }

        composable<MyDesignsRoute> {
            MyDesignsScreen(
                designs = allDesigns,
                onOpenInGenerator = { entity ->
                    if (viewModel.openSavedEntity(entity)) {
                        viewModel.selectGeneratorSection(GeneratorSection.RANGOLI)
                        navController.navigateToTopLevelTab(TopLevelDestination.GENERATE)
                    }
                },
                onOpenInStudio = { entity ->
                    if (viewModel.openSavedEntity(entity)) {
                        navController.navigateToTopLevelTab(TopLevelDestination.STUDIO)
                    }
                },
                onOpenGuide = { entity ->
                    if (viewModel.openSavedEntity(entity)) {
                        navController.navigate(ConstructionGuideRoute)
                    }
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onRename = viewModel::renameSavedDesign,
                onDuplicate = viewModel::duplicateSavedDesign,
                onDelete = viewModel::deleteSavedDesign,
                onExport = { entity ->
                    val decoded = DesignConfigJson.decodeDesign(entity.designConfigJson)
                    val st = DesignConfigJson.decodeStudioState(entity.studioStateJson)
                    if (decoded != null) {
                        viewModel.loadDesignConfig(decoded, entity.id, st)
                        val aiBmp = if (entity.isAiGenerated && !entity.previewImagePath.isNullOrBlank() && File(entity.previewImagePath).exists()) {
                            BitmapFactory.decodeFile(entity.previewImagePath)
                        } else null
                        onOpenExport(ExportFormat.PNG_WHITE, aiBmp)
                    }
                },
                onBatchExport = onBatchExport,
                onCreateFirstDesign = {
                    viewModel.generateCompletelyNewDesign()
                    navController.navigateToTopLevelTab(TopLevelDestination.GENERATE)
                }
            )
        }

        composable<SettingsRoute> {
            SettingsScreen(
                preferences = preferences,
                onThemeChange = viewModel::setThemeMode,
                onLanguageChange = viewModel::setLanguage,
                onCreatorNameChange = viewModel::setCreatorName,
                onDefaultCanvasSizeChange = viewModel::setDefaultCanvasSize,
                onDefaultComplexityChange = viewModel::setDefaultComplexity,
                onDefaultPaletteChange = viewModel::setDefaultPalette,
                onDefaultExportResChange = viewModel::setDefaultExportRes,
                onAutoSaveChange = viewModel::setAutoSave,
                onClearCache = viewModel::clearExportCache
            )
        }

        composable<ConstructionGuideRoute> {
            ConstructionGuideScreen(
                config = uiState.currentDesign,
                initialFeet = uiState.competitionFeet,
                onBack = { navController.popBackStack() },
                onExportOutlinePdf = {
                    onOpenExport(ExportFormat.PRINTABLE_OUTLINE_PDF, null)
                }
            )
        }
    }
}
