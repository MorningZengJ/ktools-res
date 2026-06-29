package com.morningzeng.ktools.enums

import com.morningzeng.ktools.ui.navigation.Route

/**
 * 抽屉导航枚举，委托 [Route] 获取 UI 元数据。
 *
 * 仅用于需要枚举遍历抽屉项的场景（如 Drawer 组件），
 * 其他场景应直接使用 [Route] 及其 [Route.drawerRoutes] 列表。
 *
 * @author Morning Zeng
 * @since 2025-02-26
 */
enum class DrawerNavigationEnum(val routeObj: Route) {

    Holiday(Route.Holiday),
    TagManager(Route.TagManager),
    Checkin(Route.Checkin),
    JustMySocks(Route.JustMySocks),
    Sync(Route.Sync),
    AppShare(Route.AppShare),
    Settings(Route.Settings),

    ;

    /** @see Route.titleRes */
    val titleRes: Int get() = routeObj.titleRes

    /** @see Route.icon */
    val icon get() = routeObj.icon

    /** 路由模式字符串，兼容旧代码 */
    val route: String get() = routeObj.pattern
}
