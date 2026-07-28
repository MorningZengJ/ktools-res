package com.morningzeng.ktools.model

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * 常量定义
 *
 * @author Morning Zeng
 * @since 2025-03-12
 */
object Constants {

    // 注意：DataStore 使用此名称生成 .preferences_pb 文件，
    // KeyStoreManager 的 EncryptedSharedPreferences 使用相同名称生成 .xml 文件，两者不冲突
    /** DataStore 偏好文件名 */
    const val DATASTORE_NAME = "k_tools_preference"

    /** 数据库文件名 */
    const val DATABASE_NAME = "k_tools"

    /** SQLCipher 原生库名 */
    const val SQLCIPHER_LIBRARY_NAME = "sqlcipher"

    const val DEFAULT_JUST_MY_SOCKS_HOST = "justmysocks6.net"

    /** JSON MIME 类型 */
    const val MIME_TYPE_JSON = "application/json"

    /** 网络请求超时（秒） */
    object Network {
        const val CONNECT_TIMEOUT_SECONDS = 15L
        const val READ_TIMEOUT_SECONDS = 15L
        const val WRITE_TIMEOUT_SECONDS = 15L
        const val TEST_CONNECT_TIMEOUT_SECONDS = 10L
        const val TEST_READ_TIMEOUT_SECONDS = 10L
        const val TMDB_CONNECT_TIMEOUT_SECONDS = 30L
        const val TMDB_READ_TIMEOUT_SECONDS = 30L
        const val TMDB_WRITE_TIMEOUT_SECONDS = 30L
    }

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
        val watchlistDisplayModeKey = stringPreferencesKey("watchlist_display_mode")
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
     * AI 服务配置相关常量
     */
    object AI {
        /** EncryptedSharedPreferences 文件名 */
        const val PREF_NAME = "k_tools_ai_keys"

        /** AI 功能启用状态 */
        val enabledKey = booleanPreferencesKey("ai_enabled")

        /** 自动选择最优服务 */
        val autoSelectKey = booleanPreferencesKey("ai_auto_select")

        /** 测试间隔（小时） */
        val testIntervalKey = longPreferencesKey("ai_test_interval_hours")

        /** 已配置的服务列表（JSON 序列化） */
        val configsKey = stringPreferencesKey("ai_configs")

        /** 已缓存的模型列表（JSON 序列化，Map<ProviderName, List<ModelId>>） */
        val cachedModelsKey = stringPreferencesKey("ai_cached_models")
    }

    /**
     * 签到相关常量
     */
    object Checkin {
        /** API 基础地址 */
        const val BASE_URL = "https://spzz.100101.cn:13000/"

        /** 千刀点数转换为人民币的除数 */
        const val QUOTA_TO_RMB_DIVISOR = 500000L

        /** 将千刀 quota 值转换为人民币金额 */
        fun quotaToRmb(quota: Long): Double = quota.toDouble() / QUOTA_TO_RMB_DIVISOR
    }

    /**
     * 应用传输相关常量
     */
    object AppTransfer {
        /** 传输缓冲区大小 */
        const val TRANSFER_BUFFER_SIZE = 8192

        /** APK 临时存储目录（Download/KTools，与 DataExportService 保持一致） */
        const val APK_TRANSFER_DIR = "KTools"
    }

    object Tmdb {
        /** TMDB API v3 key — 用于 OAuth 登录流程，在 themoviedb.org/settings/api 申请 */
        const val API_KEY = "YOUR_TMDB_V3_API_KEY"

        /** OAuth 回调 URI scheme */
        const val AUTH_REDIRECT_SCHEME = "ktools"
        const val AUTH_REDIRECT_HOST = "tmdb-auth"
        val AUTH_REDIRECT_URI = "$AUTH_REDIRECT_SCHEME://$AUTH_REDIRECT_HOST"

        /** 用户授权 URL（get request_token 成功后跳转至此） */
        const val AUTH_APPROVE_URL = "https://www.themoviedb.org/auth/request_token_approve"

        val languageKey = stringPreferencesKey("tmdb_language")
        const val DEFAULT_LANGUAGE = "zh-CN"
        const val FALLBACK_LANGUAGE = "en-US"
    }

    /**
     * 应用更新相关常量
     */
    object Update {
        /** GitHub 仓库所有者 */
        const val REPO_OWNER = "MorningZengJ"

        /** GitHub 仓库名称（发版仓库） */
        const val REPO_NAME = "ktools-res"

        /** GitHub API 基础地址 */
        const val GITHUB_API_BASE_URL = "https://api.github.com/"

        /** APK 下载目录 */
        const val DOWNLOAD_DIR = "KTools/Updates"

        /** DataStore 键：上次检查更新时间 */
        val lastCheckTimeKey = longPreferencesKey("update_last_check_time")

        /** DataStore 键：跳过的版本 */
        val skippedVersionKey = stringPreferencesKey("update_skipped_version")
    }
}
