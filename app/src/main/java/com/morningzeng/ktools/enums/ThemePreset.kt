package com.morningzeng.ktools.enums

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.morningzeng.ktools.R

/**
 * 主题色预设枚举
 *
 * 每个预设定义 primary、secondary、tertiary 色值，用于生成完整的 ColorScheme。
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
    val tertiaryDark: Color
) {
    /** 温暖大地 — 赤陶色系 */
    TERRACOTTA(
        labelResId = R.string.theme_preset_terracotta,
        primaryLight = Color(0xFFC4704B),
        secondaryLight = Color(0xFFD4A5A5),
        tertiaryLight = Color(0xFF8FA686),
        primaryDark = Color(0xFFE8956E),
        secondaryDark = Color(0xFFE8C4C4),
        tertiaryDark = Color(0xFFA8C4A0)
    ),

    /** 深海蓝 — 宁静海洋 */
    OCEAN(
        labelResId = R.string.theme_preset_ocean,
        primaryLight = Color(0xFF4A7FB5),
        secondaryLight = Color(0xFF7EB5D6),
        tertiaryLight = Color(0xFF5CA89E),
        primaryDark = Color(0xFF6BA3D6),
        secondaryDark = Color(0xFF9ECDE8),
        tertiaryDark = Color(0xFF78C4B8)
    ),

    /** 森林绿 — 自然生机 */
    FOREST(
        labelResId = R.string.theme_preset_forest,
        primaryLight = Color(0xFF5E8C6A),
        secondaryLight = Color(0xFF9BB893),
        tertiaryLight = Color(0xFFB8956A),
        primaryDark = Color(0xFF7AAE86),
        secondaryDark = Color(0xFFB5D0AE),
        tertiaryDark = Color(0xFFD0AD82)
    ),

    /** 薰衣草紫 — 梦幻柔和 */
    LAVENDER(
        labelResId = R.string.theme_preset_lavender,
        primaryLight = Color(0xFF8B7EC8),
        secondaryLight = Color(0xFFB8A8D8),
        tertiaryLight = Color(0xFFC89B7E),
        primaryDark = Color(0xFFA694E0),
        secondaryDark = Color(0xFFCEBEE8),
        tertiaryDark = Color(0xFFE0B494)
    ),

    /** 日落橙红 — 暖意余晖 */
    SUNSET(
        labelResId = R.string.theme_preset_sunset,
        primaryLight = Color(0xFFD4726A),
        secondaryLight = Color(0xFFE8A89E),
        tertiaryLight = Color(0xFFD4A86A),
        primaryDark = Color(0xFFE88E86),
        secondaryDark = Color(0xFFF0C0B8),
        tertiaryDark = Color(0xFFE8BE86)
    ),

    /** 石板灰 — 冷静克制 */
    SLATE(
        labelResId = R.string.theme_preset_slate,
        primaryLight = Color(0xFF6B7B8D),
        secondaryLight = Color(0xFF96A3B0),
        tertiaryLight = Color(0xFF8D7B6B),
        primaryDark = Color(0xFF8A9AAE),
        secondaryDark = Color(0xFFB0BEC8),
        tertiaryDark = Color(0xFFAE9A8A)
    );

    companion object {
        /**
         * 根据名称获取预设，不存在时返回默认值
         */
        fun fromNameOrDefault(name: String?): ThemePreset =
            entries.find { it.name == name } ?: TERRACOTTA
    }
}
