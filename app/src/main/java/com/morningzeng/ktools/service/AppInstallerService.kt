package com.morningzeng.ktools.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.morningzeng.ktools.model.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * APK 安装服务
 *
 * 使用 PackageInstaller Session API 安装 APK 文件。
 * Android 5.0+ 支持 Session-based installation。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Singleton
class AppInstallerService @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "AppInstallerService"
        private const val INSTALL_ACTION = "com.morningzeng.ktools.INSTALL_RESULT"
    }

    /**
     * 检查是否有安装 APK 的权限（Android 8.0+ 需要 REQUEST_INSTALL_PACKAGES）
     */
    fun canInstallPackages(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
    }

    /**
     * 创建跳转到"安装未知应用"权限设置页面的 Intent
     */
    fun createInstallPermissionIntent(): Intent {
        return Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * 创建安装会话并写入 APK 数据
     *
     * @param apkFile APK 文件
     * @return 会话 ID，用于后续提交
     * @throws Exception 会话创建或写入失败
     */
    suspend fun prepareInstallSession(apkFile: File): Int {
        return withContext(Dispatchers.IO) {
            val packageInstaller = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            )

            val sessionId = packageInstaller.createSession(params)
            Log.d(TAG, "创建安装会话: sessionId=$sessionId, file=${apkFile.name}")

            val session = packageInstaller.openSession(sessionId)
            session.openWrite("apk", 0, apkFile.length()).use { out ->
                apkFile.inputStream().use { input ->
                    val buffer = ByteArray(Constants.AppTransfer.TRANSFER_BUFFER_SIZE)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        out.write(buffer, 0, bytesRead)
                    }
                }
                session.fsync(out)
            }

            Log.d(TAG, "APK 数据已写入会话: sessionId=$sessionId")
            sessionId
        }
    }

    /**
     * 提交安装会话并通过 FileProvider 主动拉起安装确认界面
     *
     * @param sessionId 会话 ID
     * @param baseFile  base APK 文件（用于生成 FileProvider URI），null 时不拉起界面
     */
    fun commitInstallSession(sessionId: Int, baseFile: File? = null) {
        val packageInstaller = context.packageManager.packageInstaller
        val session = packageInstaller.openSession(sessionId)

        val intent = Intent(INSTALL_ACTION).apply {
            setPackage(context.packageName)
            putExtra(PackageInstaller.EXTRA_SESSION_ID, sessionId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            sessionId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )

        session.commit(pendingIntent.intentSender)
        Log.d(TAG, "安装会话已提交: sessionId=$sessionId")

        // 主动通过 FileProvider 拉起安装确认界面
        // Session API 的自动弹窗在某些 ROM 上行为不一致，这里补充显式触发
        if (baseFile != null && baseFile.exists()) {
            try {
                val apkUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    baseFile
                )
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(installIntent)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to launch install dialog via FileProvider", e)
            }
        }
    }

    /**
     * 安装单个 APK（准备 + 提交）
     *
     * @param apkFile APK 文件
     * @return 会话 ID
     * @throws InstallPermissionRequiredException 未授予安装权限
     */
    suspend fun installApk(apkFile: File): Int {
        if (!canInstallPackages()) {
            throw InstallPermissionRequiredException()
        }
        val sessionId = prepareInstallSession(apkFile)
        commitInstallSession(sessionId, apkFile)
        return sessionId
    }

    /**
     * 批量安装 APK（逐个触发安装界面）
     *
     * @param apkFiles APK 文件列表
     * @return 会话 ID 列表
     */
    suspend fun installApks(apkFiles: List<File>): List<Int> {
        return apkFiles.map { installApk(it) }
    }

    /**
     * 安装一组 APK（base + splits），全部写入同一个 PackageInstaller Session
     *
     * @param files 排序后的文件列表 [base, split1, split2, ...]
     * @return 会话 ID
     */
    suspend fun installApkGroup(files: List<File>): Int {
        if (!canInstallPackages()) {
            throw InstallPermissionRequiredException()
        }
        return withContext(Dispatchers.IO) {
            val packageInstaller = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            )

            val sessionId = packageInstaller.createSession(params)
            Log.d(TAG, "创建安装会话（split）: sessionId=$sessionId, files=${files.size}")

            val session = packageInstaller.openSession(sessionId)
            for ((index, file) in files.withIndex()) {
                val name = if (index == 0) "base.apk" else "split_$index.apk"
                session.openWrite(name, 0, file.length()).use { out ->
                    file.inputStream().use { input ->
                        input.copyTo(out)
                    }
                    session.fsync(out)
                }
                Log.d(TAG, "Split APK 已写入: $name (${file.length()} bytes)")
            }

            commitInstallSession(sessionId, files.first())
            sessionId
        }
    }
}

/**
 * 未授予安装权限时抛出的异常
 */
class InstallPermissionRequiredException : Exception(
    "REQUEST_INSTALL_PACKAGES permission not granted"
)
