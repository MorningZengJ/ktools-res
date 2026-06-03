package com.morningzeng.ktools.service.sync

import com.morningzeng.ktools.model.dto.SyncData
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
    private val MAGIC = byteArrayOf('K'.code.toByte(), 'T'.code.toByte(), 'S'.code.toByte(), 'Y'.code.toByte())
    private const val HEADER_SIZE = 9 // 4 (magic) + 1 (version) + 4 (length)
    private const val PROTOCOL_VERSION: Byte = 1

    /**
     * 发送 SyncData
     */
    fun send(output: OutputStream, data: SyncData) {
        val json = MoshiUtils.toJson(data)
        val payload = json.toByteArray(Charsets.UTF_8)

        val header = ByteBuffer.allocate(HEADER_SIZE).apply {
            order(ByteOrder.BIG_ENDIAN)
            put(MAGIC)
            put(PROTOCOL_VERSION)
            putInt(payload.size)
        }.array()

        output.write(header)
        output.write(payload)
        output.flush()
    }

    /**
     * 接收 SyncData
     *
     * @return 解析后的 SyncData，或 null（连接正常关闭）
     * @throws IllegalStateException 协议错误或数据读取不完整
     */
    fun receive(input: InputStream): SyncData? {
        val header = ByteArray(HEADER_SIZE)
        val headerRead = readFully(input, header)
        if (headerRead == 0) return null  // 连接正常关闭
        if (headerRead != HEADER_SIZE) {
            throw IllegalStateException("协议头读取不完整: 期望 $HEADER_SIZE 字节，实际 $headerRead 字节")
        }

        // 校验 Magic Bytes
        if (header[0] != MAGIC[0] || header[1] != MAGIC[1] ||
            header[2] != MAGIC[2] || header[3] != MAGIC[3]
        ) {
            throw IllegalStateException("同步协议 Magic Bytes 不匹配")
        }

        // 读取版本
        val version = header[4]
        if (version > PROTOCOL_VERSION) {
            throw IllegalStateException("不支持的同步协议版本: $version")
        }

        // 读取 payload 长度
        val length = ByteBuffer.wrap(header, 5, 4).order(ByteOrder.BIG_ENDIAN).int
        if (length <= 0 || length > MAX_PAYLOAD_SIZE) {
            throw IllegalStateException("无效的 payload 长度: $length")
        }

        // 读取 payload
        val payload = ByteArray(length)
        val payloadRead = readFully(input, payload)
        if (payloadRead != length) {
            throw IllegalStateException("payload 读取不完整: 期望 $length 字节，实际 $payloadRead 字节")
        }

        val json = String(payload, Charsets.UTF_8)
        return MoshiUtils.fromJson<SyncData>(json)
    }

    /**
     * 尽可能读取指定字节数
     *
     * @return 实际读取的字节数。0 表示连接已正常关闭，小于 buffer.size 表示连接中途关闭。
     */
    private fun readFully(input: InputStream, buffer: ByteArray): Int {
        var offset = 0
        while (offset < buffer.size) {
            val read = input.read(buffer, offset, buffer.size - offset)
            if (read == -1) break  // 连接关闭
            offset += read
        }
        return offset
    }

    /** 单次 payload 最大 10MB */
    private const val MAX_PAYLOAD_SIZE = 10 * 1024 * 1024
}
