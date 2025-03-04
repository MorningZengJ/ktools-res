package com.morningzeng.ktools.enums

import java.io.Serializable

/**
 * @author Morning Zeng
 * @since 2025-02-12
 */
enum class CalendarType(val code: Int, val desc: String) : Serializable {
    /**
     * 阴历
     */
    LUNAR(1, "阴历"),

    /**
     * 阳历
     */
    SOLAR(2, "阳历"),
}