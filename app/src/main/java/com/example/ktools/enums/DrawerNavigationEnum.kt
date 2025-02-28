package com.example.ktools.enums

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ktools.ui.view.HolidayView
import com.example.ktools.ui.view.SettingsView

/**
 * @author Morning Zeng
 * @since 2025-02-26
 */
enum class DrawerNavigationEnum(
    val title: String,
    val icon: ImageVector,
    val route: String,
    val component: @Composable () -> Unit
) {

    Holiday("Holiday", Icons.Outlined.DateRange, "holiday", { HolidayView() }),
    Settings("Settings", Icons.Outlined.Settings, "settings", { SettingsView() }),

    ;


}