package com.morningzeng.ktools.model.seal

import androidx.annotation.StringRes

/**
 * UI 消息密封类
 *
 * 用于 ViewModel 向 View 层传递可国际化的消息。
 * 替代直接传递硬编码字符串。
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
sealed class UiMessage {
    /** 资源消息，支持占位符 */
    data class Resource(@StringRes val resId: Int, val args: List<Any> = emptyList()) : UiMessage()

    /** 原始消息（仅用于日志/调试，不展示给用户） */
    data class Raw(val text: String) : UiMessage()
}
