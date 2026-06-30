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
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.entity.CheckinSite
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.theme.LocalGlassEffect
import com.morningzeng.ktools.ui.theme.cardGlass
import com.morningzeng.ktools.vm.SiteCheckinState
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * 签到站点卡片。
 *
 * 折叠态：站点名 + 签到状态 + 快捷操作。
 * 展开态：日历 + 月份导航 + 签到按钮。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@Composable
fun CheckinSiteCard(
    site: CheckinSite,
    state: SiteCheckinState,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onCheckin: () -> Unit,
    onLoginClick: () -> Unit,
    onLogout: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            // 站点图标（圆形头像容器）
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
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconMd),
                    tint = if (state.isLoggedIn) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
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

                // 月份导航
                MonthNavigationRow(
                    monthText = formatMonth(state.currentMonth),
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth
                )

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
                            days = state.checkinDays,
                            selectedMonth = state.currentMonth
                        )
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.spacingMd))

                // 签到奖励趋势图
                CheckinRewardChart(
                    days = state.checkinDays,
                    selectedMonth = state.currentMonth
                )
            }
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

// ==================== Sub-Components ====================

/** 月份导航行 */
@Composable
private fun MonthNavigationRow(
    monthText: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.spacingXs, vertical = Dimens.spacingXxs)
            .clip(RoundedCornerShape(Dimens.radiusSm))
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPreviousMonth) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_previous_month),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = monthText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        IconButton(onClick = onNextMonth) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_next_month),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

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

// ==================== Helpers ====================

private val MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM")

private fun formatMonth(month: String): String {
    val ym = YearMonth.parse(month, MONTH_FORMATTER)
    return "${ym.year}年${ym.monthValue}月"
}
