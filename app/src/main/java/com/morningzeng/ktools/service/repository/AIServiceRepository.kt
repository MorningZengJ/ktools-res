package com.morningzeng.ktools.service.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.morningzeng.ktools.config.KeyStoreManager
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AI 服务配置 Repository
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Singleton
class AIServiceRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dataStore: DataStore<Preferences>,
    private val moshi: Moshi
) {
    private val configsListAdapter = moshi.adapter<List<AIServiceConfigDTO>>(
        Types.newParameterizedType(List::class.java, AIServiceConfigDTO::class.java)
    )

    private val cachedModelsAdapter = moshi.adapter<Map<String, List<String>>>(
        Types.newParameterizedType(
            Map::class.java,
            String::class.java,
            Types.newParameterizedType(List::class.java, String::class.java)
        )
    )

    // ==================== 配置列表 ====================

    /**
     * AI 服务配置列表 Flow
     */
    val configs: Flow<List<AIServiceConfigDTO>> = dataStore.data.map { prefs ->
        parseConfigs(prefs[Constants.AI.configsKey])
    }

    /**
     * AI 功能启用状态 Flow
     */
    val isEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Constants.AI.enabledKey] ?: false
    }

    /**
     * 自动选择最优服务 Flow
     */
    val autoSelect: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Constants.AI.autoSelectKey] ?: true
    }

    /**
     * 获取当前配置列表（非 Flow）
     */
    suspend fun getConfigs(): List<AIServiceConfigDTO> {
        val prefs = dataStore.data.first()
        return parseConfigs(prefs[Constants.AI.configsKey])
    }

    /**
     * 添加服务配置
     */
    suspend fun addConfig(config: AIServiceConfigDTO) {
        val current = getConfigs().toMutableList()
        // 检查是否已存在
        if (current.any { it.provider == config.provider }) return
        current.add(config.copy(priority = current.size))
        saveConfigs(current)
    }

    /**
     * 更新服务配置
     */
    suspend fun updateConfig(config: AIServiceConfigDTO) {
        val current = getConfigs().toMutableList()
        val index = current.indexOfFirst { it.provider == config.provider }
        if (index >= 0) {
            current[index] = config
            saveConfigs(current)
        }
    }

    /**
     * 删除服务配置
     */
    suspend fun deleteConfig(provider: AIProvider) {
        val current = getConfigs().toMutableList()
        current.removeAll { it.provider == provider }
        // 重新排列优先级
        current.forEachIndexed { index, config ->
            current[index] = config.copy(priority = index)
        }
        saveConfigs(current)
        KeyStoreManager.deleteAIKey(context, provider)
    }

    /**
     * 重新排序配置
     */
    suspend fun reorderConfigs(orderedProviders: List<AIProvider>) {
        val current = getConfigs()
        val reordered = orderedProviders.mapIndexed { index, provider ->
            val config = current.first { it.provider == provider }
            config.copy(priority = index)
        }
        saveConfigs(reordered)
    }

    /**
     * 更新测试结果
     */
    suspend fun updateTestResult(provider: AIProvider, success: Boolean) {
        val current = getConfigs().toMutableList()
        val index = current.indexOfFirst { it.provider == provider }
        if (index >= 0) {
            current[index] = current[index].copy(
                lastTestTime = System.currentTimeMillis(),
                lastTestResult = success
            )
            saveConfigs(current)
        }
    }

    // ==================== API Key 管理 ====================

    /**
     * 保存 API Key
     */
    fun saveKey(provider: AIProvider, key: String) {
        KeyStoreManager.saveAIKey(context, provider, key)
    }

    /**
     * 获取 API Key
     */
    fun getKey(provider: AIProvider): String? {
        return KeyStoreManager.getAIKey(context, provider)
    }

    /**
     * 删除 API Key
     */
    fun deleteKey(provider: AIProvider) {
        KeyStoreManager.deleteAIKey(context, provider)
    }

    // ==================== 启用状态 ====================

    /**
     * 设置 AI 功能启用状态
     */
    suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Constants.AI.enabledKey] = enabled
        }
    }

    /**
     * 设置自动选择
     */
    suspend fun setAutoSelect(autoSelect: Boolean) {
        dataStore.edit { prefs ->
            prefs[Constants.AI.autoSelectKey] = autoSelect
        }
    }

    // ==================== 模型缓存 ====================

    /**
     * 获取指定服务商的缓存模型列表
     */
    suspend fun getCachedModels(provider: AIProvider): List<String> {
        val prefs = dataStore.data.first()
        val allCached = parseCachedModels(prefs[Constants.AI.cachedModelsKey])
        return allCached[provider.name] ?: emptyList()
    }

    /**
     * 缓存指定服务商的模型列表
     */
    suspend fun saveCachedModels(provider: AIProvider, models: List<String>) {
        dataStore.edit { prefs ->
            val allCached = parseCachedModels(prefs[Constants.AI.cachedModelsKey]).toMutableMap()
            allCached[provider.name] = models
            prefs[Constants.AI.cachedModelsKey] = cachedModelsAdapter.toJson(allCached)
        }
    }

    /**
     * 获取最优可用服务配置
     */
    suspend fun getBestAvailable(): AIServiceConfigDTO? {
        return getConfigs()
            .filter { it.isEnabled && it.lastTestResult }
            .minByOrNull { it.priority }
    }

    // ==================== 内部方法 ====================

    private suspend fun saveConfigs(configs: List<AIServiceConfigDTO>) {
        dataStore.edit { prefs ->
            prefs[Constants.AI.configsKey] = configsListAdapter.toJson(configs)
        }
    }

    private fun parseConfigs(json: String?): List<AIServiceConfigDTO> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            configsListAdapter.fromJson(json) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseCachedModels(json: String?): Map<String, List<String>> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            cachedModelsAdapter.fromJson(json) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
