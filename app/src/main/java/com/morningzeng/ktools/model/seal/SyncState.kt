package com.morningzeng.ktools.model.seal

import com.morningzeng.ktools.model.dto.SyncDevice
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

    /** 正在同步 */
    data class Syncing(val deviceName: String) : SyncState()

    /** 正在监听（等待其他设备连接） */
    object Listening : SyncState()

    /** 同步成功 */
    data class Success(val result: SyncResult) : SyncState()

    /** 同步失败 */
    data class Error(val message: String) : SyncState()
}
