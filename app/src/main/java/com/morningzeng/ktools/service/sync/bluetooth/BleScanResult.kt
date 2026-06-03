package com.morningzeng.ktools.service.sync.bluetooth

import android.bluetooth.BluetoothDevice

/**
 * BLE 扫描结果
 *
 * 包含原始 BLE 设备信息和从广播数据中解析的附加信息。
 *
 * @param device BLE 扫描到的 BluetoothDevice（地址可能是随机的）
 * @param classicAddress 从广播 manufacturer data 中解析的经典蓝牙 MAC 地址
 *                       null 表示广播中未携带或解析失败（兼容旧版本）
 * @param deviceName 从广播数据中获取的设备名
 *
 * @author Morning Zeng
 * @since 2026-06-03
 */
data class BleScanResult(
    val device: BluetoothDevice,
    val classicAddress: String?,
    val deviceName: String?
)
