package com.morningzeng.ktools.model.dto

/**
 * 传输进度
 *
 * 用于分块传输时的进度上报。
 *
 * @author Morning Zeng
 * @since 2026-07-14
 */
data class TransferProgress(
    val bytesTransferred: Long = 0,
    val totalBytes: Long = 0,
    val currentChunk: Int = 0,
    val totalChunks: Int = 0,
    val phase: TransferPhase = TransferPhase.SENDING
) {
    /** 传输进度 (0.0 ~ 1.0) */
    val progress: Float
        get() = if (totalBytes > 0) (bytesTransferred.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
}

/** 传输阶段 */
enum class TransferPhase {
    SENDING,
    RECEIVING,
    REASSEMBLING
}
