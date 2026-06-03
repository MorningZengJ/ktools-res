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
}
