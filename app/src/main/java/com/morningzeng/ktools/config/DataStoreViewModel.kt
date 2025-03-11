package com.morningzeng.ktools.config

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * @author Morning Zeng
 * @since 2025-03-10
 */

class DataStoreViewModel @Inject constructor(private val dataStore: DataStore<Preferences>) :
    ViewModel() {
    private val key = stringPreferencesKey("")

    val stringFlow: Flow<String?> = dataStore.data.map { it[key] }

    fun updateString(value: String) {
        viewModelScope.launch {
            dataStore.edit { it[key] = value }
        }
    }
}