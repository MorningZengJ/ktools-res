package com.morningzeng.ktools.service

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.dao.HolidayTagRelationDAO
import com.morningzeng.ktools.dao.TagDAO
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.BackupData
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.utils.MoshiUtils
import com.morningzeng.ktools.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 数据导出服务
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@Singleton
class DataExportService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val holidayDAO: HolidayDAO,
    private val tagDAO: TagDAO,
    private val holidayTagRelationDAO: HolidayTagRelationDAO,
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        private const val EXPORT_FILE_PREFIX = "ktools_backup"
        private const val EXPORT_FILE_EXTENSION = ".json"
        private const val EXPORT_DIRECTORY = "KTools"
    }

    /**
     * 导出所有数据
     *
     * @return 导出文件的路径，失败返回 null
     */
    suspend fun exportAllData(): Result<String> {
        return try {
            // 1. 获取 Holiday 数据
            val holidays = holidayDAO.getAll().first()

            // 2. 获取标签数据
            val holidayTags = tagDAO.getAll().first()

            // 3. 获取标签关联数据
            val holidayTagRelations = holidayTagRelationDAO.getAll().first()

            // 4. 获取 JustMySocks 配置
            val justMySocksConfig = getJustMySocksConfig()

            // 5. 创建备份数据
            val backupData = BackupData(
                holidays = holidays,
                holidayTags = holidayTags,
                holidayTagRelations = holidayTagRelations,
                justMySocksConfig = justMySocksConfig
            )

            // 4. 序列化为 JSON
            val json = MoshiUtils.toJson(backupData)

            // 5. 保存到文件
            val filePath = saveToFile(json)

            Result.success(filePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 获取 JustMySocks 配置
     */
    private suspend fun getJustMySocksConfig(): JustMySocksConfigDTO {
        val preferences = dataStore.data.first()
        val host = preferences[Constants.JustMySocks.hostKey]
            ?.ifBlank { Constants.DEFAULT_JUST_MY_SOCKS_HOST }
            ?: Constants.DEFAULT_JUST_MY_SOCKS_HOST
        val service = preferences[Constants.JustMySocks.serviceKey] ?: ""
        val id = preferences[Constants.JustMySocks.idKey] ?: ""

        return JustMySocksConfigDTO(
            host = host,
            serviceId = service,
            subscriptionId = id
        )
    }

    /**
     * 保存 JSON 到文件
     */
    private fun saveToFile(json: String): String {
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
        val fileName = "${EXPORT_FILE_PREFIX}_${timestamp}${EXPORT_FILE_EXTENSION}"

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+ 使用 MediaStore
            saveToMediaStore(json, fileName)
        } else {
            // Android 9 及以下使用外部存储
            saveToExternalStorage(json, fileName)
        }
    }

    /**
     * Android 10+ 使用 MediaStore 保存
     */
    private fun saveToMediaStore(json: String, fileName: String): String {
        val contentValues = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, Constants.MIME_TYPE_JSON)
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/${EXPORT_DIRECTORY}")
        }

        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            ?: throw IllegalStateException(context.getString(R.string.export_error_create_file))

        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
            outputStream.write(json.toByteArray())
        } ?: throw IllegalStateException(context.getString(R.string.export_error_write_file))

        return "${Environment.DIRECTORY_DOWNLOADS}/${EXPORT_DIRECTORY}/${fileName}"
    }

    /**
     * Android 9 及以下使用外部存储保存
     */
    private fun saveToExternalStorage(json: String, fileName: String): String {
        val directory = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            EXPORT_DIRECTORY
        )
        if (!directory.exists()) {
            directory.mkdirs()
        }

        val file = File(directory, fileName)
        FileOutputStream(file).use { outputStream ->
            outputStream.write(json.toByteArray())
        }

        return file.absolutePath
    }
}
