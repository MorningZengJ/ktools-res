package com.morningzeng.ktools.service.sync.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 蓝牙辅助类
 *
 * 封装蓝牙适配器状态检查、设备发现、配对和连接管理。
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@Singleton
class BtHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "BtHelper"
        /**
         * SPP Service Record UUID
         * 用于 RFCOMM 连接的固定 UUID
         */
        val SPP_UUID: UUID = UUID.fromString("e4b1c2d3-a5f6-4890-ab12-cd34ef56ab78")
        private const val SERVICE_NAME = "KToolsSync"
    }

    private val bluetoothManager: BluetoothManager? by lazy {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    }

    val bluetoothAdapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    /**
     * 蓝牙是否可用
     */
    fun isBluetoothAvailable(): Boolean {
        val adapter = bluetoothAdapter ?: return false
        return adapter.isEnabled
    }

    /**
     * 获取已配对设备列表
     */
    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDevice> {
        val adapter = bluetoothAdapter ?: return emptyList()
        return adapter.bondedDevices?.toList() ?: emptyList()
    }

    /**
     * 发现蓝牙设备
     *
     * @return 发现的设备流
     * @throws IllegalStateException 蓝牙不可用时
     */
    @SuppressLint("MissingPermission")
    fun discoverDevices(): Flow<BluetoothDevice> = callbackFlow {
        val adapter = bluetoothAdapter
            ?: throw IllegalStateException("蓝牙适配器不可用")
        if (!adapter.isEnabled) {
            throw IllegalStateException("蓝牙未开启")
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                when (intent.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                        device?.let {
                            Log.d(TAG, "发现设备: ${it.name} (${it.address})")
                            trySend(it)
                        }
                    }
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                        Log.d(TAG, "设备发现完成")
                        close()
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        context.registerReceiver(receiver, filter)

        adapter.startDiscovery()

        awaitClose {
            adapter.cancelDiscovery()
            try {
                context.unregisterReceiver(receiver)
            } catch (e: Exception) {
                Log.w(TAG, "注销广播接收器异常", e)
            }
        }
    }

    /**
     * 创建 RFCOMM 客户端连接
     */
    @SuppressLint("MissingPermission")
    fun createClientSocket(device: BluetoothDevice): BluetoothSocket {
        return device.createRfcommSocketToServiceRecord(SPP_UUID)
    }

    /**
     * 创建 RFCOMM 服务端监听
     *
     * @throws IllegalStateException 蓝牙不可用时
     */
    @SuppressLint("MissingPermission")
    fun createServerSocket(): BluetoothServerSocket {
        val adapter = bluetoothAdapter
            ?: throw IllegalStateException("蓝牙适配器不可用")
        if (!adapter.isEnabled) {
            throw IllegalStateException("蓝牙未开启")
        }
        return adapter.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SPP_UUID)
    }

    /**
     * 安全取消蓝牙发现（不会抛异常）
     */
    @SuppressLint("MissingPermission")
    fun cancelDiscoverySafely() {
        try {
            bluetoothAdapter?.cancelDiscovery()
        } catch (e: Exception) {
            Log.w(TAG, "取消蓝牙发现异常", e)
        }
    }
}
