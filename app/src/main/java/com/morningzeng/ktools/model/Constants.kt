package com.morningzeng.ktools.model

import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * @author Morning Zeng
 * @since 2025-03-12
 */
object Constants {

    const val DEFAULT_JUST_MY_SOCKS_HOST = "justmysocks6.net"

    object JustMySocks {
        val hostKey = stringPreferencesKey("just-my-socks-host")
        val serviceKey = stringPreferencesKey("service")
        val idKey = stringPreferencesKey("id")
    }

}