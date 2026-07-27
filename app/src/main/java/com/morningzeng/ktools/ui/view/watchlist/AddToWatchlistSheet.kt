package com.morningzeng.ktools.ui.view.watchlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.morningzeng.ktools.model.seal.GridState
import com.morningzeng.ktools.ui.compose.watchlist.SelectableMediaCard
import com.morningzeng.ktools.ui.compose.watchlist.WaterfallMediaCard
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.vm.WatchlistViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToWatchlistSheet(
    viewModel: WatchlistViewModel,
    onDismiss: () -> Unit,
    navController: NavHostController,
) {
    var selectedTab by remember { mutableStateOf(AddTab.SEARCH) }
    val movieGenres by viewModel.movieGenres.collectAsState()
    val tvGenres by viewModel.tvGenres.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.error.collect { message ->
            snackbarHostState.showSnackbar(message.toString())
        }
    }
    LaunchedEffect(Unit) {
        viewModel.success.collect { message ->
            snackbarHostState.showSnackbar(message.toString())
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            shape = RoundedCornerShape(Dimens.radiusXl),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.spacingMd),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.watchlist_add),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Light,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = null)
                        }
                    }

                    // Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.spacingMd),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                    ) {
                        FilterChip(
                            selected = selectedTab == AddTab.SEARCH,
                            onClick = { selectedTab = AddTab.SEARCH },
                            label = { Text(stringResource(R.string.watchlist_search_hint)) },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        )
                        FilterChip(
                            selected = selectedTab == AddTab.TRENDING,
                            onClick = { selectedTab = AddTab.TRENDING },
                            label = { Text(stringResource(R.string.watchlist_trending)) },
                        )
                        FilterChip(
                            selected = selectedTab == AddTab.BROWSE,
                            onClick = { selectedTab = AddTab.BROWSE },
                            label = { Text(stringResource(R.string.watchlist_browse)) },
                        )
                    }

                    Spacer(modifier = Modifier.height(Dimens.spacingMd))

                    when (selectedTab) {
                        AddTab.SEARCH -> SearchTab(viewModel = viewModel, onItemAdded = onDismiss, navController = navController)
                        AddTab.TRENDING -> TrendingTab(viewModel = viewModel, onItemAdded = onDismiss, navController = navController)
                        AddTab.BROWSE -> BrowseTab(viewModel = viewModel, onItemAdded = onDismiss, navController = navController)
                    }
                }
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

enum class AddTab { SEARCH, TRENDING, BROWSE }

@Composable
fun SearchTab(viewModel: WatchlistViewModel, onItemAdded: () -> Unit = {}, navController: NavHostController) {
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
                                onItemAdded()
                                navController.navigate(
                                    Route.WatchlistDetail.createRoute(tmdbId, mediaType)
                                )
                            },
                            onToggleWishlist = {
                                scope.launch {
                                    if (key in viewModel.wishlistIds.value) {
                                        viewModel.removeFromWatchlist(tmdbId, mediaType)
                                    } else {
                                        viewModel.addToWatchlist(tmdbId, mediaType)
                                    }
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
fun TrendingTab(viewModel: WatchlistViewModel, onItemAdded: () -> Unit = {}, navController: NavHostController) {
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
                            onItemAdded()
                            navController.navigate(
                                Route.WatchlistDetail.createRoute(tmdbId, mediaType)
                            )
                        },
                        onToggleWishlist = {
                            scope.launch {
                                if (key in viewModel.wishlistIds.value) {
                                    viewModel.removeFromWatchlist(tmdbId, mediaType)
                                } else {
                                    viewModel.addToWatchlist(tmdbId, mediaType)
                                }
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
fun BrowseTab(viewModel: WatchlistViewModel, onItemAdded: () -> Unit = {}, navController: NavHostController) {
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
                                onItemAdded()
                                navController.navigate(
                                    Route.WatchlistDetail.createRoute(tmdbId, selectedMediaType)
                                )
                            },
                            onToggleWishlist = {
                                scope.launch {
                                    if (key in viewModel.wishlistIds.value) {
                                        viewModel.removeFromWatchlist(tmdbId, selectedMediaType)
                                    } else {
                                        viewModel.addToWatchlist(tmdbId, selectedMediaType)
                                    }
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
