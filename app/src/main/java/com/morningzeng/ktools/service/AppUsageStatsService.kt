package com.morningzeng.ktools.service

import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import com.morningzeng.ktools.utils.UsageStatsPermissionHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 应用使用时长统计服务
 *
 * 使用 Android UsageStatsManager API 获取应用使用时长数据。
 * 需要用户授予 PACKAGE_USAGE_STATS 权限。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Singleton
class AppUsageStatsService @Inject constructor(
    @param:ApplicationContext private val context: Context
) {

    /**
     * 检查是否已授予使用情况访问权限
     *
     * @return true 表示已授权
     */
    fun hasPermission(): Boolean {
        return UsageStatsPermissionHelper.hasPermission(context)
    }

    /**
     * 获取指定时间范围内的应用使用统计
     *
     * @param startTime 开始时间戳（毫秒）
     * @param endTime 结束时间戳（毫秒），默认为当前时间
     * @return 包名到 UsageStats 的映射
     */
    fun getUsageStats(
        startTime: Long,
        endTime: Long = System.currentTimeMillis()
    ): Map<String, UsageStats> {
        if (!hasPermission()) return emptyMap()

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
        return stats?.associateBy { it.packageName } ?: emptyMap()
    }

    /**
     * 获取今日使用统计
     *
     * @return 包名到 UsageStats 的映射
     */
    fun getTodayUsageStats(): Map<String, UsageStats> {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return getUsageStats(calendar.timeInMillis)
    }

    /**
     * 获取本周使用统计
     *
     * @return 包名到 UsageStats 的映射
     */
    fun getWeeklyUsageStats(): Map<String, UsageStats> {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return getUsageStats(calendar.timeInMillis)
    }

    /**
     * 获取指定应用的今日使用时长
     *
     * @param packageName 应用包名
     * @return 使用时长（毫秒），未授权或无数据返回 0
     */
    fun getTodayUsageTime(packageName: String): Long {
        return getTodayUsageStats()[packageName]?.totalTimeInForeground ?: 0L
    }

    /**
     * 获取指定应用的本周使用时长
     *
     * @param packageName 应用包名
     * @return 使用时长（毫秒），未授权或无数据返回 0
     */
    fun getWeeklyUsageTime(packageName: String): Long {
        return getWeeklyUsageStats()[packageName]?.totalTimeInForeground ?: 0L
    }

    /**
     * 获取指定应用的最后使用时间
     *
     * @param packageName 应用包名
     * @return 最后使用时间戳（毫秒），未授权或无数据返回 0
     */
    fun getLastUsedTime(packageName: String): Long {
        return getWeeklyUsageStats()[packageName]?.lastTimeUsed ?: 0L
    }
}
