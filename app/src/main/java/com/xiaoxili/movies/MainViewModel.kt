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
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/* ---------------------------- 首页电视剧过滤 ---------------------------- */

private val EXCLUDED_TV_GENRES = setOf(
    10762, // 儿童
    10763, // 新闻
    10764, // 真人秀
    10767  // 脱口秀
)

private const val MAX_EMPTY_TV_PAGE_ATTEMPTS = 3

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
    val tvScrollIndex: Int = 0,
    val tvScrollOffset: Int = 0,
    val tvScrollResetVersion: Int = 0,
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

    private val _switchHint = MutableStateFlow<String?>(null)
    val switchHint: StateFlow<String?> = _switchHint.asStateFlow()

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
    private var switchJob: Job? = null
    private var switchHintJob: Job? = null
    private var switchToken: Long = 0L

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

    private val probeClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(false)
            .build()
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
        GenreOption("悬疑", 9648),
        GenreOption("科幻奇幻", 10765),
        GenreOption("肥皂剧", 10766),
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
        switchJob?.cancel()
        switchHintJob?.cancel()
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
        ).withTvScrollReset()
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
        _tvState.value = _tvState.value.withTvScrollReset()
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
        ).withTvScrollReset()
        loadTv(reset = true)
    }

    private fun loadTv(reset: Boolean) {
        val snapshot = _tvState.value
        if (!reset && (snapshot.isLoading || snapshot.isLoadingMore || snapshot.endReached)) return

        tvJob?.cancel()
        tvJob = viewModelScope.launch {
            val startPage = if (reset) 1 else snapshot.page + 1
            _tvState.value = _tvState.value.copy(
                isLoading = reset,
                isLoadingMore = !reset,
                error = null
            )

            try {
                if (!tmdbApi.isConfigured) {
                    throw TmdbException(0, "未配置 TMDB API Key，请在设置中填写")
                }

                var currentPage = startPage
                var emptyAttempts = 0
                var collected = emptyList<TmdbTvSummary>()
                var lastResponse: TmdbPagedResponse<TmdbTvSummary>? = null

                while (emptyAttempts < MAX_EMPTY_TV_PAGE_ATTEMPTS) {
                    val response = fetchTvPage(snapshot.tab, snapshot.filter, currentPage)
                    lastResponse = response
                    val pageItems = response.results
                        .asSequence()
                        .filter { it.isHomeEligible() }
                        .distinctBy { it.id }
                        .toList()

                    if (pageItems.isNotEmpty() ||
                        response.results.isEmpty() ||
                        response.page >= response.totalPages
                    ) {
                        collected = pageItems
                        break
                    }

                    emptyAttempts += 1
                    currentPage += 1
                }

                val base = if (reset) emptyList() else _tvState.value.shows
                val merged = (base + collected).distinctBy { it.id }
                val finalPage = lastResponse?.page?.coerceAtLeast(startPage) ?: startPage
                val finalTotal = lastResponse?.totalPages?.coerceAtLeast(1) ?: 1
                val endReached = lastResponse == null ||
                    lastResponse.results.isEmpty() ||
                    finalPage >= finalTotal

                _tvState.value = _tvState.value.copy(
                    shows = merged,
                    page = finalPage,
                    totalPages = finalTotal,
                    endReached = endReached,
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

        creditsJob = viewModelScope.launch {
            try {
                val result = tmdbApi.movieCredits(movieId)
                if (_detailState.value.mediaType != MediaType.MOVIE ||
                    _detailState.value.movieId != movieId
                ) return@launch
                _detailState.value = _detailState.value.copy(
                    credits = result,
                    isLoadingCredits = false,
                    creditsError = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_detailState.value.mediaType != MediaType.MOVIE ||
                    _detailState.value.movieId != movieId
                ) return@launch
                _detailState.value = _detailState.value.copy(
                    isLoadingCredits = false,
                    creditsError = humanMessage(e)
                )
            }
        }
    }

    private fun loadSimilar(movieId: Int) {
        if (movieId <= 0) return
        similarJob?.cancel()
        _detailState.value = _detailState.value.copy(
            similarMovies = emptyList(),
            isLoadingSimilar = true,
            similarError = null
        )

        similarJob = viewModelScope.launch {
            try {
                val response = tmdbApi.similarMovies(movieId, page = 1)
                if (_detailState.value.mediaType != MediaType.MOVIE ||
                    _detailState.value.movieId != movieId
                ) return@launch

                val filtered = response.results
                    .asSequence()
                    .filter {
                        it.id > 0 &&
                            it.id != movieId &&
                            it.isReleased &&
                            !it.adult &&
                            !it.video
                    }
                    .distinctBy { it.id }
                    .take(20)
                    .toList()

                _detailState.value = _detailState.value.copy(
                    similarMovies = filtered,
                    isLoadingSimilar = false,
                    similarError = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_detailState.value.mediaType != MediaType.MOVIE ||
                    _detailState.value.movieId != movieId
                ) return@launch
                _detailState.value = _detailState.value.copy(
                    isLoadingSimilar = false,
                    similarError = humanMessage(e)
                )
            }
        }
    }

    fun retryCredits() {
        val state = _detailState.value
        if (state.mediaType == MediaType.TV) return
        val movieId = state.movieId ?: return
        if (state.unreleased || state.detail == null) return
        loadCredits(movieId)
    }

    fun retrySimilar() {
        val state = _detailState.value
        if (state.mediaType == MediaType.TV) return
        val movieId = state.movieId ?: return
        if (state.unreleased || state.detail == null) return
        loadSimilar(movieId)
    }

    fun retryCmsSearch() {
        val state = _detailState.value
        val movieId = state.movieId ?: return
        if (state.movieTitle.isBlank() || state.unreleased) return
        val originalTitle = if (state.mediaType == MediaType.TV) {
            state.tvDetail?.originalName
        } else {
            state.detail?.originalTitle
        }
        searchSources(
            movieId,
            state.movieTitle,
            originalTitle,
            state.movieYear,
            state.mediaType
        )
    }

    private fun searchSources(
        movieId: Int,
        title: String,
        originalTitle: String?,
        year: Int?,
        mediaType: MediaType = MediaType.MOVIE
    ) {
        val current = _detailState.value
        if (current.mediaType != mediaType || current.movieId != movieId) return

        val requestedSeason = current.selectedSeasonNumber

        cmsJob?.cancel()
        _detailState.value = _detailState.value.copy(
            isSearchingSources = true,
            cmsError = null,
            cmsResult = null,
            selectedSourceIndex = 0,
            selectedEpisodeIndex = 0,
            cmsUsedWholeSeriesFallback = false
        )

        cmsJob = viewModelScope.launch {
            try {
                val result = if (mediaType == MediaType.TV) {
                    cmsApi.searchTv(
                        title = title,
                        originalTitle = originalTitle,
                        year = year,
                        seasonNumber = requestedSeason
                    )
                } else {
                    var movieResult = cmsApi.search(title, year)
                    if (movieResult.isEmpty &&
                        !originalTitle.isNullOrBlank() &&
                        originalTitle.trim() != title.trim()
                    ) {
                        val altResult = cmsApi.search(originalTitle.trim(), year)
                        if (!altResult.isEmpty) {
                            movieResult = altResult
                        }
                    }
                    movieResult
                }

                val latest = _detailState.value
                if (latest.mediaType != mediaType || latest.movieId != movieId) return@launch
                if (mediaType == MediaType.TV && latest.selectedSeasonNumber != requestedSeason) {
                    return@launch
                }

                val base = latest.copy(
                    isSearchingSources = false,
                    cmsResult = result,
                    selectedSourceIndex = 0,
                    selectedEpisodeIndex = 0,
                    cmsError = null,
                    cmsUsedWholeSeriesFallback = result.usedWholeSeriesFallback
                )
                val firstOriginalIndex = base.displayedEpisodes.firstOrNull()?.originalIndex ?: 0
                _detailState.value = base.copy(selectedEpisodeIndex = firstOriginalIndex)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val latest = _detailState.value
                if (latest.mediaType != mediaType || latest.movieId != movieId) return@launch
                if (mediaType == MediaType.TV && latest.selectedSeasonNumber != requestedSeason) {
                    return@launch
                }
                _detailState.value = latest.copy(
                    isSearchingSources = false,
                    cmsError = humanMessage(e)
                )
            }
        }
    }

    /* ------------------------------ 线路与剧集 ------------------------------ */

    fun selectSource(index: Int) {
        val state = _detailState.value
        val sources = state.allSources
        if (sources.isEmpty()) return
        val safeIndex = index.coerceIn(0, sources.lastIndex)
        val updated = state.copy(selectedSourceIndex = safeIndex)
        val targetEpisodeIndex = if (updated.mediaType == MediaType.TV) {
            updated.displayedEpisodes.firstOrNull()?.originalIndex ?: 0
        } else {
            0
        }
        _detailState.value = updated.copy(selectedEpisodeIndex = targetEpisodeIndex)
    }

    fun selectEpisode(index: Int) {
        val state = _detailState.value
        val episodes = state.selectedSourceRef?.source?.episodes.orEmpty()
        if (episodes.isEmpty()) return
        val safeIndex = index.coerceIn(0, episodes.lastIndex)
        _detailState.value = state.copy(selectedEpisodeIndex = safeIndex)
    }

    fun playSelectedEpisode() {
        val state = _detailState.value
        val ref = state.selectedSourceRef ?: return
        val episodes = ref.source.episodes
        val index = state.selectedEpisodeIndex.coerceIn(0, episodes.lastIndex.coerceAtLeast(0))
        val episode = episodes.getOrNull(index) ?: episodes.firstOrNull() ?: return

        val request = PlaybackRequest(
            url = episode.url,
            movieTitle = state.movieTitle,
            siteHost = ref.match.siteHost,
            sourceName = ref.source.name,
            episodeName = episode.name,
            episodeIndex = index,
            movieId = state.movieId,
            mediaType = state.mediaType,
            sourceIndex = state.selectedSourceIndex,
            seasonNumber = if (state.mediaType == MediaType.TV) state.selectedSeasonNumber else null
        )
        startPlayback(request)
    }

    fun playEpisode(sourceIndex: Int, episodeIndex: Int) {
        selectSource(sourceIndex)
        selectEpisode(episodeIndex)
        playSelectedEpisode()
    }

    /**
     * 换线路：先提示「正在更换」，对目标线路当前集做 Range 可达性探测；
     * 探测成功才切到新线路播放，失败则保留当前播放不受影响。
     */
    fun requestSwitchSource(index: Int) {
        val state = _detailState.value
        val sources = state.allSources
        if (sources.isEmpty()) return
        val safeIndex = index.coerceIn(0, sources.lastIndex)
        val label = "线路 ${safeIndex + 1}"
        if (safeIndex == state.selectedSourceIndex) {
            showSwitchHint("当前已是$label", 1500L)
            return
        }
        val targetSource = sources[safeIndex].source
        if (targetSource.episodes.isEmpty()) {
            showSwitchHint("$label 暂无剧集", 1800L)
            return
        }

        val displayed = state.displayedEpisodes
        val pos = displayed.indexOfFirst { it.originalIndex == state.selectedEpisodeIndex }
            .takeIf { it >= 0 } ?: 0
        val probeEpisode = targetSource.episodes
            .getOrNull(pos.coerceIn(0, targetSource.episodes.lastIndex))
            ?: targetSource.episodes.firstOrNull()
        if (probeEpisode == null) {
            showSwitchHint("$label 暂无剧集", 1800L)
            return
        }
        val probeUrl = extractEpisodeUrl(probeEpisode.url)
        if (probeUrl.isBlank() || !probeUrl.startsWith("http", ignoreCase = true)) {
            showSwitchHint("$label 地址无效", 1800L)
            return
        }

        switchJob?.cancel()
        val token = ++switchToken
        val mediaType = state.mediaType
        val movieId = state.movieId
        switchJob = viewModelScope.launch {
            showSwitchHint("正在更换 $label…", 10_000L)
            val reachable = probePlayUrl(probeUrl)
            if (token != switchToken) return@launch
            val latest = _detailState.value
            if (latest.mediaType != mediaType || latest.movieId != movieId) return@launch

            if (reachable) {
                selectSource(safeIndex)
                val newDisplayed = _detailState.value.displayedEpisodes
                val desiredOriginal = newDisplayed.getOrNull(pos)?.originalIndex
                    ?: newDisplayed.firstOrNull()?.originalIndex
                if (desiredOriginal != null) {
                    selectEpisode(desiredOriginal)
                }
                playSelectedEpisode()
                showSwitchHint("已切换至 $label", 1500L)
            } else {
                showSwitchHint("$label 暂不可用，继续当前播放", 2200L)
            }
        }
    }

    private fun showSwitchHint(message: String, autoClearMs: Long = 2000L) {
        switchHintJob?.cancel()
        _switchHint.value = message
        if (autoClearMs > 0L) {
            val expected = message
            switchHintJob = viewModelScope.launch {
                delay(autoClearMs)
                if (_switchHint.value == expected) {
                    _switchHint.value = null
                }
            }
        }
    }

    private suspend fun probePlayUrl(url: String): Boolean =
        suspendCancellableCoroutine { continuation ->
            val request = runCatching {
                Request.Builder()
                    .url(url)
                    .header("Range", "bytes=0-1")
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 " +
                            "(KHTML, like Gecko) Chrome/122.0 Mobile Safari/537.36"
                    )
                    .get()
                    .build()
            }.getOrNull()

            if (request == null) {
                if (continuation.isActive) continuation.resume(false)
                return@suspendCancellableCoroutine
            }

            val call = probeClient.newCall(request)
            continuation.invokeOnCancellation { runCatching { call.cancel() } }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) continuation.resume(false)
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { resp ->
                        if (continuation.isActive) {
                            continuation.resume(resp.isSuccessful || resp.code == 206)
                        }
                    }
                }
            })
        }

    fun requestAutoPlayForCurrentMovie() {
        recordCurrentDetailHistory()
        val state = _detailState.value
        autoPlayMediaType = state.mediaType
        autoPlayMediaId = state.movieId
    }

    fun consumeAutoPlayFor(mediaType: MediaType, movieId: Int): Boolean {
        if (autoPlayMediaType != mediaType || autoPlayMediaId != movieId) return false
        autoPlayMediaType = null
        autoPlayMediaId = null
        return true
    }

    fun pausePlaybackForNavigation() {
        _playerSession.value?.player?.pause()
    }

    fun retryPlayback() {
        val session = _playerSession.value ?: return
        val url = session.playUrl
        if (url.isBlank() || !url.startsWith("http", ignoreCase = true)) return
        runCatching {
            session.player.setMediaItem(buildMediaItem(url))
            if (config.rememberProgress) {
                val saved = config.getPlaybackProgress(session.request.progressKey)
                if (saved != null && saved > 5_000L) {
                    session.player.seekTo(saved)
                }
            }
            session.player.prepare()
            session.player.playWhenReady = true
        }
    }

    fun playNextSource() {
        val state = _detailState.value
        val sources = state.allSources
        if (sources.size <= 1) return
        val nextIndex = (state.selectedSourceIndex + 1) % sources.size
        val nextEpisodes = sources[nextIndex].source.episodes
        if (nextEpisodes.isEmpty()) return
        val targetEpisode = state.selectedEpisodeIndex.coerceIn(0, nextEpisodes.lastIndex)
        playEpisode(nextIndex, targetEpisode)
    }

    val playbackSpeed: Float
        get() = config.playbackSpeed

    fun setPlaybackSpeed(speed: Float) {
        val safe = speed.coerceIn(0.5f, 3f)
        config.playbackSpeed = safe
        reusablePlayer?.setPlaybackSpeed(safe)
    }

    fun setAutoNextEpisode(enabled: Boolean) {
        config.autoNextEpisode = enabled
        _autoNextEpisode.value = enabled
    }

    fun setLongPressSpeed2x(enabled: Boolean) {
        config.longPressSpeed2x = enabled
        _longPressSpeed2x.value = enabled
    }

    fun setRememberProgress(enabled: Boolean) {
        config.rememberProgress = enabled
        _rememberProgress.value = enabled
    }

    fun clearPlayback() {
        switchJob?.cancel()
        switchJob = null
        switchHintJob?.cancel()
        switchHintJob = null
        switchToken += 1L
        _switchHint.value = null
        releaseReusablePlayer()
        _playback.value = null
        autoPlayMediaType = null
        autoPlayMediaId = null
    }

    private fun startPlayback(request: PlaybackRequest) {
        recordCurrentDetailHistory()
        autoPlayMediaType = null
        autoPlayMediaId = null

        val url = extractEpisodeUrl(request.url)
        val validUrl = url.isNotBlank() && url.startsWith("http", ignoreCase = true)

        val player = ensureReusablePlayer()
        ensureProgressSaveJob()

        val current = _playerSession.value
        val sameUrl = current != null && current.playUrl == url && current.player === player
        runCatching {
            if (sameUrl) {
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0L)
                }
                if (validUrl) {
                    player.prepare()
                    player.playWhenReady = true
                }
            } else {
                player.stop()
                player.clearMediaItems()
                if (validUrl) {
                    player.setMediaItem(buildMediaItem(url))
                    if (config.rememberProgress) {
                        val saved = config.getPlaybackProgress(request.progressKey)
                        if (saved != null && saved > 5_000L) {
                            player.seekTo(saved)
                        }
                    }
                    player.prepare()
                    player.playWhenReady = true
                }
            }
        }

        loadToken += 1L
        _playerSession.value = PlayerSession(
            request = request,
            playUrl = url,
            player = player,
            loadToken = loadToken
        )
        _playback.value = request
    }

    private fun ensureReusablePlayer(): ExoPlayer {
        reusablePlayer?.let { return it }
        val player = ExoPlayer.Builder(getApplication())
            .setMediaSourceFactory(DefaultMediaSourceFactory(playbackDataSourceFactory))
            .build()
            .apply { setHandleAudioBecomingNoisy(true) }

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    handleEpisodeEnded()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) {
                    saveCurrentProgress()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                saveCurrentProgress()
            }
        })

        reusablePlayer = player
        return player
    }

    private fun ensureProgressSaveJob() {
        if (progressSaveJob?.isActive == true) return
        progressSaveJob = viewModelScope.launch {
            while (true) {
                delay(10_000L)
                saveCurrentProgress()
            }
        }
    }

    fun saveCurrentProgress() {
        if (!config.rememberProgress) return
        val session = _playerSession.value ?: return
        val player = session.player
        val pos = runCatching { player.currentPosition }.getOrDefault(0L).coerceAtLeast(0L)
        val dur = runCatching { player.duration }.getOrDefault(0L)
        val key = session.request.progressKey
        if (key.isBlank() || pos <= 0L) return
        if (dur > 0L && pos >= dur - 10_000L) {
            config.clearPlaybackProgress(key)
        } else {
            config.savePlaybackProgress(key, pos)
        }
    }

    private fun handleEpisodeEnded() {
        val session = _playerSession.value ?: return
        val request = session.request
        config.clearPlaybackProgress(request.progressKey)
        if (!config.autoNextEpisode) return
        if (request.mediaType != MediaType.TV) return
        val state = _detailState.value
        if (state.mediaType != MediaType.TV || state.movieId != request.movieId) return
        val displayed = state.displayedEpisodes
        val currentPos = displayed.indexOfFirst { it.originalIndex == request.episodeIndex }
        if (currentPos < 0) return
        val next = displayed.getOrNull(currentPos + 1) ?: return
        val sourceIndex = request.sourceIndex
        val nextOriginalIndex = next.originalIndex
        viewModelScope.launch {
            delay(150L)
            playEpisode(sourceIndex, nextOriginalIndex)
        }
    }

    private fun releasePlayerSession() {
        val session = _playerSession.value ?: return
        _playerSession.value = null
        runCatching { session.player.stop() }
        runCatching { session.player.clearMediaItems() }
    }

    private fun releaseReusablePlayer() {
        saveCurrentProgress()
        releasePlayerSession()
        val p = reusablePlayer
        reusablePlayer = null
        if (p != null) runCatching { p.release() }
        progressSaveJob?.cancel()
        progressSaveJob = null
    }

    /* ------------------------------ 观看历史 ------------------------------ */

    fun removeHistory(item: WatchHistoryItem) {
        config.removeWatchHistory(item.mediaType, item.movieId)
        _history.value = config.watchHistory
    }

    fun clearHistory() {
        config.clearWatchHistory()
        _history.value = emptyList()
    }

    private fun recordCurrentDetailHistory() {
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

        val item = WatchHistoryItem(
            mediaType = state.mediaType,
            movieId = movieId,
            title = title.trim().ifBlank { "未命名影片" },
            posterPath = posterPath,
            year = year,
            voteAverage = voteAverage,
            watchedAt = System.currentTimeMillis()
        )
        recordHistory(item)
    }

    private fun recordHistory(item: WatchHistoryItem) {
        config.addWatchHistory(item)
        _history.value = config.watchHistory
    }

    /* ------------------------------ 页面滚动位置 ------------------------------ */

    fun saveHomeScrollPosition(
        tab: HomeTab,
        filter: MovieFilter,
        resetVersion: Int,
        index: Int,
        offset: Int
    ) {
        if (index < 0 || offset < 0) return
        val current = _homeState.value
        if (current.tab != tab || current.filter != filter) return
        if (current.homeScrollResetVersion != resetVersion) return
        if (current.homeScrollIndex == index && current.homeScrollOffset == offset) return
        _homeState.value = current.copy(
            homeScrollIndex = index,
            homeScrollOffset = offset
        )
    }

    fun saveTvScrollPosition(
        tab: HomeTab,
        filter: MovieFilter,
        resetVersion: Int,
        index: Int,
        offset: Int
    ) {
        if (index < 0 || offset < 0) return
        val current = _tvState.value
        if (current.tab != tab || current.filter != filter) return
        if (current.tvScrollResetVersion != resetVersion) return
        if (current.tvScrollIndex == index && current.tvScrollOffset == offset) return
        _tvState.value = current.copy(
            tvScrollIndex = index,
            tvScrollOffset = offset
        )
    }

    fun saveDetailScrollPosition(
        movieId: Int,
        index: Int,
        offset: Int
    ) {
        if (index < 0 || offset < 0) return
        val current = _detailState.value
        if (current.movieId != movieId) return
        if (current.detailScrollIndex == index && current.detailScrollOffset == offset) return
        _detailState.value = current.copy(
            detailScrollIndex = index,
            detailScrollOffset = offset
        )
    }

    private fun HomeUiState.withHomeScrollReset(): HomeUiState = copy(
        homeScrollIndex = 0,
        homeScrollOffset = 0,
        homeScrollResetVersion = homeScrollResetVersion + 1
    )

    private fun TvHomeUiState.withTvScrollReset(): TvHomeUiState = copy(
        tvScrollIndex = 0,
        tvScrollOffset = 0,
        tvScrollResetVersion = tvScrollResetVersion + 1
    )

    /* ------------------------------ 工具 ------------------------------ */

    private fun MovieFilter.hasAny(): Boolean =
        genreId != null || year != null || region != null

    private fun MovieFilter.toTmdbFilter(sortBy: String, minVoteCount: Int = 20): TmdbFilter =
        TmdbFilter(
            genreId = genreId,
            year = year,
            region = region,
            sortBy = sortBy,
            minVoteCount = minVoteCount
        )

    private fun TmdbMovieSummary.isHomeEligible(): Boolean =
        id > 0 &&
            isReleased &&
            !adult &&
            !video &&
            voteCount >= 10 &&
            voteAverage >= 5.5

    private fun TmdbTvSummary.isHomeEligible(): Boolean =
        id > 0 &&
            isReleased &&
            !adult &&
            voteCount >= 5 &&
            voteAverage >= 5.5 &&
            genreIds.none { it in EXCLUDED_TV_GENRES }

    private fun TmdbMovieDetail.isReleasedNow(): Boolean {
        val raw = releaseDate.trim()
        if (raw.length < 10) return false
        val parsed = runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(raw)
        }.getOrNull() ?: return false
        return !parsed.after(Date())
    }

    private fun TmdbTvDetail.isReleasedNow(): Boolean {
        val raw = firstAirDate.trim()
        if (raw.length < 10) return false
        val parsed = runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(raw)
        }.getOrNull() ?: return false
        return !parsed.after(Date())
    }

    private fun humanMessage(e: Exception): String = when (e) {
        is TmdbException -> e.message ?: "TMDB 请求失败"
        is CmsException -> e.message ?: "采集站请求失败"
        is IOException -> "网络异常，请检查连接后重试"
        else -> e.message?.takeIf { it.isNotBlank() } ?: "未知错误"
    }
}

/* ------------------------------ 播放解析工具 ------------------------------ */

internal fun extractEpisodeUrl(raw: String): String {
    var text = raw.trim()
    if (text.isEmpty()) return ""

    if (text.contains("$$$")) {
        val groups = text.split("$$$")
        text = groups.firstOrNull { it.contains("http", ignoreCase = true) } ?: groups.first()
    }

    if (text.contains("#")) {
        val items = text.split("#")
        text = items.firstOrNull {
            it.contains("http://", ignoreCase = true) || it.contains("https://", ignoreCase = true)
        } ?: items.first()
    }

    val dollarIndex = text.indexOf('$')
    if (dollarIndex >= 0) {
        val candidate = text.substring(dollarIndex + 1).trim()
        if (candidate.startsWith("http", ignoreCase = true)) {
            text = candidate
        }
    }

    return text.trim()
}

internal fun buildMediaItem(url: String): MediaItem {
    val lower = url.lowercase(Locale.US)
    val builder = MediaItem.Builder().setUri(url)
    when {
        lower.contains(".m3u8") -> builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        lower.contains(".mpd") -> builder.setMimeType(MimeTypes.APPLICATION_MPD)
        lower.contains(".mp4") -> builder.setMimeType(MimeTypes.APPLICATION_MP4)
    }
    return builder.build()
}
