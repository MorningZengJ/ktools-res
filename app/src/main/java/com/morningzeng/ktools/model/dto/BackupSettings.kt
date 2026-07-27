package com.morningzeng.ktools.model.dto

import com.squareup.moshi.JsonClass

/**
 * 设置快照 DTO
 *
 * 用于备份/恢复应用设置项，仅保存可变设置，默认值不备份。
 *
 * @author Morning Zeng
 * @since 2026-07-13
 */
@JsonClass(generateAdapter = true)
data class BackupSettings(
    /** 主题模式名称，如 "SYSTEM"、"LIGHT"、"DARK" */
    val themeMode: String? = null,
    /** 是否启用动态取色 */
    val dynamicColor: Boolean? = null,
    /** 主题预设名称，如 "TERRACOTTA" */
    val themePreset: String? = null,
    /** 自定义主题色 ARGB int */
    val customColor: Int? = null,
    /** 是否启用毛玻璃效果 */
    val glassEffect: Boolean? = null,
    /** 是否显示24节气 */
    val showSolarTerms: Boolean? = null,
    /** 是否显示中国节日 */
    val showChineseFestivals: Boolean? = null,
    /** 节气关联标签 ID 列表 */
    val solarTermTagIds: List<Long>? = null,
    /** 中国节日关联标签 ID 列表 */
    val chineseFestivalTagIds: List<Long>? = null,
    /** 提醒小时（0-23） */
    val reminderHour: Int? = null,
    /** 提前提醒天数 */
    val advanceDays: Int? = null,
    /** TMDB 界面语言 */
    val tmdbLanguage: String? = null,
    /** 上次通知日期（避免重装后重复通知） */
    val lastNotificationDate: String? = null,
)
