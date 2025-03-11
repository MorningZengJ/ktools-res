package com.morningzeng.ktools.enums

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.morningzeng.ktools.ui.view.HolidayEditorView
import com.morningzeng.ktools.ui.view.HolidayView
import com.morningzeng.ktools.ui.view.SettingsView

/**
 * @author Morning Zeng
 * @since 2025-02-26
 */
enum class DrawerNavigationEnum(
    val title: String,
    val icon: ImageVector,
    val route: String,
    val component: @Composable (navController: NavHostController) -> Unit
) {

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    Holiday("Holiday", Icons.Outlined.DateRange, "holiday", { navController ->
        HolidayView(navController)
    }) {
        override fun childrenNav(
            navGraphBuilder: NavGraphBuilder,
            navController: NavHostController
        ) {
            navGraphBuilder.composable(
                "holiday_editor?{holidayId}",
                arguments = listOf(navArgument("holidayId") {
                    type = NavType.LongType
                    defaultValue = -1
                })
            ) { entry ->
                val holidayId = entry.arguments?.getLong("holidayId")
                HolidayEditorView(navController, holidayId)
            }
        }
    },
    Settings("Settings", Icons.Outlined.Settings, "settings", { SettingsView() }) {
        override fun childrenNav(
            navGraphBuilder: NavGraphBuilder,
            navController: NavHostController
        ) {
        }
    },

    ;

    abstract fun childrenNav(navGraphBuilder: NavGraphBuilder, navController: NavHostController)

    companion object {
        @RequiresApi(Build.VERSION_CODES.TIRAMISU)
        @Composable
        fun NavHostWithHolidayNav(modifier: Modifier, navController: NavHostController) {
            NavHost(
                navController = navController,
                startDestination = Holiday.route,
                modifier = modifier
            ) {
                DrawerNavigationEnum.entries.forEach { nav ->
                    composable(nav.route) { nav.component(navController) }
                    nav.childrenNav(this, navController)
                }
            }
        }
    }

}