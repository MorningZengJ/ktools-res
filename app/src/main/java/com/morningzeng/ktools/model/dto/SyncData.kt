package com.morningzeng.ktools.model.dto

import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.dto.BackupSettings
import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.model.entity.CheckinAuth
import com.morningzeng.ktools.model.entity.CheckinSite
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.squareup.moshi.JsonClass

/**
 * 同步数据传输对象
 *
 * 用于设备间数据同步的信封格式，包含完整的节假日数据和配置。
 *
 * v2 新增：profile、settings、checkinSites、checkinAuths、aiConfigs，
 * 与 BackupData 保持同等覆盖度。
 * v3 新增：watchlistItems。
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@JsonClass(generateAdapter = true)
data class SyncData(
    val version: Int = 3,
    val deviceId: String,
    val deviceName: String,
    val syncTime: Long = System.currentTimeMillis(),
    val holidays: List<Holiday> = emptyList(),
    val holidayTags: List<SyncHolidayTag> = emptyList(),
    val justMySocksConfig: JustMySocksConfigDTO? = null,
    val profile: ProfileData? = null,
    val settings: BackupSettings? = null,
    val checkinSites: List<CheckinSite>? = null,
    val checkinAuths: List<CheckinAuth>? = null,
    val aiConfigs: List<AIServiceConfigDTO>? = null,
    val watchlistItems: List<WatchlistItem> = emptyList(),
)
