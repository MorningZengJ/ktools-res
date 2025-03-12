package com.morningzeng.ktools.vm

import android.app.Application
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.di.annotations.JustMySocksRetrofit
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.JustMySocksDTO
import com.morningzeng.ktools.retrofit.JustMySocksService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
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

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing

    // 用于传递错误信息的 SharedFlow
    private val _error = MutableSharedFlow<String>()
    val error: SharedFlow<String> = _error

    fun refresh() {
        _refreshing.value = true
        viewModelScope.launch {
            try {
                val service = dataStore.data.first()[Constants.JustMySocks.serviceKey]
                val id = dataStore.data.first()[Constants.JustMySocks.idKey]
                val client = retrofit.create(JustMySocksService::class.java)
                if (service == null || id == null) {
                    _error.emit("service or id is null")
                    return@launch
                }
                client.search(service, id)
            } catch (e: Exception) {
                e.message?.let { _error.emit(it) }
                e.printStackTrace()
            } finally {
                _refreshing.value = false
            }
        }
    }

}