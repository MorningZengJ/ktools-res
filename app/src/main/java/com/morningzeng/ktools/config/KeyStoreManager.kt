@file:Suppress("DEPRECATION")

package com.morningzeng.ktools.config

import android.content.Context
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.model.Constants
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * 加密存储管理器
 *
 * @author Morning Zeng
 * @since 2025-03-10
 */
object KeyStoreManager {
    // 注意：此文件名与 DataStore 的 DATASTORE_NAME 相同，但实际不冲突：
    // EncryptedSharedPreferences 生成 .xml 文件，DataStore 生成 .preferences_pb 文件
    private const val PREFERENCE_NAME = "k_tools_preference"
    // 以下 UUID 是 EncryptedSharedPreferences 的存储键名（非密码），
    // 用于保存随机生成的数据密码。更改此值会导致现有用户丢失数据库密钥。
    private const val KEY_DATABASE_PASSPHRASE = "f8e11d07-1854-4394-a04b-7c2f281a9493"

    private fun createMasterKey(context: Context) =
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()

    private fun getEncryptedSharedPreferences(context: Context) = EncryptedSharedPreferences.create(
        context, PREFERENCE_NAME,
        createMasterKey(context),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    @OptIn(ExperimentalUuidApi::class)
    fun getDatabasePassphrase(context: Context): String {
        val prefs = getEncryptedSharedPreferences(context)
        var key = prefs.getString(KEY_DATABASE_PASSPHRASE, null)
        if (key == null) {
            key = Uuid.random().toString()
            prefs.edit { putString(KEY_DATABASE_PASSPHRASE, key) }
        }
        return key
    }

    // ==================== AI Key 管理 ====================

    /**
     * AI 服务专用加密存储（独立文件，与数据库密钥隔离）
     */
    private fun getAIEncryptedPreferences(context: Context) = EncryptedSharedPreferences.create(
        context, Constants.AI.PREF_NAME,
        createMasterKey(context),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    /**
     * 保存 AI 服务商 API Key
     */
    fun saveAIKey(context: Context, provider: AIProvider, key: String) {
        val prefs = getAIEncryptedPreferences(context)
        prefs.edit { putString(provider.name, key) }
    }

    /**
     * 获取 AI 服务商 API Key
     */
    fun getAIKey(context: Context, provider: AIProvider): String? {
        val prefs = getAIEncryptedPreferences(context)
        return prefs.getString(provider.name, null)
    }

    /**
     * 删除 AI 服务商 API Key
     */
    fun deleteAIKey(context: Context, provider: AIProvider) {
        val prefs = getAIEncryptedPreferences(context)
        prefs.edit { remove(provider.name) }
    }

    /**
     * 获取所有已保存的 AI Key（provider -> key）
     */
    fun getAllAIKeys(context: Context): Map<AIProvider, String> {
        val prefs = getAIEncryptedPreferences(context)
        return AIProvider.entries
            .mapNotNull { provider ->
                prefs.getString(provider.name, null)?.let { key -> provider to key }
            }
            .toMap()
    }

    // ==================== TMDB Token 管理 ====================

    private const val KEY_TMDB_TOKEN = "tmdb_bearer"
    private const val KEY_TMDB_API_KEY = "tmdb_api_key"
    private const val KEY_TMDB_V4_TOKEN = "tmdb_v4_read_token"

    /**
     * 保存 TMDB Bearer Token（v4 access token）
     */
    fun saveTmdbToken(context: Context, token: String) {
        val prefs = getAIEncryptedPreferences(context)
        prefs.edit { putString(KEY_TMDB_TOKEN, token) }
    }

    /**
     * 获取 TMDB Bearer Token
     */
    fun getTmdbToken(context: Context): String? {
        val prefs = getAIEncryptedPreferences(context)
        return prefs.getString(KEY_TMDB_TOKEN, null)
    }

    /**
     * 删除 TMDB Bearer Token
     */
    fun deleteTmdbToken(context: Context) {
        val prefs = getAIEncryptedPreferences(context)
        prefs.edit { remove(KEY_TMDB_TOKEN) }
    }

    /**
     * 保存 TMDB API Key（v3 key，用于 OAuth 登录）
     */
    fun saveTmdbApiKey(context: Context, key: String) {
        val prefs = getAIEncryptedPreferences(context)
        prefs.edit { putString(KEY_TMDB_API_KEY, key) }
    }

    /**
     * 获取 TMDB API Key
     */
    fun getTmdbApiKey(context: Context): String? {
        val prefs = getAIEncryptedPreferences(context)
        return prefs.getString(KEY_TMDB_API_KEY, null)
    }

    /**
     * 删除 TMDB API Key
     */
    fun deleteTmdbApiKey(context: Context) {
        val prefs = getAIEncryptedPreferences(context)
        prefs.edit { remove(KEY_TMDB_API_KEY) }
    }

    /**
     * 保存 TMDB v4 API Read Access Token（用于 v4 auth 端点的 Bearer 认证）
     */
    fun saveTmdbV4Token(context: Context, token: String) {
        val prefs = getAIEncryptedPreferences(context)
        prefs.edit { putString(KEY_TMDB_V4_TOKEN, token) }
    }

    /**
     * 获取 TMDB v4 API Read Access Token
     */
    fun getTmdbV4Token(context: Context): String? {
        val prefs = getAIEncryptedPreferences(context)
        return prefs.getString(KEY_TMDB_V4_TOKEN, null)
    }

    /**
     * 删除 TMDB v4 API Read Access Token
     */
    fun deleteTmdbV4Token(context: Context) {
        val prefs = getAIEncryptedPreferences(context)
        prefs.edit { remove(KEY_TMDB_V4_TOKEN) }
    }
}