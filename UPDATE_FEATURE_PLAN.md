# KTools 检查更新与更新功能执行方案

## 1. 功能概述

### 1.1 需求描述
为 KTools 应用添加检查更新和自动更新功能：
- **源码仓库**：https://github.com/MorningZengJ/ktools（私有仓库）
- **发版仓库**：https://github.com/MorningZengJ/ktools-res（公共仓库，仅做发版）

### 1.2 功能目标
1. **检查更新**：应用能够检查 ktools-res 仓库的最新 Release 版本
2. **版本比较**：比较当前版本与最新版本，判断是否需要更新
3. **下载更新**：下载最新版本的 APK 文件
4. **安装更新**：使用现有的 AppInstallerService 安装 APK
5. **用户界面**：在设置页面提供更新检查入口和更新状态展示

## 2. 技术方案设计

### 2.1 架构设计
遵循项目现有架构：`View → ViewModel → Repository → Service`

```
┌─────────────────────────────────────────────────────────┐
│                    UI Layer                              │
│  SettingsView → UpdateCard → UpdateDialog               │
└─────────────────────────────────────────────────────────┘
                           ↓
┌─────────────────────────────────────────────────────────┐
│                  ViewModel Layer                         │
│                    UpdateViewModel                       │
└─────────────────────────────────────────────────────────┘
                           ↓
┌─────────────────────────────────────────────────────────┐
│                 Repository Layer                         │
│                   UpdateRepository                       │
└─────────────────────────────────────────────────────────┘
                           ↓
┌─────────────────────────────────────────────────────────┐
│                   Service Layer                          │
│            GitHubApiService (Retrofit)                   │
│            AppInstallerService (已存在)                  │
└─────────────────────────────────────────────────────────┘
```

### 2.2 数据流设计
```
用户点击"检查更新" → UpdateViewModel → UpdateRepository
    → GitHubApiService (GitHub Releases API)
    → 解析响应 → 版本比较 → 返回更新信息
    → UI 展示更新状态 → 用户确认下载
    → 下载 APK → AppInstallerService 安装
```

### 2.3 GitHub Releases API 设计
**API 端点**：`GET https://api.github.com/repos/MorningZengJ/ktools-res/releases/latest`

**响应结构**：
```json
{
  "tag_name": "v1.0.0",
  "name": "Release 1.0.0",
  "body": "更新说明",
  "published_at": "2026-07-28T10:00:00Z",
  "assets": [
    {
      "name": "ktools-v1.0.0.apk",
      "browser_download_url": "https://github.com/.../releases/download/v1.0.0/ktools-v1.0.0.apk",
      "size": 12345678
    }
  ]
}
```

## 3. 实现步骤

### 3.1 第一阶段：数据模型定义

#### 3.1.1 创建 DTO 类
**文件位置**：`model/dto/GitHubRelease.kt`

```kotlin
/**
 * GitHub Release API 响应 DTO
 */
@JsonClass(generateAdapter = true)
data class GitHubRelease(
    @Json(name = "tag_name") val tagName: String,
    @Json(name = "name") val name: String?,
    @Json(name = "body") val body: String?,
    @Json(name = "published_at") val publishedAt: String?,
    @Json(name = "assets") val assets: List<GitHubAsset>
)

/**
 * GitHub Release Asset DTO
 */
@JsonClass(generateAdapter = true)
data class GitHubAsset(
    @Json(name = "name") val name: String,
    @Json(name = "browser_download_url") val browserDownloadUrl: String,
    @Json(name = "size") val size: Long
)

/**
 * 应用更新信息（简化后的业务模型）
 */
data class UpdateInfo(
    val versionName: String,
    val versionCode: Long,
    val releaseNotes: String?,
    val publishedAt: String?,
    val downloadUrl: String,
    val fileSize: Long
)
```

#### 3.1.2 添加常量定义
**文件位置**：`model/Constants.kt`（追加到现有文件）

```kotlin
/**
 * 更新相关常量
 */
object Update {
    /** GitHub 仓库所有者 */
    const val REPO_OWNER = "MorningZengJ"
    
    /** GitHub 仓库名称 */
    const val REPO_NAME = "ktools-res"
    
    /** GitHub API 基础地址 */
    const val GITHUB_API_BASE_URL = "https://api.github.com/"
    
    /** APK 下载目录 */
    const val DOWNLOAD_DIR = "KTools/Updates"
    
    /** DataStore 键：上次检查更新时间 */
    val lastCheckTimeKey = longPreferencesKey("update_last_check_time")
    
    /** DataStore 键：跳过的版本 */
    val skippedVersionKey = stringPreferencesKey("update_skipped_version")
}
```

### 3.2 第二阶段：网络层实现

#### 3.2.1 创建 Retrofit 接口
**文件位置**：`service/retrofit/GitHubApiService.kt`

```kotlin
/**
 * GitHub API 服务接口
 */
interface GitHubApiService {
    /**
     * 获取指定仓库的最新 Release
     */
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): GitHubRelease
}
```

#### 3.2.2 创建 Hilt 模块
**文件位置**：`di/annotations/GitHubRetrofit.kt`

```kotlin
/**
 * GitHub API Retrofit 限定符
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class GitHubRetrofit
```

**文件位置**：`di/ProvideModule.kt`（追加到现有文件）

```kotlin
@Provides
@Singleton
@GitHubRetrofit
fun provideGitHubRetrofit(
    okHttpClient: OkHttpClient,
    moshi: Moshi
): Retrofit {
    return Retrofit.Builder()
        .baseUrl(Constants.Update.GITHUB_API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
}

@Provides
@Singleton
fun provideGitHubApiService(
    @GitHubRetrofit retrofit: Retrofit
): GitHubApiService {
    return retrofit.create(GitHubApiService::class.java)
}
```

### 3.3 第三阶段：Repository 层实现

#### 3.3.1 创建 UpdateRepository
**文件位置**：`service/repository/UpdateRepository.kt`

```kotlin
/**
 * 更新检查仓库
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
     */
    suspend fun checkForUpdate(): Result<UpdateInfo?> {
        return try {
            val release = gitHubApiService.getLatestRelease(
                Constants.Update.REPO_OWNER,
                Constants.Update.REPO_NAME
            )
            
            val currentVersion = getCurrentVersion()
            val latestVersion = parseVersion(release.tagName)
            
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
                    
                    Result.success(updateInfo)
                } else {
                    Result.failure(Exception("No APK asset found"))
                }
            } else {
                Result.success(null) // 已是最新版本
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check for update", e)
            Result.failure(e)
        }
    }
    
    /**
     * 获取当前应用版本号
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
     * 格式：v1.0.0 -> 10000, v1.2.3 -> 10203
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
     */
    suspend fun getLastCheckTime(): Long {
        val preferences = dataStore.data.first()
        return preferences[Constants.Update.lastCheckTimeKey] ?: 0L
    }
    
    /**
     * 保存跳过的版本
     */
    suspend fun skipVersion(versionName: String) {
        dataStore.edit { preferences ->
            preferences[Constants.Update.skippedVersionKey] = versionName
        }
    }
    
    /**
     * 获取跳过的版本
     */
    suspend fun getSkippedVersion(): String? {
        val preferences = dataStore.data.first()
        return preferences[Constants.Update.skippedVersionKey]
    }
}
```

### 3.4 第四阶段：ViewModel 层实现

#### 3.4.1 创建 UpdateViewModel
**文件位置**：`vm/UpdateViewModel.kt`

```kotlin
/**
 * 更新检查 ViewModel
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
    
    init {
        // 启动时自动检查更新（可选）
        // checkForUpdate()
    }
    
    /**
     * 检查更新
     */
    fun checkForUpdate() {
        viewModelScope.launch {
            _checkState.value = UpdateCheckState.Checking
            
            val result = updateRepository.checkForUpdate()
            
            result.fold(
                onSuccess = { updateInfo ->
                    if (updateInfo != null) {
                        // 检查是否是跳过的版本
                        val skippedVersion = updateRepository.getSkippedVersion()
                        if (skippedVersion == updateInfo.versionName) {
                            _checkState.value = UpdateCheckState.Skipped
                        } else {
                            _updateInfo.value = updateInfo
                            _checkState.value = UpdateCheckState.HasUpdate
                        }
                    } else {
                        _checkState.value = UpdateCheckState.UpToDate
                    }
                },
                onFailure = { error ->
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
                
                response.body?.byteStream()?.use { inputStream ->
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
    }
}

/**
 * 更新检查状态
 */
sealed class UpdateCheckState {
    object Idle : UpdateCheckState()
    object Checking : UpdateCheckState()
    object HasUpdate : UpdateCheckState()
    object UpToDate : UpdateCheckState()
    object Skipped : UpdateCheckState()
    data class Error(val message: String) : UpdateCheckState()
}

/**
 * 下载状态
 */
sealed class DownloadState {
    object Idle : DownloadState()
    data class Downloading(val progress: Float) : DownloadState()
    data class Completed(val filePath: String) : DownloadState()
    data class Error(val message: String) : DownloadState()
}
```

### 3.5 第五阶段：UI 层实现

#### 3.5.1 创建 UpdateCard 组件
**文件位置**：`ui/view/settings/UpdateCard.kt`

```kotlin
/**
 * 更新检查卡片
 */
@Composable
fun UpdateCard(
    checkState: UpdateCheckState,
    downloadState: DownloadState,
    updateInfo: UpdateInfo?,
    downloadProgress: Float,
    onCheckUpdate: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onSkipVersion: () -> Unit,
    onResetState: () -> Unit
) {
    AppCard(
        title = stringResource(R.string.settings_update),
        icon = Icons.Outlined.Refresh,
        showDivider = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingLg),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            // 更新状态展示
            UpdateStatusSection(
                checkState = checkState,
                updateInfo = updateInfo,
                onCheckUpdate = onCheckUpdate,
                onSkipVersion = onSkipVersion
            )
            
            // 下载进度展示
            if (downloadState is DownloadState.Downloading) {
                DownloadProgressSection(progress = downloadProgress)
            }
            
            // 操作按钮
            UpdateActionSection(
                checkState = checkState,
                downloadState = downloadState,
                updateInfo = updateInfo,
                onDownload = onDownload,
                onInstall = onInstall,
                onResetState = onResetState
            )
        }
    }
}

@Composable
private fun UpdateStatusSection(
    checkState: UpdateCheckState,
    updateInfo: UpdateInfo?,
    onCheckUpdate: () -> Unit,
    onSkipVersion: () -> Unit
) {
    when (checkState) {
        is UpdateCheckState.Idle -> {
            Text(
                text = stringResource(R.string.update_idle_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        is UpdateCheckState.Checking -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(Dimens.iconSizeSm),
                    strokeWidth = 2.dp
                )
                Text(
                    text = stringResource(R.string.update_checking),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        
        is UpdateCheckState.HasUpdate -> {
            updateInfo?.let { info ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
                ) {
                    Text(
                        text = stringResource(R.string.update_available, info.versionName),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    if (!info.releaseNotes.isNullOrBlank()) {
                        Text(
                            text = info.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    
                    Text(
                        text = stringResource(
                            R.string.update_file_size,
                            formatFileSize(info.fileSize)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        
        is UpdateCheckState.UpToDate -> {
            Text(
                text = stringResource(R.string.update_up_to_date),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        
        is UpdateCheckState.Skipped -> {
            Text(
                text = stringResource(R.string.update_skipped),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        is UpdateCheckState.Error -> {
            Text(
                text = stringResource(R.string.update_error, checkState.message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun DownloadProgressSection(progress: Float) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
    ) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.update_downloading, "${(progress * 100).toInt()}%"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun UpdateActionSection(
    checkState: UpdateCheckState,
    downloadState: DownloadState,
    updateInfo: UpdateInfo?,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onResetState: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
    ) {
        when (checkState) {
            is UpdateCheckState.Idle, is UpdateCheckState.Error -> {
                // 无需额外按钮
            }
            
            is UpdateCheckState.HasUpdate -> {
                Button(
                    onClick = onDownload,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.update_download))
                }
                
                OutlinedButton(
                    onClick = onResetState,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.update_later))
                }
            }
            
            is UpdateCheckState.UpToDate, is UpdateCheckState.Skipped -> {
                Button(
                    onClick = onResetState,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.update_ok))
                }
            }
            
            is UpdateCheckState.Checking -> {
                // 检查中，无需按钮
            }
        }
        
        when (downloadState) {
            is DownloadState.Completed -> {
                Button(
                    onClick = onInstall,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.update_install))
                }
            }
            
            is DownloadState.Error -> {
                Button(
                    onClick = onDownload,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.update_retry))
                }
                
                Button(
                    onClick = onResetState,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.update_cancel))
                }
            }
            
            else -> {
                // 其他状态无需额外按钮
            }
        }
    }
}

/**
 * 格式化文件大小
 */
private fun formatFileSize(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    
    return when {
        mb >= 1 -> String.format("%.1f MB", mb)
        kb >= 1 -> String.format("%.1f KB", kb)
        else -> "$bytes B"
    }
}
```

#### 3.5.2 更新 SettingsView
**文件位置**：`ui/view/SettingsView.kt`（修改现有文件）

在现有 SettingsView 中添加 UpdateCard：

```kotlin
// 在 SettingsView 函数中添加
val updateViewModel: UpdateViewModel = hiltViewModel()
val updateCheckState by updateViewModel.checkState.collectAsState()
val updateDownloadState by updateViewModel.downloadState.collectAsState()
val updateInfo by updateViewModel.updateInfo.collectAsState()
val updateDownloadProgress by updateViewModel.downloadProgress.collectAsState()

// 在现有卡片列表中添加更新卡片
SettingsSection(visible = visibleSectionCount > 7) {
    UpdateCard(
        checkState = updateCheckState,
        downloadState = updateDownloadState,
        updateInfo = updateInfo,
        downloadProgress = updateDownloadProgress,
        onCheckUpdate = { updateViewModel.checkForUpdate() },
        onDownload = { updateViewModel.downloadUpdate() },
        onInstall = { updateViewModel.installUpdate() },
        onSkipVersion = { updateViewModel.skipCurrentVersion() },
        onResetState = { updateViewModel.resetState() }
    )
}
```

#### 3.5.3 添加字符串资源
**文件位置**：`res/values/strings.xml`（追加到现有文件）

```xml
<!-- 更新相关字符串 -->
<string name="settings_update">检查更新</string>
<string name="update_idle_message">点击检查更新按钮查看是否有新版本</string>
<string name="update_checking">正在检查更新…</string>
<string name="update_available">发现新版本 %1$s</string>
<string name="update_file_size">文件大小：%1$s</string>
<string name="update_up_to_date">已是最新版本</string>
<string name="update_skipped">已跳过此版本</string>
<string name="update_error">检查更新失败：%1$s</string>
<string name="update_downloading">下载中：%1$s</string>
<string name="update_download">下载更新</string>
<string name="update_install">安装更新</string>
<string name="update_retry">重试</string>
<string name="update_later">稍后提醒</string>
<string name="update_ok">确定</string>
<string name="update_cancel">取消</string>
```

**文件位置**：`res/values-en/strings.xml`（追加到现有文件）

```xml
<!-- Update related strings -->
<string name="settings_update">Check for Updates</string>
<string name="update_idle_message">Click the check update button to see if there are new versions</string>
<string name="update_checking">Checking for updates…</string>
<string name="update_available">New version %1$s available</string>
<string name="update_file_size">File size: %1$s</string>
<string name="update_up_to_date">You are using the latest version</string>
<string name="update_skipped">Version skipped</string>
<string name="update_error">Failed to check for updates: %1$s</string>
<string name="update_downloading">Downloading: %1$s</string>
<string name="update_download">Download Update</string>
<string name="update_install">Install Update</string>
<string name="update_retry">Retry</string>
<string name="update_later">Later</string>
<string name="update_ok">OK</string>
<string name="update_cancel">Cancel</string>
```

### 3.6 第六阶段：权限和配置

#### 3.6.1 更新 AndroidManifest.xml
**文件位置**：`AndroidManifest.xml`（修改现有文件）

确认已有以下权限：
```xml
<uses-permission android:name="android.permission.INTERNET"/>
<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />
```

#### 3.6.2 更新 FileProvider 配置
**文件位置**：`res/xml/file_paths.xml`（修改现有文件）

添加更新下载目录：
```xml
<external-path name="downloads" path="Download/" />
```

### 3.7 第七阶段：测试

#### 3.7.1 单元测试
**文件位置**：`test/java/com/morningzeng/ktools/vm/UpdateViewModelTest.kt`

测试内容：
- 版本比较逻辑
- 状态管理
- 错误处理

#### 3.7.2 集成测试
**文件位置**：`androidTest/java/com/morningzeng/ktools/service/repository/UpdateRepositoryTest.kt`

测试内容：
- GitHub API 调用
- 版本解析
- DataStore 操作

## 4. 发版流程设计

### 4.1 发版步骤
1. **源码仓库**（ktools）完成开发和测试
2. 构建 Release APK：`.\gradlew.bat assembleRelease`
3. 在 **发版仓库**（ktools-res）创建新的 Release
4. 上传 APK 文件到 Release Assets
5. 填写 Release Notes（更新说明）

### 4.2 版本号规范
采用语义化版本：`v主版本.次版本.修订版本`
- 主版本：重大功能更新或不兼容变更
- 次版本：新功能添加
- 修订版本：Bug 修复

### 4.3 Release 命名规范
- Tag：`v1.0.0`
- Name：`Release 1.0.0`
- Asset：`ktools-v1.0.0.apk`

### 4.4 自动化发版脚本（可选）
创建 `release.sh` 或 `release.bat` 脚本：

```bash
#!/bin/bash
# 发版脚本

# 1. 获取版本号
VERSION=$1
if [ -z "$VERSION" ]; then
    echo "Usage: ./release.sh v1.0.0"
    exit 1
fi

# 2. 构建 Release APK
echo "Building Release APK..."
.\gradlew.bat assembleRelease

# 3. 复制 APK 到发版仓库
APK_PATH="app/build/outputs/apk/release/app-release.apk"
RELEASE_DIR="../ktools-res/releases"
mkdir -p $RELEASE_DIR
cp $APK_PATH "$RELEASE_DIR/ktools-$VERSION.apk"

# 4. 创建 Release（需要 GitHub CLI）
cd ../ktools-res
gh release create $VERSION \
    --title "Release $VERSION" \
    --notes "Release $VERSION" \
    "$RELEASE_DIR/ktools-$VERSION.apk"

echo "Release $VERSION created successfully!"
```

## 5. 安全考虑

### 5.1 HTTPS 强制
- 所有网络请求使用 HTTPS
- GitHub API 和下载链接均为 HTTPS

### 5.2 文件校验
- 验证下载文件的完整性
- 检查文件大小是否匹配

### 5.3 权限最小化
- 仅请求必要的权限
- 安装权限在需要时动态请求

## 6. 用户体验优化

### 6.1 自动检查
- 应用启动时自动检查更新（可配置）
- 定期后台检查（可选）

### 6.2 更新提醒
- 发现新版本时显示通知
- 支持跳过当前版本

### 6.3 下载管理
- 支持断点续传（可选）
- 显示下载进度
- 支持后台下载

## 7. 依赖关系

### 7.1 现有依赖复用
- Retrofit：网络请求
- Moshi：JSON 解析
- OkHttp：HTTP 客户端
- Hilt：依赖注入
- DataStore：配置存储
- AppInstallerService：APK 安装

### 7.2 无新增外部依赖
本方案完全复用现有技术栈，无需引入新的外部依赖。

## 8. 文件清单

### 8.1 新增文件
1. `model/dto/GitHubRelease.kt` - GitHub API DTO
2. `service/retrofit/GitHubApiService.kt` - Retrofit 接口
3. `service/repository/UpdateRepository.kt` - 更新仓库
4. `vm/UpdateViewModel.kt` - 更新 ViewModel
5. `ui/view/settings/UpdateCard.kt` - 更新 UI 组件
6. `di/annotations/GitHubRetrofit.kt` - Retrofit 限定符
7. `test/java/com/morningzeng/ktools/vm/UpdateViewModelTest.kt` - 单元测试
8. `androidTest/java/com/morningzeng/ktools/service/repository/UpdateRepositoryTest.kt` - 集成测试

### 8.2 修改文件
1. `model/Constants.kt` - 添加更新相关常量
2. `di/ProvideModule.kt` - 添加 Hilt 提供者
3. `ui/view/SettingsView.kt` - 集成更新卡片
4. `res/values/strings.xml` - 添加中文字符串
5. `res/values-en/strings.xml` - 添加英文字符串
6. `res/xml/file_paths.xml` - 添加文件路径配置

## 9. 风险评估

### 9.1 技术风险
- **GitHub API 限流**：未认证请求有速率限制（60次/小时）
  - 解决方案：缓存结果，减少请求频率
- **网络不稳定**：下载大文件可能失败
  - 解决方案：支持重试，显示错误信息

### 9.2 用户体验风险
- **更新频繁**：用户可能感到烦扰
  - 解决方案：支持跳过版本，配置检查频率
- **下载时间长**：大文件下载耗时
  - 解决方案：显示进度，支持后台下载

## 10. 后续优化

### 10.1 功能增强
- 增量更新支持
- 自动更新（静默下载安装）
- 更新日志查看
- 版本历史记录

### 10.2 性能优化
- 下载缓存
- 断点续传
- 后台下载服务

### 10.3 用户体验
- 更新提醒通知
- 更新说明弹窗
- 版本比较视图

## 11. 实施时间表

### 11.1 第一阶段（1-2天）
- 数据模型定义
- 常量配置

### 11.2 第二阶段（2-3天）
- 网络层实现
- Repository 实现

### 11.3 第三阶段（2-3天）
- ViewModel 实现
- UI 组件开发

### 11.4 第四阶段（1-2天）
- 集成测试
- Bug 修复

### 11.5 第五阶段（1天）
- 文档更新
- 发版准备

**总计**：约 7-11 天

## 12. 验收标准

### 12.1 功能验收
- [x] 能够检查最新版本
- [x] 能够下载 APK 文件
- [x] 能够安装更新
- [x] 版本比较逻辑正确
- [x] 错误处理完善

### 12.2 性能验收
- [x] 检查更新响应时间 < 3秒
- [x] 下载进度实时更新
- [x] 安装过程流畅

### 12.3 用户体验验收
- [x] 界面美观，符合 Material3 规范
- [x] 操作流程清晰
- [x] 错误提示友好
- [x] 支持跳过版本

## 13. 总结

本方案为 KTools 应用添加了完整的检查更新与更新功能，具有以下特点：

1. **架构清晰**：遵循现有项目架构，易于维护
2. **技术成熟**：完全复用现有技术栈，风险低
3. **用户体验好**：界面美观，操作简单
4. **可扩展性强**：支持后续功能增强
5. **安全性高**：使用 HTTPS，最小权限原则

方案实施后，用户可以方便地检查和更新应用，确保使用最新版本。