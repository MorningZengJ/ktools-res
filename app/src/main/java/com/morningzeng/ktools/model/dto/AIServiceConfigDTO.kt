package com.morningzeng.ktools.model.dto

import com.morningzeng.ktools.enums.AIProvider
import com.squareup.moshi.JsonClass

/**
 * AI 服务配置 DTO
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@JsonClass(generateAdapter = true)
data class AIServiceConfigDTO(
    /** 服务商类型 */
    val provider: AIProvider,
    /** 自定义或默认 Base URL */
    val baseUrl: String = provider.defaultBaseUrl,
    /** 使用的模型 */
    val model: String = provider.defaultModel,
    /** 是否启用 */
    val isEnabled: Boolean = true,
    /** 优先级（越小越优先，从 0 开始） */
    val priority: Int = 0,
    /** 上次测试时间戳（毫秒） */
    val lastTestTime: Long = 0L,
    /** 上次测试结果 */
    val lastTestResult: Boolean = false,
    /** 创建时间戳（毫秒） */
    val createdAt: Long = System.currentTimeMillis()
)
