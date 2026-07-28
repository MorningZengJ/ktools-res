package com.morningzeng.ktools.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.enums.WatchStatus
import com.morningzeng.ktools.enums.WatchlistTab
import com.morningzeng.ktools.enums.WatchlistDisplayMode
import com.morningzeng.ktools.model.Constants
import app.moviebase.tmdb.model.TmdbConfiguration
import app.moviebase.tmdb.model.TmdbGenresResponse
import app.moviebase.tmdb.model.TmdbMediaListItem
import app.moviebase.tmdb.model.TmdbMovie
import app.moviebase.tmdb.model.TmdbSearchableListItem
import app.moviebase.tmdb.model.TmdbShow
import app.moviebase.tmdb.model.TmdbMovieDetail
import app.moviebase.tmdb.model.TmdbMultiPageResult
import app.moviebase.tmdb.model.TmdbPageResult
import app.moviebase.tmdb.model.TmdbPersonDetail
import app.moviebase.tmdb.model.TmdbSeasonDetail
import app.moviebase.tmdb.model.TmdbShowDetail
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.morningzeng.ktools.model.seal.GridState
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
    private val watchlistRepository: WatchlistRepository,
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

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
        tab.filterStatus?.let { status ->
            list.filter { it.watchStatus == status }
        } ?: list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 心愿单中所有条目的 ID 集合，key = "${tmdbId}_${mediaType.name}"，用于快速判定搜索结果中的条目是否已在心愿单 */
    val wishlistIds: StateFlow<Set<String>> = watchlist
        .map { list -> list.map { "${it.tmdbId}_${it.mediaType.name}" }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _displayMode = MutableStateFlow(WatchlistDisplayMode.LIST)
    val displayMode: StateFlow<WatchlistDisplayMode> = _displayMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<OperationResult<TmdbMultiPageResult>>(OperationResult.Loading)
    val searchResults: StateFlow<OperationResult<TmdbMultiPageResult>> = _searchResults.asStateFlow()

    private val _addSheetSearchQuery = MutableStateFlow("")
    val addSheetSearchQuery: StateFlow<String> = _addSheetSearchQuery.asStateFlow()

    private val _addSheetSearchState = MutableStateFlow(GridState<TmdbSearchableListItem>())
    val addSheetSearchState: StateFlow<GridState<TmdbSearchableListItem>> = _addSheetSearchState.asStateFlow()

    private val _trendingState = MutableStateFlow(GridState<TmdbSearchableListItem>())
    val trendingState: StateFlow<GridState<TmdbSearchableListItem>> = _trendingState.asStateFlow()

    private val _browseState = MutableStateFlow(GridState<TmdbMediaListItem>())
    val browseState: StateFlow<GridState<TmdbMediaListItem>> = _browseState.asStateFlow()

    private val _browseMediaType = MutableStateFlow(MediaType.MOVIE)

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

    /** 页面级加载中（初始加载、刷新等场景） */
    private val _isInitialLoading = MutableStateFlow(true)
    val isInitialLoading: StateFlow<Boolean> = _isInitialLoading.asStateFlow()

    /** 操作级加载中（添加、删除、修改时的按钮等待） */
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
            _displayMode.value = preferencesRepository.getWatchlistDisplayMode()
            loadTrending()
            loadGenres()
            loadConfiguration()
        }
        setupSearch(_searchQuery, _searchResults)
        setupAddSheetSearch()
        // 监听 watchlist 数据到达后关闭初始加载状态
        viewModelScope.launch {
            watchlist.collect { items ->
                if (_isInitialLoading.value) {
                    _isInitialLoading.value = false
                }
            }
        }
    }

    // ──────────── Actions ────────────

    fun toggleDisplayMode() {
        val newMode = when (_displayMode.value) {
            WatchlistDisplayMode.LIST -> WatchlistDisplayMode.GRID
            WatchlistDisplayMode.GRID -> WatchlistDisplayMode.LIST
        }
        _displayMode.value = newMode
        viewModelScope.launch {
            preferencesRepository.setWatchlistDisplayMode(newMode)
        }
    }

    fun setDisplayMode(mode: WatchlistDisplayMode) {
        _displayMode.value = mode
        viewModelScope.launch {
            preferencesRepository.setWatchlistDisplayMode(mode)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSearch() {
        _searchQuery.value = ""
    }

    fun resetAddSheetState() {
        _addSheetSearchQuery.value = ""
        _addSheetSearchState.value = GridState<TmdbSearchableListItem>()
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
        return addToWatchlist(tmdbId, mediaType, WatchStatus.WANT_TO_WATCH)
    }

    suspend fun addToWatchlist(tmdbId: Int, mediaType: MediaType, watchStatus: WatchStatus): Boolean {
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
                            watchStatus = watchStatus,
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
                            watchStatus = watchStatus,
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

    /**
     * 根据 tmdbId 和 mediaType 从清单移除条目。
     * 如果条目不存在则静默返回。
     */
    suspend fun removeFromWatchlist(tmdbId: Int, mediaType: MediaType) {
        val item = watchlistRepository.getWatchlistItem(tmdbId, mediaType).first()
        if (item != null) {
            removeFromWatchlist(item)
        }
    }

    suspend fun updateWatchStatus(item: WatchlistItem, newStatus: WatchStatus) {
        val updated = item.copy(
            watchStatus = newStatus,
            updatedAt = System.currentTimeMillis()
        )
        watchlistRepository.update(updated)
        _success.emit(UiMessage.Raw("已标记为「${newStatus.displayName}」"))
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
            _trendingState.value = GridState<TmdbSearchableListItem>(isLoading = true)
            val language = _currentLanguage.value
            val result = watchlistRepository.getTrending(language)
            result.onSuccess { data ->
                _trendingState.value = GridState<TmdbSearchableListItem>(
                    items = data.results.filter { it is TmdbMovie || it is TmdbShow },
                    currentPage = 1,
                    totalPages = data.totalPages,
                )
            }.onError { msg ->
                _trendingState.value = GridState<TmdbSearchableListItem>(error = msg)
            }
        }
    }

    fun discoverMovies(sortBy: String = "popularity.desc", withGenres: String? = null) {
        _browseMediaType.value = MediaType.MOVIE
        viewModelScope.launch {
            _browseState.value = GridState<TmdbMediaListItem>(isLoading = true)
            val language = _currentLanguage.value
            val result = watchlistRepository.discoverMovies(language, sortBy, withGenres, page = 1)
            result.onSuccess { data ->
                @Suppress("UNCHECKED_CAST")
                val typedResult = data as TmdbPageResult<TmdbMediaListItem>
                _browseState.value = GridState<TmdbMediaListItem>(
                    items = typedResult.results,
                    currentPage = 1,
                    totalPages = typedResult.totalPages,
                )
            }.onError { msg ->
                _browseState.value = GridState<TmdbMediaListItem>(error = msg)
            }
        }
    }

    fun discoverTv(sortBy: String = "popularity.desc", withGenres: String? = null) {
        _browseMediaType.value = MediaType.TV
        viewModelScope.launch {
            _browseState.value = GridState<TmdbMediaListItem>(isLoading = true)
            val language = _currentLanguage.value
            val result = watchlistRepository.discoverTv(language, sortBy, withGenres, page = 1)
            result.onSuccess { data ->
                @Suppress("UNCHECKED_CAST")
                val typedResult = data as TmdbPageResult<TmdbMediaListItem>
                _browseState.value = GridState<TmdbMediaListItem>(
                    items = typedResult.results,
                    currentPage = 1,
                    totalPages = typedResult.totalPages,
                )
            }.onError { msg ->
                _browseState.value = GridState<TmdbMediaListItem>(error = msg)
            }
        }
    }

    /**
     * 添加页面搜索结果搜索管道：监听输入变化 → 重置 GridState → 请求第 1 页。
     */
    private fun setupAddSheetSearch() {
        viewModelScope.launch {
            _addSheetSearchQuery
                .debounce(SEARCH_DEBOUNCE_MS)
                .collect { query ->
                    if (query.length < 2) {
                        _addSheetSearchState.value = GridState<TmdbSearchableListItem>()
                        return@collect
                    }
                    _addSheetSearchState.value = GridState<TmdbSearchableListItem>(isLoading = true)
                    val language = _currentLanguage.value
                    val result = watchlistRepository.searchMulti(query, language, page = 1)
                    result.onSuccess { data ->
                        _addSheetSearchState.value = GridState<TmdbSearchableListItem>(
                            items = data.results.filter { it is TmdbMovie || it is TmdbShow },
                            currentPage = 1,
                            totalPages = data.totalPages,
                        )
                    }.onError { msg ->
                        _addSheetSearchState.value = GridState<TmdbSearchableListItem>(error = msg)
                    }
                }
        }
    }

    fun loadMoreSearchResults() {
        val state = _addSheetSearchState.value
        val query = _addSheetSearchQuery.value
        if (state.isLoadingMore || !state.hasMore || query.length < 2) return
        viewModelScope.launch {
            _addSheetSearchState.value = GridState(
                items = state.items,
                currentPage = state.currentPage,
                totalPages = state.totalPages,
                isLoadingMore = true,
            )
            val language = _currentLanguage.value
            val nextPage = state.currentPage + 1
            val result = watchlistRepository.searchMulti(query, language, page = nextPage)
            result.onSuccess { data ->
                val valid = data.results.filter { it is TmdbMovie || it is TmdbShow }
                _addSheetSearchState.value = GridState<TmdbSearchableListItem>(
                    items = (state.items + valid).distinctBy { it.id },
                    currentPage = nextPage,
                    totalPages = data.totalPages,
                )
            }.onError { msg ->
                _addSheetSearchState.value = GridState(
                    items = state.items,
                    currentPage = state.currentPage,
                    totalPages = state.totalPages,
                    error = msg,
                )
            }
        }
    }

    fun loadMoreTrending() {
        val state = _trendingState.value
        if (state.isLoadingMore || !state.hasMore) return
        viewModelScope.launch {
            _trendingState.value = GridState(
                items = state.items,
                currentPage = state.currentPage,
                totalPages = state.totalPages,
                isLoadingMore = true,
            )
            val language = _currentLanguage.value
            val nextPage = state.currentPage + 1
            val result = watchlistRepository.getTrending(language, page = nextPage)
            result.onSuccess { data ->
                val valid = data.results.filter { it is TmdbMovie || it is TmdbShow }
                _trendingState.value = GridState<TmdbSearchableListItem>(
                    items = (state.items + valid).distinctBy { it.id },
                    currentPage = nextPage,
                    totalPages = data.totalPages,
                )
            }.onError { msg ->
                _trendingState.value = GridState(
                    items = state.items,
                    currentPage = state.currentPage,
                    totalPages = state.totalPages,
                    error = msg,
                )
            }
        }
    }

    fun loadMoreBrowseResults() {
        val state = _browseState.value
        if (state.isLoadingMore || !state.hasMore) return
        viewModelScope.launch {
            _browseState.value = GridState(
                items = state.items,
                currentPage = state.currentPage,
                totalPages = state.totalPages,
                isLoadingMore = true,
            )
            val language = _currentLanguage.value
            val nextPage = state.currentPage + 1
            val result = when (_browseMediaType.value) {
                MediaType.MOVIE -> watchlistRepository.discoverMovies(language, page = nextPage)
                MediaType.TV -> watchlistRepository.discoverTv(language, page = nextPage)
            }
            result.onSuccess { data ->
                @Suppress("UNCHECKED_CAST")
                val typedResult = data as TmdbPageResult<TmdbMediaListItem>
                _browseState.value = GridState<TmdbMediaListItem>(
                    items = (state.items + typedResult.results).distinctBy { it.id },
                    currentPage = nextPage,
                    totalPages = typedResult.totalPages,
                )
            }.onError { msg ->
                _browseState.value = GridState(
                    items = state.items,
                    currentPage = state.currentPage,
                    totalPages = state.totalPages,
                    error = msg,
                )
            }
        }
    }

    /**
     * 建立防抖搜索管道：监听 source，防抖 400ms 后执行搜索并写入 target。
     * 与 [setupSearch] 配合消除重复搜索逻辑。
     */
    private fun setupSearch(
        source: MutableStateFlow<String>,
        target: MutableStateFlow<OperationResult<TmdbMultiPageResult>>,
    ) {
        viewModelScope.launch {
            source
                .debounce(SEARCH_DEBOUNCE_MS)
                .filter { it.length >= 2 }
                .collect { query ->
                    target.value = OperationResult.Loading
                    target.value = watchlistRepository.searchMulti(query, _currentLanguage.value)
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
