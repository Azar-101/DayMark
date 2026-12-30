package com.daymark.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Today
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The 4 top-level DayMark bottom navigation destinations.
 */
enum class DayMarkTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY(
        route = "today",
        label = "Today",
        selectedIcon = Icons.Rounded.Today,
        unselectedIcon = Icons.Outlined.Today
    ),
    TEMPLATES(
        route = "templates",
        label = "Templates",
        selectedIcon = Icons.Rounded.Layers,
        unselectedIcon = Icons.Outlined.Layers
    ),
    GOALS(
        route = "goals",
        label = "Goals",
        selectedIcon = Icons.Rounded.Flag,
        unselectedIcon = Icons.Outlined.Flag
    ),
    MARKS(
        route = "marks",
        label = "Marks",
        selectedIcon = Icons.Rounded.Assessment,
        unselectedIcon = Icons.Outlined.Assessment
    )
}
