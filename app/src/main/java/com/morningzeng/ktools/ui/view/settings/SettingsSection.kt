package com.morningzeng.ktools.ui.view.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable

/**
 * 设置分区入场动画包装
 *
 * @author Morning Zeng
 * @since 2025-02-26
 */
@Composable
fun SettingsSection(
    visible: Boolean,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it / 4 },
            animationSpec = tween(durationMillis = 350)
        ) + fadeIn(
            animationSpec = tween(durationMillis = 350)
        )
    ) {
        content()
    }
}
