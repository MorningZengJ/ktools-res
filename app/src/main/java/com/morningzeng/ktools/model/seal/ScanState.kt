package com.morningzeng.ktools.model.seal

/**
 * 扫描状态
 *
 * @author Morning Zeng
 * @since 2026-07-14
 */
sealed class ScanState {
    /** 空闲状态 */
    data object Idle : ScanState()

    /** 扫描中 */
    data class Scanning(val scannedCount: Int) : ScanState()

    /** 扫描完成 */
    data object Complete : ScanState()

    /** 扫描失败 */
    data class Error(val message: UiMessage) : ScanState()
}
