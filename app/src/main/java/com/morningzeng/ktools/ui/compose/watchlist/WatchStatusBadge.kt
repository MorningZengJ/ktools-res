package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.enums.StatusColorRole
import com.morningzeng.ktools.enums.WatchStatus
import com.morningzeng.ktools.enums.color
import com.morningzeng.ktools.enums.containerColor
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 观看状态徽章 —— 药丸形彩色标签，显示当前状态图标 + 简称。
 *
 * 支持点击回调（用于触发状态选择菜单），状态变化时颜色平滑过渡。
 *
 * @param status 当前观看状态
 * @param onClick 点击回调，为 null 时徽章不可点击（仅展示）
 */
@Composable
fun WatchStatusBadge(
    status: WatchStatus,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val bgColor by animateColorAsState(
        targetValue = status.colorRole.containerColor(),
        animationSpec = tween(durationMillis = AnimationDurations.fast),
        label = "statusBg",
    )
    val contentColor by animateColorAsState(
        targetValue = status.colorRole.color(),
        animationSpec = tween(durationMillis = AnimationDurations.fast),
        label = "statusFg",
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.radiusSm))
            .background(bgColor)
            .then(clickModifier)
            .padding(horizontal = Dimens.spacingXs, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = status.icon,
            contentDescription = null,
            modifier = Modifier.size(Dimens.iconTiny),
            tint = contentColor,
        )
        Text(
            text = status.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = contentColor,
        )
    }
}
