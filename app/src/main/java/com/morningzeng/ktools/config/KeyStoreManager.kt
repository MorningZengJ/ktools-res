@file:Suppress("DEPRECATION")

package com.morningzeng.ktools.config

import android.content.Context
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * @author Morning Zeng
 * @since 2025-03-10
 */
object KeyStoreManager {
    private const val PREFERENCE_NAME = "k_tools_preference"
    private const val KEY_DATABASE_PASSPHRASE = "f8e11d07-1854-4394-a04b-7c2f281a9493"

    private fun getEncryptedSharedPreferences(context: Context) = EncryptedSharedPreferences.create(
        context, PREFERENCE_NAME,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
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
}