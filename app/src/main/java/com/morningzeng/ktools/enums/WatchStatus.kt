package com.morningzeng.ktools.enums

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.morningzeng.ktools.R

/**
 * 观看状态 —— 五态标记，替代原有的二元 watched/unwatched。
 *
 * 每个状态绑定图标、显示名称和语义色角色，通过 [statusColors] 在 Composable 上下文中解析颜色。
 */
enum class WatchStatus(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val colorRole: StatusColorRole,
) {
    /** 想看 / Plan to Watch */
    WANT_TO_WATCH(
        labelRes = R.string.watch_status_want_to_watch,
        icon = Icons.Outlined.BookmarkBorder,
        colorRole = StatusColorRole.TERTIARY,
    ),

    /** 在看 / Watching */
    WATCHING(
        labelRes = R.string.watch_status_watching,
        icon = Icons.Outlined.PlayCircle,
        colorRole = StatusColorRole.PRIMARY,
    ),

    /** 已看 / Watched */
    WATCHED(
        labelRes = R.string.watch_status_watched,
        icon = Icons.Outlined.CheckCircle,
        colorRole = StatusColorRole.SECONDARY,
    ),

    /** 抛弃 / Dropped */
    DROPPED(
        labelRes = R.string.watch_status_dropped,
        icon = Icons.Outlined.Cancel,
        colorRole = StatusColorRole.ERROR,
    ),

    /** 搁置 / On Hold */
    ON_HOLD(
        labelRes = R.string.watch_status_on_hold,
        icon = Icons.Outlined.PauseCircle,
        colorRole = StatusColorRole.TERTIARY_VARIANT,
    );

    /** 中文 2 字简称（非 Composable 上下文用） */
    val displayName: String
        get() = when (this) {
            WANT_TO_WATCH -> "想看"
            WATCHING -> "在看"
            WATCHED -> "已看"
            DROPPED -> "抛弃"
            ON_HOLD -> "搁置"
        }
}

/**
 * 语义色角色，映射到 Material 3 色板的特定颜色槽位。
 *
 * 在 [ColorScheme] 扩展 [StatusColorRole.color] / [StatusColorRole.containerColor]
 * 中解析为实际颜色。
 */
enum class StatusColorRole {
    /** 主色（激活/进行中）—— primary / primaryContainer */
    PRIMARY,

    /** 次要色（完成/满意）—— secondary / secondaryContainer */
    SECONDARY,

    /** 第三色（中性/期待）—— tertiary / tertiaryContainer */
    TERTIARY,

    /** 错误色（负面/抛弃）—— error / errorContainer */
    ERROR,

    /** 第三色变体（暂停/等待，降低饱和度以区别于 TERTIARY）—— tertiary 70% alpha */
    TERTIARY_VARIANT,
}

/**
 * 从 [ColorScheme] 解析状态的语义前景色。
 * 用于图标和文字着色。
 */
@Composable
fun StatusColorRole.color(): Color {
    val cs = MaterialTheme.colorScheme
    return when (this) {
        StatusColorRole.PRIMARY -> cs.primary
        StatusColorRole.SECONDARY -> cs.secondary
        StatusColorRole.TERTIARY -> cs.tertiary
        StatusColorRole.ERROR -> cs.error
        StatusColorRole.TERTIARY_VARIANT -> cs.tertiary.copy(alpha = 0.7f)
    }
}

/**
 * 从 [ColorScheme] 解析状态的容器色（半透明背景）。
 * 用于徽章背景。
 */
@Composable
fun StatusColorRole.containerColor(): Color {
    val cs = MaterialTheme.colorScheme
    return when (this) {
        StatusColorRole.PRIMARY -> cs.primaryContainer.copy(alpha = 0.25f)
        StatusColorRole.SECONDARY -> cs.secondaryContainer.copy(alpha = 0.25f)
        StatusColorRole.TERTIARY -> cs.tertiaryContainer.copy(alpha = 0.25f)
        StatusColorRole.ERROR -> cs.errorContainer.copy(alpha = 0.25f)
        StatusColorRole.TERTIARY_VARIANT -> cs.tertiaryContainer.copy(alpha = 0.15f)
    }
}

