package com.morningzeng.ktools.model.dto

import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.dto.BackupSettings
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.model.entity.CheckinAuth
import com.morningzeng.ktools.model.entity.CheckinSite
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.entity.HolidayTagRelation
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.squareup.moshi.JsonClass

/**
 * 备份数据结构
 *
 * v3 新增：watchlistItems。
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@JsonClass(generateAdapter = true)
data class BackupData(
    val version: Int = 3,
    val exportTime: Long = System.currentTimeMillis(),
    val holidays: List<Holiday> = emptyList(),
    val holidayTags: List<HolidayTag> = emptyList(),
    val holidayTagRelations: List<HolidayTagRelation> = emptyList(),
    val justMySocksConfig: JustMySocksConfigDTO? = null,
    val profile: ProfileData? = null,
    val checkinSites: List<CheckinSite>? = null,
    val checkinAuths: List<CheckinAuth>? = null,
    val settings: BackupSettings? = null,
    val aiConfigs: List<AIServiceConfigDTO>? = null,
    val watchlistItems: List<WatchlistItem> = emptyList(),
)
