package com.morningzeng.ktools.model

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * 常量定义
 *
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

    object Settings {
        val themeModeKey = stringPreferencesKey("theme_mode")
        val dynamicColorKey = booleanPreferencesKey("dynamic_color")
        val showSolarTermsKey = booleanPreferencesKey("show_solar_terms")
        val showChineseFestivalsKey = booleanPreferencesKey("show_chinese_festivals")
        val solarTermTagIdsKey = stringPreferencesKey("solar_term_tag_ids")
        val chineseFestivalTagIdsKey = stringPreferencesKey("chinese_festival_tag_ids")
    }

    object Sync {
        val deviceIdKey = stringPreferencesKey("sync_device_id")
        val deviceNameKey = stringPreferencesKey("sync_device_name")
    }
}
