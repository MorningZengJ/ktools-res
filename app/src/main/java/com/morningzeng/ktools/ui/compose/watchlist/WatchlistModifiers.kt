package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * Watchlist 专用 Modifier 扩展。
 */

/**
 * 图片轮廓线 —— 在浅色海报与背景融合时提供微妙的视觉分界。
 *
 * 浅色/深色主题自适应，透明度 30% 以保持克制。
 * 遵循 make-interfaces-feel-better 的 image outline 原则。
 */
@Composable
fun Modifier.imageOutline(
    shape: RoundedCornerShape = RoundedCornerShape(Dimens.radiusMd),
): Modifier = this
    .clip(shape)
    .border(
        width = Dimens.borderThin,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
        shape = shape,
    )
