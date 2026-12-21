package com.xiaoxili.movies.ui

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.xiaoxili.movies.CmsSourceRef
import com.xiaoxili.movies.DetailUiState
import com.xiaoxili.movies.MainViewModel
import com.xiaoxili.movies.data.TmdbCastMember
import com.xiaoxili.movies.data.TmdbCrewMember
import com.xiaoxili.movies.data.TmdbMovieSummary
import java.util.Locale

private const val POSTER_BASE = "https://image.tmdb.org/t/p/w500"
private const val BACKDROP_BASE = "https://image.tmdb.org/t/p/w780"
private const val PROFILE_BASE = "https://image.tmdb.org/t/p/w185"
private const val CAST_PAGE_SIZE = 4
private const val MAX_CAST_COUNT = 8
private val EMBEDDED_TRANSITION_HEIGHT = 20.dp

@Composable
fun DetailScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.detailState.collectAsState()
    val playback by viewModel.playback.collectAsState()
    val hasPlayback = playback != null
    var playerFullscreen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(playback) {
        if (playback == null) {
            playerFullscreen = false
        }
    }

    val closePlayback: () -> Unit = {
        playerFullscreen = false
        viewModel.clearPlayback()
    }

    // 内嵌播放时系统返回先关闭播放器；全屏时由播放器组件处理返回并退出全屏。
    BackHandler(enabled = hasPlayback && !playerFullscreen) {
        closePlayback()
    }

    val listState: LazyListState = remember(state.movieId) {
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
    val detailReady = state.detail != null &&
        !state.isLoadingDetail &&
        state.detailError == null &&
        !state.unreleased

    // 播放期间限制列表最多滚动到 Hero 片名区域贴住播放器下方。
    val heroHeights = remember { mutableStateMapOf<Int, Int>() }
    val titleAreaHeights = remember { mutableStateMapOf<Int, Int>() }
    val heroHeightPx = state.movieId?.let { heroHeights[it] } ?: 0
    val titleAreaHeightPx = state.movieId?.let { titleAreaHeights[it] } ?: 0
    val limitReady = heroHeightPx > 0 && titleAreaHeightPx > 0
    val maxScrollPx = (heroHeightPx - titleAreaHeightPx).coerceAtLeast(0)

    // 拖动由 NestedScrollConnection.onPreScroll 限位；惯性滚动由自定义 FlingBehavior
    // 在每一帧把正向位移裁剪到剩余可滚动距离，并在到达边界时结束 fling、不返还残余速度。
    val defaultFlingBehavior = ScrollableDefaults.flingBehavior()
    val limitActiveState = rememberUpdatedState(hasPlayback && limitReady)
    val maxScrollState = rememberUpdatedState(maxScrollPx)
    val listStateForFling = rememberUpdatedState(listState)
    val limitedFlingBehavior = remember(defaultFlingBehavior) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                val parentScope = this
                if (!limitActiveState.value) {
                    return with(defaultFlingBehavior) {
                        parentScope.performFling(initialVelocity)
                    }
                }

                val currentListState = listStateForFling.value
                val maxScroll = maxScrollState.value
                val index = currentListState.firstVisibleItemIndex
                val offset = currentListState.firstVisibleItemScrollOffset
                var remainingForward = if (index > 0) {
                    0f
                } else {
                    (maxScroll - offset).coerceAtLeast(0).toFloat()
                }

                if (initialVelocity > 0f && remainingForward <= 0f) {
                    return 0f
                }

                var stoppedAtLimit = false
                val clampScope = object : ScrollScope {
                    override fun scrollBy(pixels: Float): Float {
                        if (!limitActiveState.value) {
                            return parentScope.scrollBy(pixels)
                        }
                        if (pixels <= 0f) {
                            return parentScope.scrollBy(pixels)
                        }
                        if (remainingForward <= 0f) {
                            stoppedAtLimit = true
                            return 0f
                        }

                        val allowed = minOf(pixels, remainingForward)
                        val consumed = parentScope.scrollBy(allowed)
                        if (consumed < allowed - 0.5f) {
                            stoppedAtLimit = true
                        }
                        remainingForward = (remainingForward - consumed).coerceAtLeast(0f)
                        if (remainingForward <= 0f) {
                            stoppedAtLimit = true
                        }
                        return consumed
                    }
                }

                val leftover = with(defaultFlingBehavior) {
                    clampScope.performFling(initialVelocity)
                }
                // 返回 0 残余速度，避免 overscroll 在自定义边界处触发回弹。
                return if (stoppedAtLimit) 0f else leftover
            }
        }
    }

    val scrollLimitConnection = remember(
        listState,
        hasPlayback,
        limitReady,
        maxScrollPx
    ) {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!hasPlayback || !limitReady || available.y >= 0f) {
                    return Offset.Zero
                }

                // 索引 > 0 说明已经越过片名边界，禁止继续向深处滚动。
                if (listState.firstVisibleItemIndex > 0) {
                    return Offset(0f, available.y)
                }

                val currentOffset = listState.firstVisibleItemScrollOffset
                val remaining = (maxScrollPx - currentOffset)
                    .coerceAtLeast(0)
                    .toFloat()
                val distance = -available.y
                if (distance <= remaining) {
                    return Offset.Zero
                }

                // 只消费超出上限的位移，剩余部分仍交给 LazyColumn 正常滚动。
                return Offset(0f, -(distance - remaining))
            }
        }
    }

    LaunchedEffect(hasPlayback, limitReady, maxScrollPx, playerFullscreen) {
        if (!hasPlayback || !limitReady || playerFullscreen) return@LaunchedEffect
        val index = listState.firstVisibleItemIndex
        val offset = listState.firstVisibleItemScrollOffset
        if (index > 0 || offset > maxScrollPx) {
            listState.animateScrollToItem(index = 0, scrollOffset = maxScrollPx)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .nestedScroll(scrollLimitConnection)
    ) {
        val density = LocalDensity.current
        val liveStatusBarInset = with(density) {
            WindowInsets.statusBars.getTop(this).toDp()
        }
        // 内嵌 16:9 高度按短边计算，横屏全屏期间也保持稳定。
        val liveVideoHeight = minOf(maxWidth, maxHeight) * 9f / 16f
        var embeddedStatusBarInset by remember { mutableStateOf(liveStatusBarInset) }
        var embeddedVideoHeight by remember { mutableStateOf(liveVideoHeight) }
        val isPortrait = LocalConfiguration.current.orientation ==
            Configuration.ORIENTATION_PORTRAIT

        SideEffect {
            if (!playerFullscreen) {
                if (embeddedVideoHeight != liveVideoHeight) {
                    embeddedVideoHeight = liveVideoHeight
                }
                // 非全屏播放期间状态栏会隐藏，保留进入播放前的状态栏高度做黑色占位。
                if (!hasPlayback && isPortrait && embeddedStatusBarInset != liveStatusBarInset) {
                    embeddedStatusBarInset = liveStatusBarInset
                }
            }
        }

        val animatedVideoHeight by animateDpAsState(
            targetValue = if (hasPlayback) embeddedVideoHeight else 0.dp,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "embeddedPlayerHeight"
        )
        val revealAlpha by animateFloatAsState(
            targetValue = if (hasPlayback) 1f else 0f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "embeddedPlayerFade"
        )
        val playerVideoRegionHeight = embeddedStatusBarInset + animatedVideoHeight
        val embeddedTransitionHeight = if (hasPlayback && !playerFullscreen) {
            EMBEDDED_TRANSITION_HEIGHT
        } else {
            0.dp
        }
        val playerRegionHeight = playerVideoRegionHeight + embeddedTransitionHeight
        val listTopPadding = if (hasPlayback) playerRegionHeight else 0.dp

        val pageBackground = MaterialTheme.colorScheme.background
        val embeddedTransitionBrush = remember(pageBackground) {
            Brush.verticalGradient(
                0f to Color.Black.copy(alpha = 0.55f),
                0.65f to pageBackground.copy(alpha = 0.88f),
                1f to pageBackground
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = listTopPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            flingBehavior = limitedFlingBehavior
        ) {
            item(key = "hero") {
                DetailHero(
                    state = state,
                    onBack = onBack,
                    applyStatusBarPadding = !hasPlayback,
                    onHeroHeightChanged = { height ->
                        if (!playerFullscreen) {
                            val movieId = state.movieId
                            if (movieId != null && heroHeights[movieId] != height) {
                                heroHeights[movieId] = height
                            }
                        }
                    },
                    onTitleAreaHeightChanged = { height ->
                        if (!playerFullscreen) {
                            val movieId = state.movieId
                            if (movieId != null && titleAreaHeights[movieId] != height) {
                                titleAreaHeights[movieId] = height
                            }
                        }
                    }
                )
            }

            if (state.detail != null && !state.unreleased) {
                item(key = "meta") {
                    PaddedSection {
                        DetailMeta(state = state)
                    }
                }
            }

            if (state.isLoadingDetail) {
                item(key = "detail-loading") {
                    PaddedSection {
                        LoadingCard("正在获取影片详情…")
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
                            title = "该影片尚未上映",
                            message = "未上映影片不提供片源搜索与播放，请等正式上映后再来。",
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

                item(key = "source-header") {
                    PaddedSection {
                        SourceSectionHeader(
                            state = state,
                            onSearch = viewModel::retryCmsSearch
                        )
                    }
                }

                when {
                    state.isSearchingSources -> {
                        item(key = "cms-loading") {
                            PaddedSection {
                                LoadingCard("正在聚合搜索采集站…")
                            }
                        }
                    }

                    state.cmsError != null -> {
                        val cmsError = state.cmsError.orEmpty()
                        val isConfigHint = cmsError.contains("采集站") && cmsError.contains("未配置")
                        item(key = "cms-error") {
                            PaddedSection {
                                if (isConfigHint) {
                                    SoftNoticeCard(
                                        title = "尚未配置采集站",
                                        message = cmsError,
                                        actionLabel = "重新搜索",
                                        onAction = viewModel::retryCmsSearch
                                    )
                                } else {
                                    ErrorCard(
                                        message = cmsError,
                                        actionLabel = "重新搜索",
                                        onAction = viewModel::retryCmsSearch
                                    )
                                }
                            }
                        }
                    }

                    state.cmsResult == null -> {
                        item(key = "cms-idle") {
                            PaddedSection {
                                InfoCard(
                                    title = "按片名 + 年份搜索片源",
                                    message = "将从已配置的纯苹果CMS采集站中聚合线路与剧集，不会展示站内推荐内容。",
                                    tone = InfoTone.Neutral
                                )
                            }
                        }
                    }

                    state.matches.isEmpty() -> {
                        item(key = "cms-empty") {
                            PaddedSection {
                                InfoCard(
                                    title = "没有找到可用线路",
                                    message = buildString {
                                        append("采集站未匹配到「")
                                        append(state.movieTitle)
                                        state.movieYear?.let { append(" ($it)") }
                                        append("」的片源。可能是年份不一致或站点暂未收录。")
                                    },
                                    tone = InfoTone.Neutral
                                )
                            }
                        }
                    }

                    else -> {
                        item(key = "source-card") {
                            PaddedSection {
                                SourceCard(
                                    state = state,
                                    onSelect = viewModel::selectSource,
                                    onEpisodeClick = { sourceIndex, episodeIndex ->
                                        viewModel.playEpisode(sourceIndex, episodeIndex)
                                    }
                                )
                            }
                        }
                    }
                }

                item(key = "similar-movies") {
                    PaddedSection {
                        SimilarSection(
                            state = state,
                            onRetry = viewModel::retrySimilar,
                            onMovieClick = { movie ->
                                val sourceMovieId = state.movieId
                                if (sourceMovieId != null) {
                                    viewModel.openSimilarMovie(
                                        sourceMovieId = sourceMovieId,
                                        movie = movie,
                                        scrollIndex = listState.firstVisibleItemIndex,
                                        scrollOffset = listState.firstVisibleItemScrollOffset
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        val currentPlayback = playback
        if (currentPlayback != null) {
            if (playerFullscreen) {
                PlayerPane(
                    request = currentPlayback,
                    isFullscreen = true,
                    topInset = 0.dp,
                    onToggleFullscreen = { playerFullscreen = !playerFullscreen },
                    onClose = closePlayback,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .height(playerRegionHeight)
                ) {
                    PlayerPane(
                        request = currentPlayback,
                        isFullscreen = false,
                        topInset = embeddedStatusBarInset,
                        onToggleFullscreen = { playerFullscreen = !playerFullscreen },
                        onClose = closePlayback,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(playerVideoRegionHeight)
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(EMBEDDED_TRANSITION_HEIGHT)
                            .background(embeddedTransitionBrush)
                    )

                    if (revealAlpha < 1f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Color.Black.copy(
                                        alpha = (1f - revealAlpha).coerceIn(0f, 1f)
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

/* ------------------------------ 布局与图片工具 ------------------------------ */

@Composable
private fun PaddedSection(content: @Composable () -> Unit) {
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
private fun RemoteImage(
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
    applyStatusBarPadding: Boolean = true,
    onHeroHeightChanged: (Int) -> Unit = {},
    onTitleAreaHeightChanged: (Int) -> Unit = {}
) {
    val title = (state.detail?.title ?: state.movieTitle).trim().ifBlank { "未命名影片" }
    val originalTitle = state.detail?.originalTitle?.trim().orEmpty()
    val posterPath = state.detail?.posterPath
    val imagePath = posterPath?.takeIf { it.isNotBlank() } ?: state.detail?.backdropPath
    val usingPoster = !posterPath.isNullOrBlank()
    val background = MaterialTheme.colorScheme.background

    val tags = buildList {
        state.movieYear?.let { add(it.toString()) }
        state.detail?.runtimeText?.takeIf { it.isNotBlank() }?.let { add(it) }
        state.detail?.genres
            ?.map { it.name.trim() }
            ?.filter { it.isNotEmpty() }
            ?.forEach { add(it) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 16f)
            .onSizeChanged { onHeroHeightChanged(it.height) }
    ) {
        RemoteImage(
            path = imagePath,
            baseUrl = if (usingPoster) POSTER_BASE else BACKDROP_BASE,
            contentDescription = title,
            modifier = Modifier.matchParentSize(),
            placeholderIcon = Icons.Outlined.Movie,
            iconSize = 52.dp
        )

        // 底部较长的渐变：从透明自然过渡到页面背景色，让竖版海报柔和地融入内容区。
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

        // 片名和标签位于已渐变为页面背景的区域，使用页面文字颜色；不再叠加黑色遮罩。
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .onSizeChanged { onTitleAreaHeightChanged(it.height) }
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (originalTitle.isNotEmpty() && originalTitle != title) {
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
                .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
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
private fun DetailMeta(state: DetailUiState) {
    val extraColors = LocalCinemaColors.current
    var overviewExpanded by rememberSaveable(state.movieId) { mutableStateOf(false) }

    val rating = state.detail?.voteAverage ?: 0.0
    val voteCount = state.detail?.voteCount ?: 0
    val overview = state.detail?.overview.orEmpty().trim()

    Column(modifier = Modifier.fillMaxWidth()) {
        if (rating > 0.0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
            }
        } else {
            Text(
                text = "暂无 TMDB 评分",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = overview.ifBlank { "暂无剧情简介" },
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
    var castPage by rememberSaveable(state.movieId) { mutableStateOf(0) }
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

/* ------------------------------ 导演 ------------------------------ */

@Composable
private fun DirectorSection(
    state: DetailUiState,
    onRetry: () -> Unit
) {
    val directors = state.directors
    val hasCreditsError = state.creditsError != null

    // 没有导演数据且不在加载/报错时，不显示空白区域。
    if (directors.isEmpty() && !state.isLoadingCredits && !hasCreditsError) return

    var expanded by rememberSaveable(state.movieId) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("导演")
            Spacer(modifier = Modifier.weight(1f))
            if (directors.size > 1) {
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
                        contentDescription = if (expanded) "收起导演" else "展开全部导演",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            state.isLoadingCredits && directors.isEmpty() -> {
                SectionLoading("正在加载导演信息…")
            }

            hasCreditsError && directors.isEmpty() -> {
                SectionError(
                    message = "导演信息加载失败：${state.creditsError.orEmpty()}",
                    onRetry = onRetry
                )
            }

            directors.isEmpty() -> Unit

            else -> {
                val visible = if (expanded) directors else listOf(directors.first())
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    visible.forEach { director ->
                        DirectorRow(
                            director = director,
                            detailed = expanded || directors.size == 1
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
    detailed: Boolean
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
                text = director.name.ifBlank { "未知导演" },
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
                if (info.isNotEmpty()) {
                    Text(
                        text = info,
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

/* ------------------------------ 相似电影 ------------------------------ */

@Composable
private fun SimilarSection(
    state: DetailUiState,
    onRetry: () -> Unit,
    onMovieClick: (TmdbMovieSummary) -> Unit
) {
    val movies = remember(state.similarMovies, state.movieId) {
        state.similarMovies.filter { movie ->
            movie.id != state.movieId && movie.id > 0 && movie.isReleased
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle("相似电影")

        Spacer(modifier = Modifier.height(10.dp))

        when {
            state.isLoadingSimilar && movies.isEmpty() -> {
                SectionLoading("正在加载相似电影…")
            }

            state.similarError != null && movies.isEmpty() -> {
                SectionError(
                    message = "相似电影加载失败：${state.similarError.orEmpty()}",
                    onRetry = onRetry
                )
            }

            movies.isEmpty() -> {
                Text(
                    text = "暂无相似电影",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            else -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    movies.forEachIndexed { index, movie ->
                        item(key = "similar-$index-${movie.id}") {
                            SimilarMovieCard(
                                movie = movie,
                                onClick = { onMovieClick(movie) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimilarMovieCard(
    movie: TmdbMovieSummary,
    onClick: () -> Unit
) {
    val extraColors = LocalCinemaColors.current

    Column(
        modifier = Modifier
            .width(112.dp)
            .clickable(onClick = onClick)
    ) {
        RemoteImage(
            path = movie.posterPath,
            baseUrl = POSTER_BASE,
            contentDescription = movie.title,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 16f)
                .clip(RoundedCornerShape(10.dp)),
            placeholderIcon = Icons.Outlined.Movie,
            iconSize = 28.dp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = movie.title.ifBlank { movie.originalTitle }.ifBlank { "未命名影片" },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(3.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = extraColors.rating
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = if (movie.voteAverage > 0.0) {
                    String.format(Locale.US, "%.1f", movie.voteAverage)
                } else {
                    "暂无评分"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/* ------------------------------ 片源区域 ------------------------------ */

@Composable
private fun SourceCard(
    state: DetailUiState,
    onSelect: (Int) -> Unit,
    onEpisodeClick: (Int, Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            SourceSelector(state = state, onSelect = onSelect)

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            EpisodeSelector(state = state, onEpisodeClick = onEpisodeClick)
        }
    }
}

@Composable
private fun SourceSectionHeader(
    state: DetailUiState,
    onSearch: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("片源线路")
            Spacer(modifier = Modifier.width(4.dp))
            if (state.isSearchingSources) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                IconButton(
                    onClick = onSearch,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "搜索片源",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (state.matches.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "命中 ${state.matches.size} 个条目 · 共 ${state.allSources.size} 条线路",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
            sources.forEachIndexed { index, _ ->
                SourceLineButton(
                    label = "线路 ${index + 1}",
                    isSelected = state.selectedSourceIndex == index,
                    onClick = { onSelect(index) }
                )
            }
        }

        state.selectedSourceRef?.let { ref ->
            Spacer(modifier = Modifier.height(10.dp))
            SelectedSourceInfo(ref = ref)
        }
    }
}

@Composable
private fun SelectedSourceInfo(ref: CmsSourceRef) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = "${ref.source.name} · ${ref.match.siteHost}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${ref.source.episodeCount} 集 · ${ref.match.vodRemarks.ifBlank { "更新中" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SourceLineButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.semantics { this.selected = isSelected },
        shape = RoundedCornerShape(10.dp),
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
            if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Box(
            modifier = Modifier
                .height(40.dp)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
    val hasEpisodes = episodes.isNotEmpty()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "剧集",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = if (hasEpisodes) "共 ${episodes.size} 集" else "暂无剧集",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (hasEpisodes) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "点击剧集直接播放",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (hasEpisodes) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                episodes.chunked(4).forEachIndexed { rowIndex, rowEpisodes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowEpisodes.forEachIndexed { columnIndex, episode ->
                            val episodeIndex = rowIndex * 4 + columnIndex
                            EpisodeButton(
                                label = episode.name.ifBlank { "第${episodeIndex + 1}集" },
                                isSelected = state.selectedEpisodeIndex == episodeIndex,
                                onClick = { onEpisodeClick(selectedSourceIndex, episodeIndex) },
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

        if (ref != null && hasEpisodes) {
            Spacer(modifier = Modifier.height(12.dp))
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

@Composable
private fun EpisodeButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = isSelected },
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        contentColor = if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        border = BorderStroke(
            1.dp,
            if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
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

/* ------------------------------ 通用组件 ------------------------------ */

@Composable
private fun SectionTitle(text: String) {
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
private fun SectionLoading(text: String) {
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
private fun SectionError(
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
private fun SoftNoticeCard(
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
