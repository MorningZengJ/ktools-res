package com.morningzeng.ktools.model.dto

import com.squareup.moshi.JsonClass

/**
 * 应用传输结果
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@JsonClass(generateAdapter = true)
data class AppTransferResult(
    val successCount: Int,
    val failCount: Int,
    val errors: List<String>
)
