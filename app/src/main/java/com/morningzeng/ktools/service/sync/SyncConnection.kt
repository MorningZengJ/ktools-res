package com.morningzeng.ktools.service.sync

import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.TransferProgress
import java.io.InputStream
import java.io.OutputStream

/**
 * 同步连接句柄
 *
 * 在设备发现/连接建立后，用于后续的数据传输。
 * 由 [SyncTransport] 的连接方法返回，调用方负责关闭。
 * 支持传输进度回调。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
interface SyncConnection : AutoCloseable {
    /**
     * 发送 SyncData 到对端
     *
     * @param onProgress 进度回调
     */
    suspend fun send(data: SyncData, onProgress: (TransferProgress) -> Unit = {})

    /**
     * 从对端接收 SyncData
     *
     * @param onProgress 进度回调
     * @return 接收到的 SyncData，或 null（连接正常关闭）
     */
    suspend fun receive(onProgress: (TransferProgress) -> Unit = {}): SyncData?

    /**
     * 底层原始流（用于应用传输等非 SyncData 场景）
     *
     * 返回 Pair(inputStream, outputStream)，调用方不应与 [send]/[receive] 混用。
     */
    val rawStreams: Pair<InputStream, OutputStream>
}
