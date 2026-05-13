package com.morningzeng.ktools.enums

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.IconType
import com.morningzeng.ktools.ui.view.HolidayView
import com.morningzeng.ktools.ui.view.JustMySocksView
import com.morningzeng.ktools.ui.view.SettingsView
import com.morningzeng.ktools.vm.MainViewModel

/**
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
    JustMySocks(
        "Just My Socks",
        IconType.PI(R.drawable.outline_vpn_key_24),
        "just_my_socks",
        { JustMySocksView(it) }
    ),
    Settings("Settings", IconType.VI(Icons.Outlined.Settings), "settings", { SettingsView(it) }),

    ;

}