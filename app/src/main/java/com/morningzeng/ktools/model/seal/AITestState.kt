package com.morningzeng.ktools.model.seal

import androidx.annotation.StringRes

/**
 * AI 连接测试状态
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
sealed class AITestState {
    /** 未测试 */
    data object Idle : AITestState()

    /** 测试中 */
    data object Testing : AITestState()

    /** 测试成功 */
    data class Success(val latencyMs: Long) : AITestState()

    /** 测试失败 */
    data class Error(
        @StringRes val messageRes: Int,
        val args: List<Any> = emptyList()
    ) : AITestState()
}

/**
 * AI 模型列表加载状态
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
sealed class AIModelLoadState {
    /** 未加载 */
    data object Idle : AIModelLoadState()

    /** 加载中 */
    data object Loading : AIModelLoadState()

    /** 加载成功 */
    data class Success(val models: List<String>) : AIModelLoadState()

    /** 加载失败 */
    data class Error(
        @StringRes val messageRes: Int,
        val args: List<Any> = emptyList()
    ) : AIModelLoadState()
}
