package com.morningzeng.ktools.model.dto

/**
 * 同步设备模型
 *
 * 表示通过设备发现找到的可同步设备。
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
data class SyncDevice(
    val id: String,
    val name: String,
    val address: String,
    val transportType: SyncTransportType,
    val isConnectable: Boolean = true
)

/**
 * 传输类型枚举
 */
enum class SyncTransportType {
    WIFI_LAN,
    BLUETOOTH
}
