package com.morningzeng.ktools.ui.navigation

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.DrawerNavigationEnum
import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.ui.theme.Dimens
import java.io.File

/**
 * 头像菜单组件
 *
 * 点击头像弹出 DropdownMenu，包含用户信息和低频导航项。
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

    // 头像 Bitmap
    val avatarBitmap = remember(profileData.avatarUri) {
        profileData.avatarUri?.let { path ->
            val file = File(path)
            if (file.exists()) BitmapFactory.decodeFile(path) else null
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
                .size(40.dp)
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    shape = CircleShape
                )
                .clickable { expanded = true }
        ) {
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_head_image),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.head_image),
                    contentDescription = stringResource(R.string.cd_head_image),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }

        // DropdownMenu
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .width(220.dp)
                .clip(RoundedCornerShape(Dimens.radiusLg))
        ) {
            // 菜单头部：用户信息（可点击跳转个人信息）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        expanded = false
                        onNavigate(Route.Profile.pattern)
                    }
                    .padding(Dimens.spacingMd)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.head_image),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(Dimens.spacingSm))
                    Column {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = displayEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = Dimens.spacingSm),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // 个人信息菜单项
            AvatarMenuItem(
                icon = Icons.Outlined.Person,
                label = stringResource(R.string.nav_profile),
                onClick = {
                    expanded = false
                    onNavigate(Route.Profile.pattern)
                }
            )

            // 菜单项
            AvatarMenuItem(
                icon = Icons.Outlined.Refresh,
                label = stringResource(DrawerNavigationEnum.Sync.titleRes),
                onClick = {
                    expanded = false
                    onNavigate(DrawerNavigationEnum.Sync.route)
                }
            )
            AvatarMenuItem(
                icon = Icons.Outlined.Settings,
                label = stringResource(DrawerNavigationEnum.Settings.titleRes),
                onClick = {
                    expanded = false
                    onNavigate(DrawerNavigationEnum.Settings.route)
                }
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = Dimens.spacingSm),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // 版本信息
            Text(
                text = stringResource(R.string.drawer_app_version),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Dimens.spacingSm)
            )
        }
    }
}

@Composable
private fun AvatarMenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Dimens.iconMd)
            )
        },
        onClick = onClick,
        modifier = Modifier.padding(horizontal = Dimens.spacingSm)
    )
}
