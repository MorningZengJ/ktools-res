package com.morningzeng.ktools.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.view.AppShareView
import com.morningzeng.ktools.ui.view.checkin.CheckinView
import com.morningzeng.ktools.ui.view.HolidayEditorView
import com.morningzeng.ktools.ui.view.HolidayView
import com.morningzeng.ktools.ui.view.holiday.HolidayDetailView
import com.morningzeng.ktools.ui.view.holiday.report.HolidayReportView
import com.morningzeng.ktools.ui.view.JustMySocksEditorView
import com.morningzeng.ktools.ui.view.JustMySocksView
import com.morningzeng.ktools.ui.view.SettingsView
import com.morningzeng.ktools.ui.view.SyncView
import com.morningzeng.ktools.ui.view.TagHolidayListView
import com.morningzeng.ktools.ui.view.ProfileView
import com.morningzeng.ktools.ui.view.TagManagerView
import com.morningzeng.ktools.ui.view.WatchlistView
import com.morningzeng.ktools.ui.view.crop.ImageCropView
import com.morningzeng.ktools.ui.view.watchlist.WatchlistAddView
import com.morningzeng.ktools.ui.view.watchlist.WatchlistDetailView
import com.morningzeng.ktools.ui.view.tmdb.TmdbLoginScreen
import com.morningzeng.ktools.utils.MoshiUtils
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.vm.SettingsViewModel

/**
 * 应用导航图
 *
 * @author Morning Zeng
 * @since 2025-02-26
 */
@Composable
fun AppNavGraph(
    modifier: Modifier,
    navController: NavHostController = LocalNavController.current,
    settingsViewModel: SettingsViewModel,
) {
    NavHost(
        navController = navController,
        startDestination = Route.Holiday.pattern,
        modifier = modifier,
        enterTransition = {
            fadeIn(tween(AnimationDurations.normal)) +
                    slideInHorizontally(tween(AnimationDurations.normal)) { it / 4 }
        },
        exitTransition = {
            fadeOut(tween(AnimationDurations.fast))
        },
        popEnterTransition = {
            fadeIn(tween(AnimationDurations.normal)) +
                    slideInHorizontally(tween(AnimationDurations.normal)) { -it / 4 }
        },
        popExitTransition = {
            fadeOut(tween(AnimationDurations.fast))
        }
    ) {
        // === Drawer 页面 ===
        composable(Route.Holiday.pattern) { HolidayView() }
        composable(Route.TagManager.pattern) { TagManagerView() }
        composable(Route.JustMySocks.pattern) { JustMySocksView() }
        composable(Route.Checkin.pattern) { CheckinView() }
        composable(Route.Sync.pattern) { SyncView() }
        composable(Route.AppShare.pattern) { AppShareView() }
        composable(Route.Settings.pattern) { SettingsView(settingsViewModel) }
        composable(Route.Watchlist.pattern) { WatchlistView() }

        // === 节假日子页面 ===
        composable(Route.HolidayReport.pattern) { HolidayReportView() }
        composable(
            Route.HolidayEditor.pattern,
            arguments = listOf(navArgument("holidayId") {
                type = NavType.LongType
                defaultValue = -1
            })
        ) { entry ->
            val holidayId = entry.arguments?.getLong("holidayId")
            HolidayEditorView(holidayId)
        }
        composable(
            Route.HolidayDetail.pattern,
            arguments = listOf(
                navArgument("holidayId") { type = NavType.LongType },
                navArgument("params") { type = NavType.StringType }
            )
        ) { entry ->
            val holidayId = entry.arguments?.getLong("holidayId") ?: return@composable
            val paramsJson = entry.arguments?.getString("params") ?: "{}"
            val virtualParams = if (paramsJson == "{}") {
                emptyMap()
            } else {
                val params = MoshiUtils.fromJson<Map<String, String>>(paramsJson)
                    ?: return@composable
                params
            }
            HolidayDetailView(
                holidayId = holidayId,
                virtualParams = virtualParams
            )
        }
        composable(
            Route.TagHolidayList.pattern,
            arguments = listOf(
                navArgument("tagId") { type = NavType.LongType },
                navArgument("tagName") { type = NavType.StringType }
            )
        ) { entry ->
            val tagId = entry.arguments?.getLong("tagId") ?: return@composable
            val tagName = entry.arguments?.getString("tagName") ?: return@composable
            TagHolidayListView(tagId, tagName)
        }

        // === JustMySocks 子页面 ===
        composable(Route.JustMySocksEditor.pattern) {
            JustMySocksEditorView()
        }

        // === 个人信息页面 ===
        composable(Route.Profile.pattern) {
            ProfileView()
        }

        // === 影视清单子页面 ===
        composable(Route.WatchlistAdd.pattern) { WatchlistAddView() }
        composable(
            Route.WatchlistDetail.pattern,
            arguments = listOf(
                navArgument("tmdbId") { type = NavType.IntType },
                navArgument("mediaType") { type = NavType.StringType }
            )
        ) { entry ->
            val tmdbId = entry.arguments?.getInt("tmdbId") ?: return@composable
            val mediaTypeStr = entry.arguments?.getString("mediaType") ?: return@composable
            val mediaType = enumValueOf<MediaType>(mediaTypeStr)
            WatchlistDetailView(tmdbId = tmdbId, mediaType = mediaType)
        }

        // === TMDB 登录页 ===
        composable(Route.TmdbLogin.pattern) {
            TmdbLoginScreen()
        }

        // === 裁切页面 ===
        composable(
            Route.ImageCrop.pattern,
            arguments = listOf(navArgument("sourceUri") {
                type = NavType.StringType
            })
        ) { entry ->
            val sourceUri = entry.arguments?.getString("sourceUri") ?: return@composable
            ImageCropView(sourceUri = android.net.Uri.parse(sourceUri))
        }
    }
}
