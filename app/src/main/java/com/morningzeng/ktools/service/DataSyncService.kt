package com.morningzeng.ktools.service

import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.dto.BackupSettings
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.model.dto.SyncConflictPreview
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncHolidayTag
import com.morningzeng.ktools.model.dto.SyncResult
import com.morningzeng.ktools.model.dto.SyncSelectionConfig
import com.morningzeng.ktools.model.dto.SyncSelectionResult
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.entity.HolidayTagRelation
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.service.repository.CheckinRepository
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
import com.morningzeng.ktools.service.repository.WatchlistRepository
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 数据同步服务
 *
 * 负责构建本机同步数据和合并远端同步数据。
 * 支持两种合并模式：
 * - 增量合并：基于 syncId 去重，updatedAt 取最新（last-write-wins）
 * - 覆盖替换：删除本地所有数据，导入远端数据
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@Singleton
class DataSyncService @Inject constructor(
    private val holidayRepository: HolidayRepository,
    private val tagRepository: TagRepository,
    private val dataStore: DataStore<Preferences>,
    private val preferencesRepository: PreferencesRepository,
    private val merger: SyncDataMerger,
    private val checkinRepository: CheckinRepository,
    private val aiServiceRepository: com.morningzeng.ktools.service.repository.AIServiceRepository,
    private val watchlistRepository: WatchlistRepository
) {
    /**
     * 获取或生成设备 ID
     */
    suspend fun getOrCreateDeviceId(): String {
        val prefs = dataStore.data.first()
        val existing = prefs[Constants.Sync.deviceIdKey]
        if (!existing.isNullOrEmpty()) return existing

        val newId = UUID.randomUUID().toString()
        dataStore.edit { it[Constants.Sync.deviceIdKey] = newId }
        return newId
    }

    /**
     * 获取或生成设备名称
     */
    suspend fun getOrCreateDeviceName(): String {
        val prefs = dataStore.data.first()
        val existing = prefs[Constants.Sync.deviceNameKey]
        if (!existing.isNullOrEmpty()) return existing

        val name = Build.MODEL
        dataStore.edit { it[Constants.Sync.deviceNameKey] = name }
        return name
    }

    /**
     * 构建本机 SyncData
     */
    suspend fun buildSyncData(): SyncData {
        val holidays = holidayRepository.getAllSync()
        val deviceId = getOrCreateDeviceId()
        val deviceName = getOrCreateDeviceName()
        val (justMySocksConfig, profile, settings, checkinSites, checkinAuths, aiConfigs) =
            getExtendedData()

        // 批量加载标签关系（2 次查询，替换 N+1 模式）
        val allRelations = tagRepository.getAllRelationsSync()
        val holidayIds = holidays.map { it.id }
        val allTagIds = allRelations.map { it.tagId }.distinct()
        val tagMap = if (allTagIds.isNotEmpty()) {
            tagRepository.getTagsByIds(allTagIds).associateBy { it.id }
        } else {
            emptyMap()
        }
        val holidayTagsMap: Map<Long, List<HolidayTag>> = allRelations
            .groupBy({ it.holidayId }, { tagMap[it.tagId] })
            .mapValues { (_, tags) -> tags.filterNotNull() }

        val holidayTags = holidays.mapNotNull { holiday ->
            val tags = holidayTagsMap[holiday.id] ?: return@mapNotNull null
            if (tags.isEmpty()) return@mapNotNull null
            val tagNames = tags.map { it.name }
            val tagTypes = tags.associate { it.name to it.type.name }
            val tagColors = tags.associate { it.name to it.color }
            SyncHolidayTag(
                holidaySyncId = holiday.syncId,
                tagNames = tagNames,
                tagTypes = tagTypes,
                tagColors = tagColors
            )
        }

        val watchlistItems = watchlistRepository.getAllSync()

        return SyncData(
            deviceId = deviceId,
            deviceName = deviceName,
            holidays = holidays,
            holidayTags = holidayTags,
            justMySocksConfig = justMySocksConfig,
            profile = profile,
            settings = settings,
            checkinSites = checkinSites,
            checkinAuths = checkinAuths,
            aiConfigs = aiConfigs,
            watchlistItems = watchlistItems
        )
    }

    /**
     * 获取扩展数据（配置、个人信息、设置、签到、AI 配置）
     */
    private suspend fun getExtendedData(): ExtendedData {
        val justMySocksConfig = getJustMySocksConfig()
        val profile = preferencesRepository.profileData.first()
        val settings = getBackupSettings()
        val checkinSites = checkinRepository.getAllSites()
        val checkinAuths = checkinSites.mapNotNull { site ->
            checkinRepository.getAuth(site.id)
        }
        val aiConfigs = aiServiceRepository.configs.first()

        return ExtendedData(
            justMySocksConfig = justMySocksConfig,
            profile = profile,
            settings = settings,
            checkinSites = checkinSites,
            checkinAuths = checkinAuths,
            aiConfigs = aiConfigs
        )
    }

    private data class ExtendedData(
        val justMySocksConfig: JustMySocksConfigDTO?,
        val profile: ProfileData?,
        val settings: BackupSettings?,
        val checkinSites: List<com.morningzeng.ktools.model.entity.CheckinSite>?,
        val checkinAuths: List<com.morningzeng.ktools.model.entity.CheckinAuth>?,
        val aiConfigs: List<AIServiceConfigDTO>?
    )

    /**
     * 根据用户选择过滤 SyncData
     *
     * @param original 原始完整数据
     * @param selectedHolidayIds 用户勾选的节假日 syncId 集合
     * @param config 配置选择
     * @return 过滤后的 SyncData
     */
    fun buildFilteredSyncData(
        original: SyncData,
        selectedHolidayIds: Set<String>,
        config: SyncSelectionConfig
    ): SyncData {
        return original.copy(
            holidays = original.holidays.filter { it.syncId in selectedHolidayIds },
            holidayTags = original.holidayTags.filter { it.holidaySyncId in selectedHolidayIds },
            justMySocksConfig = if (config.includeSocksConfig) original.justMySocksConfig else null,
            profile = if (config.includeProfile) original.profile else null,
            settings = if (config.includeSettings) original.settings else null,
            checkinSites = if (config.includeCheckin) original.checkinSites else null,
            checkinAuths = if (config.includeCheckin) original.checkinAuths else null,
            aiConfigs = if (config.includeAIConfigs) original.aiConfigs else null,
            watchlistItems = if (config.includeWatchlist) original.watchlistItems else emptyList()
        )
    }

    /**
     * 统一合并入口：根据 MergeMode 选择合并策略
     */
    suspend fun mergeByMode(
        remote: SyncData,
        mergeMode: MergeMode,
        config: SyncSelectionConfig
    ): SyncResult {
        return when (mergeMode) {
            MergeMode.INCREMENTAL -> mergeSyncDataIncremental(remote, config)
            MergeMode.OVERWRITE -> mergeSyncDataOverwrite(remote, config)
        }
    }

    /**
     * 预览合并结果（不写入数据库）
     */
    suspend fun previewMerge(remote: SyncData, mergeMode: MergeMode): SyncConflictPreview {
        return when (mergeMode) {
            MergeMode.INCREMENTAL -> previewIncremental(remote)
            MergeMode.OVERWRITE -> previewOverwrite(remote)
        }
    }

    /**
     * 增量合并预览
     */
    private suspend fun previewIncremental(remote: SyncData): SyncConflictPreview {
        val holidaysToAdd = mutableListOf<Holiday>()
        val holidaysToUpdate = mutableListOf<Holiday>()
        val holidaysToSkip = mutableListOf<Holiday>()
        val tagsToCreate = mutableSetOf<String>()
        val configChanges = mutableListOf<String>()
        val settingsChanges = mutableListOf<String>()
        val profileChanges = mutableListOf<String>()

        for (remoteHoliday in remote.holidays) {
            if (remoteHoliday.syncId.isEmpty()) {
                holidaysToSkip.add(remoteHoliday)
                continue
            }
            val local = holidayRepository.getBySyncId(remoteHoliday.syncId)
            when {
                local == null -> holidaysToAdd.add(remoteHoliday)
                remoteHoliday.updatedAt > local.updatedAt -> holidaysToUpdate.add(remoteHoliday)
                else -> holidaysToSkip.add(remoteHoliday)
            }
        }

        // 预览标签
        val holidayIdMap = buildMap {
            holidaysToAdd.forEach { put(it.syncId, -1) }
            holidaysToUpdate.forEach { put(it.syncId, -1) }
        }
        for (syncTag in remote.holidayTags) {
            for (tagName in syncTag.tagNames) {
                val trimmed = tagName.trim()
                if (tagRepository.getTagByName(trimmed) == null && !tagsToCreate.contains(trimmed)) {
                    tagsToCreate.add(trimmed)
                }
            }
        }

        // 预览配置变更
        if (remote.justMySocksConfig != null) {
            val local = preferencesRepository.getJustMySocksConfig()
            if (local != remote.justMySocksConfig) {
                configChanges.add("just_my_socks")
            }
        }
        if (remote.profile != null) {
            val local = preferencesRepository.profileData.first()
            if (local != remote.profile) {
                profileChanges.add("profile")
            }
        }
        if (remote.settings != null) {
            val local = getBackupSettings()
            val changes = mutableListOf<String>()
            if (local.themeMode != remote.settings.themeMode) changes.add("theme")
            if (local.dynamicColor != remote.settings.dynamicColor) changes.add("dynamic_color")
            if (local.themePreset != remote.settings.themePreset) changes.add("preset")
            if (local.glassEffect != remote.settings.glassEffect) changes.add("glass")
            if (local.showSolarTerms != remote.settings.showSolarTerms) changes.add("solar_terms")
            if (local.showChineseFestivals != remote.settings.showChineseFestivals) changes.add("chinese_festivals")
            if (local.reminderHour != remote.settings.reminderHour) changes.add("reminder")
            if (local.advanceDays != remote.settings.advanceDays) changes.add("advance_days")
            settingsChanges.addAll(changes)
        }

        // 预览影视清单
        val watchlistToAdd = mutableListOf<com.morningzeng.ktools.model.entity.WatchlistItem>()
        val watchlistToUpdate = mutableListOf<com.morningzeng.ktools.model.entity.WatchlistItem>()
        val watchlistToSkip = mutableListOf<com.morningzeng.ktools.model.entity.WatchlistItem>()
        for (item in remote.watchlistItems) {
            val existing = watchlistRepository.getByTmdbId(item.tmdbId, item.mediaType)
            when {
                existing == null -> watchlistToAdd.add(item)
                item.syncUpdatedAt > existing.syncUpdatedAt -> watchlistToUpdate.add(item)
                else -> watchlistToSkip.add(item)
            }
        }

        return SyncConflictPreview(
            holidaysToAdd = holidaysToAdd,
            holidaysToUpdate = holidaysToUpdate,
            holidaysToSkip = holidaysToSkip,
            tagsToCreate = tagsToCreate.map { HolidayTag(name = it, type = com.morningzeng.ktools.enums.TagType.JOYFUL) },
            configChanges = configChanges,
            settingsChanges = settingsChanges,
            profileChanges = profileChanges,
            watchlistToAdd = watchlistToAdd,
            watchlistToUpdate = watchlistToUpdate,
            watchlistToSkip = watchlistToSkip
        )
    }

    /**
     * 覆盖合并预览
     */
    private suspend fun previewOverwrite(remote: SyncData): SyncConflictPreview {
        val localCount = holidayRepository.count()
        val holidaysToDelete = holidayRepository.getAllSync()
        val watchlistToDelete = watchlistRepository.getAllSync()

        return SyncConflictPreview(
            holidaysToAdd = remote.holidays,
            holidaysToDelete = holidaysToDelete,
            tagsToCreate = emptyList(), // tags are rebuilt, not previewed as "new"
            configChanges = if (remote.justMySocksConfig != null) listOf("just_my_socks") else emptyList(),
            watchlistToAdd = remote.watchlistItems
        )
    }

    /**
     * 增量合并远端 SyncData 到本地
     */
    suspend fun mergeSyncDataIncremental(
        remote: SyncData,
        config: SyncSelectionConfig
    ): SyncResult {
        var added = 0
        var updated = 0
        var skipped = 0
        val holidayIdMap = mutableMapOf<String, Long>()
        val createdTags = mutableSetOf<String>()

        for (remoteHoliday in remote.holidays) {
            if (remoteHoliday.syncId.isEmpty()) {
                skipped++
                continue
            }

            val local = holidayRepository.getBySyncId(remoteHoliday.syncId)
            when {
                local == null -> {
                    val inserted = holidayRepository.insertHolidayReturning(remoteHoliday)
                    if (inserted != null) {
                        holidayIdMap[remoteHoliday.syncId] = inserted.id
                    }
                    added++
                }
                remoteHoliday.updatedAt > local.updatedAt -> {
                    holidayRepository.updateHoliday(remoteHoliday.copy(id = local.id))
                    holidayIdMap[remoteHoliday.syncId] = local.id
                    updated++
                }
                else -> {
                    holidayIdMap[remoteHoliday.syncId] = local.id
                    skipped++
                }
            }
        }

        val tagResult = merger.mergeTagAssociations(remote.holidayTags, holidayIdMap, createdTags)

        val configUpdated = merger.applyJustMySocksConfig(
            remote.justMySocksConfig, config.includeSocksConfig
        )
        val profileUpdated = merger.applyProfile(remote.profile, config.includeProfile)
        val settingsResult = merger.applySettings(remote.settings, config.includeSettings)
        val checkinResult = merger.mergeCheckinData(
            remote.checkinSites, remote.checkinAuths, config.includeCheckin
        )
        val aiImported = merger.mergeAIConfigs(remote.aiConfigs, config.includeAIConfigs)
        val watchlistResult = merger.mergeWatchlistItems(
            remote.watchlistItems, config.includeWatchlist
        )

        val result = SyncResult(
            holidaysAdded = added,
            holidaysUpdated = updated,
            holidaysSkipped = skipped,
            tagsCreated = tagResult.created,
            tagsLinked = tagResult.linked,
            configUpdated = configUpdated,
            watchlistAdded = watchlistResult.added,
            watchlistUpdated = watchlistResult.updated,
            watchlistSkipped = watchlistResult.skipped,
            profileUpdated = profileUpdated,
            settingsUpdated = settingsResult.changes.isNotEmpty(),
            checkinSitesImported = checkinResult.sitesImported,
            checkinAuthsImported = checkinResult.authsImported,
            aiConfigsImported = aiImported,
            mergeMode = MergeMode.INCREMENTAL
        )

        return result
    }

    /**
     * 覆盖合并：删除本地所有节假日数据，然后导入远端数据
     */
    suspend fun mergeSyncDataOverwrite(
        remote: SyncData,
        config: SyncSelectionConfig
    ): SyncResult {
        // 1. 统计本地现有数据
        val localCount = holidayRepository.count()
        val localHolidays = holidayRepository.getAllSync()

        // 2. 清空本地数据
        tagRepository.deleteAllRelations()
        holidayRepository.deleteAll()

        // 3. 插入远端数据
        var added = 0
        val holidayIdMap = mutableMapOf<String, Long>()

        for (remoteHoliday in remote.holidays) {
            if (remoteHoliday.syncId.isEmpty()) continue
            holidayRepository.insertHolidayReturning(remoteHoliday)?.let { inserted ->
                holidayIdMap[remoteHoliday.syncId] = inserted.id
                added++
            }
        }

        // 4. 重建标签关联
        val tagResult = merger.mergeTagAssociations(remote.holidayTags, holidayIdMap)

        // 5. 覆盖配置
        val configUpdated = merger.applyJustMySocksConfig(
            remote.justMySocksConfig, config.includeSocksConfig
        )
        val profileUpdated = merger.applyProfile(remote.profile, config.includeProfile)
        val settingsResult = merger.applySettings(remote.settings, config.includeSettings)
        val checkinResult = merger.mergeCheckinData(remote.checkinSites, remote.checkinAuths, config.includeCheckin)
        val aiImported = merger.mergeAIConfigs(remote.aiConfigs, config.includeAIConfigs)

        // 6. 覆盖影视清单
        val watchlistResult = merger.mergeWatchlistItems(
            remote.watchlistItems, config.includeWatchlist, overwriteConflicts = true
        )

        // 7. 清理孤儿标签
        merger.cleanupOrphanedTags()

        val result = SyncResult(
            holidaysAdded = added,
            holidaysDeleted = localCount,
            tagsCreated = tagResult.created,
            tagsLinked = tagResult.linked,
            configUpdated = configUpdated,
            watchlistAdded = watchlistResult.added,
            watchlistDeleted = watchlistResult.deleted,
            profileUpdated = profileUpdated,
            settingsUpdated = settingsResult.changes.isNotEmpty(),
            checkinSitesImported = checkinResult.sitesImported,
            checkinAuthsImported = checkinResult.authsImported,
            aiConfigsImported = aiImported,
            mergeMode = MergeMode.OVERWRITE
        )

        return result
    }

    // ==================== 以下方法仍用于构建发送方数据 ====================

    /**
     * 获取 JustMySocks 配置
     */
    private suspend fun getJustMySocksConfig(): JustMySocksConfigDTO? {
        val preferences = dataStore.data.first()
        val host = preferences[Constants.JustMySocks.hostKey] ?: ""
        val service = preferences[Constants.JustMySocks.serviceKey] ?: ""
        val id = preferences[Constants.JustMySocks.idKey] ?: ""

        return if (host.isNotBlank() || service.isNotBlank() || id.isNotBlank()) {
            JustMySocksConfigDTO(host = host, serviceId = service, subscriptionId = id)
        } else {
            null
        }
    }

    /**
     * 获取备份设置
     */
    private suspend fun getBackupSettings(): BackupSettings {
        val prefs = dataStore.data.first()
        return BackupSettings(
            themeMode = prefs[Constants.Settings.themeModeKey],
            dynamicColor = prefs[Constants.Settings.dynamicColorKey],
            themePreset = prefs[Constants.Settings.themePresetKey],
            customColor = prefs[Constants.Settings.customColorKey],
            glassEffect = prefs[Constants.Settings.glassEffectKey],
            showSolarTerms = prefs[Constants.Settings.showSolarTermsKey],
            showChineseFestivals = prefs[Constants.Settings.showChineseFestivalsKey],
            solarTermTagIds = prefs[Constants.Settings.solarTermTagIdsKey]?.split(",")
                ?.mapNotNull { it.trim().toLongOrNull() },
            chineseFestivalTagIds = prefs[Constants.Settings.chineseFestivalTagIdsKey]?.split(",")
                ?.mapNotNull { it.trim().toLongOrNull() },
            reminderHour = prefs[Constants.Settings.reminderHourKey],
            advanceDays = prefs[Constants.Settings.advanceDaysKey],
            tmdbLanguage = prefs[Constants.Tmdb.languageKey],
            lastNotificationDate = prefs[Constants.Settings.lastNotificationDateKey],
        )
    }
}
