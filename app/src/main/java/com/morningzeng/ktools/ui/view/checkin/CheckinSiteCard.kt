package com.morningzeng.ktools.ui.view.checkin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.entity.CheckinSite
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.theme.LocalGlassEffect
import com.morningzeng.ktools.ui.theme.cardGlass
import com.morningzeng.ktools.vm.SiteCheckinState

/**
 * 签到站点卡片。
 *
 * 折叠态：站点名 + 签到状态 + 快捷操作。
 * 展开态：日历 + 签到按钮。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CheckinSiteCard(
    site: CheckinSite,
    state: SiteCheckinState,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onCheckin: () -> Unit,
    onLoginClick: () -> Unit,
    onLogout: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    val useGlass = LocalGlassEffect.current
    val containerColor = MaterialTheme.colorScheme.surface
    val cardModifier = if (useGlass) {
        Modifier.cardGlass(containerColor)
    } else {
        Modifier
            .clip(MaterialTheme.shapes.large)
            .background(containerColor)
    }

    // 展开箭头旋转动画
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 90f else 0f,
        animationSpec = spring(stiffness = 300f),
        label = "chevron_rotation"
    )

    Column(
        modifier = modifier
            .then(cardModifier)
            .fillMaxWidth()
            .combinedClickable(
                onLongClick = { showMenu = true },
                onClick = {}
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.6f,
                    stiffness = 300f
                )
            )
            .padding(Dimens.spacingMd)
    ) {
        // ===== 卡片头部（始终可见） =====
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 站点图标（logo 图片 / 首字符 fallback）
            val logoUrl = remember(site.baseUrl) {
                site.baseUrl.trimEnd('/').let { "$it/logo.png" }
            }
            val logoPainter = rememberAsyncImagePainter(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(logoUrl)
                    .crossfade(true)
                    .size(80)
                    .build()
            )
            val logoState = logoPainter.state.collectAsState().value

            Box(
                modifier = Modifier
                    .size(Dimens.cardIconContainerSize)
                    .clip(CircleShape)
                    .background(
                        if (state.isLoggedIn) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                when (logoState) {
                    is AsyncImagePainter.State.Success -> {
                        Image(
                            painter = logoPainter,
                            contentDescription = "${site.name} logo",
                            modifier = Modifier.size(Dimens.cardIconContainerSize),
                            contentScale = ContentScale.Crop,
                        )
                    }

                    else -> {
                        Text(
                            text = site.name.firstOrNull()?.toString() ?: "?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (state.isLoggedIn) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(Dimens.spacingSm))

            // 站点信息
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = site.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (site.description.isNotBlank()) {
                    Text(
                        text = site.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            // 今日已签到徽章
            if (state.checkedInToday) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        )
                        .padding(horizontal = Dimens.spacingSm, vertical = Dimens.spacingXxs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconTiny),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(Dimens.spacingXxs))
                    Text(
                        text = stringResource(R.string.checkin_checked_today),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingSm))

        // ===== 统计信息 / 未登录提示 =====
        if (state.isLoggedIn) {
            BalanceBanner(balance = state.balance, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(Dimens.spacingSm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                // 连续签到统计 pill
                StreakPill(
                    checkinCount = state.checkinCount,
                    modifier = Modifier.weight(1f)
                )
                // 累计金额统计 pill
                QuotaPill(
                    totalQuota = state.totalQuota,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Text(
                text = stringResource(R.string.checkin_not_logged_in),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingSm))

        // ===== 操作按钮行 =====
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.isLoggedIn) {
                // 签到按钮
                FilledTonalButton(
                    onClick = onCheckin,
                    enabled = state.loadState != LoadState.LOADING,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Text(
                        text = if (state.checkedInToday) {
                            stringResource(R.string.checkin_button_done)
                        } else {
                            stringResource(R.string.checkin_button_today)
                        }
                    )
                }
                Spacer(modifier = Modifier.width(Dimens.spacingXs))
                // 登出
                OutlinedButton(
                    onClick = onLogout,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.checkin_logout))
                }
            } else {
                // 登录按钮
                FilledTonalButton(onClick = onLoginClick) {
                    Text(stringResource(R.string.checkin_login_button))
                }
            }

            Spacer(modifier = Modifier.width(Dimens.spacingXs))

            // 展开/折叠按钮（旋转箭头）
            IconButton(onClick = onToggleExpand) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = if (isExpanded) {
                        stringResource(R.string.checkin_collapse_calendar)
                    } else {
                        stringResource(R.string.checkin_expand_calendar)
                    },
                    modifier = Modifier.rotate(chevronRotation),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ===== 可折叠详情区域 =====
        AnimatedVisibility(
            visible = isExpanded && state.isLoggedIn,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(Dimens.spacingSm))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(Dimens.spacingSm))

                // 日历网格
                when (state.loadState) {
                    LoadState.LOADING -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    else -> {
                        CheckinCalendar(
                            days = state.checkinDays
                        )
                    }
                }

            }
        }

        // 长按弹出复制菜单
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.checkin_copy_site)) },
                onClick = {
                    showMenu = false
                    onCopy()
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.checkin_copy_site),
                        modifier = Modifier.size(24.dp)
                    )
                }
            )
        }
    }
}

// ==================== Stat Pills ====================

/** 连续签到天数统计 pill */
@Composable
private fun StreakPill(
    checkinCount: Int,
    modifier: Modifier = Modifier
) {
    val animatedCount by animateIntAsState(
        targetValue = checkinCount,
        animationSpec = spring(stiffness = 200f),
        label = "streak_count"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = Dimens.spacingSmMd, vertical = Dimens.spacingSm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(Dimens.iconXs),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(Dimens.spacingXs))
        Text(
            text = stringResource(R.string.checkin_streak_format, animatedCount),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** 累计金额统计 pill */
@Composable
private fun QuotaPill(
    totalQuota: Long,
    modifier: Modifier = Modifier
) {
    val totalRmb = Constants.Checkin.quotaToRmb(totalQuota)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = Dimens.spacingSmMd, vertical = Dimens.spacingSm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            modifier = Modifier.size(Dimens.iconXs),
            tint = MaterialTheme.colorScheme.tertiary
        )
        Spacer(modifier = Modifier.width(Dimens.spacingXs))
        Text(
            text = stringResource(R.string.checkin_total_quota_format, totalRmb),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** 余额横幅 */
@Composable
private fun BalanceBanner(
    balance: Long,
    modifier: Modifier = Modifier
) {
    val rmb = Constants.Checkin.quotaToRmb(balance)
    val formatted = "%.2f".format(rmb)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusMd))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f))
            .border(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f),
                shape = RoundedCornerShape(Dimens.radiusMd)
            )
            .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(Dimens.iconSm)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "¥",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(Dimens.spacingSm))
            Text(
                text = stringResource(R.string.checkin_balance_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
        }
        Text(
            text = stringResource(R.string.checkin_balance_format, formatted),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

// ==================== Sub-Components ====================

// ==================== Composables borrowed from Material3 ====================

@Composable
private fun HorizontalDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    )
}
