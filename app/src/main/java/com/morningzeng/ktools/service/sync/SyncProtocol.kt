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
     * @return 解析后的 SyncData，或 null（连接关闭/协议不匹配）
     */
    fun receive(input: InputStream): SyncData? {
        val header = ByteArray(HEADER_SIZE)
        if (readFully(input, header) != HEADER_SIZE) return null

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
        if (readFully(input, payload) != length) {
            throw IllegalStateException("payload 读取不完整")
        }

        val json = String(payload, Charsets.UTF_8)
        return MoshiUtils.fromJson<SyncData>(json)
    }

    /**
     * 确保读取指定字节数
     */
    private fun readFully(input: InputStream, buffer: ByteArray): Int {
        var offset = 0
        while (offset < buffer.size) {
            val read = input.read(buffer, offset, buffer.size - offset)
            if (read == -1) break
            offset += read
        }
        return offset
    }

    /** 单次 payload 最大 10MB */
    private const val MAX_PAYLOAD_SIZE = 10 * 1024 * 1024
}
