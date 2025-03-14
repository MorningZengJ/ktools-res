package com.morningzeng.ktools.utils

import java.math.RoundingMode
import java.util.Locale

/**
 * @author Morning Zeng
 * @since 2025-03-13
 */
fun Float.fixed(fractionDigits: Int, roundingMode: RoundingMode = RoundingMode.HALF_UP): Float {
    return toBigDecimal().setScale(fractionDigits, roundingMode).toFloat()
}

fun Float.percent(): String {
    return String.format(Locale.getDefault(), "%.2f%%", this.times(100))
}