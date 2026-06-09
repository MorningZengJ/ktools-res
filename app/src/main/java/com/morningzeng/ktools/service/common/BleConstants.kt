package com.morningzeng.ktools.service.common

/**
 * BLE 相关常量
 *
 * @author Morning Zeng
 * @since 2026-06-09
 */
object BleConstants {
    /** BLE 广播启动后的等待延迟（毫秒），确保广播生效后再接受连接 */
    const val ADVERTISE_READY_DELAY_MS = 500L
}
