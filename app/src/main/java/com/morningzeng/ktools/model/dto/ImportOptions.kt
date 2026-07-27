package com.morningzeng.ktools.model.dto

import com.morningzeng.ktools.model.seal.MergeMode

/**
 * 导入选项
 *
 * @author Morning Zeng
 * @since 2026-07-13
 */
data class ImportOptions(
    /** 节假日合并模式 */
    val holidayMergeMode: MergeMode = MergeMode.INCREMENTAL,
    /** 是否导入节假日 */
    val includeHolidays: Boolean = true,
    /** 是否导入标签 */
    val includeTags: Boolean = true,
    /** 是否导入 JustMySocks 配置 */
    val includeSocksConfig: Boolean = true,
    /** 是否导入签到数据 */
    val includeCheckin: Boolean = true,
    /** 是否导入个人信息 */
    val includeProfile: Boolean = true,
    /** 是否导入设置 */
    val includeSettings: Boolean = true,
    /** 是否导入 AI 配置 */
    val includeAIConfigs: Boolean = true,
    /** 是否导入影视清单 */
    val includeWatchlist: Boolean = true,
    /** 冲突时是否覆盖（false 时跳过） */
    val overwriteConflicts: Boolean = false,
)
