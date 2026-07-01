package com.morningzeng.ktools.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log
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
     * 提交安装会话，触发系统安装界面
     *
     * @param sessionId 会话 ID
     * @throws Exception 提交失败
     */
    fun commitInstallSession(sessionId: Int) {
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
    }

    /**
     * 安装单个 APK（准备 + 提交）
     *
     * @param apkFile APK 文件
     * @return 会话 ID
     */
    suspend fun installApk(apkFile: File): Int {
        val sessionId = prepareInstallSession(apkFile)
        commitInstallSession(sessionId)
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
}
