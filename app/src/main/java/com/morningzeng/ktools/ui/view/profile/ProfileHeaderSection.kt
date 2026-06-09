package com.morningzeng.ktools.ui.view.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.theme.LocalGlassEffect
import com.morningzeng.ktools.ui.theme.cardGlass
import java.io.File

/**
 * 个人信息头像区域
 *
 * @param avatarUri 头像文件路径，null 时显示默认头像
 * @param onAvatarClick 点击头像回调
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@Composable
fun ProfileHeaderSection(
    avatarUri: String?,
    onAvatarClick: () -> Unit
) {
    val useGlass = LocalGlassEffect.current
    val context = LocalContext.current
    val shape = RoundedCornerShape(Dimens.radiusXl)

    val avatarModel = remember(avatarUri) {
        avatarUri?.let { path ->
            val file = File(path)
            if (file.exists()) file else null
        }
    }

    val containerModifier = if (useGlass) {
        Modifier.cardGlass(
            backgroundColor = MaterialTheme.colorScheme.surface,
            cornerRadius = Dimens.radiusXl
        )
    } else {
        Modifier.shadow(
            elevation = Dimens.cardElevation,
            shape = shape,
            ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
            spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(containerModifier),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Dimens.spacingXl, horizontal = Dimens.spacingLg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 头像容器：双层光环 + 可点击
            Box(
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onAvatarClick() }
            ) {
                // 外层光环
                Box(
                    modifier = Modifier
                        .size(Dimens.avatarLarge)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                )
                            )
                        )
                        .padding(Dimens.spacingXs)
                ) {
                    // 内层边框
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(
                                width = Dimens.borderMedium,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                shape = CircleShape
                            )
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(avatarModel)
                                .size(384) // 128dp @ 3x
                                .crossfade(true)
                                .build(),
                            contentDescription = stringResource(R.string.cd_head_image),
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop,
                            placeholder = painterResource(R.drawable.head_image),
                            error = painterResource(R.drawable.head_image),
                            fallback = painterResource(R.drawable.head_image),
                        )
                    }
                }

                // 编辑图标 overlay
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-4).dp, y = (-4).dp)
                        .size(Dimens.avatarSmall)
                        .shadow(
                            elevation = Dimens.cardElevation,
                            shape = CircleShape,
                            ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                            spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                        )
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.profile_change_avatar),
                        modifier = Modifier.size(Dimens.iconXs),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(Dimens.spacingMd))

            Text(
                text = stringResource(R.string.profile_change_avatar),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}
