package com.morningzeng.ktools.service.repository

import com.morningzeng.ktools.utils.Logger
import androidx.datastore.preferences.core.Preferences
import com.morningzeng.ktools.dao.WatchlistDAO
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.enums.WatchStatus
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.morningzeng.ktools.model.seal.OperationResult
import app.moviebase.tmdb.Tmdb3
import app.moviebase.tmdb.Tmdb4
import app.moviebase.tmdb.image.TmdbImageUrlBuilder
import app.moviebase.tmdb.model.*
import app.moviebase.tmdb.core.TmdbException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WatchlistRepository @Inject constructor(
    private val watchlistDAO: WatchlistDAO,
    private val tmdb3: Tmdb3,
    private val tmdb4: Tmdb4,
    private val preferencesRepository: com.morningzeng.ktools.service.repository.PreferencesRepository,
) {
    companion object {
        private const val TAG = "WatchlistRepo"
    }

    private val languageFlow: Flow<String> = preferencesRepository.dataStore.data
        .map { prefs: Preferences -> prefs[Constants.Tmdb.languageKey] ?: Constants.Tmdb.DEFAULT_LANGUAGE }

    // ──────────── Local (Room) ────────────

    fun getWatchlist(): Flow<List<WatchlistItem>> = watchlistDAO.getAll()

    fun getWatchlist(status: WatchStatus): Flow<List<WatchlistItem>> = watchlistDAO.getByWatchStatus(status.name)

    fun getWatchlistItem(tmdbId: Int, mediaType: MediaType): Flow<WatchlistItem?> =
        watchlistDAO.getByTmdbIdAsFlow(tmdbId, mediaType)

    suspend fun insert(item: WatchlistItem) = watchlistDAO.insert(item)

    suspend fun update(item: WatchlistItem) = watchlistDAO.update(item)

    suspend fun delete(item: WatchlistItem) = watchlistDAO.delete(item)

    suspend fun deleteById(id: Long) = watchlistDAO.deleteById(id)

    suspend fun exists(tmdbId: Int, mediaType: MediaType): Boolean =
        watchlistDAO.countByTmdbId(tmdbId, mediaType) > 0

    /** 按 (tmdbId, mediaType) 查找（suspend，供合并逻辑使用） */
    suspend fun getByTmdbId(tmdbId: Int, mediaType: MediaType): WatchlistItem? =
        watchlistDAO.getByTmdbId(tmdbId, mediaType)

    suspend fun count(): Int = watchlistDAO.count()

    // ──────────── Sync ────────────

    /** 获取所有记录用于同步/导出 */
    suspend fun getAllSync(): List<WatchlistItem> = watchlistDAO.getAllSync()

    /** 批量删除所有记录 */
    suspend fun deleteAll() = watchlistDAO.deleteAll()

    /** 增量合并（按 tmdbId + mediaType 配对，syncUpdatedAt 最后写入胜） */
    suspend fun syncMerge(items: List<WatchlistItem>) = watchlistDAO.syncMerge(items)

    /** 获取缺少 syncId 的记录（初始化用） */
    suspend fun getWithoutSyncId(): List<WatchlistItem> = watchlistDAO.getWithoutSyncId()

    // ──────────── TMDB API ────────────

    suspend fun searchMulti(query: String, language: String, page: Int = 1): OperationResult<TmdbMultiPageResult> =
        safeApiCall("searchMulti") { tmdb3.search.findMulti(query = query, page = page, language = language) }

    suspend fun getMovieDetail(movieId: Int, language: String): OperationResult<TmdbMovieDetail> =
        safeApiCall("getMovieDetail") {
            tmdb3.movies.getDetails(
                movieId = movieId,
                language = language,
                appendResponses = listOf(
                    AppendResponse.CREDITS,
                    AppendResponse.IMAGES,
                    AppendResponse.RECOMMENDATIONS,
                )
            )
        }

    suspend fun getTvDetail(tvId: Int, language: String): OperationResult<TmdbShowDetail> =
        safeApiCall("getTvDetail") {
            tmdb3.show.getDetails(
                showId = tvId,
                language = language,
                appendResponses = listOf(
                    AppendResponse.CREDITS,
                    AppendResponse.IMAGES,
                    AppendResponse.RECOMMENDATIONS,
                )
            )
        }

    suspend fun getSeason(tvId: Int, seasonNumber: Int, language: String): OperationResult<TmdbSeasonDetail> =
        safeApiCall("getSeason") { tmdb3.showSeasons.getDetails(showId = tvId, seasonNumber = seasonNumber, language = language) }

    suspend fun getPerson(personId: Int, language: String): OperationResult<TmdbPersonDetail> =
        safeApiCall("getPerson") { tmdb3.people.getDetails(personId = personId, language = language) }

    suspend fun getTrending(language: String, page: Int = 1): OperationResult<TmdbMultiPageResult> = safeApiCall("getTrending") {
        val movies = tmdb3.trending.getTrendingMovies(
            timeWindow = TmdbTimeWindow.WEEK,
            page = page,
            language = language
        )
        val shows = tmdb3.trending.getTrendingShows(
            timeWindow = TmdbTimeWindow.WEEK,
            page = page,
            language = language
        )
        TmdbMultiPageResult(
            page = page,
            results = (movies.results + shows.results).distinctBy { it.id },
            totalResults = movies.totalResults + shows.totalResults,
            totalPages = maxOf(movies.totalPages, shows.totalPages)
        )
    }

    suspend fun discoverMovies(
        language: String,
        sortBy: String = "popularity.desc",
        withGenres: String? = null,
        page: Int = 1,
    ): OperationResult<TmdbPageResult<out TmdbMediaListItem>> {
        val parts = sortBy.split(".", limit = 2)
        val sortField = parts.getOrNull(0) ?: "popularity"
        val sortOrderStr = parts.getOrNull(1) ?: "desc"
        val sortOrder = if (sortOrderStr.equals("desc", ignoreCase = true)) TmdbSortOrder.DESC else TmdbSortOrder.ASC
        val sortByEnum = when (sortField) {
            "popularity" -> TmdbDiscoverMovieSortBy.POPULARITY
            "release_date" -> TmdbDiscoverMovieSortBy.RELEASE_DATE
            "revenue" -> TmdbDiscoverMovieSortBy.REVENUE
            "primary_release_date" -> TmdbDiscoverMovieSortBy.PRIMARY_RELEASE_DATE
            "original_title" -> TmdbDiscoverMovieSortBy.ORIGINAL_TITLE
            "vote_average" -> TmdbDiscoverMovieSortBy.VOTE_AVERAGE
            "vote_count" -> TmdbDiscoverMovieSortBy.VOTE_COUNT
            else -> TmdbDiscoverMovieSortBy.POPULARITY
        }
        val discover = TmdbDiscover.Movie(
            sortBy = sortByEnum,
            sortOrder = sortOrder,
            withGenres = withGenres?.let { genreString ->
                TmdbDiscoverFilter(items = genreString.split(","))
            }
        )
        return safeApiCall("discoverMovies") { tmdb3.discover.discoverMovie(page = page, language = language, discover = discover) }
    }

    suspend fun discoverTv(
        language: String,
        sortBy: String = "popularity.desc",
        withGenres: String? = null,
        page: Int = 1,
    ): OperationResult<TmdbPageResult<out TmdbMediaListItem>> {
        val parts = sortBy.split(".", limit = 2)
        val sortField = parts.getOrNull(0) ?: "popularity"
        val sortOrderStr = parts.getOrNull(1) ?: "desc"
        val sortOrder = if (sortOrderStr.equals("desc", ignoreCase = true)) TmdbSortOrder.DESC else TmdbSortOrder.ASC
        val sortByEnum = when (sortField) {
            "popularity" -> TmdbDiscoverShowSortBy.POPULARITY
            "vote_average" -> TmdbDiscoverShowSortBy.VOTE_AVERAGE
            "first_air_date" -> TmdbDiscoverShowSortBy.FIRST_AIR_DATE
            "name" -> TmdbDiscoverShowSortBy.NAME
            "vote_count" -> TmdbDiscoverShowSortBy.VOTE_COUNT
            else -> TmdbDiscoverShowSortBy.POPULARITY
        }
        val discover = TmdbDiscover.Show(
            sortBy = sortByEnum,
            sortOrder = sortOrder,
            withGenres = withGenres?.let { genreString ->
                TmdbDiscoverFilter(items = genreString.split(","))
            }
        )
        return safeApiCall("discoverTv") { tmdb3.discover.discoverShow(page = page, language = language, discover = discover) }
    }

    suspend fun getMovieGenres(language: String): OperationResult<TmdbGenresResponse> =
        safeApiCall("getMovieGenres") { tmdb3.genres.getMovieList(language = language) }

    suspend fun getTvGenres(language: String): OperationResult<TmdbGenresResponse> =
        safeApiCall("getTvGenres") { tmdb3.genres.getTvList(language = language) }

    suspend fun getConfiguration(): OperationResult<TmdbConfiguration> =
        safeApiCall("getConfiguration") { tmdb3.configuration.getApiConfiguration() }

    // ==================== TMDB OAuth ====================

    suspend fun createTmdbRequestToken(): Result<Tmdb4RequestToken> = runCatching {
        Logger.d(TAG, "createTmdbRequestToken: requesting token, redirect=${Constants.Tmdb.AUTH_REDIRECT_URI}")
        val body = Tmdb4RedirectToBodyAuth(redirectTo = Constants.Tmdb.AUTH_REDIRECT_URI)
        tmdb4.auth.requestToken(auth = body).also {
            Logger.d(TAG, "createTmdbRequestToken: success=${it.success}, statusCode=${it.statusCode}")
        }
    }.onFailure {
        if (it is TmdbException) {
            Logger.e(TAG, "createTmdbRequestToken 失败: statusCode=${it.statusCode}, statusMessage=${it.tmdbResponse.statusMessage}, url=${it.requestUrl}")
        } else {
            Logger.e(TAG, "createTmdbRequestToken 失败", it)
        }
    }

    suspend fun createTmdbAccessToken(requestToken: String): Result<Tmdb4AccessToken> = runCatching {
        Logger.d(TAG, "createTmdbAccessToken: exchanging request_token")
        val body = Tmdb4RequestTokenBody(requestToken = requestToken)
        tmdb4.auth.accessToken(requestToken = body).also {
            Logger.d(TAG, "createTmdbAccessToken: success=${it.success}, statusCode=${it.statusCode}")
        }
    }.onFailure {
        if (it is TmdbException) {
            Logger.e(TAG, "createTmdbAccessToken 失败: statusCode=${it.statusCode}, statusMessage=${it.tmdbResponse.statusMessage}, url=${it.requestUrl}, requestToken=$requestToken")
        } else {
            Logger.e(TAG, "createTmdbAccessToken 失败: requestToken=$requestToken", it)
        }
    }

    // ──────────── Helpers ────────────

    suspend fun currentLanguage(): String = languageFlow.first()

    fun buildImageUrl(path: String?, size: String = "w500"): String? =
        if (path.isNullOrBlank()) null else TmdbImageUrlBuilder.build(path, size)

    private suspend fun <T> safeApiCall(
        operationName: String,
        block: suspend () -> T
    ): OperationResult<T> = try {
        OperationResult.Success(block())
    } catch (e: Exception) {
        Logger.e(TAG, "$operationName 失败: ${e.message}", e)
        OperationResult.Error(
            message = e.message ?: "Unknown error",
            cause = e
        )
    }
}
