package com.morningzeng.ktools.vm

import android.os.Environment
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.UpdateInfo
import com.morningzeng.ktools.service.AppInstallerService
import com.morningzeng.ktools.service.repository.UpdateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * 更新检查 ViewModel
 *
 * 管理应用更新检查、下载、安装的状态和逻辑。
 *
 * @author Morning Zeng
 * @since 2026-07-28
 */
@HiltViewModel
class UpdateViewModel @Inject constructor(
    private val updateRepository: UpdateRepository,
    private val appInstallerService: AppInstallerService
) : ViewModel() {

    companion object {
        private const val TAG = "UpdateViewModel"
    }

    /** 更新检查状态 */
    private val _checkState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val checkState: StateFlow<UpdateCheckState> = _checkState.asStateFlow()

    /** 下载状态 */
    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

    /** 更新信息 */
    private val _updateInfo = MutableStateFlow<UpdateInfo?>(null)
    val updateInfo: StateFlow<UpdateInfo?> = _updateInfo.asStateFlow()

    /** 下载进度 */
    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress: StateFlow<Float> = _downloadProgress.asStateFlow()

    /** 已下载的 APK 文件路径 */
    private val _downloadedFilePath = MutableStateFlow<String?>(null)
    val downloadedFilePath: StateFlow<String?> = _downloadedFilePath.asStateFlow()

    /**
     * 检查更新
     */
    fun checkForUpdate() {
        viewModelScope.launch {
            _checkState.value = UpdateCheckState.Checking
            Log.d(TAG, "Checking for update...")

            val result = updateRepository.checkForUpdate()

            result.fold(
                onSuccess = { updateInfo ->
                    if (updateInfo != null) {
                        // 检查是否是跳过的版本
                        val skippedVersion = updateRepository.getSkippedVersion()
                        if (skippedVersion == updateInfo.versionName) {
                            Log.d(TAG, "Version ${updateInfo.versionName} is skipped")
                            _checkState.value = UpdateCheckState.Skipped
                        } else {
                            Log.d(TAG, "New version available: ${updateInfo.versionName}")
                            _updateInfo.value = updateInfo
                            _checkState.value = UpdateCheckState.HasUpdate
                        }
                    } else {
                        Log.d(TAG, "Already up to date")
                        _checkState.value = UpdateCheckState.UpToDate
                    }
                },
                onFailure = { error ->
                    Log.e(TAG, "Check update failed", error)
                    _checkState.value = UpdateCheckState.Error(error.message ?: "Unknown error")
                }
            )
        }
    }

    /**
     * 跳过当前版本
     */
    fun skipCurrentVersion() {
        viewModelScope.launch {
            _updateInfo.value?.let { updateInfo ->
                updateRepository.skipVersion(updateInfo.versionName)
                _checkState.value = UpdateCheckState.Skipped
                _updateInfo.value = null
                Log.d(TAG, "Skipped version: ${updateInfo.versionName}")
            }
        }
    }

    /**
     * 下载更新
     */
    fun downloadUpdate() {
        val info = _updateInfo.value ?: return

        viewModelScope.launch {
            _downloadState.value = DownloadState.Downloading(0f)
            Log.d(TAG, "Starting download: ${info.downloadUrl}")

            try {
                val downloadDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    Constants.Update.DOWNLOAD_DIR
                )
                downloadDir.mkdirs()

                val fileName = "ktools-${info.versionName}.apk"
                val targetFile = File(downloadDir, fileName)

                // 下载文件
                val okHttpClient = OkHttpClient.Builder()
                    .connectTimeout(Constants.Network.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .readTimeout(Constants.Network.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .writeTimeout(Constants.Network.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .build()

                val request = Request.Builder()
                    .url(info.downloadUrl)
                    .build()

                val response = okHttpClient.newCall(request).execute()

                if (!response.isSuccessful) {
                    throw Exception("Download failed: ${response.code}")
                }

                val responseBody = response.body ?: throw Exception("Empty response body")
                val totalBytes = responseBody.contentLength()
                var downloadedBytes = 0L

                responseBody.byteStream().use { inputStream ->
                    targetFile.outputStream().use { outputStream ->
                        val buffer = ByteArray(Constants.AppTransfer.TRANSFER_BUFFER_SIZE)
                        var bytesRead: Int

                        while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                            outputStream.write(buffer, 0, bytesRead)
                            downloadedBytes += bytesRead

                            if (totalBytes > 0) {
                                val progress = downloadedBytes.toFloat() / totalBytes
                                _downloadProgress.value = progress
                                _downloadState.value = DownloadState.Downloading(progress)
                            }
                        }
                    }
                }

                _downloadedFilePath.value = targetFile.absolutePath
                _downloadState.value = DownloadState.Completed(targetFile.absolutePath)
                Log.d(TAG, "Download completed: ${targetFile.absolutePath}")

            } catch (e: Exception) {
                Log.e(TAG, "Download failed", e)
                _downloadState.value = DownloadState.Error(e.message ?: "Download failed")
            }
        }
    }

    /**
     * 安装更新
     */
    fun installUpdate() {
        val filePath = _downloadedFilePath.value ?: return

        viewModelScope.launch {
            try {
                val apkFile = File(filePath)
                if (!apkFile.exists()) {
                    _downloadState.value = DownloadState.Error("APK file not found")
                    return@launch
                }

                // 检查安装权限
                if (!appInstallerService.canInstallPackages()) {
                    _downloadState.value = DownloadState.Error("Install permission required")
                    return@launch
                }

                // 安装 APK
                appInstallerService.installApk(apkFile)
                Log.d(TAG, "Install started")

                // 重置状态
                _downloadState.value = DownloadState.Idle
                _downloadedFilePath.value = null

            } catch (e: Exception) {
                Log.e(TAG, "Install failed", e)
                _downloadState.value = DownloadState.Error(e.message ?: "Install failed")
            }
        }
    }

    /**
     * 重置状态
     */
    fun resetState() {
        _checkState.value = UpdateCheckState.Idle
        _downloadState.value = DownloadState.Idle
        _updateInfo.value = null
        _downloadProgress.value = 0f
        _downloadedFilePath.value = null
        Log.d(TAG, "State reset")
    }
}

/**
 * 更新检查状态
 */
sealed class UpdateCheckState {
    /** 空闲状态 */
    object Idle : UpdateCheckState()
    /** 正在检查 */
    object Checking : UpdateCheckState()
    /** 有新版本 */
    object HasUpdate : UpdateCheckState()
    /** 已是最新版本 */
    object UpToDate : UpdateCheckState()
    /** 已跳过此版本 */
    object Skipped : UpdateCheckState()
    /** 检查失败 */
    data class Error(val message: String) : UpdateCheckState()
}

/**
 * 下载状态
 */
sealed class DownloadState {
    /** 空闲状态 */
    object Idle : DownloadState()
    /** 正在下载 */
    data class Downloading(val progress: Float) : DownloadState()
    /** 下载完成 */
    data class Completed(val filePath: String) : DownloadState()
    /** 下载失败 */
    data class Error(val message: String) : DownloadState()
}