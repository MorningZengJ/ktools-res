package com.morningzeng.ktools.notification

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.morningzeng.ktools.MainActivity
import com.morningzeng.ktools.R
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.service.CalendarService
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * 节假日每日提醒 Worker
 *
 * 每天早上 8:00 执行一次，检查当天是否有节假日，
 * 如果有则推送当天节假日通知，否则推送最近的节假日及其剩余天数。
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
@HiltWorker
class HolidayReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val holidayDAO: HolidayDAO,
    private val calendarService: CalendarService
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val holidays = holidayDAO.getAll().first()

        if (holidays.isEmpty()) {
            sendNotification(applicationContext.getString(R.string.notification_no_holidays))
            schedule(applicationContext)
            return Result.success()
        }

        val todayHolidays = mutableListOf<String>()
        val futureHolidays = mutableListOf<Pair<String, Int>>()

        for (holiday in holidays) {
            val month = holiday.month ?: continue
            val day = holiday.day ?: continue
            val distance = calendarService.calculateDistance(
                holiday.year, month, day, holiday.calendarType
            )
            when {
                distance == 0 -> todayHolidays.add(holiday.title)
                distance > 0 -> futureHolidays.add(holiday.title to distance)
            }
        }

        val message = buildNotificationMessage(todayHolidays, futureHolidays)
        sendNotification(message)
        schedule(applicationContext)

        return Result.success()
    }

    /**
     * 构建通知内容
     *
     * 优先展示今天的节日；无今天的节日时展示最近的节日。
     */
    private fun buildNotificationMessage(
        todayHolidays: List<String>,
        futureHolidays: List<Pair<String, Int>>
    ): String {
        if (todayHolidays.isNotEmpty()) {
            return applicationContext.getString(
                R.string.notification_today_holiday,
                todayHolidays.joinToString("、")
            )
        }

        if (futureHolidays.isNotEmpty()) {
            val nearest = futureHolidays.minByOrNull { it.second }!!
            return applicationContext.getString(
                R.string.notification_nearest_holiday,
                nearest.first,
                nearest.second
            )
        }

        return applicationContext.getString(R.string.notification_no_holidays)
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

        /**
         * 调度每日提醒（首次调用或重新调度）
         *
         * 使用 OneTimeWorkRequest + 自我重新调度，确保精确对齐到每天 8:00。
         */
        fun schedule(context: Context) {
            val delay = calculateDelayToTarget()
            val request = OneTimeWorkRequestBuilder<HolidayReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .addTag(NotificationConstants.WORK_NAME)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                NotificationConstants.WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        /**
         * 计算距离下一个目标时间（今天或明天 8:00）的延迟毫秒数
         */
        private fun calculateDelayToTarget(): Long {
            val now = LocalDateTime.now()
            var target = now.toLocalDate().atTime(LocalTime.of(NotificationConstants.TARGET_HOUR, 0))
            if (now.isAfter(target)) {
                target = target.plusDays(1)
            }
            return Duration.between(now, target).toMillis()
        }
    }
}
