package com.morningzeng.ktools.utils

import android.content.Context
import com.morningzeng.ktools.R
import java.util.Locale

/**
 * @author Morning Zeng
 * @since 2025-03-13
 */
fun Long.sizeHumanReadable(fractionDigits: Int = 2): String {
    return if (this < 1_024) {
        "$this B"
    } else if (this < 1_048_576) {
        "${this.div(1_024F).fixed(fractionDigits)} KB"
    } else if (this < 1_073_741_824) {
        "${this.div(1_048_576F).fixed(fractionDigits)} MB"
    } else {
        "${this.div(1.0737418E9F).fixed(fractionDigits)} GB"
    }
}

fun Long.timeHumanReadable(): String {
    val seconds = this.rem(60)
    val minutes = this.rem(3_600).div(60)
    val hours = this.rem(86_400).div(3_600)
    val days = this.div(86_400)
    if (days > 0) {
        return String.format(
            Locale.getDefault(),
            "%d天%02d:%02d:%02d",
            days,
            hours,
            minutes,
            seconds
        )
    }
    return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
}

/**
 * 将毫秒时长格式化为人类可读的字符串
 *
 * 用于显示应用使用时长，格式为：X小时X分钟、X分钟、不到1分钟
 *
 * @return 格式化后的时长字符串
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
fun Long.formatDuration(): String {
    val totalMinutes = this / (1000 * 60)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 -> "${hours}小时${minutes}分钟"
        minutes > 0 -> "${minutes}分钟"
        else -> "不到1分钟"
    }
}

/**
 * 将毫秒时长格式化为人类可读的字符串（国际化版本）
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
fun Long.formatDuration(context: Context): String {
    val totalMinutes = this / (1000 * 60)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 -> context.getString(R.string.duration_hours_minutes, hours, minutes)
        minutes > 0 -> context.getString(R.string.duration_minutes, minutes)
        else -> context.getString(R.string.duration_less_than_minute)
    }
}
