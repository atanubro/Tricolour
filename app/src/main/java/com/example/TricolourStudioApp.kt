package com.example

import android.graphics.Bitmap
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.data.Design
import com.example.core.engine.StudioDrawingState
import com.example.core.export.ExportFormat
import com.example.core.i18n.LocalStudioStrings
import com.example.core.i18n.stringsForLanguage
import com.example.feature.studio.MainStudioUiEvent
import com.example.feature.studio.MainStudioViewModel
import com.example.navigation.AppNavHost
import com.example.navigation.ConstructionGuideRoute
import com.example.navigation.TopLevelDestination
import com.example.navigation.navigateToTopLevelTab
import com.example.ui.components.BatchExportBottomSheet
import com.example.ui.components.ExportBottomSheet
import com.example.ui.theme.TricolourStudioTheme

@Composable
fun TricolourStudioApp(
    viewModel: MainStudioViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val allDesigns by viewModel.allDesigns.collectAsStateWithLifecycle()
    val recentDesigns by viewModel.recentDesigns.collectAsStateWithLifecycle()
    val favoriteDesigns by viewModel.favoriteDesigns.collectAsStateWithLifecycle()

    var exportSheetState by remember { mutableStateOf<Triple<ExportFormat, Bitmap?, Boolean>?>(null) }
    var batchExportDesigns by remember { mutableStateOf<List<Design>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is MainStudioUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isFullScreenRoute = currentDestination?.hierarchy?.any {
        it.hasRoute<ConstructionGuideRoute>()
    } == true

    val localizedStrings = remember(prefs.language) { stringsForLanguage(prefs.language) }

    TricolourStudioTheme(themeMode = prefs.themeMode) {
        CompositionLocalProvider(LocalStudioStrings provides localizedStrings) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail && !isFullScreenRoute) {
                            NavigationBar(modifier = Modifier.testTag("bottom_navigation_bar")) {
                                TopLevelDestination.entries.forEach { destination ->
                                    val selected = currentDestination?.hierarchy?.any {
                                        it.hasRoute(destination.route::class)
                                    } == true
                                    val label = destination.labelProvider(localizedStrings)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navController.navigateToTopLevelTab(destination) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_tab_${destination.testTagId}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail && !isFullScreenRoute) {
                            NavigationRail(modifier = Modifier.testTag("navigation_rail")) {
                                TopLevelDestination.entries.forEach { destination ->
                                    val selected = currentDestination?.hierarchy?.any {
                                        it.hasRoute(destination.route::class)
                                    } == true
                                    val label = destination.labelProvider(localizedStrings)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navController.navigateToTopLevelTab(destination) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("nav_rail_${destination.testTagId}")
                                    )
                                }
                            }
                        }

                        AppNavHost(
                            navController = navController,
                            uiState = uiState,
                            preferences = prefs,
                            allDesigns = allDesigns,
                            recentDesigns = recentDesigns,
                            favoriteDesigns = favoriteDesigns,
                            viewModel = viewModel,
                            onOpenExport = { fmt, aiBmp -> exportSheetState = Triple(fmt, aiBmp, true) },
                            onBatchExport = { selected -> batchExportDesigns = selected },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                    }
                }
            }

            exportSheetState?.let { (initialFmt, aiBmp, visible) ->
                if (visible) {
                    ExportBottomSheet(
                        config = uiState.currentDesign,
                        studioState = if (aiBmp != null) StudioDrawingState() else uiState.studioState,
                        exportManager = viewModel.exportManager,
                        defaultResolution = prefs.defaultExportResolution,
                        defaultCreatorName = prefs.creatorName,
                        aiRasterBitmap = aiBmp,
                        initialFormat = initialFmt,
                        onDismiss = { exportSheetState = null },
                        onMessage = viewModel::postMessage
                    )
                }
            }

            batchExportDesigns?.let { selectedList ->
                if (selectedList.isNotEmpty()) {
                    BatchExportBottomSheet(
                        designs = selectedList,
                        exportManager = viewModel.exportManager,
                        defaultCreatorName = prefs.creatorName,
                        onDismiss = { batchExportDesigns = null },
                        onMessage = viewModel::postMessage
                    )
                }
            }
        }
    }
}
