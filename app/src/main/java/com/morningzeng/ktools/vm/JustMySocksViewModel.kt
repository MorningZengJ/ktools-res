package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.dto.JustMySocksDTO
import com.morningzeng.ktools.model.seal.OperationResult
import com.morningzeng.ktools.service.repository.JustMySocksRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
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
    private val preferencesRepository: PreferencesRepository,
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
     */
    private fun loadConfigAndExecute() {
        viewModelScope.launch {
            try {
                val jmsConfig = preferencesRepository.getJustMySocksConfig()
                _config.value = JustMySocksConfigDTO(jmsConfig.host, jmsConfig.serviceId, jmsConfig.subscriptionId)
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
                    _loadState.value = LoadState.FAILED
                    _error.emit("请先配置 Service ID 和 Subscription ID")
                    return@launch
                }

                when (val result = repository.getBandwidth(currentConfig.service, currentConfig.id)) {
                    is OperationResult.Success -> {
                        _data.value = result.data
                        _loadState.value = LoadState.FINISH
                    }
                    is OperationResult.Error -> {
                        Log.e("JustMySocksVM", "execute failed: ${result.message}")
                        _loadState.value = LoadState.FAILED
                        _error.emit(result.message)
                    }
                    is OperationResult.Loading -> {
                        // 不会到达
                    }
                }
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
     * 保存配置
     */
    fun saveConfig(host: String, service: String, id: String) {
        viewModelScope.launch {
            preferencesRepository.setJustMySocksConfig(host, service, id)
            _config.value = JustMySocksConfigDTO(host, service, id)
            _refreshTrigger.emit(Unit)
        }
    }
}
