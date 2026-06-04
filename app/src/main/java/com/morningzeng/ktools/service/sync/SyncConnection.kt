package com.morningzeng.ktools.service.sync

import com.morningzeng.ktools.model.dto.SyncData

/**
 * 同步连接句柄
 *
 * 在设备发现/连接建立后，用于后续的数据传输。
 * 由 [SyncTransport] 的连接方法返回，调用方负责关闭。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
interface SyncConnection : AutoCloseable {
    /**
     * 发送 SyncData 到对端
     */
    suspend fun send(data: SyncData)

    /**
     * 从对端接收 SyncData
     *
     * @return 接收到的 SyncData，或 null（连接正常关闭）
     */
    suspend fun receive(): SyncData?
}
