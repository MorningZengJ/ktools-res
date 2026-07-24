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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.model.entity.WatchlistItem
import app.moviebase.tmdb.model.TmdbGenresResponse
import app.moviebase.tmdb.model.TmdbMovie
import app.moviebase.tmdb.model.TmdbMultiPageResult
import app.moviebase.tmdb.model.TmdbPosterItem
import app.moviebase.tmdb.model.TmdbRatingItem
import app.moviebase.tmdb.model.TmdbSearchableListItem
import app.moviebase.tmdb.model.TmdbShow
import com.morningzeng.ktools.model.seal.OperationResult
import com.morningzeng.ktools.ui.compose.watchlist.MediaCard
import com.morningzeng.ktools.ui.compose.watchlist.MediaPoster
import com.morningzeng.ktools.ui.compose.watchlist.MediaTypeBadge
import com.morningzeng.ktools.ui.compose.watchlist.VoteBadge
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.vm.WatchlistViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToWatchlistSheet(
    viewModel: WatchlistViewModel,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(AddTab.SEARCH) }
    val searchResults by viewModel.addSheetSearchResults.collectAsState()
    val trending by viewModel.trending.collectAsState()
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
                        AddTab.SEARCH -> SearchTab(viewModel = viewModel, onItemAdded = onDismiss)
                        AddTab.TRENDING -> TrendingTab(viewModel = viewModel, onItemAdded = onDismiss)
                        AddTab.BROWSE -> BrowseTab(viewModel = viewModel, onItemAdded = onDismiss)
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
fun SearchTab(viewModel: WatchlistViewModel, onItemAdded: () -> Unit = {}) {
    var query by remember { mutableStateOf("") }
    var pendingClick by remember { mutableStateOf<Pair<Int, MediaType>?>(null) }

    LaunchedEffect(pendingClick) {
        pendingClick?.let { (id, type) ->
            try {
                val success = viewModel.addToWatchlist(id, type)
                if (success) {
                    onItemAdded()
                }
            } finally {
                pendingClick = null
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

        val searchResults by viewModel.addSheetSearchResults.collectAsState()
        when (val result = searchResults) {
            is OperationResult.Success -> {
                val validResults = result.data.results.filter { r ->
                    r is TmdbMovie || r is TmdbShow
                }
                if (validResults.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = stringResource(R.string.watchlist_empty))
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                        contentPadding = PaddingValues(horizontal = Dimens.spacingMd),
                    ) {
                        items(validResults) { result ->
                            val mediaType = when (result) {
                                is TmdbMovie -> MediaType.MOVIE
                                is TmdbShow -> MediaType.TV
                                else -> MediaType.MOVIE
                            }
                            SearchResultCard(
                                result = result,
                                mediaType = mediaType,
                                onClick = { pendingClick = result.id to mediaType },
                            )
                        }
                    }
                }
            }
            is OperationResult.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "Error: ${result.message}")
                }
            }
            OperationResult.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "Loading...")
                }
            }
        }
    }
}

@Composable
fun SearchResultCard(
    result: TmdbSearchableListItem,
    mediaType: MediaType,
    onClick: () -> Unit,
) {
    val posterPath = (result as? TmdbPosterItem)?.posterPath
    val voteAverage = (result as? TmdbRatingItem)?.voteAverage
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
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(width = 140.dp, height = 220.dp)
            .clip(RoundedCornerShape(Dimens.radiusMd)),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                MediaPoster(
                    model = posterPath?.let { "https://image.tmdb.org/t/p/w342$it" },
                    modifier = Modifier.fillMaxSize(),
                )
                MediaTypeBadge(
                    mediaType = mediaType,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(Dimens.spacingXs),
                )
            }
            Column(modifier = Modifier.padding(Dimens.spacingSm)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                year?.let { yearStr ->
                    Text(text = yearStr, style = MaterialTheme.typography.labelSmall)
                }
                VoteBadge(voteAverage = voteAverage)
            }
        }
    }
}

@Composable
fun TrendingTab(viewModel: WatchlistViewModel, onItemAdded: () -> Unit = {}) {
    var pendingClick by remember { mutableStateOf<Pair<Int, MediaType>?>(null) }

    LaunchedEffect(pendingClick) {
        pendingClick?.let { (id, type) ->
            try {
                val success = viewModel.addToWatchlist(id, type)
                if (success) {
                    onItemAdded()
                }
            } finally {
                pendingClick = null
            }
        }
    }

    val trending by viewModel.trending.collectAsState()
    when (val result = trending) {
        is OperationResult.Success -> {
            val validResults = result.data.results.filter { r ->
                r is TmdbMovie || r is TmdbShow
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                contentPadding = PaddingValues(horizontal = Dimens.spacingMd),
            ) {
                items(validResults) { result ->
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
                    val releaseDate = when (result) {
                        is TmdbMovie -> result.releaseDate?.toString()
                        is TmdbShow -> result.firstAirDate?.toString()
                        else -> null
                    }
                    MediaCard(
                        item = WatchlistItem(
                            tmdbId = result.id,
                            mediaType = mediaType,
                            title = title,
                            posterPath = (result as? TmdbPosterItem)?.posterPath,
                            releaseDate = releaseDate,
                            voteAverage = (result as? TmdbRatingItem)?.voteAverage,
                        ),
                        onClick = { pendingClick = result.id to mediaType },
                    )
                }
            }
        }
        is OperationResult.Error -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "Error: ${result.message}")
            }
        }
        OperationResult.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "Loading...")
            }
        }
    }
}

@Composable
fun BrowseTab(viewModel: WatchlistViewModel, onItemAdded: () -> Unit = {}) {
    var selectedMediaType by remember { mutableStateOf(MediaType.MOVIE) }
    var selectedGenreId by remember { mutableStateOf<Int?>(null) }
    var pendingClick by remember { mutableStateOf<Pair<Int, MediaType>?>(null) }

    LaunchedEffect(pendingClick) {
        pendingClick?.let { (id, type) ->
            try {
                val success = viewModel.addToWatchlist(id, type)
                if (success) {
                    onItemAdded()
                }
            } finally {
                pendingClick = null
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
                    items(gv.data.genres) { genre ->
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
        val discoverResults by viewModel.browseResults.collectAsState()
        when (val dr = discoverResults) {
            is OperationResult.Success -> {
                val results = dr.data.results
                if (results.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = stringResource(R.string.watchlist_empty))
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                        contentPadding = PaddingValues(horizontal = Dimens.spacingMd),
                    ) {
                        items(results) { result ->
                            val title = when (result) {
                                is TmdbMovie -> result.title ?: ""
                                is TmdbShow -> result.name ?: ""
                                else -> ""
                            }
                            val releaseDate = when (result) {
                                is TmdbMovie -> result.releaseDate?.toString()
                                is TmdbShow -> result.firstAirDate?.toString()
                                else -> null
                            }
                            MediaCard(
                                item = WatchlistItem(
                                    tmdbId = result.id,
                                    mediaType = selectedMediaType,
                                    title = title,
                                    posterPath = result.posterPath,
                                    releaseDate = releaseDate,
                                    voteAverage = result.voteAverage,
                                ),
                                onClick = { pendingClick = result.id to selectedMediaType },
                            )
                        }
                    }
                }
            }
            is OperationResult.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "Error: ${dr.message}")
                }
            }
            OperationResult.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "Loading...")
                }
            }
        }
    }
}
