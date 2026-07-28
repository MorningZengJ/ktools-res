package com.morningzeng.ktools.service.repository

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.UpdateInfo
import com.morningzeng.ktools.service.retrofit.GitHubApiService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 更新检查仓库
 *
 * 负责检查应用更新、版本比较、更新状态管理等业务逻辑。
 *
 * @author Morning Zeng
 * @since 2026-07-28
 */
@Singleton
class UpdateRepository @Inject constructor(
    private val gitHubApiService: GitHubApiService,
    private val dataStore: DataStore<Preferences>,
    @param:ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "UpdateRepository"
    }

    /**
     * 检查是否有新版本可用
     *
     * @return Result<UpdateInfo?> 成功时返回更新信息（无更新时为 null），失败时返回异常
     */
    suspend fun checkForUpdate(): Result<UpdateInfo?> {
        return try {
            val release = gitHubApiService.getLatestRelease(
                Constants.Update.REPO_OWNER,
                Constants.Update.REPO_NAME
            )

            val currentVersion = getCurrentVersion()
            val latestVersion = parseVersion(release.tagName)

            Log.d(TAG, "Current version: $currentVersion, Latest version: $latestVersion")

            if (latestVersion > currentVersion) {
                val apkAsset = release.assets.firstOrNull {
                    it.name.endsWith(".apk")
                }

                if (apkAsset != null) {
                    val updateInfo = UpdateInfo(
                        versionName = release.tagName.removePrefix("v"),
                        versionCode = latestVersion,
                        releaseNotes = release.body,
                        publishedAt = release.publishedAt,
                        downloadUrl = apkAsset.browserDownloadUrl,
                        fileSize = apkAsset.size
                    )

                    // 保存检查时间
                    saveLastCheckTime()

                    Log.d(TAG, "New version available: ${updateInfo.versionName}")
                    Result.success(updateInfo)
                } else {
                    Log.w(TAG, "No APK asset found in release")
                    Result.failure(Exception("No APK asset found"))
                }
            } else {
                Log.d(TAG, "Already up to date")
                Result.success(null) // 已是最新版本
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check for update", e)
            Result.failure(e)
        }
    }

    /**
     * 获取当前应用版本号
     *
     * @return 版本号（如 10000 表示 v1.0.0）
     */
    private fun getCurrentVersion(): Long {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get current version", e)
            0L
        }
    }

    /**
     * 解析版本号（从 tag_name 中提取）
     *
     * 版本格式：v主版本.次版本.修订版本
     * 计算公式：主版本 * 10000 + 次版本 * 100 + 修订版本
     *
     * 示例：
     * - v1.0.0 -> 10000
     * - v1.2.3 -> 10203
     * - v2.0.0 -> 20000
     *
     * @param tagName 版本标签（如 "v1.0.0"）
     * @return 版本号
     */
    private fun parseVersion(tagName: String): Long {
        val version = tagName.removePrefix("v")
        val parts = version.split(".")

        return try {
            val major = parts.getOrElse(0) { "0" }.toLong()
            val minor = parts.getOrElse(1) { "0" }.toLong()
            val patch = parts.getOrElse(2) { "0" }.toLong()

            major * 10000 + minor * 100 + patch
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse version: $tagName", e)
            0L
        }
    }

    /**
     * 保存上次检查时间
     */
    private suspend fun saveLastCheckTime() {
        dataStore.edit { preferences ->
            preferences[Constants.Update.lastCheckTimeKey] = System.currentTimeMillis()
        }
    }

    /**
     * 获取上次检查时间
     *
     * @return 上次检查时间的时间戳（毫秒），未检查过返回 0
     */
    suspend fun getLastCheckTime(): Long {
        val preferences = dataStore.data.first()
        return preferences[Constants.Update.lastCheckTimeKey] ?: 0L
    }

    /**
     * 保存跳过的版本
     *
     * @param versionName 要跳过的版本名称
     */
    suspend fun skipVersion(versionName: String) {
        dataStore.edit { preferences ->
            preferences[Constants.Update.skippedVersionKey] = versionName
        }
        Log.d(TAG, "Skipped version: $versionName")
    }

    /**
     * 获取跳过的版本
     *
     * @return 跳过的版本名称，未跳过任何版本返回 null
     */
    suspend fun getSkippedVersion(): String? {
        val preferences = dataStore.data.first()
        return preferences[Constants.Update.skippedVersionKey]
    }

    /**
     * 清除跳过的版本记录
     */
    suspend fun clearSkippedVersion() {
        dataStore.edit { preferences ->
            preferences.remove(Constants.Update.skippedVersionKey)
        }
        Log.d(TAG, "Cleared skipped version")
    }
}