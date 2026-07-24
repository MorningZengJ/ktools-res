package com.morningzeng.ktools.utils

import android.util.Log

/**
 * 日志工具类，统一封装 [Log] 调用。
 *
 * 所有网络请求、API 调用的异常应在 catch 块中通过此类输出到 Logcat。
 *
 * @author Morning Zeng
 * @since 2026-07-24
 */
object Logger {

    /**
     * 输出错误日志（附带异常堆栈）
     */
    fun e(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.e(tag, message, throwable)
        } else {
            Log.e(tag, message)
        }
    }

    /**
     * 输出警告日志
     */
    fun w(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.w(tag, message, throwable)
        } else {
            Log.w(tag, message)
        }
    }

    /**
     * 输出信息日志
     */
    fun i(tag: String, message: String) {
        Log.i(tag, message)
    }

    /**
     * 输出调试日志
     */
    fun d(tag: String, message: String) {
        Log.d(tag, message)
    }
}
