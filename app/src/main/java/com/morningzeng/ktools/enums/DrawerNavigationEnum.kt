package com.morningzeng.ktools.enums

import androidx.annotation.StringRes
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
    @StringRes val titleRes: Int,
    val icon: IconType,
    val route: String,
) {

    Holiday(R.string.nav_holiday, IconType.VI(Icons.Outlined.DateRange), Route.Holiday.pattern),
    TagManager(R.string.nav_tag_manager, IconType.VI(Icons.Outlined.Star), Route.TagManager.pattern),
    JustMySocks(R.string.nav_just_my_socks, IconType.PI(R.drawable.outline_vpn_key_24), Route.JustMySocks.pattern),
    Sync(R.string.nav_sync, IconType.VI(Icons.Outlined.Refresh), Route.Sync.pattern),
    AppShare(R.string.nav_app_share, IconType.VI(Icons.AutoMirrored.Outlined.Send), Route.AppShare.pattern),
    Settings(R.string.nav_settings, IconType.VI(Icons.Outlined.Settings), Route.Settings.pattern),

    ;

}
