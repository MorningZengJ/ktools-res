package com.morningzeng.ktools.service.repository

import com.morningzeng.ktools.dao.JustMySocksHistoryDAO
import com.morningzeng.ktools.model.dto.JustMySocksDTO
import com.morningzeng.ktools.model.entity.JustMySocksHistory
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Just My Socks 带宽历史记录 Repository
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@Singleton
class JustMySocksHistoryRepository @Inject constructor(
    private val dao: JustMySocksHistoryDAO
) {

    /**
     * 查询指定订阅的历史记录
     */
    fun getHistory(serviceId: String, subscriptionId: String): Flow<List<JustMySocksHistory>> {
        return dao.getHistory(serviceId, subscriptionId)
    }

    /**
     * 获取最新一条记录（用于页面初始展示）
     */
    suspend fun getLatest(serviceId: String, subscriptionId: String): JustMySocksHistory? {
        return dao.getLatest(serviceId, subscriptionId)
    }

    /**
     * 保存 API 响应数据到历史记录
     */
    suspend fun save(dto: JustMySocksDTO, serviceId: String, subscriptionId: String) {
        val history = JustMySocksHistory(
            serviceId = serviceId,
            subscriptionId = subscriptionId,
            total = dto.total,
            counter = dto.counter,
            resetDay = dto.reset,
            queriedAt = System.currentTimeMillis()
        )
        dao.insert(history)
    }

    /**
     * 将历史记录转换为 DTO
     */
    fun toDTO(history: JustMySocksHistory): JustMySocksDTO {
        return JustMySocksDTO(
            total = history.total,
            counter = history.counter,
            reset = history.resetDay
        )
    }

    /**
     * 清除指定订阅的历史记录
     */
    suspend fun deleteBySubscription(serviceId: String, subscriptionId: String) {
        dao.deleteBySubscription(serviceId, subscriptionId)
    }
}
