package com.morningzeng.ktools.model.dto

import com.squareup.moshi.JsonClass

/**
 * 应用传输请求元数据
 *
 * 在传输开始前由发送方构建，通过 [com.morningzeng.ktools.service.transfer.AppTransferConnection] 发送给接收方。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@JsonClass(generateAdapter = true)
data class AppTransferRequest(
    val senderDeviceId: String,
    val senderDeviceName: String,
    val apps: List<AppInfo>,
    val transferId: String,
    val timestamp: Long
)
