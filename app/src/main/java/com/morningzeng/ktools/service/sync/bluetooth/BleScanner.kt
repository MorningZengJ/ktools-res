package com.morningzeng.ktools.service.sync.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.ParcelUuid
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * BLE 扫描管理器
 *
 * 负责扫描正在广播 KTools Service UUID 的设备。
 * 通过 Service UUID 过滤，只发现使用 KTools 应用的设备。
 *
 * @author Morning Zeng
 * @since 2026-06-03
 */
@Singleton
class BleScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "BleScanner"
    }

    private val bluetoothManager: BluetoothManager? by lazy {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    }

    private var scanner: BluetoothLeScanner? = null
    private var currentCallback: ScanCallback? = null

    /**
     * 检查设备是否支持 BLE 扫描
     */
    fun isSupported(): Boolean {
        val adapter = bluetoothManager?.adapter ?: return false
        return adapter.isEnabled
    }

    /**
     * 启动 BLE 扫描
     *
     * 只扫描广播了 KTools Service UUID 的设备。
     *
     * @return 发现的设备流
     * @throws IllegalStateException 蓝牙不可用时
     */
    @SuppressLint("MissingPermission")
    fun startScan(): Flow<BluetoothDevice> = callbackFlow {
        val adapter = bluetoothManager?.adapter
            ?: throw IllegalStateException("蓝牙适配器不可用")

        if (!adapter.isEnabled) {
            throw IllegalStateException("蓝牙未开启")
        }

        scanner = adapter.bluetoothLeScanner ?: throw IllegalStateException("BLE 扫描器不可用")

        // 只扫描包含 KTools Service UUID 的设备
        val filters = listOf(
            ScanFilter.Builder()
                .setServiceUuid(ParcelUuid(BleConstants.SERVICE_UUID))
                .build()
        )

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setReportDelay(0)  // 立即报告结果
            .build()

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device
                val name = result.scanRecord?.deviceName ?: device.name
                Log.d(TAG, "发现 KTools 设备: ${name ?: "未知"} (${device.address})")
                trySend(device)
            }

            override fun onBatchScanResults(results: List<ScanResult>) {
                results.forEach { result ->
                    val device = result.device
                    trySend(device)
                }
            }

            override fun onScanFailed(errorCode: Int) {
                Log.e(TAG, "BLE 扫描失败: $errorCode")
                close(Exception("BLE 扫描失败: $errorCode"))
            }
        }

        currentCallback = callback
        scanner?.startScan(filters, settings, callback)
        Log.d(TAG, "BLE 扫描已启动，过滤 KTools Service UUID")

        awaitClose {
            Log.d(TAG, "BLE 扫描停止")
            stopScanInternal()
        }
    }

    /**
     * 停止 BLE 扫描
     */
    @SuppressLint("MissingPermission")
    fun stopScan() {
        stopScanInternal()
    }

    private fun stopScanInternal() {
        currentCallback?.let { callback ->
            try {
                scanner?.stopScan(callback)
            } catch (e: Exception) {
                Log.w(TAG, "停止 BLE 扫描异常", e)
            }
        }
        currentCallback = null
    }
}
