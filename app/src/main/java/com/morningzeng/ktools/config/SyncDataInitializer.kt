package com.morningzeng.ktools.config

import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.dao.WatchlistDAO
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 同步数据初始化器
 *
 * 为数据库迁移后缺少 syncId / updatedAt 的记录填充默认值。
 * 在应用启动时调用一次，确保所有记录都具备同步所需的元数据。
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@Singleton
class SyncDataInitializer @Inject constructor(
    private val holidayDAO: HolidayDAO,
    private val watchlistDAO: WatchlistDAO
) {
    /**
     * 检查并补全缺少 syncId / updatedAt 的记录
     */
    suspend fun initializeIfNeeded() {
        val now = System.currentTimeMillis()

        // Holiday 记录
        val incompleteHolidays = holidayDAO.getWithoutSyncId()
        for (holiday in incompleteHolidays) {
            holidayDAO.update(
                holiday.copy(
                    syncId = UUID.randomUUID().toString(),
                    updatedAt = now
                )
            )
        }

        // WatchlistItem 记录
        val incompleteWatchlist = watchlistDAO.getWithoutSyncId()
        for (item in incompleteWatchlist) {
            watchlistDAO.update(
                item.copy(
                    syncId = UUID.randomUUID().toString(),
                    syncUpdatedAt = now
                )
            )
        }
    }
}
