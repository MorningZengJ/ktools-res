package com.morningzeng.ktools.ui.navigation

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation.NavHostController

/**
 * 全局 NavController CompositionLocal
 *
 * 由 MainActivity 提供，避免在 ViewModel 中持有 NavHostController 导致内存泄漏。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
val LocalNavController = staticCompositionLocalOf<NavHostController> {
    error("No NavHostController provided")
}
