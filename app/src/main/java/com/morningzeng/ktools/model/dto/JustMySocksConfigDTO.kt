package com.morningzeng.ktools.model.dto

import com.morningzeng.ktools.model.Constants
import com.squareup.moshi.JsonClass

/**
 * @author Morning Zeng
 * @since 2025-03-13
 */
@JsonClass(generateAdapter = true)
data class JustMySocksConfigDTO(
    var host: String = Constants.DEFAULT_JUST_MY_SOCKS_HOST,
    var service: String = "",
    var id: String = ""
)
