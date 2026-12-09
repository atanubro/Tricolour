package com.example.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.FilterVintage
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.i18n.StudioStrings
import kotlinx.serialization.Serializable

/**
 * Type-safe Jetpack Compose Navigation destinations.
 */
@Serializable
data object HomeRoute

@Serializable
data object GenerateRoute

@Serializable
data object StudioRoute

@Serializable
data object MyDesignsRoute

@Serializable
data object SettingsRoute

@Serializable
data object ConstructionGuideRoute

/**
 * Primary bottom navigation / navigation rail tabs.
 */
enum class TopLevelDestination(
    val route: Any,
    val testTagId: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val labelProvider: (StudioStrings) -> String
) {
    HOME(
        route = HomeRoute,
        testTagId = "home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        labelProvider = { it.navHome }
    ),
    GENERATE(
        route = GenerateRoute,
        testTagId = "generate",
        selectedIcon = Icons.Filled.FilterVintage,
        unselectedIcon = Icons.Outlined.FilterVintage,
        labelProvider = { it.navGenerate }
    ),
    STUDIO(
        route = StudioRoute,
        testTagId = "studio",
        selectedIcon = Icons.Filled.Brush,
        unselectedIcon = Icons.Outlined.Brush,
        labelProvider = { it.navStudio }
    ),
    MY_DESIGNS(
        route = MyDesignsRoute,
        testTagId = "my_designs",
        selectedIcon = Icons.Filled.CollectionsBookmark,
        unselectedIcon = Icons.Outlined.CollectionsBookmark,
        labelProvider = { it.navMyDesigns }
    ),
    SETTINGS(
        route = SettingsRoute,
        testTagId = "settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        labelProvider = { it.navSettings }
    )
}
