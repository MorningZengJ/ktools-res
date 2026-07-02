package com.morningzeng.ktools.ui.view.checkin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.LoadState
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
    isEditMode: Boolean = false,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onDragStart: (() -> Unit)? = null,
    onDrag: ((Float) -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    isDragged: Boolean = false,
    dragOffsetY: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Hairline,
    onLongClick: (() -> Unit)? = null,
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
            .then(
                if (isDragged) {
                    Modifier
                        .offset { IntOffset(0, dragOffsetY.roundToPx()) }
                        .zIndex(1f)
                        .shadow(Dimens.spacingSm, RoundedCornerShape(Dimens.radiusMd))
                        .graphicsLayer {
                            scaleX = 1.02f
                            scaleY = 1.02f
                        }
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onLongClick = { onLongClick?.invoke() },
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

        // ===== 编辑模式操作行 =====
        if (isEditMode) {
            Spacer(modifier = Modifier.height(Dimens.spacingSm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 拖拽手柄
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .then(
                            if (onDragStart != null) {
                                Modifier.pointerInput(Unit) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { onDragStart() },
                                        onDrag = { change, offset ->
                                            change.consume()
                                            onDrag?.invoke(offset.y)
                                        },
                                        onDragEnd = { onDragEnd?.invoke() },
                                        onDragCancel = { onDragEnd?.invoke() }
                                    )
                                }
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.List,
                        contentDescription = stringResource(R.string.settings_ai_drag_handle),
                        modifier = Modifier.size(Dimens.iconMd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row {
                    IconButton(onClick = { onEdit?.invoke() }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            modifier = Modifier.size(Dimens.iconSm),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDelete?.invoke() }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            modifier = Modifier.size(Dimens.iconSm),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    IconButton(onClick = { onCopy() }) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.checkin_copy_site),
                            modifier = Modifier.size(Dimens.iconSm),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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

        // 长按进入编辑模式（回调由父组件处理）
    }
}

// ==================== Stat Pills ====================
// 已提取到 CheckinStatPills.kt
