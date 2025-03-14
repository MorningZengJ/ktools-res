package com.morningzeng.ktools.utils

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

