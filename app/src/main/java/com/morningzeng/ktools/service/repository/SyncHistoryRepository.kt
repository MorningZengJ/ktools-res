package com.morningzeng.ktools.service.repository

import com.morningzeng.ktools.dao.SyncHistoryDAO
import com.morningzeng.ktools.model.entity.SyncHistory
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 同步历史 Repository
 *
 * @author Morning Zeng
 * @since 2026-07-14
 */
@Singleton
class SyncHistoryRepository @Inject constructor(
    private val syncHistoryDAO: SyncHistoryDAO
) {

    /** 获取全部同步历史流 */
    fun getAllHistory(): Flow<List<SyncHistory>> = syncHistoryDAO.getAll()

    /** 获取最近 N 条同步历史 */
    suspend fun getRecentHistory(limit: Int = 10): List<SyncHistory> {
        return syncHistoryDAO.getRecent(limit)
    }

    /** 保存同步记录 */
    suspend fun save(history: SyncHistory) {
        syncHistoryDAO.insert(history)
    }

    /** 清理保留期限（毫秒）：30 天 */
    companion object {
        private const val CLEANUP_RETENTION_MS = 30L * 24 * 60 * 60 * 1000
    }

    /** 清理 30 天前的记录 */
    suspend fun cleanupOldRecords() {
        val thirtyDaysAgo = System.currentTimeMillis() - CLEANUP_RETENTION_MS
        syncHistoryDAO.deleteOlderThan(thirtyDaysAgo)
    }
}
