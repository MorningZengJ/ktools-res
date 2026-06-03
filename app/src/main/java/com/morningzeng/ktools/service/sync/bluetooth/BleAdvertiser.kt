package com.morningzeng.ktools.service.sync.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.os.ParcelUuid
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * BLE 广播管理器
 *
 * 负责启动和停止 BLE 广播，让本机可被其他 KTools 设备发现。
 * 广播包含 KTools 专用的 Service UUID，只有扫描该 UUID 的设备才能发现。
 *
 * @author Morning Zeng
 * @since 2026-06-03
 */
@Singleton
class BleAdvertiser @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "BleAdvertiser"
    }

    private val bluetoothManager: BluetoothManager? by lazy {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    }

    private var advertiser: BluetoothLeAdvertiser? = null
    private var isAdvertising = false

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
            Log.d(TAG, "BLE 广播已启动")
            isAdvertising = true
        }

        override fun onStartFailure(errorCode: Int) {
            Log.e(TAG, "BLE 广播启动失败: $errorCode")
            isAdvertising = false
        }
    }

    /**
     * 检查设备是否支持 BLE 广播
     */
    fun isSupported(): Boolean {
        val adapter = bluetoothManager?.adapter ?: return false
        return adapter.isMultipleAdvertisementSupported
    }

    /**
     * 启动 BLE 广播
     *
     * @return true 启动成功，false 不支持或启动失败
     */
    @SuppressLint("MissingPermission")
    fun startAdvertising(): Boolean {
        if (isAdvertising) {
            Log.d(TAG, "BLE 广播已在运行")
            return true
        }

        val adapter = bluetoothManager?.adapter ?: run {
            Log.e(TAG, "蓝牙适配器不可用")
            return false
        }

        if (!adapter.isEnabled) {
            Log.e(TAG, "蓝牙未开启")
            return false
        }

        if (!adapter.isMultipleAdvertisementSupported) {
            Log.e(TAG, "设备不支持 BLE 广播")
            return false
        }

        advertiser = adapter.bluetoothLeAdvertiser ?: run {
            Log.e(TAG, "BLE 广播器不可用")
            return false
        }

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setConnectable(false)  // 不需要 BLE 连接，只广播
            .setTimeout(BleConstants.ADVERTISE_TIMEOUT)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .build()

        val data = AdvertiseData.Builder()
            .addServiceUuid(ParcelUuid(BleConstants.SERVICE_UUID))
            .setIncludeDeviceName(true)  // 包含设备名，方便识别
            .build()

        advertiser?.startAdvertising(settings, data, advertiseCallback)
        return true
    }

    /**
     * 停止 BLE 广播
     */
    @SuppressLint("MissingPermission")
    fun stopAdvertising() {
        if (!isAdvertising) return

        try {
            advertiser?.stopAdvertising(advertiseCallback)
            Log.d(TAG, "BLE 广播已停止")
        } catch (e: Exception) {
            Log.w(TAG, "停止 BLE 广播异常", e)
        } finally {
            isAdvertising = false
        }
    }

    /**
     * 是否正在广播
     */
    fun isAdvertising(): Boolean = isAdvertising
}
