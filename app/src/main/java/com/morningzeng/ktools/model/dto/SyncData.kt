package com.morningzeng.ktools.model.dto

import com.morningzeng.ktools.model.entity.Holiday
import com.squareup.moshi.JsonClass

/**
 * 同步数据传输对象
 *
 * 用于设备间数据同步的信封格式，包含完整的节假日数据和配置。
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@JsonClass(generateAdapter = true)
data class SyncData(
    val version: Int = 1,
    val deviceId: String,
    val deviceName: String,
    val syncTime: Long = System.currentTimeMillis(),
    val holidays: List<Holiday> = emptyList(),
    val holidayTags: List<SyncHolidayTag> = emptyList(),
    val justMySocksConfig: JustMySocksConfigDTO? = null
)
