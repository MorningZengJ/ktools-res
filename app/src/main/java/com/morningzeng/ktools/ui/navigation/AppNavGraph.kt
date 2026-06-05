package com.morningzeng.ktools.ui.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.morningzeng.ktools.enums.DrawerNavigationEnum
import com.morningzeng.ktools.ui.view.HolidayEditorView
import com.morningzeng.ktools.ui.view.JustMySocksEditorView
import com.morningzeng.ktools.ui.view.SettingsView
import com.morningzeng.ktools.ui.view.TagHolidayListView
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.SettingsViewModel

/**
 * @author Morning Zeng
 * @since 2025-02-26
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun AppNavGraph(
    modifier: Modifier,
    navController: NavHostController = LocalNavController.current,
    mainViewModel: MainViewModel,
    settingsViewModel: SettingsViewModel
) {
    NavHost(
        navController = navController,
        startDestination = DrawerNavigationEnum.Holiday.route,
        modifier = modifier
    ) {
        // 节假日页面
        composable(DrawerNavigationEnum.Holiday.route) {
            DrawerNavigationEnum.Holiday.component(mainViewModel)
        }

        // 标签管理页面
        composable(DrawerNavigationEnum.TagManager.route) {
            DrawerNavigationEnum.TagManager.component(mainViewModel)
        }

        // JustMySocks 页面
        composable(DrawerNavigationEnum.JustMySocks.route) {
            DrawerNavigationEnum.JustMySocks.component(mainViewModel)
        }

        // 同步页面
        composable(DrawerNavigationEnum.Sync.route) {
            DrawerNavigationEnum.Sync.component(mainViewModel)
        }

        // 设置页面 - 使用共享的 settingsViewModel
        composable(DrawerNavigationEnum.Settings.route) {
            SettingsView(mainViewModel, settingsViewModel)
        }

        // 节假日编辑页面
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

        // JustMySocks 编辑页面
        composable("just_my_socks_editor") {
            JustMySocksEditorView(mainViewModel)
        }

        // 标签关联节假日列表页面
        composable(
            "tag_holiday_list/{tagId}/{tagName}",
            arguments = listOf(
                navArgument("tagId") { type = NavType.LongType },
                navArgument("tagName") { type = NavType.StringType }
            )
        ) { entry ->
            val tagId = entry.arguments?.getLong("tagId") ?: return@composable
            val tagName = entry.arguments?.getString("tagName") ?: return@composable
            TagHolidayListView(mainViewModel, tagId, tagName)
        }
    }
}
