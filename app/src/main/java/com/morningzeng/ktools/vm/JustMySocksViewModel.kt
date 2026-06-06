package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.entity.JustMySocksHistory
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.dto.JustMySocksDTO
import com.morningzeng.ktools.model.seal.OperationResult
import com.morningzeng.ktools.service.repository.JustMySocksHistoryRepository
import com.morningzeng.ktools.service.repository.JustMySocksRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * JustMySocks ViewModel
 *
 * 监听 DataStore 配置变更，优先展示缓存数据，再请求 API 更新。
 *
 * @author Morning Zeng
 * @since 2025-03-12
 */
@HiltViewModel
class JustMySocksViewModel @Inject constructor(
    application: Application,
    private val preferencesRepository: PreferencesRepository,
    private val repository: JustMySocksRepository,
    private val historyRepository: JustMySocksHistoryRepository
) : AndroidViewModel(application) {

    private val _data = MutableStateFlow(JustMySocksDTO())
    val data: StateFlow<JustMySocksDTO> = _data

    private val _config = MutableStateFlow<JustMySocksConfigDTO?>(null)
    val config: StateFlow<JustMySocksConfigDTO?> = _config

    private val _loadState = MutableStateFlow(LoadState.LOADING)
    val loadState: StateFlow<LoadState> = _loadState

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing

    private val _history = MutableStateFlow<List<JustMySocksHistory>>(emptyList())
    val history: StateFlow<List<JustMySocksHistory>> = _history

    private val _isFromCache = MutableStateFlow(false)
    val isFromCache: StateFlow<Boolean> = _isFromCache

    private val _error = MutableSharedFlow<UiMessage>()
    val error: SharedFlow<UiMessage> = _error

    /** 历史记录收集 Job，配置变更时取消重建 */
    private var historyJob: Job? = null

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
                    loadFromCache(config)
                    execute()
                }
        }
    }

    /**
     * 从 Room 加载最新缓存数据，立即展示
     */
    private fun loadFromCache(config: JustMySocksConfigDTO) {
        if (config.serviceId.isBlank() || config.subscriptionId.isBlank()) return

        // 取消上一次的历史记录收集
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            try {
                val latest = historyRepository.getLatest(config.serviceId, config.subscriptionId)
                if (latest != null) {
                    _data.value = historyRepository.toDTO(latest)
                    _isFromCache.value = true
                    _loadState.value = LoadState.FINISH
                }
                // 持续收集历史记录列表
                historyRepository.getHistory(config.serviceId, config.subscriptionId)
                    .collect { list ->
                        _history.value = list
                    }
            } catch (e: Exception) {
                Log.e("JustMySocksVM", "loadFromCache: ", e)
            }
        }
    }

    /**
     * 执行带宽查询
     */
    fun execute() {
        if (!_isFromCache.value) {
            _loadState.value = LoadState.LOADING
        }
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
                        _isFromCache.value = false
                        _loadState.value = LoadState.FINISH
                        // 持久化到 Room
                        historyRepository.save(result.data, currentConfig.serviceId, currentConfig.subscriptionId)
                    }
                    is OperationResult.Error -> {
                        Log.e("JustMySocksVM", "execute failed: ${result.message}")
                        // 如果已有缓存数据，不覆盖为 FAILED
                        if (!_isFromCache.value) {
                            _loadState.value = LoadState.FAILED
                        }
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
                if (!_isFromCache.value) {
                    _loadState.value = LoadState.FAILED
                }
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
