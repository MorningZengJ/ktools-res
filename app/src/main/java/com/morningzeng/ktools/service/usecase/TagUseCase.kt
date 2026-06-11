package com.morningzeng.ktools.service.usecase

import android.util.Log
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.service.repository.TagRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 标签业务逻辑 UseCase
 *
 * 封装标签的 CRUD 操作和业务逻辑，从 ViewModel 中解耦。
 *
 * @author Morning Zeng
 * @since 2026-06-11
 */
@Singleton
class TagUseCase @Inject constructor(
    private val tagRepository: TagRepository
) {
    companion object {
        private const val TAG = "TagUseCase"
    }

    /**
     * 创建标签
     *
     * @param name 标签名称
     * @param type 标签类型
     * @param color 自定义颜色（ARGB Long），null 使用 TagType 默认颜色
     * @param errorFlow 错误消息流
     * @return 创建的标签，如果名称已存在或为空则返回 null
     */
    suspend fun createTag(
        name: String,
        type: TagType,
        color: Long? = null,
        errorFlow: MutableSharedFlow<UiMessage>? = null
    ): HolidayTag? {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            errorFlow?.emit(UiMessage.Resource(R.string.error_tag_empty_name))
            return null
        }
        if (tagRepository.isTagNameExists(trimmedName)) {
            errorFlow?.emit(UiMessage.Resource(R.string.error_tag_name_exists))
            return null
        }
        return try {
            tagRepository.createTag(trimmedName, type, color)
        } catch (e: Exception) {
            Log.e(TAG, "createTag failed", e)
            errorFlow?.emit(UiMessage.Resource(R.string.error_tag_create_failed))
            null
        }
    }

    /**
     * 获取所有标签
     *
     * @return 标签列表的 Flow
     */
    fun getAllTags() = tagRepository.getAllTags()

    /**
     * 获取单个标签
     *
     * @param tagId 标签 ID
     * @return 标签实体，如果不存在返回 null
     */
    suspend fun getTag(tagId: Long): HolidayTag? {
        return try {
            tagRepository.getTag(tagId)
        } catch (e: Exception) {
            Log.e(TAG, "getTag failed", e)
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
        } catch (e: Exception) {
            Log.e(TAG, "getTagsForHoliday failed", e)
            emptyList()
        }
    }

    /**
     * 检查标签名称是否存在
     *
     * @param name 标签名称
     * @return true 表示存在
     */
    suspend fun isTagNameExists(name: String): Boolean {
        return try {
            tagRepository.isTagNameExists(name)
        } catch (e: Exception) {
            Log.e(TAG, "isTagNameExists failed", e)
            false
        }
    }
}
