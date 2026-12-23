package com.xiaoxili.movies.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.xiaoxili.movies.HomeSection
import com.xiaoxili.movies.HomeTab
import com.xiaoxili.movies.MainViewModel
import com.xiaoxili.movies.MovieFilter
import com.xiaoxili.movies.data.FavoriteItem
import com.xiaoxili.movies.data.MediaType
import com.xiaoxili.movies.data.TmdbMovieSummary
import com.xiaoxili.movies.data.TmdbTvSummary
import com.xiaoxili.movies.data.WatchHistoryItem
import kotlinx.coroutines.flow.distinctUntilChanged
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val POSTER_BASE = "https://image.tmdb.org/t/p/w500"

private data class PosterCardData(
    val key: String,
    val title: String,
    val posterPath: String?,
    val yearText: String,
    val rating: Double,
    val onClick: () -> Unit,
    val onRemoveFavorite: (() -> Unit)? = null
)

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onMovieClick: (TmdbMovieSummary) -> Unit,
    onTvClick: (TmdbTvSummary) -> Unit,
    onOpenSettings: () -> Unit
) {
    val homeState by viewModel.homeState.collectAsState()
    val tvState by viewModel.tvState.collectAsState()
    val section by viewModel.homeSection.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val history by viewModel.history.collectAsState()

    var localQuery by rememberSaveable { mutableStateOf("") }
    var filterExpanded by rememberSaveable { mutableStateOf(false) }

    val movieSearchMode = homeState.isSearchMode
    val tvSearchMode = tvState.isSearchMode

    val activeQuery = when (section) {
        HomeSection.MOVIE -> homeState.searchQuery
        HomeSection.TV -> tvState.searchQuery
        HomeSection.FAVORITES,
        HomeSection.HISTORY -> localQuery
    }

    val onQueryChange: (String) -> Unit = { newQuery ->
        when (section) {
            HomeSection.MOVIE -> viewModel.updateMovieSearchQuery(newQuery)
            HomeSection.TV -> viewModel.updateTvSearchQuery(newQuery)
            HomeSection.FAVORITES,
            HomeSection.HISTORY -> localQuery = newQuery
        }
    }

    val movieGridState = key(
        homeState.homeScrollResetVersion,
        homeState.tab,
        homeState.filter
    ) {
        rememberLazyGridState(
            initialFirstVisibleItemIndex = homeState.homeScrollIndex,
            initialFirstVisibleItemScrollOffset = homeState.homeScrollOffset
        )
    }

    DisposableEffect(
        movieGridState,
        homeState.tab,
        homeState.filter,
        homeState.homeScrollResetVersion
    ) {
        val tab = homeState.tab
        val filter = homeState.filter
        val resetVersion = homeState.homeScrollResetVersion
        onDispose {
            viewModel.saveHomeScrollPosition(
                tab = tab,
                filter = filter,
                resetVersion = resetVersion,
                index = movieGridState.firstVisibleItemIndex,
                offset = movieGridState.firstVisibleItemScrollOffset
            )
        }
    }

    val tvGridState = key(
        tvState.tvScrollResetVersion,
        tvState.tab,
        tvState.filter
    ) {
        rememberLazyGridState(
            initialFirstVisibleItemIndex = tvState.tvScrollIndex,
            initialFirstVisibleItemScrollOffset = tvState.tvScrollOffset
        )
    }

    DisposableEffect(
        tvGridState,
        tvState.tab,
        tvState.filter,
        tvState.tvScrollResetVersion
    ) {
        val tab = tvState.tab
        val filter = tvState.filter
        val resetVersion = tvState.tvScrollResetVersion
        onDispose {
            viewModel.saveTvScrollPosition(
                tab = tab,
                filter = filter,
                resetVersion = resetVersion,
                index = tvGridState.firstVisibleItemIndex,
                offset = tvGridState.firstVisibleItemScrollOffset
            )
        }
    }

    val movieSearchGridState = key(homeState.searchQuery) { rememberLazyGridState() }
    val tvSearchGridState = key(tvState.searchQuery) { rememberLazyGridState() }

    val movieActiveGridState = if (movieSearchMode) movieSearchGridState else movieGridState
    val tvActiveGridState = if (tvSearchMode) tvSearchGridState else tvGridState

    val activeGridState: LazyGridState = when (section) {
        HomeSection.MOVIE -> movieActiveGridState
        HomeSection.TV -> tvActiveGridState
        else -> movieGridState
    }

    LaunchedEffect(section, activeGridState, movieSearchMode, tvSearchMode) {
        if (section != HomeSection.MOVIE && section != HomeSection.TV) return@LaunchedEffect
        snapshotFlow {
            val layout = activeGridState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible to layout.totalItemsCount
        }
            .distinctUntilChanged()
            .collect { (lastVisible, total) ->
                if (total > 0 && lastVisible >= total - 4) {
                    when (section) {
                        HomeSection.MOVIE -> {
                            if (movieSearchMode) {
                                viewModel.loadMoreMovieSearch()
                            } else {
                                viewModel.loadMore()
                            }
                        }

                        HomeSection.TV -> {
                            if (tvSearchMode) {
                                viewModel.loadMoreTvSearch()
                            } else {
                                viewModel.loadMoreTv()
                            }
                        }

                        else -> Unit
                    }
                }
            }
    }

    val filteredFavorites = remember(favorites, localQuery) {
        val keyword = localQuery.trim()
        if (keyword.isEmpty()) {
            favorites
        } else {
            favorites.filter { item ->
                item.title.contains(keyword, ignoreCase = true)
            }
        }
    }

    val filteredHistory = remember(history, localQuery) {
        val keyword = localQuery.trim()
        if (keyword.isEmpty()) {
            history
        } else {
            history.filter { item ->
                item.title.contains(keyword, ignoreCase = true)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            ) {
                TopSearchRow(
                    query = activeQuery,
                    onQueryChange = onQueryChange,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.padding(horizontal = CinemaSpacing.ScreenH)
                )
                Spacer(modifier = Modifier.height(10.dp))
                PrimaryNav(
                    section = section,
                    onSelect = viewModel::selectHomeSection
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            when (section) {
                HomeSection.MOVIE -> {
                    val movieSource = if (movieSearchMode) homeState.searchMovies else homeState.movies
                    val cards = movieSource.map { movie ->
                        PosterCardData(
                            key = "movie-${movie.id}",
                            title = movie.title
                                .ifBlank { movie.originalTitle }
                                .ifBlank { "未命名影片" },
                            posterPath = movie.posterPath,
                            yearText = movie.releaseYear?.toString() ?: "未知",
                            rating = movie.voteAverage,
                            onClick = { onMovieClick(movie) }
                        )
                    }
                    val filterCount = listOfNotNull(
                        homeState.filter.genreId,
                        homeState.filter.year,
                        homeState.filter.region
                    ).size

                    MediaGridSection(
                        gridState = movieActiveGridState,
                        tab = homeState.tab,
                        isTv = false,
                        isSearchMode = movieSearchMode,
                        onTabSelect = viewModel::selectTab,
                        filter = homeState.filter,
                        genreOptions = viewModel.genreOptions.map { it.label to it.id },
                        yearOptions = viewModel.yearOptions,
                        regionOptions = viewModel.regionOptions.map { it.label to it.code },
                        activeFilterCount = filterCount,
                        filterExpanded = filterExpanded,
                        onToggleFilter = { filterExpanded = !filterExpanded },
                        onGenreSelect = viewModel::setGenre,
                        onYearSelect = viewModel::setYear,
                        onRegionSelect = viewModel::setRegion,
                        onResetFilter = viewModel::resetFilter,
                        cards = cards,
                        isLoading = if (movieSearchMode) homeState.isSearching else homeState.isLoading,
                        isLoadingMore = if (movieSearchMode) {
                            homeState.isLoadingMoreSearch
                        } else {
                            homeState.isLoadingMore
                        },
                        endReached = if (movieSearchMode) {
                            homeState.searchEndReached
                        } else {
                            homeState.endReached
                        },
                        error = if (movieSearchMode) homeState.searchError else homeState.error,
                        onRetry = {
                            if (movieSearchMode) viewModel.retryMovieSearch() else viewModel.refreshHome()
                        },
                        emptyLabel = if (movieSearchMode) {
                            "没有找到「${homeState.searchQuery.trim()}」相关影片"
                        } else {
                            "暂无内容，换个榜单或筛选条件试试"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                HomeSection.TV -> {
                    val tvSource = if (tvSearchMode) tvState.searchShows else tvState.shows
                    val cards = tvSource.map { show ->
                        PosterCardData(
                            key = "tv-${show.id}",
                            title = show.name
                                .ifBlank { show.originalName }
                                .ifBlank { "未命名剧集" },
                            posterPath = show.posterPath,
                            yearText = show.releaseYear?.toString() ?: "未知",
                            rating = show.voteAverage,
                            onClick = { onTvClick(show) }
                        )
                    }
                    val filterCount = listOfNotNull(
                        tvState.filter.genreId,
                        tvState.filter.year,
                        tvState.filter.region
                    ).size

                    MediaGridSection(
                        gridState = tvActiveGridState,
                        tab = tvState.tab,
                        isTv = true,
                        isSearchMode = tvSearchMode,
                        onTabSelect = viewModel::selectTvTab,
                        filter = tvState.filter,
                        genreOptions = viewModel.tvGenreOptions.map { it.label to it.id },
                        yearOptions = viewModel.yearOptions,
                        regionOptions = viewModel.regionOptions.map { it.label to it.code },
                        activeFilterCount = filterCount,
                        filterExpanded = filterExpanded,
                        onToggleFilter = { filterExpanded = !filterExpanded },
                        onGenreSelect = viewModel::setTvGenre,
                        onYearSelect = viewModel::setTvYear,
                        onRegionSelect = viewModel::setTvRegion,
                        onResetFilter = viewModel::resetTvFilter,
                        cards = cards,
                        isLoading = if (tvSearchMode) tvState.isSearching else tvState.isLoading,
                        isLoadingMore = if (tvSearchMode) {
                            tvState.isLoadingMoreSearch
                        } else {
                            tvState.isLoadingMore
                        },
                        endReached = if (tvSearchMode) {
                            tvState.searchEndReached
                        } else {
                            tvState.endReached
                        },
                        error = if (tvSearchMode) tvState.searchError else tvState.error,
                        onRetry = {
                            if (tvSearchMode) viewModel.retryTvSearch() else viewModel.refreshTv()
                        },
                        emptyLabel = if (tvSearchMode) {
                            "没有找到「${tvState.searchQuery.trim()}」相关剧集"
                        } else {
                            "暂无剧集，换个榜单或筛选条件试试"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                HomeSection.FAVORITES -> {
                    FavoritesContent(
                        favorites = filteredFavorites,
                        query = localQuery,
                        onFavoriteClick = { fav ->
                            if (fav.mediaType == MediaType.MOVIE) {
                                onMovieClick(fav.toMovieSummary())
                            } else {
                                onTvClick(fav.toTvSummary())
                            }
                        },
                        onRemoveFavorite = viewModel::removeFavorite,
                        onGoMovies = { viewModel.selectHomeSection(HomeSection.MOVIE) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                HomeSection.HISTORY -> {
                    HistoryContent(
                        history = filteredHistory,
                        query = localQuery,
                        onHistoryClick = { item ->
                            if (item.mediaType == MediaType.MOVIE) {
                                onMovieClick(item.toMovieSummary())
                            } else {
                                onTvClick(item.toTvSummary())
                            }
                        },
                        onRemoveHistory = viewModel::removeHistory,
                        onClear = viewModel::clearHistory,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

/* ------------------------------ 顶部搜索与一级导航 ------------------------------ */

@Composable
private fun TopSearchRow(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalCinemaColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchField(
            query = query,
            onQueryChange = onQueryChange,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            onClick = onOpenSettings,
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(CinemaRadius.Input),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, extraColors.cardBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "设置",
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalCinemaColors.current
    Surface(
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(CinemaRadius.Input),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, extraColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.width(8.dp))

            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "搜索片名",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Outlined.Clear,
                    contentDescription = "清空搜索",
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onQueryChange("") },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PrimaryNav(
    section: HomeSection,
    onSelect: (HomeSection) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CinemaSpacing.ScreenH),
            verticalAlignment = Alignment.Bottom
        ) {
            HomeSection.entries.forEach { item ->
                val selected = section == item
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(item) }
                        .padding(top = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Transparent
                                }
                            )
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

/* ------------------------------ 电影/电视剧内容区 ------------------------------ */

@Composable
private fun MediaGridSection(
    gridState: LazyGridState,
    tab: HomeTab,
    isTv: Boolean,
    isSearchMode: Boolean,
    onTabSelect: (HomeTab) -> Unit,
    filter: MovieFilter,
    genreOptions: List<Pair<String, Int?>>,
    yearOptions: List<Int>,
    regionOptions: List<Pair<String, String?>>,
    activeFilterCount: Int,
    filterExpanded: Boolean,
    onToggleFilter: () -> Unit,
    onGenreSelect: (Int?) -> Unit,
    onYearSelect: (Int?) -> Unit,
    onRegionSelect: (String?) -> Unit,
    onResetFilter: () -> Unit,
    cards: List<PosterCardData>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    endReached: Boolean,
    error: String?,
    onRetry: () -> Unit,
    emptyLabel: String,
    modifier: Modifier = Modifier
) {
    val summary = buildFilterSummary(filter, genreOptions, regionOptions)

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = gridState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = CinemaSpacing.ScreenH,
            end = CinemaSpacing.ScreenH,
            bottom = 28.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(CinemaSpacing.GridH),
        verticalArrangement = Arrangement.spacedBy(CinemaSpacing.GridV)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (!isSearchMode) {
                    SecondaryTabs(
                        tab = tab,
                        isTv = isTv,
                        onTabSelect = onTabSelect
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FilterRow(
                        activeFilterCount = activeFilterCount,
                        filterExpanded = filterExpanded,
                        onToggleFilter = onToggleFilter,
                        summary = summary,
                        onResetFilter = onResetFilter
                    )
                    AnimatedVisibility(visible = filterExpanded) {
                        FilterPanel(
                            filter = filter,
                            genreOptions = genreOptions,
                            yearOptions = yearOptions,
                            regionOptions = regionOptions,
                            onGenreSelect = onGenreSelect,
                            onYearSelect = onYearSelect,
                            onRegionSelect = onRegionSelect
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        if (error != null && cards.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                InlineErrorBanner(
                    message = error,
                    onRetry = onRetry
                )
            }
        }

        when {
            isLoading && cards.isEmpty() -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    HomeSkeletonGrid()
                }
            }

            error != null && cards.isEmpty() -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ErrorBlock(
                        message = error,
                        onRetry = onRetry
                    )
                }
            }

            cards.isEmpty() -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyBlock(emptyLabel)
                }
            }

            else -> {
                gridItems(cards, key = { it.key }) { card ->
                    PosterCard(card = card)
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    GridFooter(
                        isLoadingMore = isLoadingMore,
                        endReached = endReached
                    )
                }
            }
        }
    }
}

@Composable
private fun SecondaryTabs(
    tab: HomeTab,
    isTv: Boolean,
    onTabSelect: (HomeTab) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(HomeTab.entries.size, key = { "sort-${HomeTab.entries[it].name}" }) { index ->
            val item = HomeTab.entries[index]
            val label = if (isTv && item == HomeTab.NOW_PLAYING) "热播" else item.label
            FilterOptionItem(
                label = label,
                selected = tab == item,
                onClick = { onTabSelect(item) }
            )
        }
    }
}

@Composable
private fun FilterRow(
    activeFilterCount: Int,
    filterExpanded: Boolean,
    onToggleFilter: () -> Unit,
    summary: String,
    onResetFilter: () -> Unit
) {
    val active = activeFilterCount > 0
    val fg = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val bg = if (active) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(bg)
                .clickable(onClick = onToggleFilter)
                .height(32.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = fg
            )
            Text(
                text = if (active) "筛选 $activeFilterCount" else "筛选",
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
            Icon(
                imageVector = if (filterExpanded) {
                    Icons.Outlined.ExpandLess
                } else {
                    Icons.Outlined.ExpandMore
                },
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = fg
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (summary.isNotBlank()) {
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        if (active) {
            TextButton(
                onClick = onResetFilter,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Text("重置", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun FilterPanel(
    filter: MovieFilter,
    genreOptions: List<Pair<String, Int?>>,
    yearOptions: List<Int>,
    regionOptions: List<Pair<String, String?>>,
    onGenreSelect: (Int?) -> Unit,
    onYearSelect: (Int?) -> Unit,
    onRegionSelect: (String?) -> Unit
) {
    val genres = genreOptions.filter { it.second != null }
    val regions = regionOptions.filter { it.second != null }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterOptionItem(
                label = "全部",
                selected = filter.genreId == null,
                onClick = { onGenreSelect(null) }
            )
            Spacer(modifier = Modifier.width(4.dp))
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(genres.size, key = { "genre-${genres[it].second}" }) { index ->
                    val (label, id) = genres[index]
                    FilterOptionItem(
                        label = label,
                        selected = filter.genreId == id,
                        onClick = { onGenreSelect(id) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterOptionItem(
                label = "全部",
                selected = filter.year == null,
                onClick = { onYearSelect(null) }
            )
            Spacer(modifier = Modifier.width(4.dp))
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(yearOptions.size, key = { "year-${yearOptions[it]}" }) { index ->
                    val year = yearOptions[index]
                    FilterOptionItem(
                        label = year.toString(),
                        selected = filter.year == year,
                        onClick = { onYearSelect(year) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterOptionItem(
                label = "全部",
                selected = filter.region == null,
                onClick = { onRegionSelect(null) }
            )
            Spacer(modifier = Modifier.width(4.dp))
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(regions.size, key = { "region-${regions[it].second}" }) { index ->
                    val (label, code) = regions[index]
                    FilterOptionItem(
                        label = label,
                        selected = filter.region == code,
                        onClick = { onRegionSelect(code) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterOptionItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                }
            )
            .clickable(onClick = onClick)
            .height(32.dp)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

private fun buildFilterSummary(
    filter: MovieFilter,
    genreOptions: List<Pair<String, Int?>>,
    regionOptions: List<Pair<String, String?>>
): String {
    val parts = mutableListOf<String>()
    filter.genreId?.let { id ->
        genreOptions.firstOrNull { it.second == id }?.first?.let { parts += it }
    }
    filter.year?.let { parts += "${it}年" }
    filter.region?.let { code ->
        regionOptions.firstOrNull { it.second == code }?.first?.let { parts += it }
    }
    return parts.joinToString(" · ")
}

/* ------------------------------ 海报卡片 ------------------------------ */

@Composable
private fun PosterCard(card: PosterCardData) {
    val extraColors = LocalCinemaColors.current
    val url = remember(card.posterPath) { posterUrl(card.posterPath) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = card.onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(CinemaRadius.Poster))
                .background(extraColors.posterPlaceholder)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(url)
                    .crossfade(true)
                    .build(),
                contentDescription = card.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                placeholder = ColorPainter(extraColors.posterPlaceholder),
                error = ColorPainter(extraColors.posterPlaceholder)
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        1.dp,
                        extraColors.cardBorder,
                        RoundedCornerShape(CinemaRadius.Poster)
                    )
            )

            if (card.onRemoveFavorite != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable(onClick = card.onRemoveFavorite),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "取消收藏",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = card.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = card.yearText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )

            Spacer(modifier = Modifier.weight(1f))

            if (card.rating > 0.0) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = extraColors.rating
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = String.format(Locale.US, "%.1f", card.rating),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/* ------------------------------ 加载、空态与错误 ------------------------------ */

@Composable
private fun HomeSkeletonGrid() {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonAlpha"
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        repeat(3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(2) {
                    SkeletonCard(alpha = alpha, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SkeletonCard(alpha: Float, modifier: Modifier = Modifier) {
    val placeholder = LocalCinemaColors.current.skeleton.copy(alpha = alpha)
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(CinemaRadius.Poster))
                .background(placeholder)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .height(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(placeholder)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(placeholder)
        )
    }
}

@Composable
private fun ErrorBlock(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(CinemaRadius.Card),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = null,
                modifier = Modifier.size(34.dp),
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(onClick = onRetry) {
                Text("重试")
            }
        }
    }
}

@Composable
private fun InlineErrorBanner(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CinemaRadius.Item),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(onClick = onRetry) {
                Text("重试", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun EmptyBlock(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.Movie,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GridFooter(
    isLoadingMore: Boolean,
    endReached: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            isLoadingMore -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "加载更多…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            endReached -> {
                Text(
                    text = "已经到底了",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            else -> {
                Text(
                    text = "上滑加载更多",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/* ------------------------------ 收藏列表 ------------------------------ */

@Composable
private fun FavoritesContent(
    favorites: List<FavoriteItem>,
    query: String,
    onFavoriteClick: (FavoriteItem) -> Unit,
    onRemoveFavorite: (FavoriteItem) -> Unit,
    onGoMovies: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CinemaSpacing.ScreenH, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "收藏",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.weight(1f))
            if (favorites.isNotEmpty()) {
                Text(
                    text = "共 ${favorites.size} 部",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (favorites.isEmpty()) {
            FavoritesEmpty(
                message = if (query.isBlank()) "暂无收藏影片" else "没有找到「$query」相关收藏",
                onGoMovies = onGoMovies
            )
        } else {
            val cards = favorites.map { fav ->
                PosterCardData(
                    key = "fav-${fav.mediaType}-${fav.id}",
                    title = fav.title.ifBlank { "未命名影片" },
                    posterPath = fav.posterPath,
                    yearText = fav.year?.toString() ?: "未知",
                    rating = fav.voteAverage,
                    onClick = { onFavoriteClick(fav) },
                    onRemoveFavorite = { onRemoveFavorite(fav) }
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = CinemaSpacing.ScreenH,
                    end = CinemaSpacing.ScreenH,
                    bottom = 28.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(CinemaSpacing.GridH),
                verticalArrangement = Arrangement.spacedBy(CinemaSpacing.GridV)
            ) {
                gridItems(cards, key = { it.key }) { card ->
                    PosterCard(card = card)
                }
            }
        }
    }
}

@Composable
private fun FavoritesEmpty(
    message: String,
    onGoMovies: () -> Unit
) {
    val extraColors = LocalCinemaColors.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(CinemaRadius.Card),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, extraColors.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = extraColors.rating
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "在详情页点击右上角星标即可收藏",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = onGoMovies) {
                    Text("去电影页看看")
                }
            }
        }
    }
}

/* ------------------------------ 观看历史 ------------------------------ */

@Composable
private fun HistoryContent(
    history: List<WatchHistoryItem>,
    query: String,
    onHistoryClick: (WatchHistoryItem) -> Unit,
    onRemoveHistory: (WatchHistoryItem) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CinemaSpacing.ScreenH, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "观看历史",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.weight(1f))
            if (history.isNotEmpty()) {
                TextButton(
                    onClick = onClear,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("清空", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (history.isEmpty()) {
            EmptyBlock(
                if (query.isBlank()) "暂无观看历史" else "没有找到「$query」相关记录"
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = CinemaSpacing.ScreenH,
                    end = CinemaSpacing.ScreenH,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(CinemaSpacing.ItemGap)
            ) {
                lazyItems(
                    items = history,
                    key = { "${it.mediaType}-${it.movieId}-${it.watchedAt}" }
                ) { item ->
                    HistoryRow(
                        item = item,
                        onClick = { onHistoryClick(item) },
                        onRemove = { onRemoveHistory(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(
    item: WatchHistoryItem,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val extraColors = LocalCinemaColors.current
    val url = remember(item.posterPath) { posterUrl(item.posterPath) }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CinemaRadius.Card),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, extraColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 52.dp, height = 78.dp)
                    .clip(RoundedCornerShape(CinemaRadius.Thumb))
                    .background(extraColors.posterPlaceholder)
            ) {
                if (url != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(url)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        placeholder = ColorPainter(extraColors.posterPlaceholder),
                        error = ColorPainter(extraColors.posterPlaceholder)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title.ifBlank { "未命名影片" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.year?.toString() ?: "未知",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.voteAverage > 0.0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = extraColors.rating
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", item.voteAverage),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (item.watchedAt > 0L) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formatHistoryTime(item.watchedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "删除历史",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun formatHistoryTime(ms: Long): String {
    if (ms <= 0L) return ""
    return runCatching {
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(ms))
    }.getOrDefault("")
}

/* ------------------------------ 转换与图片工具 ------------------------------ */

private fun FavoriteItem.toMovieSummary(): TmdbMovieSummary = TmdbMovieSummary(
    id = id,
    title = title,
    posterPath = posterPath,
    releaseDate = year?.let { "$it-01-01" } ?: "",
    voteAverage = voteAverage,
    voteCount = 1
)

private fun FavoriteItem.toTvSummary(): TmdbTvSummary = TmdbTvSummary(
    id = id,
    name = title,
    posterPath = posterPath,
    firstAirDate = year?.let { "$it-01-01" } ?: "",
    voteAverage = voteAverage,
    voteCount = 1
)

private fun WatchHistoryItem.toMovieSummary(): TmdbMovieSummary = TmdbMovieSummary(
    id = movieId,
    title = title,
    posterPath = posterPath,
    releaseDate = year?.let { "$it-01-01" } ?: "",
    voteAverage = voteAverage,
    voteCount = 1
)

private fun WatchHistoryItem.toTvSummary(): TmdbTvSummary = TmdbTvSummary(
    id = movieId,
    name = title,
    posterPath = posterPath,
    firstAirDate = year?.let { "$it-01-01" } ?: "",
    voteAverage = voteAverage,
    voteCount = 1
)

private fun posterUrl(path: String?): String? {
    if (path.isNullOrBlank()) return null
    return if (path.startsWith("/")) "$POSTER_BASE$path" else "$POSTER_BASE/$path"
}
