package com.morningzeng.ktools.service.sync

import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import kotlinx.coroutines.flow.Flow

/**
 * 同步传输层接口
 *
 * 定义设备发现和数据传输的抽象，WiFi 局域网和蓝牙各自实现。
 * 连接建立后返回 [SyncConnection] 句柄，调用方通过句柄发送/接收数据。
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
interface SyncTransport {
    /** 传输类型标识 */
    val type: SyncTransportType

    /**
     * 建立连接（发起方）
     *
     * 连接对端设备并返回 [SyncConnection] 句柄。
     * 调用方通过句柄发送/接收数据，使用完毕后必须关闭。
     *
     * @param target 目标设备
     * @return 连接句柄
     */
    suspend fun establishConnection(target: SyncDevice): SyncConnection

    /**
     * 等待连接（监听方）
     *
     * 启动服务端等待对端连接，连接建立后返回连接句柄和对端设备信息。
     *
     * @return 对端设备信息和连接句柄
     */
    suspend fun acceptConnection(): Pair<SyncDevice, SyncConnection>

    /**
     * 启动设备发现
     *
     * @return 发现的设备流
     */
    fun startDiscovery(): Flow<SyncDevice>

    /** 停止设备发现 */
    fun stopDiscovery()

    /** 释放资源 */
    fun close()
}
