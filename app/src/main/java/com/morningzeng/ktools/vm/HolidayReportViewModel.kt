package com.morningzeng.ktools.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.HolidayReportData
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.TagRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 节假日报表 ViewModel
 *
 * 管理报表数据加载、标签筛选状态。
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@HiltViewModel
class HolidayReportViewModel @Inject constructor(
    private val holidayRepository: HolidayRepository,
    private val tagRepository: TagRepository,
) : ViewModel() {

    private val _reportData = MutableStateFlow(HolidayReportData())
    val reportData: StateFlow<HolidayReportData> = _reportData.asStateFlow()

    private val _allTags = MutableStateFlow<List<HolidayTag>>(emptyList())
    val allTags: StateFlow<List<HolidayTag>> = _allTags.asStateFlow()

    private val _selectedTagIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedTagIds: StateFlow<Set<Long>> = _selectedTagIds.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    /** 是否正在筛选（有标签被选中） */
    val isFiltering: StateFlow<Boolean> = _selectedTagIds
        .combine(MutableStateFlow(Unit)) { ids, _ -> ids.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        loadTags()
        loadReportData()
    }

    /**
     * 加载所有标签
     */
    private fun loadTags() {
        viewModelScope.launch {
            _allTags.value = tagRepository.getAllTagsSync()
        }
    }

    /**
     * 加载报表数据
     */
    private fun loadReportData() {
        viewModelScope.launch {
            _loading.value = true
            try {
                val tagIds = _selectedTagIds.value
                _reportData.value = if (tagIds.isEmpty()) {
                    holidayRepository.getReportData()
                } else {
                    holidayRepository.getReportDataByTagIds(tagIds)
                }
            } finally {
                _loading.value = false
            }
        }
    }

    /**
     * 切换标签选中状态
     */
    fun toggleTag(tagId: Long) {
        val current = _selectedTagIds.value.toMutableSet()
        if (current.contains(tagId)) {
            current.remove(tagId)
        } else {
            current.add(tagId)
        }
        _selectedTagIds.value = current
        loadReportData()
    }

    /**
     * 清除标签筛选
     */
    fun clearTagFilter() {
        _selectedTagIds.value = emptySet()
        loadReportData()
    }

    /**
     * 刷新数据
     */
    fun refresh() {
        loadTags()
        loadReportData()
    }
}
