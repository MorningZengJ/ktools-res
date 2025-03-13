package com.morningzeng.ktools.model.dto

import com.morningzeng.ktools.model.Constants

/**
 * @author Morning Zeng
 * @since 2025-03-13
 */
data class JustMySocksConfigDTO(
    var host: String = Constants.DEFAULT_JUST_MY_SOCKS_HOST,
    var service: String = "",
    var id: String = ""
)
