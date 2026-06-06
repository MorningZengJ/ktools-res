package com.morningzeng.ktools.model.seal

import androidx.annotation.StringRes
import com.morningzeng.ktools.R

/**
 * 应用排序维度
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
enum class SortDimension(@StringRes val labelRes: Int) {
    /** 按名称排序 */
    NAME(R.string.sort_name),

    /** 按大小排序 */
    SIZE(R.string.sort_size),

    /** 按安装时间排序 */
    INSTALL_TIME(R.string.sort_install_time),

    /** 按今日使用时长排序 */
    USAGE_TODAY(R.string.sort_usage_today),

    /** 按本周使用时长排序 */
    USAGE_WEEKLY(R.string.sort_usage_weekly)
}

/**
 * 应用排序配置
 *
 * @param dimension 排序维度
 * @param ascending 是否升序（true=升序，false=降序）
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
data class AppSortConfig(
    val dimension: SortDimension = SortDimension.NAME,
    val ascending: Boolean = true
) {
    /**
     * 获取显示文本（包含方向箭头）— 需要在 Composable 中通过 stringResource 获取
     */
    fun displayText(label: String): String = "$label${if (ascending) "↑" else "↓"}"
}
