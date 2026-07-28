package com.morningzeng.ktools.model.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * GitHub Release API 响应 DTO
 *
 * 对应 GitHub API：GET /repos/{owner}/{repo}/releases/latest
 *
 * @author Morning Zeng
 * @since 2026-07-28
 */
@JsonClass(generateAdapter = true)
data class GitHubRelease(
    @Json(name = "tag_name")
    val tagName: String,
    @Json(name = "name")
    val name: String?,
    @Json(name = "body")
    val body: String?,
    @Json(name = "published_at")
    val publishedAt: String?,
    @Json(name = "assets")
    val assets: List<GitHubAsset>
)

/**
 * GitHub Release Asset DTO
 *
 * 表示 Release 中的资源文件（如 APK）
 *
 * @author Morning Zeng
 * @since 2026-07-28
 */
@JsonClass(generateAdapter = true)
data class GitHubAsset(
    @Json(name = "name")
    val name: String,
    @Json(name = "browser_download_url")
    val browserDownloadUrl: String,
    @Json(name = "size")
    val size: Long
)

/**
 * 应用更新信息（业务模型）
 *
 * 从 GitHubRelease 解析后的简化模型，用于 UI 展示和业务逻辑
 *
 * @author Morning Zeng
 * @since 2026-07-28
 */
data class UpdateInfo(
    /** 版本名称（如 "1.0.0"） */
    val versionName: String,
    /** 版本号（用于比较，如 10000） */
    val versionCode: Long,
    /** 更新说明 */
    val releaseNotes: String?,
    /** 发布时间 */
    val publishedAt: String?,
    /** APK 下载地址 */
    val downloadUrl: String,
    /** 文件大小（字节） */
    val fileSize: Long
)