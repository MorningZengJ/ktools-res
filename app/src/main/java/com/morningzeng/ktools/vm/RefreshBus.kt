package com.morningzeng.ktools.vm

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * 跨 ViewModel 刷新事件总线
 *
 * 用于在 HolidayEditorViewModel 和 HolidayViewModel 之间传递刷新信号，
 * 当编辑器保存节假日后通知列表页刷新数据。
 *
 * @author Morning Zeng
 * @since 2026-07-09
 */
object RefreshBus {

    private val _refreshHolidayList = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val refreshHolidayList = _refreshHolidayList.asSharedFlow()

    suspend fun emitRefreshHolidayList() {
        _refreshHolidayList.emit(Unit)
    }
}
