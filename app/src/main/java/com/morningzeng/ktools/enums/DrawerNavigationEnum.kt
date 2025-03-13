package com.morningzeng.ktools.enums

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.IconType
import com.morningzeng.ktools.ui.view.HolidayEditorView
import com.morningzeng.ktools.ui.view.HolidayView
import com.morningzeng.ktools.ui.view.JustMySocksEditorView
import com.morningzeng.ktools.ui.view.JustMySocksView
import com.morningzeng.ktools.ui.view.SettingsView
import com.morningzeng.ktools.vm.JustMySocksViewModel

/**
 * @author Morning Zeng
 * @since 2025-02-26
 */
enum class DrawerNavigationEnum(
    val title: String,
    val icon: IconType,
    val route: String,
    val component: @Composable (navController: NavHostController) -> Unit
) {

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    Holiday("Holiday", IconType.VI(Icons.Outlined.DateRange), "holiday", { HolidayView(it) }) {
        override fun childrenNav(builder: NavGraphBuilder, navController: NavHostController) {
            builder.composable(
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
    JustMySocks(
        "Just My Socks",
        IconType.PI(R.drawable.outline_vpn_key_24),
        "just_my_socks",
        {
            val entry = it.getBackStackEntry(JustMySocks.route)
            val viewModel: JustMySocksViewModel = hiltViewModel(entry)
            JustMySocksView(it, viewModel)
        }) {
        override fun childrenNav(builder: NavGraphBuilder, navController: NavHostController) {
            builder.composable("just_my_socks_editor") {
                val viewModel: JustMySocksViewModel = hiltViewModel(it)
                JustMySocksEditorView(navController, viewModel)
            }
        }
    },
    Settings("Settings", IconType.VI(Icons.Outlined.Settings), "settings", { SettingsView() }) {
        override fun childrenNav(builder: NavGraphBuilder, navController: NavHostController) {
        }
    },

    ;

    abstract fun childrenNav(builder: NavGraphBuilder, navController: NavHostController)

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