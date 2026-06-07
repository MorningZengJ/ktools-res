package com.morningzeng.ktools.model.seal

import android.graphics.Bitmap
import android.net.Uri

/**
 * 头像图片来源
 *
 * 统一抽象头像处理流程的输入来源，消除 URI 与 Bitmap 两条不一致的保存路径。
 *
 * @author Morning Zeng
 * @since 2026-06-07
 */
sealed class AvatarSource {

    /** 通过 Content URI 获取的图片（相册选择、裁剪库返回 URI） */
    data class FromUri(val uri: Uri) : AvatarSource()

    /** 已解码的 Bitmap（裁剪库直接返回 Bitmap） */
    data class FromBitmap(val bitmap: Bitmap) : AvatarSource()
}
