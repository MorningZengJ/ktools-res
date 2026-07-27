package com.morningzeng.ktools.enums

import androidx.annotation.StringRes
import com.morningzeng.ktools.R

/**
 * 观影清单筛选标签，每个标签可选地绑定到一种 [WatchStatus] 进行过滤。
 *
 * [filterStatus] 为 null 时表示「全部」。
 */
enum class WatchlistTab(
    @StringRes val labelRes: Int,
    val filterStatus: WatchStatus? = null,
) {
    ALL(R.string.watchlist_tab_all, null),
    WANT_TO_WATCH(R.string.watch_status_want_to_watch, WatchStatus.WANT_TO_WATCH),
    WATCHING(R.string.watch_status_watching, WatchStatus.WATCHING),
    WATCHED(R.string.watch_status_watched, WatchStatus.WATCHED),
    DROPPED(R.string.watch_status_dropped, WatchStatus.DROPPED),
    ON_HOLD(R.string.watch_status_on_hold, WatchStatus.ON_HOLD),
}
