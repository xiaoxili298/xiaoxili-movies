package com.xiaoxili.movies.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.xiaoxili.movies.CmsSourceRef
import com.xiaoxili.movies.DetailUiState
import com.xiaoxili.movies.MainViewModel
import com.xiaoxili.movies.PlaybackRequest
import java.util.Locale

private const val POSTER_BASE = "https://image.tmdb.org/t/p/w500"
private const val BACKDROP_BASE = "https://image.tmdb.org/t/p/w780"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onPlay: (PlaybackRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.detailState.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "影片详情",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { DetailHero(state = state) }

            item { DetailMeta(state = state) }

            if (state.isLoadingDetail) {
                item { LoadingCard("正在获取影片详情…") }
            }

            state.detailError?.let { message ->
                item {
                    ErrorCard(
                        message = message,
                        actionLabel = "重新加载",
                        onAction = viewModel::retryDetail
                    )
                }
            }

            if (state.unreleased) {
                item {
                    InfoCard(
                        title = "该影片尚未上映",
                        message = "未上映影片不提供片源搜索与播放，请等正式上映后再来。",
                        tone = InfoTone.Warning
                    )
                }
            }

            if (!state.unreleased && !state.isLoadingDetail && state.detailError == null) {
                item {
                    SourceSectionHeader(
                        state = state,
                        onSearch = viewModel::retryCmsSearch
                    )
                }

                when {
                    state.isSearchingSources -> {
                        item { LoadingCard("正在聚合搜索采集站…") }
                    }

                    state.cmsError != null -> {
                        item {
                            ErrorCard(
                                message = state.cmsError.orEmpty(),
                                actionLabel = "重新搜索",
                                onAction = viewModel::retryCmsSearch
                            )
                        }
                    }

                    state.cmsResult == null -> {
                        item {
                            InfoCard(
                                title = "按片名 + 年份搜索片源",
                                message = "将从已配置的纯苹果CMS采集站中聚合线路与剧集，不会展示站内推荐内容。",
                                tone = InfoTone.Neutral
                            )
                        }
                    }

                    state.matches.isEmpty() -> {
                        item {
                            InfoCard(
                                title = "没有找到可用线路",
                                message = buildString {
                                    append("采集站未匹配到「")
                                    append(state.movieTitle)
                                    state.movieYear?.let { append(" ($it)") }
                                    append("」的片源。可能是年份不一致或站点暂未收录。")
                                    if (state.failedSites.isNotEmpty()) {
                                        append("\n连接失败的站点：")
                                        append(state.failedSites.joinToString("、"))
                                    }
                                },
                                tone = InfoTone.Neutral
                            )
                        }
                    }

                    else -> {
                        item {
                            SourceSelector(
                                state = state,
                                onSelect = viewModel::selectSource
                            )
                        }

                        item {
                            EpisodeSelector(
                                state = state,
                                onEpisodeClick = { sourceIndex, episodeIndex ->
                                    viewModel.playEpisode(sourceIndex, episodeIndex)
                                    viewModel.playback.value?.let(onPlay)
                                }
                            )
                        }

                        if (state.failedSites.isNotEmpty()) {
                            item {
                                Text(
                                    text = "部分站点连接失败：${state.failedSites.joinToString("、")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ------------------------------ 顶部视觉 ------------------------------ */

@Composable
private fun DetailHero(state: DetailUiState) {
    val extraColors = LocalCinemaColors.current
    val backdropPath = state.detail?.backdropPath ?: state.detail?.posterPath
    val imageUrl = remember(backdropPath) {
        backdropPath
            ?.takeIf { it.isNotBlank() }
            ?.let { path ->
                val base = if (state.detail?.backdropPath.isNullOrBlank()) POSTER_BASE else BACKDROP_BASE
                if (path.startsWith("/")) "$base$path" else "$base/$path"
            }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(20.dp))
            .background(extraColors.posterPlaceholder)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(imageUrl)
                .crossfade(true)
                .build(),
            contentDescription = state.movieTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            placeholder = ColorPainter(extraColors.posterPlaceholder),
            error = ColorPainter(extraColors.posterPlaceholder)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x66000000),
                            Color(0xE6000000)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = state.detail?.title?.ifBlank { state.movieTitle } ?: state.movieTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                state.movieYear?.let { year ->
                    Text(
                        text = "$year",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD7D4E6)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }

                state.detail?.runtimeText?.takeIf { it.isNotBlank() }?.let { runtime ->
                    Text(
                        text = runtime,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD7D4E6)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }

                state.detail?.genreNames?.takeIf { it.isNotBlank() }?.let { genres ->
                    Text(
                        text = genres,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD7D4E6),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailMeta(state: DetailUiState) {
    val extraColors = LocalCinemaColors.current
    var overviewExpanded by rememberSaveable(state.movieId) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val rating = state.detail?.voteAverage ?: 0.0
            if (rating > 0.0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(extraColors.ratingBackground)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = extraColors.rating
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", rating),
                        style = MaterialTheme.typography.labelMedium,
                        color = extraColors.rating,
                        fontWeight = FontWeight.SemiBold
                    )
                    state.detail?.voteCount?.takeIf { it > 0 }?.let { votes ->
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "(${votes})",
                            style = MaterialTheme.typography.labelSmall,
                            color = extraColors.rating
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
            }

            state.detail?.originalTitle?.takeIf {
                it.isNotBlank() && it != state.detail?.title
            }?.let { original ->
                Text(
                    text = original,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val overview = state.detail?.overview.orEmpty().trim()
        if (overview.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = overview,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = if (overviewExpanded) Int.MAX_VALUE else 5,
                overflow = TextOverflow.Ellipsis
            )
            if (overview.length > 120) {
                TextButton(
                    onClick = { overviewExpanded = !overviewExpanded },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = if (overviewExpanded) "收起" else "展开简介",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

/* ------------------------------ 片源区域 ------------------------------ */

@Composable
private fun SourceSectionHeader(
    state: DetailUiState,
    onSearch: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "片源线路",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (state.matches.isNotEmpty()) {
                Text(
                    text = "命中 ${state.matches.size} 个条目 · 共 ${state.allSources.size} 条线路",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when {
            state.isSearchingSources -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            state.cmsResult == null -> {
                Button(onClick = onSearch) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("搜索片源")
                }
            }

            else -> {
                OutlinedButton(onClick = onSearch) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("重新搜索")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceSelector(
    state: DetailUiState,
    onSelect: (Int) -> Unit
) {
    val sources: List<CmsSourceRef> = state.allSources

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "选择线路",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sources.forEachIndexed { index, ref ->
                FilterChip(
                    selected = state.selectedSourceIndex == index,
                    onClick = { onSelect(index) },
                    label = {
                        Text(
                            text = "线路 ${index + 1} · ${ref.match.siteHost}",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                )
            }
        }

        state.selectedSourceRef?.let { ref ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${ref.source.name} · ${ref.source.episodeCount} 集 · ${ref.match.vodRemarks.ifBlank { "更新中" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun EpisodeSelector(
    state: DetailUiState,
    onEpisodeClick: (Int, Int) -> Unit
) {
    val selectedSourceIndex = state.selectedSourceIndex
    val ref = state.selectedSourceRef
    val episodes = ref?.source?.episodes.orEmpty()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "剧集",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = if (episodes.isEmpty()) "暂无剧集" else "共 ${episodes.size} 集",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (episodes.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                episodes.forEachIndexed { index, episode ->
                    item(key = "ep-$selectedSourceIndex-$index") {
                        FilterChip(
                            selected = state.selectedEpisodeIndex == index,
                            onClick = { onEpisodeClick(selectedSourceIndex, index) },
                            label = {
                                Text(
                                    text = episode.name.ifBlank { "第${index + 1}集" },
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (ref != null && episodes.isNotEmpty()) {
            val episode = episodes.getOrNull(state.selectedEpisodeIndex) ?: episodes.first()
            Button(
                onClick = { onEpisodeClick(selectedSourceIndex, state.selectedEpisodeIndex) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("播放 ${episode.name.ifBlank { "第${state.selectedEpisodeIndex + 1}集" }}")
            }
        }
    }
}

/* ------------------------------ 通用状态 ------------------------------ */

private enum class InfoTone { Neutral, Warning }

@Composable
private fun InfoCard(
    title: String,
    message: String,
    tone: InfoTone
) {
    val container = when (tone) {
        InfoTone.Neutral -> MaterialTheme.colorScheme.surfaceContainerLow
        InfoTone.Warning -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val content = when (tone) {
        InfoTone.Neutral -> MaterialTheme.colorScheme.onSurface
        InfoTone.Warning -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = container
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = content
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = content
            )
        }
    }
}

@Composable
private fun LoadingCard(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ErrorCard(
    message: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            TextButton(onClick = onAction) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
