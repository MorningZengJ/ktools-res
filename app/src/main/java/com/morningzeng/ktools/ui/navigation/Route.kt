package com.morningzeng.ktools.ui.navigation

import java.net.URLEncoder

/**
 * 统一路由定义，消除硬编码路由字符串
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
sealed class Route(val pattern: String) {
    // Drawer 页面
    data object Holiday : Route("holiday")
    data object TagManager : Route("tag_manager")
    data object JustMySocks : Route("just_my_socks")
    data object Sync : Route("sync")
    data object AppShare : Route("app_share")
    data object Settings : Route("settings")

    // 个人信息页面
    data object Profile : Route("profile")

    // 子页面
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
}
