package com.morningzeng.ktools.vm.helper

import android.util.Log
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.BatchTagItem
import com.morningzeng.ktools.model.seal.BatchTagState
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.TagRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.CoroutineScope

/**
 * 节假日选择管理器
 *
 * 负责处理多选、批量删除和批量标签操作。
 *
 * @author Morning Zeng
 * @since 2025-03-10
 */
class HolidaySelectionManager(
    private val holidayRepository: HolidayRepository,
    private val tagRepository: TagRepository,
    private val errorFlow: MutableSharedFlow<UiMessage>,
    private val scope: CoroutineScope,
    private val onDataChanged: suspend () -> Unit
) {
    companion object {
        private const val TAG = "HolidaySelectionMgr"
    }

    // 多选删除状态
    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    val isSelectionMode: StateFlow<Boolean> = _selectedIds.map { it.isNotEmpty() }
        .stateIn(scope, SharingStarted.WhileSubscribed(), false)

    // 批量标签关联状态
    private val _batchTagItems = MutableStateFlow<List<BatchTagItem>>(emptyList())
    val batchTagItems: StateFlow<List<BatchTagItem>> = _batchTagItems.asStateFlow()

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
     * 批量删除选中的节假日
     *
     * @return 删除的数量
     */
    suspend fun deleteSelected(): Int {
        val ids = _selectedIds.value.filter { it > 0 } // 排除虚拟节假日
        if (ids.isEmpty()) return 0
        return try {
            holidayRepository.deleteHolidaysByIds(ids)
            _selectedIds.value = emptySet()
            ids.size
        } catch (e: Exception) {
            Log.e(TAG, "deleteSelected failed", e)
            errorFlow.emit(UiMessage.Resource(R.string.error_holiday_delete_failed))
            0
        }
    }

    /**
     * 加载批量标签关联状态
     *
     * 计算当前选中节假日的标签关联状态，用于批量标签面板展示。
     * 从数据库同步读取最新标签列表，确保创建标签后立即可见。
     */
    suspend fun loadBatchTagItems() {
        val ids = _selectedIds.value.filter { it > 0 } // 排除虚拟节假日
        if (ids.isEmpty()) {
            _batchTagItems.value = emptyList()
            return
        }
        try {
            // 从数据库同步读取最新标签列表，避免依赖 Flow 延迟
            val allTagsList = tagRepository.getAllTagsSync()
            // 获取每个选中节假日的标签 ID 集合
            val holidayTagIdSets = ids.map { holidayId ->
                tagRepository.getTagIdsForHoliday(holidayId).toSet()
            }
            val totalCount = ids.size
            _batchTagItems.value = allTagsList.map { tag ->
                val matchCount = holidayTagIdSets.count { tag.id in it }
                val state = when (matchCount) {
                    0 -> BatchTagState.None
                    totalCount -> BatchTagState.All
                    else -> BatchTagState.Partial
                }
                BatchTagItem(tag = tag, state = state)
            }
        } catch (e: Exception) {
            Log.e(TAG, "loadBatchTagItems failed", e)
            errorFlow.emit(UiMessage.Resource(R.string.error_holiday_load_failed))
        }
    }

    /**
     * 应用批量标签变更
     *
     * 根据目标状态，批量关联或取消关联标签到选中的节假日。
     *
     * @param tagId 标签 ID
     * @param newState 目标状态
     */
    suspend fun applyBatchTagChange(tagId: Long, newState: BatchTagState) {
        val ids = _selectedIds.value.filter { it > 0 } // 排除虚拟节假日
        if (ids.isEmpty()) return
        try {
            when (newState) {
                BatchTagState.All, BatchTagState.Partial -> {
                    tagRepository.addTagToHolidays(ids, tagId)
                    errorFlow.emit(UiMessage.Resource(R.string.batch_tag_associate_success))
                }
                BatchTagState.None -> {
                    tagRepository.removeTagFromHolidays(ids, tagId)
                    errorFlow.emit(UiMessage.Resource(R.string.batch_tag_dissociate_success))
                }
            }
            // 通知数据已变更
            onDataChanged()
            loadBatchTagItems()
        } catch (e: Exception) {
            Log.e(TAG, "applyBatchTagChange failed", e)
            errorFlow.emit(UiMessage.Resource(R.string.error_holiday_update_failed))
        }
    }
}
