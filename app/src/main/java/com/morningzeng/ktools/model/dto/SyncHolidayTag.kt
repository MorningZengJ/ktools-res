package com.morningzeng.ktools.model.dto

import com.squareup.moshi.JsonClass

/**
 * 同步用节假日-标签关联 DTO
 *
 * 使用标签名称而非 ID，因为标签 ID 是设备本地自增的，
 * 跨设备同步时必须通过名称匹配。
 *
 * tagTypes 为 v7 新增，向后兼容：旧版本数据中缺失时默认为 JOYFUL。
 * tagColors 为 v10 新增，向后兼容：旧版本数据中缺失时默认为 null（使用 TagType 默认颜色）。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@JsonClass(generateAdapter = true)
data class SyncHolidayTag(
    val holidaySyncId: String,
    val tagNames: List<String>,
    val tagTypes: Map<String, String> = emptyMap(),
    val tagColors: Map<String, Long?> = emptyMap()
)
