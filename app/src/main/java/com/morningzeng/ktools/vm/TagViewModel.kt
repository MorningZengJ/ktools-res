package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
import com.morningzeng.ktools.utils.calendar.ChineseFestival
import com.morningzeng.ktools.utils.calendar.SolarTermCalculator.SolarTerm
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 标签管理 ViewModel
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@HiltViewModel
class TagViewModel @Inject constructor(
    application: Application,
    private val tagRepository: TagRepository,
    private val preferencesRepository: PreferencesRepository
) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "TagVM"
    }

    /**
     * 所有标签
     */
    val allTags: StateFlow<List<HolidayTag>> = tagRepository.getAllTags()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = emptyList()
        )

    /**
     * 标签关联的节假日数量
     */
    private val _tagHolidayCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val tagHolidayCounts: StateFlow<Map<Long, Int>> = _tagHolidayCounts.asStateFlow()

    /**
     * 下拉刷新状态
     */
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    /**
     * 错误事件
     */
    private val _error = MutableSharedFlow<UiMessage>()
    val error: SharedFlow<UiMessage> = _error.asSharedFlow()

    // 多选删除状态
    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    val isSelectionMode: StateFlow<Boolean> = _selectedIds.map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), false)

    /**
     * 操作成功事件
     */
    private val _success = MutableSharedFlow<UiMessage>()
    val success: SharedFlow<UiMessage> = _success.asSharedFlow()

    init {
        loadHolidayCounts()
    }

    /**
     * 加载每个标签关联的节假日数量
     *
     * 合并数据库中真实节假日的关联数量和 DataStore 中虚拟节假日的关联数量。
     */
    fun loadHolidayCounts() {
        viewModelScope.launch {
            try {
                val tagsWithCounts = tagRepository.getTagsWithHolidayCount()
                val counts = tagsWithCounts.associate { it.first.id to it.second }.toMutableMap()

                // 合并虚拟节假日的标签关联数量
                val solarTermTagIds = preferencesRepository.getSolarTermTagIds().toSet()
                val chineseFestivalTagIds = preferencesRepository.getChineseFestivalTagIds().toSet()
                val solarTermCount = SolarTerm.entries.size
                val chineseFestivalCount = ChineseFestival.entries.size

                for (tagId in solarTermTagIds) {
                    counts[tagId] = (counts[tagId] ?: 0) + solarTermCount
                }
                for (tagId in chineseFestivalTagIds) {
                    counts[tagId] = (counts[tagId] ?: 0) + chineseFestivalCount
                }

                _tagHolidayCounts.value = counts
            } catch (e: Exception) {
                Log.e(TAG, "loadHolidayCounts failed", e)
                _error.emit(UiMessage.Resource(R.string.error_tag_load_failed))
            } finally {
                _refreshing.value = false
            }
        }
    }

    /**
     * 下拉刷新
     */
    fun refresh() {
        _refreshing.value = true
        loadHolidayCounts()
    }

    /**
     * 创建标签
     *
     * @param color 自定义颜色（ARGB Long），null 使用 TagType 默认颜色
     * @return 创建的标签，如果名称已存在或为空则返回 null
     */
    suspend fun createTag(name: String, type: TagType, color: Long? = null): HolidayTag? {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            _error.emit(UiMessage.Resource(R.string.error_tag_empty_name))
            return null
        }

        if (tagRepository.isTagNameExists(trimmedName)) {
            _error.emit(UiMessage.Resource(R.string.error_tag_name_exists))
            return null
        }

        return try {
            val tag = tagRepository.createTag(trimmedName, type, color)
            loadHolidayCounts()
            _success.emit(UiMessage.Resource(R.string.success_tag_created))
            tag
        } catch (e: Exception) {
            Log.e(TAG, "createTag failed", e)
            _error.emit(UiMessage.Resource(R.string.error_tag_create_failed))
            null
        }
    }

    /**
     * 更新标签
     *
     * @param newColor 自定义颜色（ARGB Long），null 使用 TagType 默认颜色
     * @return 是否更新成功
     */
    suspend fun updateTag(tag: HolidayTag, newName: String, newType: TagType, newColor: Long? = null): Boolean {
        val trimmedName = newName.trim()
        if (trimmedName.isBlank()) {
            _error.emit(UiMessage.Resource(R.string.error_tag_empty_name))
            return false
        }

        if (tagRepository.isTagNameExists(trimmedName, excludeId = tag.id)) {
            _error.emit(UiMessage.Resource(R.string.error_tag_name_exists))
            return false
        }

        return try {
            tagRepository.updateTag(tag.copy(name = trimmedName, type = newType, color = newColor))
            loadHolidayCounts()
            _success.emit(UiMessage.Resource(R.string.success_tag_updated))
            true
        } catch (e: Exception) {
            Log.e(TAG, "updateTag failed", e)
            _error.emit(UiMessage.Resource(R.string.error_tag_update_failed))
            false
        }
    }

    /**
     * 删除标签
     */
    fun deleteTag(tag: HolidayTag) {
        viewModelScope.launch {
            try {
                tagRepository.deleteTag(tag)
                loadHolidayCounts()
                _success.emit(UiMessage.Resource(R.string.success_tag_deleted))
            } catch (e: Exception) {
                Log.e(TAG, "deleteTag failed", e)
                _error.emit(UiMessage.Resource(R.string.error_tag_delete_failed))
            }
        }
    }

    /**
     * 切换单项选中/取消选中
     */
    fun toggleSelection(id: Long) {
        _selectedIds.value = _selectedIds.value.let { ids ->
            if (ids.contains(id)) ids - id else ids + id
        }
    }

    /**
     * 全选
     */
    fun selectAll(ids: List<Long>) {
        _selectedIds.value = ids.toSet()
    }

    /**
     * 清空选择（退出选择模式）
     */
    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    /**
     * 批量删除选中的标签
     *
     * @return 删除的数量
     */
    suspend fun deleteSelected(): Int {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return 0
        return try {
            tagRepository.deleteTagsByIds(ids)
            _selectedIds.value = emptySet()
            loadHolidayCounts()
            ids.size
        } catch (e: Exception) {
            Log.e(TAG, "deleteSelected failed", e)
            _error.emit(UiMessage.Resource(R.string.error_tag_delete_failed))
            0
        }
    }

    /**
     * 获取选中标签关联的总节日数量
     */
    suspend fun getSelectedTagsHolidayCount(): Int {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return 0
        return try {
            ids.sumOf { _tagHolidayCounts.value[it] ?: 0 }
        } catch (e: Exception) {
            Log.e(TAG, "getSelectedTagsHolidayCount failed", e)
            0
        }
    }

    /**
     * 获取指定标签关联的节假日数量
     */
    fun getHolidayCount(tagId: Long): Int {
        return _tagHolidayCounts.value[tagId] ?: 0
    }
}
