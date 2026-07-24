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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.MediaType
import app.moviebase.tmdb.model.TmdbCast
import app.moviebase.tmdb.model.TmdbEpisode
import app.moviebase.tmdb.model.TmdbMovieDetail
import app.moviebase.tmdb.model.TmdbSeasonDetail
import app.moviebase.tmdb.model.TmdbShowDetail
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.morningzeng.ktools.model.seal.OperationResult
import com.morningzeng.ktools.ui.compose.watchlist.CastMemberItem
import com.morningzeng.ktools.ui.compose.watchlist.MediaCard
import com.morningzeng.ktools.ui.compose.watchlist.MediaPoster
import com.morningzeng.ktools.ui.compose.watchlist.VoteBadge
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.WatchlistViewModel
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
    detail: TmdbMovieDetail,
    viewModel: WatchlistViewModel,
    onBack: () -> Unit,
    navController: androidx.navigation.NavHostController,
) {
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
                    IconButton(onClick = { /* TODO: remove */ }) {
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
            // Hero backdrop
            detail.backdropPath?.let { path ->
                MediaPoster(
                    model = "https://image.tmdb.org/t/p/w780$path",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentScale = ContentScale.Crop,
                )
            }

            // Poster + Title + Meta
            Row(modifier = Modifier.padding(Dimens.spacingMd)) {
                MediaPoster(
                    model = detail.posterPath?.let { "https://image.tmdb.org/t/p/w342$it" },
                    modifier = Modifier.size(width = 120.dp, height = 180.dp),
                )
                Column(modifier = Modifier.padding(start = Dimens.spacingMd)) {
                    Text(
                        text = detail.title ?: "",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Light,
                    )
                    detail.originalTitle?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(Dimens.spacingSm))
                    detail.releaseDate?.year?.let { year ->
                        Text(text = year.toString(), style = MaterialTheme.typography.bodySmall)
                    }
                    detail.runtime?.let { runtime ->
                        Text(text = "$runtime min", style = MaterialTheme.typography.bodySmall)
                    }
                    VoteBadge(voteAverage = detail.voteAverage)
                }
            }

            // Synopsis
            detail.overview?.let { overview ->
                var expanded by remember { mutableStateOf(false) }
                Text(
                    text = overview,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = Dimens.spacingMd),
                )
                TextButton(onClick = { expanded = !expanded }) {
                    Text(text = if (expanded) "收起" else "展开")
                }
            }

            // Cast
            detail.credits?.cast?.take(10)?.let { castList ->
                Text(
                    text = stringResource(R.string.watchlist_detail_cast),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(Dimens.spacingMd),
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                    contentPadding = PaddingValues(horizontal = Dimens.spacingMd),
                ) {
                    items(castList) { cast ->
                        CastMemberItem(cast = cast) {
                            viewModel.loadPerson(cast.id)
                        }
                    }
                }
            }

            // Recommendations
            detail.recommendations?.results?.take(10)?.let { recList ->
                Text(
                    text = stringResource(R.string.watchlist_detail_recommendations),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(Dimens.spacingMd),
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                    contentPadding = PaddingValues(horizontal = Dimens.spacingMd),
                ) {
                    items(recList) { rec ->
                        MediaCard(
                            item = WatchlistItem(
                                tmdbId = rec.id,
                                mediaType = MediaType.MOVIE,
                                title = rec.title ?: "",
                                posterPath = rec.posterPath,
                                releaseDate = rec.releaseDate?.toString(),
                                voteAverage = rec.voteAverage,
                            ),
                            onClick = {
                                val route = Route.WatchlistDetail.createRoute(rec.id, MediaType.MOVIE)
                                navController.navigate(route)
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TvDetailContent(
    detail: TmdbShowDetail,
    viewModel: WatchlistViewModel,
    onBack: () -> Unit,
    navController: androidx.navigation.NavHostController,
) {
    var expandedSeason by remember { mutableStateOf<Int?>(null) }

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
                    IconButton(onClick = { /* TODO: remove */ }) {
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
            // Hero backdrop
            detail.backdropPath?.let { path ->
                MediaPoster(
                    model = "https://image.tmdb.org/t/p/w780$path",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentScale = ContentScale.Crop,
                )
            }

            // Poster + Title + Meta
            Row(modifier = Modifier.padding(Dimens.spacingMd)) {
                MediaPoster(
                    model = detail.posterPath?.let { "https://image.tmdb.org/t/p/w342$it" },
                    modifier = Modifier.size(width = 120.dp, height = 180.dp),
                )
                Column(modifier = Modifier.padding(start = Dimens.spacingMd)) {
                    Text(
                        text = detail.name ?: "",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Light,
                    )
                    detail.originalName?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(Dimens.spacingSm))
                    detail.firstAirDate?.year?.let { year ->
                        Text(text = year.toString(), style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = "${detail.numberOfSeasons ?: 0} ${stringResource(R.string.watchlist_detail_seasons)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    VoteBadge(voteAverage = detail.voteAverage)
                }
            }

            // Synopsis
            detail.overview?.let { overview ->
                var expanded by remember { mutableStateOf(false) }
                Text(
                    text = overview,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = Dimens.spacingMd),
                )
                TextButton(onClick = { expanded = !expanded }) {
                    Text(text = if (expanded) "收起" else "展开")
                }
            }

            // Seasons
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

            // Cast
            detail.credits?.cast?.take(10)?.let { castList ->
                Text(
                    text = stringResource(R.string.watchlist_detail_cast),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(Dimens.spacingMd),
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                    contentPadding = PaddingValues(horizontal = Dimens.spacingMd),
                ) {
                    items(castList) { cast ->
                        CastMemberItem(cast = cast) {
                            viewModel.loadPerson(cast.id)
                        }
                    }
                }
            }

            // Recommendations
            detail.recommendations?.results?.take(10)?.let { recList ->
                Text(
                    text = stringResource(R.string.watchlist_detail_recommendations),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(Dimens.spacingMd),
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                    contentPadding = PaddingValues(horizontal = Dimens.spacingMd),
                ) {
                    items(recList) { rec ->
                        MediaCard(
                            item = WatchlistItem(
                                tmdbId = rec.id,
                                mediaType = MediaType.TV,
                                title = rec.name ?: "",
                                posterPath = rec.posterPath,
                                releaseDate = rec.firstAirDate?.toString(),
                                voteAverage = rec.voteAverage,
                            ),
                            onClick = {
                                val route = Route.WatchlistDetail.createRoute(rec.id, MediaType.TV)
                                navController.navigate(route)
                            },
                        )
                    }
                }
            }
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
                        model = "https://image.tmdb.org/t/p/w185$path",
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
