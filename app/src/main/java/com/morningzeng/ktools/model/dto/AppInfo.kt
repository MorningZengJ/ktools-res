package com.morningzeng.ktools.model.dto

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass

/**
 * 应用信息 DTO
 *
 * 描述本机已安装应用的基本信息，用于应用分享功能。
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Immutable
@JsonClass(generateAdapter = true)
data class AppInfo(
    /** 应用包名 */
    val packageName: String,
    /** 应用显示名称 */
    val appName: String,
    /** 版本名称 */
    val versionName: String,
    /** 版本号 */
    val versionCode: Long,
    /** APK 文件大小（字节） */
    val apkSize: Long,
    /** APK 文件路径（发送方本地路径，接收方可忽略） */
    val apkPath: String = "",
    /** Split APK 文件路径列表（AAB 应用的 config splits，发送方本地路径，接收方可忽略） */
    val splitPaths: List<String> = emptyList(),
    /** 应用图标 Base64 编码 */
    val iconBase64: String = "",
    /** 是否为系统应用 */
    val isSystemApp: Boolean = false,
    /** 首次安装时间 */
    val firstInstallTime: Long = 0L,
    /** 今日使用时长（毫秒） */
    val todayUsageTime: Long = 0L,
    /** 本周使用时长（毫秒） */
    val weeklyUsageTime: Long = 0L,
    /** 最后使用时间戳（毫秒） */
    val lastUsedTime: Long = 0L
)
