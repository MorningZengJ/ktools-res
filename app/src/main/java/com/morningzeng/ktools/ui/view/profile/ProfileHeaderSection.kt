package com.morningzeng.ktools.ui.view.profile

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.theme.LocalGlassEffect
import com.morningzeng.ktools.ui.theme.cardGlass
import java.io.File

/**
 * 个人信息 Hero Banner
 *
 * 顶部渐变背景 + 居中头像 + 昵称/签名展示。
 * 头像点击时有缩放按压反馈。
 *
 * @param nickname 昵称（只读展示）
 * @param signature 个性签名（只读展示）
 * @param avatarUri 头像文件路径，null 时显示默认头像
 * @param onAvatarClick 点击头像回调
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@Composable
fun ProfileHeaderSection(
    nickname: String,
    signature: String,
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

    // 头像按压缩放动效
    var isPressed by remember { mutableStateOf(false) }
    val avatarScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = tween(durationMillis = AnimationDurations.fast),
        label = "avatarScale"
    )

    // 显示名称和签名（回退默认值）
    val displayName = nickname.ifBlank {
        stringResource(R.string.drawer_username)
    }
    val displaySignature = signature.ifBlank {
        stringResource(R.string.profile_signature_hint)
    }
    val hasSignature = signature.isNotBlank()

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
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            // 渐变背景层
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Dimens.spacing3xl)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
            )

            // 内容层
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = Dimens.spacingLg,
                        bottom = Dimens.spacingXl,
                        start = Dimens.spacingLg,
                        end = Dimens.spacingLg
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 头像容器：双层光环 + 按压缩放 + 可点击
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = avatarScale
                            scaleY = avatarScale
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isPressed = true
                                    tryAwaitRelease()
                                    isPressed = false
                                },
                                onTap = { onAvatarClick() }
                            )
                        }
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

                // 昵称展示
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // 签名展示（有签名时显示）
                if (hasSignature) {
                    Spacer(modifier = Modifier.height(Dimens.spacingXs))
                    Text(
                        text = displaySignature,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.spacingXs))

                // 更换头像提示
                Text(
                    text = stringResource(R.string.profile_change_avatar),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}
