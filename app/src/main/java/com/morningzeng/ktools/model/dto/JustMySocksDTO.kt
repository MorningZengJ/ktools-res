package com.morningzeng.ktools.model.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * {"monthly_bw_limit_b":500000000000,"bw_counter_b":43235397571,"bw_reset_day_of_month":4}
 * @author Morning Zeng
 * @since 2025-03-12
 */
@JsonClass(generateAdapter = true)
data class JustMySocksDTO(
    @Json(name = "monthly_bw_limit_b") var total: Long = Long.MAX_VALUE,
    @Json(name = "bw_counter_b") var counter: Long = 0,
    @Json(name = "bw_reset_day_of_month") var reset: Int = 1
)
