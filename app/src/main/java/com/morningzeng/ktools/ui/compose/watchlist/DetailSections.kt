package com.morningzeng.ktools.ui.compose.watchlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavHostController
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.MediaType
import app.moviebase.tmdb.model.TmdbCast
import app.moviebase.tmdb.model.TmdbMediaListItem
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.Dimens

// ═══════════════════════════════════════════
//  Hero 背景
// ═══════════════════════════════════════════

/**
 * 详情页顶部 Hero 背景图。
 */
@Composable
fun HeroBackdrop(
    backdropPath: String?,
    modifier: Modifier = Modifier,
) {
    if (backdropPath != null) {
        MediaPoster(
            model = TmdbImageUrl.backdrop(backdropPath),
            modifier = modifier
                .fillMaxWidth()
                .height(200.dp),
            contentScale = ContentScale.Crop,
        )
    }
}

// ═══════════════════════════════════════════
//  媒体信息头部（海报 + 标题 + 元信息）
// ═══════════════════════════════════════════

/**
 * 媒体信息头部，包含海报、标题、原始标题、年份、评分等。
 *
 * @param posterPath 海报路径
 * @param title 标题
 * @param originalTitle 原始标题（可选）
 * @param year 年份字符串（可选）
 * @param subtitleRow 可选的附加信息行（运行时、季数等）
 * @param voteAverage TMDB 评分（可选）
 */
@Composable
fun MediaInfoHeader(
    posterPath: String?,
    title: String,
    originalTitle: String?,
    year: String?,
    subtitleRow: (@Composable () -> Unit)? = null,
    voteAverage: Float?,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.padding(Dimens.spacingMd)) {
        MediaPoster(
            model = TmdbImageUrl.posterDetail(posterPath),
            modifier = Modifier.size(width = 120.dp, height = 180.dp),
        )
        Column(modifier = Modifier.padding(start = Dimens.spacingMd)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Light,
            )
            if (!originalTitle.isNullOrBlank()) {
                Text(
                    text = originalTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(Dimens.spacingSm))
            if (year != null) {
                Text(text = year, style = MaterialTheme.typography.bodySmall)
            }
            subtitleRow?.invoke()
            VoteBadge(voteAverage = voteAverage)
        }
    }
}

// ═══════════════════════════════════════════
//  剧情概要（可展开/收起）
// ═══════════════════════════════════════════

/**
 * 剧情概要区域，支持展开/收起。
 */
@Composable
fun OverviewSection(
    overview: String?,
    modifier: Modifier = Modifier,
) {
    if (overview.isNullOrBlank()) return
    var expanded by remember { mutableStateOf(false) }
    Text(
        text = overview,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = if (expanded) Int.MAX_VALUE else 3,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(horizontal = Dimens.spacingMd),
    )
    TextButton(onClick = { expanded = !expanded }) {
        Text(text = if (expanded) stringResource(R.string.watchlist_detail_collapse) else stringResource(R.string.watchlist_detail_expand))
    }
}

// ═══════════════════════════════════════════
//  演员横向滚动列表
// ═══════════════════════════════════════════

/**
 * 演员横向滚动列表。
 *
 * @param cast 演员列表（最多取前 N 人）
 * @param onPersonClick 演员点击回调
 */
@Composable
fun CastSection(
    cast: List<TmdbCast>?,
    modifier: Modifier = Modifier,
    onPersonClick: ((Int) -> Unit)? = null,
) {
    if (cast.isNullOrEmpty()) return
    Text(
        text = stringResource(R.string.watchlist_detail_cast),
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier.padding(Dimens.spacingMd),
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
        contentPadding = PaddingValues(horizontal = Dimens.spacingMd),
    ) {
        items(cast.take(10)) { castMember ->
            CastMemberItem(cast = castMember) {
                onPersonClick?.invoke(castMember.id)
            }
        }
    }
}

// ═══════════════════════════════════════════
//  推荐列表横向滚动
// ═══════════════════════════════════════════

/**
 * 推荐内容横向滚动列表。
 *
 * @param recommendations 推荐条目列表
 * @param mediaType 媒体类型（MOVIE / TV）
 * @param toWatchlistItem 将 API 条目转换为 [WatchlistItem] 的函数
 */
@Composable
fun <T : TmdbMediaListItem> RecommendationsSection(
    recommendations: List<T>?,
    mediaType: MediaType,
    modifier: Modifier = Modifier,
    toWatchlistItem: (T) -> WatchlistItem,
) {
    if (recommendations.isNullOrEmpty()) return
    val navController = LocalNavController.current

    Text(
        text = stringResource(R.string.watchlist_detail_recommendations),
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier.padding(Dimens.spacingMd),
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
        contentPadding = PaddingValues(horizontal = Dimens.spacingMd),
    ) {
        items(recommendations.take(10)) { rec ->
            val watchlistItem = toWatchlistItem(rec)
            MediaCard(
                item = watchlistItem,
                onClick = {
                    val route = Route.WatchlistDetail.createRoute(rec.id, mediaType)
                    navController.navigate(route)
                },
            )
        }
    }
}
