package com.morningzeng.ktools.ui.view.watchlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.enums.WatchStatus
import app.moviebase.tmdb.model.TmdbEpisode
import app.moviebase.tmdb.model.TmdbMovieDetail
import app.moviebase.tmdb.model.TmdbSeasonDetail
import app.moviebase.tmdb.model.TmdbShowDetail
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.morningzeng.ktools.model.seal.OperationResult
import com.morningzeng.ktools.ui.compose.watchlist.CastSection
import com.morningzeng.ktools.ui.compose.watchlist.HeroBackdrop
import com.morningzeng.ktools.ui.compose.watchlist.MediaCard
import com.morningzeng.ktools.ui.compose.watchlist.MediaInfoHeader
import com.morningzeng.ktools.ui.compose.watchlist.WatchStatusBadge
import com.morningzeng.ktools.ui.compose.watchlist.WatchStatusMenu
import com.morningzeng.ktools.ui.compose.watchlist.MediaPoster
import com.morningzeng.ktools.ui.compose.watchlist.OverviewSection
import com.morningzeng.ktools.ui.compose.watchlist.RecommendationsSection
import com.morningzeng.ktools.ui.compose.watchlist.TmdbImageUrl
import com.morningzeng.ktools.ui.compose.watchlist.VoteBadge
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.WatchlistViewModel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistDetailView(
    tmdbId: Int,
    mediaType: MediaType,
    mainViewModel: MainViewModel = hiltViewModel(),
    viewModel: WatchlistViewModel = hiltViewModel(),
) {
    val navController = LocalNavController.current

    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle("")
    }

    when (mediaType) {
        MediaType.MOVIE -> {
            val movieDetail by viewModel.movieDetail.collectAsState()
            LaunchedEffect(tmdbId) { viewModel.loadMovieDetail(tmdbId) }
            when (val result = movieDetail) {
                is OperationResult.Success -> {
                    val detail = result.data
                    MovieDetailContent(
                        tmdbId = tmdbId,
                        detail = detail,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        navController = navController,
                    )
                }
                is OperationResult.Error -> {
                    ErrorPlaceholder(
                        message = result.message,
                        onBack = { navController.popBackStack() },
                        onRetry = { viewModel.loadMovieDetail(tmdbId) },
                    )
                }
                OperationResult.Loading -> LoadingPlaceholder()
            }
        }
        MediaType.TV -> {
            val tvDetail by viewModel.tvDetail.collectAsState()
            LaunchedEffect(tmdbId) { viewModel.loadTvDetail(tmdbId) }
            when (val result = tvDetail) {
                is OperationResult.Success -> {
                    val detail = result.data
                    TvDetailContent(
                        tmdbId = tmdbId,
                        detail = detail,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        navController = navController,
                    )
                }
                is OperationResult.Error -> {
                    ErrorPlaceholder(
                        message = result.message,
                        onBack = { navController.popBackStack() },
                        onRetry = { viewModel.loadTvDetail(tmdbId) },
                    )
                }
                OperationResult.Loading -> LoadingPlaceholder()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailContent(
    tmdbId: Int,
    detail: TmdbMovieDetail,
    viewModel: WatchlistViewModel,
    onBack: () -> Unit,
    navController: androidx.navigation.NavHostController,
) {
    val scope = rememberCoroutineScope()
    val watchlistItem by viewModel.watchlist
        .map { list -> list.firstOrNull { it.tmdbId == tmdbId && it.mediaType == MediaType.MOVIE } }
        .collectAsState(initial = null)
    var showStatusMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(detail.title ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    // 观看状态徽章
                    watchlistItem?.let { item ->
                        Box {
                            WatchStatusBadge(
                                status = item.watchStatus,
                                onClick = { showStatusMenu = true },
                            )
                            WatchStatusMenu(
                                expanded = showStatusMenu,
                                onDismissRequest = { showStatusMenu = false },
                                currentStatus = item.watchStatus,
                                onStatusSelected = { status ->
                                    scope.launch { viewModel.updateWatchStatus(item, status) }
                                },
                            )
                        }
                    }
                    IconButton(onClick = {
                        scope.launch {
                            viewModel.removeFromWatchlist(tmdbId, MediaType.MOVIE)
                            navController.popBackStack()
                        }
                    }) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.watchlist_remove))
                    }
                },
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState()),
        ) {
            HeroBackdrop(backdropPath = detail.backdropPath)

            MediaInfoHeader(
                posterPath = detail.posterPath,
                title = detail.title ?: "",
                originalTitle = detail.originalTitle,
                year = detail.releaseDate?.year?.toString(),
                subtitleRow = {
                    detail.runtime?.let { runtime ->
                        Text(text = "$runtime min", style = MaterialTheme.typography.bodySmall)
                    }
                },
                voteAverage = detail.voteAverage,
            )

            OverviewSection(overview = detail.overview)

            CastSection(
                cast = detail.credits?.cast,
                onPersonClick = { personId -> viewModel.loadPerson(personId) },
            )

            RecommendationsSection(
                recommendations = detail.recommendations?.results,
                mediaType = MediaType.MOVIE,
                toWatchlistItem = { rec ->
                    WatchlistItem(
                        tmdbId = rec.id,
                        mediaType = MediaType.MOVIE,
                        title = rec.title ?: "",
                        posterPath = rec.posterPath,
                        releaseDate = rec.releaseDate?.toString(),
                        voteAverage = rec.voteAverage,
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TvDetailContent(
    tmdbId: Int,
    detail: TmdbShowDetail,
    viewModel: WatchlistViewModel,
    onBack: () -> Unit,
    navController: androidx.navigation.NavHostController,
) {
    val scope = rememberCoroutineScope()
    var expandedSeason by remember { mutableStateOf<Int?>(null) }
    val watchlistItem by viewModel.watchlist
        .map { list -> list.firstOrNull { it.tmdbId == tmdbId && it.mediaType == MediaType.TV } }
        .collectAsState(initial = null)
    var showStatusMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(detail.name ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    // 观看状态徽章
                    watchlistItem?.let { item ->
                        Box {
                            WatchStatusBadge(
                                status = item.watchStatus,
                                onClick = { showStatusMenu = true },
                            )
                            WatchStatusMenu(
                                expanded = showStatusMenu,
                                onDismissRequest = { showStatusMenu = false },
                                currentStatus = item.watchStatus,
                                onStatusSelected = { status ->
                                    scope.launch { viewModel.updateWatchStatus(item, status) }
                                },
                            )
                        }
                    }
                    IconButton(onClick = {
                        scope.launch {
                            viewModel.removeFromWatchlist(tmdbId, MediaType.TV)
                            navController.popBackStack()
                        }
                    }) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.watchlist_remove))
                    }
                },
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState()),
        ) {
            HeroBackdrop(backdropPath = detail.backdropPath)

            MediaInfoHeader(
                posterPath = detail.posterPath,
                title = detail.name ?: "",
                originalTitle = detail.originalName,
                year = detail.firstAirDate?.year?.toString(),
                subtitleRow = {
                    Text(
                        text = "${detail.numberOfSeasons ?: 0} ${stringResource(R.string.watchlist_detail_seasons)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                voteAverage = detail.voteAverage,
            )

            OverviewSection(overview = detail.overview)

            // Seasons（TV 特有）
            detail.seasons?.filter { it.seasonNumber > 0 }?.let { seasons ->
                Text(
                    text = stringResource(R.string.watchlist_detail_seasons),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(Dimens.spacingMd),
                )
                seasons.forEach { season ->
                    var isExpanded by remember { mutableStateOf(expandedSeason == season.seasonNumber) }
                    Surface(
                        onClick = {
                            expandedSeason = if (isExpanded) null else season.seasonNumber
                            isExpanded = !isExpanded
                            if (isExpanded) {
                                viewModel.loadSeason(detail.id, season.seasonNumber)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingXs),
                        shape = RoundedCornerShape(Dimens.radiusMd),
                    ) {
                        Row(
                            modifier = Modifier.padding(Dimens.spacingMd),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = season.name ?: "", fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${season.episodeCount ?: 0} ${stringResource(R.string.watchlist_detail_episodes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                            )
                        }
                    }
                    if (isExpanded) {
                        val seasonDetail by viewModel.seasonDetail.collectAsState()
                        when (val sd = seasonDetail) {
                            is OperationResult.Success -> {
                                SeasonEpisodes(
                                    episodes = sd.data.episodes ?: emptyList(),
                                    tvId = detail.id,
                                    seasonNumber = season.seasonNumber,
                                )
                            }
                            else -> { /* loading or error */ }
                        }
                    }
                }
            }

            CastSection(
                cast = detail.credits?.cast,
                onPersonClick = { personId -> viewModel.loadPerson(personId) },
            )

            RecommendationsSection(
                recommendations = detail.recommendations?.results,
                mediaType = MediaType.TV,
                toWatchlistItem = { rec ->
                    WatchlistItem(
                        tmdbId = rec.id,
                        mediaType = MediaType.TV,
                        title = rec.name ?: "",
                        posterPath = rec.posterPath,
                        releaseDate = rec.firstAirDate?.toString(),
                        voteAverage = rec.voteAverage,
                    )
                },
            )
        }
    }
}

@Composable
fun SeasonEpisodes(
    episodes: List<TmdbEpisode>,
    tvId: Int,
    seasonNumber: Int,
) {
    Column(modifier = Modifier.padding(horizontal = Dimens.spacingMd)) {
        episodes.forEach { episode ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Dimens.spacingXs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                episode.stillPath?.let { path ->
                    MediaPoster(
                        model = TmdbImageUrl.posterList(path),
                        modifier = Modifier.size(width = 80.dp, height = 45.dp),
                    )
                }
                Column(modifier = Modifier.padding(start = Dimens.spacingSm)) {
                    Text(
                        text = "S${seasonNumber.toString().padStart(2, '0')}E${episode.episodeNumber.toString().padStart(2, '0')} ${episode.name ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                    episode.airDate?.let { date ->
                        Text(text = date.toString(), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorPlaceholder(message: String, onBack: () -> Unit, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = "Error: $message", style = MaterialTheme.typography.bodyMedium)
        Row {
            TextButton(onClick = onRetry) { Text("Retry") }
            TextButton(onClick = onBack) { Text("Back") }
        }
    }
}

@Composable
fun LoadingPlaceholder() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = "Loading...", style = MaterialTheme.typography.bodyMedium)
    }
}
