package com.morningzeng.ktools.notification

/**
 * 通知相关常量
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
object NotificationConstants {

    /** 通知渠道 ID */
    const val CHANNEL_ID = "holiday_reminder"

    /** 通知 ID */
    const val NOTIFICATION_ID = 1001

    /** WorkManager 任务名称 */
    const val WORK_NAME = "holiday_daily_reminder"

    /** 每日提醒目标小时（24 小时制） */
    const val TARGET_HOUR = 8
}
