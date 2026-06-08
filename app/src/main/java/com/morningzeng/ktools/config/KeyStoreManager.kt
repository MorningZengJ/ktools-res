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
    private const val PREFERENCE_NAME = "k_tools_preference"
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
}