package com.morningzeng.ktools.ui.compose.watchlist

import app.moviebase.tmdb.image.TmdbImageUrlBuilder

/**
 * TMDB 图片 URL 构建工具。
 *
 * 集中管理图片尺寸选择，避免各组件硬编码 URL 模板。
 * 图片尺寸参考：
 * - 海报：w185（列表）、w342（详情）、w500（大图）
 * - 背景：w780（详情横幅）
 * - 演员：w185（头像）
 */
object TmdbImageUrl {

    /** 列表海报尺寸 */
    private const val SIZE_POSTER_LIST = "w185"

    /** 详情页海报尺寸 */
    private const val SIZE_POSTER_DETAIL = "w342"

    /** 详情页背景横幅尺寸 */
    private const val SIZE_BACKDROP = "w780"

    /**
     * 构建完整 TMDB 图片 URL。
     *
     * @param path 图片路径（如 "/xxxxx.jpg"），为 null 或空白时返回 null
     * @param size 尺寸 key（默认 "w500"）
     */
    fun build(path: String?, size: String = SIZE_POSTER_LIST): String? {
        if (path.isNullOrBlank()) return null
        return TmdbImageUrlBuilder.build(path, size)
    }

    /** 构建列表尺寸（185px）的海报 URL */
    fun posterList(path: String?): String? = build(path, SIZE_POSTER_LIST)

    /** 构建详情页尺寸（342px）的海报 URL */
    fun posterDetail(path: String?): String? = build(path, SIZE_POSTER_DETAIL)

    /** 构建背景横幅（780px）URL */
    fun backdrop(path: String?): String? = build(path, SIZE_BACKDROP)
}
