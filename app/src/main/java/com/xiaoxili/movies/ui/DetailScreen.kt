package com.xiaoxili.movies.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.xiaoxili.movies.DetailUiState
import com.xiaoxili.movies.EpisodeDisplayMode
import com.xiaoxili.movies.MainViewModel
import com.xiaoxili.movies.SeasonEpisodeUi
import com.xiaoxili.movies.data.MediaType
import com.xiaoxili.movies.data.TmdbCastMember
import com.xiaoxili.movies.data.TmdbCrewMember
import java.util.Locale

private const val POSTER_BASE = "https://image.tmdb.org/t/p/w500"
private const val BACKDROP_BASE = "https://image.tmdb.org/t/p/w780"
private const val PROFILE_BASE = "https://image.tmdb.org/t/p/w185"
private const val CAST_PAGE_SIZE = 4
private const val MAX_CAST_COUNT = 8

@Composable
fun DetailScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onPlayEpisode: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.detailState.collectAsState()

    val listState: LazyListState = remember(state.mediaType, state.movieId) {
        LazyListState(
            firstVisibleItemIndex = state.detailScrollIndex,
            firstVisibleItemScrollOffset = state.detailScrollOffset
        )
    }
    DisposableEffect(state.movieId, listState) {
        val movieId = state.movieId
        onDispose {
            if (movieId != null) {
                viewModel.saveDetailScrollPosition(
                    movieId = movieId,
                    index = listState.firstVisibleItemIndex,
                    offset = listState.firstVisibleItemScrollOffset
                )
            }
        }
    }

    val hasDetail = if (state.mediaType == MediaType.TV) {
        state.tvDetail != null
    } else {
        state.detail != null
    }
    val detailReady = hasDetail &&
        !state.isLoadingDetail &&
        state.detailError == null &&
        !state.unreleased

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "hero") {
            DetailHero(
                state = state,
                onBack = onBack,
                isFavorite = state.isFavorite,
                onToggleFavorite = viewModel::toggleCurrentFavorite
            )
        }

        if (hasDetail && !state.unreleased) {
            item(key = "meta") {
                PaddedSection {
                    DetailMeta(
                        state = state,
                        onPlay = onPlay
                    )
                }
            }
        }

        if (state.isLoadingDetail) {
            item(key = "detail-loading") {
                PaddedSection {
                    LoadingCard("正在获取详情…")
                }
            }
        }

        val detailError = state.detailError
        if (detailError != null) {
            item(key = "detail-error") {
                PaddedSection {
                    ErrorCard(
                        message = detailError,
                        actionLabel = "重新加载",
                        onAction = viewModel::retryDetail
                    )
                }
            }
        }

        if (state.unreleased) {
            item(key = "unreleased") {
                PaddedSection {
                    InfoCard(
                        title = if (state.mediaType == MediaType.TV) {
                            "该剧集尚未首播"
                        } else {
                            "该影片尚未上映"
                        },
                        message = "未上映/未首播内容不提供片源搜索与播放，请等正式上线后再来。",
                        tone = InfoTone.Warning
                    )
                }
            }
        }

        if (detailReady && state.mediaType == MediaType.TV) {
            item(key = "tv-episodes") {
                PaddedSection {
                    TvEpisodeSection(
                        state = state,
                        onSeasonSelect = viewModel::selectSeason,
                        onDisplayModeChange = viewModel::setEpisodeDisplayMode,
                        onEpisodeClick = onPlayEpisode,
                        onRetrySearch = viewModel::retryCmsSearch
                    )
                }
            }
        }

        if (detailReady) {
            item(key = "cast") {
                PaddedSection {
                    CastSection(
                        state = state,
                        onRetry = viewModel::retryCredits
                    )
                }
            }

            item(key = "director") {
                PaddedSection {
                    DirectorSection(
                        state = state,
                        onRetry = viewModel::retryCredits
                    )
                }
            }
        }
    }
}

/* ------------------------------ 电视剧选集区 ------------------------------ */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvEpisodeSection(
    state: DetailUiState,
    onSeasonSelect: (Int) -> Unit,
    onDisplayModeChange: (EpisodeDisplayMode) -> Unit,
    onEpisodeClick: (Int, Int) -> Unit,
    onRetrySearch: () -> Unit
) {
    val seasons = state.seasons
    if (seasons.isEmpty()) return

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("选集")
            Spacer(modifier = Modifier.weight(1f))
            if (state.isSearchingSources) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else if (state.cmsError != null) {
                TextButton(onClick = onRetrySearch) {
                    Text("重试搜索", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (state.showSeasonCapsules) {
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                seasons.forEach { season ->
                    SeasonCapsule(
                        label = if (season.seasonNumber == 0) "特别篇" else "第${season.seasonNumber}季",
                        isSelected = state.selectedSeasonNumber == season.seasonNumber,
                        onClick = { onSeasonSelect(season.seasonNumber) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "显示方式",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(8.dp))
            DisplayModeChip(
                label = "按季",
                isSelected = state.episodeDisplayMode == EpisodeDisplayMode.BY_SEASON,
                onClick = { onDisplayModeChange(EpisodeDisplayMode.BY_SEASON) }
            )
            Spacer(modifier = Modifier.width(6.dp))
            DisplayModeChip(
                label = "全部",
                isSelected = state.episodeDisplayMode == EpisodeDisplayMode.ALL,
                onClick = { onDisplayModeChange(EpisodeDisplayMode.ALL) }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when {
            state.isSearchingSources -> {
                SectionLoading("正在搜索片源…")
            }

            state.cmsError != null -> {
                SectionError(
                    message = "片源搜索失败：${state.cmsError}",
                    onRetry = onRetrySearch
                )
            }

            state.matches.isEmpty() -> {
                Text(
                    text = "未找到可用片源，可点右上角重试搜索",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            state.seasonEpisodes.isEmpty() -> {
                Text(
                    text = if (state.episodeDisplayMode == EpisodeDisplayMode.BY_SEASON) {
                        "当前季无法按集对齐，请切换到「全部」查看原始剧集"
                    } else {
                        "暂无剧集"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            else -> {
                EpisodeGrid(
                    episodes = state.seasonEpisodes,
                    selectedSourceIndex = state.selectedSourceIndex,
                    selectedEpisodeIndex = state.selectedEpisodeIndex,
                    onEpisodeClick = onEpisodeClick
                )
            }
        }
    }
}

@Composable
private fun EpisodeGrid(
    episodes: List<SeasonEpisodeUi>,
    selectedSourceIndex: Int,
    selectedEpisodeIndex: Int,
    onEpisodeClick: (Int, Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        episodes.chunked(4).forEach { rowEpisodes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowEpisodes.forEach { ep ->
                    val isSelected = ep.sourceIndex == selectedSourceIndex &&
                        ep.episodeIndex == selectedEpisodeIndex
                    DetailEpisodeButton(
                        label = ep.displayName.ifBlank { "第${ep.episodeNumber}集" },
                        isSelected = isSelected,
                        enabled = ep.playable,
                        onClick = { onEpisodeClick(ep.sourceIndex, ep.episodeIndex) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(4 - rowEpisodes.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DetailEpisodeButton(
    label: String,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.semantics { this.selected = isSelected },
        shape = RoundedCornerShape(10.dp),
        color = when {
            isSelected -> MaterialTheme.colorScheme.primary
            !enabled -> MaterialTheme.colorScheme.surfaceContainerLow
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        contentColor = when {
            isSelected -> MaterialTheme.colorScheme.onPrimary
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.onSurface
        },
        border = BorderStroke(
            1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun SeasonCapsule(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.semantics { this.selected = isSelected },
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        contentColor = if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = BorderStroke(
            1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box(
            modifier = Modifier
                .height(34.dp)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun DisplayModeChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.semantics { this.selected = isSelected },
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        contentColor = if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = BorderStroke(
            1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box(
            modifier = Modifier
                .height(30.dp)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

/* ------------------------------ 布局与图片工具 ------------------------------ */

@Composable
internal fun PaddedSection(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        content()
    }
}

private fun tmdbImageUrl(base: String, path: String?): String? {
    if (path.isNullOrBlank()) return null
    return if (path.startsWith("/")) "$base$path" else "$base/$path"
}

@Composable
internal fun RemoteImage(
    path: String?,
    baseUrl: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    placeholderIcon: ImageVector = Icons.Outlined.Movie,
    iconSize: Dp = 32.dp
) {
    val placeholder = LocalCinemaColors.current.posterPlaceholder
    val url = remember(path, baseUrl) { tmdbImageUrl(baseUrl, path) }

    Box(
        modifier = modifier.background(placeholder),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = placeholderIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(iconSize)
        )
        if (url != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(url)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/* ------------------------------ 沉浸式海报与基本资料 ------------------------------ */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailHero(
    state: DetailUiState,
    onBack: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit
) {
    val isTv = state.mediaType == MediaType.TV
    val movie = state.detail
    val tv = state.tvDetail
    val title = (if (isTv) tv?.name else movie?.title)
        ?: state.movieTitle
    val normalizedTitle = title.trim().ifBlank { "未命名影片" }
    val originalTitle = (if (isTv) tv?.originalName else movie?.originalTitle)
        .orEmpty()
        .trim()
    val posterPath = if (isTv) tv?.posterPath else movie?.posterPath
    val backdropPath = if (isTv) tv?.backdropPath else movie?.backdropPath
    val imagePath = posterPath?.takeIf { it.isNotBlank() } ?: backdropPath
    val usingPoster = !posterPath.isNullOrBlank()
    val background = MaterialTheme.colorScheme.background
    val extraColors = LocalCinemaColors.current

    val tags = buildList {
        state.movieYear?.let { add(it.toString()) }
        if (isTv) {
            tv?.seasonEpisodeText?.takeIf { it.isNotBlank() }?.let { add(it) }
            tv?.runtimeText?.takeIf { it.isNotBlank() }?.let { add(it) }
            tv?.genres
                ?.map { it.name.trim() }
                ?.filter { it.isNotEmpty() }
                ?.forEach { add(it) }
        } else {
            movie?.runtimeText?.takeIf { it.isNotBlank() }?.let { add(it) }
            movie?.genres
                ?.map { it.name.trim() }
                ?.filter { it.isNotEmpty() }
                ?.forEach { add(it) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 16f)
    ) {
        RemoteImage(
            path = imagePath,
            baseUrl = if (usingPoster) POSTER_BASE else BACKDROP_BASE,
            contentDescription = normalizedTitle,
            modifier = Modifier.matchParentSize(),
            placeholderIcon = Icons.Outlined.Movie,
            iconSize = 52.dp
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.54f)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.22f to background.copy(alpha = 0.30f),
                        0.42f to background.copy(alpha = 0.78f),
                        0.58f to background,
                        1.0f to background
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 20.dp)
        ) {
            Text(
                text = normalizedTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (originalTitle.isNotEmpty() && originalTitle != normalizedTitle) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = originalTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.forEach { tag ->
                        HeroTag(text = tag)
                    }
                }
            }
        }

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 8.dp, top = 6.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "返回",
                tint = Color.White
            )
        }

        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(end = 8.dp, top = 6.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f))
        ) {
            Icon(
                imageVector = if (isFavorite) {
                    Icons.Rounded.Star
                } else {
                    Icons.Outlined.StarBorder
                },
                contentDescription = if (isFavorite) "取消收藏" else "收藏",
                tint = if (isFavorite) extraColors.rating else Color.White
            )
        }
    }
}

@Composable
private fun HeroTag(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/* ------------------------------ 评分与简介 ------------------------------ */

@Composable
private fun DetailMeta(
    state: DetailUiState,
    onPlay: () -> Unit
) {
    val extraColors = LocalCinemaColors.current
    var overviewExpanded by rememberSaveable(state.mediaType, state.movieId) { mutableStateOf(false) }

    val isTv = state.mediaType == MediaType.TV
    val rating = if (isTv) {
        state.tvDetail?.voteAverage ?: 0.0
    } else {
        state.detail?.voteAverage ?: 0.0
    }
    val voteCount = if (isTv) {
        state.tvDetail?.voteCount ?: 0
    } else {
        state.detail?.voteCount ?: 0
    }
    val overview = (if (isTv) state.tvDetail?.overview else state.detail?.overview)
        .orEmpty()
        .trim()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (rating > 0.0) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = extraColors.rating
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", rating),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (voteCount > 0) {
                            "TMDB 评分 · $voteCount 人评分"
                        } else {
                            "TMDB 评分"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "暂无 TMDB 评分",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                onClick = onPlay,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (state.isSearchingSources) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "搜索中",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "播放",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = overview.ifBlank { if (isTv) "暂无剧集简介" else "暂无剧情简介" },
            style = MaterialTheme.typography.bodyMedium,
            color = if (overview.isBlank()) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onBackground
            },
            maxLines = if (overviewExpanded) Int.MAX_VALUE else 4,
            overflow = TextOverflow.Ellipsis
        )

        if (overview.length > 120) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = { overviewExpanded = !overviewExpanded },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (overviewExpanded) {
                            Icons.Outlined.ExpandLess
                        } else {
                            Icons.Outlined.ExpandMore
                        },
                        contentDescription = if (overviewExpanded) "收起简介" else "展开简介",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/* ------------------------------ 演员 ------------------------------ */

@Composable
private fun CastSection(
    state: DetailUiState,
    onRetry: () -> Unit
) {
    var castPage by rememberSaveable(state.mediaType, state.movieId) { mutableStateOf(0) }
    val cast = state.castMembers.take(MAX_CAST_COUNT)
    val pageCount = if (cast.isEmpty()) {
        0
    } else {
        (cast.size + CAST_PAGE_SIZE - 1) / CAST_PAGE_SIZE
    }
    val currentPage = castPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("演员")
            Spacer(modifier = Modifier.weight(1f))
            if (pageCount > 1) {
                IconButton(
                    onClick = { castPage = currentPage - 1 },
                    enabled = currentPage > 0,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChevronLeft,
                        contentDescription = "上一页演员",
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = { castPage = currentPage + 1 },
                    enabled = currentPage < pageCount - 1,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = "下一页演员",
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            state.isLoadingCredits && cast.isEmpty() -> {
                SectionLoading("正在加载演员信息…")
            }

            state.creditsError != null && cast.isEmpty() -> {
                SectionError(
                    message = "演员信息加载失败：${state.creditsError.orEmpty()}",
                    onRetry = onRetry
                )
            }

            cast.isEmpty() -> {
                Text(
                    text = "暂无演员信息",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            else -> {
                val start = currentPage * CAST_PAGE_SIZE
                val pageMembers = cast.drop(start).take(CAST_PAGE_SIZE)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pageMembers.forEach { member ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            CastCard(member = member)
                        }
                    }
                    repeat(CAST_PAGE_SIZE - pageMembers.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CastCard(member: TmdbCastMember) {
    Column(
        modifier = Modifier.width(76.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RemoteImage(
            path = member.profilePath,
            baseUrl = PROFILE_BASE,
            contentDescription = member.name,
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape),
            placeholderIcon = Icons.Outlined.Person,
            iconSize = 30.dp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = member.name.ifBlank { "未知演员" },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = member.character.ifBlank { "角色未知" },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/* ------------------------------ 导演 / 主创 ------------------------------ */

@Composable
private fun DirectorSection(
    state: DetailUiState,
    onRetry: () -> Unit
) {
    val isTv = state.mediaType == MediaType.TV
    val people = if (isTv) state.tvCreators else state.directors
    val loading = state.isLoadingCredits || (isTv && state.isLoadingDetail)
    val hasCreditsError = state.creditsError != null

    if (people.isEmpty() && !loading && !hasCreditsError) return

    var expanded by rememberSaveable(state.mediaType, state.movieId) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle(if (isTv) "主创" else "导演")
            Spacer(modifier = Modifier.weight(1f))
            if (people.size > 1) {
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Outlined.ExpandLess
                        } else {
                            Icons.Outlined.ExpandMore
                        },
                        contentDescription = if (expanded) "收起" else "展开全部",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            loading && people.isEmpty() -> {
                SectionLoading(if (isTv) "正在加载主创信息…" else "正在加载导演信息…")
            }

            hasCreditsError && people.isEmpty() -> {
                SectionError(
                    message = if (isTv) {
                        "主创信息加载失败：${state.creditsError.orEmpty()}"
                    } else {
                        "导演信息加载失败：${state.creditsError.orEmpty()}"
                    },
                    onRetry = onRetry
                )
            }

            people.isEmpty() -> Unit

            else -> {
                val visible = if (expanded) people else listOf(people.first())
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    visible.forEach { person ->
                        DirectorRow(
                            director = person,
                            detailed = if (isTv) true else expanded || people.size == 1,
                            fallbackRole = if (isTv) "主创" else ""
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectorRow(
    director: TmdbCrewMember,
    detailed: Boolean,
    fallbackRole: String = ""
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RemoteImage(
            path = director.profilePath,
            baseUrl = PROFILE_BASE,
            contentDescription = director.name,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape),
            placeholderIcon = Icons.Outlined.Person,
            iconSize = 22.dp
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = director.name.ifBlank { if (fallbackRole.isNotBlank()) "未知$fallbackRole" else "未知导演" },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (detailed) {
                val info = listOf(director.job, director.department)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .joinToString(" · ")
                val display = info.ifBlank { fallbackRole }
                if (display.isNotBlank()) {
                    Text(
                        text = display,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/* ------------------------------ 通用组件 ------------------------------ */

@Composable
internal fun SectionTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun SectionLoading(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun SectionError(
    message: String,
    onRetry: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        TextButton(onClick = onRetry) {
            Text("重试", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
internal fun SoftNoticeCard(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            TextButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

internal enum class InfoTone { Neutral, Warning }

@Composable
internal fun InfoCard(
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
internal fun LoadingCard(text: String) {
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
internal fun ErrorCard(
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
