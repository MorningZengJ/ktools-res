package com.morningzeng.ktools.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.morningzeng.ktools.model.entity.JustMySocksHistory
import kotlinx.coroutines.flow.Flow

/**
 * Just My Socks 带宽历史记录 DAO
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@Dao
interface JustMySocksHistoryDAO {

    /**
     * 查询指定订阅的历史记录，按时间倒序
     */
    @Query("SELECT * FROM just_my_socks_history WHERE service_id = :serviceId AND subscription_id = :subscriptionId ORDER BY queried_at DESC")
    fun getHistory(serviceId: String, subscriptionId: String): Flow<List<JustMySocksHistory>>

    /**
     * 获取最新一条记录（用于页面初始展示）
     */
    @Query("SELECT * FROM just_my_socks_history WHERE service_id = :serviceId AND subscription_id = :subscriptionId ORDER BY queried_at DESC LIMIT 1")
    suspend fun getLatest(serviceId: String, subscriptionId: String): JustMySocksHistory?

    /**
     * 插入新记录
     */
    @Insert
    suspend fun insert(history: JustMySocksHistory)

    /**
     * 清除指定订阅的历史记录
     */
    @Query("DELETE FROM just_my_socks_history WHERE service_id = :serviceId AND subscription_id = :subscriptionId")
    suspend fun deleteBySubscription(serviceId: String, subscriptionId: String)
}
