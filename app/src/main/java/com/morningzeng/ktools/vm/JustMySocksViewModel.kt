package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.di.annotations.JustMySocksRetrofit
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.dto.JustMySocksDTO
import com.morningzeng.ktools.retrofit.JustMySocksService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import javax.inject.Inject

/**
 * @author Morning Zeng
 * @since 2025-03-12
 */
@HiltViewModel
class JustMySocksViewModel @Inject constructor(
    application: Application,
    private val dataStore: DataStore<Preferences>,
    @JustMySocksRetrofit private val retrofit: Retrofit
) :
    AndroidViewModel(application) {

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

    // 用于传递错误信息的 SharedFlow
    private val _error = MutableSharedFlow<String>()
    val error: SharedFlow<String> = _error

    init {
        viewModelScope.launch {
            val host = dataStore.data.first()[Constants.JustMySocks.hostKey]
                ?.ifBlank { Constants.DEFAULT_JUST_MY_SOCKS_HOST }
                ?: Constants.DEFAULT_JUST_MY_SOCKS_HOST
            val service = dataStore.data.first()[Constants.JustMySocks.serviceKey] ?: ""
            val id = dataStore.data.first()[Constants.JustMySocks.idKey] ?: ""
            _config.value = JustMySocksConfigDTO(host, service, id)
            execute()
        }
    }

    fun execute() {
        _loadState.value = LoadState.LOADING
        viewModelScope.launch {
            try {
                val config = _config.value!!
                if (config.service.isBlank() || config.id.isBlank()) {
                    delay(100)
                    throw IllegalArgumentException("service or id is blank")
                }
                val client = retrofit.create(JustMySocksService::class.java)
                val response = client.search(config.service, config.id)

                response.body()?.let { _data.value = it }
                _loadState.value = LoadState.FINISH
            } catch (e: Exception) {
                Log.e("TAG", "searchJustMySocks: ", e)
                _loadState.value = LoadState.FAILED
                e.message?.let { _error.emit(it) }
            } finally {
                _refreshing.value = false
            }
        }
    }

    fun refresh() {
        _refreshing.value = true
        execute()
    }

    fun triggerRefresh() {
        viewModelScope.launch {
            _refreshTrigger.emit(Unit)
        }
    }

}