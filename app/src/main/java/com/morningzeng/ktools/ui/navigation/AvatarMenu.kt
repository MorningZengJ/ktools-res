package com.morningzeng.ktools.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.ui.theme.Dimens
import java.io.File

/**
 * 头像菜单组件
 *
 * 点击头像弹出卡片式菜单，包含个人信息摘要和低频导航项。
 * 使用 DropdownMenu 实现，天然支持点击 anchor 切换展开/收起。
 *
 * @param profileData 个人信息数据
 * @param onNavigate 导航回调
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
fun AvatarMenu(
    profileData: ProfileData,
    onNavigate: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // 头像 Coil 数据源（文件路径 → File，null 时回退默认头像）
    val avatarModel = remember(profileData.avatarUri) {
        profileData.avatarUri?.let { path ->
            val file = File(path)
            if (file.exists()) file else null
        }
    }

    // 显示名称和邮箱（优先使用 profileData，回退到默认值）
    val displayName = profileData.nickname.ifBlank {
        stringResource(R.string.drawer_username)
    }
    val displayEmail = profileData.email.ifBlank {
        stringResource(R.string.drawer_email)
    }

    Box {
        // 头像按钮
        Box(
            modifier = Modifier
                .size(Dimens.cardIconContainerSize)
                .clip(CircleShape)
                .border(
                    width = Dimens.dividerThick,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    shape = CircleShape
                )
                .clickable { expanded = !expanded }
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(avatarModel)
                    .size(96)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(R.string.cd_head_image),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                placeholder = painterResource(R.drawable.head_image),
                error = painterResource(R.drawable.head_image),
                fallback = painterResource(R.drawable.head_image),
            )
        }

        // DropdownMenu（天然支持点击 anchor 切换）
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(Dimens.radiusLg),
            modifier = Modifier.width(Dimens.avatarMenuWidth)
        ) {
            Column(modifier = Modifier.padding(Dimens.avatarMenuPadding)) {
                // 用户信息头部（居中布局，可点击跳转个人信息）
                ProfileHeader(
                    avatarModel = avatarModel,
                    displayName = displayName,
                    displayEmail = displayEmail,
                    onClick = {
                        expanded = false
                        onNavigate(Route.Profile.pattern)
                    }
                )

                Spacer(modifier = Modifier.height(Dimens.spacingMd))

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                Spacer(modifier = Modifier.height(Dimens.spacingSm))

                // 导航菜单项
                MenuActionItem(
                    icon = Icons.Outlined.Person,
                    label = stringResource(R.string.nav_profile),
                    onClick = {
                        expanded = false
                        onNavigate(Route.Profile.pattern)
                    }
                )
                MenuActionItem(
                    icon = Icons.Outlined.Refresh,
                    label = stringResource(Route.Sync.titleRes),
                    onClick = {
                        expanded = false
                        onNavigate(Route.Sync.pattern)
                    }
                )
                MenuActionItem(
                    icon = Icons.Outlined.Settings,
                    label = stringResource(Route.Settings.titleRes),
                    onClick = {
                        expanded = false
                        onNavigate(Route.Settings.pattern)
                    }
                )
                MenuActionItem(
                    icon = Icons.AutoMirrored.Outlined.Send,
                    label = stringResource(Route.AppShare.titleRes),
                    onClick = {
                        expanded = false
                        onNavigate(Route.AppShare.pattern)
                    }
                )
                MenuActionItem(
                    icon = Icons.Outlined.VpnKey,
                    label = stringResource(Route.JustMySocks.titleRes),
                    onClick = {
                        expanded = false
                        onNavigate(Route.JustMySocks.pattern)
                    }
                )

                Spacer(modifier = Modifier.height(Dimens.spacingSm))

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                Spacer(modifier = Modifier.height(Dimens.spacingSm))

                // 版本信息
                Text(
                    text = stringResource(R.string.drawer_app_version),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ==================== 子组件 ====================

/**
 * 用户信息头部（居中布局）
 */
@Composable
private fun ProfileHeader(
    avatarModel: Any?,
    displayName: String,
    displayEmail: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .clickable(onClick = onClick)
            .padding(vertical = Dimens.spacingSm)
    ) {
        // 头像
        Box(
            modifier = Modifier
                .size(Dimens.avatarMenuAvatarSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(avatarModel)
                    .size(192)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                placeholder = painterResource(R.drawable.head_image),
                error = painterResource(R.drawable.head_image),
                fallback = painterResource(R.drawable.head_image),
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingSmMd))

        // 名称
        Text(
            text = displayName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(Dimens.spacingXxs))

        // 邮箱
        Text(
            text = displayEmail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 带图标的导航菜单项
 */
@Composable
private fun MenuActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusSm))
            .clickable(onClick = onClick)
            .padding(
                horizontal = Dimens.spacingSm,
                vertical = Dimens.spacingSmMd
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Dimens.iconSm)
        )
        Spacer(modifier = Modifier.width(Dimens.spacingSmMd))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(Dimens.iconXs)
        )
    }
}
