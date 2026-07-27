package com.morningzeng.ktools.model.dto

/**
 * 同步选择配置
 *
 * 细粒度控制哪些配置类型在同步中传输。
 *
 * @author Morning Zeng
 * @since 2026-07-14
 */
data class SyncSelectionConfig(
    val includeSocksConfig: Boolean = true,
    val includeProfile: Boolean = true,
    val includeSettings: Boolean = true,
    val includeCheckin: Boolean = true,
    val includeAIConfigs: Boolean = true,
    val includeWatchlist: Boolean = true
) {
    /** 是否有任何配置类型被选中 */
    fun hasAny(): Boolean =
        includeSocksConfig || includeProfile || includeSettings ||
                includeCheckin || includeAIConfigs || includeWatchlist
}
