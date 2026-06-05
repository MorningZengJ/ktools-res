package com.morningzeng.ktools.model

/**
 * TopBar 标题数据
 *
 * @param primaryLine 主日期行
 * @param secondaryLine 节日提示行（可选）
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
data class TopBarTitleData(
    val primaryLine: String,
    val secondaryLine: String? = null
)
