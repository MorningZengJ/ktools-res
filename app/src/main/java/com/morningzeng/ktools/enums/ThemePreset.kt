package com.morningzeng.ktools.enums

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.morningzeng.ktools.R

/**
 * 主题色预设枚举
 *
 * 每个预设定义 primary、secondary、tertiary 色值，以及浅色/深色主题的中性色板。
 * 中性色板直接内置于枚举中，消除 Theme.kt 中的重复 when 分支。
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
enum class ThemePreset(
    @StringRes val labelResId: Int,
    val primaryLight: Color,
    val secondaryLight: Color,
    val tertiaryLight: Color,
    val primaryDark: Color,
    val secondaryDark: Color,
    val tertiaryDark: Color,
    // 浅色主题中性色
    val lightBackground: Color,
    val lightOnBackground: Color,
    val lightSurfaceVariant: Color,
    val lightOnSurfaceVariant: Color,
    val lightOutline: Color,
    val lightOutlineVariant: Color,
    // 深色主题中性色
    val darkBackground: Color,
    val darkOnBackground: Color,
    val darkSurfaceVariant: Color,
    val darkOnSurfaceVariant: Color,
    val darkOutline: Color,
    val darkOutlineVariant: Color
) {
    /** 温暖大地 — 赤陶色系 */
    TERRACOTTA(
        labelResId = R.string.theme_preset_terracotta,
        primaryLight = Color(0xFFC4704B),
        secondaryLight = Color(0xFFD4A5A5),
        tertiaryLight = Color(0xFF8FA686),
        primaryDark = Color(0xFFE8956E),
        secondaryDark = Color(0xFFE8C4C4),
        tertiaryDark = Color(0xFFA8C4A0),
        // 浅色
        lightBackground = Color(0xFFF8F5F0),
        lightOnBackground = Color(0xFF2C2825),
        lightSurfaceVariant = Color(0xFFF0EBE3),
        lightOnSurfaceVariant = Color(0xFF6B5B4E),
        lightOutline = Color(0xFF9C9588),
        lightOutlineVariant = Color(0xFFE6DFD5),
        // 深色
        darkBackground = Color(0xFF1A1816),
        darkOnBackground = Color(0xFFE8E0D8),
        darkSurfaceVariant = Color(0xFF2A2520),
        darkOnSurfaceVariant = Color(0xFFB8B0A8),
        darkOutline = Color(0xFF9C9588),
        darkOutlineVariant = Color(0xFF353030)
    ),

    /** 深海蓝 — 宁静海洋 */
    OCEAN(
        labelResId = R.string.theme_preset_ocean,
        primaryLight = Color(0xFF4A7FB5),
        secondaryLight = Color(0xFF7EB5D6),
        tertiaryLight = Color(0xFF5CA89E),
        primaryDark = Color(0xFF6BA3D6),
        secondaryDark = Color(0xFF9ECDE8),
        tertiaryDark = Color(0xFF78C4B8),
        // 浅色
        lightBackground = Color(0xFFF2F5F8),
        lightOnBackground = Color(0xFF1E2A36),
        lightSurfaceVariant = Color(0xFFE8EDF2),
        lightOnSurfaceVariant = Color(0xFF4A5A6A),
        lightOutline = Color(0xFF8899AA),
        lightOutlineVariant = Color(0xFFD8DFE8),
        // 深色
        darkBackground = Color(0xFF121E28),
        darkOnBackground = Color(0xFFD8E2EC),
        darkSurfaceVariant = Color(0xFF1E2A36),
        darkOnSurfaceVariant = Color(0xFFA8B8C8),
        darkOutline = Color(0xFF8899AA),
        darkOutlineVariant = Color(0xFF283642)
    ),

    /** 森林绿 — 自然生机 */
    FOREST(
        labelResId = R.string.theme_preset_forest,
        primaryLight = Color(0xFF5E8C6A),
        secondaryLight = Color(0xFF9BB893),
        tertiaryLight = Color(0xFFB8956A),
        primaryDark = Color(0xFF7AAE86),
        secondaryDark = Color(0xFFB5D0AE),
        tertiaryDark = Color(0xFFD0AD82),
        // 浅色
        lightBackground = Color(0xFFF5F8F4),
        lightOnBackground = Color(0xFF222A20),
        lightSurfaceVariant = Color(0xFFEAF0E8),
        lightOnSurfaceVariant = Color(0xFF4A5A42),
        lightOutline = Color(0xFF8A9880),
        lightOutlineVariant = Color(0xFFDAE4D6),
        // 深色
        darkBackground = Color(0xFF161E14),
        darkOnBackground = Color(0xFFE0E8DA),
        darkSurfaceVariant = Color(0xFF222A20),
        darkOnSurfaceVariant = Color(0xFFB0BEA6),
        darkOutline = Color(0xFF8A9880),
        darkOutlineVariant = Color(0xFF2E3828)
    ),

    /** 薰衣草紫 — 梦幻柔和 */
    LAVENDER(
        labelResId = R.string.theme_preset_lavender,
        primaryLight = Color(0xFF8B7EC8),
        secondaryLight = Color(0xFFB8A8D8),
        tertiaryLight = Color(0xFFC89B7E),
        primaryDark = Color(0xFFA694E0),
        secondaryDark = Color(0xFFCEBEE8),
        tertiaryDark = Color(0xFFE0B494),
        // 浅色
        lightBackground = Color(0xFFF5F3F8),
        lightOnBackground = Color(0xFF24202E),
        lightSurfaceVariant = Color(0xFFEDEAF4),
        lightOnSurfaceVariant = Color(0xFF5A526A),
        lightOutline = Color(0xFF9690A8),
        lightOutlineVariant = Color(0xFFDFDAE8),
        // 深色
        darkBackground = Color(0xFF18141E),
        darkOnBackground = Color(0xFFE4E0EC),
        darkSurfaceVariant = Color(0xFF24202E),
        darkOnSurfaceVariant = Color(0xFFB8B0CC),
        darkOutline = Color(0xFF9690A8),
        darkOutlineVariant = Color(0xFF302A3C)
    ),

    /** 日落橙红 — 暖意余晖 */
    SUNSET(
        labelResId = R.string.theme_preset_sunset,
        primaryLight = Color(0xFFD4726A),
        secondaryLight = Color(0xFFE8A89E),
        tertiaryLight = Color(0xFFD4A86A),
        primaryDark = Color(0xFFE88E86),
        secondaryDark = Color(0xFFF0C0B8),
        tertiaryDark = Color(0xFFE8BE86),
        // 浅色
        lightBackground = Color(0xFFF8F4F2),
        lightOnBackground = Color(0xFF2E2220),
        lightSurfaceVariant = Color(0xFFF2EAE6),
        lightOnSurfaceVariant = Color(0xFF6A5250),
        lightOutline = Color(0xFFAA9490),
        lightOutlineVariant = Color(0xFFE8DCD8),
        // 深色
        darkBackground = Color(0xFF1E1412),
        darkOnBackground = Color(0xFFECE2DE),
        darkSurfaceVariant = Color(0xFF2E2220),
        darkOnSurfaceVariant = Color(0xFFCCBAB6),
        darkOutline = Color(0xFFAA9490),
        darkOutlineVariant = Color(0xFF3A2E2C)
    ),

    /** 石板灰 — 冷静克制 */
    SLATE(
        labelResId = R.string.theme_preset_slate,
        primaryLight = Color(0xFF6B7B8D),
        secondaryLight = Color(0xFF96A3B0),
        tertiaryLight = Color(0xFF8D7B6B),
        primaryDark = Color(0xFF8A9AAE),
        secondaryDark = Color(0xFFB0BEC8),
        tertiaryDark = Color(0xFFAE9A8A),
        // 浅色
        lightBackground = Color(0xFFF4F5F6),
        lightOnBackground = Color(0xFF22262A),
        lightSurfaceVariant = Color(0xFFEAECF0),
        lightOnSurfaceVariant = Color(0xFF4A5058),
        lightOutline = Color(0xFF8A8E94),
        lightOutlineVariant = Color(0xFFDCDEE2),
        // 深色
        darkBackground = Color(0xFF141820),
        darkOnBackground = Color(0xFFE0E2E6),
        darkSurfaceVariant = Color(0xFF22262A),
        darkOnSurfaceVariant = Color(0xFFB0B4BA),
        darkOutline = Color(0xFF8A8E94),
        darkOutlineVariant = Color(0xFF2E3238)
    );

    companion object {
        /**
         * 根据名称获取预设，不存在时返回默认值
         */
        fun fromNameOrDefault(name: String?): ThemePreset =
            entries.find { it.name == name } ?: TERRACOTTA
    }
}
