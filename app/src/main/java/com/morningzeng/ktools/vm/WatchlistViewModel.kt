package com.morningzeng.ktools.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.enums.WatchlistTab
import com.morningzeng.ktools.model.Constants
import app.moviebase.tmdb.model.TmdbConfiguration
import app.moviebase.tmdb.model.TmdbGenresResponse
import app.moviebase.tmdb.model.TmdbMediaListItem
import app.moviebase.tmdb.model.TmdbMovieDetail
import app.moviebase.tmdb.model.TmdbMultiPageResult
import app.moviebase.tmdb.model.TmdbPageResult
import app.moviebase.tmdb.model.TmdbPersonDetail
import app.moviebase.tmdb.model.TmdbSeasonDetail
import app.moviebase.tmdb.model.TmdbShowDetail
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.morningzeng.ktools.model.seal.OperationResult
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.WatchlistRepository
import com.morningzeng.ktools.utils.Logger
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class WatchlistViewModel @Inject constructor(
    application: Application,
    private val watchlistRepository: WatchlistRepository,
    private val preferencesRepository: PreferencesRepository,
) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "WatchlistVM"
        private const val SEARCH_DEBOUNCE_MS = 400L
    }

    // ──────────── State ────────────

    val watchlist: StateFlow<List<WatchlistItem>> = watchlistRepository.getWatchlist()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTab = MutableStateFlow(WatchlistTab.ALL)
    val selectedTab: StateFlow<WatchlistTab> = _selectedTab.asStateFlow()

    val filteredWatchlist: StateFlow<List<WatchlistItem>> = combine(
        watchlist,
        _selectedTab
    ) { list, tab ->
        when (tab) {
            WatchlistTab.ALL -> list
            WatchlistTab.UNWATCHED -> list.filter { !it.watched }
            WatchlistTab.WATCHED -> list.filter { it.watched }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<OperationResult<TmdbMultiPageResult>>(OperationResult.Loading)
    val searchResults: StateFlow<OperationResult<TmdbMultiPageResult>> = _searchResults.asStateFlow()

    private val _addSheetSearchQuery = MutableStateFlow("")
    val addSheetSearchQuery: StateFlow<String> = _addSheetSearchQuery.asStateFlow()

    private val _addSheetSearchResults = MutableStateFlow<OperationResult<TmdbMultiPageResult>>(OperationResult.Loading)
    val addSheetSearchResults: StateFlow<OperationResult<TmdbMultiPageResult>> = _addSheetSearchResults.asStateFlow()

    private val _trending = MutableStateFlow<OperationResult<TmdbMultiPageResult>>(OperationResult.Loading)
    val trending: StateFlow<OperationResult<TmdbMultiPageResult>> = _trending.asStateFlow()

    private val _browseResults = MutableStateFlow<OperationResult<TmdbPageResult<out TmdbMediaListItem>>>(OperationResult.Loading)
    val browseResults: StateFlow<OperationResult<TmdbPageResult<out TmdbMediaListItem>>> = _browseResults.asStateFlow()

    private val _movieGenres = MutableStateFlow<OperationResult<TmdbGenresResponse>>(OperationResult.Loading)
    val movieGenres: StateFlow<OperationResult<TmdbGenresResponse>> = _movieGenres.asStateFlow()

    private val _tvGenres = MutableStateFlow<OperationResult<TmdbGenresResponse>>(OperationResult.Loading)
    val tvGenres: StateFlow<OperationResult<TmdbGenresResponse>> = _tvGenres.asStateFlow()

    private val _configuration = MutableStateFlow<OperationResult<TmdbConfiguration>>(OperationResult.Loading)
    val configuration: StateFlow<OperationResult<TmdbConfiguration>> = _configuration.asStateFlow()

    private val _currentLanguage = MutableStateFlow(Constants.Tmdb.DEFAULT_LANGUAGE)
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    // ──────────── Detail ────────────

    private val _movieDetail = MutableStateFlow<OperationResult<TmdbMovieDetail>>(OperationResult.Loading)
    val movieDetail: StateFlow<OperationResult<TmdbMovieDetail>> = _movieDetail.asStateFlow()

    private val _tvDetail = MutableStateFlow<OperationResult<TmdbShowDetail>>(OperationResult.Loading)
    val tvDetail: StateFlow<OperationResult<TmdbShowDetail>> = _tvDetail.asStateFlow()

    private val _seasonDetail = MutableStateFlow<OperationResult<TmdbSeasonDetail>?>(null)
    val seasonDetail: StateFlow<OperationResult<TmdbSeasonDetail>?> = _seasonDetail.asStateFlow()

    private val _personDetail = MutableStateFlow<OperationResult<TmdbPersonDetail>?>(null)
    val personDetail: StateFlow<OperationResult<TmdbPersonDetail>?> = _personDetail.asStateFlow()

    // ──────────── UI State ────────────

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableSharedFlow<UiMessage>()
    val error: SharedFlow<UiMessage> = _error.asSharedFlow()

    private val _success = MutableSharedFlow<UiMessage>()
    val success: SharedFlow<UiMessage> = _success.asSharedFlow()

    // ──────────── Init ────────────

    init {
        viewModelScope.launch {
            _currentLanguage.value = watchlistRepository.currentLanguage()
            loadTrending()
            loadGenres()
            loadConfiguration()
        }
        viewModelScope.launch {
            _searchQuery
                .debounce(SEARCH_DEBOUNCE_MS)
                .filter { it.length >= 2 }
                .collect { query ->
                    _searchResults.value = OperationResult.Loading
                    val language = _currentLanguage.value
                    val result = watchlistRepository.searchMulti(query, language)
                    _searchResults.value = result
                }
        }
        viewModelScope.launch {
            _addSheetSearchQuery
                .debounce(SEARCH_DEBOUNCE_MS)
                .filter { it.length >= 2 }
                .collect { query ->
                    _addSheetSearchResults.value = OperationResult.Loading
                    val language = _currentLanguage.value
                    val result = watchlistRepository.searchMulti(query, language)
                    _addSheetSearchResults.value = result
                }
        }
    }

    // ──────────── Actions ────────────

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSearch() {
        _searchQuery.value = ""
    }

    fun resetAddSheetState() {
        _addSheetSearchQuery.value = ""
        _addSheetSearchResults.value = OperationResult.Loading
    }

    fun searchForAddSheet(query: String) {
        _addSheetSearchQuery.value = query
    }

    fun selectTab(tab: WatchlistTab) {
        _selectedTab.value = tab
    }

    fun changeLanguage(language: String) {
        viewModelScope.launch {
            preferencesRepository.dataStore.edit { prefs: MutablePreferences ->
                prefs[Constants.Tmdb.languageKey] = language
            }
            _currentLanguage.value = language
        }
    }

    suspend fun addToWatchlist(tmdbId: Int, mediaType: MediaType): Boolean {
        if (watchlistRepository.exists(tmdbId, mediaType)) {
            _error.emit(UiMessage.Raw("Already in watchlist"))
            return false
        }
        _isLoading.value = true
        val language = _currentLanguage.value

        return when (mediaType) {
            MediaType.MOVIE -> {
                val result = watchlistRepository.getMovieDetail(tmdbId, language)
                when (result) {
                    is OperationResult.Success -> {
                        val d = result.data
                        val item = WatchlistItem(
                            tmdbId = tmdbId,
                            mediaType = mediaType,
                            title = d.title ?: "",
                            originalTitle = d.originalTitle,
                            posterPath = d.posterPath,
                            releaseDate = d.releaseDate?.toString(),
                            overview = d.overview,
                            voteAverage = d.voteAverage,
                        )
                        watchlistRepository.insert(item)
                        _success.emit(UiMessage.Raw("Added to watchlist"))
                        _isLoading.value = false
                        true
                    }
                    is OperationResult.Error -> {
                        Logger.e(TAG, "addToWatchlist 失败: tmdbId=$tmdbId, type=$mediaType, msg=${result.message}")
                        _error.emit(UiMessage.Raw(result.message))
                        _isLoading.value = false
                        false
                    }
                    OperationResult.Loading -> {
                        _isLoading.value = false
                        false
                    }
                }
            }
            MediaType.TV -> {
                val result = watchlistRepository.getTvDetail(tmdbId, language)
                when (result) {
                    is OperationResult.Success -> {
                        val d = result.data
                        val item = WatchlistItem(
                            tmdbId = tmdbId,
                            mediaType = mediaType,
                            title = d.name ?: "",
                            originalTitle = d.originalName,
                            posterPath = d.posterPath,
                            releaseDate = d.firstAirDate?.toString(),
                            overview = d.overview,
                            voteAverage = d.voteAverage,
                        )
                        watchlistRepository.insert(item)
                        _success.emit(UiMessage.Raw("Added to watchlist"))
                        _isLoading.value = false
                        true
                    }
                    is OperationResult.Error -> {
                        Logger.e(TAG, "addToWatchlist 失败: tmdbId=$tmdbId, type=$mediaType, msg=${result.message}")
                        _isLoading.value = false
                        false
                    }
                    OperationResult.Loading -> {
                        _isLoading.value = false
                        false
                    }
                }
            }
        }
    }

    suspend fun removeFromWatchlist(item: WatchlistItem) {
        watchlistRepository.delete(item)
        _success.emit(UiMessage.Raw("Removed from watchlist"))
    }

    suspend fun toggleWatched(item: WatchlistItem) {
        val updated = item.copy(
            watched = !item.watched,
            updatedAt = System.currentTimeMillis()
        )
        watchlistRepository.update(updated)
        val msg = if (updated.watched) "Marked as watched" else "Marked as unwatched"
        _success.emit(UiMessage.Raw(msg))
    }

    suspend fun updateNotes(item: WatchlistItem, notes: String) {
        watchlistRepository.update(item.copy(userNotes = notes, updatedAt = System.currentTimeMillis()))
    }

    suspend fun updateRating(item: WatchlistItem, rating: Float) {
        watchlistRepository.update(item.copy(userRating = rating, updatedAt = System.currentTimeMillis()))
    }

    fun loadMovieDetail(movieId: Int) {
        viewModelScope.launch {
            _movieDetail.value = OperationResult.Loading
            val language = _currentLanguage.value
            val result = watchlistRepository.getMovieDetail(movieId, language)
            _movieDetail.value = result
            if (result is OperationResult.Error) {
                Logger.e(TAG, "loadMovieDetail 失败: movieId=$movieId, msg=${result.message}")
                _error.emit(UiMessage.Raw(result.message))
            }
        }
    }

    fun loadTvDetail(tvId: Int) {
        viewModelScope.launch {
            _tvDetail.value = OperationResult.Loading
            val language = _currentLanguage.value
            val result = watchlistRepository.getTvDetail(tvId, language)
            _tvDetail.value = result
            if (result is OperationResult.Error) {
                Logger.e(TAG, "loadTvDetail 失败: tvId=$tvId, msg=${result.message}")
                _error.emit(UiMessage.Raw(result.message))
            }
        }
    }

    fun loadSeason(tvId: Int, seasonNumber: Int) {
        viewModelScope.launch {
            _seasonDetail.value = OperationResult.Loading
            val language = _currentLanguage.value
            val result = watchlistRepository.getSeason(tvId, seasonNumber, language)
            _seasonDetail.value = result
            if (result is OperationResult.Error) {
                Logger.e(TAG, "loadSeason 失败: tvId=$tvId, season=$seasonNumber, msg=${result.message}")
            }
        }
    }

    fun loadPerson(personId: Int) {
        viewModelScope.launch {
            _personDetail.value = OperationResult.Loading
            val language = _currentLanguage.value
            val result = watchlistRepository.getPerson(personId, language)
            _personDetail.value = result
            if (result is OperationResult.Error) {
                Logger.e(TAG, "loadPerson 失败: personId=$personId, msg=${result.message}")
                _error.emit(UiMessage.Raw(result.message))
            }
        }
    }

    fun loadTrending() {
        viewModelScope.launch {
            _trending.value = OperationResult.Loading
            val language = _currentLanguage.value
            _trending.value = watchlistRepository.getTrending(language)
            if (_trending.value is OperationResult.Error) {
                Logger.w(TAG, "loadTrending 失败: language=$language")
            }
        }
    }

    fun discoverMovies(sortBy: String = "popularity.desc", withGenres: String? = null) {
        viewModelScope.launch {
            _browseResults.value = OperationResult.Loading
            val language = _currentLanguage.value
            _browseResults.value = watchlistRepository.discoverMovies(language, sortBy, withGenres)
            if (_browseResults.value is OperationResult.Error) {
                Logger.w(TAG, "discoverMovies 失败: language=$language, sortBy=$sortBy, genres=$withGenres")
            }
        }
    }

    fun discoverTv(sortBy: String = "popularity.desc", withGenres: String? = null) {
        viewModelScope.launch {
            _browseResults.value = OperationResult.Loading
            val language = _currentLanguage.value
            _browseResults.value = watchlistRepository.discoverTv(language, sortBy, withGenres)
            if (_browseResults.value is OperationResult.Error) {
                Logger.w(TAG, "discoverTv 失败: language=$language, sortBy=$sortBy, genres=$withGenres")
            }
        }
    }

    private fun loadGenres() {
        viewModelScope.launch {
            val language = _currentLanguage.value
            _movieGenres.value = watchlistRepository.getMovieGenres(language)
            if (_movieGenres.value is OperationResult.Error) {
                Logger.w(TAG, "getMovieGenres 失败: language=$language")
            }
            _tvGenres.value = watchlistRepository.getTvGenres(language)
            if (_tvGenres.value is OperationResult.Error) {
                Logger.w(TAG, "getTvGenres 失败: language=$language")
            }
        }
    }

    private fun loadConfiguration() {
        viewModelScope.launch {
            _configuration.value = watchlistRepository.getConfiguration()
            if (_configuration.value is OperationResult.Error) {
                Logger.w(TAG, "getConfiguration 失败")
            }
        }
    }
}
