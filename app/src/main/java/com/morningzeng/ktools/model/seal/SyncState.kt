package com.morningzeng.ktools.model.seal

import androidx.annotation.StringRes
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncSelectionResult
import com.morningzeng.ktools.model.dto.SyncResult

/**
 * 同步状态密封类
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

    /** 接收方：选择要接收的数据 */
    data class SelectingRecv(
        val sourceDevice: SyncDevice,
        val remoteData: SyncData
    ) : SyncState()

    /** 正在发送数据 */
    data class Sending(val deviceName: String) : SyncState()

    /** 正在接收并合并数据 */
    data class Receiving(val deviceName: String) : SyncState()

    /** 发送完成 */
    data class SendComplete(
        val deviceName: String,
        val sentHolidays: Int,
        val sentConfig: Boolean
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
