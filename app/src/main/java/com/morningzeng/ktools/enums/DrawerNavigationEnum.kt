package com.morningzeng.ktools.enums

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Star
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.IconType
import com.morningzeng.ktools.ui.navigation.Route

/**
 * 抽屉导航枚举，仅承载 drawer UI 元数据（标题、图标、路由）
 *
 * @author Morning Zeng
 * @since 2025-02-26
 */
enum class DrawerNavigationEnum(
    val title: String,
    val icon: IconType,
    val route: String,
) {

    Holiday("Holiday", IconType.VI(Icons.Outlined.DateRange), Route.Holiday.pattern),
    TagManager("标签管理", IconType.VI(Icons.Outlined.Star), Route.TagManager.pattern),
    JustMySocks("Just My Socks", IconType.PI(R.drawable.outline_vpn_key_24), Route.JustMySocks.pattern),
    Sync("Sync", IconType.VI(Icons.Outlined.Refresh), Route.Sync.pattern),
    AppShare("应用分享", IconType.VI(Icons.AutoMirrored.Outlined.Send), Route.AppShare.pattern),
    Settings("Settings", IconType.VI(Icons.Outlined.Settings), Route.Settings.pattern),

    ;

}
