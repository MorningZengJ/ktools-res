package com.morningzeng.ktools.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.morningzeng.ktools.R

/**
 * 通知初始化器
 *
 * 负责创建通知渠道和调度每日提醒任务。
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
object NotificationInitializer {

    /**
     * 初始化通知系统
     *
     * @param context 应用上下文
     */
    fun initialize(context: Context) {
        createNotificationChannel(context)
        HolidayReminderWorker.scheduleIfNeeded(context)
    }

    /**
     * 创建通知渠道（Android 8.0+ 必需）
     */
    private fun createNotificationChannel(context: Context) {
        val name = context.getString(R.string.notification_channel_name)
        val description = context.getString(R.string.notification_channel_description)
        val importance = NotificationManager.IMPORTANCE_DEFAULT

        val channel = NotificationChannel(
            NotificationConstants.CHANNEL_ID,
            name,
            importance
        ).apply {
            this.description = description
        }

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }
}
