package com.morningzeng.ktools.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.model.seal.IconType
import com.morningzeng.ktools.utils.MoshiUtils
import java.net.URLEncoder

/**
 * 统一路由定义，集中管理路由模式与 UI 元数据（标题、图标、导航位置）。
 *
 * 新增页面只需在此处添加一个 [Route] 子类，即可自动出现在底部导航栏或抽屉中。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
sealed class Route(
    val pattern: String,
    @StringRes val titleRes: Int = 0,
    val icon: IconType? = null,
    val showInBottomBar: Boolean = false,
    val showInDrawer: Boolean = false,
    /** 全屏模式：隐藏 TopBar 和 BottomBar，适用于裁切、图片查看等沉浸式页面 */
    val fullscreen: Boolean = false,
) {
    // ==================== 主页面 ====================

    data object Holiday : Route(
        pattern = "holiday",
        titleRes = R.string.nav_holiday,
        icon = IconType.VI(Icons.Outlined.DateRange),
        showInBottomBar = true,
        showInDrawer = true,
    )

    data object TagManager : Route(
        pattern = "tag_manager",
        titleRes = R.string.nav_tag_manager,
        icon = IconType.VI(Icons.Outlined.Star),
        showInDrawer = true,
    )

    data object JustMySocks : Route(
        pattern = "just_my_socks",
        titleRes = R.string.nav_just_my_socks,
        icon = IconType.PI(R.drawable.outline_vpn_key_24),
        showInBottomBar = true,
        showInDrawer = true,
    )

    data object Sync : Route(
        pattern = "sync",
        titleRes = R.string.nav_sync,
        icon = IconType.VI(Icons.Outlined.Refresh),
        showInDrawer = true,
    )

    data object AppShare : Route(
        pattern = "app_share",
        titleRes = R.string.nav_app_share,
        icon = IconType.VI(Icons.AutoMirrored.Outlined.Send),
        showInBottomBar = true,
        showInDrawer = true,
    )

    data object Checkin : Route(
        pattern = "checkin",
        titleRes = R.string.nav_checkin,
        icon = IconType.VI(Icons.Outlined.Edit),
        showInBottomBar = true,
        showInDrawer = true,
    )

    data object Settings : Route(
        pattern = "settings",
        titleRes = R.string.nav_settings,
        icon = IconType.VI(Icons.Outlined.Settings),
        showInDrawer = true,
    )

    // ==================== 个人信息页面 ====================

    data object Profile : Route("profile")

    // ==================== 子页面 ====================

    data object HolidayEditor : Route("holiday_editor?holidayId={holidayId}") {
        fun createRoute(holidayId: Long = -1L) = "holiday_editor?holidayId=$holidayId"
    }

    data object JustMySocksEditor : Route("just_my_socks_editor") {
        fun createRoute() = pattern
    }

    data object TagHolidayList : Route("tag_holiday_list/{tagId}/{tagName}") {
        fun createRoute(tagId: Long, tagName: String) =
            "tag_holiday_list/$tagId/${URLEncoder.encode(tagName, "UTF-8")}"
    }

    data object HolidayReport : Route("holiday_report") {
        fun createRoute() = pattern
    }

    data object HolidayDetail : Route("holiday_detail/{holidayId}?params={params}") {
        fun createRoute(holidayId: Long) = "holiday_detail/$holidayId?params=${URLEncoder.encode("{}", "UTF-8")}"
        fun createVirtualRoute(
            holidayId: Long,
            title: String,
            calendarTypeOrdinal: Int,
            month: Int,
            day: Int,
            repeatTypeOrdinal: Int,
            repeatInterval: Int? = null,
            dayOfWeekOrdinal: Int? = null,
        ): String {
            val params = buildMap {
                put("title", title)
                put("calendarType", calendarTypeOrdinal.toString())
                put("month", month.toString())
                put("day", day.toString())
                put("repeatType", repeatTypeOrdinal.toString())
                repeatInterval?.let { put("repeatInterval", it.toString()) }
                dayOfWeekOrdinal?.let { put("dayOfWeek", it.toString()) }
            }
            val json = MoshiUtils.toJson(params)
            val encoded = URLEncoder.encode(json, "UTF-8")
            return "holiday_detail/$holidayId?params=$encoded"
        }
    }

    data object Watchlist : Route(
        pattern = "watchlist",
        titleRes = R.string.nav_watchlist,
        icon = IconType.VI(Icons.Outlined.Movie),
        showInBottomBar = true,
        showInDrawer = true,
    )

    data object WatchlistDetail : Route("watchlist_detail/{tmdbId}/{mediaType}") {
        fun createRoute(tmdbId: Int, mediaType: MediaType) =
            "watchlist_detail/$tmdbId/${mediaType.name}"
    }

    data object WatchlistAdd : Route(
        pattern = "watchlist_add",
        fullscreen = true,
    )

    // ==================== TMDB 登录 ====================

    data object TmdbLogin : Route(
        pattern = "tmdb_login",
        titleRes = R.string.tmdb_login_title,
        fullscreen = true,
    ) {
        const val LOGIN_RESULT_KEY = "tmdb_login_success"
    }

    // ==================== 裁切页面 ====================

    data object ImageCrop : Route(
        pattern = "image_crop?sourceUri={sourceUri}",
        fullscreen = true,
    ) {
        fun createRoute(sourceUri: String) =
            "image_crop?sourceUri=${URLEncoder.encode(sourceUri, "UTF-8")}"
    }

    companion object {
        /** 所有出现在底部导航栏的路由 */
        val bottomBarRoutes: List<Route>
            get() = listOf(Holiday, AppShare, Watchlist, Checkin, JustMySocks)

        /** 所有出现在抽屉导航中的路由 */
        val drawerRoutes: List<Route>
            get() = listOf(Holiday, TagManager, Checkin, JustMySocks, Sync, AppShare, Settings, Watchlist)

        /**
         * 根据当前路由字符串查找匹配的 [Route] 对象。
         *
         * 使用 pattern 前缀匹配，支持带参数的路由（如 `image_crop?sourceUri=...`）。
         */
        fun findRoute(route: String?): Route? {
            if (route == null) return null
            return Route::class.sealedSubclasses
                .mapNotNull { it.objectInstance }
                .firstOrNull { candidate ->
                    val prefix = candidate.pattern
                        .substringBefore("{")
                        .substringBefore("?")
                    route.startsWith(prefix)
                }
        }
    }
}
