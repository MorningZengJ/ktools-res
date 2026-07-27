package com.morningzeng.ktools.model.seal

/**
 * 分页网格状态，用于瀑布流（无限滚动）数据管理。
 *
 * 替代单次快照的 [OperationResult]，支持累积追加、分页追踪和
 * 初始加载/加载更多两种 loading 状态的区分。
 *
 * @param items 累积的条目列表
 * @param currentPage 当前已加载的页码（0 表示未加载）
 * @param totalPages API 返回的总页数
 * @param isLoading 初始加载中（页面首次或搜索词变化时）
 * @param isLoadingMore 加载更多中（滚动到底部触发）
 * @param error 错误信息
 */
data class GridState<T>(
    val items: List<T> = emptyList(),
    val currentPage: Int = 0,
    val totalPages: Int = 0,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
) {
    /** 是否还有更多页可加载 */
    val hasMore: Boolean get() = currentPage < totalPages
}
