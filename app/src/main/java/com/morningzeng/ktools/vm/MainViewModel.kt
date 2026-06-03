package com.morningzeng.ktools.vm

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.morningzeng.ktools.service.TopBarTitleData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(application: Application) : AndroidViewModel(application) {

    private var _navController: NavHostController? = null
    val topBarTitle = mutableStateOf("")

    /** TopBar 双行标题数据 */
    val topBarTitleData = mutableStateOf(TopBarTitleData(""))

    private val _currentRoute = MutableStateFlow<String?>(null)
    val currentRoute: StateFlow<String?> = _currentRoute.asStateFlow()

    fun modifyTopBarTitle(title: String) {
        topBarTitle.value = title
    }

    fun modifyTopBarTitleData(data: TopBarTitleData) {
        topBarTitleData.value = data
    }

    fun updateCurrentRoute(route: String?) {
        _currentRoute.value = route
    }

    @Composable
    fun navController(): NavHostController {
        if (_navController == null) {
            _navController = rememberNavController()
        }
        return _navController!!
    }

}