package com.morningzeng.ktools.service

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.ThemeMode
import com.morningzeng.ktools.enums.ThemePreset
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.dto.BackupData
import com.morningzeng.ktools.model.dto.BackupSettings
import com.morningzeng.ktools.model.dto.ImportOptions
import com.morningzeng.ktools.model.entity.CheckinAuth
import com.morningzeng.ktools.model.entity.CheckinSite
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.entity.HolidayTagRelation
import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.service.repository.AIServiceRepository
import com.morningzeng.ktools.service.repository.CheckinRepository
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
import com.morningzeng.ktools.service.repository.WatchlistRepository
import com.morningzeng.ktools.utils.MoshiUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 数据导入服务
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Singleton
class DataImportService @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val holidayRepository: HolidayRepository,
    private val tagRepository: TagRepository,
    private val preferencesRepository: PreferencesRepository,
    private val checkinRepository: CheckinRepository,
    private val aiServiceRepository: AIServiceRepository,
    private val watchlistRepository: WatchlistRepository,
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        /** 最低支持的备份版本 */
        const val MIN_SUPPORTED_VERSION = 1

        /** 当前备份版本 */
        const val CURRENT_VERSION = 3
    }

    // ==================== 基础导入（兼容旧调用） ====================

    /**
     * 从 URI 导入数据（默认全量导入）
     */
    suspend fun importFromUri(uri: Uri): Result<ImportResult> {
        return importFromUri(uri, ImportOptions())
    }

    /**
     * 从 URI 读取 JSON 内容
     */
    private fun readJsonFromUri(uri: Uri): String {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException(context.getString(R.string.import_error_open_file))

        return BufferedReader(InputStreamReader(inputStream)).use { reader ->
            reader.readText()
        }
    }

    // ==================== 带选项的导入 ====================

    /**
     * 从 URI 导入数据（带选项）
     */
    suspend fun importFromUri(uri: Uri, options: ImportOptions): Result<ImportResult> {
        return try {
            val json = readJsonFromUri(uri)
            val backupData = MoshiUtils.fromJson<BackupData>(json)
                ?: return Result.failure(IllegalStateException(context.getString(R.string.import_error_parse)))

            if (backupData.version < MIN_SUPPORTED_VERSION) {
                return Result.failure(
                    IllegalStateException(
                        context.getString(R.string.import_error_unsupported_version, backupData.version)
                    )
                )
            }
            val normalizedData = migrateToCurrent(backupData)
            val result = importData(normalizedData, options)
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== 版本迁移 ====================

    internal fun migrateToCurrent(data: BackupData): BackupData {
        return when (data.version) {
            1 -> migrateV1ToV2(data)
            CURRENT_VERSION -> data
            else -> data
        }
    }

    internal fun migrateV1ToV2(data: BackupData): BackupData {
        return data.copy(version = CURRENT_VERSION)
    }

    // ==================== 核心导入逻辑 ====================

    private suspend fun importData(backupData: BackupData, options: ImportOptions): ImportResult {
        var holidaysImported = 0
        var tagsImported = 0
        var configImported = false
        var profileImported = false
        var settingsImported = false
        var checkinSitesImported = 0
        var checkinAuthsImported = 0
        var aiConfigsImported = 0
        var watchlistImported = 0

        // 1. 导入标签数据
        val oldTagIdToNewTagIdMap = mutableMapOf<Long, Long>()
        if (options.includeTags && backupData.holidayTags.isNotEmpty()) {
            for (tag in backupData.holidayTags) {
                val existingTag = tagRepository.getTagByName(tag.name)
                if (existingTag != null) {
                    oldTagIdToNewTagIdMap[tag.id] = existingTag.id
                } else {
                    val newTag = HolidayTag(name = tag.name, type = tag.type, color = tag.color)
                    val id = tagRepository.insertTagDirect(newTag)
                    oldTagIdToNewTagIdMap[tag.id] = id
                    tagsImported++
                }
            }
        }

        // 2. 导入 Holiday 数据
        val oldIdToNewIdMap = mutableMapOf<Long, Long>()
        if (options.includeHolidays && backupData.holidays.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val holidaysToMerge = backupData.holidays.map { holiday ->
                holiday.copy(
                    id = 0,
                    syncId = holiday.syncId.ifEmpty { UUID.randomUUID().toString() },
                    updatedAt = if (holiday.updatedAt > 0) holiday.updatedAt else now
                )
            }

            when (options.holidayMergeMode) {
                MergeMode.INCREMENTAL -> {
                    holidayRepository.syncMerge(holidaysToMerge)
                }
                MergeMode.OVERWRITE -> {
                    tagRepository.deleteAllRelations()
                    holidayRepository.deleteAll()
                    for (remoteHoliday in holidaysToMerge) {
                        if (remoteHoliday.syncId.isNotEmpty()) {
                            holidayRepository.insertHolidayReturning(remoteHoliday)
                            holidaysImported++
                        }
                    }
                }
            }

            val mergedHolidays = holidayRepository.getAllSync()
            val syncIdToNewId = mergedHolidays.associateBy({ it.syncId }, { it.id })
            backupData.holidays.forEachIndexed { index, oldHoliday ->
                val newHoliday = holidaysToMerge[index]
                syncIdToNewId[newHoliday.syncId]?.let { newId ->
                    oldIdToNewIdMap[oldHoliday.id] = newId
                }
            }
        }

        // 3. 导入标签关联数据
        if (options.includeHolidays && backupData.holidayTagRelations.isNotEmpty() && oldIdToNewIdMap.isNotEmpty()) {
            val relations = backupData.holidayTagRelations.mapNotNull { relation ->
                val newHolidayId = oldIdToNewIdMap[relation.holidayId]
                val newTagId = oldTagIdToNewTagIdMap[relation.tagId]
                if (newHolidayId != null && newTagId != null) {
                    HolidayTagRelation(holidayId = newHolidayId, tagId = newTagId)
                } else null
            }
            if (relations.isNotEmpty()) {
                tagRepository.insertAllRelations(relations)
            }
        }

        // 4. 导入 JustMySocks 配置
        if (options.includeSocksConfig && backupData.justMySocksConfig != null) {
            dataStore.edit { preferences ->
                preferences[Constants.JustMySocks.hostKey] = backupData.justMySocksConfig.host
                preferences[Constants.JustMySocks.serviceKey] = backupData.justMySocksConfig.serviceId
                preferences[Constants.JustMySocks.idKey] = backupData.justMySocksConfig.subscriptionId
            }
            configImported = true
        }

        // 5. 导入个人信息
        if (options.includeProfile && backupData.profile != null) {
            preferencesRepository.updateNickname(backupData.profile.nickname)
            preferencesRepository.updateEmail(backupData.profile.email)
            preferencesRepository.updateSignature(backupData.profile.signature)
            preferencesRepository.updateAvatarUri(backupData.profile.avatarUri)
            profileImported = true
        }

        // 6. 导入设置
        if (options.includeSettings && backupData.settings != null) {
            val settings = backupData.settings
            settings.themeMode?.let {
                try { preferencesRepository.setThemeMode(ThemeMode.valueOf(it)) } catch (_: Exception) {}
            }
            settings.dynamicColor?.let { preferencesRepository.setDynamicColor(it) }
            settings.themePreset?.let {
                try { preferencesRepository.setThemePreset(ThemePreset.valueOf(it)) } catch (_: Exception) {}
            }
            settings.glassEffect?.let { preferencesRepository.setGlassEffect(it) }
            settings.showSolarTerms?.let { preferencesRepository.setShowSolarTerms(it) }
            settings.showChineseFestivals?.let { preferencesRepository.setShowChineseFestivals(it) }
            settings.solarTermTagIds?.let { tagIds ->
                val remappedIds = tagIds.map { oldTagIdToNewTagIdMap[it] ?: it }
                preferencesRepository.setSolarTermTagIds(remappedIds)
            }
            settings.chineseFestivalTagIds?.let { tagIds ->
                val remappedIds = tagIds.map { oldTagIdToNewTagIdMap[it] ?: it }
                preferencesRepository.setChineseFestivalTagIds(remappedIds)
            }
            settings.reminderHour?.let { preferencesRepository.setReminderHour(it) }
            settings.advanceDays?.let { preferencesRepository.setAdvanceDays(it) }
            settings.tmdbLanguage?.let { preferencesRepository.setTmdbLanguage(it) }
            settings.lastNotificationDate?.let { preferencesRepository.setLastNotificationDate(it) }
            settingsImported = true
        }

        // 7. 导入签到站点和认证
        if (options.includeCheckin) {
            val localSites = checkinRepository.getAllSites()
            val siteIdMap = mutableMapOf<Long, Long>() // old siteId -> new siteId

            backupData.checkinSites?.forEach { site ->
                val existing = localSites.find { it.name == site.name }
                val newSiteId = if (existing != null && options.overwriteConflicts) {
                    checkinRepository.upsertSite(site.copy(id = existing.id))
                    existing.id
                } else {
                    checkinRepository.upsertSite(site.copy(id = 0))
                }
                siteIdMap[site.id] = newSiteId
                checkinSitesImported++
            }

            backupData.checkinAuths?.forEach { auth ->
                val newSiteId = siteIdMap[auth.siteId]
                if (newSiteId != null) {
                    checkinRepository.upsertAuth(auth.copy(siteId = newSiteId))
                    checkinAuthsImported++
                }
            }
        }

        // 8. 导入 AI 配置
        if (options.includeAIConfigs && backupData.aiConfigs != null) {
            for (config in backupData.aiConfigs) {
                aiServiceRepository.updateConfig(config)
                aiConfigsImported++
            }
        }

        // 9. 导入影视清单
        if (options.includeWatchlist && backupData.watchlistItems.isNotEmpty()) {
            val now = System.currentTimeMillis()
            for (item in backupData.watchlistItems) {
                val normalized = item.copy(
                    id = 0,
                    syncId = item.syncId.ifEmpty { UUID.randomUUID().toString() },
                    syncUpdatedAt = if (item.syncUpdatedAt > 0) item.syncUpdatedAt else now
                )
                val existing = watchlistRepository.getByTmdbId(normalized.tmdbId, normalized.mediaType)
                if (existing != null) {
                    if (normalized.syncUpdatedAt > existing.syncUpdatedAt) {
                        watchlistRepository.update(normalized.copy(id = existing.id))
                    }
                } else {
                    watchlistRepository.insert(normalized)
                }
                watchlistImported++
            }
        }

        return ImportResult(
            holidaysImported = holidaysImported,
            tagsImported = tagsImported,
            configImported = configImported,
            profileImported = profileImported,
            settingsImported = settingsImported,
            checkinSitesImported = checkinSitesImported,
            checkinAuthsImported = checkinAuthsImported,
            aiConfigsImported = aiConfigsImported,
            watchlistImported = watchlistImported,
        )
    }
}

/**
 * 导入结果
 */
data class ImportResult(
    val holidaysImported: Int = 0,
    val tagsImported: Int = 0,
    val configImported: Boolean = false,
    val profileImported: Boolean = false,
    val settingsImported: Boolean = false,
    val checkinSitesImported: Int = 0,
    val checkinAuthsImported: Int = 0,
    val aiConfigsImported: Int = 0,
    val watchlistImported: Int = 0,
) {
    fun getMessage(context: Context): String {
        val parts = mutableListOf<String>()
        if (holidaysImported > 0) {
            parts.add(context.getString(R.string.import_result_holidays, holidaysImported))
        }
        if (tagsImported > 0) {
            parts.add(context.getString(R.string.import_result_tags, tagsImported))
        }
        if (configImported) {
            parts.add(context.getString(R.string.import_result_config))
        }
        if (profileImported) {
            parts.add(context.getString(R.string.import_result_profile))
        }
        if (settingsImported) {
            parts.add(context.getString(R.string.import_result_settings))
        }
        if (checkinSitesImported > 0) {
            parts.add(context.getString(R.string.import_result_checkin_sites, checkinSitesImported))
        }
        if (watchlistImported > 0) {
            parts.add(context.getString(R.string.import_result_watchlist, watchlistImported))
        }
        return if (parts.isEmpty()) context.getString(R.string.import_result_empty) else parts.joinToString("，")
    }
}
