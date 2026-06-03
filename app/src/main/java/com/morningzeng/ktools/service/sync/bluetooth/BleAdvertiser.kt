package com.morningzeng.ktools.service.sync.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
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
 * 广播包含 KTools 专用的 Service UUID 和本机经典蓝牙 MAC 地址。
 *
 * 如果广播数据超过 31 字节限制，自动降级为仅包含 Service UUID。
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
    private var hasRetried = false
    private var currentSettings: AdvertiseSettings? = null

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
            Log.d(TAG, "BLE 广播已启动")
            isAdvertising = true
        }

        override fun onStartFailure(errorCode: Int) {
            if (errorCode == ADVERTISE_FAILED_DATA_TOO_LARGE && !hasRetried) {
                hasRetried = true
                Log.w(TAG, "广播数据超限($errorCode)，降级为仅 Service UUID")
                val fallbackData = AdvertiseData.Builder()
                    .addServiceUuid(ParcelUuid(BleConstants.SERVICE_UUID))
                    .build()
                advertiser?.startAdvertising(currentSettings, fallbackData, this)
            } else {
                Log.e(TAG, "BLE 广播启动失败: $errorCode")
                isAdvertising = false
            }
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
     * 广播数据包含：
     * - KTools Service UUID（用于扫描过滤）
     * - 本机经典蓝牙 MAC（用于 RFCOMM 连接）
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

        hasRetried = false

        currentSettings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setConnectable(false)
            .setTimeout(BleConstants.ADVERTISE_TIMEOUT)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .build()

        val data = buildAdvertiseData(adapter)
        advertiser?.startAdvertising(currentSettings, data, advertiseCallback)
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

    /**
     * 构建 BLE 广播数据
     *
     * 包含 Service UUID（用于扫描过滤）和 manufacturer data（携带经典蓝牙 MAC）。
     */
    @SuppressLint("MissingPermission")
    private fun buildAdvertiseData(adapter: BluetoothAdapter): AdvertiseData {
        val dataBuilder = AdvertiseData.Builder()
            .addServiceUuid(ParcelUuid(BleConstants.SERVICE_UUID))

        val classicMacBytes = getClassicMacBytes(adapter)
        if (classicMacBytes != null) {
            dataBuilder.addManufacturerData(BleConstants.MANUFACTURER_COMPANY_ID, classicMacBytes)
            Log.d(TAG, "BLE 广播将携带经典蓝牙 MAC")
        } else {
            Log.w(TAG, "无法获取经典蓝牙 MAC，广播不含 manufacturer data")
        }

        return dataBuilder.build()
    }

    /**
     * 获取本机经典蓝牙 MAC 地址的字节数组
     *
     * Android 6.0+ 隐藏了真实 MAC 地址，BluetoothAdapter.getAddress() 在部分设备上
     * 返回隐私保护占位值，此时返回 null。
     *
     * @return 6 字节 MAC 地址，获取失败返回 null
     */
    private fun getClassicMacBytes(adapter: BluetoothAdapter): ByteArray? {
        val address = adapter.address ?: return null
        if (address == BleConstants.PRIVACY_MAC_ADDRESS) return null
        return try {
            address.split(":")
                .takeIf { it.size == BleConstants.CLASSIC_MAC_BYTE_LENGTH }
                ?.map { it.toInt(16).toByte() }
                ?.toByteArray()
        } catch (e: Exception) {
            Log.w(TAG, "解析经典蓝牙 MAC 失败: $address", e)
            null
        }
    }
}
