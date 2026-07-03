package com.morningzeng.ktools.service.transfer

import com.morningzeng.ktools.model.dto.AppInfo
import com.morningzeng.ktools.model.dto.AppTransferRequest
import com.morningzeng.ktools.service.common.ProtocolIO
import com.morningzeng.ktools.utils.MoshiUtils
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 应用传输连接
 *
 * 封装底层流，实现 APK 文件的元数据交换和流式传输。
 * 传输协议格式：
 * ┌──────────────────────────────────────────┐
 * │  元数据阶段:                               │
 * │  Magic: "KTSY" (4B) + Version (1B)       │
 * │  + Type: 0x02 (1B) + Length (4B)          │
 * │  + AppTransferRequest JSON                │
 * │                                            │
 * │  文件阶段（每个 APK 顺序发送）:              │
 * │  File Size: Long (8B) + File Data (流式)   │
 * │  ...                                       │
 * │  File Size: 0 (结束标记, 8B)                │
 * └──────────────────────────────────────────┘
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
class AppTransferConnection(
    private val input: InputStream,
    private val output: OutputStream
) : Closeable {

    companion object {
        private const val HEADER_SIZE = 10 // 4 (magic) + 1 (version) + 1 (type) + 4 (length)
        private const val MSG_TYPE_APP_TRANSFER: Byte = 0x02
        private const val BUFFER_SIZE = 8192
    }

    /**
     * 发送 Int (4 bytes, big-endian)
     */
    private fun writeInt(value: Int) {
        val buffer = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(value).array()
        output.write(buffer)
    }

    /**
     * 发送 Long (8 bytes, big-endian)
     */
    private fun writeLong(value: Long) {
        val buffer = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putLong(value).array()
        output.write(buffer)
    }

    /**
     * 发送应用传输请求及 APK 文件
     *
     * @param request 传输请求元数据
     * @param apps 要发送的应用列表（包含 APK 路径信息）
     * @param onProgress 进度回调 (appName, bytesSent, totalBytes)
     */
    suspend fun sendTransfer(
        request: AppTransferRequest,
        apps: List<AppInfo>,
        onProgress: (String, Long, Long) -> Unit = { _, _, _ -> }
    ) {
        // 1. 发送元数据
        val json = MoshiUtils.toJson(request)
        val payload = json.toByteArray(Charsets.UTF_8)

        val header = ByteBuffer.allocate(HEADER_SIZE).apply {
            order(ByteOrder.BIG_ENDIAN)
            put(ProtocolIO.MAGIC)
            put(ProtocolIO.PROTOCOL_VERSION)
            put(MSG_TYPE_APP_TRANSFER)
            putInt(payload.size)
        }.array()

        output.write(header)
        output.write(payload)
        output.flush()

        // 2. 逐个发送 APK 文件（含 split APK）
        val totalSize = apps.sumOf { it.apkSize }
        var sentTotal = 0L

        for (app in apps) {
            val allPaths = listOf(app.apkPath) + app.splitPaths
            writeInt(app.splitPaths.size)

            for (path in allPaths) {
                val file = File(path)
                if (!file.exists()) {
                    writeLong(0L)
                    output.flush()
                    continue
                }

                writeLong(file.length())

                file.inputStream().use { fis ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var bytesRead: Int
                    while (fis.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        sentTotal += bytesRead
                        onProgress(app.appName, sentTotal, totalSize)
                    }
                }
                output.flush()
            }
        }

        // 3. 发送结束标记
        writeLong(0L)
        output.flush()
    }

    /**
     * 接收应用传输请求及 APK 文件
     *
     * @param targetDir APK 文件保存目录
     * @param onProgress 进度回调 (appName, bytesReceived, totalBytes)
     * @return Pair(传输请求元数据, 接收的 APK 文件列表)
     * @throws IllegalStateException 协议错误或数据不完整
     */
    suspend fun receiveTransfer(
        targetDir: File,
        onProgress: (String, Long, Long) -> Unit = { _, _, _ -> }
    ): Pair<AppTransferRequest, List<File>> {
        // 1. 读取并解析元数据
        val header = ByteArray(HEADER_SIZE)
        val headerRead = ProtocolIO.readFully(input, header)
        if (headerRead != HEADER_SIZE) {
            throw IllegalStateException("Incomplete header: expected $HEADER_SIZE bytes, got $headerRead")
        }

        ProtocolIO.validateMagic(header, "app transfer protocol")
        val version = ProtocolIO.readVersion(header)
        ProtocolIO.checkVersion(version, "app transfer protocol")

        val msgType = header[5]
        if (msgType != MSG_TYPE_APP_TRANSFER) {
            throw IllegalStateException("Invalid message type: $msgType")
        }

        val payloadLength = ProtocolIO.readPayloadLength(header, 6)
        if (payloadLength <= 0) {
            throw IllegalStateException("Invalid payload length: $payloadLength")
        }

        val payload = ByteArray(payloadLength)
        val payloadRead = ProtocolIO.readFully(input, payload)
        if (payloadRead != payloadLength) {
            throw IllegalStateException("Incomplete payload: expected $payloadLength bytes, got $payloadRead")
        }

        val request = MoshiUtils.fromJson<AppTransferRequest>(String(payload, Charsets.UTF_8))
            ?: throw IllegalStateException("Failed to parse AppTransferRequest")

        // 2. 确保目标目录存在
        if (!targetDir.exists()) {
            targetDir.mkdirs()
        }

        // 3. 逐个接收文件（含 split APK）
        val totalSize = request.apps.sumOf { it.apkSize }
        var receivedTotal = 0L
        val receivedFiles = mutableListOf<File>()

        for (expectedApp in request.apps) {
            val splitCount = readInt()
            val totalFiles = 1 + splitCount

            for (i in 0 until totalFiles) {
                val fileSize = readLong()
                if (fileSize == 0L) continue

                val targetFile = File(targetDir,
                    "${expectedApp.packageName}_${expectedApp.versionCode}_$i.apk")
                targetFile.outputStream().use { fos ->
                    var remaining = fileSize
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (remaining > 0) {
                        val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                        val read = input.read(buffer, 0, toRead)
                        if (read == -1) throw IOException("Connection interrupted, file reception incomplete")
                        fos.write(buffer, 0, read)
                        remaining -= read
                        receivedTotal += read
                        onProgress(expectedApp.appName, receivedTotal, totalSize)
                    }
                }
                receivedFiles.add(targetFile)
            }
        }

        return request to receivedFiles
    }

    /**
     * 读取 Int (4 bytes, big-endian)
     */
    private fun readInt(): Int {
        val buffer = ByteArray(4)
        val read = ProtocolIO.readFully(input, buffer)
        if (read != 4) throw IOException("Failed to read Int: expected 4 bytes, got $read")
        return ByteBuffer.wrap(buffer).order(ByteOrder.BIG_ENDIAN).int
    }

    /**
     * 读取 Long (8 bytes, big-endian)
     */
    private fun readLong(): Long {
        val buffer = ByteArray(8)
        val read = ProtocolIO.readFully(input, buffer)
        if (read != 8) throw IOException("Failed to read Long: expected 8 bytes, got $read")
        return ByteBuffer.wrap(buffer).order(ByteOrder.BIG_ENDIAN).long
    }

    override fun close() {
        try { input.close() } catch (_: Exception) {}
        try { output.close() } catch (_: Exception) {}
    }
}
