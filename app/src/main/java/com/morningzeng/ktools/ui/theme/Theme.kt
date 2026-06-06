package com.morningzeng.ktools.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.morningzeng.ktools.enums.ThemeMode
import com.morningzeng.ktools.enums.ThemePreset

/**
 * 毛玻璃效果开关 CompositionLocal
 */
val LocalGlassEffect = staticCompositionLocalOf { true }

// ==================== 默认 Terracotta 色板 ====================

internal val LightColorScheme = lightColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    primaryContainer = Terracotta.copy(alpha = 0.12f),
    onPrimaryContainer = Terracotta,
    secondary = DustyRose,
    onSecondary = Color.White,
    secondaryContainer = DustyRose.copy(alpha = 0.12f),
    onSecondaryContainer = DustyRose,
    tertiary = SageGreen,
    onTertiary = Color.White,
    tertiaryContainer = SageGreen.copy(alpha = 0.12f),
    onTertiaryContainer = SageGreen,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = WarmWhite,
    onBackground = DeepCharcoal,
    surface = WarmWhite,
    onSurface = DeepCharcoal,
    surfaceVariant = SoftCream,
    onSurfaceVariant = RichBrown,
    outline = WarmGray,
    outlineVariant = MutedSand,
    inverseSurface = DeepCharcoal,
    inverseOnSurface = WarmWhite,
    inversePrimary = LightTerracotta
)

internal val DarkColorScheme = darkColorScheme(
    primary = LightTerracotta,
    onPrimary = Color.White,
    primaryContainer = LightTerracotta.copy(alpha = 0.15f),
    onPrimaryContainer = LightTerracotta,
    secondary = PaleRose,
    onSecondary = Color.White,
    secondaryContainer = PaleRose.copy(alpha = 0.15f),
    onSecondaryContainer = PaleRose,
    tertiary = LightSage,
    onTertiary = Color.White,
    tertiaryContainer = LightSage.copy(alpha = 0.15f),
    onTertiaryContainer = LightSage,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = DeepNight,
    onBackground = SoftWhite,
    surface = DeepNight,
    onSurface = SoftWhite,
    surfaceVariant = DarkBrown,
    onSurfaceVariant = MutedWhite,
    outline = WarmGray,
    outlineVariant = WarmBlack,
    inverseSurface = SoftWhite,
    inverseOnSurface = DeepNight,
    inversePrimary = Terracotta
)

// ==================== 色板生成 ====================

/**
 * 基于预设生成浅色 ColorScheme
 */
internal fun buildLightScheme(preset: ThemePreset) = when (preset) {
    ThemePreset.TERRACOTTA -> LightColorScheme
    ThemePreset.OCEAN -> lightColorScheme(
        primary = preset.primaryLight,
        onPrimary = Color.White,
        primaryContainer = preset.primaryLight.copy(alpha = 0.12f),
        onPrimaryContainer = preset.primaryLight,
        secondary = preset.secondaryLight,
        onSecondary = Color.White,
        secondaryContainer = preset.secondaryLight.copy(alpha = 0.12f),
        onSecondaryContainer = preset.secondaryLight,
        tertiary = preset.tertiaryLight,
        onTertiary = Color.White,
        tertiaryContainer = preset.tertiaryLight.copy(alpha = 0.12f),
        onTertiaryContainer = preset.tertiaryLight,
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = OceanWhite,
        onBackground = OceanCharcoal,
        surface = OceanWhite,
        onSurface = OceanCharcoal,
        surfaceVariant = OceanCream,
        onSurfaceVariant = OceanBrown,
        outline = OceanGray,
        outlineVariant = OceanSand,
        inverseSurface = OceanCharcoal,
        inverseOnSurface = OceanWhite,
        inversePrimary = preset.primaryDark
    )
    ThemePreset.FOREST -> lightColorScheme(
        primary = preset.primaryLight,
        onPrimary = Color.White,
        primaryContainer = preset.primaryLight.copy(alpha = 0.12f),
        onPrimaryContainer = preset.primaryLight,
        secondary = preset.secondaryLight,
        onSecondary = Color.White,
        secondaryContainer = preset.secondaryLight.copy(alpha = 0.12f),
        onSecondaryContainer = preset.secondaryLight,
        tertiary = preset.tertiaryLight,
        onTertiary = Color.White,
        tertiaryContainer = preset.tertiaryLight.copy(alpha = 0.12f),
        onTertiaryContainer = preset.tertiaryLight,
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = ForestWhite,
        onBackground = ForestCharcoal,
        surface = ForestWhite,
        onSurface = ForestCharcoal,
        surfaceVariant = ForestCream,
        onSurfaceVariant = ForestBrown,
        outline = ForestGray,
        outlineVariant = ForestSand,
        inverseSurface = ForestCharcoal,
        inverseOnSurface = ForestWhite,
        inversePrimary = preset.primaryDark
    )
    ThemePreset.LAVENDER -> lightColorScheme(
        primary = preset.primaryLight,
        onPrimary = Color.White,
        primaryContainer = preset.primaryLight.copy(alpha = 0.12f),
        onPrimaryContainer = preset.primaryLight,
        secondary = preset.secondaryLight,
        onSecondary = Color.White,
        secondaryContainer = preset.secondaryLight.copy(alpha = 0.12f),
        onSecondaryContainer = preset.secondaryLight,
        tertiary = preset.tertiaryLight,
        onTertiary = Color.White,
        tertiaryContainer = preset.tertiaryLight.copy(alpha = 0.12f),
        onTertiaryContainer = preset.tertiaryLight,
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = LavenderWhite,
        onBackground = LavenderCharcoal,
        surface = LavenderWhite,
        onSurface = LavenderCharcoal,
        surfaceVariant = LavenderCream,
        onSurfaceVariant = LavenderBrown,
        outline = LavenderGray,
        outlineVariant = LavenderSand,
        inverseSurface = LavenderCharcoal,
        inverseOnSurface = LavenderWhite,
        inversePrimary = preset.primaryDark
    )
    ThemePreset.SUNSET -> lightColorScheme(
        primary = preset.primaryLight,
        onPrimary = Color.White,
        primaryContainer = preset.primaryLight.copy(alpha = 0.12f),
        onPrimaryContainer = preset.primaryLight,
        secondary = preset.secondaryLight,
        onSecondary = Color.White,
        secondaryContainer = preset.secondaryLight.copy(alpha = 0.12f),
        onSecondaryContainer = preset.secondaryLight,
        tertiary = preset.tertiaryLight,
        onTertiary = Color.White,
        tertiaryContainer = preset.tertiaryLight.copy(alpha = 0.12f),
        onTertiaryContainer = preset.tertiaryLight,
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = SunsetWhite,
        onBackground = SunsetCharcoal,
        surface = SunsetWhite,
        onSurface = SunsetCharcoal,
        surfaceVariant = SunsetCream,
        onSurfaceVariant = SunsetBrown,
        outline = SunsetGray,
        outlineVariant = SunsetSand,
        inverseSurface = SunsetCharcoal,
        inverseOnSurface = SunsetWhite,
        inversePrimary = preset.primaryDark
    )
    ThemePreset.SLATE -> lightColorScheme(
        primary = preset.primaryLight,
        onPrimary = Color.White,
        primaryContainer = preset.primaryLight.copy(alpha = 0.12f),
        onPrimaryContainer = preset.primaryLight,
        secondary = preset.secondaryLight,
        onSecondary = Color.White,
        secondaryContainer = preset.secondaryLight.copy(alpha = 0.12f),
        onSecondaryContainer = preset.secondaryLight,
        tertiary = preset.tertiaryLight,
        onTertiary = Color.White,
        tertiaryContainer = preset.tertiaryLight.copy(alpha = 0.12f),
        onTertiaryContainer = preset.tertiaryLight,
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = SlateWhite,
        onBackground = SlateCharcoal,
        surface = SlateWhite,
        onSurface = SlateCharcoal,
        surfaceVariant = SlateCream,
        onSurfaceVariant = SlateBrown,
        outline = SlateGray,
        outlineVariant = SlateSand,
        inverseSurface = SlateCharcoal,
        inverseOnSurface = SlateWhite,
        inversePrimary = preset.primaryDark
    )
}

/**
 * 基于预设生成深色 ColorScheme
 */
internal fun buildDarkScheme(preset: ThemePreset) = when (preset) {
    ThemePreset.TERRACOTTA -> DarkColorScheme
    ThemePreset.OCEAN -> darkColorScheme(
        primary = preset.primaryDark,
        onPrimary = Color.White,
        primaryContainer = preset.primaryDark.copy(alpha = 0.15f),
        onPrimaryContainer = preset.primaryDark,
        secondary = preset.secondaryDark,
        onSecondary = Color.White,
        secondaryContainer = preset.secondaryDark.copy(alpha = 0.15f),
        onSecondaryContainer = preset.secondaryDark,
        tertiary = preset.tertiaryDark,
        onTertiary = Color.White,
        tertiaryContainer = preset.tertiaryDark.copy(alpha = 0.15f),
        onTertiaryContainer = preset.tertiaryDark,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = DeepOcean,
        onBackground = OceanSoftWhite,
        surface = DeepOcean,
        onSurface = OceanSoftWhite,
        surfaceVariant = DarkOcean,
        onSurfaceVariant = OceanMutedWhite,
        outline = OceanGray,
        outlineVariant = OceanBlack,
        inverseSurface = OceanSoftWhite,
        inverseOnSurface = DeepOcean,
        inversePrimary = preset.primaryLight
    )
    ThemePreset.FOREST -> darkColorScheme(
        primary = preset.primaryDark,
        onPrimary = Color.White,
        primaryContainer = preset.primaryDark.copy(alpha = 0.15f),
        onPrimaryContainer = preset.primaryDark,
        secondary = preset.secondaryDark,
        onSecondary = Color.White,
        secondaryContainer = preset.secondaryDark.copy(alpha = 0.15f),
        onSecondaryContainer = preset.secondaryDark,
        tertiary = preset.tertiaryDark,
        onTertiary = Color.White,
        tertiaryContainer = preset.tertiaryDark.copy(alpha = 0.15f),
        onTertiaryContainer = preset.tertiaryDark,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = DeepForest,
        onBackground = ForestSoftWhite,
        surface = DeepForest,
        onSurface = ForestSoftWhite,
        surfaceVariant = DarkForest,
        onSurfaceVariant = ForestMutedWhite,
        outline = ForestGray,
        outlineVariant = ForestBlack,
        inverseSurface = ForestSoftWhite,
        inverseOnSurface = DeepForest,
        inversePrimary = preset.primaryLight
    )
    ThemePreset.LAVENDER -> darkColorScheme(
        primary = preset.primaryDark,
        onPrimary = Color.White,
        primaryContainer = preset.primaryDark.copy(alpha = 0.15f),
        onPrimaryContainer = preset.primaryDark,
        secondary = preset.secondaryDark,
        onSecondary = Color.White,
        secondaryContainer = preset.secondaryDark.copy(alpha = 0.15f),
        onSecondaryContainer = preset.secondaryDark,
        tertiary = preset.tertiaryDark,
        onTertiary = Color.White,
        tertiaryContainer = preset.tertiaryDark.copy(alpha = 0.15f),
        onTertiaryContainer = preset.tertiaryDark,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = DeepLavender,
        onBackground = LavenderSoftWhite,
        surface = DeepLavender,
        onSurface = LavenderSoftWhite,
        surfaceVariant = DarkLavender,
        onSurfaceVariant = LavenderMutedWhite,
        outline = LavenderGray,
        outlineVariant = LavenderBlack,
        inverseSurface = LavenderSoftWhite,
        inverseOnSurface = DeepLavender,
        inversePrimary = preset.primaryLight
    )
    ThemePreset.SUNSET -> darkColorScheme(
        primary = preset.primaryDark,
        onPrimary = Color.White,
        primaryContainer = preset.primaryDark.copy(alpha = 0.15f),
        onPrimaryContainer = preset.primaryDark,
        secondary = preset.secondaryDark,
        onSecondary = Color.White,
        secondaryContainer = preset.secondaryDark.copy(alpha = 0.15f),
        onSecondaryContainer = preset.secondaryDark,
        tertiary = preset.tertiaryDark,
        onTertiary = Color.White,
        tertiaryContainer = preset.tertiaryDark.copy(alpha = 0.15f),
        onTertiaryContainer = preset.tertiaryDark,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = DeepSunset,
        onBackground = SunsetSoftWhite,
        surface = DeepSunset,
        onSurface = SunsetSoftWhite,
        surfaceVariant = DarkSunset,
        onSurfaceVariant = SunsetMutedWhite,
        outline = SunsetGray,
        outlineVariant = SunsetBlack,
        inverseSurface = SunsetSoftWhite,
        inverseOnSurface = DeepSunset,
        inversePrimary = preset.primaryLight
    )
    ThemePreset.SLATE -> darkColorScheme(
        primary = preset.primaryDark,
        onPrimary = Color.White,
        primaryContainer = preset.primaryDark.copy(alpha = 0.15f),
        onPrimaryContainer = preset.primaryDark,
        secondary = preset.secondaryDark,
        onSecondary = Color.White,
        secondaryContainer = preset.secondaryDark.copy(alpha = 0.15f),
        onSecondaryContainer = preset.secondaryDark,
        tertiary = preset.tertiaryDark,
        onTertiary = Color.White,
        tertiaryContainer = preset.tertiaryDark.copy(alpha = 0.15f),
        onTertiaryContainer = preset.tertiaryDark,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = DeepSlate,
        onBackground = SlateSoftWhite,
        surface = DeepSlate,
        onSurface = SlateSoftWhite,
        surfaceVariant = DarkSlate,
        onSurfaceVariant = SlateMutedWhite,
        outline = SlateGray,
        outlineVariant = SlateBlack,
        inverseSurface = SlateSoftWhite,
        inverseOnSurface = DeepSlate,
        inversePrimary = preset.primaryLight
    )
}

/**
 * 基于自定义 primary 色生成浅色 ColorScheme
 */
internal fun buildCustomLightScheme(primary: Color) = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = primary.copy(alpha = 0.12f),
    onPrimaryContainer = primary,
    secondary = primary.copy(alpha = 0.7f),
    onSecondary = Color.White,
    secondaryContainer = primary.copy(alpha = 0.08f),
    onSecondaryContainer = primary.copy(alpha = 0.7f),
    tertiary = Color(
        red = (primary.red + 0.3f).coerceAtMost(1f),
        green = (primary.green + 0.1f).coerceAtMost(1f),
        blue = (primary.blue - 0.2f).coerceAtLeast(0f)
    ),
    onTertiary = Color.White,
    tertiaryContainer = Color(
        red = (primary.red + 0.3f).coerceAtMost(1f),
        green = (primary.green + 0.1f).coerceAtMost(1f),
        blue = (primary.blue - 0.2f).coerceAtLeast(0f)
    ).copy(alpha = 0.12f),
    onTertiaryContainer = Color(
        red = (primary.red + 0.3f).coerceAtMost(1f),
        green = (primary.green + 0.1f).coerceAtMost(1f),
        blue = (primary.blue - 0.2f).coerceAtLeast(0f)
    ),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF8F6F4),
    onBackground = Color(0xFF2C2A28),
    surface = Color(0xFFF8F6F4),
    onSurface = Color(0xFF2C2A28),
    surfaceVariant = Color(0xFFF0EDEA),
    onSurfaceVariant = Color(0xFF6A6260),
    outline = Color(0xFF9A9490),
    outlineVariant = Color(0xFFE4E0DC),
    inverseSurface = Color(0xFF2C2A28),
    inverseOnSurface = Color(0xFFF8F6F4),
    inversePrimary = primary.copy(alpha = 0.8f)
)

/**
 * 基于自定义 primary 色生成深色 ColorScheme
 */
internal fun buildCustomDarkScheme(primary: Color) = darkColorScheme(
    primary = primary.copy(alpha = 0.85f),
    onPrimary = Color.White,
    primaryContainer = primary.copy(alpha = 0.15f),
    onPrimaryContainer = primary.copy(alpha = 0.85f),
    secondary = primary.copy(alpha = 0.6f),
    onSecondary = Color.White,
    secondaryContainer = primary.copy(alpha = 0.1f),
    onSecondaryContainer = primary.copy(alpha = 0.6f),
    tertiary = Color(
        red = (primary.red + 0.2f).coerceAtMost(1f),
        green = (primary.green + 0.1f).coerceAtMost(1f),
        blue = (primary.blue - 0.1f).coerceAtLeast(0f)
    ).copy(alpha = 0.8f),
    onTertiary = Color.White,
    tertiaryContainer = Color(
        red = (primary.red + 0.2f).coerceAtMost(1f),
        green = (primary.green + 0.1f).coerceAtMost(1f),
        blue = (primary.blue - 0.1f).coerceAtLeast(0f)
    ).copy(alpha = 0.12f),
    onTertiaryContainer = Color(
        red = (primary.red + 0.2f).coerceAtMost(1f),
        green = (primary.green + 0.1f).coerceAtMost(1f),
        blue = (primary.blue - 0.1f).coerceAtLeast(0f)
    ).copy(alpha = 0.8f),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF1A1818),
    onBackground = Color(0xFFE8E2DE),
    surface = Color(0xFF1A1818),
    onSurface = Color(0xFFE8E2DE),
    surfaceVariant = Color(0xFF2A2624),
    onSurfaceVariant = Color(0xFFB8B0AA),
    outline = Color(0xFF8A8480),
    outlineVariant = Color(0xFF353030),
    inverseSurface = Color(0xFFE8E2DE),
    inverseOnSurface = Color(0xFF1A1818),
    inversePrimary = primary
)

// ==================== 主题入口 ====================

@Composable
fun KToolsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    themePreset: ThemePreset = ThemePreset.TERRACOTTA,
    customColor: Color? = null,
    glassEffect: Boolean = true,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        // 动态取色优先级最高
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        // 自定义色次之
        customColor != null -> {
            if (darkTheme) buildCustomDarkScheme(customColor) else buildCustomLightScheme(customColor)
        }
        // 预设主题
        else -> {
            if (darkTheme) buildDarkScheme(themePreset) else buildLightScheme(themePreset)
        }
    }

    CompositionLocalProvider(LocalGlassEffect provides glassEffect) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
