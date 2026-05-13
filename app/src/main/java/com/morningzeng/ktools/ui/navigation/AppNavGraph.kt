package com.morningzeng.ktools.ui.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.morningzeng.ktools.enums.DrawerNavigationEnum
import com.morningzeng.ktools.ui.view.HolidayEditorView
import com.morningzeng.ktools.ui.view.JustMySocksEditorView
import com.morningzeng.ktools.vm.MainViewModel

/**
 * @author Morning Zeng
 * @since 2025-02-26
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun AppNavGraph(
    modifier: Modifier,
    mainViewModel: MainViewModel
) {
    NavHost(
        navController = mainViewModel.navController(),
        startDestination = DrawerNavigationEnum.Holiday.route,
        modifier = modifier
    ) {
        DrawerNavigationEnum.entries.forEach { nav ->
            composable(nav.route) { nav.component(mainViewModel) }
        }

        composable(
            "holiday_editor?{holidayId}",
            arguments = listOf(navArgument("holidayId") {
                type = NavType.LongType
                defaultValue = -1
            })
        ) { entry ->
            val holidayId = entry.arguments?.getLong("holidayId")
            HolidayEditorView(mainViewModel, holidayId)
        }

        composable("just_my_socks_editor") {
            JustMySocksEditorView(mainViewModel)
        }
    }
}
