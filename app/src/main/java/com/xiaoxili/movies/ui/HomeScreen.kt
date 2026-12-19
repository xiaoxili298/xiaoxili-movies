package com.xiaoxili.movies.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.xiaoxili.movies.HomeTab
import com.xiaoxili.movies.HomeUiState
import com.xiaoxili.movies.MainViewModel
import com.xiaoxili.movies.MovieFilter
import com.xiaoxili.movies.data.TmdbMovieSummary
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Locale

private const val POSTER_BASE = "https://image.tmdb.org/t/p/w500"

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onMovieClick: (TmdbMovieSummary) -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.homeState.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var filterExpanded by rememberSaveable { mutableStateOf(false) }
    // 版本或首页身份变化时重建网格状态，并从 ViewModel 当前保存的位置开始。
    val gridState = key(state.homeScrollResetVersion, state.tab, state.filter) {
        rememberLazyGridState(
            initialFirstVisibleItemIndex = state.homeScrollIndex,
            initialFirstVisibleItemScrollOffset = state.homeScrollOffset
        )
    }

    // 只在离开页面或身份变化时保存，不在滚动过程中持续写 StateFlow。
    DisposableEffect(gridState, state.tab, state.filter, state.homeScrollResetVersion) {
        val tab = state.tab
        val filter = state.filter
        val resetVersion = state.homeScrollResetVersion
        onDispose {
            viewModel.saveHomeScrollPosition(
                tab = tab,
                filter = filter,
                resetVersion = resetVersion,
                index = gridState.firstVisibleItemIndex,
                offset = gridState.firstVisibleItemScrollOffset
            )
        }
    }

    val filteredMovies = remember(state.movies, query) {
        val keyword = query.trim()
        if (keyword.isEmpty()) {
            state.movies
        } else {
            state.movies.filter { movie ->
                movie.title.contains(keyword, ignoreCase = true) ||
                    movie.originalTitle.contains(keyword, ignoreCase = true)
            }
        }
    }

    val activeFilterCount = listOfNotNull(
        state.filter.genreId,
        state.filter.year,
        state.filter.region
    ).size

    // 接近底部时自动加载下一页；ViewModel 内部已做重复请求保护。
    LaunchedEffect(gridState) {
        snapshotFlow {
            val layout = gridState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible to layout.totalItemsCount
        }
            .distinctUntilChanged()
            .collect { (lastVisible, total) ->
                if (total > 0 && lastVisible >= total - 4) {
                    viewModel.loadMore()
                }
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 104.dp),
            state = gridState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                HomeHeader(
                    query = query,
                    onQueryChange = { query = it },
                    tab = state.tab,
                    onTabSelect = viewModel::selectTab,
                    filter = state.filter,
                    activeFilterCount = activeFilterCount,
                    filterExpanded = filterExpanded,
                    onToggleFilter = { filterExpanded = !filterExpanded },
                    onGenreSelect = viewModel::setGenre,
                    onYearSelect = viewModel::setYear,
                    onRegionSelect = viewModel::setRegion,
                    onResetFilter = viewModel::resetFilter,
                    onOpenSettings = onOpenSettings,
                    genreOptions = viewModel.genreOptions.map { it.label to it.id },
                    yearOptions = viewModel.yearOptions,
                    regionOptions = viewModel.regionOptions.map { it.label to it.code }
                )
            }

            if (state.error != null && state.movies.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    InlineErrorBanner(
                        message = state.error.orEmpty(),
                        onRetry = viewModel::refreshHome
                    )
                }
            }

            when {
                state.isLoading && state.movies.isEmpty() -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LoadingBlock("正在加载影片…")
                    }
                }

                state.error != null && state.movies.isEmpty() -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ErrorBlock(
                            message = state.error.orEmpty(),
                            onRetry = viewModel::refreshHome
                        )
                    }
                }

                filteredMovies.isEmpty() -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyBlock(
                            if (query.isBlank()) "暂无内容，换个榜单或筛选条件试试" else "没有找到「$query」相关影片"
                        )
                    }
                }

                else -> {
                    items(filteredMovies, key = { it.id }) { movie ->
                        MoviePosterCard(
                            movie = movie,
                            onClick = { onMovieClick(movie) }
                        )
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        GridFooter(state = state)
                    }
                }
            }
        }
    }
}

/* ------------------------------ 头部 ------------------------------ */

@Composable
private fun HomeHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    tab: HomeTab,
    onTabSelect: (HomeTab) -> Unit,
    filter: MovieFilter,
    activeFilterCount: Int,
    filterExpanded: Boolean,
    onToggleFilter: () -> Unit,
    onGenreSelect: (Int?) -> Unit,
    onYearSelect: (Int?) -> Unit,
    onRegionSelect: (String?) -> Unit,
    onResetFilter: () -> Unit,
    onOpenSettings: () -> Unit,
    genreOptions: List<Pair<String, Int?>>,
    yearOptions: List<Int>,
    regionOptions: List<Pair<String, String?>>
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "小西里影视",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "只收录已上映影片 · 选片后再聚合找片源",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "设置",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = {
                Text(
                    text = "在本页影片中搜索片名",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Outlined.Clear,
                        contentDescription = "清空搜索",
                        modifier = Modifier.clickable { onQueryChange("") },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            shape = RoundedCornerShape(18.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                unfocusedIndicatorColor = MaterialTheme.colorScheme.outlineVariant
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeTab.entries.forEach { item ->
                FilterChip(
                    selected = tab == item,
                    onClick = { onTabSelect(item) },
                    label = {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssistChip(
                onClick = onToggleFilter,
                label = {
                    Text(
                        text = if (activeFilterCount > 0) "筛选 · $activeFilterCount" else "筛选",
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = if (filterExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                shape = RoundedCornerShape(20.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            val summary = buildFilterSummary(filter, genreOptions, regionOptions)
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

            if (activeFilterCount > 0) {
                TextButton(onClick = onResetFilter) {
                    Text("重置", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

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

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(4.dp))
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
    Column(modifier = Modifier.fillMaxWidth()) {
        FilterSectionTitle("类型")
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            genreOptions.forEach { (label, value) ->
                item(key = "genre-$label") {
                    SelectableChip(
                        label = label,
                        selected = filter.genreId == value,
                        onClick = { onGenreSelect(value) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        FilterSectionTitle("年份")
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            item(key = "year-all") {
                SelectableChip(
                    label = "全部",
                    selected = filter.year == null,
                    onClick = { onYearSelect(null) }
                )
            }
            yearOptions.forEach { year ->
                item(key = "year-$year") {
                    SelectableChip(
                        label = year.toString(),
                        selected = filter.year == year,
                        onClick = { onYearSelect(year) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        FilterSectionTitle("地区")
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            regionOptions.forEach { (label, code) ->
                item(key = "region-$label") {
                    SelectableChip(
                        label = label,
                        selected = filter.region == code,
                        onClick = { onRegionSelect(code) }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun FilterSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
    )
}

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(text = label, style = MaterialTheme.typography.labelMedium)
        },
        shape = RoundedCornerShape(18.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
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
private fun MoviePosterCard(
    movie: TmdbMovieSummary,
    onClick: () -> Unit
) {
    val extraColors = LocalCinemaColors.current
    val posterUrl = remember(movie.posterPath) {
        movie.posterPath
            ?.takeIf { it.isNotBlank() }
            ?.let { if (it.startsWith("/")) "$POSTER_BASE$it" else "$POSTER_BASE/$it" }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
                .background(extraColors.posterPlaceholder)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(posterUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                placeholder = ColorPainter(extraColors.posterPlaceholder),
                error = ColorPainter(extraColors.posterPlaceholder)
            )

            if (movie.voteAverage > 0.0) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(extraColors.ratingBackground)
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = extraColors.rating
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", movie.voteAverage),
                        style = MaterialTheme.typography.labelSmall,
                        color = extraColors.rating,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = movie.title.ifBlank { movie.originalTitle },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = movie.releaseYear?.let { "$it" } ?: "年份未知",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/* ------------------------------ 状态块 ------------------------------ */

@Composable
private fun LoadingBlock(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
            .padding(top = 24.dp),
        shape = RoundedCornerShape(18.dp),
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
        shape = RoundedCornerShape(14.dp),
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
            .padding(vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GridFooter(state: HomeUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            state.isLoadingMore -> {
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

            state.endReached -> {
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
