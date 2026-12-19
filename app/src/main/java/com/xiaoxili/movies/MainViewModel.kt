package com.xiaoxili.movies

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xiaoxili.movies.data.AppConfig
import com.xiaoxili.movies.data.CmsApi
import com.xiaoxili.movies.data.CmsException
import com.xiaoxili.movies.data.CmsMatch
import com.xiaoxili.movies.data.CmsSearchResult
import com.xiaoxili.movies.data.PlaySource
import com.xiaoxili.movies.data.TmdbApi
import com.xiaoxili.movies.data.TmdbCastMember
import com.xiaoxili.movies.data.TmdbCreditsResponse
import com.xiaoxili.movies.data.TmdbCrewMember
import com.xiaoxili.movies.data.TmdbException
import com.xiaoxili.movies.data.TmdbFilter
import com.xiaoxili.movies.data.TmdbMovieDetail
import com.xiaoxili.movies.data.TmdbMovieSummary
import com.xiaoxili.movies.data.TmdbPagedResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/* ---------------------------- 页面状态模型 ---------------------------- */

enum class HomeTab(val label: String) {
    POPULAR("热门"),
    NOW_PLAYING("上映"),
    TOP_RATED("高分")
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
    /** 每次重置首页滚动位置时递增，用于拒绝旧页面迟到的保存回调。 */
    val homeScrollResetVersion: Int = 0
) {
    val hasFilter: Boolean
        get() = filter.genreId != null || filter.year != null || filter.region != null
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
    val movieId: Int? = null,
    val movieTitle: String = "",
    val movieYear: Int? = null,
    val isLoadingDetail: Boolean = false,
    val detail: TmdbMovieDetail? = null,
    val detailError: String? = null,
    val unreleased: Boolean = false,
    val isSearchingSources: Boolean = false,
    val cmsResult: CmsSearchResult? = null,
    val cmsError: String? = null,
    val credits: TmdbCreditsResponse? = null,
    val isLoadingCredits: Boolean = false,
    val creditsError: String? = null,
    val similarMovies: List<TmdbMovieSummary> = emptyList(),
    val isLoadingSimilar: Boolean = false,
    val similarError: String? = null,
    val selectedSourceIndex: Int = 0,
    val selectedEpisodeIndex: Int = 0,
    val detailScrollIndex: Int = 0,
    val detailScrollOffset: Int = 0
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

    /** 导演：从 credits.crew 中按 job 筛选并去重。 */
    val directors: List<TmdbCrewMember>
        get() = credits?.crew
            ?.filter { it.job.equals("Director", ignoreCase = true) }
            ?.distinctBy { it.id }
            .orEmpty()

    /** 演员：按 TMDB order 排序，完整保留给 UI 决定折叠展示数量。 */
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
    val episodeIndex: Int
)

/* ------------------------------ ViewModel ------------------------------ */

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val config: AppConfig = AppConfig.get(application)
    private val tmdbApi = TmdbApi(config)
    private val cmsApi = CmsApi(config)

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _detailState = MutableStateFlow(DetailUiState())
    val detailState: StateFlow<DetailUiState> = _detailState.asStateFlow()

    private val _playback = MutableStateFlow<PlaybackRequest?>(null)
    val playback: StateFlow<PlaybackRequest?> = _playback.asStateFlow()

    private var homeJob: Job? = null
    private var detailJob: Job? = null
    private var cmsJob: Job? = null
    private var creditsJob: Job? = null
    private var similarJob: Job? = null
    /** 详情页返回栈：从相似电影进入新详情前，保存上一部电影的完整状态。 */
    private val detailBackStack = mutableListOf<DetailUiState>()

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
        refreshHome()
    }

    /* ------------------------------ 首页 ------------------------------ */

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
                    .filter { it.id > 0 && it.isReleased && !it.adult && !it.video }
                    .distinctBy { it.id }
                    .toList()

                val base = if (reset) emptyList() else _homeState.value.movies
                val merged = (base + pageItems).distinctBy { it.id }

                _homeState.value = _homeState.value.copy(
                    movies = merged,
                    page = response.page.coerceAtLeast(nextPage),
                    totalPages = response.totalPages.coerceAtLeast(1),
                    endReached = response.page >= response.totalPages || pageItems.isEmpty(),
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

    /* ------------------------------ 详情与聚合搜索 ------------------------------ */

    fun openMovie(movie: TmdbMovieSummary) {
        detailBackStack.clear()
        startDetail(movie.id, movie.title, movie.releaseYear)
    }

    fun openMovieById(movieId: Int, title: String, year: Int?) {
        detailBackStack.clear()
        startDetail(movieId, title, year)
    }

    /**
     * 从当前详情页打开一部相似电影。
     * 顺序必须是：先保存当前滚动位置，再把更新后的完整详情状态压栈，最后加载新电影。
     */
    fun openSimilarMovie(
        sourceMovieId: Int,
        movie: TmdbMovieSummary,
        scrollIndex: Int,
        scrollOffset: Int
    ) {
        if (movie.id <= 0 || movie.id == sourceMovieId) return
        val current = _detailState.value
        if (current.movieId != sourceMovieId) return
        if (current.isLoadingDetail || current.detail == null) return
        if (scrollIndex < 0 || scrollOffset < 0) return

        // 先写入滚动位置，压栈时拿到的才是包含最新位置的完整状态。
        saveDetailScrollPosition(sourceMovieId, scrollIndex, scrollOffset)
        val savedState = _detailState.value
        if (savedState.movieId != sourceMovieId) return

        detailBackStack.add(savedState)
        startDetail(movie.id, movie.title, movie.releaseYear)
    }

    /**
     * 返回上一部相似电影。
     * @return true 表示已恢复上一部详情；false 表示返回栈为空，应由页面返回首页。
     */
    fun backToPreviousDetail(): Boolean {
        if (detailBackStack.isEmpty()) return false
        val previous = detailBackStack.removeAt(detailBackStack.lastIndex)

        // 先取消当前电影的请求，避免迟到结果覆盖恢复后的旧电影状态。
        detailJob?.cancel()
        cmsJob?.cancel()
        creditsJob?.cancel()
        similarJob?.cancel()

        _detailState.value = previous

        // 只恢复离开时仍在加载的任务；已经完成的数据保持原样，不重复请求。
        val movieId = previous.movieId
        if (movieId != null) {
            if (previous.isLoadingCredits) {
                loadCredits(movieId)
            }
            if (previous.isLoadingSimilar) {
                loadSimilar(movieId)
            }
            if (previous.isSearchingSources) {
                searchSources(
                    movieId,
                    previous.movieTitle,
                    previous.detail?.originalTitle,
                    previous.movieYear
                )
            }
        }
        return true
    }

    fun retryDetail() {
        val state = _detailState.value
        val movieId = state.movieId ?: return
        startDetail(movieId, state.movieTitle, state.movieYear)
    }

    private fun startDetail(movieId: Int, fallbackTitle: String, fallbackYear: Int?) {
        if (movieId <= 0) return
        homeJob?.let { /* 首页加载不打断 */ }
        detailJob?.cancel()
        cmsJob?.cancel()
        creditsJob?.cancel()
        similarJob?.cancel()
        _playback.value = null

        _detailState.value = DetailUiState(
            movieId = movieId,
            movieTitle = fallbackTitle,
            movieYear = fallbackYear,
            isLoadingDetail = true
        )

        detailJob = viewModelScope.launch {
            try {
                if (!tmdbApi.isConfigured) {
                    throw TmdbException(0, "未配置 TMDB API Key，请在设置中填写")
                }

                val detail = tmdbApi.movieDetail(movieId)

                // 详情返回后先校验当前电影，防止旧请求覆盖新电影状态。
                if (_detailState.value.movieId != movieId) return@launch

                val title = detail.title.ifBlank { fallbackTitle }.trim()
                val year = detail.releaseYear ?: fallbackYear

                _detailState.value = _detailState.value.copy(
                    detail = detail,
                    movieTitle = title,
                    movieYear = year,
                    isLoadingDetail = false,
                    detailError = null
                )

                if (!detail.isReleasedNow()) {
                    _detailState.value = _detailState.value.copy(
                        unreleased = true,
                        isSearchingSources = false
                    )
                    return@launch
                }

                // 详情成功且已上映后，独立加载演职员与相似电影；失败不会影响详情和片源搜索。
                loadCredits(movieId)
                loadSimilar(movieId)

                if (title.isBlank()) {
                    _detailState.value = _detailState.value.copy(
                        cmsError = "影片标题为空，无法搜索采集站"
                    )
                    return@launch
                }

                searchSources(movieId, title, detail.originalTitle, year)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 失败分支同样校验，避免旧电影的错误覆盖新电影。
                if (_detailState.value.movieId != movieId) return@launch
                _detailState.value = _detailState.value.copy(
                    isLoadingDetail = false,
                    detailError = humanMessage(e)
                )
            }
        }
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
                if (_detailState.value.movieId != movieId) return@launch
                _detailState.value = _detailState.value.copy(
                    credits = result,
                    isLoadingCredits = false,
                    creditsError = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_detailState.value.movieId != movieId) return@launch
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
                if (_detailState.value.movieId != movieId) return@launch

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
                if (_detailState.value.movieId != movieId) return@launch
                _detailState.value = _detailState.value.copy(
                    isLoadingSimilar = false,
                    similarError = humanMessage(e)
                )
            }
        }
    }

    fun retryCredits() {
        val state = _detailState.value
        val movieId = state.movieId ?: return
        if (state.unreleased || state.detail == null) return
        loadCredits(movieId)
    }

    fun retrySimilar() {
        val state = _detailState.value
        val movieId = state.movieId ?: return
        if (state.unreleased || state.detail == null) return
        loadSimilar(movieId)
    }

    fun retryCmsSearch() {
        val state = _detailState.value
        val movieId = state.movieId ?: return
        if (state.movieTitle.isBlank() || state.unreleased) return
        searchSources(movieId, state.movieTitle, state.detail?.originalTitle, state.movieYear)
    }

    private fun searchSources(movieId: Int, title: String, originalTitle: String?, year: Int?) {
        if (_detailState.value.movieId != movieId) return

        cmsJob?.cancel()
        _detailState.value = _detailState.value.copy(
            isSearchingSources = true,
            cmsError = null,
            cmsResult = null,
            selectedSourceIndex = 0,
            selectedEpisodeIndex = 0
        )

        cmsJob = viewModelScope.launch {
            try {
                var result = cmsApi.search(title, year)

                // 中文站名与 TMDB 原始片名不一致时，用原始片名再搜一次（仍然是“片名+年份”，不做推荐）。
                if (result.isEmpty && !originalTitle.isNullOrBlank() && originalTitle.trim() != title.trim()) {
                    val altResult = cmsApi.search(originalTitle.trim(), year)
                    if (!altResult.isEmpty) {
                        result = altResult
                    }
                }

                // CMS 成功返回后校验当前电影，旧电影结果直接丢弃。
                if (_detailState.value.movieId != movieId) return@launch

                _detailState.value = _detailState.value.copy(
                    isSearchingSources = false,
                    cmsResult = result,
                    selectedSourceIndex = 0,
                    selectedEpisodeIndex = 0,
                    cmsError = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // CMS 失败分支同样校验，避免旧电影错误覆盖新电影。
                if (_detailState.value.movieId != movieId) return@launch
                _detailState.value = _detailState.value.copy(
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
        _detailState.value = state.copy(
            selectedSourceIndex = safeIndex,
            selectedEpisodeIndex = 0
        )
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

        _playback.value = PlaybackRequest(
            url = episode.url,
            movieTitle = state.movieTitle,
            siteHost = ref.match.siteHost,
            sourceName = ref.source.name,
            episodeName = episode.name,
            episodeIndex = index
        )
    }

    fun playEpisode(sourceIndex: Int, episodeIndex: Int) {
        selectSource(sourceIndex)
        selectEpisode(episodeIndex)
        playSelectedEpisode()
    }

    fun clearPlayback() {
        _playback.value = null
    }

    /* ------------------------------ 页面滚动位置 ------------------------------ */

    /**
     * 保存首页网格滚动位置。
     * Tab、筛选条件或重置版本已变化时忽略，避免旧页面的 onDispose 覆盖新位置。
     */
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

    /** 保存详情页列表滚动位置；当前详情已切换到别的电影时忽略。 */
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

    private fun TmdbMovieDetail.isReleasedNow(): Boolean {
        val raw = releaseDate.trim()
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
