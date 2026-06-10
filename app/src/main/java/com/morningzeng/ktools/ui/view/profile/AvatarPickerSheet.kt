package com.morningzeng.ktools.ui.view.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.Dimens
import java.io.File

/**
 * 头像来源选择底部弹窗
 *
 * 展示当前头像预览，提供相册选择、拍照、删除头像三个操作。
 * 删除选项仅在已有头像时显示。
 *
 * @param avatarUri 当前头像文件路径，null 时显示默认头像
 * @param hasAvatar 是否已有自定义头像
 * @param onGalleryPick 从相册选择回调
 * @param onCameraCapture 拍照回调
 * @param onDeleteAvatar 删除头像回调
 * @param onDismiss 关闭弹窗回调
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvatarPickerSheet(
    avatarUri: String?,
    hasAvatar: Boolean,
    onGalleryPick: () -> Unit,
    onCameraCapture: () -> Unit,
    onDeleteAvatar: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    val context = LocalContext.current

    val avatarModel = remember(avatarUri) {
        avatarUri?.let { path ->
            val file = File(path)
            if (file.exists()) file else null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.spacingMd),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ==================== 头像预览 ====================

            Box(
                modifier = Modifier
                    .size(Dimens.avatarLarge)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(avatarModel)
                        .size(384)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.profile_avatar_preview),
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(R.drawable.head_image),
                    error = painterResource(R.drawable.head_image),
                    fallback = painterResource(R.drawable.head_image),
                )
            }

            Spacer(modifier = Modifier.height(Dimens.spacingLg))

            // ==================== 操作选项 ====================

            // 从相册选择
            AvatarSheetAction(
                icon = Icons.Outlined.Add,
                label = stringResource(R.string.profile_avatar_from_gallery),
                onClick = {
                    onDismiss()
                    onGalleryPick()
                }
            )

            // 拍照
            AvatarSheetAction(
                icon = Icons.Outlined.Edit,
                label = stringResource(R.string.profile_avatar_take_photo),
                onClick = {
                    onDismiss()
                    onCameraCapture()
                }
            )

            // 删除头像（仅在有头像时显示）
            if (hasAvatar) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = Dimens.spacingSm),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                AvatarSheetAction(
                    icon = Icons.Outlined.Delete,
                    label = stringResource(R.string.profile_avatar_delete),
                    isDestructive = true,
                    onClick = {
                        onDismiss()
                        onDeleteAvatar()
                    }
                )
            }

            // 底部安全间距
            Spacer(modifier = Modifier.height(Dimens.spacingLg))
        }
    }
}

/**
 * 头像选择弹窗操作行
 */
@Composable
private fun AvatarSheetAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val contentColor = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(Dimens.radiusMd)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = Dimens.spacingMd,
                    vertical = Dimens.spacingSmMd
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(Dimens.iconLg)
            )
            Spacer(modifier = Modifier.width(Dimens.spacingMd))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Normal,
                color = contentColor
            )
        }
    }
}
