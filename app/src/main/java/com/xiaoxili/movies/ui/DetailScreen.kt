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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.xiaoxili.movies.DetailUiState
import com.xiaoxili.movies.MainViewModel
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
