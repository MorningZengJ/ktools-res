package com.morningzeng.ktools.model.dto

import com.morningzeng.ktools.model.seal.MergeMode

/**
 * 同步选择结果
 *
 * 用户在数据预览弹框中勾选的结果，用于过滤待同步/合并的数据。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
data class SyncSelectionResult(
    /** 用户勾选的节假日 syncId 集合 */
    val selectedHolidayIds: Set<String>,
    /** 是否包含 JustMySocks 配置 */
    val includeConfig: Boolean,
    /** 合并模式（仅接收方有效） */
    val mergeMode: MergeMode = MergeMode.INCREMENTAL
)
