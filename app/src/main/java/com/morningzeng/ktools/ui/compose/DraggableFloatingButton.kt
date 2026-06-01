package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * @author Morning Zeng
 * @since 2025-03-03
 */
@Composable
fun DraggableFloatingButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    content: @Composable (() -> Unit)
) {
    val density = LocalDensity.current
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val screenWidthPx = with(density) { screenWidth.toPx() }
    val screenHeightPx = with(density) { screenHeight.toPx() }
    val scope = rememberCoroutineScope()
    val buttonSize = remember { mutableIntStateOf(0) }
    val animatedOffsetX = remember { Animatable(0f) }
    val animatedOffsetY = remember { Animatable(0f) }

    // 按钮缩放动画
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.9f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "button_scale"
    )

    // 按钮阴影动画
    val elevation by animateDpAsState(
        targetValue = if (isPressed) 2.dp else 8.dp,
        animationSpec = tween(150),
        label = "button_elevation"
    )

    LaunchedEffect(key1 = buttonSize.intValue) {
        while (buttonSize.intValue == 0) {
            delay(50)
        }
        scope.launch {
            animatedOffsetX.snapTo(screenWidthPx - buttonSize.intValue * 1.1f)
            animatedOffsetY.snapTo(screenHeightPx - buttonSize.intValue * 2.5f)
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { buttonSize.intValue = it.size.width }
            .offset {
                IntOffset(
                    animatedOffsetX.value.roundToInt(),
                    animatedOffsetY.value.roundToInt()
                )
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
                        val offsetX = animatedOffsetX.value + dragAmount.x
                        val maxOffsetX = screenWidthPx - buttonSize.intValue / 2
                        val minOffsetX = screenWidthPx - buttonSize.intValue * 1.1f
                        val clampedOffsetX = offsetX.coerceIn(minOffsetX, maxOffsetX)

                        val offsetY = animatedOffsetY.value + dragAmount.y
                        val maxOffsetY = screenHeightPx - buttonSize.intValue * 2.5f
                        val minOffsetY = 0f
                        val clampedOffsetY = offsetY.coerceIn(minOffsetY, maxOffsetY)

                        scope.launch {
                            animatedOffsetX.snapTo(clampedOffsetX)
                            animatedOffsetY.snapTo(clampedOffsetY)
                        }
                    },
                    onDragEnd = {
                        isPressed = false
                        val targetOffsetX =
                            if (animatedOffsetX.value >= screenWidthPx - buttonSize.intValue / 2) {
                                screenWidthPx - buttonSize.intValue / 2
                            } else {
                                screenWidthPx - buttonSize.intValue * 1.1f
                            }
                        scope.launch {
                            animatedOffsetX.animateTo(
                                targetOffsetX,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                )
            }
    ) {
        FloatingActionButton(
            onClick = onClick,
            modifier = Modifier
                .size(56.dp)
                .offset(
                    x = (-8).dp,
                    y = (-8).dp
                )
                .shadow(
                    elevation = elevation,
                    shape = CircleShape,
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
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
