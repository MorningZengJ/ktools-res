package com.morningzeng.ktools.model.dto

/**
 * 导出选项
 *
 * @author Morning Zeng
 * @since 2026-07-13
 */
data class ExportOptions(
    val includeHolidays: Boolean = true,
    val includeTags: Boolean = true,
    val includeSocksConfig: Boolean = true,
    val includeCheckin: Boolean = true,
    val includeProfile: Boolean = true,
    val includeSettings: Boolean = true,
    val includeAIConfigs: Boolean = true,
    val includeWatchlist: Boolean = true,
) {
    /** 是否选择了任何数据 */
    fun hasAnySelection(): Boolean =
        includeHolidays || includeTags || includeSocksConfig ||
                includeCheckin || includeProfile || includeSettings ||
                includeAIConfigs || includeWatchlist
}
