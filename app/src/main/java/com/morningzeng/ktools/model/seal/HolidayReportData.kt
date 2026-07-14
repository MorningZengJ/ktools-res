package com.morningzeng.ktools.model.seal

import androidx.compose.runtime.Immutable
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.RepeatType
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag

/**
 * 按月份分组的节假日计数
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Immutable
data class MonthCount(val month: Int, val count: Int)

/**
 * 按日历类型分组的节假日计数
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Immutable
data class CalendarTypeCount(val calendarType: CalendarType, val count: Int)

/**
 * 按重复类型分组的节假日计数
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Immutable
data class RepeatTypeCount(val repeatType: RepeatType, val count: Int)

/**
 * 按标签情绪类型分组的节假日计数
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Immutable
data class TagTypeCount(val tagType: TagType, val count: Int)

/**
 * 节假日距离数据（用于时间线）
 *
 * @param holiday 节假日实体
 * @param tags 关联标签列表
 * @param distance 距今天数（0 表示今天，负数表示已过）
 * @param dateLine 日期行文案
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Immutable
data class HolidayDistance(
    val holiday: Holiday,
    val tags: List<HolidayTag>,
    val distance: Int,
    val dateLine: String,
)

/**
 * 节假日报表汇总数据
 *
 * @param totalCount 节假日总数
 * @param tagCount 标签总数
 * @param monthDistribution 按月份分布
 * @param calendarTypeDistribution 按日历类型分布
 * @param repeatTypeDistribution 按重复类型分布
 * @param emotionSpectrum 按情绪类型分布
 * @param yearlyTimeline 全年节假日时间线（按距今远近排序）
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Immutable
data class HolidayReportData(
    val totalCount: Int = 0,
    val tagCount: Int = 0,
    val monthDistribution: List<MonthCount> = emptyList(),
    val calendarTypeDistribution: List<CalendarTypeCount> = emptyList(),
    val repeatTypeDistribution: List<RepeatTypeCount> = emptyList(),
    val emotionSpectrum: List<TagTypeCount> = emptyList(),
    val yearlyTimeline: List<HolidayDistance> = emptyList(),
)

/**
 * 节假日描述结果（包含距离天数，避免重复计算）
 *
 * @param dateLine 主日期行文案
 * @param secondaryDateLine 副日期行文案
 * @param contextLine 情境行文案
 * @param distance 距今天数
 *
 * @author Morning Zeng
 * @since 2026-07-09
 */
@Immutable
data class DescriptionResult(
    val dateLine: String,
    val secondaryDateLine: String,
    val contextLine: String,
    val distance: Int,
)

/**
 * 节假日列表及预计算的距离缓存
 *
 * 用于在 Repository 排序时缓存 calculateDistance 结果，避免下游重复计算。
 *
 * @param holidays 排序后的节假日列表
 * @param distanceMap 节假日 ID → 距离天数映射
 *
 * @author Morning Zeng
 * @since 2026-07-09
 */
@Immutable
data class HolidayDistanceCache(
    val holidays: List<Holiday>,
    val distanceMap: Map<Long, Int>,
)
