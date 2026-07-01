package com.morningzeng.ktools.utils

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings

/**
 * 使用情况访问权限帮助工具
 *
 * 用于检查和请求 PACKAGE_USAGE_STATS 权限。
 * 该权限是受保护权限，用户必须在系统设置中手动授予。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
object UsageStatsPermissionHelper {

    /**
     * 检查是否已授予使用情况访问权限
     *
     * 使用 unsafeCheckOpNoThrow (API 29+) 避免代理检查的安全问题。
     * 由于项目 minSdk = 26 < 29，需要保留向下兼容代码。
     *
     * @param context 上下文
     * @return true 表示已授权，false 表示未授权
     */
    @Suppress("DEPRECATION")
    fun hasPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // API 29+ (Q): 使用 unsafeCheckOpNoThrow 避免代理检查的安全问题
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            // API 26-28: 使用 checkOpNoThrow 作为向下兼容方案
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /**
     * 创建跳转到使用情况访问设置页面的 Intent
     *
     * @return 跳转 Intent
     */
    fun createSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    }
}
