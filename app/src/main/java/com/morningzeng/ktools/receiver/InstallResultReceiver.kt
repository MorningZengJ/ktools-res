package com.morningzeng.ktools.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log

/**
 * APK 安装结果广播接收器
 *
 * 接收 [AppInstallerService] 通过 [PackageInstaller.Session.commit] 提交的安装结果广播。
 *
 * @author Morning Zeng
 * @since 2026-07-03
 */
class InstallResultReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "InstallResultReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE
        )
        val packageName = intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME)
        val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: ""

        when (status) {
            PackageInstaller.STATUS_SUCCESS ->
                Log.d(TAG, "Install succeeded: $packageName")
            PackageInstaller.STATUS_PENDING_USER_ACTION ->
                Log.d(TAG, "Install pending user action: $packageName")
            else ->
                Log.e(TAG, "Install failed: $packageName, $msg")
        }
    }
}
