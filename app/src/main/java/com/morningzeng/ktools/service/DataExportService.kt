package com.morningzeng.ktools.service

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.dto.BackupData
import com.morningzeng.ktools.model.dto.BackupSettings
import com.morningzeng.ktools.model.dto.ExportOptions
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.service.repository.AIServiceRepository
import com.morningzeng.ktools.service.repository.CheckinRepository
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
import com.morningzeng.ktools.service.repository.WatchlistRepository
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
        private const val EXPORT_FILE_PREFIX = "ktools_backup"
        private const val EXPORT_FILE_EXTENSION = ".json"
        private const val EXPORT_DIRECTORY = "KTools"
        const val CURRENT_VERSION = 3
    }

    suspend fun exportAllData(): Result<String> {
        return exportSelectedData(ExportOptions())
    }

    suspend fun exportSelectedData(options: ExportOptions): Result<String> {
        return try {
            if (!options.hasAnySelection()) {
                return Result.failure(IllegalStateException(context.getString(R.string.export_error_no_selection)))
            }

            val holidays = if (options.includeHolidays) holidayRepository.getAllSync() else emptyList()
            val holidayTags = if (options.includeTags) tagRepository.getAllTagsSync() else emptyList()
            val holidayTagRelations = if (options.includeTags) tagRepository.getAllRelationsSync() else emptyList()
            val justMySocksConfig = if (options.includeSocksConfig) getJustMySocksConfig() else null
            val profile = if (options.includeProfile) getProfileData() else null
            val settings = if (options.includeSettings) getBackupSettings() else null
            val checkinSites = if (options.includeCheckin) checkinRepository.getAllSites() else emptyList()
            val checkinAuths = if (options.includeCheckin) {
                checkinRepository.getAllSites().mapNotNull { site -> checkinRepository.getAuth(site.id) }
            } else emptyList()
            val aiConfigs = if (options.includeAIConfigs) aiServiceRepository.getConfigs() else emptyList()
            val watchlistItems = if (options.includeWatchlist) watchlistRepository.getAllSync() else emptyList()

            val backupData = BackupData(
                version = CURRENT_VERSION,
                holidays = holidays,
                holidayTags = holidayTags,
                holidayTagRelations = holidayTagRelations,
                justMySocksConfig = justMySocksConfig,
                profile = profile,
                checkinSites = checkinSites,
                checkinAuths = checkinAuths,
                settings = settings,
                aiConfigs = aiConfigs,
                watchlistItems = watchlistItems,
            )

            val json = MoshiUtils.toJson(backupData)
            val filePath = saveToFile(json)
            Result.success(filePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun getJustMySocksConfig(): JustMySocksConfigDTO {
        val preferences = dataStore.data.first()
        val host = preferences[Constants.JustMySocks.hostKey]
            ?.ifBlank { Constants.DEFAULT_JUST_MY_SOCKS_HOST }
            ?: Constants.DEFAULT_JUST_MY_SOCKS_HOST
        return JustMySocksConfigDTO(
            host = host,
            serviceId = preferences[Constants.JustMySocks.serviceKey] ?: "",
            subscriptionId = preferences[Constants.JustMySocks.idKey] ?: ""
        )
    }

    private suspend fun getProfileData(): ProfileData {
        return preferencesRepository.profileData.first()
    }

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

    private fun saveToFile(json: String): String {
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
        val fileName = "${EXPORT_FILE_PREFIX}_${timestamp}${EXPORT_FILE_EXTENSION}"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveToMediaStore(json, fileName)
        } else {
            saveToExternalStorage(json, fileName)
        }
    }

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

    private fun saveToExternalStorage(json: String, fileName: String): String {
        val directory = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), EXPORT_DIRECTORY)
        if (!directory.exists()) directory.mkdirs()
        val file = File(directory, fileName)
        FileOutputStream(file).use { outputStream -> outputStream.write(json.toByteArray()) }
        return file.absolutePath
    }
}
