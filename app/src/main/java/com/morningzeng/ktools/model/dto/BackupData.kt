package com.morningzeng.ktools.model.dto

import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.entity.HolidayTagRelation
import com.squareup.moshi.JsonClass

/**
 * 备份数据结构
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@JsonClass(generateAdapter = true)
data class BackupData(
    val version: Int = 1,
    val exportTime: Long = System.currentTimeMillis(),
    val holidays: List<Holiday> = emptyList(),
    val holidayTags: List<HolidayTag> = emptyList(),
    val holidayTagRelations: List<HolidayTagRelation> = emptyList(),
    val justMySocksConfig: JustMySocksConfigDTO? = null
)
