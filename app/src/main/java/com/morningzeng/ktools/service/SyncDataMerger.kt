package com.morningzeng.ktools.service

import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.dto.BackupSettings
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.dto.SyncHolidayTag
import com.morningzeng.ktools.model.entity.CheckinAuth
import com.morningzeng.ktools.model.entity.CheckinSite
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.entity.HolidayTagRelation
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.enums.ThemeMode
import com.morningzeng.ktools.enums.ThemePreset
import com.morningzeng.ktools.service.repository.AIServiceRepository
import com.morningzeng.ktools.service.repository.CheckinRepository
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
import com.morningzeng.ktools.service.repository.WatchlistRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 同步数据合并器
 *
 * 提取 DataSyncService 和 DataImportService 之间的共享合并逻辑，
 * 包括标签创建/关联、配置导入、设置导入、签到数据合并等。
 *
 * @author Morning Zeng
 * @since 2026-07-14
 */
@Singleton
class SyncDataMerger @Inject constructor(
    private val holidayRepository: HolidayRepository,
    private val tagRepository: TagRepository,
    private val preferencesRepository: PreferencesRepository,
    private val checkinRepository: CheckinRepository,
    private val aiServiceRepository: AIServiceRepository,
    private val watchlistRepository: WatchlistRepository
) {

    // ==================== 标签合并 ====================

    /**
     * 合并标签关联关系
     *
     * 对每个 (tagName, type, color)，先按名称查找已存在的标签，
     * 不存在则创建新标签。然后关联到对应的 holidayId。
     *
     * @return 创建的标签数和关联数
     */
    suspend fun mergeTagAssociations(
        remoteTags: List<SyncHolidayTag>,
        holidayIdMap: Map<String, Long>,
        createdTags: MutableSet<String> = mutableSetOf()
    ): TagMergeResult {
        var tagsCreated = 0
        var tagsLinked = 0

        // 批量预加载：所有需要的标签名称
        val allTagNames = remoteTags.flatMap { it.tagNames }.map { it.trim() }.distinct()
        val existingTagMap = tagRepository.getTagsByNames(allTagNames).associateBy { it.name }.toMutableMap()

        // 批量预加载：已有关系对
        val allHolidayIds = holidayIdMap.values.toList()
        val allExistingTagIds = existingTagMap.values.map { it.id }
        val existingPairSet = if (allHolidayIds.isNotEmpty() && allExistingTagIds.isNotEmpty()) {
            tagRepository.getExistingPairs(allHolidayIds, allExistingTagIds)
                .map { it.holidayId to it.tagId }.toSet()
        } else {
            emptySet()
        }
        // 跟踪本批次新创建的关系（内存缓存，避免重复插入）
        val newPairSet = mutableSetOf<Pair<Long, Long>>()

        for (syncTag in remoteTags) {
            val localHolidayId = holidayIdMap[syncTag.holidaySyncId] ?: continue
            for (tagName in syncTag.tagNames) {
                val trimmedName = tagName.trim()
                var existingTag = existingTagMap[trimmedName]
                val localTagId = if (existingTag != null) {
                    existingTag.id
                } else if (createdTags.contains(trimmedName)) {
                    // 当前批次中已创建过，从缓存获取
                    existingTag = existingTagMap[trimmedName]
                    existingTag?.id ?: continue
                } else {
                    val typeName = syncTag.tagTypes[trimmedName]
                    val type = safeTagType(typeName)
                    val color = syncTag.tagColors[trimmedName]
                    val newTag = HolidayTag(
                        name = trimmedName,
                        type = type,
                        color = color
                    )
                    val newId = tagRepository.insertTagDirect(newTag)
                    createdTags.add(trimmedName)
                    existingTagMap[trimmedName] = newTag.copy(id = newId)
                    tagsCreated++
                    newId
                }
                val pair = localHolidayId to localTagId
                if (pair !in existingPairSet && pair !in newPairSet) {
                    tagRepository.insertRelation(
                        HolidayTagRelation(holidayId = localHolidayId, tagId = localTagId)
                    )
                    newPairSet.add(pair)
                    tagsLinked++
                }
            }
        }
        return TagMergeResult(created = tagsCreated, linked = tagsLinked)
    }

    // ==================== 配置导入 ====================

    /**
     * 导入 JustMySocks 配置
     */
    suspend fun applyJustMySocksConfig(
        config: JustMySocksConfigDTO?,
        includeConfig: Boolean
    ): Boolean {
        if (!includeConfig || config == null) return false
        preferencesRepository.setJustMySocksConfig(
            host = config.host,
            serviceId = config.serviceId,
            subscriptionId = config.subscriptionId
        )
        return true
    }

    /**
     * 导入个人信息
     */
    suspend fun applyProfile(profile: ProfileData?, includeProfile: Boolean): Boolean {
        if (!includeProfile || profile == null) return false
        preferencesRepository.updateNickname(profile.nickname)
        preferencesRepository.updateEmail(profile.email)
        preferencesRepository.updateSignature(profile.signature)
        preferencesRepository.updateAvatarUri(profile.avatarUri)
        return true
    }

    /**
     * 导入设置
     *
     * @param tagIdMap 旧标签 ID → 新标签 ID 的映射，用于重映射 solarTermTagIds / chineseFestivalTagIds
     */
    suspend fun applySettings(
        settings: BackupSettings?,
        includeSettings: Boolean,
        tagIdMap: Map<Long, Long> = emptyMap()
    ): SettingsMergeResult {
        if (!includeSettings || settings == null) return SettingsMergeResult()

        val changes = mutableListOf<String>()
        val oldTagIdToNewTagId = tagIdMap

        settings.themeMode?.let {
            try { preferencesRepository.setThemeMode(enumValueOf(it)) } catch (_: Exception) {}
            changes.add("theme")
        }
        settings.dynamicColor?.let {
            preferencesRepository.setDynamicColor(it)
            changes.add("dynamic_color")
        }
        settings.themePreset?.let {
            try { preferencesRepository.setThemePreset(enumValueOf(it)) } catch (_: Exception) {}
            changes.add("preset")
        }
        settings.glassEffect?.let {
            preferencesRepository.setGlassEffect(it)
            changes.add("glass")
        }
        settings.showSolarTerms?.let {
            preferencesRepository.setShowSolarTerms(it)
            changes.add("solar_terms")
        }
        settings.showChineseFestivals?.let {
            preferencesRepository.setShowChineseFestivals(it)
            changes.add("chinese_festivals")
        }
        settings.solarTermTagIds?.let { tagIds ->
            val remapped = tagIds.map { oldId -> oldTagIdToNewTagId[oldId] ?: oldId }
            preferencesRepository.setSolarTermTagIds(remapped)
            changes.add("solar_term_tags")
        }
        settings.chineseFestivalTagIds?.let { tagIds ->
            val remapped = tagIds.map { oldId -> oldTagIdToNewTagId[oldId] ?: oldId }
            preferencesRepository.setChineseFestivalTagIds(remapped)
            changes.add("chinese_festival_tags")
        }
        settings.reminderHour?.let {
            preferencesRepository.setReminderHour(it)
            changes.add("reminder")
        }
        settings.advanceDays?.let {
            preferencesRepository.setAdvanceDays(it)
            changes.add("advance_days")
        }
        settings.tmdbLanguage?.let {
            preferencesRepository.setTmdbLanguage(it)
            changes.add("tmdb_language")
        }
        settings.lastNotificationDate?.let {
            preferencesRepository.setLastNotificationDate(it)
            changes.add("last_notification_date")
        }
        return SettingsMergeResult(changes = changes)
    }

    // ==================== 签到数据合并 ==================

    /**
     * 合并签到站点和认证数据
     *
     * 按站点名称匹配，冲突时根据 overwriteConflicts 决定行为。
     */
    suspend fun mergeCheckinData(
        sites: List<CheckinSite>?,
        auths: List<CheckinAuth>?,
        includeCheckin: Boolean,
        overwriteConflicts: Boolean = false
    ): CheckinMergeResult {
        if (!includeCheckin || sites == null) return CheckinMergeResult()

        val localSites = checkinRepository.getAllSites()
        val siteIdMap = mutableMapOf<Long, Long>()
        var sitesImported = 0
        var authsImported = 0

        for (site in sites) {
            val existing = localSites.find { it.name == site.name }
            val newSiteId = if (existing != null && overwriteConflicts) {
                checkinRepository.upsertSite(site.copy(id = existing.id))
                existing.id
            } else {
                checkinRepository.upsertSite(site.copy(id = 0))
            }
            siteIdMap[site.id] = newSiteId
            sitesImported++
        }

        auths?.forEach { auth ->
            val newSiteId = siteIdMap[auth.siteId]
            if (newSiteId != null) {
                checkinRepository.upsertAuth(auth.copy(siteId = newSiteId))
                authsImported++
            }
        }
        return CheckinMergeResult(
            sitesImported = sitesImported,
            authsImported = authsImported
        )
    }

    // ==================== AI 配置合并 ====================

    /**
     * 导入 AI 服务配置
     */
    suspend fun mergeAIConfigs(
        configs: List<AIServiceConfigDTO>?,
        includeAIConfigs: Boolean
    ): Int {
        if (!includeAIConfigs || configs == null) return 0
        var count = 0
        for (config in configs) {
            aiServiceRepository.updateConfig(config)
            count++
        }
        return count
    }

    // ==================== 影视清单合并 ====================

    /**
     * 合并影视清单数据
     *
     * 按 (tmdbId, mediaType) 配对，syncUpdatedAt 最后写入胜。
     */
    suspend fun mergeWatchlistItems(
        items: List<WatchlistItem>?,
        includeWatchlist: Boolean,
        overwriteConflicts: Boolean = false
    ): WatchlistMergeResult {
        if (!includeWatchlist || items.isNullOrEmpty()) return WatchlistMergeResult()

        if (overwriteConflicts) {
            val deleted = watchlistRepository.count()
            watchlistRepository.deleteAll()
            for (item in items) {
                watchlistRepository.insert(item.copy(id = 0))
            }
            return WatchlistMergeResult(added = items.size, deleted = deleted)
        }

        var added = 0
        var updated = 0
        var skipped = 0

        for (item in items) {
            val existing = watchlistRepository.getByTmdbId(item.tmdbId, item.mediaType)
            if (existing != null) {
                if (item.syncUpdatedAt > existing.syncUpdatedAt) {
                    watchlistRepository.update(item.copy(id = existing.id))
                    updated++
                } else {
                    skipped++
                }
            } else {
                watchlistRepository.insert(item.copy(id = 0))
                added++
            }
        }
        return WatchlistMergeResult(added = added, updated = updated, skipped = skipped)
    }

    // ==================== 孤儿清理 ====================

    /**
     * 清理没有被任何节假日关联的标签（孤儿标签）
     */
    suspend fun cleanupOrphanedTags(): Int {
        return tagRepository.deleteUnused()
    }

    // ==================== 工具方法 ====================

    private fun safeTagType(name: String?): com.morningzeng.ktools.enums.TagType {
        if (name == null) return com.morningzeng.ktools.enums.TagType.JOYFUL
        return try {
            com.morningzeng.ktools.enums.TagType.valueOf(name)
        } catch (_: IllegalArgumentException) {
            com.morningzeng.ktools.enums.TagType.JOYFUL
        }
    }
}

// ==================== 结果数据类 ====================

/**
 * 标签合并结果
 */
data class TagMergeResult(
    val created: Int = 0,
    val linked: Int = 0
)

/**
 * 设置合并结果
 */
data class SettingsMergeResult(
    val changes: List<String> = emptyList()
)

/**
 * 签到数据合并结果
 */
data class CheckinMergeResult(
    val sitesImported: Int = 0,
    val authsImported: Int = 0
)

/**
 * 影视清单合并结果
 */
data class WatchlistMergeResult(
    val added: Int = 0,
    val updated: Int = 0,
    val skipped: Int = 0,
    val deleted: Int = 0,
)
