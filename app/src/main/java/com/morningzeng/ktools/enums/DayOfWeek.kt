package com.morningzeng.ktools.enums

import androidx.annotation.StringRes
import com.morningzeng.ktools.R
import java.io.Serializable

/**
 * 星期枚举（ISO 标准）
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
enum class DayOfWeek(
    val code: Int,
    @StringRes val descResId: Int
) : Serializable {
    MONDAY(1, R.string.day_of_week_monday),
    TUESDAY(2, R.string.day_of_week_tuesday),
    WEDNESDAY(3, R.string.day_of_week_wednesday),
    THURSDAY(4, R.string.day_of_week_thursday),
    FRIDAY(5, R.string.day_of_week_friday),
    SATURDAY(6, R.string.day_of_week_saturday),
    SUNDAY(7, R.string.day_of_week_sunday),
}
