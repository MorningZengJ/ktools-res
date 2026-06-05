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
import kotlinx.coroutines.withContext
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
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val ICON_SIZE = 48
        private const val ICON_QUALITY = 80
    }

    /**
     * 扫描本机已安装应用
     *
     * @param includeSystemApps 是否包含系统应用
     * @return 应用信息列表，按名称排序
     */
    suspend fun scanInstalledApps(includeSystemApps: Boolean = false): List<AppInfo> {
        return withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)

            packages
                .filter { includeSystemApps || !isSystemApp(it) }
                .mapNotNull { appInfo -> buildAppInfo(pm, appInfo) }
                .sortedBy { it.appName.lowercase() }
        }
    }

    /**
     * 构建 AppInfo 对象
     */
    private fun buildAppInfo(pm: PackageManager, appInfo: ApplicationInfo): AppInfo? {
        return try {
            val packageInfo = pm.getPackageInfo(appInfo.packageName, 0)
            val apkFile = java.io.File(appInfo.sourceDir)

            AppInfo(
                packageName = appInfo.packageName,
                appName = pm.getApplicationLabel(appInfo).toString(),
                versionName = packageInfo.versionName ?: "",
                versionCode = PackageInfoCompat.getLongVersionCode(packageInfo),
                apkSize = apkFile.length(),
                apkPath = appInfo.sourceDir,
                iconBase64 = encodeIcon(pm.getApplicationIcon(appInfo)),
                isSystemApp = isSystemApp(appInfo),
                firstInstallTime = packageInfo.firstInstallTime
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
