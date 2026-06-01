package com.morningzeng.ktools.model.dto

import com.morningzeng.ktools.utils.sizeHumanReadable
import com.morningzeng.ktools.utils.timeHumanReadable
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/**
 * {"monthly_bw_limit_b":500000000000,"bw_counter_b":43235397571,"bw_reset_day_of_month":4}
 * @author Morning Zeng
 * @since 2025-03-12
 */
@JsonClass(generateAdapter = true)
data class JustMySocksDTO(
    @Json(name = "monthly_bw_limit_b") var total: Long = -1,
    @Json(name = "bw_counter_b") var counter: Long = 0,
    @Json(name = "bw_reset_day_of_month") var reset: Int = 1
) {

    fun progress(): Float {
        return counter.toFloat().div(total.toFloat())
    }

    fun total(): String {
        return if (total == -1L) "N/A" else total.sizeHumanReadable()
    }

    fun used(): String {
        return counter.sizeHumanReadable()
    }

    fun remaining(): String {
        return if (total == -1L) "N/A" else (total - counter).sizeHumanReadable()
    }

    fun countdown(): Long {
        val now = LocalDateTime.now()
        val resetDate = if (now.dayOfMonth > reset) {
            LocalDateTime.of(now.plusMonths(1).withDayOfMonth(reset).toLocalDate(), LocalTime.MIN)
        } else {
            LocalDateTime.of(now.withDayOfMonth(reset).toLocalDate(), LocalTime.MIN)
        }
        return now.until(resetDate, ChronoUnit.SECONDS)
    }

    fun toString(countdown: Long): String {
        if (total == -1L) {
            return ""
        }
        return "总共${total.sizeHumanReadable()}, 已使用${counter.sizeHumanReadable()}, 下月${reset}号重置，距离重置剩余时间：${countdown.timeHumanReadable()}"
    }
}
