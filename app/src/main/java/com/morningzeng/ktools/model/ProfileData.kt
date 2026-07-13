package com.morningzeng.ktools.model

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass

/**
 * 个人信息数据模型
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@Immutable
@JsonClass(generateAdapter = true)
data class ProfileData(
    val nickname: String = "",
    val email: String = "",
    val signature: String = "",
    val avatarUri: String? = null
)
