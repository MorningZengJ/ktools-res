package com.morningzeng.ktools.model.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Just My Socks 带宽查询历史记录
 *
 * 每次 API 请求成功后插入一条记录，用于离线缓存和历史展示。
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@Entity(
    tableName = "just_my_socks_history",
    indices = [Index(value = ["service_id", "subscription_id", "queried_at"], name = "index_just_my_socks_history_service_sub_q")]
)
data class JustMySocksHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "service_id") val serviceId: String,
    @ColumnInfo(name = "subscription_id") val subscriptionId: String,
    @ColumnInfo(name = "total") val total: Long,
    @ColumnInfo(name = "counter") val counter: Long,
    @ColumnInfo(name = "reset_day") val resetDay: Int,
    @ColumnInfo(name = "queried_at") val queriedAt: Long
)
