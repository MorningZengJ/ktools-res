package com.morningzeng.ktools.enums

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Star
import androidx.compose.runtime.Composable
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.IconType
import com.morningzeng.ktools.ui.view.HolidayView
import com.morningzeng.ktools.ui.view.JustMySocksView
import com.morningzeng.ktools.ui.view.SettingsView
import com.morningzeng.ktools.ui.view.SyncView
import com.morningzeng.ktools.ui.view.TagManagerView
import com.morningzeng.ktools.vm.MainViewModel

/**
 * 抽屉导航枚举
 *
 * @author Morning Zeng
 * @since 2025-02-26
 */
enum class DrawerNavigationEnum(
    val title: String,
    val icon: IconType,
    val route: String,
    val component: @Composable (
        mainViewModel: MainViewModel
    ) -> Unit
) {

    Holiday("Holiday", IconType.VI(Icons.Outlined.DateRange), "holiday", { HolidayView(it) }),
    TagManager("标签管理", IconType.VI(Icons.Outlined.Star), "tag_manager", { TagManagerView(it) }),
    JustMySocks(
        "Just My Socks",
        IconType.PI(R.drawable.outline_vpn_key_24),
        "just_my_socks",
        { JustMySocksView(it) }
    ),
    Sync("Sync", IconType.VI(Icons.Outlined.Refresh), "sync", { SyncView(it) }),
    Settings("Settings", IconType.VI(Icons.Outlined.Settings), "settings", { SettingsView(it) }),

    ;

}
