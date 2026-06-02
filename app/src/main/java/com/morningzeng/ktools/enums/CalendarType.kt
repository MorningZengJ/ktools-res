package com.morningzeng.ktools.enums

import androidx.annotation.StringRes
import com.morningzeng.ktools.R
import java.io.Serializable

/**
 * 日历类型枚举
 *
 * @author Morning Zeng
 * @since 2025-02-12
 */
enum class CalendarType(
    val code: Int,
    val desc: String,
    @StringRes val descResId: Int
) : Serializable {
    /**
     * 阴历（农历）
     */
    LUNAR(1, "阴历", R.string.calendar_type_lunar),

    /**
     * 阳历（公历）
     */
    SOLAR(2, "阳历", R.string.calendar_type_solar),
}
