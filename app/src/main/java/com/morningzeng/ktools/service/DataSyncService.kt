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
import com.morningzeng.ktools.service.repository.PreferencesRepository
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 数据同步服务
 *
 * 负责构建本机同步数据和合并远端同步数据。
 * 合并策略：基于 syncId 去重，updatedAt 取最新（last-write-wins）。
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
            val tagNames = tagIds.mapNotNull { tagDAO.get(it)?.name }
            if (tagNames.isEmpty()) return@mapNotNull null
            SyncHolidayTag(holidaySyncId = holiday.syncId, tagNames = tagNames)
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
     * 合并远端 SyncData 到本地
     *
     * @return 合并结果统计
     */
    suspend fun mergeSyncData(remote: SyncData): SyncResult {
        if (remote.version > 1) {
            throw IllegalStateException("不支持的同步数据版本: ${remote.version}")
        }

        var added = 0
        var updated = 0
        var skipped = 0

        // 记录远端 syncId → 本地 holiday id 的映射
        val holidayIdMap = mutableMapOf<String, Long>()

        // 合并节假日数据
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

        // 合并标签关联
        var tagsCreated = 0
        var tagsLinked = 0
        for (syncTag in remote.holidayTags) {
            val localHolidayId = holidayIdMap[syncTag.holidaySyncId] ?: continue
            for (tagName in syncTag.tagNames) {
                val existingTag = tagDAO.getByName(tagName)
                val localTagId = if (existingTag != null) {
                    existingTag.id
                } else {
                    val newTag = HolidayTag(name = tagName)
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

        // 合并 JustMySocks 配置（远端覆盖本地）
        var configUpdated = false
        remote.justMySocksConfig?.let { config ->
            dataStore.edit { preferences ->
                preferences[Constants.JustMySocks.hostKey] = config.host
                preferences[Constants.JustMySocks.serviceKey] = config.service
                preferences[Constants.JustMySocks.idKey] = config.id
            }
            configUpdated = true
        }

        return SyncResult(
            holidaysAdded = added,
            holidaysUpdated = updated,
            holidaysSkipped = skipped,
            tagsCreated = tagsCreated,
            tagsLinked = tagsLinked,
            configUpdated = configUpdated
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
            JustMySocksConfigDTO(host = host, service = service, id = id)
        } else {
            null
        }
    }
}
