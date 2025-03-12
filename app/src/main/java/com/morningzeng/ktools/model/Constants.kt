package com.morningzeng.ktools.model

import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * @author Morning Zeng
 * @since 2025-03-12
 */
object Constants {


    object JustMySocks {
        val justMySocksHostKey = stringPreferencesKey("just-my-socks-host")
        val serviceKey = stringPreferencesKey("service")
        val idKey = stringPreferencesKey("id")
    }

}