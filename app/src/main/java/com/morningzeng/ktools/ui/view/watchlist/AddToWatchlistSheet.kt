package com.morningzeng.ktools.ui.view.watchlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.material3.CircularProgressIndicator
import com.morningzeng.ktools.model.seal.OperationResult
import app.moviebase.tmdb.model.TmdbGenresResponse
import app.moviebase.tmdb.model.TmdbMovie
import app.moviebase.tmdb.model.TmdbPosterItem
import app.moviebase.tmdb.model.TmdbRatingItem
import app.moviebase.tmdb.model.TmdbSearchableListItem
import app.moviebase.tmdb.model.TmdbShow
import androidx.navigation.NavHostController
import androidx.compose.runtime.snapshotFlow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.model.seal.GridState
import com.morningzeng.ktools.ui.compose.watchlist.SelectableMediaCard
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.vm.WatchlistViewModel

@Composable
fun SearchTab(viewModel: WatchlistViewModel, navController: NavHostController) {
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val wishlistIds by viewModel.wishlistIds.collectAsState()

    val searchState by viewModel.addSheetSearchState.collectAsState()
    val gridState = rememberLazyGridState()

    // Infinite scroll detection — stable LaunchedEffect(Unit) reads real-time state via snapshotFlow
    LaunchedEffect(Unit) {
        snapshotFlow {
            val layoutInfo = gridState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = layoutInfo.totalItemsCount
            val nearBottom = totalItems > 0 && lastVisible >= totalItems - 3
            // Compose snapshot tracking: re-emit when scroll position or loading state changes
            nearBottom to searchState.isLoadingMore
        }.collect { (nearBottom, isLoadingMore) ->
            if (nearBottom && searchState.hasMore && !isLoadingMore && searchState.items.isNotEmpty()) {
                viewModel.loadMoreSearchResults()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                viewModel.searchForAddSheet(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.spacingMd),
            placeholder = { Text(text = stringResource(R.string.watchlist_search_hint)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMd))

        when {
            searchState.isLoading && searchState.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "Loading...")
                }
            }
            searchState.error != null && searchState.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "Error: ${searchState.error}")
                }
            }
            searchState.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = stringResource(R.string.watchlist_empty))
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                    contentPadding = PaddingValues(
                        horizontal = Dimens.spacingMd,
                        vertical = Dimens.spacingSm,
                    ),
                ) {
                    items(
                        items = searchState.items,
                        key = { "${it.id}_${it::class.simpleName}" }
                    ) { result ->
                        val mediaType = when (result) {
                            is TmdbMovie -> MediaType.MOVIE
                            is TmdbShow -> MediaType.TV
                            else -> MediaType.MOVIE
                        }
                        val title = when (result) {
                            is TmdbMovie -> result.title ?: ""
                            is TmdbShow -> result.name ?: ""
                            else -> ""
                        }
                        val year = when (result) {
                            is TmdbMovie -> result.releaseDate?.year?.toString()
                            is TmdbShow -> result.firstAirDate?.year?.toString()
                            else -> null
                        }
                        val tmdbId = result.id
                        val key = "${tmdbId}_${mediaType.name}"
                        SelectableMediaCard(
                            posterPath = (result as? app.moviebase.tmdb.model.TmdbPosterItem)?.posterPath,
                            title = title,
                            year = year,
                            voteAverage = (result as? app.moviebase.tmdb.model.TmdbRatingItem)?.voteAverage,
                            mediaType = mediaType,
                            isInWishlist = key in wishlistIds,
                            onClick = {
                                navController.navigate(
                                    Route.WatchlistDetail.createRoute(tmdbId, mediaType)
                                )
                            },
                            onToggleWishlist = {
                                scope.launch {
                                    viewModel.removeFromWatchlist(tmdbId, mediaType)
                                }
                            },
                            onAddWithStatus = { status ->
                                scope.launch {
                                    viewModel.addToWatchlist(tmdbId, mediaType, status)
                                }
                            },
                        )
                    }

                    // Bottom loading indicator
                    if (searchState.isLoadingMore) {
                        item(span = { GridItemSpan(2) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = Dimens.spacingMd),
                                contentAlignment = Alignment.Center,
                            ) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    modifier = Modifier.size(Dimens.iconXl),
                                    strokeWidth = 2.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrendingTab(viewModel: WatchlistViewModel, navController: NavHostController) {
    val scope = rememberCoroutineScope()
    val wishlistIds by viewModel.wishlistIds.collectAsState()

    val trendingState by viewModel.trendingState.collectAsState()
    val gridState = rememberLazyGridState()

    // Infinite scroll detection — stable LaunchedEffect(Unit) reads real-time state via snapshotFlow
    LaunchedEffect(Unit) {
        snapshotFlow {
            val layoutInfo = gridState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = layoutInfo.totalItemsCount
            val nearBottom = totalItems > 0 && lastVisible >= totalItems - 3
            nearBottom to trendingState.isLoadingMore
        }.collect { (nearBottom, isLoadingMore) ->
            if (nearBottom && trendingState.hasMore && !isLoadingMore && trendingState.items.isNotEmpty()) {
                viewModel.loadMoreTrending()
            }
        }
    }

    when {
        trendingState.isLoading && trendingState.items.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "Loading...")
            }
        }
        trendingState.error != null && trendingState.items.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "Error: ${trendingState.error}")
            }
        }
        trendingState.items.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = stringResource(R.string.watchlist_empty))
            }
        }
        else -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                contentPadding = PaddingValues(
                    horizontal = Dimens.spacingMd,
                    vertical = Dimens.spacingSm,
                ),
            ) {
                items(
                    items = trendingState.items,
                    key = { "${it.id}_${it::class.simpleName}" }
                ) { result ->
                    val mediaType = when (result) {
                        is TmdbMovie -> MediaType.MOVIE
                        is TmdbShow -> MediaType.TV
                        else -> MediaType.MOVIE
                    }
                    val title = when (result) {
                        is TmdbMovie -> result.title ?: ""
                        is TmdbShow -> result.name ?: ""
                        else -> ""
                    }
                    val year = when (result) {
                        is TmdbMovie -> result.releaseDate?.year?.toString()
                        is TmdbShow -> result.firstAirDate?.year?.toString()
                        else -> null
                    }
                    val tmdbId = result.id
                    val key = "${tmdbId}_${mediaType.name}"
                    SelectableMediaCard(
                        posterPath = (result as? app.moviebase.tmdb.model.TmdbPosterItem)?.posterPath,
                        title = title,
                        year = year,
                        voteAverage = (result as? app.moviebase.tmdb.model.TmdbRatingItem)?.voteAverage,
                        mediaType = mediaType,
                        isInWishlist = key in wishlistIds,
                        onClick = {
                            navController.navigate(
                                Route.WatchlistDetail.createRoute(tmdbId, mediaType)
                            )
                        },
                        onToggleWishlist = {
                            scope.launch {
                                viewModel.removeFromWatchlist(tmdbId, mediaType)
                            }
                        },
                        onAddWithStatus = { status ->
                            scope.launch {
                                viewModel.addToWatchlist(tmdbId, mediaType, status)
                            }
                        },
                    )
                }

                // Bottom loading indicator
                if (trendingState.isLoadingMore) {
                    item(span = { GridItemSpan(2) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = Dimens.spacingMd),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(Dimens.iconXl),
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BrowseTab(viewModel: WatchlistViewModel, navController: NavHostController) {
    var selectedMediaType by remember { mutableStateOf(MediaType.MOVIE) }
    var selectedGenreId by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val wishlistIds by viewModel.wishlistIds.collectAsState()

    val browseState by viewModel.browseState.collectAsState()
    val gridState = rememberLazyGridState()

    // Infinite scroll detection — stable LaunchedEffect(Unit) reads real-time state via snapshotFlow
    LaunchedEffect(Unit) {
        snapshotFlow {
            val layoutInfo = gridState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = layoutInfo.totalItemsCount
            val nearBottom = totalItems > 0 && lastVisible >= totalItems - 3
            nearBottom to browseState.isLoadingMore
        }.collect { (nearBottom, isLoadingMore) ->
            if (nearBottom && browseState.hasMore && !isLoadingMore && browseState.items.isNotEmpty()) {
                viewModel.loadMoreBrowseResults()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Media type selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.spacingMd),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
        ) {
            FilterChip(
                selected = selectedMediaType == MediaType.MOVIE,
                onClick = {
                    selectedMediaType = MediaType.MOVIE
                    selectedGenreId = null
                },
                label = { Text(stringResource(R.string.watchlist_media_movie)) },
            )
            FilterChip(
                selected = selectedMediaType == MediaType.TV,
                onClick = {
                    selectedMediaType = MediaType.TV
                    selectedGenreId = null
                },
                label = { Text(stringResource(R.string.watchlist_media_tv)) },
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingSm))

        // Genre chips
        val genres = when (selectedMediaType) {
            MediaType.MOVIE -> viewModel.movieGenres.collectAsState()
            MediaType.TV -> viewModel.tvGenres.collectAsState()
        }
        val genresValue by genres
        when (val gv = genresValue) {
            is OperationResult.Success -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
                    contentPadding = PaddingValues(horizontal = Dimens.spacingMd),
                ) {
                    lazyRowItems(gv.data.genres) { genre ->
                        FilterChip(
                            selected = selectedGenreId == genre.id,
                            onClick = {
                                val newGenreId = if (selectedGenreId == genre.id) null else genre.id
                                selectedGenreId = newGenreId
                                newGenreId?.let { gid ->
                                    when (selectedMediaType) {
                                        MediaType.MOVIE -> viewModel.discoverMovies(withGenres = gid.toString())
                                        MediaType.TV -> viewModel.discoverTv(withGenres = gid.toString())
                                    }
                                }
                            },
                            label = { Text(genre.name) },
                        )
                    }
                }
            }
            else -> { /* loading or error */ }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingMd))

        // Results
        when {
            browseState.isLoading && browseState.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            browseState.error != null && browseState.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "Error: ${browseState.error}")
                }
            }
            browseState.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = stringResource(R.string.watchlist_empty))
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                    contentPadding = PaddingValues(
                        horizontal = Dimens.spacingMd,
                        vertical = Dimens.spacingSm,
                    ),
                ) {
                    items(
                        items = browseState.items,
                        key = { "browse-${it.id}" }
                    ) { result ->
                        val title = when (result) {
                            is TmdbMovie -> result.title ?: ""
                            is TmdbShow -> result.name ?: ""
                            else -> ""
                        }
                        val year = when (result) {
                            is TmdbMovie -> result.releaseDate?.year?.toString()
                            is TmdbShow -> result.firstAirDate?.year?.toString()
                            else -> null
                        }
                        val tmdbId = result.id
                        val key = "${tmdbId}_${selectedMediaType.name}"
                        SelectableMediaCard(
                            posterPath = result.posterPath,
                            title = title,
                            year = year,
                            voteAverage = result.voteAverage,
                            mediaType = selectedMediaType,
                            isInWishlist = key in wishlistIds,
                            onClick = {
                                navController.navigate(
                                    Route.WatchlistDetail.createRoute(tmdbId, selectedMediaType)
                                )
                            },
                            onToggleWishlist = {
                                scope.launch {
                                    viewModel.removeFromWatchlist(tmdbId, selectedMediaType)
                                }
                            },
                            onAddWithStatus = { status ->
                                scope.launch {
                                    viewModel.addToWatchlist(tmdbId, selectedMediaType, status)
                                }
                            },
                        )
                    }

                    // Bottom loading indicator
                    if (browseState.isLoadingMore) {
                        item(span = { GridItemSpan(2) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = Dimens.spacingMd),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(Dimens.iconXl),
                                    strokeWidth = 2.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
