package com.morningzeng.ktools.enums

import androidx.annotation.StringRes
import com.morningzeng.ktools.R
import java.io.Serializable

/**
 * 重复周期类型枚举
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
enum class RepeatType(
    val code: Int,
    @StringRes val descResId: Int
) : Serializable {
    /**
     * 每年重复（默认）
     * 需要：month + day + calendarType，year 可选
     */
    YEARLY(1, R.string.repeat_type_yearly),

    /**
     * 每月重复
     * 需要：day + calendarType
     */
    MONTHLY(2, R.string.repeat_type_monthly),

    /**
     * 每周重复
     * 需要：dayOfWeek（星期几）
     */
    WEEKLY(3, R.string.repeat_type_weekly),

    /**
     * 每天重复
     * 不需要日期信息
     */
    DAILY(4, R.string.repeat_type_daily),

    /**
     * 自定义天数重复
     * 需要：起始日期（year + month + day + calendarType）+ repeatInterval
     */
    CUSTOM(5, R.string.repeat_type_custom),
}
