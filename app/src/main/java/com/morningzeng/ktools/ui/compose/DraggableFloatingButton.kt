package com.morningzeng.ktools.ui.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * @author Morning Zeng
 * @since 2025-03-03
 */
@Composable
fun DraggableFloatingButton(modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    val density = LocalDensity.current
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val screenWidthPx = with(density) { screenWidth.toPx() }
    val screenHeightPx = with(density) { screenHeight.toPx() }
    val scope = rememberCoroutineScope()
    val buttonSize = remember { mutableIntStateOf(0) }
    val animatedOffsetX = remember { Animatable(0f) }
    val animatedOffsetY = remember { Animatable(0f) }

    Layout(
        modifier = modifier
            .size(56.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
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
                        val maxOffsetY = screenHeightPx - buttonSize.intValue / 2
                        val minOffsetY = 0f
                        val clampedOffsetY = offsetY.coerceIn(minOffsetY, maxOffsetY)

                        scope.launch {
                            animatedOffsetX.snapTo(clampedOffsetX)
                            animatedOffsetY.snapTo(clampedOffsetY)
                        }
                    },
                    onDragEnd = {
                        val targetOffsetX =
                            if (animatedOffsetX.value >= screenWidthPx - buttonSize.intValue / 2) {
                                screenWidthPx - buttonSize.intValue / 2
                            } else {
                                screenWidthPx - buttonSize.intValue * 1.1f
                            }
                        scope.launch {
                            animatedOffsetX.animateTo(targetOffsetX, animationSpec = tween(100))
                        }
                    }
                )
            },
        content = {
            FloatingActionButton(
                onClick = onClick,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add")
            }
        }
    ) { measurables, constraints ->
        // 测量
        val placeable = measurables.first().measure(constraints)
        buttonSize.intValue = placeable.width

        val initialOffsetX = screenWidthPx - buttonSize.intValue * 1.1f
        val initialOffsetY = screenHeightPx - buttonSize.intValue * 2.5f

        scope.launch {
            animatedOffsetX.snapTo(initialOffsetX)
            animatedOffsetY.snapTo(initialOffsetY)
        }

        layout(constraints.maxWidth, constraints.maxHeight) {
            // 布局
            placeable.placeRelative(animatedOffsetX.value.toInt(), animatedOffsetY.value.toInt())
        }
    }
}