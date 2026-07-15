package com.morningzeng.ktools.service.usecase

import android.util.Log
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.DescriptionResult
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 节假日业务逻辑 UseCase
 *
 * 封装节假日的 CRUD 操作和业务逻辑，从 ViewModel 中解耦。
 *
 * @author Morning Zeng
 * @since 2026-06-11
 */
@Singleton
class HolidayUseCase @Inject constructor(
    private val holidayRepository: HolidayRepository,
    private val tagRepository: TagRepository,
    private val preferencesRepository: PreferencesRepository,
    private val calendarService: CalendarService
) {
    companion object {
        private const val TAG = "HolidayUseCase"
    }

    /**
     * 插入节假日
     *
     * @param holiday 节假日实体
     * @param tagIds 关联的标签 ID 列表
     * @param errorFlow 错误消息流
     */
    suspend fun insertHoliday(
        holiday: Holiday,
        tagIds: List<Long> = emptyList(),
        errorFlow: MutableSharedFlow<UiMessage>? = null
    ) {
        try {
            holidayRepository.insertHoliday(holiday)
            // 如果有标签，需要获取新插入的节假日 ID 并设置标签
            if (tagIds.isNotEmpty()) {
                // 通过 syncId 查找刚插入的节假日
                val inserted = holiday.syncId.takeIf { it.isNotBlank() }?.let {
                    holidayRepository.getAllHolidays().first().find { h -> h.syncId == it }
                }
                inserted?.let {
                    holidayRepository.setTagsForHoliday(it.id, tagIds)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "insertHoliday failed", e)
            errorFlow?.emit(UiMessage.Resource(R.string.error_holiday_insert_failed))
        }
    }

    /**
     * 更新节假日
     *
     * @param holiday 节假日实体
     * @param tagIds 关联的标签 ID 列表，null 表示不更新标签
     * @param errorFlow 错误消息流
     */
    suspend fun updateHoliday(
        holiday: Holiday,
        tagIds: List<Long>? = null,
        errorFlow: MutableSharedFlow<UiMessage>? = null
    ) {
        try {
            holidayRepository.updateHoliday(holiday)
            if (tagIds != null) {
                holidayRepository.setTagsForHoliday(holiday.id, tagIds)
            }
        } catch (e: Exception) {
            Log.e(TAG, "updateHoliday failed", e)
            errorFlow?.emit(UiMessage.Resource(R.string.error_holiday_update_failed))
        }
    }

    /**
     * 删除节假日
     *
     * @param holiday 节假日实体
     * @param errorFlow 错误消息流
     */
    suspend fun deleteHoliday(
        holiday: Holiday,
        errorFlow: MutableSharedFlow<UiMessage>? = null
    ) {
        try {
            holidayRepository.deleteHoliday(holiday)
        } catch (e: Exception) {
            Log.e(TAG, "deleteHoliday failed", e)
            errorFlow?.emit(UiMessage.Resource(R.string.error_holiday_delete_failed))
        }
    }

    /**
     * 获取单个节假日
     *
     * @param id 节假日 ID
     * @param errorFlow 错误消息流
     * @return 节假日实体，如果不存在返回 null
     */
    suspend fun getHoliday(
        id: Long,
        errorFlow: MutableSharedFlow<UiMessage>? = null
    ): Holiday? {
        return try {
            holidayRepository.getHoliday(id)
        } catch (e: Exception) {
            Log.e(TAG, "getHoliday failed", e)
            errorFlow?.emit(UiMessage.Resource(R.string.error_holiday_fetch_failed))
            null
        }
    }

    /**
     * 获取节假日的标签列表
     *
     * @param holidayId 节假日 ID
     * @return 标签列表
     */
    suspend fun getTagsForHoliday(holidayId: Long): List<HolidayTag> {
        return try {
            tagRepository.getTagsForHoliday(holidayId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "getTagsForHoliday failed", e)
            emptyList()
        }
    }

    /**
     * 计算距离节假日的天数
     *
     * @param holiday 节假日实体
     * @return 距离天数，-1 表示循环已用尽
     */
    fun calculateDistance(holiday: Holiday): Int {
        return calendarService.calculateDistance(
            holiday.year, holiday.month, holiday.day,
            holiday.calendarType, holiday.repeatType,
            holiday.repeatInterval, holiday.dayOfWeek,
            holiday.repeatCount
        )
    }

    /**
     * 获取描述（双行情境化）
     *
     * @param holiday 节假日实体
     * @param tags 关联的标签列表
     * @return DescriptionResult（包含距离天数，避免重复计算）
     */
    fun getDescriptionPair(holiday: Holiday, tags: List<HolidayTag>): DescriptionResult {
        return calendarService.getDescriptionPair(
            holiday.title,
            holiday.year,
            holiday.month,
            holiday.day,
            tags,
            holiday.calendarType,
            holiday.repeatType,
            holiday.repeatInterval,
            holiday.dayOfWeek,
            holiday.repeatCount
        )
    }

    /**
     * 获取通知用的节日表情
     *
     * @param tags 关联的标签列表
     * @return 表情字符串
     */
    fun getNotificationEmoji(tags: List<HolidayTag>): String {
        return calendarService.getNotificationEmoji(tags)
    }

    /**
     * 日期转字符串
     *
     * @param holiday 节假日实体
     * @param showYear 是否显示年份，默认 true 保持向后兼容
     * @return 日期字符串
     */
    fun toDateString(holiday: Holiday, showYear: Boolean = true): String {
        return calendarService.toDateString(
            holiday.year ?: 0, holiday.month ?: 0, holiday.day ?: 0, holiday.calendarType, showYear
        )
    }

    /**
     * 转为公历和农历字符串
     *
     * @param holiday 节假日实体
     * @param showYear 是否显示年份，默认 true 保持向后兼容
     * @return 公历和农历字符串
     */
    fun toSolarAndLunarString(holiday: Holiday, showYear: Boolean = true): String {
        return calendarService.toSolarAndLunarString(
            holiday.year ?: 0, holiday.month ?: 0, holiday.day ?: 0, holiday.calendarType, showYear
        )
    }
}
