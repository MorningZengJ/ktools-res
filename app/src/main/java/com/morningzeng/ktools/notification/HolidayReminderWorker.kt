package com.morningzeng.ktools.notification

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.morningzeng.ktools.MainActivity
import com.morningzeng.ktools.R
import com.morningzeng.ktools.service.repository.TagRepository
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.service.repository.HolidayRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * 节假日每日提醒 Worker
 *
 * 每天在用户配置的时间（默认 6:00）后执行一次，检查当天是否有节假日，
 * 如果有则推送当天节假日通知，否则推送最近的节假日及其剩余天数。
 * 支持提前提醒天数配置，可提前 N 天通知即将到来的节日。
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
@HiltWorker
class HolidayReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val holidayRepository: HolidayRepository,
    private val tagRepository: TagRepository,
    private val calendarService: CalendarService,
    private val dataStore: DataStore<Preferences>
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val result = try {
            val today = LocalDate.now().toString()
            val prefs = dataStore.data.first()
            val lastDate = prefs[Constants.Settings.lastNotificationDateKey]

            if (lastDate == today) return Result.success()

            executeReminder()

            dataStore.edit { it[Constants.Settings.lastNotificationDateKey] = today }
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "HolidayReminderWorker failed (attempt $runAttemptCount)", e)
            if (runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.failure()
            }
        }

        // 无论成功与否，重新调度下一次提醒
        try {
            val prefs = dataStore.data.first()
            val hour = prefs[Constants.Settings.reminderHourKey]
                ?: NotificationConstants.DEFAULT_HOUR
            schedule(applicationContext, hour)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to reschedule reminder", e)
        }

        return result
    }

    /**
     * 执行提醒逻辑
     *
     * 检查所有节假日，优先展示今天的节日，否则展示即将到来的节日。
     * advanceDays = 0：仅当天通知，但始终在通知中显示最近节日的剩余天数。
     * advanceDays > 0：仅在最近节日距离 ≤ advanceDays 时才发送通知。
     * distance < 0 表示日期配置异常或重复次数已耗尽，静默跳过。
     */
    private suspend fun executeReminder() {
        val cache = holidayRepository.getHolidaysWithVirtual().first()
        val holidays = cache.holidays
        if (holidays.isEmpty()) return

        val prefs = dataStore.data.first()
        val advanceDays = prefs[Constants.Settings.advanceDaysKey]
            ?: NotificationConstants.DEFAULT_ADVANCE_DAYS

        val todayHolidays = mutableListOf<Holiday>()
        val futureHolidays = mutableListOf<Pair<Holiday, Int>>()

        for (holiday in holidays) {
            val distance = cache.distanceMap[holiday.id]
                ?: calendarService.calculateDistance(
                    holiday.year, holiday.month, holiday.day,
                    holiday.calendarType, holiday.repeatType,
                    holiday.repeatInterval, holiday.dayOfWeek
                )
            when {
                distance == 0 -> todayHolidays.add(holiday)
                distance ?: 0 > 0 -> futureHolidays.add(holiday to distance!!)
            }
        }

        // advanceDays > 0 时，筛选范围内的即将到来的节日
        val inRangeUpcoming = if (advanceDays > 0) {
            futureHolidays.filter { it.second <= advanceDays }
        } else {
            emptyList()
        }

        // advanceDays = 0：仅当天通知（不展示即将到来）
        // advanceDays > 0：当天 + 范围内的即将到来
        val shouldNotify = todayHolidays.isNotEmpty() || inRangeUpcoming.isNotEmpty()

        if (!shouldNotify) return

        val message = buildNotificationMessage(todayHolidays, inRangeUpcoming)
        sendNotification(message)
    }

    /**
     * 构建通知内容
     *
     * 优先展示今天的节日；同时展示提前天数内即将到来的节日。
     */
    internal suspend fun buildNotificationMessage(
        todayHolidays: List<Holiday>,
        upcomingHolidays: List<Pair<Holiday, Int>>
    ): String {
        val todayMsg = if (todayHolidays.isNotEmpty()) buildTodayMessage(todayHolidays) else null
        val upcomingMsg = if (upcomingHolidays.isNotEmpty()) {
            val messages = mutableListOf<String>()
            for ((holiday, days) in upcomingHolidays.sortedBy { it.second }) {
                messages.add(buildUpcomingMessage(holiday, days))
            }
            messages.joinToString("\n")
        } else null

        return when {
            todayMsg != null && upcomingMsg != null -> "$todayMsg\n$upcomingMsg"
            todayMsg != null -> todayMsg
            upcomingMsg != null -> upcomingMsg
            else -> applicationContext.getString(R.string.notification_no_holidays)
        }
    }

    /**
     * 获取节假日的标签列表
     */
    private suspend fun getHolidayTags(holidayId: Long): List<HolidayTag> {
        val tagIds = tagRepository.getTagIdsForHoliday(holidayId)
        return tagIds.mapNotNull { tagRepository.getTag(it) }
    }

    /**
     * 构建今日通知消息
     */
    private suspend fun buildTodayMessage(holidays: List<Holiday>): String {
        if (holidays.size == 1) {
            val holiday = holidays.first()
            val tags = getHolidayTags(holiday.id)
            val primaryType = tags.firstOrNull()?.type
            val emoji = calendarService.getNotificationEmoji(tags)

            return when (primaryType) {
                TagType.WARM ->
                    applicationContext.getString(R.string.notification_today_birthday, holiday.title)
                TagType.DIGNIFIED, TagType.NOSTALGIC ->
                    applicationContext.getString(R.string.notification_today_anniversary, holiday.title)
                TagType.RELAXED ->
                    applicationContext.getString(R.string.notification_today_subscription, holiday.title)
                TagType.SOLEMN, TagType.SORROWFUL ->
                    applicationContext.getString(R.string.notification_today_memorial, emoji, holiday.title)
                else ->
                    applicationContext.getString(R.string.notification_today_festival_with_emoji, emoji, holiday.title)
            }
        }

        val names = holidays.joinToString(applicationContext.getString(R.string.list_separator)) { it.title }
        val firstEmoji = calendarService.getNotificationEmoji(getHolidayTags(holidays.first().id))
        return applicationContext.getString(R.string.notification_today_multiple, firstEmoji, holidays.size, names)
    }

    /**
     * 构建即将到来的节日消息
     */
    private suspend fun buildUpcomingMessage(holiday: Holiday, days: Int): String {
        val tags = getHolidayTags(holiday.id)
        val primaryType = tags.firstOrNull()?.type
        val emoji = calendarService.getNotificationEmoji(tags)
        val isMemorial = primaryType == TagType.SOLEMN || primaryType == TagType.SORROWFUL

        return when {
            days == 1 && isMemorial ->
                applicationContext.getString(R.string.notification_upcoming_tomorrow_memorial, holiday.title)
            days == 1 ->
                applicationContext.getString(R.string.notification_upcoming_tomorrow, holiday.title)
            days <= 3 ->
                applicationContext.getString(R.string.notification_upcoming_3days, holiday.title, days)
            days <= 7 ->
                applicationContext.getString(R.string.notification_upcoming_week, holiday.title, days)
            else ->
                applicationContext.getString(R.string.notification_upcoming_normal, holiday.title, days)
        }
    }

    /**
     * 发送通知
     */
    private fun sendNotification(message: String) {
        if (ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            applicationContext,
            NotificationConstants.CHANNEL_ID
        )
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(applicationContext.getString(R.string.notification_title))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext)
            .notify(NotificationConstants.NOTIFICATION_ID, notification)
    }

    companion object {

        private const val TAG = "HolidayReminderWorker"

        /**
         * 调度每日提醒
         *
         * 使用 OneTimeWorkRequest + 自我重新调度，确保精确对齐到配置的时间。
         * 通过 try-catch-finally 保证即使异常也能重新调度。
         *
         * @param context 应用上下文
         * @param hour 提醒小时（24 小时制）
         */
        fun schedule(context: Context, hour: Int = NotificationConstants.DEFAULT_HOUR) {
            val delay = calculateDelayToTarget(hour)
            val request = OneTimeWorkRequestBuilder<HolidayReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .addTag(NotificationConstants.WORK_NAME)
                .build()

            @Suppress("DEPRECATION")
            WorkManager.getInstance(context).enqueueUniqueWork(
                NotificationConstants.WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        /**
         * 按需调度（仅当无 pending work 时）
         *
         * 用于 App 启动时恢复断裂的调度链，避免覆盖已有调度。
         */
        fun scheduleIfNeeded(context: Context, hour: Int = NotificationConstants.DEFAULT_HOUR) {
            val workInfos = @Suppress("DEPRECATION")
            WorkManager.getInstance(context)
                .getWorkInfosForUniqueWork(NotificationConstants.WORK_NAME)
                .get()
            val hasPending = workInfos.any {
                it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING
            }
            if (!hasPending) {
                schedule(context, hour)
            }
        }

        /**
         * 清除当天通知记录并立即发送通知
         */
        suspend fun clearAndResend(context: Context, dataStore: DataStore<Preferences>) {
            dataStore.edit { it.remove(Constants.Settings.lastNotificationDateKey) }
            val request = OneTimeWorkRequestBuilder<HolidayReminderWorker>()
                .setInitialDelay(0, TimeUnit.MILLISECONDS)
                .addTag(NotificationConstants.WORK_NAME)
                .build()
            @Suppress("DEPRECATION")
            WorkManager.getInstance(context).enqueueUniqueWork(
                NotificationConstants.WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        /**
         * 计算距离下一个目标时间的延迟毫秒数
         */
        private fun calculateDelayToTarget(hour: Int): Long {
            val now = LocalDateTime.now()
            var target = now.toLocalDate().atTime(LocalTime.of(hour, 0))
            if (now.isAfter(target)) {
                target = target.plusDays(1)
            }
            return Duration.between(now, target).toMillis()
        }
    }
}
