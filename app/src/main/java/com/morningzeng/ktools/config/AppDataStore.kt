package com.morningzeng.ktools.config

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/**
 * 应用级 DataStore 定义
 *
 * 将 DataStore 委托定义在独立文件中，而非 DI 模块内部，
 * 符合惯例且便于管理。
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "k_tools_preference")
