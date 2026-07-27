package com.morningzeng.ktools.service.sync

import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.TransferProgress
import com.morningzeng.ktools.service.common.ProtocolIO
import com.morningzeng.ktools.utils.MoshiUtils
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * 同步通信协议
 *
 * v1 格式（9 bytes header）：
 * ┌──────────────────────────────────┐
 * │  Magic Bytes: "KTSY" (4 bytes)  │
 * │  Version: UInt8 (1 byte)        │  ← 1
 * │  Payload Length: UInt32 (4 bytes)│
 * │  Payload: UTF-8 JSON            │
 * └──────────────────────────────────┘
 *
 * v2 格式（14 bytes header）：
 * ┌──────────────────────────────────┐
 * │  Magic Bytes: "KTSY" (4 bytes)  │
 * │  Version: UInt8 (1 byte)        │  ← 2
 * │  Flags: UInt8 (1 byte)          │  ← 0x01 = compressed
 * │  Payload Length: UInt32 (4 bytes)│
 * │  CRC32: UInt32 BE (4 bytes)     │  ← of compressed payload
 * │  Payload: UTF-8 JSON (maybe gzip)│
 * └──────────────────────────────────┘
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
object SyncProtocol {
    /** 单次 payload 最大 10MB */
    private const val MAX_PAYLOAD_SIZE = 10 * 1024 * 1024

    /** gzip 压缩阈值：载荷超过此大小则启用压缩 */
    private const val COMPRESSION_THRESHOLD = 1024

    /**
     * 发送 SyncData（v2 格式，压缩 + CRC32）
     *
     * @param onProgress 进度回调（字节数）
     */
    fun send(output: OutputStream, data: SyncData, onProgress: (bytesWritten: Long) -> Unit = {}) {
        val json = MoshiUtils.toJson(data)
        val rawPayload = json.toByteArray(Charsets.UTF_8)

        val useCompression = rawPayload.size > COMPRESSION_THRESHOLD
        val payload: ByteArray
        val flags: Byte

        if (useCompression) {
            val bos = ByteArrayOutputStream()
            GZIPOutputStream(bos).use { gzip -> gzip.write(rawPayload) }
            payload = bos.toByteArray()
            flags = ProtocolIO.FLAG_COMPRESSED
        } else {
            payload = rawPayload
            flags = 0
        }

        val crc = ProtocolIO.computeCRC32(payload)
        val header = ByteArray(ProtocolIO.HEADER_SIZE_V2).apply {
            System.arraycopy(ProtocolIO.MAGIC, 0, this, 0, ProtocolIO.MAGIC_SIZE)
            this[ProtocolIO.VERSION_OFFSET] = ProtocolIO.PROTOCOL_VERSION
            this[ProtocolIO.FLAGS_OFFSET] = flags
            ByteBuffer.wrap(this, ProtocolIO.LENGTH_OFFSET_V2, 4)
                .order(ByteOrder.BIG_ENDIAN)
                .putInt(payload.size)
            ProtocolIO.writeCRC32(crc, this, ProtocolIO.CRC32_OFFSET)
        }

        output.write(header)
        onProgress(header.size.toLong())
        output.write(payload)
        onProgress((header.size + payload.size).toLong())
        output.flush()
    }

    /**
     * 接收 SyncData（兼容 v1 和 v2）
     *
     * @param onProgress 进度回调（已接收字节数, 总字节数）
     * @return 解析后的 SyncData，或 null（连接正常关闭）
     */
    fun receive(input: InputStream, onProgress: (bytesRead: Long, totalBytes: Long) -> Unit = { _, _ -> }): SyncData? {
        // 先读 9 字节基础 header 判断版本
        val baseHeader = ByteArray(ProtocolIO.HEADER_SIZE_V1)
        val headerRead = ProtocolIO.readFully(input, baseHeader)
        if (headerRead == 0) return null
        if (headerRead != ProtocolIO.HEADER_SIZE_V1) {
            throw IllegalStateException("Incomplete header: expected ${ProtocolIO.HEADER_SIZE_V1} bytes, got $headerRead")
        }

        ProtocolIO.validateMagic(baseHeader, "sync protocol")
        val version = ProtocolIO.readVersion(baseHeader)
        ProtocolIO.checkVersion(version, "sync protocol")

        val (length, flags, crcFromHeader) = if (version >= 2) {
            // v2：读剩余的 flags + crc32 字段
            val extraHeader = ByteArray(ProtocolIO.HEADER_SIZE_V2 - ProtocolIO.HEADER_SIZE_V1)
            val extraRead = ProtocolIO.readFully(input, extraHeader)
            if (extraRead != extraHeader.size) {
                throw IllegalStateException("Incomplete v2 header extra: expected ${extraHeader.size} bytes, got $extraRead")
            }
            val fullHeader = baseHeader + extraHeader
            val f = ProtocolIO.readFlags(fullHeader)
            val l = ProtocolIO.readPayloadLength(fullHeader, ProtocolIO.LENGTH_OFFSET_V2)
            val c = ProtocolIO.readCRC32(fullHeader)
            Triple(l, f, c)
        } else {
            // v1：无 flags，无 CRC
            val l = ProtocolIO.readPayloadLength(baseHeader, ProtocolIO.VERSION_OFFSET + 1)
            Triple(l, 0.toByte(), -1L)
        }

        ProtocolIO.checkPayloadLength(length, MAX_PAYLOAD_SIZE)

        val totalExpected = if (version >= 2) ProtocolIO.HEADER_SIZE_V2 + length
                           else ProtocolIO.HEADER_SIZE_V1 + length
        onProgress((if (version >= 2) ProtocolIO.HEADER_SIZE_V2 else ProtocolIO.HEADER_SIZE_V1).toLong(), totalExpected.toLong())

        val payload = ByteArray(length)
        val payloadRead = ProtocolIO.readFully(input, payload)
        if (payloadRead != length) {
            throw IllegalStateException("Incomplete payload: expected $length bytes, got $payloadRead")
        }

        onProgress(totalExpected.toLong(), totalExpected.toLong())

        // v2 CRC32 校验
        if (version >= 2 && crcFromHeader >= 0) {
            val actualCRC = ProtocolIO.computeCRC32(payload)
            if (actualCRC != crcFromHeader) {
                throw IllegalStateException(
                    "CRC32 mismatch: expected $crcFromHeader, got $actualCRC"
                )
            }
        }

        // 解压
        val rawPayload = if (ProtocolIO.isCompressed(flags)) {
            val bis = ByteArrayInputStream(payload)
            GZIPInputStream(bis).use { it.readBytes() }
        } else {
            payload
        }

        val json = String(rawPayload, Charsets.UTF_8)
        return MoshiUtils.fromJson<SyncData>(json)
    }
}
