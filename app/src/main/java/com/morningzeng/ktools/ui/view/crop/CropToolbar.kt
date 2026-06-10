package com.morningzeng.ktools.ui.view.crop

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 裁切页面底部操作栏
 *
 * 暗色半透明背景 + 旋转/翻转/重置操作 + 确认裁切 FAB。
 *
 * @param isProcessing 是否正在处理裁切（显示加载指示器，禁用操作）
 * @param onRotateLeft 向左旋转 90° 回调
 * @param onRotateRight 向右旋转 90° 回调
 * @param onFlip 水平翻转回调
 * @param onReset 重置回调
 * @param onConfirm 确认裁切回调
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Composable
fun CropToolbar(
    isProcessing: Boolean,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onFlip: () -> Unit,
    onReset: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.6f))
            .padding(
                horizontal = Dimens.spacingMd,
                vertical = Dimens.spacingSmMd
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 操作按钮组
        CropActionButton(
            icon = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = stringResource(R.string.crop_rotate_left),
            enabled = !isProcessing,
            onClick = onRotateLeft
        )
        CropActionButton(
            icon = Icons.AutoMirrored.Outlined.ArrowForward,
            contentDescription = stringResource(R.string.crop_rotate_right),
            enabled = !isProcessing,
            onClick = onRotateRight
        )
        CropActionButton(
            icon = Icons.Outlined.Refresh,
            contentDescription = stringResource(R.string.crop_flip),
            enabled = !isProcessing,
            onClick = onFlip
        )

        Spacer(modifier = Modifier.weight(1f))

        // 确认裁切 FAB / 加载指示器
        if (isProcessing) {
            CircularProgressIndicator(
                modifier = Modifier.size(Dimens.iconXl),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            FloatingActionButton(
                onClick = onConfirm,
                modifier = Modifier.size(Dimens.iconXl),
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = stringResource(R.string.crop_confirm)
                )
            }
        }
    }
}

/**
 * 裁切操作按钮（带按压缩放反馈）
 */
@Composable
private fun CropActionButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = tween(durationMillis = AnimationDurations.instant),
        label = "cropButtonScale"
    )

    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    }
                )
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) {
                Color.White.copy(alpha = 0.85f)
            } else {
                Color.White.copy(alpha = 0.3f)
            },
            modifier = Modifier.size(Dimens.iconLg)
        )
    }
}
