package com.morningzeng.ktools.model.seal

import androidx.annotation.StringRes
import com.morningzeng.ktools.model.dto.SyncConflictPreview
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncResult
import com.morningzeng.ktools.model.dto.SyncSelectionResult
import com.morningzeng.ktools.model.dto.TransferProgress

/**
 * 同步状态密封类
 *
 * 覆盖完整的同步生命周期：
 * 空闲 → 发现/监听 → 连接 → 数据选择 → 冲突预览 → 传输 → 完成/错误
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
sealed class SyncState {
    /** 空闲 */
    object Idle : SyncState()

    /** 正在发现设备 */
    object Discovering : SyncState()

    /** 正在建立连接 */
    data class Connecting(val deviceName: String) : SyncState()

    /** 正在监听（等待其他设备连接） */
    object Listening : SyncState()

    /** 发送方：选择要发送的数据 */
    data class SelectingSend(
        val targetDevice: SyncDevice,
        val localData: SyncData
    ) : SyncState()

    /** 接收方：预览合并结果 */
    data class PreviewingMerge(
        val preview: SyncConflictPreview,
        val sourceDevice: SyncDevice
    ) : SyncState()

    /** 正在发送数据（带进度） */
    data class SendingProgress(
        val deviceName: String,
        val progress: TransferProgress
    ) : SyncState()

    /** 正在接收并合并数据（带进度） */
    data class ReceivingProgress(
        val deviceName: String,
        val progress: TransferProgress
    ) : SyncState()

    /** 发送完成 */
    data class SendComplete(
        val deviceName: String,
        val sentHolidays: Int,
        val sentWatchlist: Int = 0,
        val sentConfigs: List<String> = emptyList()
    ) : SyncState()

    /** 接收完成 */
    data class RecvComplete(
        val deviceName: String,
        val result: SyncResult
    ) : SyncState()

    /** 同步失败 */
    data class Error(
        @StringRes val messageRes: Int,
        val args: List<Any> = emptyList()
    ) : SyncState()
}
