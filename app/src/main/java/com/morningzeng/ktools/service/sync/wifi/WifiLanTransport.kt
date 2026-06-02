package com.morningzeng.ktools.service.sync.wifi

import android.util.Log
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.service.sync.SyncProtocol
import com.morningzeng.ktools.service.sync.SyncTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.net.ServerSocket
import java.net.Socket
import javax.inject.Inject
import javax.inject.Singleton

/**
 * WiFi 局域网同步传输
 *
 * 使用 NSD（mDNS）发现局域网内的 KTools 设备，通过 TCP Socket 交换同步数据。
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@Singleton
class WifiLanTransport @Inject constructor(
    private val nsdHelper: NsdHelper
) : SyncTransport {

    companion object {
        private const val TAG = "WifiLanTransport"
        private const val DEFAULT_PORT = 0 // 由系统分配
    }

    override val type = SyncTransportType.WIFI_LAN

    private var serverSocket: ServerSocket? = null

    override fun startDiscovery(): Flow<SyncDevice> {
        return nsdHelper.discoverServices().map { service ->
            SyncDevice(
                id = "${service.host}:${service.port}",
                name = service.serviceName,
                address = service.host,
                transportType = SyncTransportType.WIFI_LAN,
                isConnectable = true
            )
        }
    }

    override fun stopDiscovery() {
        // NSD discovery stops when the flow's coroutine is cancelled
    }

    /**
     * 发起同步：连接对端 TCP 服务、交换数据
     */
    override suspend fun initiateSync(target: SyncDevice, localData: SyncData): SyncData {
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "连接到 ${target.address}:${target.id}")
            val parts = target.id.split(":")
            val host = parts[0]
            val port = parts.getOrNull(1)?.toIntOrNull() ?: throw IllegalArgumentException("无效的设备地址: ${target.id}")

            Socket(host, port).use { socket ->
                socket.soTimeout = 30_000
                // 先发送本机数据
                SyncProtocol.send(socket.getOutputStream(), localData)
                // 再接收对端数据
                SyncProtocol.receive(socket.getInputStream())
                    ?: throw IllegalStateException("未收到对端同步数据")
            }
        }
    }

    /**
     * 响应同步：启动 TCP 服务等待连接、交换数据
     */
    override suspend fun respondSync(localData: SyncData): Pair<SyncDevice, SyncData> {
        return withContext(Dispatchers.IO) {
            val server = ServerSocket(0) // 系统分配端口
            serverSocket = server
            server.soTimeout = 60_000

            val port = server.localPort
            Log.d(TAG, "监听端口: $port")
            nsdHelper.registerService(port)

            try {
                val clientSocket = server.accept()
                clientSocket.soTimeout = 30_000

                clientSocket.use { socket ->
                    // 先接收对端数据
                    val remoteData = SyncProtocol.receive(socket.getInputStream())
                        ?: throw IllegalStateException("未收到对端同步数据")
                    // 再发送本机数据
                    SyncProtocol.send(socket.getOutputStream(), localData)

                    val device = SyncDevice(
                        id = remoteData.deviceId,
                        name = remoteData.deviceName,
                        address = (socket.remoteSocketAddress as? java.net.InetSocketAddress)?.address?.hostAddress ?: "",
                        transportType = SyncTransportType.WIFI_LAN
                    )
                    device to remoteData
                }
            } finally {
                nsdHelper.unregisterService()
                server.close()
                serverSocket = null
            }
        }
    }

    override fun close() {
        nsdHelper.unregisterService()
        try {
            serverSocket?.close()
        } catch (e: Exception) {
            Log.w(TAG, "关闭 ServerSocket 异常", e)
        }
        serverSocket = null
    }
}
