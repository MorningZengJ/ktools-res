package com.morningzeng.ktools.service

import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.dao.HolidayTagRelationDAO
import com.morningzeng.ktools.dao.TagDAO
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncHolidayTag
import com.morningzeng.ktools.model.dto.SyncResult
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.entity.HolidayTagRelation
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.service.repository.PreferencesRepository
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
    private val holidayDAO: HolidayDAO,
    private val tagDAO: TagDAO,
    private val holidayTagRelationDAO: HolidayTagRelationDAO,
    private val dataStore: DataStore<Preferences>,
    private val preferencesRepository: PreferencesRepository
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
        val holidays = holidayDAO.getAll().first()
        val deviceId = getOrCreateDeviceId()
        val deviceName = getOrCreateDeviceName()
        val justMySocksConfig = getJustMySocksConfig()

        val holidayTags = holidays.mapNotNull { holiday ->
            val tagIds = holidayTagRelationDAO.getTagIdsByHolidayId(holiday.id)
            if (tagIds.isEmpty()) return@mapNotNull null
            val tags = tagIds.mapNotNull { tagDAO.get(it) }
            if (tags.isEmpty()) return@mapNotNull null
            val tagNames = tags.map { it.name }
            val tagTypes = tags.associate { it.name to it.type.name }
            val tagCategories = tags.associate { it.name to it.category.name }
            SyncHolidayTag(
                holidaySyncId = holiday.syncId,
                tagNames = tagNames,
                tagTypes = tagTypes,
                tagCategories = tagCategories
            )
        }

        return SyncData(
            deviceId = deviceId,
            deviceName = deviceName,
            holidays = holidays,
            holidayTags = holidayTags,
            justMySocksConfig = justMySocksConfig
        )
    }

    /**
     * 根据用户选择过滤 SyncData
     *
     * @param original 原始完整数据
     * @param selectedHolidayIds 用户勾选的节假日 syncId 集合
     * @param includeConfig 是否包含 JustMySocks 配置
     * @return 过滤后的 SyncData
     */
    fun buildFilteredSyncData(
        original: SyncData,
        selectedHolidayIds: Set<String>,
        includeConfig: Boolean
    ): SyncData {
        return original.copy(
            holidays = original.holidays.filter { it.syncId in selectedHolidayIds },
            holidayTags = original.holidayTags.filter { it.holidaySyncId in selectedHolidayIds },
            justMySocksConfig = if (includeConfig) original.justMySocksConfig else null
        )
    }

    /**
     * 统一合并入口：根据 MergeMode 选择合并策略
     */
    suspend fun mergeByMode(
        remote: SyncData,
        mergeMode: MergeMode,
        includeConfig: Boolean
    ): SyncResult {
        return when (mergeMode) {
            MergeMode.INCREMENTAL -> mergeSyncDataIncremental(remote, includeConfig)
            MergeMode.OVERWRITE -> mergeSyncDataOverwrite(remote, includeConfig)
        }
    }

    /**
     * 增量合并远端 SyncData 到本地
     *
     * 基于 syncId 去重，updatedAt 取最新（last-write-wins）。
     */
    private suspend fun mergeSyncDataIncremental(
        remote: SyncData,
        includeConfig: Boolean
    ): SyncResult {
        if (remote.version > 1) {
            throw IllegalStateException("不支持的同步数据版本: ${remote.version}")
        }

        var added = 0
        var updated = 0
        var skipped = 0
        val holidayIdMap = mutableMapOf<String, Long>()

        for (remoteHoliday in remote.holidays) {
            if (remoteHoliday.syncId.isEmpty()) {
                skipped++
                continue
            }

            val local = holidayDAO.getBySyncId(remoteHoliday.syncId)
            when {
                local == null -> {
                    holidayDAO.insert(remoteHoliday.copy(id = 0))
                    val inserted = holidayDAO.getBySyncId(remoteHoliday.syncId)
                    if (inserted != null) {
                        holidayIdMap[remoteHoliday.syncId] = inserted.id
                    }
                    added++
                }
                remoteHoliday.updatedAt > local.updatedAt -> {
                    holidayDAO.update(remoteHoliday.copy(id = local.id))
                    holidayIdMap[remoteHoliday.syncId] = local.id
                    updated++
                }
                else -> {
                    holidayIdMap[remoteHoliday.syncId] = local.id
                    skipped++
                }
            }
        }

        var tagsCreated = 0
        var tagsLinked = 0
        for (syncTag in remote.holidayTags) {
            val localHolidayId = holidayIdMap[syncTag.holidaySyncId] ?: continue
            for (tagName in syncTag.tagNames) {
                val existingTag = tagDAO.getByName(tagName)
                val localTagId = if (existingTag != null) {
                    existingTag.id
                } else {
                    val typeName = syncTag.tagTypes[tagName]
                    val categoryName = syncTag.tagCategories[tagName]
                    val type = try { typeName?.let { com.morningzeng.ktools.enums.TagType.valueOf(it) } } catch (_: Exception) { null }
                    val category = try { categoryName?.let { com.morningzeng.ktools.enums.TagCategory.valueOf(it) } } catch (_: Exception) { null }
                    val newTag = HolidayTag(
                        name = tagName,
                        type = type ?: com.morningzeng.ktools.enums.TagType.JOYFUL,
                        category = category ?: com.morningzeng.ktools.enums.TagCategory.FESTIVAL
                    )
                    val newId = tagDAO.insert(newTag)
                    tagsCreated++
                    newId
                }
                if (!holidayTagRelationDAO.exists(localHolidayId, localTagId)) {
                    holidayTagRelationDAO.insert(
                        HolidayTagRelation(holidayId = localHolidayId, tagId = localTagId)
                    )
                    tagsLinked++
                }
            }
        }

        var configUpdated = false
        if (includeConfig) {
            remote.justMySocksConfig?.let { config ->
                dataStore.edit { preferences ->
                    preferences[Constants.JustMySocks.hostKey] = config.host
                    preferences[Constants.JustMySocks.serviceKey] = config.serviceId
                    preferences[Constants.JustMySocks.idKey] = config.subscriptionId
                }
                configUpdated = true
            }
        }

        return SyncResult(
            holidaysAdded = added,
            holidaysUpdated = updated,
            holidaysSkipped = skipped,
            tagsCreated = tagsCreated,
            tagsLinked = tagsLinked,
            configUpdated = configUpdated,
            mergeMode = MergeMode.INCREMENTAL
        )
    }

    /**
     * 覆盖合并：删除本地所有节假日数据，然后导入远端数据
     *
     * 整个操作在一个 Room 事务中执行，确保原子性。
     */
    @androidx.room.Transaction
    suspend fun mergeSyncDataOverwrite(
        remote: SyncData,
        includeConfig: Boolean
    ): SyncResult {
        if (remote.version > 1) {
            throw IllegalStateException("不支持的同步数据版本: ${remote.version}")
        }

        // 1. 统计本地现有数据
        val localCount = holidayDAO.count()

        // 2. 清空本地数据
        holidayTagRelationDAO.deleteAll()
        holidayDAO.deleteAll()

        // 3. 插入远端数据
        var added = 0
        val holidayIdMap = mutableMapOf<String, Long>()

        for (remoteHoliday in remote.holidays) {
            if (remoteHoliday.syncId.isEmpty()) continue
            holidayDAO.insert(remoteHoliday.copy(id = 0))
            val inserted = holidayDAO.getBySyncId(remoteHoliday.syncId)
            if (inserted != null) {
                holidayIdMap[remoteHoliday.syncId] = inserted.id
                added++
            }
        }

        // 4. 重建标签关联
        var tagsCreated = 0
        var tagsLinked = 0
        for (syncTag in remote.holidayTags) {
            val localHolidayId = holidayIdMap[syncTag.holidaySyncId] ?: continue
            for (tagName in syncTag.tagNames) {
                val existingTag = tagDAO.getByName(tagName)
                val localTagId = if (existingTag != null) {
                    existingTag.id
                } else {
                    val typeName = syncTag.tagTypes[tagName]
                    val categoryName = syncTag.tagCategories[tagName]
                    val type = try { typeName?.let { com.morningzeng.ktools.enums.TagType.valueOf(it) } } catch (_: Exception) { null }
                    val category = try { categoryName?.let { com.morningzeng.ktools.enums.TagCategory.valueOf(it) } } catch (_: Exception) { null }
                    val newTag = HolidayTag(
                        name = tagName,
                        type = type ?: com.morningzeng.ktools.enums.TagType.JOYFUL,
                        category = category ?: com.morningzeng.ktools.enums.TagCategory.FESTIVAL
                    )
                    val newId = tagDAO.insert(newTag)
                    tagsCreated++
                    newId
                }
                holidayTagRelationDAO.insert(
                    HolidayTagRelation(holidayId = localHolidayId, tagId = localTagId)
                )
                tagsLinked++
            }
        }

        // 5. 覆盖配置
        var configUpdated = false
        if (includeConfig) {
            remote.justMySocksConfig?.let { config ->
                dataStore.edit { preferences ->
                    preferences[Constants.JustMySocks.hostKey] = config.host
                    preferences[Constants.JustMySocks.serviceKey] = config.serviceId
                    preferences[Constants.JustMySocks.idKey] = config.subscriptionId
                }
                configUpdated = true
            }
        }

        return SyncResult(
            holidaysAdded = added,
            holidaysDeleted = localCount,
            tagsCreated = tagsCreated,
            tagsLinked = tagsLinked,
            configUpdated = configUpdated,
            mergeMode = MergeMode.OVERWRITE
        )
    }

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
}
