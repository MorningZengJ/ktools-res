package com.morningzeng.ktools.service.common

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

/**
 * 协议 IO 工具类
 *
 * 提供 KTools 协议族的共享基础设施：
 * - Magic Bytes 校验
 * - 版本号读取
 * - Payload 长度解析
 * - 完整读取（readFully）
 *
 * v2 新增：Flags 字段（压缩标志位）和 CRC32 校验。
 *
 * SyncProtocol 和 AppTransferConnection 均使用此工具。
 *
 * @author Morning Zeng
 * @since 2026-06-09
 */
object ProtocolIO {
    /** 协议标识：KTSY */
    val MAGIC = byteArrayOf('K'.code.toByte(), 'T'.code.toByte(), 'S'.code.toByte(), 'Y'.code.toByte())

    /** 协议版本 */
    const val PROTOCOL_VERSION: Byte = 2

    /** Magic Bytes 长度 */
    const val MAGIC_SIZE = 4

    /** 版本号字段偏移 */
    const val VERSION_OFFSET = 4

    /** v2 Flags 字段偏移 */
    const val FLAGS_OFFSET = 5

    /** v2 Payload 长度字段偏移 */
    const val LENGTH_OFFSET_V2 = 6

    /** v2 CRC32 字段偏移 */
    const val CRC32_OFFSET = 10

    /** v2 Header 大小：4(magic) + 1(version) + 1(flags) + 4(length) + 4(crc32) */
    const val HEADER_SIZE_V2 = 14

    /** 压缩标志位：载荷使用 gzip 压缩 */
    const val FLAG_COMPRESSED: Byte = 0x01

    /** v1 Header 大小（向后兼容） */
    const val HEADER_SIZE_V1 = 9

    /**
     * 校验 Magic Bytes
     *
     * @throws IllegalStateException Magic Bytes 不匹配
     */
    fun validateMagic(header: ByteArray, protocolName: String) {
        for (i in MAGIC.indices) {
            if (header[i] != MAGIC[i]) {
                throw IllegalStateException("$protocolName magic bytes mismatch")
            }
        }
    }

    /**
     * 读取协议版本号
     */
    fun readVersion(header: ByteArray): Byte = header[VERSION_OFFSET]

    /**
     * 读取 Flags 字段（v2+）
     */
    fun readFlags(header: ByteArray): Byte = header[FLAGS_OFFSET]

    /**
     * 校验是否启用了压缩标志
     */
    fun isCompressed(flags: Byte): Boolean = (flags.toInt() and FLAG_COMPRESSED.toInt()) != 0

    /**
     * 校验版本号
     *
     * @throws IllegalStateException 版本不支持
     */
    fun checkVersion(version: Byte, protocolName: String) {
        if (version < 1 || version > PROTOCOL_VERSION) {
            throw IllegalStateException("Unsupported $protocolName version: $version")
        }
    }

    /**
     * 从 header 中读取 payload 长度（大端序 Int32）
     *
     * @param header 完整 header 字节数组
     * @param offset length 字段的起始偏移
     */
    fun readPayloadLength(header: ByteArray, offset: Int): Int =
        ByteBuffer.wrap(header, offset, 4).order(ByteOrder.BIG_ENDIAN).int

    /**
     * 校验 payload 长度
     *
     * @throws IllegalStateException 长度无效
     */
    fun checkPayloadLength(length: Int, maxLength: Int) {
        if (length <= 0 || length > maxLength) {
            throw IllegalStateException("Invalid payload length: $length")
        }
    }

    /**
     * 计算 CRC32 校验值
     */
    fun computeCRC32(data: ByteArray): Long {
        val crc = CRC32()
        crc.update(data)
        return crc.value
    }

    /**
     * 从 header 中读取 CRC32 值（v2+，大端序 Int32）
     */
    fun readCRC32(header: ByteArray): Long =
        (header[CRC32_OFFSET].toLong() and 0xFF shl 24) or
        (header[CRC32_OFFSET + 1].toLong() and 0xFF shl 16) or
        (header[CRC32_OFFSET + 2].toLong() and 0xFF shl 8) or
        (header[CRC32_OFFSET + 3].toLong() and 0xFF)

    /**
     * 将 CRC32 值写入 byte 数组（大端序 Int32）
     */
    fun writeCRC32(crc: Long, dest: ByteArray, offset: Int) {
        dest[offset] = ((crc shr 24) and 0xFF).toByte()
        dest[offset + 1] = ((crc shr 16) and 0xFF).toByte()
        dest[offset + 2] = ((crc shr 8) and 0xFF).toByte()
        dest[offset + 3] = (crc and 0xFF).toByte()
    }

    /**
     * 尽可能读取指定字节数
     *
     * @return 实际读取的字节数。0 表示连接已正常关闭，小于 buffer.size 表示连接中途关闭。
     */
    fun readFully(input: InputStream, buffer: ByteArray): Int {
        var offset = 0
        while (offset < buffer.size) {
            val read = input.read(buffer, offset, buffer.size - offset)
            if (read == -1) break
            offset += read
        }
        return offset
    }
}
