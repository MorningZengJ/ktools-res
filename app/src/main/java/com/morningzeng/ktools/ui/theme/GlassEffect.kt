package com.morningzeng.ktools.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 毛玻璃效果 Modifier
 *
 * API 31+ 使用 RenderEffect 实现真实背景模糊；低版本降级为半透明表面。
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@Stable
fun Modifier.glassEffect(
    backgroundColor: Color,
    blurRadius: Float = 20f,
    borderAlpha: Float = 0.12f,
    cornerRadius: Dp = 0.dp
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .then(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.graphicsLayer {
                    renderEffect = android.graphics.RenderEffect
                        .createBlurEffect(blurRadius, blurRadius, android.graphics.Shader.TileMode.CLAMP)
                        .asComposeRenderEffect()
                }
            } else {
                Modifier
            }
        )
        .clip(shape)
        .background(backgroundColor.copy(alpha = 0.72f))
        .border(
            width = 0.5.dp,
            color = Color.White.copy(alpha = borderAlpha),
            shape = shape
        )
}

/**
 * 导航栏毛玻璃效果
 *
 * 专为 TopAppBar / NavigationBar 设计，半透明背景 + 微妙边框。
 */
@Stable
fun Modifier.navigationBarGlass(
    backgroundColor: Color,
    borderAlpha: Float = 0.08f
): Modifier {
    return this
        .background(backgroundColor.copy(alpha = 0.65f))
        .border(
            width = 0.5.dp,
            color = Color.White.copy(alpha = borderAlpha)
        )
}

/**
 * 卡片毛玻璃效果
 *
 * 用于 Card 组件，带圆角的半透明背景 + 边框。
 */
@Stable
fun Modifier.cardGlass(
    backgroundColor: Color,
    cornerRadius: Dp = Dimens.radiusXl,
    borderAlpha: Float = 0.1f
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .clip(shape)
        .background(backgroundColor.copy(alpha = 0.55f))
        .border(
            width = 0.5.dp,
            color = Color.White.copy(alpha = borderAlpha),
            shape = shape
        )
}
