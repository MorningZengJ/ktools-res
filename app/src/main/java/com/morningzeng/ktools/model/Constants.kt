package com.morningzeng.ktools.model

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * 常量定义
 *
 * @author Morning Zeng
 * @since 2025-03-12
 */
object Constants {

    const val DEFAULT_JUST_MY_SOCKS_HOST = "justmysocks6.net"

    /**
     * 虚拟节假日 ID 偏移量
     */
    object VirtualHolidayIds {
        const val SOLAR_TERM_ID_OFFSET = 1000L
        const val FESTIVAL_ID_OFFSET = 2000L

        /** 判断是否为节气虚拟 ID */
        fun isSolarTerm(id: Long): Boolean = id <= -SOLAR_TERM_ID_OFFSET && id > -FESTIVAL_ID_OFFSET

        /** 判断是否为中国节日虚拟 ID */
        fun isChineseFestival(id: Long): Boolean = id <= -FESTIVAL_ID_OFFSET
    }

    object JustMySocks {
        val hostKey = stringPreferencesKey("just-my-socks-host")
        val serviceKey = stringPreferencesKey("service")
        val idKey = stringPreferencesKey("id")
    }

    object Settings {
        val themeModeKey = stringPreferencesKey("theme_mode")
        val dynamicColorKey = booleanPreferencesKey("dynamic_color")
        val themePresetKey = stringPreferencesKey("theme_preset")
        val customColorKey = intPreferencesKey("custom_color")
        val glassEffectKey = booleanPreferencesKey("glass_effect")
        val showSolarTermsKey = booleanPreferencesKey("show_solar_terms")
        val showChineseFestivalsKey = booleanPreferencesKey("show_chinese_festivals")
        val solarTermTagIdsKey = stringPreferencesKey("solar_term_tag_ids")
        val chineseFestivalTagIdsKey = stringPreferencesKey("chinese_festival_tag_ids")
        val lastNotificationDateKey = stringPreferencesKey("last_notification_date")
        val reminderHourKey = intPreferencesKey("reminder_hour")
        val advanceDaysKey = intPreferencesKey("advance_days")
    }

    object Sync {
        val deviceIdKey = stringPreferencesKey("sync_device_id")
        val deviceNameKey = stringPreferencesKey("sync_device_name")
    }

    object Profile {
        val nicknameKey = stringPreferencesKey("profile_nickname")
        val emailKey = stringPreferencesKey("profile_email")
        val signatureKey = stringPreferencesKey("profile_signature")
        val avatarUriKey = stringPreferencesKey("profile_avatar_uri")
    }

    /**
     * 应用传输相关常量
     */
    object AppTransfer {
        /** 协议消息类型：应用传输元数据 */
        const val MSG_TYPE_APP_TRANSFER: Byte = 0x02

        /** 传输缓冲区大小 */
        const val TRANSFER_BUFFER_SIZE = 8192

        /** APK 临时存储目录 */
        const val APK_TRANSFER_DIR = "apk_transfer"
    }
}
