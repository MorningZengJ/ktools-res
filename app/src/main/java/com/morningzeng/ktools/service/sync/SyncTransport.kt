package com.morningzeng.ktools.service.sync

import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import kotlinx.coroutines.flow.Flow

/**
 * 同步传输层接口
 *
 * 定义设备发现和数据传输的抽象，WiFi 局域网和蓝牙各自实现。
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
interface SyncTransport {
    /** 传输类型标识 */
    val type: SyncTransportType

    /**
     * 发起同步：连接对端、交换 SyncData、返回对端数据
     *
     * @param target 目标设备
     * @param localData 本机数据
     * @return 对端的 SyncData
     */
    suspend fun initiateSync(target: SyncDevice, localData: SyncData): SyncData

    /**
     * 响应同步（监听模式）：等待连接、交换 SyncData
     *
     * @param localData 本机数据
     * @return 对端设备信息和对端的 SyncData
     */
    suspend fun respondSync(localData: SyncData): Pair<SyncDevice, SyncData>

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
