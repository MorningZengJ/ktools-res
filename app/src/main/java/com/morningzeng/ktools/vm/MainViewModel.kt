package com.morningzeng.ktools.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.model.TopBarTitleData
import com.morningzeng.ktools.service.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * 主 ViewModel，管理 TopBar 状态和全局数据
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    application: Application,
    preferencesRepository: PreferencesRepository
) : AndroidViewModel(application) {

    private val _topBarTitle = MutableStateFlow("")
    val topBarTitle: StateFlow<String> = _topBarTitle.asStateFlow()

    private val _topBarTitleData = MutableStateFlow(TopBarTitleData(""))
    val topBarTitleData: StateFlow<TopBarTitleData> = _topBarTitleData.asStateFlow()

    private val _currentRoute = MutableStateFlow<String?>(null)
    val currentRoute: StateFlow<String?> = _currentRoute.asStateFlow()

    /** 个人信息数据（供 AvatarMenu 使用） */
    val profileData: StateFlow<ProfileData> = preferencesRepository.profileData
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileData())

    /** TopBar 保存按钮回调（由 ProfileView 设置） */
    private val _topBarSaveCallback = MutableStateFlow<(() -> Unit)?>(null)
    val topBarSaveCallback: StateFlow<(() -> Unit)?> = _topBarSaveCallback.asStateFlow()

    fun modifyTopBarTitle(title: String) {
        _topBarTitle.value = title
    }

    fun modifyTopBarTitleData(data: TopBarTitleData) {
        _topBarTitleData.value = data
    }

    fun updateCurrentRoute(route: String?) {
        _currentRoute.value = route
    }

    /**
     * 设置 TopBar 保存按钮回调
     * @param callback null 表示不显示保存按钮
     */
    fun setTopBarSaveCallback(callback: (() -> Unit)?) {
        _topBarSaveCallback.value = callback
    }
}
