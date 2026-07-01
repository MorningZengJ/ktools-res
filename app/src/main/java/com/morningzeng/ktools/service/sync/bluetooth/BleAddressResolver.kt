package com.morningzeng.ktools.service.sync.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import javax.inject.Inject
import javax.inject.Singleton

/**
 * BLE 经典蓝牙地址解析器
 *
 * 将 BLE 扫描到的设备（可能是随机地址）解析为经典蓝牙地址（用于 RFCOMM 连接）。
 *
 * 解析策略（按优先级）：
 * 1. BLE 广播 manufacturer data 中的经典地址（最快，无需额外连接）
 * 2. 已配对设备列表中按名称查找（中等，需要之前配对过）
 * 3. 经典蓝牙发现（最慢，约 12 秒，作为兜底）
 *
 * @author Morning Zeng
 * @since 2026-06-03
 */
@Singleton
class BleAddressResolver @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "BleAddressResolver"

        /** 经典蓝牙发现超时时间（毫秒） */
        private const val CLASSIC_DISCOVERY_TIMEOUT_MS = 15_000L
    }

    private val bluetoothManager: BluetoothManager? by lazy {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    }

    private val bluetoothAdapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    /**
     * 解析 BLE 设备的经典蓝牙地址
     *
     * @param scanResult BLE 扫描结果（含 manufacturer data）
     * @return 经典蓝牙地址，解析失败返回 null
     */
    @SuppressLint("MissingPermission")
    suspend fun resolve(scanResult: BleScanResult): String? {
        val bleDevice = scanResult.device
        val deviceName = scanResult.deviceName ?: bleDevice.name

        Log.d(TAG, "开始解析经典地址: ${deviceName ?: "未知"} (${bleDevice.address})")

        // 策略 1: 从 BLE 广播 manufacturer data 中获取
        val fromManufacturer = scanResult.classicAddress
        if (fromManufacturer != null && fromManufacturer != BleConstants.PRIVACY_MAC_ADDRESS) {
            Log.d(TAG, "策略1成功: 从 manufacturer data 获取经典地址: $fromManufacturer")
            return fromManufacturer
        }
        Log.d(TAG, "策略1失败: manufacturer data 中无有效经典地址")

        // 策略 2: 从已配对设备列表中按名称查找
        if (deviceName != null) {
            val fromBonded = findInBondedDevices(deviceName)
            if (fromBonded != null) {
                Log.d(TAG, "策略2成功: 从已配对列表获取经典地址: $fromBonded")
                return fromBonded
            }
            Log.d(TAG, "策略2失败: 已配对列表中未找到匹配设备")
        } else {
            Log.d(TAG, "策略2跳过: 设备名称未知")
        }

        // 策略 3: 经典蓝牙发现
        if (deviceName != null) {
            val fromDiscovery = discoverClassicDevice(deviceName)
            if (fromDiscovery != null) {
                Log.d(TAG, "策略3成功: 从经典蓝牙发现获取地址: $fromDiscovery")
                return fromDiscovery
            }
            Log.d(TAG, "策略3失败: 经典蓝牙发现未找到匹配设备")
        } else {
            Log.d(TAG, "策略3跳过: 设备名称未知")
        }

        Log.w(TAG, "所有策略均失败，无法解析经典地址: ${deviceName ?: "未知"} (${bleDevice.address})")
        return null
    }

    /**
     * 从已配对设备列表中按名称查找
     */
    @SuppressLint("MissingPermission")
    private fun findInBondedDevices(deviceName: String): String? {
        return bluetoothAdapter?.bondedDevices
            ?.find { it.name == deviceName }
            ?.address
    }

    /**
     * 通过经典蓝牙发现查找设备
     *
     * 启动经典蓝牙发现，等待匹配名称的设备出现。
     * 经典蓝牙发现返回的地址始终是公共地址（非随机地址）。
     */
    @SuppressLint("MissingPermission")
    private suspend fun discoverClassicDevice(deviceName: String): String? {
        val adapter = bluetoothAdapter ?: return null

        return withContext(Dispatchers.IO) {
            withTimeoutOrNull(CLASSIC_DISCOVERY_TIMEOUT_MS.milliseconds) {
                val device = classicDiscoveryFlow(adapter)
                    .first { it.name == deviceName }
                device.address
            }
        }
    }

    /**
     * 经典蓝牙设备发现 Flow
     *
     * 使用 BroadcastReceiver 监听 ACTION_FOUND 和 ACTION_DISCOVERY_FINISHED。
     */
    @SuppressLint("MissingPermission")
    private fun classicDiscoveryFlow(adapter: BluetoothAdapter): Flow<BluetoothDevice> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                when (intent.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                        device?.let {
                            Log.d(TAG, "经典发现设备: ${it.name} (${it.address})")
                            trySend(it)
                        }
                    }
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                        Log.d(TAG, "经典蓝牙发现完成")
                        close()
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }

        val started = adapter.startDiscovery()
        if (!started) {
            Log.e(TAG, "经典蓝牙发现启动失败")
            close(Exception("经典蓝牙发现启动失败"))
        }

        awaitClose {
            adapter.cancelDiscovery()
            try {
                context.unregisterReceiver(receiver)
            } catch (e: Exception) {
                Log.w(TAG, "注销广播接收器异常", e)
            }
        }
    }
}
