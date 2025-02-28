package com.example.ktools.enums

/**
 * @author Morning Zeng
 * @since 2025-02-12
 */
enum class CalendarType(val code: Int, val desc: String) {
    /**
     * 阴历
     */
    LUNAR(1, "阴历"),

    /**
     * 阳历
     */
    SOLAR(2, "阳历"),
}