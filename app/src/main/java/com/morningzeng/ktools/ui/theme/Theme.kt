package com.morningzeng.ktools.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.morningzeng.ktools.enums.ThemeMode

// 有机极简主义配色方案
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

@Composable
fun KToolsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
