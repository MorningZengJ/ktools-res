package com.morningzeng.ktools.model.seal

/**
 * 应用排序维度
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
enum class SortDimension(val displayName: String) {
    /** 按名称排序 */
    NAME("名称"),

    /** 按大小排序 */
    SIZE("大小"),

    /** 按安装时间排序 */
    INSTALL_TIME("安装时间"),

    /** 按今日使用时长排序 */
    USAGE_TODAY("今日使用"),

    /** 按本周使用时长排序 */
    USAGE_WEEKLY("本周使用")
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
     * 获取显示文本（包含方向箭头）
     */
    val displayText: String
        get() = "${dimension.displayName}${if (ascending) "↑" else "↓"}"
}
