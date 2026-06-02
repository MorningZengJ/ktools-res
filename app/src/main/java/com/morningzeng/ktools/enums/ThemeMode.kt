package com.morningzeng.ktools.enums

import androidx.annotation.StringRes
import com.morningzeng.ktools.R

/**
 * 主题模式枚举
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
enum class ThemeMode(
    @StringRes val labelResId: Int
) {
    /**
     * 跟随系统
     */
    SYSTEM(R.string.theme_mode_system),

    /**
     * 浅色模式
     */
    LIGHT(R.string.theme_mode_light),

    /**
     * 深色模式
     */
    DARK(R.string.theme_mode_dark)
}
