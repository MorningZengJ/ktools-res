package com.morningzeng.ktools.service.sync.wifi

import android.util.Log
import com.morningzeng.ktools.model.dto.SyncDevice
import com.morningzeng.ktools.model.dto.SyncTransportType
import com.morningzeng.ktools.service.sync.SyncConnection
import com.morningzeng.ktools.service.sync.SyncTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.net.ServerSocket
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
        private const val DATA_TIMEOUT_MS = 30_000
    }

    override val type = SyncTransportType.WIFI_LAN

    @Volatile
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
     * 建立连接（发起方）
     *
     * 连接对端 TCP 服务，返回 [SyncConnection] 句柄。
     */
    override suspend fun establishConnection(target: SyncDevice): SyncConnection {
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "连接到 ${target.address}:${target.id}")
            val parts = target.id.split(":")
            val host = parts[0]
            val port = parts.getOrNull(1)?.toIntOrNull()
                ?: throw IllegalArgumentException("无效的设备地址: ${target.id}")

            val socket = java.net.Socket(host, port)
            socket.soTimeout = DATA_TIMEOUT_MS
            WifiSyncConnection(socket)
        }
    }

    /**
     * 等待连接（监听方）
     *
     * 启动 TCP 服务端等待连接，返回连接句柄和对端设备信息。
     */
    override suspend fun acceptConnection(): Pair<SyncDevice, SyncConnection> {
        return withContext(Dispatchers.IO) {
            val server = ServerSocket(0)
            serverSocket = server
            server.soTimeout = 60_000

            val port = server.localPort
            Log.d(TAG, "监听端口: $port")
            nsdHelper.registerService(port)

            try {
                val clientSocket = server.accept()
                clientSocket.soTimeout = DATA_TIMEOUT_MS

                val device = SyncDevice(
                    id = clientSocket.remoteSocketAddress.toString(),
                    name = (clientSocket.remoteSocketAddress as? java.net.InetSocketAddress)
                        ?.address?.hostAddress ?: "",
                    address = (clientSocket.remoteSocketAddress as? java.net.InetSocketAddress)
                        ?.address?.hostAddress ?: "",
                    transportType = SyncTransportType.WIFI_LAN
                )

                nsdHelper.unregisterService()
                server.close()
                serverSocket = null

                device to WifiSyncConnection(clientSocket) as SyncConnection
            } catch (e: Exception) {
                nsdHelper.unregisterService()
                server.close()
                serverSocket = null
                ensureActive()
                throw e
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
