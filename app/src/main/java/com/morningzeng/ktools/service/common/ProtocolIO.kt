package com.morningzeng.ktools.service.common

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 协议 IO 工具类
 *
 * 提供 KTools 协议族的共享基础设施：
 * - Magic Bytes 校验
 * - 版本号读取
 * - Payload 长度解析
 * - 完整读取（readFully）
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
    const val PROTOCOL_VERSION: Byte = 1

    /** Magic Bytes 长度 */
    const val MAGIC_SIZE = 4

    /** 版本号字段偏移 */
    const val VERSION_OFFSET = 4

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
     * 校验版本号
     *
     * @throws IllegalStateException 版本不支持
     */
    fun checkVersion(version: Byte, protocolName: String) {
        if (version > PROTOCOL_VERSION) {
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
