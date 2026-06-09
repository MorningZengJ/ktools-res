package com.morningzeng.ktools.ui.view.share

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.AppInfo
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.utils.formatDuration
import com.morningzeng.ktools.utils.sizeHumanReadable

/**
 * 应用列表项
 *
 * @param app 应用信息
 * @param isSelected 是否选中
 * @param onClick 点击回调
 * @author Morning Zeng
 * @since 2026-06-09
 */
@Composable
fun AppItem(
    app: AppInfo,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .clickable { onClick() },
        shape = RoundedCornerShape(Dimens.radiusMd),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 应用图标（使用首字母代替）
            Surface(
                modifier = Modifier.size(Dimens.cardIconContainerSize),
                shape = RoundedCornerShape(Dimens.radiusSm),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = app.appName.firstOrNull()?.toString() ?: "?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Dimens.spacingMd)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isSystemApp) {
                        Spacer(modifier = Modifier.width(Dimens.spacingXs))
                        Surface(
                            shape = RoundedCornerShape(Dimens.radiusXs),
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = stringResource(R.string.app_share_system_app),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = Dimens.spacingXs, vertical = Dimens.spacingXxxs),
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row {
                    Text(
                        text = stringResource(R.string.app_share_version, app.versionName),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(Dimens.spacingSm))
                    Text(
                        text = app.apkSize.sizeHumanReadable(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // 显示使用时长
                if (app.todayUsageTime > 0 || app.weeklyUsageTime > 0) {
                    Row {
                        if (app.todayUsageTime > 0) {
                            Text(
                                text = stringResource(R.string.app_share_usage_today, app.todayUsageTime.formatDuration(context)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (app.todayUsageTime > 0 && app.weeklyUsageTime > 0) {
                            Spacer(modifier = Modifier.width(Dimens.spacingSm))
                        }
                        if (app.weeklyUsageTime > 0) {
                            Text(
                                text = stringResource(R.string.app_share_usage_weekly, app.weeklyUsageTime.formatDuration(context)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Dimens.iconMd)
                )
            }
        }
    }
}
