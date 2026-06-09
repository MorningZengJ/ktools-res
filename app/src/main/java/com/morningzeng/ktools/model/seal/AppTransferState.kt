package com.morningzeng.ktools.model.seal

import androidx.annotation.StringRes
import com.morningzeng.ktools.model.dto.AppTransferResult
import java.io.File

/**
 * 应用传输状态密封类
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
sealed class AppTransferState {
    /** 空闲 */
    data object Idle : AppTransferState()

    /** 正在扫描本机应用 */
    data object Scanning : AppTransferState()

    /** 用户选择应用中 */
    data object Selecting : AppTransferState()

    /** 正在发现设备 */
    data object Discovering : AppTransferState()

    /** 正在建立连接 */
    data class Connecting(val deviceName: String) : AppTransferState()

    /** 正在监听（等待其他设备连接） */
    data object Listening : AppTransferState()

    /** 正在发送应用 */
    data class Sending(
        val deviceName: String,
        val progress: Float,
        val currentAppName: String
    ) : AppTransferState()

    /** 正在接收应用 */
    data class Receiving(
        val deviceName: String,
        val progress: Float,
        val currentAppName: String
    ) : AppTransferState()

    /** 正在安装应用 */
    data class Installing(val files: List<File>) : AppTransferState()

    /** 传输完成 */
    data class TransferComplete(
        val deviceName: String,
        val result: AppTransferResult
    ) : AppTransferState()

    /** 传输失败 */
    data class Error(
        @StringRes val messageRes: Int,
        val args: List<Any> = emptyList()
    ) : AppTransferState()
}
