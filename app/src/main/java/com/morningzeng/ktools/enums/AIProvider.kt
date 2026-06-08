package com.morningzeng.ktools.enums

import com.morningzeng.ktools.R

/**
 * AI 服务商枚举
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
enum class AIProvider(
    val displayNameRes: Int,      // 显示名称资源 ID
    val defaultBaseUrl: String,   // 默认 API Base URL
    val defaultModel: String,     // 默认模型
    val keyPrefix: String,        // Key 前缀标识（用于遮掩显示）
    val isDomestic: Boolean       // 是否国内服务商
) {
    // 国际服务商
    OPENAI(
        displayNameRes = R.string.ai_provider_openai,
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
        keyPrefix = "sk-",
        isDomestic = false
    ),
    ANTHROPIC(
        displayNameRes = R.string.ai_provider_anthropic,
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModel = "claude-sonnet-4-20250514",
        keyPrefix = "sk-ant-",
        isDomestic = false
    ),
    GEMINI(
        displayNameRes = R.string.ai_provider_gemini,
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModel = "gemini-2.0-flash",
        keyPrefix = "AI",
        isDomestic = false
    ),

    // 国内服务商
    DEEPSEEK(
        displayNameRes = R.string.ai_provider_deepseek,
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultModel = "deepseek-chat",
        keyPrefix = "sk-",
        isDomestic = true
    ),
    QWEN(
        displayNameRes = R.string.ai_provider_qwen,
        defaultBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
        defaultModel = "qwen-turbo",
        keyPrefix = "sk-",
        isDomestic = true
    ),
    WENXIN(
        displayNameRes = R.string.ai_provider_wenxin,
        defaultBaseUrl = "https://aip.baidubce.com/rpc/2.0/ai_custom/v1/wenxinworkshop",
        defaultModel = "ernie-speed-128k",
        keyPrefix = "",
        isDomestic = true
    ),
    KIMI(
        displayNameRes = R.string.ai_provider_kimi,
        defaultBaseUrl = "https://api.moonshot.cn/v1",
        defaultModel = "moonshot-v1-8k",
        keyPrefix = "sk-",
        isDomestic = true
    ),

    // 自定义
    CUSTOM(
        displayNameRes = R.string.ai_provider_custom,
        defaultBaseUrl = "",
        defaultModel = "",
        keyPrefix = "",
        isDomestic = false
    );

    companion object {
        /** 获取国内服务商列表 */
        fun domesticProviders(): List<AIProvider> =
            entries.filter { it.isDomestic }

        /** 获取国际服务商列表（不含自定义） */
        fun internationalProviders(): List<AIProvider> =
            entries.filter { !it.isDomestic && it != CUSTOM }
    }
}
