package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 可拖拽悬浮按钮
 *
 * 定位基于父容器坐标（非屏幕坐标），支持拖拽和点击。
 * 拖拽手势在外层 Box，点击事件由内层 FAB 自然接收。
 *
 * @author Morning Zeng
 * @since 2025-03-03
 */
@Composable
fun DraggableFloatingButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    content: @Composable (() -> Unit)
) {
    val scope = rememberCoroutineScope()

    // 父容器和按钮尺寸
    var parentWidth by remember { mutableIntStateOf(0) }
    var parentHeight by remember { mutableIntStateOf(0) }
    var buttonSize by remember { mutableIntStateOf(0) }

    val animatedOffsetX = remember { Animatable(0f) }
    val animatedOffsetY = remember { Animatable(0f) }
    var isInitialized by remember { mutableStateOf(false) }

    // 交互状态
    var isPressed by remember { mutableStateOf(false) }

    // 按钮缩放动画
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fab_scale"
    )

    // 按钮阴影动画
    val elevation by animateDpAsState(
        targetValue = if (isPressed) 2.dp else 6.dp,
        animationSpec = tween(200),
        label = "fab_elevation"
    )

    // 光晕动画
    val glowAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.25f else 0.12f,
        animationSpec = tween(300),
        label = "fab_glow_alpha"
    )
    val glowRadius by animateFloatAsState(
        targetValue = if (isPressed) 48f else 32f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "fab_glow_radius"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                parentWidth = coords.size.width
                parentHeight = coords.size.height
                // 初始化按钮位置到右下角
                if (!isInitialized && parentWidth > 0 && parentHeight > 0 && buttonSize > 0) {
                    isInitialized = true
                    scope.launch {
                        animatedOffsetX.snapTo((parentWidth - buttonSize - 16f).coerceAtLeast(0f))
                        animatedOffsetY.snapTo((parentHeight - buttonSize - 16f).coerceAtLeast(0f))
                    }
                }
            }
    ) {
        // 可拖拽 + 可点击的区域
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        animatedOffsetX.value.roundToInt(),
                        animatedOffsetY.value.roundToInt()
                    )
                }
                .onGloballyPositioned { coords ->
                    buttonSize = coords.size.width
                    // 首次测量后初始化位置
                    if (!isInitialized && parentWidth > 0 && parentHeight > 0 && buttonSize > 0) {
                        isInitialized = true
                        scope.launch {
                            animatedOffsetX.snapTo((parentWidth - buttonSize - 16f).coerceAtLeast(0f))
                            animatedOffsetY.snapTo((parentHeight - buttonSize - 16f).coerceAtLeast(0f))
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            isPressed = true
                            scope.launch {
                                animatedOffsetX.stop()
                                animatedOffsetY.stop()
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val newOffsetX = animatedOffsetX.value + dragAmount.x
                            val newOffsetY = animatedOffsetY.value + dragAmount.y
                            // 边界约束（基于父容器）
                            val maxX = (parentWidth - buttonSize).coerceAtLeast(0).toFloat()
                            val maxY = (parentHeight - buttonSize).coerceAtLeast(0).toFloat()
                            scope.launch {
                                animatedOffsetX.snapTo(newOffsetX.coerceIn(0f, maxX))
                                animatedOffsetY.snapTo(newOffsetY.coerceIn(0f, maxY))
                            }
                        },
                        onDragEnd = {
                            isPressed = false
                            // 吸附到最近的水平边缘
                            val centerX = animatedOffsetX.value + buttonSize / 2f
                            val targetX = if (centerX < parentWidth / 2f) {
                                16f
                            } else {
                                (parentWidth - buttonSize - 16f).coerceAtLeast(0f)
                            }
                            scope.launch {
                                launch {
                                    animatedOffsetX.animateTo(
                                        targetX,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                                // Y 轴弹性回正
                                val maxY = (parentHeight - buttonSize - 16f).coerceAtLeast(0f)
                                if (animatedOffsetY.value > maxY) {
                                    animatedOffsetY.animateTo(
                                        maxY,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                } else if (animatedOffsetY.value < 16f) {
                                    animatedOffsetY.animateTo(
                                        16f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            isPressed = false
                        }
                    )
                }
        ) {
            // 光晕层
            val primaryColor = MaterialTheme.colorScheme.primary
            Canvas(
                modifier = Modifier
                    .size((56 + 32).dp)
                    .offset(x = (-16).dp, y = (-16).dp)
            ) {
                drawCircle(
                    color = primaryColor.copy(alpha = glowAlpha),
                    radius = glowRadius.dp.toPx(),
                    center = this.center
                )
            }

            // FAB 本体 — 点击事件自然由 FAB 接收
            FloatingActionButton(
                onClick = onClick,
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .shadow(
                        elevation = elevation,
                        shape = CircleShape,
                        ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                    )
                    .clip(CircleShape),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                    hoveredElevation = 0.dp,
                    focusedElevation = 0.dp
                )
            ) {
                content()
            }
        }
    }
}
