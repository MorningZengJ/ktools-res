package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.enums.WatchStatus
import com.morningzeng.ktools.enums.color
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 观看状态选择下拉菜单。
 *
 * 展示全部 5 种状态，当前状态行以 [primaryContainer] 背景高亮。
 * 搭配 [WatchStatusBadge] 作为锚点使用：将 Badge 与 Menu 包裹在同一 [androidx.compose.foundation.layout.Box] 中。
 *
 * @param expanded 菜单是否展开
 * @param onDismissRequest 关闭菜单回调
 * @param currentStatus 当前已选状态（用于高亮）
 * @param onStatusSelected 用户选择新状态后的回调
 */
@Composable
fun WatchStatusMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    currentStatus: WatchStatus,
    onStatusSelected: (WatchStatus) -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(Dimens.radiusLg),
    ) {
        WatchStatus.entries.forEach { status ->
            val isCurrent = status == currentStatus
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isCurrent) {
                            Modifier.background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                        } else {
                            Modifier
                        }
                    )
                    .clip(RoundedCornerShape(Dimens.radiusSm))
                    .clickable {
                        onDismissRequest()
                        onStatusSelected(status)
                    }
                    .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = status.icon,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm),
                    tint = status.colorRole.color(),
                )
                Spacer(modifier = Modifier.width(Dimens.spacingSm))
                Text(
                    text = status.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isCurrent) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}
