package com.morningzeng.ktools.service

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.util.Base64
import androidx.core.content.pm.PackageInfoCompat
import com.morningzeng.ktools.model.dto.AppInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 本机应用扫描服务
 *
 * 扫描设备上已安装的应用，返回 [AppInfo] 列表。
 * 使用 [PackageManager] API 获取应用信息，兼容 Android 8.0+。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Singleton
class AppScannerService @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val usageStatsService: AppUsageStatsService
) {
    companion object {
        private const val ICON_SIZE = 48
        private const val ICON_QUALITY = 80
        private const val PROGRESS_EMIT_INTERVAL = 20
    }

    /**
     * 扫描事件
     */
    sealed class ScanEvent {
        /** 扫描进度 */
        data class Progress(val scannedCount: Int) : ScanEvent()

        /** 扫描完成 */
        data class Complete(val apps: List<AppInfo>) : ScanEvent()
    }

    /**
     * 扫描本机已安装应用（带进度回调）
     *
     * @return 扫描事件 Flow，包含进度更新和最终结果
     */
    fun scanInstalledAppsWithProgress(): Flow<ScanEvent> = flow {
        val pm = context.packageManager
        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // API 33+ (TIRAMISU): 使用 ApplicationInfoFlags 类型安全 API
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
        } else {
            // API 26-32: 使用传统 int flag 作为向下兼容方案
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
        }

        // 预先获取使用统计数据（避免重复查询）
        val todayStats = usageStatsService.getTodayUsageStats()
        val weeklyStats = usageStatsService.getWeeklyUsageStats()

        val total = packages.size
        val apps = mutableListOf<AppInfo>()
        var scannedCount = 0

        for (appInfo in packages) {
            val app = buildAppInfo(pm, appInfo, todayStats, weeklyStats)
            if (app != null) {
                apps.add(app)
            }
            scannedCount++

            // 每隔一定数量发射进度事件
            if (scannedCount % PROGRESS_EMIT_INTERVAL == 0 || scannedCount == total) {
                emit(ScanEvent.Progress(scannedCount))
            }
        }

        // 按名称排序后发射完成事件
        val sortedApps = apps.sortedBy { it.appName.lowercase() }
        emit(ScanEvent.Complete(sortedApps))
    }.flowOn(Dispatchers.IO)

    /**
     * 扫描本机已安装应用（兼容方法，保留向后兼容性）
     *
     * @return 全部应用信息列表（含系统应用），按名称排序
     */
    suspend fun scanInstalledApps(): List<AppInfo> {
        val pm = context.packageManager
        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // API 33+ (TIRAMISU): 使用 ApplicationInfoFlags 类型安全 API
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
        } else {
            // API 26-32: 使用传统 int flag 作为向下兼容方案
            @Suppress("DEPRECATION")
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
        }

        // 获取使用统计数据
        val todayStats = usageStatsService.getTodayUsageStats()
        val weeklyStats = usageStatsService.getWeeklyUsageStats()

        return packages
            .mapNotNull { appInfo -> buildAppInfo(pm, appInfo, todayStats, weeklyStats) }
            .sortedBy { it.appName.lowercase() }
    }

    /**
     * 构建 AppInfo 对象（包含使用时长数据）
     *
     * @param pm PackageManager
     * @param appInfo 应用信息
     * @param todayStats 今日使用统计
     * @param weeklyStats 本周使用统计
     */
    private fun buildAppInfo(
        pm: PackageManager,
        appInfo: ApplicationInfo,
        todayStats: Map<String, android.app.usage.UsageStats>,
        weeklyStats: Map<String, android.app.usage.UsageStats>
    ): AppInfo? {
        return try {
            val packageInfo = pm.getPackageInfo(appInfo.packageName, 0)
            val apkFile = java.io.File(appInfo.sourceDir)
            val splits = appInfo.splitSourceDirs?.toList() ?: emptyList()
            val totalSize = apkFile.length() + splits.sumOf { java.io.File(it).length() }
            val packageName = appInfo.packageName

            AppInfo(
                packageName = packageName,
                appName = pm.getApplicationLabel(appInfo).toString(),
                versionName = packageInfo.versionName ?: "",
                versionCode = PackageInfoCompat.getLongVersionCode(packageInfo),
                apkSize = totalSize,
                apkPath = appInfo.sourceDir,
                splitPaths = splits,
                iconBase64 = encodeIcon(pm.getApplicationIcon(appInfo)),
                isSystemApp = isSystemApp(appInfo),
                firstInstallTime = packageInfo.firstInstallTime,
                todayUsageTime = todayStats[packageName]?.totalTimeInForeground ?: 0L,
                weeklyUsageTime = weeklyStats[packageName]?.totalTimeInForeground ?: 0L,
                lastUsedTime = weeklyStats[packageName]?.lastTimeUsed ?: 0L
            )
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 判断是否为系统应用
     */
    private fun isSystemApp(appInfo: ApplicationInfo): Boolean {
        return (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
    }

    /**
     * 将应用图标编码为 Base64 字符串
     */
    private fun encodeIcon(drawable: android.graphics.drawable.Drawable): String {
        return try {
            val bitmap = when (drawable) {
                is BitmapDrawable -> drawable.bitmap
                else -> {
                    val bitmap = Bitmap.createBitmap(
                        drawable.intrinsicWidth.coerceAtLeast(1),
                        drawable.intrinsicHeight.coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888
                    )
                    val canvas = Canvas(bitmap)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                    bitmap
                }
            }

            val scaledBitmap = Bitmap.createScaledBitmap(bitmap, ICON_SIZE, ICON_SIZE, true)
            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.PNG, ICON_QUALITY, outputStream)
            Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            ""
        }
    }
}
