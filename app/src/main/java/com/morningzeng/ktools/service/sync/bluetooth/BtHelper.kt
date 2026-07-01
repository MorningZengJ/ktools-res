package com.morningzeng.ktools.service.sync.bluetooth

import android.Manifest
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
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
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
    @param:ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "BtHelper"
        /**
         * SPP Service Record UUID
         * 用于 RFCOMM 连接的固定 UUID
         */
        val SPP_UUID: UUID = UUID.fromString("e4b1c2d3-a5f6-4890-ab12-cd34ef56ab78")
        private const val SERVICE_NAME = "KToolsSync"

        /** 默认蓝牙可发现持续时间（秒） */
        private const val DEFAULT_DISCOVERABLE_DURATION = 120
        /** 最大蓝牙可发现持续时间（秒） */
        private const val MAX_DISCOVERABLE_DURATION = 300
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
     * 获取蓝牙不可用的原因
     *
     * @return null 表示可用，否则返回原因
     */
    fun getBluetoothUnavailableReason(): String? {
        val adapter = bluetoothAdapter ?: return "设备不支持蓝牙"
        if (!adapter.isEnabled) return "蓝牙未开启"
        return null
    }

    /**
     * 检查是否具有蓝牙扫描权限
     */
    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) ==
                    PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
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
     * @throws SecurityException 缺少蓝牙扫描权限时
     */
    @SuppressLint("MissingPermission")
    fun discoverDevices(): Flow<BluetoothDevice> = callbackFlow {
        val adapter = bluetoothAdapter
            ?: throw IllegalStateException("蓝牙适配器不可用")
        if (!adapter.isEnabled) {
            throw IllegalStateException("蓝牙未开启")
        }

        // 检查 BLUETOOTH_SCAN 权限
        if (!hasScanPermission()) {
            throw SecurityException("缺少蓝牙扫描权限")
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
        context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)

        // 检查 startDiscovery 返回值
        val started = adapter.startDiscovery()
        if (!started) {
            try {
                context.unregisterReceiver(receiver)
            } catch (e: Exception) {
                Log.w(TAG, "注销广播接收器异常", e)
            }
            throw IllegalStateException("蓝牙发现启动失败，请稍后重试")
        }
        Log.d(TAG, "蓝牙发现已启动")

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
     * 确保设备已配对
     *
     * 如果设备未配对，会发起配对请求并等待配对完成。
     * 会尝试通过设备名称在已配对列表中查找公共地址，解决 BLE 随机地址问题。
     *
     * @param device 目标设备（可能是 BLE 扫描到的设备，地址可能是随机的）
     * @param timeoutMs 配对超时时间（毫秒），默认 60 秒
     * @return 配对成功的设备（包含正确的公共地址），如果配对失败返回 null
     */
    @SuppressLint("MissingPermission")
    suspend fun ensureBonded(device: BluetoothDevice, timeoutMs: Long = 60_000L): BluetoothDevice? {
        val deviceName = device.name
        Log.d(TAG, "ensureBonded: 设备名称=$deviceName, 地址=${device.address}, bondState=${device.bondState}")

        // 已经配对，直接返回
        if (device.bondState == BluetoothDevice.BOND_BONDED) {
            Log.d(TAG, "设备已配对: ${device.address}")
            return device
        }

        // 尝试在已配对列表中查找（通过名称匹配，解决 BLE 随机地址问题）
        if (deviceName != null) {
            val pairedDevice = bluetoothAdapter?.bondedDevices?.find { it.name == deviceName }
            if (pairedDevice != null) {
                Log.d(TAG, "在已配对列表中找到设备: ${pairedDevice.address} (BLE地址: ${device.address})")
                return pairedDevice
            }
        }

        Log.d(TAG, "设备未配对，发起配对...")

        // 先注册监听器，再发起配对，避免竞态条件
        val result = withTimeoutOrNull(timeoutMs) {
            bondStateFlow(device).first { state ->
                state == BluetoothDevice.BOND_BONDED || state == BluetoothDevice.BOND_NONE
            }
        }

        return when (result) {
            BluetoothDevice.BOND_BONDED -> {
                Log.d(TAG, "设备配对成功")
                // 配对成功后，从已配对列表中获取设备（使用公共地址）
                val pairedDevice = if (deviceName != null) {
                    bluetoothAdapter?.bondedDevices?.find { it.name == deviceName }
                } else null
                pairedDevice ?: device
            }
            BluetoothDevice.BOND_NONE -> {
                Log.w(TAG, "设备配对被拒绝或失败: ${device.address}")
                null
            }
            else -> {
                Log.w(TAG, "设备配对超时: ${device.address}")
                null
            }
        }
    }

    /**
     * 监听设备配对状态变化
     *
     * 注册广播接收器后发起配对，确保不丢失配对状态变化事件。
     * 只在最终状态（BONDED 或 createBond 失败）时才发送，
     * 避免初始 BOND_NONE 导致 ensureBonded 立即返回。
     */
    @SuppressLint("MissingPermission")
    private fun bondStateFlow(device: BluetoothDevice): Flow<Int> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                if (intent.action == BluetoothDevice.ACTION_BOND_STATE_CHANGED) {
                    val bondDevice = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (bondDevice?.address == device.address) {
                        val bondState = intent.getIntExtra(
                            BluetoothDevice.EXTRA_BOND_STATE,
                            BluetoothDevice.BOND_NONE
                        )
                        val prevState = intent.getIntExtra(
                            BluetoothDevice.EXTRA_PREVIOUS_BOND_STATE,
                            BluetoothDevice.BOND_NONE
                        )
                        Log.d(TAG, "配对状态变化: $prevState -> $bondState (${device.address})")
                        trySend(bondState)
                    }
                }
            }
        }

        val filter = IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)

        val currentState = device.bondState
        Log.d(TAG, "当前配对状态: $currentState (${device.address})")

        when (currentState) {
            BluetoothDevice.BOND_BONDED -> {
                // 已配对，直接发送成功
                trySend(BluetoothDevice.BOND_BONDED)
            }
            BluetoothDevice.BOND_NONE -> {
                // 未配对，发起配对（不立即发送 BOND_NONE，等待广播结果）
                Log.d(TAG, "发起设备配对: ${device.address}")
                @Suppress("DEPRECATION")
                val started = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // API 33+：系统自动管理配对，无需显式调用 createBond
                    true
                } else {
                    device.createBond()
                }
                Log.d(TAG, "createBond() 返回: $started")
                if (!started) {
                    Log.e(TAG, "发起配对失败，createBond() 返回 false")
                    trySend(BluetoothDevice.BOND_NONE)
                }
            }
            BluetoothDevice.BOND_BONDING -> {
                // 正在配对中（可能是之前的 createBond），等待广播结果
                Log.d(TAG, "设备正在配对中，等待结果...")
            }
        }

        awaitClose {
            try {
                context.unregisterReceiver(receiver)
            } catch (e: Exception) {
                Log.w(TAG, "注销配对状态接收器异常", e)
            }
        }
    }

    /**
     * 创建 RFCOMM 客户端连接
     *
     * 优先使用标准方式，失败时使用反射方式（兼容性更好）。
     *
     * @throws IOException 无法创建 socket
     */
    @SuppressLint("MissingPermission")
    fun createClientSocket(device: BluetoothDevice): BluetoothSocket {
        // 先尝试标准方式
        try {
            val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            Log.d(TAG, "使用标准方式创建 RFCOMM 客户端 socket")
            return socket
        } catch (e: Exception) {
            Log.w(TAG, "标准方式创建 socket 失败，尝试反射方式: ${e.message}")
        }

        // 备选：使用反射方式创建 RFCOMM socket（channel 1）
        try {
            val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
            val socket = method.invoke(device, 1) as BluetoothSocket
            Log.d(TAG, "使用反射方式创建 RFCOMM 客户端 socket (channel 1)")
            return socket
        } catch (e: Exception) {
            Log.e(TAG, "反射方式创建 socket 也失败: ${e.message}")
            throw IOException("无法创建 RFCOMM 客户端 socket: ${e.message}")
        }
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
     * 创建让本机可被发现的 Intent
     *
     * 调用方需要通过 startActivityForResult 启动此 Intent，
     * 系统会弹出对话框让用户确认。
     *
     * @param duration 可发现持续时间（秒），默认 120 秒，最大 300 秒
     * @return Intent，如果蓝牙不可用返回 null
     */
    fun createDiscoverableIntent(duration: Int = DEFAULT_DISCOVERABLE_DURATION): Intent? {
        if (bluetoothAdapter == null || !bluetoothAdapter!!.isEnabled) {
            return null
        }
        return Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, duration.coerceAtMost(MAX_DISCOVERABLE_DURATION))
        }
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
