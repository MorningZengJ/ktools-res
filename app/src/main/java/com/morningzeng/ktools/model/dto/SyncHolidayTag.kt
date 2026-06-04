package com.morningzeng.ktools.model.dto

import com.squareup.moshi.JsonClass

/**
 * 同步用节假日-标签关联 DTO
 *
 * 使用标签名称而非 ID，因为标签 ID 是设备本地自增的，
 * 跨设备同步时必须通过名称匹配。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@JsonClass(generateAdapter = true)
data class SyncHolidayTag(
    val holidaySyncId: String,
    val tagNames: List<String>
)
