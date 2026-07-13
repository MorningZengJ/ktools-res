package com.morningzeng.ktools.service.sync

import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.TransferProgress
import com.morningzeng.ktools.service.common.ProtocolIO
import com.morningzeng.ktools.utils.MoshiUtils
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 同步通信协议
 *
 * 定义设备间传输的消息格式：
 * ┌──────────────────────────────────┐
 * │  Magic Bytes: "KTSY" (4 bytes)  │  ← 校验标识
 * │  Version: UInt8 (1 byte)        │  ← 协议版本
 * │  Payload Length: UInt32 (4 bytes)│  ← JSON 长度（大端序）
 * │  Payload: UTF-8 JSON            │  ← SyncData JSON
 * └──────────────────────────────────┘
 *
 * 总头部长度：9 bytes
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
object SyncProtocol {
    private const val HEADER_SIZE = 9 // 4 (magic) + 1 (version) + 4 (length)

    /** 单次 payload 最大 10MB */
    private const val MAX_PAYLOAD_SIZE = 10 * 1024 * 1024

    /**
     * 发送 SyncData
     *
     * @param onProgress 进度回调（字节数）
     */
    fun send(output: OutputStream, data: SyncData, onProgress: (bytesWritten: Long) -> Unit = {}) {
        val json = MoshiUtils.toJson(data)
        val payload = json.toByteArray(Charsets.UTF_8)

        val header = ByteBuffer.allocate(HEADER_SIZE).apply {
            order(ByteOrder.BIG_ENDIAN)
            put(ProtocolIO.MAGIC)
            put(ProtocolIO.PROTOCOL_VERSION)
            putInt(payload.size)
        }.array()

        output.write(header)
        onProgress(HEADER_SIZE.toLong())
        output.write(payload)
        onProgress(HEADER_SIZE + payload.size.toLong())
        output.flush()
    }

    /**
     * 接收 SyncData
     *
     * @param onProgress 进度回调（已接收字节数, 总字节数）
     * @return 解析后的 SyncData，或 null（连接正常关闭）
     */
    fun receive(input: InputStream, onProgress: (bytesRead: Long, totalBytes: Long) -> Unit = { _, _ -> }): SyncData? {
        val header = ByteArray(HEADER_SIZE)
        val headerRead = ProtocolIO.readFully(input, header)
        if (headerRead == 0) return null  // 连接正常关闭
        if (headerRead != HEADER_SIZE) {
            throw IllegalStateException("Incomplete header: expected $HEADER_SIZE bytes, got $headerRead")
        }

        ProtocolIO.validateMagic(header, "sync protocol")
        val version = ProtocolIO.readVersion(header)
        ProtocolIO.checkVersion(version, "sync protocol")

        val length = ProtocolIO.readPayloadLength(header, 5)
        ProtocolIO.checkPayloadLength(length, MAX_PAYLOAD_SIZE)

        val totalExpected = HEADER_SIZE + length
        onProgress(HEADER_SIZE.toLong(), totalExpected.toLong())

        val payload = ByteArray(length)
        val payloadRead = ProtocolIO.readFully(input, payload)
        if (payloadRead != length) {
            throw IllegalStateException("Incomplete payload: expected $length bytes, got $payloadRead")
        }

        onProgress(totalExpected.toLong(), totalExpected.toLong())

        val json = String(payload, Charsets.UTF_8)
        return MoshiUtils.fromJson<SyncData>(json)
    }
}
