package com.xiaoxili.movies

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.xiaoxili.movies.data.AppConfig
import com.xiaoxili.movies.data.CmsApi
import com.xiaoxili.movies.data.CmsException
import com.xiaoxili.movies.data.CmsMatch
import com.xiaoxili.movies.data.CmsSearchResult
import com.xiaoxili.movies.data.FavoriteItem
import com.xiaoxili.movies.data.IndexedEpisode
import com.xiaoxili.movies.data.MediaType
import com.xiaoxili.movies.data.PlaySource
import com.xiaoxili.movies.data.SeasonResolution
import com.xiaoxili.movies.data.SeasonResolutionMode
import com.xiaoxili.movies.data.TmdbApi
import com.xiaoxili.movies.data.TmdbCastMember
import com.xiaoxili.movies.data.TmdbCreditsResponse
import com.xiaoxili.movies.data.TmdbCrewMember
import com.xiaoxili.movies.data.TmdbException
import com.xiaoxili.movies.data.TmdbFilter
import com.xiaoxili.movies.data.TmdbMovieDetail
import com.xiaoxili.movies.data.TmdbMovieSummary
import com.xiaoxili.movies.data.TmdbPagedResponse
import com.xiaoxili.movies.data.TmdbSeasonDetail
import com.xiaoxili.movies.data.TmdbSeasonSummary
import com.xiaoxili.movies.data.TmdbTvDetail
import com.xiaoxili.movies.data.TmdbTvSummary
import com.xiaoxili.movies.data.WatchHistoryItem
import com.xiaoxili.movies.data.parseSeasonInfo
import com.xiaoxili.movies.data.resolveSeasonEpisodes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/* ---------------------------- 页面状态模型 ---------------------------- */

enum class HomeSection(val label: String) {
    MOVIE("电影"),
    TV("电视剧"),
    FAVORITES("收藏"),
    HISTORY("历史")
}

enum class HomeTab(val label: String) {
    POPULAR("热门"),
    NOW_PLAYING("上映"),
    TOP_RATED("高分")
}

enum class EpisodeViewMode {
    BY_SEASON,
    ALL
}

data class MovieFilter(
    val genreId: Int? = null,
    val year: Int? = null,
    val region: String? = null
)

data class GenreOption(val label: String, val id: Int?)
data class RegionOption(val label: String, val code: String?)

data class HomeUiState(
    val tab: HomeTab = HomeTab.POPULAR,
    val filter: MovieFilter = MovieFilter(),
    val movies: List<TmdbMovieSummary> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val endReached: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val homeScrollIndex: Int = 0,
    val homeScrollOffset: Int = 0,
    val homeScrollResetVersion: Int = 0,
    val searchQuery: String = "",
    val searchMovies: List<TmdbMovieSummary> = emptyList(),
    val searchPage: Int = 1,
    val searchTotalPages: Int = 1,
    val searchEndReached: Boolean = false,
    val isSearching: Boolean = false,
    val isLoadingMoreSearch: Boolean = false,
    val searchError: String? = null
) {
    val hasFilter: Boolean
        get() = filter.genreId != null || filter.year != null || filter.region != null

    val isSearchMode: Boolean
        get() = searchQuery.isNotBlank()
}

data class TvHomeUiState(
    val tab: HomeTab = HomeTab.POPULAR,
    val filter: MovieFilter = MovieFilter(),
    val shows: List<TmdbTvSummary> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val endReached: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val searchQuery: String = "",
    val searchShows: List<TmdbTvSummary> = emptyList(),
    val searchPage: Int = 1,
    val searchTotalPages: Int = 1,
    val searchEndReached: Boolean = false,
    val isSearching: Boolean = false,
    val isLoadingMoreSearch: Boolean = false,
    val searchError: String? = null
) {
    val isSearchMode: Boolean
        get() = searchQuery.isNotBlank()
}

data class CmsSourceRef(
    val matchIndex: Int,
    val sourceIndex: Int,
    val match: CmsMatch,
    val source: PlaySource
) {
    val displayName: String
        get() = "${match.siteHost} · ${source.name}"
}

data class DetailUiState(
    val mediaType: MediaType = MediaType.MOVIE,
    val movieId: Int? = null,
    val movieTitle: String = "",
    val movieYear: Int? = null,
    val isLoadingDetail: Boolean = false,
    val detail: TmdbMovieDetail? = null,
    val tvDetail: TmdbTvDetail? = null,
    val detailError: String? = null,
    val unreleased: Boolean = false,
    val isSearchingSources: Boolean = false,
    val cmsResult: CmsSearchResult? = null,
    val cmsError: String? = null,
    val credits: TmdbCreditsResponse? = null,
    val isLoadingCredits: Boolean = false,
    val creditsError: String? = null,
    val similarMovies: List<TmdbMovieSummary> = emptyList(),
    val similarTv: List<TmdbTvSummary> = emptyList(),
    val isLoadingSimilar: Boolean = false,
    val similarError: String? = null,
    val selectedSourceIndex: Int = 0,
    val selectedEpisodeIndex: Int = 0,
    val selectedSeasonNumber: Int = 1,
    val seasonDetail: TmdbSeasonDetail? = null,
    val isLoadingSeasonDetail: Boolean = false,
    val seasonDetailError: String? = null,
    val episodeViewMode: EpisodeViewMode = EpisodeViewMode.BY_SEASON,
    val cmsUsedWholeSeriesFallback: Boolean = false,
    val detailScrollIndex: Int = 0,
    val detailScrollOffset: Int = 0,
    val isFavorite: Boolean = false
) {
    val matches: List<CmsMatch>
        get() = cmsResult?.matches.orEmpty()

    val allSources: List<CmsSourceRef>
        get() = matches.flatMapIndexed { matchIndex, match ->
            match.playSources.mapIndexed { sourceIndex, source ->
                CmsSourceRef(
                    matchIndex = matchIndex,
                    sourceIndex = sourceIndex,
                    match = match,
                    source = source
                )
            }
        }

    val selectedSourceRef: CmsSourceRef?
        get() = allSources.getOrNull(selectedSourceIndex)

    val selectedEpisodeName: String?
        get() = selectedSourceRef?.source?.episodes?.getOrNull(selectedEpisodeIndex)?.name

    val failedSites: List<String>
        get() = cmsResult?.failedSites.orEmpty()

    val tvSeasons: List<TmdbSeasonSummary>
        get() {
            if (mediaType != MediaType.TV) return emptyList()
            val detailSeasons = tvDetail?.seasons.orEmpty()
                .filter { it.seasonNumber >= 0 && (it.seasonNumber > 0 || it.episodeCount > 0) }
            if (detailSeasons.isNotEmpty()) {
                return detailSeasons.sortedWith(
                    compareBy<TmdbSeasonSummary> { if (it.seasonNumber == 0) 1 else 0 }
                        .thenBy { it.seasonNumber }
                )
            }
            val count = tvDetail?.numberOfSeasons ?: 0
            if (count > 0) {
                return (1..count).map { number ->
                    TmdbSeasonSummary(
                        seasonNumber = number,
                        name = "第${number}季",
                        episodeCount = 0
                    )
                }
            }
            return emptyList()
        }

    val hasMultipleTvSeasons: Boolean
        get() = mediaType == MediaType.TV && (
            tvSeasons.count { it.seasonNumber > 0 } > 1 ||
                tvSeasons.any { it.seasonNumber == 0 && it.episodeCount > 0 }
            )

    private val selectedSourceIsSeasonSpecific: Boolean
        get() {
            val ref = selectedSourceRef ?: return false
            val text = listOf(ref.match.vodName, ref.match.vodSub, ref.match.vodRemarks)
                .joinToString(" ")
            val info = parseSeasonInfo(text)
            return !info.isRange && (
                (selectedSeasonNumber == 0 && info.isSpecial) ||
                    info.seasonNumber == selectedSeasonNumber
                )
        }

    val seasonResolution: SeasonResolution
        get() {
            val episodes = selectedSourceRef?.source?.episodes.orEmpty()
            if (mediaType != MediaType.TV) {
                return SeasonResolution(
                    originalIndexes = episodes.indices.toList(),
                    mode = SeasonResolutionMode.ALL,
                    message = null,
                    isReliable = true
                )
            }
            if (episodeViewMode == EpisodeViewMode.ALL) {
                return SeasonResolution(
                    originalIndexes = episodes.indices.toList(),
                    mode = SeasonResolutionMode.ALL,
                    message = null,
                    isReliable = true
                )
            }
            val ref = selectedSourceRef ?: return SeasonResolution(
                originalIndexes = emptyList(),
                mode = SeasonResolutionMode.UNRESOLVED_ALL,
                message = "暂无可展示的片源",
                isReliable = false
            )
            return resolveSeasonEpisodes(
                source = ref.source,
                seasonNumber = selectedSeasonNumber,
                tmdbSeasons = tvSeasons,
                sourceIsSeasonSpecific = selectedSourceIsSeasonSpecific
            )
        }

    val displayedEpisodes: List<IndexedEpisode>
        get() {
            val episodes = selectedSourceRef?.source?.episodes.orEmpty()
            return seasonResolution.originalIndexes.mapNotNull { index ->
                episodes.getOrNull(index)?.let { IndexedEpisode(index, it) }
            }
        }

    val directors: List<TmdbCrewMember>
        get() = credits?.crew
            ?.filter { it.job.equals("Director", ignoreCase = true) }
            ?.distinctBy { it.id }
            .orEmpty()

    val tvCreators: List<TmdbCrewMember>
        get() = tvDetail?.createdBy
            ?.distinctBy { it.id }
            .orEmpty()

    val castMembers: List<TmdbCastMember>
        get() = credits?.cast
            ?.sortedBy { it.order }
            .orEmpty()
}

data class PlaybackRequest(
    val url: String,
    val movieTitle: String,
    val siteHost: String,
    val sourceName: String,
    val episodeName: String,
    val episodeIndex: Int,
    val movieId: Int? = null,
    val mediaType: MediaType = MediaType.MOVIE,
    val sourceIndex: Int = 0,
    val seasonNumber: Int? = null
) {
    val progressKey: String
        get() = "${mediaType.name}_${movieId ?: 0}_${seasonNumber ?: 0}_$episodeIndex"
}

class PlayerSession(
    val request: PlaybackRequest,
    val playUrl: String,
    val player: ExoPlayer,
    val loadToken: Long = 0L
)

/* ------------------------------ ViewModel ------------------------------ */

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val config: AppConfig = AppConfig.get(application)
    private val tmdbApi = TmdbApi(config)
    private val cmsApi = CmsApi(config)

    private val _homeSection = MutableStateFlow(HomeSection.MOVIE)
    val homeSection: StateFlow<HomeSection> = _homeSection.asStateFlow()

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _tvState = MutableStateFlow(TvHomeUiState())
    val tvState: StateFlow<TvHomeUiState> = _tvState.asStateFlow()

    private val _favorites = MutableStateFlow<List<FavoriteItem>>(emptyList())
    val favorites: StateFlow<List<FavoriteItem>> = _favorites.asStateFlow()

    private val _history = MutableStateFlow<List<WatchHistoryItem>>(emptyList())
    val history: StateFlow<List<WatchHistoryItem>> = _history.asStateFlow()

    private val _detailState = MutableStateFlow(DetailUiState())
    val detailState: StateFlow<DetailUiState> = _detailState.asStateFlow()

    private val _playback = MutableStateFlow<PlaybackRequest?>(null)
    val playback: StateFlow<PlaybackRequest?> = _playback.asStateFlow()

    private val _playerSession = MutableStateFlow<PlayerSession?>(null)
    val playerSession: StateFlow<PlayerSession?> = _playerSession.asStateFlow()

    private val _autoNextEpisode = MutableStateFlow(config.autoNextEpisode)
    val autoNextEpisode: StateFlow<Boolean> = _autoNextEpisode.asStateFlow()

    private val _longPressSpeed2x = MutableStateFlow(config.longPressSpeed2x)
    val longPressSpeed2x: StateFlow<Boolean> = _longPressSpeed2x.asStateFlow()

    private val _rememberProgress = MutableStateFlow(config.rememberProgress)
    val rememberProgress: StateFlow<Boolean> = _rememberProgress.asStateFlow()

    private var autoPlayMediaType: MediaType? = null
    private var autoPlayMediaId: Int? = null

    private var reusablePlayer: ExoPlayer? = null
    private var loadToken: Long = 0L
    private var progressSaveJob: Job? = null

    private var homeJob: Job? = null
    private var tvJob: Job? = null
    private var movieSearchJob: Job? = null
    private var tvSearchJob: Job? = null
    private var detailJob: Job? = null
    private var cmsJob: Job? = null
    private var creditsJob: Job? = null
    private var similarJob: Job? = null
    private var seasonJob: Job? = null

    private val detailBackStack = mutableListOf<DetailUiState>()

    private val playbackDataSourceFactory by lazy {
        OkHttpDataSource.Factory(
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        ).setUserAgent(
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/122.0 Mobile Safari/537.36"
        )
    }

    val genreOptions: List<GenreOption> = listOf(
        GenreOption("全部", null),
        GenreOption("动作", 28),
        GenreOption("冒险", 12),
        GenreOption("动画", 16),
        GenreOption("喜剧", 35),
        GenreOption("犯罪", 80),
        GenreOption("纪录", 99),
        GenreOption("剧情", 18),
        GenreOption("家庭", 10751),
        GenreOption("奇幻", 14),
        GenreOption("历史", 36),
        GenreOption("恐怖", 27),
        GenreOption("音乐", 10402),
        GenreOption("悬疑", 9648),
        GenreOption("爱情", 10749),
        GenreOption("科幻", 878),
        GenreOption("惊悚", 53),
        GenreOption("战争", 10752),
        GenreOption("西部", 37)
    )

    val tvGenreOptions: List<GenreOption> = listOf(
        GenreOption("全部", null),
        GenreOption("动作冒险", 10759),
        GenreOption("动画", 16),
        GenreOption("喜剧", 35),
        GenreOption("犯罪", 80),
        GenreOption("纪录", 99),
        GenreOption("剧情", 18),
        GenreOption("家庭", 10751),
        GenreOption("儿童", 10762),
        GenreOption("悬疑", 9648),
        GenreOption("新闻", 10763),
        GenreOption("真人秀", 10764),
        GenreOption("科幻奇幻", 10765),
        GenreOption("肥皂剧", 10766),
        GenreOption("脱口秀", 10767),
        GenreOption("战争政治", 10768),
        GenreOption("西部", 37)
    )

    val yearOptions: List<Int> = (Calendar.getInstance().get(Calendar.YEAR) downTo 1950).toList()

    val regionOptions: List<RegionOption> = listOf(
        RegionOption("全部", null),
        RegionOption("中国大陆", "CN"),
        RegionOption("中国香港", "HK"),
        RegionOption("中国台湾", "TW"),
        RegionOption("美国", "US"),
        RegionOption("日本", "JP"),
        RegionOption("韩国", "KR"),
        RegionOption("英国", "GB"),
        RegionOption("法国", "FR"),
        RegionOption("德国", "DE"),
        RegionOption("印度", "IN"),
        RegionOption("泰国", "TH")
    )

    init {
        _favorites.value = config.favorites
        _history.value = config.watchHistory
        refreshHome()
    }

    override fun onCleared() {
        super.onCleared()
        seasonJob?.cancel()
        progressSaveJob?.cancel()
        progressSaveJob = null
        releaseReusablePlayer()
    }

    /* ------------------------------ 一级导航 ------------------------------ */

    fun selectHomeSection(section: HomeSection) {
        if (_homeSection.value == section) return
        _homeSection.value = section

        when (section) {
            HomeSection.HISTORY -> {
                _history.value = config.watchHistory
            }

            HomeSection.FAVORITES -> {
                _favorites.value = config.favorites
            }

            HomeSection.TV -> {
                val tv = _tvState.value
                if (!tv.isSearchMode && tv.shows.isEmpty() && !tv.isLoading && tv.error == null) {
                    loadTv(reset = true)
                }
            }

            else -> Unit
        }
    }

    /* ------------------------------ 电影首页 ------------------------------ */

    fun selectTab(tab: HomeTab) {
        if (_homeState.value.tab == tab) return
        _homeState.value = _homeState.value.copy(
            tab = tab,
            movies = emptyList(),
            page = 1,
            totalPages = 1,
            endReached = false,
            error = null
        ).withHomeScrollReset()
        loadHome(reset = true)
    }

    fun setGenre(genreId: Int?) {
        if (_homeState.value.filter.genreId == genreId) return
        _homeState.value = _homeState.value
            .copy(filter = _homeState.value.filter.copy(genreId = genreId))
            .withHomeScrollReset()
        refreshAfterFilterChange()
    }

    fun setYear(year: Int?) {
        if (_homeState.value.filter.year == year) return
        _homeState.value = _homeState.value
            .copy(filter = _homeState.value.filter.copy(year = year))
            .withHomeScrollReset()
        refreshAfterFilterChange()
    }

    fun setRegion(regionCode: String?) {
        if (_homeState.value.filter.region == regionCode) return
        _homeState.value = _homeState.value
            .copy(filter = _homeState.value.filter.copy(region = regionCode))
            .withHomeScrollReset()
        refreshAfterFilterChange()
    }

    fun resetFilter() {
        val current = _homeState.value.filter
        if (!current.hasAny()) return
        _homeState.value = _homeState.value
            .copy(filter = MovieFilter())
            .withHomeScrollReset()
        refreshAfterFilterChange()
    }

    fun refreshHome() {
        _homeState.value = _homeState.value.withHomeScrollReset()
        loadHome(reset = true)
    }

    fun loadMore() {
        loadHome(reset = false)
    }

    private fun refreshAfterFilterChange() {
        _homeState.value = _homeState.value.copy(
            movies = emptyList(),
            page = 1,
            totalPages = 1,
            endReached = false,
            error = null
        )
        loadHome(reset = true)
    }

    private fun loadHome(reset: Boolean) {
        val snapshot = _homeState.value
        if (!reset && (snapshot.isLoading || snapshot.isLoadingMore || snapshot.endReached)) return

        homeJob?.cancel()
        homeJob = viewModelScope.launch {
            val nextPage = if (reset) 1 else snapshot.page + 1
            _homeState.value = _homeState.value.copy(
                isLoading = reset,
                isLoadingMore = !reset,
                error = null
            )

            try {
                if (!tmdbApi.isConfigured) {
                    throw TmdbException(0, "未配置 TMDB API Key，请在设置中填写")
                }

                val response = fetchHomePage(snapshot.tab, snapshot.filter, nextPage)
                val pageItems = response.results
                    .asSequence()
                    .filter { it.isHomeEligible() }
                    .distinctBy { it.id }
                    .toList()

                val base = if (reset) emptyList() else _homeState.value.movies
                val merged = (base + pageItems).distinctBy { it.id }

                _homeState.value = _homeState.value.copy(
                    movies = merged,
                    page = response.page.coerceAtLeast(nextPage),
                    totalPages = response.totalPages.coerceAtLeast(1),
                    endReached = response.page >= response.totalPages || response.results.isEmpty(),
                    isLoading = false,
                    isLoadingMore = false,
                    error = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _homeState.value = _homeState.value.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    error = humanMessage(e)
                )
            }
        }
    }

    private suspend fun fetchHomePage(
        tab: HomeTab,
        filter: MovieFilter,
        page: Int
    ): TmdbPagedResponse<TmdbMovieSummary> {
        val filtersActive = filter.hasAny()
        return when (tab) {
            HomeTab.POPULAR -> {
                if (filtersActive) {
                    tmdbApi.discoverMovies(filter.toTmdbFilter("popularity.desc"), page)
                } else {
                    tmdbApi.popularMovies(page)
                }
            }

            HomeTab.NOW_PLAYING -> {
                if (filtersActive) {
                    tmdbApi.discoverMovies(filter.toTmdbFilter("primary_release_date.desc"), page)
                } else {
                    tmdbApi.nowPlayingMovies(page, region = filter.region ?: "CN")
                }
            }

            HomeTab.TOP_RATED -> {
                if (filtersActive) {
                    tmdbApi.discoverMovies(filter.toTmdbFilter("vote_average.desc", minVoteCount = 200), page)
                } else {
                    tmdbApi.topRatedMovies(page)
                }
            }
        }
    }

    /* ------------------------------ 电影搜索 ------------------------------ */

    fun updateMovieSearchQuery(query: String) {
        val current = _homeState.value
        if (current.searchQuery == query) return

        movieSearchJob?.cancel()
        val trimmed = query.trim()
        _homeState.value = current.copy(
            searchQuery = query,
            searchMovies = emptyList(),
            searchPage = 1,
            searchTotalPages = 1,
            searchEndReached = false,
            isSearching = trimmed.isNotEmpty(),
            isLoadingMoreSearch = false,
            searchError = null
        )

        if (trimmed.isEmpty()) {
            _homeState.value = _homeState.value.copy(isSearching = false)
            return
        }

        movieSearchJob = viewModelScope.launch {
            delay(300)
            performMovieSearch(reset = true)
        }
    }

    fun loadMoreMovieSearch() {
        val state = _homeState.value
        if (!state.isSearchMode || state.isSearching || state.isLoadingMoreSearch || state.searchEndReached) {
            return
        }
        movieSearchJob?.cancel()
        movieSearchJob = viewModelScope.launch {
            performMovieSearch(reset = false)
        }
    }

    fun retryMovieSearch() {
        val query = _homeState.value.searchQuery.trim()
        if (query.isEmpty()) return
        movieSearchJob?.cancel()
        _homeState.value = _homeState.value.copy(
            isSearching = true,
            isLoadingMoreSearch = false,
            searchError = null
        )
        movieSearchJob = viewModelScope.launch {
            performMovieSearch(reset = true)
        }
    }

    private suspend fun performMovieSearch(reset: Boolean) {
        val snapshot = _homeState.value
        val query = snapshot.searchQuery.trim()
        if (query.isEmpty()) return

        val nextPage = if (reset) 1 else snapshot.searchPage + 1
        _homeState.value = _homeState.value.copy(
            isSearching = reset,
            isLoadingMoreSearch = !reset,
            searchError = null
        )

        try {
            if (!tmdbApi.isConfigured) {
                throw TmdbException(0, "未配置 TMDB API Key，请在设置中填写")
            }

            val response = tmdbApi.searchMovies(query, nextPage)
            if (_homeState.value.searchQuery.trim() != query) return

            val pageItems = response.results
                .asSequence()
                .filter { it.id > 0 && !it.adult && !it.video }
                .distinctBy { it.id }
                .toList()

            val base = if (reset) emptyList() else _homeState.value.searchMovies
            val merged = (base + pageItems).distinctBy { it.id }

            _homeState.value = _homeState.value.copy(
                searchMovies = merged,
                searchPage = response.page.coerceAtLeast(nextPage),
                searchTotalPages = response.totalPages.coerceAtLeast(1),
                searchEndReached = response.page >= response.totalPages || pageItems.isEmpty(),
                isSearching = false,
                isLoadingMoreSearch = false,
                searchError = null
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (_homeState.value.searchQuery.trim() != query) return
            _homeState.value = _homeState.value.copy(
                isSearching = false,
                isLoadingMoreSearch = false,
                searchError = humanMessage(e)
            )
        }
    }

    /* ------------------------------ 电视剧首页 ------------------------------ */

    fun selectTvTab(tab: HomeTab) {
        if (_tvState.value.tab == tab) return
        _tvState.value = _tvState.value.copy(
            tab = tab,
            shows = emptyList(),
            page = 1,
            totalPages = 1,
            endReached = false,
            error = null
        )
        loadTv(reset = true)
    }

    fun setTvGenre(genreId: Int?) {
        if (_tvState.value.filter.genreId == genreId) return
        _tvState.value = _tvState.value.copy(
            filter = _tvState.value.filter.copy(genreId = genreId)
        )
        refreshTvAfterFilterChange()
    }

    fun setTvYear(year: Int?) {
        if (_tvState.value.filter.year == year) return
        _tvState.value = _tvState.value.copy(
            filter = _tvState.value.filter.copy(year = year)
        )
        refreshTvAfterFilterChange()
    }

    fun setTvRegion(regionCode: String?) {
        if (_tvState.value.filter.region == regionCode) return
        _tvState.value = _tvState.value.copy(
            filter = _tvState.value.filter.copy(region = regionCode)
        )
        refreshTvAfterFilterChange()
    }

    fun resetTvFilter() {
        val current = _tvState.value.filter
        if (!current.hasAny()) return
        _tvState.value = _tvState.value.copy(filter = MovieFilter())
        refreshTvAfterFilterChange()
    }

    fun refreshTv() {
        loadTv(reset = true)
    }

    fun loadMoreTv() {
        loadTv(reset = false)
    }

    private fun refreshTvAfterFilterChange() {
        _tvState.value = _tvState.value.copy(
            shows = emptyList(),
            page = 1,
            totalPages = 1,
            endReached = false,
            error = null
        )
        loadTv(reset = true)
    }

    private fun loadTv(reset: Boolean) {
        val snapshot = _tvState.value
        if (!reset && (snapshot.isLoading || snapshot.isLoadingMore || snapshot.endReached)) return

        tvJob?.cancel()
        tvJob = viewModelScope.launch {
            val nextPage = if (reset) 1 else snapshot.page + 1
            _tvState.value = _tvState.value.copy(
                isLoading = reset,
                isLoadingMore = !reset,
                error = null
            )

            try {
                if (!tmdbApi.isConfigured) {
                    throw TmdbException(0, "未配置 TMDB API Key，请在设置中填写")
                }

                val response = fetchTvPage(snapshot.tab, snapshot.filter, nextPage)
                val pageItems = response.results
                    .asSequence()
                    .filter { it.isHomeEligible() }
                    .distinctBy { it.id }
                    .toList()

                val base = if (reset) emptyList() else _tvState.value.shows
                val merged = (base + pageItems).distinctBy { it.id }

                _tvState.value = _tvState.value.copy(
                    shows = merged,
                    page = response.page.coerceAtLeast(nextPage),
                    totalPages = response.totalPages.coerceAtLeast(1),
                    endReached = response.page >= response.totalPages || response.results.isEmpty(),
                    isLoading = false,
                    isLoadingMore = false,
                    error = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _tvState.value = _tvState.value.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    error = humanMessage(e)
                )
            }
        }
    }

    private suspend fun fetchTvPage(
        tab: HomeTab,
        filter: MovieFilter,
        page: Int
    ): TmdbPagedResponse<TmdbTvSummary> {
        val filtersActive = filter.hasAny()
        return when (tab) {
            HomeTab.POPULAR -> {
                if (filtersActive) {
                    tmdbApi.discoverTv(filter.toTmdbFilter("popularity.desc"), page)
                } else {
                    tmdbApi.popularTv(page)
                }
            }

            HomeTab.NOW_PLAYING -> {
                if (filtersActive) {
                    tmdbApi.discoverTv(filter.toTmdbFilter("first_air_date.desc"), page)
                } else {
                    tmdbApi.onTheAirTv(page)
                }
            }

            HomeTab.TOP_RATED -> {
                if (filtersActive) {
                    tmdbApi.discoverTv(filter.toTmdbFilter("vote_average.desc", minVoteCount = 200), page)
                } else {
                    tmdbApi.topRatedTv(page)
                }
            }
        }
    }

    /* ------------------------------ 电视剧搜索 ------------------------------ */

    fun updateTvSearchQuery(query: String) {
        val current = _tvState.value
        if (current.searchQuery == query) return

        tvSearchJob?.cancel()
        val trimmed = query.trim()
        _tvState.value = current.copy(
            searchQuery = query,
            searchShows = emptyList(),
            searchPage = 1,
            searchTotalPages = 1,
            searchEndReached = false,
            isSearching = trimmed.isNotEmpty(),
            isLoadingMoreSearch = false,
            searchError = null
        )

        if (trimmed.isEmpty()) {
            _tvState.value = _tvState.value.copy(isSearching = false)
            return
        }

        tvSearchJob = viewModelScope.launch {
            delay(300)
            performTvSearch(reset = true)
        }
    }

    fun loadMoreTvSearch() {
        val state = _tvState.value
        if (!state.isSearchMode || state.isSearching || state.isLoadingMoreSearch || state.searchEndReached) {
            return
        }
        tvSearchJob?.cancel()
        tvSearchJob = viewModelScope.launch {
            performTvSearch(reset = false)
        }
    }

    fun retryTvSearch() {
        val query = _tvState.value.searchQuery.trim()
        if (query.isEmpty()) return
        tvSearchJob?.cancel()
        _tvState.value = _tvState.value.copy(
            isSearching = true,
            isLoadingMoreSearch = false,
            searchError = null
        )
        tvSearchJob = viewModelScope.launch {
            performTvSearch(reset = true)
        }
    }

    private suspend fun performTvSearch(reset: Boolean) {
        val snapshot = _tvState.value
        val query = snapshot.searchQuery.trim()
        if (query.isEmpty()) return

        val nextPage = if (reset) 1 else snapshot.searchPage + 1
        _tvState.value = _tvState.value.copy(
            isSearching = reset,
            isLoadingMoreSearch = !reset,
            searchError = null
        )

        try {
            if (!tmdbApi.isConfigured) {
                throw TmdbException(0, "未配置 TMDB API Key，请在设置中填写")
            }

            val response = tmdbApi.searchTv(query, nextPage)
            if (_tvState.value.searchQuery.trim() != query) return

            val pageItems = response.results
                .asSequence()
                .filter { it.id > 0 && !it.adult }
                .distinctBy { it.id }
                .toList()

            val base = if (reset) emptyList() else _tvState.value.searchShows
            val merged = (base + pageItems).distinctBy { it.id }

            _tvState.value = _tvState.value.copy(
                searchShows = merged,
                searchPage = response.page.coerceAtLeast(nextPage),
                searchTotalPages = response.totalPages.coerceAtLeast(1),
                searchEndReached = response.page >= response.totalPages || pageItems.isEmpty(),
                isSearching = false,
                isLoadingMoreSearch = false,
                searchError = null
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (_tvState.value.searchQuery.trim() != query) return
            _tvState.value = _tvState.value.copy(
                isSearching = false,
                isLoadingMoreSearch = false,
                searchError = humanMessage(e)
            )
        }
    }

    /* ------------------------------ 详情与聚合搜索 ------------------------------ */

    fun openMovie(movie: TmdbMovieSummary) {
        detailBackStack.clear()
        startDetail(movie.id, movie.title, movie.releaseYear)
    }

    fun openMovieById(movieId: Int, title: String, year: Int?) {
        detailBackStack.clear()
        startDetail(movieId, title, year)
    }

    fun openTv(tv: TmdbTvSummary) {
        detailBackStack.clear()
        startTvDetail(tv.id, tv.name, tv.releaseYear)
    }

    fun openTvById(tvId: Int, title: String, year: Int?) {
        detailBackStack.clear()
        startTvDetail(tvId, title, year)
    }

    fun openSimilarMovie(
        sourceMovieId: Int,
        movie: TmdbMovieSummary,
        scrollIndex: Int,
        scrollOffset: Int
    ) {
        if (movie.id <= 0 || movie.id == sourceMovieId) return
        val current = _detailState.value
        if (current.mediaType != MediaType.MOVIE || current.movieId != sourceMovieId) return
        if (current.isLoadingDetail || current.detail == null) return
        if (scrollIndex < 0 || scrollOffset < 0) return

        saveDetailScrollPosition(sourceMovieId, scrollIndex, scrollOffset)
        val savedState = _detailState.value
        if (savedState.mediaType != MediaType.MOVIE || savedState.movieId != sourceMovieId) return

        detailBackStack.add(savedState)
        startDetail(
            movieId = movie.id,
            fallbackTitle = movie.title,
            fallbackYear = movie.releaseYear,
            clearPlayback = false
        )
    }

    fun openSimilarTv(
        sourceTvId: Int,
        tv: TmdbTvSummary,
        scrollIndex: Int,
        scrollOffset: Int
    ) {
        if (tv.id <= 0 || tv.id == sourceTvId) return
        val current = _detailState.value
        if (current.mediaType != MediaType.TV || current.movieId != sourceTvId) return
        if (current.isLoadingDetail || current.tvDetail == null) return
        if (scrollIndex < 0 || scrollOffset < 0) return

        saveDetailScrollPosition(sourceTvId, scrollIndex, scrollOffset)
        val savedState = _detailState.value
        if (savedState.mediaType != MediaType.TV || savedState.movieId != sourceTvId) return

        detailBackStack.add(savedState)
        startTvDetail(
            tvId = tv.id,
            fallbackTitle = tv.name,
            fallbackYear = tv.releaseYear,
            clearPlayback = false
        )
    }

    fun backToPreviousDetail(): Boolean {
        if (detailBackStack.isEmpty()) return false
        val previous = detailBackStack.removeAt(detailBackStack.lastIndex)

        detailJob?.cancel()
        cmsJob?.cancel()
        creditsJob?.cancel()
        similarJob?.cancel()
        seasonJob?.cancel()

        _detailState.value = previous.copy(
            isFavorite = previous.movieId?.let {
                config.isFavorite(previous.mediaType, it)
            } ?: false
        )

        val movieId = previous.movieId
        if (movieId != null) {
            if (previous.isLoadingCredits && previous.mediaType == MediaType.MOVIE) {
                loadCredits(movieId)
            }
            if (previous.isLoadingSimilar && previous.mediaType == MediaType.MOVIE) {
                loadSimilar(movieId)
            }
            if (previous.isLoadingSeasonDetail && previous.mediaType == MediaType.TV) {
                loadTvSeasonDetail(movieId, previous.selectedSeasonNumber)
            }
            if (previous.isSearchingSources) {
                val originalTitle = if (previous.mediaType == MediaType.TV) {
                    previous.tvDetail?.originalName
                } else {
                    previous.detail?.originalTitle
                }
                searchSources(
                    movieId,
                    previous.movieTitle,
                    originalTitle,
                    previous.movieYear,
                    previous.mediaType
                )
            }
        }
        return true
    }

    fun retryDetail() {
        val state = _detailState.value
        val movieId = state.movieId ?: return
        if (state.mediaType == MediaType.TV) {
            startTvDetail(movieId, state.movieTitle, state.movieYear)
        } else {
            startDetail(movieId, state.movieTitle, state.movieYear)
        }
    }

    private fun startDetail(
        movieId: Int,
        fallbackTitle: String,
        fallbackYear: Int?,
        clearPlayback: Boolean = true
    ) {
        if (movieId <= 0) return
        detailJob?.cancel()
        cmsJob?.cancel()
        creditsJob?.cancel()
        similarJob?.cancel()
        seasonJob?.cancel()

        if (clearPlayback) {
            clearPlayback()
        }

        _detailState.value = DetailUiState(
            mediaType = MediaType.MOVIE,
            movieId = movieId,
            movieTitle = fallbackTitle,
            movieYear = fallbackYear,
            isLoadingDetail = true,
            isFavorite = config.isFavorite(MediaType.MOVIE, movieId)
        )

        detailJob = viewModelScope.launch {
            try {
                if (!tmdbApi.isConfigured) {
                    throw TmdbException(0, "未配置 TMDB API Key，请在设置中填写")
                }

                val detail = tmdbApi.movieDetail(movieId)
                if (_detailState.value.mediaType != MediaType.MOVIE ||
                    _detailState.value.movieId != movieId
                ) return@launch

                val title = detail.title.ifBlank { fallbackTitle }.trim()
                val year = detail.releaseYear ?: fallbackYear

                _detailState.value = _detailState.value.copy(
                    detail = detail,
                    movieTitle = title,
                    movieYear = year,
                    isLoadingDetail = false,
                    detailError = null,
                    isFavorite = config.isFavorite(MediaType.MOVIE, movieId)
                )

                if (!detail.isReleasedNow()) {
                    _detailState.value = _detailState.value.copy(
                        unreleased = true,
                        isSearchingSources = false
                    )
                    return@launch
                }

                loadCredits(movieId)
                loadSimilar(movieId)

                if (title.isBlank()) {
                    _detailState.value = _detailState.value.copy(
                        cmsError = "影片标题为空，无法搜索采集站"
                    )
                    return@launch
                }

                searchSources(movieId, title, detail.originalTitle, year, MediaType.MOVIE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_detailState.value.mediaType != MediaType.MOVIE ||
                    _detailState.value.movieId != movieId
                ) return@launch
                _detailState.value = _detailState.value.copy(
                    isLoadingDetail = false,
                    detailError = humanMessage(e)
                )
            }
        }
    }

    private fun startTvDetail(
        tvId: Int,
        fallbackTitle: String,
        fallbackYear: Int?,
        clearPlayback: Boolean = true
    ) {
        if (tvId <= 0) return
        detailJob?.cancel()
        cmsJob?.cancel()
        creditsJob?.cancel()
        similarJob?.cancel()
        seasonJob?.cancel()

        if (clearPlayback) {
            clearPlayback()
        }

        _detailState.value = DetailUiState(
            mediaType = MediaType.TV,
            movieId = tvId,
            movieTitle = fallbackTitle,
            movieYear = fallbackYear,
            isLoadingDetail = true,
            isFavorite = config.isFavorite(MediaType.TV, tvId)
        )

        detailJob = viewModelScope.launch {
            try {
                if (!tmdbApi.isConfigured) {
                    throw TmdbException(0, "未配置 TMDB API Key，请在设置中填写")
                }

                val detail = tmdbApi.tvDetail(tvId)
                if (_detailState.value.mediaType != MediaType.TV ||
                    _detailState.value.movieId != tvId
                ) return@launch

                val title = detail.name.ifBlank { fallbackTitle }.trim()
                val year = detail.releaseYear ?: fallbackYear
                val defaultSeason = defaultTvSeasonNumber(detail)
                val recommendations = detail.recommendations?.results
                    .orEmpty()
                    .asSequence()
                    .filter {
                        it.id > 0 &&
                            it.id != tvId &&
                            it.isReleased &&
                            !it.adult
                    }
                    .distinctBy { it.id }
                    .take(20)
                    .toList()

                _detailState.value = _detailState.value.copy(
                    tvDetail = detail,
                    movieTitle = title,
                    movieYear = year,
                    isLoadingDetail = false,
                    detailError = null,
                    credits = detail.credits ?: TmdbCreditsResponse(id = tvId),
                    isLoadingCredits = false,
                    creditsError = null,
                    similarTv = recommendations,
                    isLoadingSimilar = false,
                    similarError = null,
                    selectedSeasonNumber = defaultSeason,
                    seasonDetail = null,
                    isLoadingSeasonDetail = false,
                    seasonDetailError = null,
                    episodeViewMode = EpisodeViewMode.BY_SEASON,
                    cmsUsedWholeSeriesFallback = false,
                    isFavorite = config.isFavorite(MediaType.TV, tvId)
                )

                if (!detail.isReleasedNow()) {
                    _detailState.value = _detailState.value.copy(
                        unreleased = true,
                        isSearchingSources = false
                    )
                    return@launch
                }

                if (title.isBlank()) {
                    _detailState.value = _detailState.value.copy(
                        cmsError = "剧集名称为空，无法搜索采集站"
                    )
                    return@launch
                }

                loadTvSeasonDetail(tvId, defaultSeason)
                searchSources(tvId, title, detail.originalName, year, MediaType.TV)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_detailState.value.mediaType != MediaType.TV ||
                    _detailState.value.movieId != tvId
                ) return@launch
                _detailState.value = _detailState.value.copy(
                    isLoadingDetail = false,
                    detailError = humanMessage(e)
                )
            }
        }
    }

    private fun defaultTvSeasonNumber(detail: TmdbTvDetail): Int {
        val seasons = detail.seasons.filter {
            it.seasonNumber >= 0 && (it.seasonNumber > 0 || it.episodeCount > 0)
        }
        return seasons.firstOrNull { it.seasonNumber == 1 }?.seasonNumber
            ?: seasons.filter { it.seasonNumber > 0 }.minOfOrNull { it.seasonNumber }
            ?: seasons.firstOrNull()?.seasonNumber
            ?: 1
    }

    fun selectTvSeason(seasonNumber: Int) {
        val state = _detailState.value
        if (state.mediaType != MediaType.TV) return
        val tvId = state.movieId ?: return
        if (state.selectedSeasonNumber == seasonNumber) return

        cmsJob?.cancel()
        seasonJob?.cancel()

        _detailState.value = state.copy(
            selectedSeasonNumber = seasonNumber,
            seasonDetail = null,
            isLoadingSeasonDetail = true,
            seasonDetailError = null,
            episodeViewMode = EpisodeViewMode.BY_SEASON,
            selectedSourceIndex = 0,
            selectedEpisodeIndex = 0,
            cmsResult = null,
            cmsError = null,
            isSearchingSources = true,
            cmsUsedWholeSeriesFallback = false
        )

        loadTvSeasonDetail(tvId, seasonNumber)
        searchSources(
            tvId,
            state.movieTitle,
            state.tvDetail?.originalName,
            state.movieYear,
            MediaType.TV
        )
    }

    private fun loadTvSeasonDetail(tvId: Int, seasonNumber: Int) {
        seasonJob?.cancel()
        _detailState.value = _detailState.value.copy(
            seasonDetail = null,
            isLoadingSeasonDetail = true,
            seasonDetailError = null
        )

        seasonJob = viewModelScope.launch {
            try {
                val detail = tmdbApi.tvSeasonDetail(tvId, seasonNumber)
                val current = _detailState.value
                if (current.mediaType != MediaType.TV ||
                    current.movieId != tvId ||
                    current.selectedSeasonNumber != seasonNumber
                ) return@launch

                _detailState.value = current.copy(
                    seasonDetail = detail,
                    isLoadingSeasonDetail = false,
                    seasonDetailError = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val current = _detailState.value
                if (current.mediaType != MediaType.TV ||
                    current.movieId != tvId ||
                    current.selectedSeasonNumber != seasonNumber
                ) return@launch
                _detailState.value = current.copy(
                    isLoadingSeasonDetail = false,
                    seasonDetailError = humanMessage(e)
                )
            }
        }
    }

    fun selectEpisodeViewMode(mode: EpisodeViewMode) {
        val state = _detailState.value
        if (state.mediaType != MediaType.TV) return
        if (state.episodeViewMode == mode) return

        val updated = state.copy(episodeViewMode = mode)
        val displayed = updated.displayedEpisodes
        val currentOriginalIndex = updated.selectedEpisodeIndex
        val targetIndex = if (displayed.any { it.originalIndex == currentOriginalIndex }) {
            currentOriginalIndex
        } else {
            displayed.firstOrNull()?.originalIndex ?: 0
        }
        _detailState.value = updated.copy(selectedEpisodeIndex = targetIndex)
    }

    /* ------------------------------ 收藏 ------------------------------ */

    fun toggleCurrentFavorite() {
        val state = _detailState.value
        val movieId = state.movieId ?: return
        if (movieId <= 0) return
        val isTv = state.mediaType == MediaType.TV
        val title = (if (isTv) state.tvDetail?.name else state.detail?.title)
            ?: state.movieTitle
        val posterPath = if (isTv) state.tvDetail?.posterPath else state.detail?.posterPath
        val year = if (isTv) {
            state.tvDetail?.releaseYear ?: state.movieYear
        } else {
            state.detail?.releaseYear ?: state.movieYear
        }
        val voteAverage = if (isTv) {
            state.tvDetail?.voteAverage ?: 0.0
        } else {
            state.detail?.voteAverage ?: 0.0
        }

        val item = FavoriteItem(
            mediaType = state.mediaType,
            id = movieId,
            title = title.trim().ifBlank { "未命名影片" },
            posterPath = posterPath,
            year = year,
            voteAverage = voteAverage,
            favoritedAt = System.currentTimeMillis()
        )
        val nowFavorite = config.toggleFavorite(item)
        _favorites.value = config.favorites
        _detailState.value = state.copy(isFavorite = nowFavorite)
    }

    fun removeFavorite(item: FavoriteItem) {
        config.removeFavorite(item.mediaType, item.id)
        _favorites.value = config.favorites
    }

    /* ------------------------------ 演职员与相似电影 ------------------------------ */

    private fun loadCredits(movieId: Int) {
        if (movieId <= 0) return
        creditsJob?.cancel()
        _detailState.value = _detailState.value.copy(
            credits = null,
            isLoadingCredits = true,
            creditsError = null
        )

        creditsJob =
