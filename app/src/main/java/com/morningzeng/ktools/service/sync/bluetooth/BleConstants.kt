package com.morningzeng.ktools.service.sync.bluetooth

import java.util.UUID

/**
 * BLE 同步相关常量
 *
 * @author Morning Zeng
 * @since 2026-06-03
 */
object BleConstants {
    /**
     * BLE 服务 UUID（用于广播和扫描过滤）
     * 使用标准 128-bit UUID 格式
     */
    val SERVICE_UUID: UUID = UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb")

    /**
     * BLE 广播超时时间（毫秒），0 表示持续广播
     */
    const val ADVERTISE_TIMEOUT = 0

    /**
     * BLE 扫描超时时间（毫秒）
     */
    const val SCAN_TIMEOUT = 30_000L

    /**
     * BLE manufacturer data company ID
     * 内部使用，非蓝牙 SIG 注册
     */
    const val MANUFACTURER_COMPANY_ID = 0xFFFF

    /**
     * 经典蓝牙 MAC 地址字节长度
     */
    const val CLASSIC_MAC_BYTE_LENGTH = 6

    /**
     * 全零 MAC 地址字节数组（表示经典地址不可用）
     */
    val EMPTY_MAC_BYTES = ByteArray(CLASSIC_MAC_BYTE_LENGTH)

    /**
     * Android 隐私保护占位地址
     *
     * Android 6.0+ 隐藏了真实 MAC 地址，BluetoothAdapter.getAddress()
     * 在部分设备上返回此占位值。
     */
    const val PRIVACY_MAC_ADDRESS = "02:00:00:00:00:00"

    /** BLE 广播启动后的等待延迟（毫秒），确保广播生效后再接受连接 */
    const val ADVERTISE_READY_DELAY_MS = 500L
}
