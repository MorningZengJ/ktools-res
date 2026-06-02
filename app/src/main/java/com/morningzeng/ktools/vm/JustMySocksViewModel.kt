package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.dto.JustMySocksDTO
import com.morningzeng.ktools.service.repository.JustMySocksRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * JustMySocks ViewModel
 *
 * @author Morning Zeng
 * @since 2025-03-12
 */
@HiltViewModel
class JustMySocksViewModel @Inject constructor(
    application: Application,
    private val dataStore: DataStore<Preferences>,
    private val repository: JustMySocksRepository
) : AndroidViewModel(application) {

    private val _data = MutableStateFlow(JustMySocksDTO())
    val data: StateFlow<JustMySocksDTO> = _data

    private val _config = MutableStateFlow<JustMySocksConfigDTO?>(null)
    val config: StateFlow<JustMySocksConfigDTO?> = _config

    private val _loadState = MutableStateFlow(LoadState.LOADING)
    val loadState: StateFlow<LoadState> = _loadState

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing

    private val _refreshTrigger = MutableSharedFlow<Unit>()
    val refreshTrigger: SharedFlow<Unit> = _refreshTrigger.asSharedFlow()

    private val _error = MutableSharedFlow<String>()
    val error: SharedFlow<String> = _error

    init {
        loadConfigAndExecute()
    }

    /**
     * 加载配置并执行请求
     * 优化：一次性读取所有 DataStore 配置
     */
    private fun loadConfigAndExecute() {
        viewModelScope.launch {
            try {
                // 一次性读取所有配置
                val preferences = dataStore.data.first()
                val host = preferences[Constants.JustMySocks.hostKey]
                    ?.ifBlank { Constants.DEFAULT_JUST_MY_SOCKS_HOST }
                    ?: Constants.DEFAULT_JUST_MY_SOCKS_HOST
                val service = preferences[Constants.JustMySocks.serviceKey] ?: ""
                val id = preferences[Constants.JustMySocks.idKey] ?: ""

                _config.value = JustMySocksConfigDTO(host, service, id)
                execute()
            } catch (e: Exception) {
                Log.e("JustMySocksVM", "loadConfigAndExecute: ", e)
                _loadState.value = LoadState.FAILED
                e.message?.let { _error.emit(it) }
            }
        }
    }

    /**
     * 执行带宽查询
     */
    fun execute() {
        _loadState.value = LoadState.LOADING
        viewModelScope.launch {
            try {
                val currentConfig = _config.value
                if (currentConfig == null || currentConfig.service.isBlank() || currentConfig.id.isBlank()) {
                    throw IllegalArgumentException("service or id is blank")
                }
                val response = repository.getBandwidth(currentConfig.service, currentConfig.id)

                response.body()?.let { _data.value = it }
                _loadState.value = LoadState.FINISH
            } catch (e: Exception) {
                Log.e("JustMySocksVM", "execute: ", e)
                _loadState.value = LoadState.FAILED
                e.message?.let { _error.emit(it) }
            } finally {
                _refreshing.value = false
            }
        }
    }

    /**
     * 刷新数据
     */
    fun refresh() {
        _refreshing.value = true
        loadConfigAndExecute()
    }

    /**
     * 触发刷新（供编辑页面使用）
     */
    fun triggerRefresh() {
        viewModelScope.launch {
            _refreshTrigger.emit(Unit)
        }
    }
}
