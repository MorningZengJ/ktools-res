package com.morningzeng.ktools.service.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.morningzeng.ktools.enums.ThemeMode
import com.morningzeng.ktools.model.Constants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 偏好设置 Repository
 * 统一管理所有 DataStore 读写，消除重复代码
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
@Singleton
class PreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    // ==================== 主题设置 ====================

    /**
     * 获取主题模式
     */
    suspend fun getThemeMode(): ThemeMode {
        return try {
            val preferences = dataStore.data.first()
            val themeModeName = preferences[Constants.Settings.themeModeKey]
                ?: ThemeMode.SYSTEM.name
            ThemeMode.valueOf(themeModeName)
        } catch (e: Exception) {
            ThemeMode.SYSTEM
        }
    }

    /**
     * 设置主题模式
     */
    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[Constants.Settings.themeModeKey] = mode.name
        }
    }

    /**
     * 主题模式 Flow
     */
    fun themeModeFlow(): Flow<ThemeMode> {
        return dataStore.data.map { preferences ->
            try {
                val themeModeName = preferences[Constants.Settings.themeModeKey]
                    ?: ThemeMode.SYSTEM.name
                ThemeMode.valueOf(themeModeName)
            } catch (e: Exception) {
                ThemeMode.SYSTEM
            }
        }
    }

    // ==================== 动态取色设置 ====================

    /**
     * 获取是否启用动态取色
     */
    suspend fun getDynamicColor(): Boolean {
        return try {
            val preferences = dataStore.data.first()
            preferences[Constants.Settings.dynamicColorKey] ?: false
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 设置是否启用动态取色
     */
    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Constants.Settings.dynamicColorKey] = enabled
        }
    }

    // ==================== 节气显示设置 ====================

    /**
     * 获取是否显示24节气
     */
    suspend fun getShowSolarTerms(): Boolean {
        return try {
            val preferences = dataStore.data.first()
            preferences[Constants.Settings.showSolarTermsKey] ?: false
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 设置是否显示24节气
     */
    suspend fun setShowSolarTerms(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Constants.Settings.showSolarTermsKey] = enabled
        }
    }

    // ==================== 中国节日显示设置 ====================

    /**
     * 获取是否显示中国节日
     */
    suspend fun getShowChineseFestivals(): Boolean {
        return try {
            val preferences = dataStore.data.first()
            preferences[Constants.Settings.showChineseFestivalsKey] ?: false
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 设置是否显示中国节日
     */
    suspend fun setShowChineseFestivals(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Constants.Settings.showChineseFestivalsKey] = enabled
        }
    }

    // ==================== 虚拟节假日标签设置 ====================

    /**
     * 获取节气关联的标签 ID 列表
     */
    suspend fun getSolarTermTagIds(): List<Long> {
        return try {
            val preferences = dataStore.data.first()
            parseTagIds(preferences[Constants.Settings.solarTermTagIdsKey])
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * 设置节气关联的标签 ID 列表
     */
    suspend fun setSolarTermTagIds(tagIds: List<Long>) {
        dataStore.edit { preferences ->
            preferences[Constants.Settings.solarTermTagIdsKey] = tagIds.joinToString(",")
        }
    }

    /**
     * 获取中国节日关联的标签 ID 列表
     */
    suspend fun getChineseFestivalTagIds(): List<Long> {
        return try {
            val preferences = dataStore.data.first()
            parseTagIds(preferences[Constants.Settings.chineseFestivalTagIdsKey])
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * 设置中国节日关联的标签 ID 列表
     */
    suspend fun setChineseFestivalTagIds(tagIds: List<Long>) {
        dataStore.edit { preferences ->
            preferences[Constants.Settings.chineseFestivalTagIdsKey] = tagIds.joinToString(",")
        }
    }

    /**
     * 解析逗号分隔的标签 ID 字符串
     */
    private fun parseTagIds(value: String?): List<Long> {
        if (value.isNullOrBlank()) return emptyList()
        return value.split(",").mapNotNull { it.trim().toLongOrNull() }
    }

    // ==================== JustMySocks 配置 ====================

    /**
     * 获取 JustMySocks host
     */
    suspend fun getJustMySocksHost(): String {
        return try {
            val preferences = dataStore.data.first()
            preferences[Constants.JustMySocks.hostKey]
                ?.ifBlank { Constants.DEFAULT_JUST_MY_SOCKS_HOST }
                ?: Constants.DEFAULT_JUST_MY_SOCKS_HOST
        } catch (e: Exception) {
            Constants.DEFAULT_JUST_MY_SOCKS_HOST
        }
    }

    /**
     * 获取 JustMySocks 配置
     */
    suspend fun getJustMySocksConfig(): JustMySocksConfig {
        return try {
            val preferences = dataStore.data.first()
            JustMySocksConfig(
                host = preferences[Constants.JustMySocks.hostKey]
                    ?.ifBlank { Constants.DEFAULT_JUST_MY_SOCKS_HOST }
                    ?: Constants.DEFAULT_JUST_MY_SOCKS_HOST,
                serviceId = preferences[Constants.JustMySocks.serviceKey] ?: "",
                subscriptionId = preferences[Constants.JustMySocks.idKey] ?: ""
            )
        } catch (e: Exception) {
            JustMySocksConfig(
                host = Constants.DEFAULT_JUST_MY_SOCKS_HOST,
                serviceId = "",
                subscriptionId = ""
            )
        }
    }

    /**
     * 设置 JustMySocks 配置
     */
    suspend fun setJustMySocksConfig(host: String, serviceId: String, subscriptionId: String) {
        dataStore.edit { preferences ->
            preferences[Constants.JustMySocks.hostKey] = host
            preferences[Constants.JustMySocks.serviceKey] = serviceId
            preferences[Constants.JustMySocks.idKey] = subscriptionId
        }
    }
}

/**
 * JustMySocks 配置数据类
 */
data class JustMySocksConfig(
    val host: String,
    val serviceId: String,
    val subscriptionId: String
)
