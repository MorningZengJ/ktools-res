package com.morningzeng.ktools.model.seal

import androidx.annotation.StringRes

/**
 * 统一的操作结果密封类
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
sealed class OperationResult<out T> {
    /**
     * 操作成功
     */
    data class Success<T>(val data: T) : OperationResult<T>()

    /**
     * 操作失败
     *
     * @param message 错误消息（兜底文本）
     * @param errorRes 可选的 string resource ID，ViewModel 可优先使用
     * @param code HTTP 状态码等
     * @param cause 原始异常
     */
    data class Error(
        val message: String,
        @StringRes val errorRes: Int? = null,
        val code: Int? = null,
        val cause: Throwable? = null
    ) : OperationResult<Nothing>()

    /**
     * 加载中
     */
    object Loading : OperationResult<Nothing>()

    /**
     * 是否成功
     */
    val isSuccess: Boolean get() = this is Success

    /**
     * 是否失败
     */
    val isError: Boolean get() = this is Error

    /**
     * 是否加载中
     */
    val isLoading: Boolean get() = this is Loading

    /**
     * 获取数据（如果成功）
     */
    fun getOrNull(): T? = when (this) {
        is Success -> data
        else -> null
    }

    /**
     * 获取错误信息（如果失败）
     */
    fun errorMessageOrNull(): String? = when (this) {
        is Error -> message
        else -> null
    }

    /**
     * 转换数据
     */
    fun <R> map(transform: (T) -> R): OperationResult<R> = when (this) {
        is Success -> Success(transform(data))
        is Error -> Error(message, errorRes = errorRes, code = code, cause = cause)
        is Loading -> Loading
    }

    /**
     * 成功时执行操作
     */
    fun onSuccess(action: (T) -> Unit): OperationResult<T> {
        if (this is Success) action(data)
        return this
    }

    /**
     * 失败时执行操作
     */
    fun onError(action: (String) -> Unit): OperationResult<T> {
        if (this is Error) action(message)
        return this
    }

    /**
     * 加载中时执行操作
     */
    fun onLoading(action: () -> Unit): OperationResult<T> {
        if (this is Loading) action()
        return this
    }
}

/**
 * 扩展函数：将 Result 转换为 OperationResult
 */
fun <T> Result<T>.toOperationResult(): OperationResult<T> {
    return fold(
        onSuccess = { OperationResult.Success(it) },
        onFailure = { OperationResult.Error(it.message ?: "Unknown error", cause = it) }
    )
}

/**
 * 扩展函数：将 OperationResult 转换为 Result
 */
fun <T> OperationResult<T>.toResult(): Result<T> {
    return when (this) {
        is OperationResult.Success -> Result.success(data)
        is OperationResult.Error -> Result.failure(cause ?: Exception(message))
        is OperationResult.Loading -> Result.failure(IllegalStateException("Still loading"))
    }
}
