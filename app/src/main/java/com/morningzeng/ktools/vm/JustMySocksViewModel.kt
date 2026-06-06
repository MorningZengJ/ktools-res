package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.seal.UiMessage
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
 * 监听 DataStore 配置变更，自动触发带宽查询。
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

    private val _error = MutableSharedFlow<UiMessage>()
    val error: SharedFlow<UiMessage> = _error

    init {
        monitorConfigAndExecute()
    }

    /**
     * 监听 DataStore 配置变更，自动触发带宽查询
     */
    private fun monitorConfigAndExecute() {
        viewModelScope.launch {
            preferencesRepository.dataStore.data
                .map { prefs ->
                    JustMySocksConfigDTO(
                        host = prefs[Constants.JustMySocks.hostKey]
                            ?.ifBlank { Constants.DEFAULT_JUST_MY_SOCKS_HOST }
                            ?: Constants.DEFAULT_JUST_MY_SOCKS_HOST,
                        serviceId = prefs[Constants.JustMySocks.serviceKey] ?: "",
                        subscriptionId = prefs[Constants.JustMySocks.idKey] ?: ""
                    )
                }
                .distinctUntilChanged()
                .collect { config ->
                    _config.value = config
                    execute()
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
                if (currentConfig == null || currentConfig.serviceId.isBlank() || currentConfig.subscriptionId.isBlank()) {
                    _loadState.value = LoadState.FAILED
                    _error.emit(UiMessage.Resource(R.string.error_jms_config_missing))
                    return@launch
                }

                when (val result = repository.getBandwidth(currentConfig.serviceId, currentConfig.subscriptionId)) {
                    is OperationResult.Success -> {
                        _data.value = result.data
                        _loadState.value = LoadState.FINISH
                    }
                    is OperationResult.Error -> {
                        Log.e("JustMySocksVM", "execute failed: ${result.message}")
                        _loadState.value = LoadState.FAILED
                        val msg = if (result.errorRes != null) {
                            UiMessage.Resource(result.errorRes)
                        } else {
                            UiMessage.Raw(result.message)
                        }
                        _error.emit(msg)
                    }
                    is OperationResult.Loading -> {
                        // 不会到达
                    }
                }
            } catch (e: Exception) {
                Log.e("JustMySocksVM", "execute: ", e)
                _loadState.value = LoadState.FAILED
                e.message?.let { _error.emit(UiMessage.Raw(it)) }
            } finally {
                _refreshing.value = false
            }
        }
    }

    /**
     * 刷新数据（下拉刷新触发）
     */
    fun refresh() {
        _refreshing.value = true
        execute()
    }

    /**
     * 保存配置
     */
    fun saveConfig(host: String, service: String, id: String) {
        viewModelScope.launch {
            preferencesRepository.setJustMySocksConfig(host, service, id)
            // DataStore 变更会自动触发 monitorConfigAndExecute 中的 collect
        }
    }
}
