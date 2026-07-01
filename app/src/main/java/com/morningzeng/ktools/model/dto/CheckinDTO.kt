package com.morningzeng.ktools.model.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * 签到功能相关 DTO。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */

/** 登录请求体 */
@JsonClass(generateAdapter = true)
data class LoginRequestDTO(
    @Json(name = "username") val username: String,
    @Json(name = "password") val password: String,
)

/** 登录响应体：data.id 用于 new-api-user 请求头 */
@JsonClass(generateAdapter = true)
data class LoginResponseDTO(
    @Json(name = "data") val data: LoginUserData? = null,
    @Json(name = "message") val message: String? = null,
    @Json(name = "success") val success: Boolean = false,
)

/** 登录响应中的用户数据 */
@JsonClass(generateAdapter = true)
data class LoginUserData(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "username") val username: String? = null,
    @Json(name = "display_name") val displayName: String? = null,
    @Json(name = "group") val group: String? = null,
    @Json(name = "role") val role: Int = 0,
    @Json(name = "status") val status: Int = 0,
)

/** API 通用响应包装 */
@JsonClass(generateAdapter = true)
data class ApiResponse<T>(
    @Json(name = "data") val data: T? = null,
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "message") val message: String? = null,
)

/** 签到状态查询响应的 data 字段 */
@JsonClass(generateAdapter = true)
data class CheckinStatusData(
    @Json(name = "enabled") val enabled: Boolean = false,
    @Json(name = "max_quota") val maxQuota: Long = 0,
    @Json(name = "min_quota") val minQuota: Long = 0,
    @Json(name = "stats") val stats: CheckinStats = CheckinStats(),
)

/** 签到统计 */
@JsonClass(generateAdapter = true)
data class CheckinStats(
    @Json(name = "checked_in_today") val checkedInToday: Boolean = false,
    @Json(name = "checkin_count") val checkinCount: Int = 0,
    @Json(name = "records") val records: List<CheckinRecord> = emptyList(),
    @Json(name = "total_checkins") val totalCheckins: Int = 0,
    @Json(name = "total_quota") val totalQuota: Long = 0,
)

/** 单日签到记录（仅已签到日期出现在 records 中） */
@JsonClass(generateAdapter = true)
data class CheckinRecord(
    @Json(name = "checkin_date") val checkinDate: String = "",
    @Json(name = "quota_awarded") val quotaAwarded: Long = 0,
)

/** 签到操作响应的 data 字段 */
@JsonClass(generateAdapter = true)
data class CheckinResultData(
    @Json(name = "message") val message: String? = null,
    @Json(name = "date") val date: String? = null,
    @Json(name = "quota_awarded") val quotaAwarded: Long = 0,
)

/** 用户信息查询响应 */
@JsonClass(generateAdapter = true)
data class UserSelfResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "message") val message: String? = null,
    @Json(name = "data") val data: UserSelfData? = null,
)

/** 用户信息数据 */
@JsonClass(generateAdapter = true)
data class UserSelfData(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "username") val username: String? = null,
    @Json(name = "display_name") val displayName: String? = null,
    @Json(name = "email") val email: String? = null,
    @Json(name = "quota") val quota: Long = 0,
    @Json(name = "used_quota") val usedQuota: Long = 0,
    @Json(name = "request_count") val requestCount: Int = 0,
    @Json(name = "role") val role: Int = 0,
    @Json(name = "status") val status: Int = 0,
    @Json(name = "group") val group: String? = null,
)
