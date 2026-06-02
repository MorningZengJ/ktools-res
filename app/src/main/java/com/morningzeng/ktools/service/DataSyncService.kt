package com.morningzeng.ktools.service

import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncResult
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

        return SyncData(
            deviceId = deviceId,
            deviceName = deviceName,
            holidays = holidays,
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

        // 合并节假日数据
        for (remoteHoliday in remote.holidays) {
            if (remoteHoliday.syncId.isEmpty()) {
                // 无 syncId 的旧数据，跳过（不应出现在同步流中）
                skipped++
                continue
            }

            val local = holidayDAO.getBySyncId(remoteHoliday.syncId)
            when {
                local == null -> {
                    holidayDAO.insert(remoteHoliday.copy(id = 0))
                    added++
                }
                remoteHoliday.updatedAt > local.updatedAt -> {
                    holidayDAO.update(remoteHoliday.copy(id = local.id))
                    updated++
                }
                else -> {
                    skipped++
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
