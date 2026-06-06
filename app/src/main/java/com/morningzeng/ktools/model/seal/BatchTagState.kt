package com.morningzeng.ktools.model.seal

import com.morningzeng.ktools.model.entity.HolidayTag

/**
 * 批量标签关联状态密封类
 *
 * 表示某个标签在批量选中的节假日中的关联状态。
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
sealed class BatchTagState {
    /** 无任何节假日关联此标签 */
    data object None : BatchTagState()

    /** 所有节假日都关联了此标签 */
    data object All : BatchTagState()

    /** 部分节假日关联了此标签 */
    data object Partial : BatchTagState()
}

/**
 * 批量标签项
 *
 * 承载每个标签在批量选中节假日中的关联状态。
 *
 * @param tag 标签实体
 * @param state 关联状态
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
data class BatchTagItem(
    val tag: HolidayTag,
    val state: BatchTagState
)
