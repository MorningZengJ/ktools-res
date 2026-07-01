package com.morningzeng.ktools.model

import androidx.compose.runtime.Immutable

/**
 * 个人信息数据模型
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@Immutable
data class ProfileData(
    val nickname: String = "",
    val email: String = "",
    val signature: String = "",
    val avatarUri: String? = null
)
