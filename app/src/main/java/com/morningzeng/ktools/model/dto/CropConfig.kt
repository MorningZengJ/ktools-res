package com.morningzeng.ktools.model.dto

import android.graphics.Bitmap

/**
 * 裁切配置
 *
 * 集中管理裁切参数，消除 ProfileView 中的魔法值。
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
data class CropConfig(
    val outputSize: Int = DEFAULT_OUTPUT_SIZE,
    val compressFormat: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG,
    val compressQuality: Int = DEFAULT_COMPRESS_QUALITY,
    val cropShape: CropShape = CropShape.OVAL,
    val aspectRatioX: Int = 1,
    val aspectRatioY: Int = 1,
    val showGrid: Boolean = true,
    val allowRotation: Boolean = true,
    val allowFlipping: Boolean = true,
    val autoZoomEnabled: Boolean = false,
) {
    companion object {
        /** 默认输出尺寸（px），兼顾清晰度与存储 */
        const val DEFAULT_OUTPUT_SIZE = 256

        /** 默认 JPEG 压缩质量 */
        const val DEFAULT_COMPRESS_QUALITY = 90
    }

    enum class CropShape { OVAL, RECTANGLE }
}
