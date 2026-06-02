package com.morningzeng.ktools.service

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.morningzeng.ktools.R
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.BackupData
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
    @ApplicationContext private val context: Context,
    private val holidayDAO: HolidayDAO,
    private val dataStore: DataStore<Preferences>
) {
    /**
     * 从 URI 导入数据
     *
     * @param uri JSON 文件的 URI
     * @return 导入结果
     */
    suspend fun importFromUri(uri: Uri): Result<ImportResult> {
        return try {
            // 1. 读取 JSON 内容
            val json = readJsonFromUri(uri)

            // 2. 解析 JSON
            val backupData = MoshiUtils.fromJson<BackupData>(json)
                ?: return Result.failure(IllegalStateException(context.getString(R.string.import_error_parse)))

            // 3. 验证版本
            if (backupData.version > 1) {
                return Result.failure(IllegalStateException("不支持的备份文件版本: ${backupData.version}"))
            }

            // 4. 导入数据
            val result = importData(backupData)

            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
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

    /**
     * 导入数据
     *
     * 支持两种模式：
     * - 新格式（有 syncId）：使用 syncMerge 增量合并
     * - 旧格式（无 syncId）：为每条记录生成新 syncId，然后 syncMerge
     */
    private suspend fun importData(backupData: BackupData): ImportResult {
        var holidaysImported = 0
        var configImported = false

        // 1. 导入 Holiday 数据
        if (backupData.holidays.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val holidaysToMerge = backupData.holidays.map { holiday ->
                holiday.copy(
                    id = 0,
                    syncId = holiday.syncId.ifEmpty { UUID.randomUUID().toString() },
                    updatedAt = if (holiday.updatedAt > 0) holiday.updatedAt else now
                )
            }
            holidayDAO.syncMerge(holidaysToMerge)
            holidaysImported = holidaysToMerge.size
        }

        // 2. 导入 JustMySocks 配置
        backupData.justMySocksConfig?.let { config ->
            dataStore.edit { preferences ->
                preferences[Constants.JustMySocks.hostKey] = config.host
                preferences[Constants.JustMySocks.serviceKey] = config.service
                preferences[Constants.JustMySocks.idKey] = config.id
            }
            configImported = true
        }

        return ImportResult(
            holidaysImported = holidaysImported,
            configImported = configImported
        )
    }
}

/**
 * 导入结果
 */
data class ImportResult(
    val holidaysImported: Int,
    val configImported: Boolean
) {
    fun getMessage(context: Context): String {
        val parts = mutableListOf<String>()
        if (holidaysImported > 0) {
            parts.add(context.getString(R.string.import_result_holidays, holidaysImported))
        }
        if (configImported) {
            parts.add(context.getString(R.string.import_result_config))
        }
        return if (parts.isEmpty()) context.getString(R.string.import_result_empty) else parts.joinToString("，")
    }
}
