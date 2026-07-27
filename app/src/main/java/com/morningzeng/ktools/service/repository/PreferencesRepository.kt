package com.morningzeng.ktools.service.repository

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.morningzeng.ktools.enums.ThemeMode
import com.morningzeng.ktools.enums.ThemePreset
import com.morningzeng.ktools.enums.WatchlistDisplayMode
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.notification.NotificationConstants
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
    internal val dataStore: DataStore<Preferences>
) {
    /**
     * 泛型读取辅助：从 DataStore 读取指定 key，异常时返回默认值
     */
    private suspend fun <T> read(key: Preferences.Key<T>, default: T): T = try {
        dataStore.data.first()[key] ?: default
    } catch (_: Exception) {
        default
    }

    /**
     * 泛型读取辅助（可空版本）
     */
    private suspend fun <T> readNullable(key: Preferences.Key<T>): T? = try {
        dataStore.data.first()[key]
    } catch (_: Exception) {
        null
    }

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
    suspend fun getDynamicColor(): Boolean =
        read(Constants.Settings.dynamicColorKey, false)

    /**
     * 设置是否启用动态取色
     */
    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Constants.Settings.dynamicColorKey] = enabled
        }
    }

    // ==================== 主题预设设置 ====================

    /**
     * 获取主题预设
     */
    suspend fun getThemePreset(): ThemePreset =
        ThemePreset.fromNameOrDefault(readNullable(Constants.Settings.themePresetKey))

    /**
     * 设置主题预设
     */
    suspend fun setThemePreset(preset: ThemePreset) {
        dataStore.edit { preferences ->
            preferences[Constants.Settings.themePresetKey] = preset.name
        }
    }

    // ==================== 自定义主题色设置 ====================

    /**
     * 获取自定义主题色（ARGB int），null 表示未设置
     */
    suspend fun getCustomColor(): Color? {
        val value = readNullable(Constants.Settings.customColorKey) ?: return null
        return Color(value)
    }

    /**
     * 设置自定义主题色
     */
    suspend fun setCustomColor(color: Color?) {
        dataStore.edit { preferences ->
            if (color != null) {
                preferences[Constants.Settings.customColorKey] = color.toArgb()
            } else {
                preferences.remove(Constants.Settings.customColorKey)
            }
        }
    }

    // ==================== 毛玻璃效果设置 ====================

    /**
     * 获取是否启用毛玻璃效果
     */
    suspend fun getGlassEffect(): Boolean =
        read(Constants.Settings.glassEffectKey, true)

    /**
     * 设置是否启用毛玻璃效果
     */
    suspend fun setGlassEffect(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Constants.Settings.glassEffectKey] = enabled
        }
    }

    // ==================== 节气显示设置 ====================

    /**
     * 获取是否显示24节气
     */
    suspend fun getShowSolarTerms(): Boolean =
        read(Constants.Settings.showSolarTermsKey, false)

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
    suspend fun getShowChineseFestivals(): Boolean =
        read(Constants.Settings.showChineseFestivalsKey, false)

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
    suspend fun getSolarTermTagIds(): List<Long> =
        parseTagIds(readNullable(Constants.Settings.solarTermTagIdsKey))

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
    suspend fun getChineseFestivalTagIds(): List<Long> =
        parseTagIds(readNullable(Constants.Settings.chineseFestivalTagIdsKey))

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
    suspend fun getJustMySocksHost(): String =
        read(Constants.JustMySocks.hostKey, Constants.DEFAULT_JUST_MY_SOCKS_HOST)
            .ifBlank { Constants.DEFAULT_JUST_MY_SOCKS_HOST }

    /**
     * 获取 JustMySocks 配置
     */
    suspend fun getJustMySocksConfig(): JustMySocksConfigDTO {
        return try {
            val preferences = dataStore.data.first()
            JustMySocksConfigDTO(
                host = preferences[Constants.JustMySocks.hostKey]
                    ?.ifBlank { Constants.DEFAULT_JUST_MY_SOCKS_HOST }
                    ?: Constants.DEFAULT_JUST_MY_SOCKS_HOST,
                serviceId = preferences[Constants.JustMySocks.serviceKey] ?: "",
                subscriptionId = preferences[Constants.JustMySocks.idKey] ?: ""
            )
        } catch (e: Exception) {
            JustMySocksConfigDTO()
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

    // ==================== 影视清单显示模式 ====================

    /**
     * 获取影视清单显示模式
     */
    suspend fun getWatchlistDisplayMode(): WatchlistDisplayMode {
        return try {
            val modeName = readNullable(Constants.Settings.watchlistDisplayModeKey)
            if (modeName != null) {
                WatchlistDisplayMode.valueOf(modeName)
            } else {
                WatchlistDisplayMode.LIST
            }
        } catch (e: Exception) {
            WatchlistDisplayMode.LIST
        }
    }

    /**
     * 设置影视清单显示模式
     */
    suspend fun setWatchlistDisplayMode(mode: WatchlistDisplayMode) {
        dataStore.edit { preferences ->
            preferences[Constants.Settings.watchlistDisplayModeKey] = mode.name
        }
    }

    /**
     * 影视清单显示模式 Flow
     */
    fun watchlistDisplayModeFlow(): Flow<WatchlistDisplayMode> {
        return dataStore.data.map { preferences ->
            try {
                val modeName = preferences[Constants.Settings.watchlistDisplayModeKey]
                if (modeName != null) {
                    WatchlistDisplayMode.valueOf(modeName)
                } else {
                    WatchlistDisplayMode.LIST
                }
            } catch (e: Exception) {
                WatchlistDisplayMode.LIST
            }
        }
    }

    // ==================== 通知设置 ====================

    /**
     * 获取上次通知日期
     */
    suspend fun getLastNotificationDate(): String? =
        readNullable(Constants.Settings.lastNotificationDateKey)

    /**
     * 设置上次通知日期
     */
    suspend fun setLastNotificationDate(date: String) {
        dataStore.edit { it[Constants.Settings.lastNotificationDateKey] = date }
    }

    /**
     * 清除上次通知日期
     */
    suspend fun clearLastNotificationDate() {
        dataStore.edit { it.remove(Constants.Settings.lastNotificationDateKey) }
    }

    /**
     * 获取提醒小时
     */
    suspend fun getReminderHour(): Int =
        read(Constants.Settings.reminderHourKey, NotificationConstants.DEFAULT_HOUR)

    /**
     * 设置提醒小时
     */
    suspend fun setReminderHour(hour: Int) {
        dataStore.edit { it[Constants.Settings.reminderHourKey] = hour }
    }

    /**
     * 获取提前提醒天数
     */
    suspend fun getAdvanceDays(): Int =
        read(Constants.Settings.advanceDaysKey, NotificationConstants.DEFAULT_ADVANCE_DAYS)

    /**
     * 设置提前提醒天数
     */
    suspend fun setAdvanceDays(days: Int) {
        dataStore.edit { it[Constants.Settings.advanceDaysKey] = days }
    }

    /**
     * 设置 TMDB 界面语言
     */
    suspend fun setTmdbLanguage(language: String) {
        dataStore.edit { it[Constants.Tmdb.languageKey] = language }
    }

    // ==================== 个人信息 ====================

    /**
     * 个人信息 Flow
     */
    val profileData: Flow<ProfileData> = dataStore.data.map { prefs ->
        ProfileData(
            nickname = prefs[Constants.Profile.nicknameKey] ?: "",
            email = prefs[Constants.Profile.emailKey] ?: "",
            signature = prefs[Constants.Profile.signatureKey] ?: "",
            avatarUri = prefs[Constants.Profile.avatarUriKey]
        )
    }

    /**
     * 设置昵称
     */
    suspend fun updateNickname(value: String) {
        dataStore.edit { it[Constants.Profile.nicknameKey] = value }
    }

    /**
     * 设置邮箱
     */
    suspend fun updateEmail(value: String) {
        dataStore.edit { it[Constants.Profile.emailKey] = value }
    }

    /**
     * 设置个性签名
     */
    suspend fun updateSignature(value: String) {
        dataStore.edit { it[Constants.Profile.signatureKey] = value }
    }

    /**
     * 设置头像 URI
     */
    suspend fun updateAvatarUri(value: String?) {
        dataStore.edit {
            if (value != null) {
                it[Constants.Profile.avatarUriKey] = value
            } else {
                it.remove(Constants.Profile.avatarUriKey)
            }
        }
    }
}
