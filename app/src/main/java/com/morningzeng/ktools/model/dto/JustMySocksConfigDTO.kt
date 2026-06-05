package com.morningzeng.ktools.model.dto

import com.morningzeng.ktools.model.Constants
import com.squareup.moshi.JsonClass

/**
 * JustMySocks 配置数据传输对象
 *
 * 统一字段名：host / serviceId / subscriptionId。
 * 既是网络/序列化 DTO，也是 ViewModel 层的配置模型。
 *
 * @author Morning Zeng
 * @since 2025-03-13
 */
@JsonClass(generateAdapter = true)
data class JustMySocksConfigDTO(
    val host: String = Constants.DEFAULT_JUST_MY_SOCKS_HOST,
    val serviceId: String = "",
    val subscriptionId: String = ""
)
