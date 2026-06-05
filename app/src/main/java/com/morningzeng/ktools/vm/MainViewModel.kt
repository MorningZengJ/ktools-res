package com.morningzeng.ktools.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.morningzeng.ktools.model.TopBarTitleData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(application: Application) : AndroidViewModel(application) {

    private val _topBarTitle = MutableStateFlow("")
    val topBarTitle: StateFlow<String> = _topBarTitle.asStateFlow()

    private val _topBarTitleData = MutableStateFlow(TopBarTitleData(""))
    val topBarTitleData: StateFlow<TopBarTitleData> = _topBarTitleData.asStateFlow()

    private val _currentRoute = MutableStateFlow<String?>(null)
    val currentRoute: StateFlow<String?> = _currentRoute.asStateFlow()

    fun modifyTopBarTitle(title: String) {
        _topBarTitle.value = title
    }

    fun modifyTopBarTitleData(data: TopBarTitleData) {
        _topBarTitleData.value = data
    }

    fun updateCurrentRoute(route: String?) {
        _currentRoute.value = route
    }

}
