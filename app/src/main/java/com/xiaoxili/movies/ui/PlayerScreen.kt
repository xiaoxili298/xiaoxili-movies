package com.xiaoxili.movies.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.xiaoxili.movies.CmsSourceRef
import com.xiaoxili.movies.DetailUiState
import com.xiaoxili.movies.EpisodeViewMode
import com.xiaoxili.movies.MainViewModel
import com.xiaoxili.movies.PlaybackRequest
import com.xiaoxili.movies.PlayerSession
import com.xiaoxili.movies.R
import com.xiaoxili.movies.data.MediaType
import com.xiaoxili.movies.data.TmdbMovieSummary
import com.xiaoxili.movies.data.TmdbTvSummary
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.math.abs

private const val POSTER_BASE = "https://image.tmdb.org/t/p/w500"
private const val CONTROLS_AUTO_HIDE_MS = 3500L
private const val SEEK_STEP_MS = 10_000L
private const val COLLAPSED_SOURCE_COUNT = 5
private val EMBEDDED_PROGRESS_TOUCH_HEIGHT = 28.dp
private val SPEED_OPTIONS = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)

private val OverlayPanelColor = Color(0xE614161B)
private val OverlayBorder = Color.White.copy(alpha = 0.12f)
private val OverlayScrim = Color.Black.copy(alpha = 0.52f)
private val OverlayDivider = Color.White.copy(alpha = 0.10f)

private val PlayerOverlayColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color(0xFF14161B),
    primaryContainer = Color.White.copy(alpha = 0.22f),
    onPrimaryContainer = Color.White,
    secondaryContainer = Color.White.copy(alpha = 0.10f),
    onSecondaryContainer = Color.White,
    surface = Color(0xFF14161B),
    onSurface = Color.White,
    surfaceVariant = Color.White.copy(alpha = 0.10f),
    onSurfaceVariant = Color.White.copy(alpha = 0.66f),
    background = Color(0xFF14161B),
    onBackground = Color.White,
    outlineVariant = Color.White.copy(alpha = 0.14f),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF3A1D1D),
    onErrorContainer = Color(0xFFFFDAD6),
    tertiaryContainer = Color(0xFF3A3220),
    onTertiaryContainer = Color(0xFFFFE7B8),
    surfaceContainer = Color.White.copy(alpha = 0.08f),
    surfaceContainerLow = Color.White.copy(alpha = 0.05f),
    surfaceContainerHigh = Color.White.copy(alpha = 0.12f),
    surfaceContainerHighest = Color.White.copy(alpha = 0.16f)
)

@Composable
fun PlayerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenSimilarDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.detailState.collectAsState()
    val session by viewModel.playerSession.collectAsState()
    val switchHint by viewModel.switchHint.collectAsState()
    var playerFullscreen by rememberSaveable { mutableStateOf(false) }
    val activeSession = session?.takeIf {
        it.request.mediaType == state.mediaType && it.request.movieId == state.movieId
    }

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val window = activity?.window
    val insetsController = remember(window) {
        window?.let { WindowCompat.getInsetsController(it, it.decorView) }
    }

    val originalOrientation = rememberSaveable {
        activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    val originalLightStatusBars = rememberSaveable {
        insetsController?.isAppearanceLightStatusBars ?: false
    }
    val originalLightNavigationBars = rememberSaveable {
        insetsController?.isAppearanceLightNavigationBars ?: false
    }
    val originalSystemBarsBehavior = rememberSaveable {
        insetsController?.systemBarsBehavior ?: WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
    }
    val originalStatusBarsVisible = rememberSaveable {
        val insets = window?.decorView?.let { ViewCompat.getRootWindowInsets(it) }
        insets?.isVisible(WindowInsetsCompat.Type.statusBars()) ?: true
    }
    val originalNavigationBarsVisible = rememberSaveable {
        val insets = window?.decorView?.let { ViewCompat.getRootWindowInsets(it) }
        insets?.isVisible(WindowInsetsCompat.Type.navigationBars()) ?: true
    }

    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (activity?.isChangingConfigurations != true) {
                activity?.requestedOrientation = originalOrientation
                insetsController?.let { controller ->
                    controller.systemBarsBehavior = originalSystemBarsBehavior
                    if (originalStatusBarsVisible) {
                        controller.show(WindowInsetsCompat.Type.statusBars())
                    } else {
                        controller.hide(WindowInsetsCompat.Type.statusBars())
                    }
                    if (originalNavigationBarsVisible) {
                        controller.show(WindowInsetsCompat.Type.navigationBars())
                    } else {
                        controller.hide(WindowInsetsCompat.Type.navigationBars())
                    }
                    controller.isAppearanceLightStatusBars = originalLightStatusBars
                    controller.isAppearanceLightNavigationBars = originalLightNavigationBars
                }
            }
        }
    }

    LaunchedEffect(activity, playerFullscreen) {
        if (activity != null) {
            activity.requestedOrientation = if (playerFullscreen) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
    }

    LaunchedEffect(insetsController, playerFullscreen) {
        val controller = insetsController ?: return@LaunchedEffect
        if (playerFullscreen) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            controller.isAppearanceLightNavigationBars = originalLightNavigationBars
            controller.show(WindowInsetsCompat.Type.navigationBars())
            controller.hide(WindowInsetsCompat.Type.statusBars())
        }
    }

    BackHandler(enabled = playerFullscreen) {
        playerFullscreen = false
    }
    BackHandler(enabled = !playerFullscreen) {
        onBack()
    }

    LaunchedEffect(activeSession, playerFullscreen) {
        if (activeSession == null && playerFullscreen) {
            playerFullscreen = false
        }
    }

    var cmsSearchRequested by rememberSaveable(state.mediaType, state.movieId) {
        mutableStateOf(false)
    }
    LaunchedEffect(state.mediaType, state.movieId, state.cmsResult, state.isSearchingSources, state.cmsError) {
        if (
            !cmsSearchRequested &&
            state.cmsResult == null &&
            !state.isSearchingSources &&
            state.cmsError == null
        ) {
            cmsSearchRequested = true
            viewModel.retryCmsSearch()
        }
    }

    var similarRequested by rememberSaveable(state.mediaType, state.movieId) {
        mutableStateOf(false)
    }
    LaunchedEffect(state.mediaType, state.movieId, state.similarMovies, state.isLoadingSimilar, state.similarError) {
        if (
            state.mediaType == MediaType.MOVIE &&
            !similarRequested &&
            state.similarMovies.isEmpty() &&
            !state.isLoadingSimilar &&
            state.similarError == null
        ) {
            similarRequested = true
            viewModel.retrySimilar()
        }
    }

    LaunchedEffect(state.mediaType, state.movieId, state.allSources, session) {
        val movieId = state.movieId ?: return@LaunchedEffect
        val currentSession = session
        val hasMatchingSession = currentSession != null &&
            currentSession.request.mediaType == state.mediaType &&
            currentSession.request.movieId == movieId
        if (hasMatchingSession) {
            viewModel.consumeAutoPlayFor(state.mediaType, movieId)
            return@LaunchedEffect
        }

        val sources = state.allSources
        if (sources.isEmpty()) return@LaunchedEffect

        val safeSelected = state.selectedSourceIndex.coerceIn(0, sources.lastIndex)
        val sourceRef = sources.getOrNull(safeSelected)
            ?.takeIf { it.source.episodes.isNotEmpty() }
            ?: sources.firstOrNull { it.source.episodes.isNotEmpty() }
            ?: return@LaunchedEffect

        if (!viewModel.consumeAutoPlayFor(state.mediaType, movieId)) return@LaunchedEffect

        val sourceIndex = sources.indexOf(sourceRef).coerceAtLeast(0)
        val episodes = sourceRef.source.episodes
        val episodeIndex = state.selectedEpisodeIndex.coerceIn(0, episodes.lastIndex)
        viewModel.playEpisode(sourceIndex, episodeIndex)
    }

    var expandedSourceSection by rememberSaveable(state.mediaType, state.movieId) {
        mutableStateOf<String?>(null)
    }

    val density = LocalDensity.current
    val liveStatusBarInset = with(density) {
        WindowInsets.statusBars.getTop(this).toDp()
    }
    var playerStatusBarInset by remember { mutableStateOf(liveStatusBarInset) }
    SideEffect {
        if (
            !playerFullscreen &&
            liveStatusBarInset > 0.dp &&
            liveStatusBarInset != playerStatusBarInset
        ) {
            playerStatusBarInset = liveStatusBarInset
        }
    }

    val handleClosePlayback: () -> Unit = {
        viewModel.clearPlayback()
        if (playerFullscreen) {
            playerFullscreen = false
        }
    }

    val handleExitPlayback: () -> Unit = {
        viewModel.clearPlayback()
        if (playerFullscreen) {
            playerFullscreen = false
        }
        onBack()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val liveVideoHeight = minOf(maxWidth, maxHeight) * 9f / 16f
        var embeddedVideoHeight by remember { mutableStateOf(liveVideoHeight) }
        SideEffect {
            if (!playerFullscreen && embeddedVideoHeight != liveVideoHeight) {
                embeddedVideoHeight = liveVideoHeight
            }
        }

        val videoRegionHeight = playerStatusBarInset + embeddedVideoHeight
        val totalPlayerArea = videoRegionHeight
        val playerListState = remember(state.mediaType, state.movieId) { LazyListState() }

        if (!playerFullscreen) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = totalPlayerArea)
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CinemaSpacing.ScreenH, vertical = 10.dp)
                ) {
                    PlayerTitleBar(
                        state = state,
                        session = activeSession,
                        onPlaySelected = viewModel::playSelectedEpisode
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = CinemaSpacing.ScreenH),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                LazyColumn(
                    state = playerListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "source-header") {
                        PaddedSection {
                            SourceSectionHeader(state = state)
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
                            item(key = "source-accordion") {
                                PaddedSection {
                                    PlayerSourceAccordion(
                                        state = state,
                                        expandedSection = expandedSourceSection,
                                        onExpandSection = { expandedSourceSection = it },
                                        onSelectSource = viewModel::requestSwitchSource,
                                        onEpisodeClick = { sourceIndex, episodeIndex ->
                                            viewModel.playEpisode(sourceIndex, episodeIndex)
                                        },
                                        onSeasonSelect = viewModel::selectTvSeason,
                                        onEpisodeModeSelect = viewModel::selectEpisodeViewMode,
                                        onRetrySearch = viewModel::retryCmsSearch
                                    )
                                }
                            }
                        }
                    }

                    item(key = "similar") {
                        PaddedSection {
                            if (state.mediaType == MediaType.TV) {
                                SimilarTvSection(
                                    state = state,
                                    onTvClick = { tv ->
                                        val sourceTvId = state.movieId
                                        if (sourceTvId != null) {
                                            viewModel.pausePlaybackForNavigation()
                                            if (playerFullscreen) {
                                                playerFullscreen = false
                                            }
                                            viewModel.openSimilarTv(
                                                sourceTvId = sourceTvId,
                                                tv = tv,
                                                scrollIndex = state.detailScrollIndex,
                                                scrollOffset = state.detailScrollOffset
                                            )
                                            onOpenSimilarDetail()
                                        }
                                    }
                                )
                            } else {
                                SimilarSection(
                                    state = state,
                                    onRetry = viewModel::retrySimilar,
                                    onMovieClick = { movie ->
                                        val sourceMovieId = state.movieId
                                        if (sourceMovieId != null) {
                                            viewModel.pausePlaybackForNavigation()
                                            if (playerFullscreen) {
                                                playerFullscreen = false
                                            }
                                            viewModel.openSimilarMovie(
                                                sourceMovieId = sourceMovieId,
                                                movie = movie,
                                                scrollIndex = state.detailScrollIndex,
                                                scrollOffset = state.detailScrollOffset
                                            )
                                            onOpenSimilarDetail()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (activeSession == null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .height(videoRegionHeight)
                        .background(Color.Black)
                        .padding(top = playerStatusBarInset),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (
                            state.isSearchingSources ||
                            (state.cmsResult == null && state.cmsError == null)
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "正在准备片源…",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else if (state.cmsError != null) {
                            Text(
                                text = "片源搜索失败",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "请在下方重试或选择线路",
                                color = Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            Text(
                                text = "在下方选择线路与剧集开始播放",
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        if (activeSession != null) {
            Box(
                modifier = if (playerFullscreen) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .height(videoRegionHeight)
                }
            ) {
                PlayerPane(
                    viewModel = viewModel,
                    session = activeSession,
                    isFullscreen = playerFullscreen,
                    topInset = if (playerFullscreen) 0.dp else playerStatusBarInset,
                    hasOtherSources = state.allSources.size > 1,
                    onToggleFullscreen = {
                        playerFullscreen = !playerFullscreen
                    },
                    onClose = handleClosePlayback,
                    onExitPlayback = handleExitPlayback,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (switchHint != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (playerFullscreen) maxHeight else totalPlayerArea),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.74f),
                    contentColor = Color.White
                ) {
                    Text(
                        text = switchHint.orEmpty(),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

/* ------------------------------ 竖屏片名与片源折叠区 ------------------------------ */

@Composable
private fun PlayerTitleBar(
    state: DetailUiState,
    session: PlayerSession?,
    onPlaySelected: () -> Unit,
    modifier: Modifier = Modifier
) {
    val player = session?.player
    var isPlaying by remember(player) { mutableStateOf(player?.isPlaying == true) }
    DisposableEffect(player) {
        val p = player
        if (p == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }
            }
            p.addListener(listener)
            isPlaying = p.isPlaying
            onDispose { p.removeListener(listener) }
        }
    }

    val episodeName = state.selectedEpisodeName.orEmpty()
    val seasonPrefix = if (state.mediaType == MediaType.TV && state.hasMultipleTvSeasons) {
        if (state.selectedSeasonNumber == 0) "特别篇" else "第${state.selectedSeasonNumber}季"
    } else {
        ""
    }
    val subtitle = listOf(seasonPrefix, episodeName)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.movieTitle.ifBlank { "未命名影片" },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Surface(
            onClick = {
                val p = player
                if (p == null) {
                    onPlaySelected()
                } else if (p.isPlaying) {
                    p.pause()
                } else {
                    if (p.playbackState == Player.STATE_ENDED) {
                        p.seekTo(0L)
                    }
                    p.play()
                }
            },
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "暂停" else "播放",
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isPlaying) "暂停" else "播放",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun PlayerSourceAccordion(
    state: DetailUiState,
    expandedSection: String?,
    onExpandSection: (String?) -> Unit,
    onSelectSource: (Int) -> Unit,
    onEpisodeClick: (Int, Int) -> Unit,
    onSeasonSelect: (Int) -> Unit,
    onEpisodeModeSelect: (EpisodeViewMode) -> Unit,
    onRetrySearch: () -> Unit
) {
    val isTv = state.mediaType == MediaType.TV
    val showSeasons = isTv && state.hasMultipleTvSeasons

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CinemaRadius.Card),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, LocalCinemaColors.current.cardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            PlayerAccordionRow(
                icon = Icons.AutoMirrored.Filled.List,
                title = "选集",
                summary = episodeSummary(state),
                expanded = expandedSection == "episodes",
                onToggle = {
                    onExpandSection(if (expandedSection == "episodes") null else "episodes")
                }
            )
            AnimatedVisibility(
                visible = expandedSection == "episodes",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                ) {
                    EpisodeGridContent(
                        state = state,
                        onEpisodeClick = onEpisodeClick
                    )
                }
            }

            if (showSeasons) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                PlayerAccordionRow(
                    icon = Icons.Outlined.Layers,
                    title = "选季",
                    summary = seasonSummary(state),
                    expanded = expandedSection == "seasons",
                    onToggle = {
                        onExpandSection(if (expandedSection == "seasons") null else "seasons")
                    }
                )
                AnimatedVisibility(
                    visible = expandedSection == "seasons",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                    ) {
                        SeasonOptionsContent(
                            state = state,
                            onSeasonSelect = onSeasonSelect,
                            onEpisodeModeSelect = onEpisodeModeSelect
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 14.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            PlayerAccordionRow(
                icon = Icons.Outlined.SwapHoriz,
                title = "线路",
                summary = sourceSummary(state),
                expanded = expandedSection == "sources",
                onToggle = {
                    onExpandSection(if (expandedSection == "sources") null else "sources")
                }
            )
            AnimatedVisibility(
                visible = expandedSection == "sources",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                ) {
                    SourceGridContent(
                        state = state,
                        onSelectSource = onSelectSource
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 14.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    onClick = onRetrySearch,
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Row(
                        modifier = Modifier
                            .height(30.dp)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "刷新片源",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerAccordionRow(
    icon: ImageVector,
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (summary.isNotBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            contentDescription = if (expanded) "收起" else "展开",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun EpisodeGridContent(
    state: DetailUiState,
    onEpisodeClick: (Int, Int) -> Unit
) {
    val displayedEpisodes = state.displayedEpisodes
    val resolution = state.seasonResolution
    val isTv = state.mediaType == MediaType.TV
    val selectedSourceIndex = state.selectedSourceIndex

    if (displayedEpisodes.isEmpty()) {
        Text(
            text = if (isTv) {
                "当前季未匹配到剧集，可在“选季”切换为“全部”查看原始全集。"
            } else {
                "暂无剧集"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val resolutionMessage = resolution.message?.takeIf {
        it.isNotBlank() && (state.hasMultipleTvSeasons || !resolution.isReliable)
    }
    if (resolutionMessage != null) {
        Text(
            text = resolutionMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
    if (isTv && state.hasMultipleTvSeasons && state.cmsUsedWholeSeriesFallback) {
        Text(
            text = "按季未命中，已回退搜索整剧源",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(6),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 180.dp),
        userScrollEnabled = true
    ) {
        itemsIndexed(
            items = displayedEpisodes,
            key = { _, item -> item.originalIndex }
        ) { displayIndex, indexedEpisode ->
            val episode = indexedEpisode.episode
            val label = if (
                isTv &&
                state.episodeViewMode == EpisodeViewMode.BY_SEASON &&
                resolution.relativeLabels
            ) {
                "第${displayIndex + 1}集"
            } else {
                episode.name.ifBlank { "第${indexedEpisode.originalIndex + 1}集" }
            }
            CompactOptionButton(
                label = label,
                selected = state.selectedEpisodeIndex == indexedEpisode.originalIndex,
                onClick = {
                    onEpisodeClick(selectedSourceIndex, indexedEpisode.originalIndex)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SeasonOptionsContent(
    state: DetailUiState,
    onSeasonSelect: (Int) -> Unit,
    onEpisodeModeSelect: (EpisodeViewMode) -> Unit
) {
    val seasons = state.tvSeasons
    Column(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(items = seasons, key = { it.seasonNumber }) { season ->
                CompactOptionButton(
                    label = if (season.seasonNumber == 0) {
                        "特别篇"
                    } else {
                        "第${season.seasonNumber}季"
                    },
                    selected = state.selectedSeasonNumber == season.seasonNumber,
                    onClick = { onSeasonSelect(season.seasonNumber) },
                    horizontalPadding = 12.dp
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "展示方式",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.weight(1f))
            CompactOptionButton(
                label = "按季",
                selected = state.episodeViewMode == EpisodeViewMode.BY_SEASON,
                onClick = { onEpisodeModeSelect(EpisodeViewMode.BY_SEASON) },
                horizontalPadding = 12.dp
            )
            Spacer(modifier = Modifier.width(6.dp))
            CompactOptionButton(
                label = "全部",
                selected = state.episodeViewMode == EpisodeViewMode.ALL,
                onClick = { onEpisodeModeSelect(EpisodeViewMode.ALL) },
                horizontalPadding = 12.dp
            )
        }

        if (state.isLoadingSeasonDetail) {
            Spacer(modifier = Modifier.height(6.dp))
            SectionLoading("正在加载当前季信息…")
        }
        state.seasonDetailError?.takeIf { it.isNotBlank() }?.let { error ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "季信息加载失败：$error",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun SourceGridContent(
    state: DetailUiState,
    onSelectSource: (Int) -> Unit
) {
    val sources = state.allSources
    val total = sources.size
    var expanded by rememberSaveable(state.mediaType, state.movieId) { mutableStateOf(false) }
    val shouldCollapse = total > COLLAPSED_SOURCE_COUNT
    val selectedOut = state.selectedSourceIndex >= COLLAPSED_SOURCE_COUNT
    val showAll = expanded || !shouldCollapse || selectedOut

    val cells: List<SourceCell> = buildList {
        sources.forEachIndexed { index, ref ->
            if (showAll || index < COLLAPSED_SOURCE_COUNT) {
                add(SourceCell.Source(index, ref))
            }
        }
        if (shouldCollapse && !selectedOut) {
            add(SourceCell.More)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(6),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 180.dp),
            userScrollEnabled = true
        ) {
            gridItems(
                items = cells,
                key = { cell ->
                    when (cell) {
                        is SourceCell.Source -> "src-${cell.index}"
                        SourceCell.More -> "src-more"
                    }
                }
            ) { cell ->
                when (cell) {
                    is SourceCell.Source -> CompactOptionButton(
                        label = "线路 ${cell.index + 1}",
                        selected = state.selectedSourceIndex == cell.index,
                        onClick = { onSelectSource(cell.index) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    SourceCell.More -> CompactOptionButton(
                        label = if (expanded) {
                            "收起"
                        } else {
                            "更多 ${total - COLLAPSED_SOURCE_COUNT}"
                        },
                        selected = false,
                        onClick = { expanded = !expanded },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        state.selectedSourceRef?.let { ref ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${ref.source.name} · ${ref.match.siteHost} · ${ref.source.episodeCount} 集",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactOptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 4.dp
) {
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected },
        shape = RoundedCornerShape(8.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    ) {
        Box(
            modifier = Modifier
                .height(32.dp)
                .padding(horizontal = horizontalPadding),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun episodeSummary(state: DetailUiState): String {
    val episodes = state.displayedEpisodes
    if (episodes.isEmpty()) return "暂无剧集"
    val pos = episodes.indexOfFirst { it.originalIndex == state.selectedEpisodeIndex }
    val cur = if (pos >= 0) "第 ${pos + 1} 集" else "未选择"
    return "$cur · 共 ${episodes.size} 集"
}

private fun seasonSummary(state: DetailUiState): String {
    val cur = if (state.selectedSeasonNumber == 0) {
        "特别篇"
    } else {
        "第 ${state.selectedSeasonNumber} 季"
    }
    val total = state.tvSeasons.size
    return if (total > 0) "$cur · 共 $total 季" else cur
}

private fun sourceSummary(state: DetailUiState): String {
    val total = state.allSources.size
    if (total == 0) return "暂无线路"
    val cur = state.selectedSourceIndex.coerceIn(0, total - 1) + 1
    return "线路 $cur · 共 $total 条"
}

/* ------------------------------ 播放器 ------------------------------ */

@Composable
private fun PlayerPane(
    viewModel: MainViewModel,
    session: PlayerSession,
    isFullscreen: Boolean,
    topInset: Dp,
    hasOtherSources: Boolean,
    onToggleFullscreen: () -> Unit,
    onClose: () -> Unit,
    onExitPlayback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val request = session.request
    val playUrl = session.playUrl
    val exoPlayer = session.player

    val detailState by viewModel.detailState.collectAsState()
    val autoNext by viewModel.autoNextEpisode.collectAsState()
    val longPress2xEnabled by viewModel.longPressSpeed2x.collectAsState()
    val rememberProgress by viewModel.rememberProgress.collectAsState()

    var errorMessage by remember(exoPlayer) { mutableStateOf<String?>(null) }
    var videoWidth by remember(exoPlayer) { mutableIntStateOf(0) }
    var videoHeight by remember(exoPlayer) { mutableIntStateOf(0) }
    var bitrateBps by remember(exoPlayer) { mutableLongStateOf(-1L) }
    var infoExpanded by remember { mutableStateOf(false) }
    var settingsExpanded by remember { mutableStateOf(false) }
    var sourceEpisodeDialogExpanded by remember { mutableStateOf(false) }
    var screenLocked by remember(exoPlayer) { mutableStateOf(false) }
    var currentSpeed by remember(exoPlayer) {
        mutableFloatStateOf(viewModel.playbackSpeed.coerceIn(0.5f, 3f))
    }
    val latestSpeed by rememberUpdatedState(currentSpeed)
    val longPress2xLatest by rememberUpdatedState(longPress2xEnabled)
    val screenLockedLatest by rememberUpdatedState(screenLocked)
    var longPressActive by remember(exoPlayer) { mutableStateOf(false) }

    val invalidUrl = playUrl.isBlank() || !playUrl.startsWith("http", ignoreCase = true)
    if (invalidUrl) {
        Box(
            modifier = modifier
                .background(Color.Black)
                .padding(top = topInset),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "无效的播放地址",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onClose) { Text("返回") }
            }
        }
        return
    }

    var isPlaying by remember(exoPlayer) { mutableStateOf(exoPlayer.isPlaying) }
    var playbackState by remember(exoPlayer) { mutableIntStateOf(exoPlayer.playbackState) }
    var durationMs by remember(exoPlayer) {
        mutableLongStateOf(exoPlayer.duration.coerceAtLeast(0L))
    }
    var positionMs by remember(exoPlayer) {
        mutableLongStateOf(exoPlayer.currentPosition.coerceAtLeast(0L))
    }
    var bufferedPositionMs by remember(exoPlayer) {
        mutableLongStateOf(exoPlayer.bufferedPosition.coerceAtLeast(0L))
    }
    var seekPositionMs by remember(exoPlayer) { mutableStateOf<Long?>(null) }
    var controlsVisible by remember(exoPlayer) { mutableStateOf(true) }
    var controlsTick by remember(exoPlayer) { mutableIntStateOf(0) }

    BackHandler(enabled = infoExpanded) {
        infoExpanded = false
    }
    BackHandler(enabled = settingsExpanded) {
        settingsExpanded = false
    }
    BackHandler(enabled = sourceEpisodeDialogExpanded) {
        sourceEpisodeDialogExpanded = false
    }
    BackHandler(enabled = screenLocked) {
        screenLocked = false
        controlsVisible = true
        controlsTick++
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                if (exoPlayer.isPlaying) {
                    exoPlayer.pause()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(isFullscreen) {
        if (!isFullscreen) {
            screenLocked = false
            sourceEpisodeDialogExpanded = false
        }
    }

    LaunchedEffect(session.loadToken) {
        errorMessage = null
        videoWidth = 0
        videoHeight = 0
        bitrateBps = -1L
        positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
        bufferedPositionMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
        durationMs = exoPlayer.duration.coerceAtLeast(0L)
        seekPositionMs = null
        controlsVisible = true
        infoExpanded = false
        controlsTick++
    }

    LaunchedEffect(exoPlayer, currentSpeed) {
        if (abs(exoPlayer.playbackParameters.speed - currentSpeed) > 0.001f) {
            exoPlayer.setPlaybackSpeed(currentSpeed)
        }
    }

    DisposableEffect(exoPlayer) {
        fun applyVideoInfo(player: Player) {
            val info = extractVideoInfo(player)
            if (info.width > 0 && info.height > 0) {
                videoWidth = info.width
                videoHeight = info.height
            }
            if (info.bitrate > 0L) {
                bitrateBps = info.bitrate
            }
        }

        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                applyVideoInfo(exoPlayer)
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
                if (state == Player.STATE_READY) {
                    applyVideoInfo(exoPlayer)
                    if (exoPlayer.duration > 0L) {
                        durationMs = exoPlayer.duration
                        errorMessage = null
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                errorMessage = error.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "播放失败（${error.errorCodeName}）"
            }
        }

        exoPlayer.addListener(listener)
        isPlaying = exoPlayer.isPlaying
        playbackState = exoPlayer.playbackState
        if (exoPlayer.duration > 0L) {
            durationMs = exoPlayer.duration
        }
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    LaunchedEffect(exoPlayer) {
        while (isActive) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            bufferedPositionMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            val duration = exoPlayer.duration
            if (duration > 0L) {
                durationMs = duration
            }
            delay(500L)
        }
    }

    LaunchedEffect(
        controlsVisible,
        isPlaying,
        controlsTick,
        playbackState,
        errorMessage,
        isFullscreen,
        infoExpanded,
        settingsExpanded,
        sourceEpisodeDialogExpanded,
        seekPositionMs
    ) {
        if (
            controlsVisible &&
            isPlaying &&
            errorMessage == null &&
            seekPositionMs == null &&
            !infoExpanded &&
            !settingsExpanded &&
            !sourceEpisodeDialogExpanded
        ) {
            delay(CONTROLS_AUTO_HIDE_MS)
            controlsVisible = false
        }
    }

    val bitrateText = remember(bitrateBps) {
        if (bitrateBps > 0L) {
            String.format(Locale.US, "%.2f Mbps", bitrateBps / 1_000_000.0)
        } else {
            "码率未知"
        }
    }

    val resolutionText = if (videoWidth > 0 && videoHeight > 0) {
        "$videoWidth × $videoHeight"
    } else {
        "分辨率未知"
    }

    val qualityText = if (videoHeight > 0) qualityLabel(videoHeight) else "画质未知"

    val maxDurationMs = durationMs.coerceAtLeast(0L)
    val displayPositionMs = (seekPositionMs ?: positionMs).coerceIn(0L, maxDurationMs)
    val progressFraction = if (maxDurationMs > 0L) {
        displayPositionMs.toFloat() / maxDurationMs.toFloat()
    } else {
        0f
    }
    val bufferedFraction = if (maxDurationMs > 0L) {
        bufferedPositionMs.toFloat() / maxDurationMs.toFloat()
    } else {
        0f
    }

    val handleSeekPreview: (Float) -> Unit = { fraction ->
        if (maxDurationMs > 0L) {
            seekPositionMs = (fraction * maxDurationMs).toLong()
                .coerceIn(0L, maxDurationMs)
            controlsTick++
        }
    }
    val handleSeekCommit: (Float) -> Unit = { fraction ->
        if (maxDurationMs > 0L) {
            val safeTarget = (fraction * maxDurationMs).toLong()
                .coerceIn(0L, maxDurationMs)
            exoPlayer.seekTo(safeTarget)
            positionMs = safeTarget
            seekPositionMs = null
        }
        controlsTick++
    }
    val handleSeekCancel: () -> Unit = {
        seekPositionMs = null
        controlsTick++
    }

    val seekBy: (Long) -> Unit = { deltaMs ->
        val current = exoPlayer.currentPosition.coerceAtLeast(0L)
        val target = (current + deltaMs).coerceAtLeast(0L).let { candidate ->
            if (durationMs > 0L) candidate.coerceAtMost(durationMs) else candidate
        }
        exoPlayer.seekTo(target)
        positionMs = target
        controlsVisible = true
        controlsTick++
    }

    val togglePlay: () -> Unit = {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else if (playbackState == Player.STATE_ENDED) {
            exoPlayer.seekTo(0L)
            positionMs = 0L
            exoPlayer.play()
        } else {
            exoPlayer.play()
        }
        controlsVisible = true
        controlsTick++
    }

    val toggleLock: () -> Unit = {
        screenLocked = true
        controlsVisible = false
        infoExpanded = false
        settingsExpanded = false
        sourceEpisodeDialogExpanded = false
        controlsTick++
    }

    val displayedEpisodes = detailState.displayedEpisodes
    val currentEpisodePos = displayedEpisodes.indexOfFirst { it.originalIndex == request.episodeIndex }
    val hasPrevEpisode = currentEpisodePos > 0
    val hasNextEpisode = currentEpisodePos >= 0 && currentEpisodePos < displayedEpisodes.lastIndex
    val playPrevEpisode: () -> Unit = {
        if (hasPrevEpisode) {
            val target = displayedEpisodes[currentEpisodePos - 1].originalIndex
            viewModel.playEpisode(request.sourceIndex, target)
        }
    }
    val playNextEpisode: () -> Unit = {
        if (hasNextEpisode) {
            val target = displayedEpisodes[currentEpisodePos + 1].originalIndex
            viewModel.playEpisode(request.sourceIndex, target)
        }
    }

    val playerViewRef = remember { arrayOfNulls<PlayerView>(1) }
    DisposableEffect(Unit) {
        onDispose {
            playerViewRef[0]?.player = null
            playerViewRef[0] = null
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .clipToBounds()
            .padding(top = topInset)
    ) {
        AndroidView(
            factory = { ctx ->
                val view = LayoutInflater.from(ctx)
                    .inflate(R.layout.view_player, null) as PlayerView
                view.apply {
                    setUseController(false)
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    setResizeMode(AspectRatioFrameLayout.RESIZE_MODE_FIT)
                    setKeepContentOnPlayerReset(true)
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    setBackgroundColor(android.graphics.Color.BLACK)
                    setPlayer(exoPlayer)
                }.also { playerViewRef[0] = it }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.setPlayer(exoPlayer)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (!screenLockedLatest) {
                                controlsVisible = !controlsVisible
                                controlsTick++
                                if (!controlsVisible) {
                                    infoExpanded = false
                                }
                            }
                        },
                        onDoubleTap = { offset ->
                            if (!screenLockedLatest) {
                                val left = offset.x < size.width / 2f
                                seekBy(if (left) -SEEK_STEP_MS else SEEK_STEP_MS)
                            }
                        },
                        onLongPress = {
                            if (!screenLockedLatest && longPress2xLatest) {
                                longPressActive = true
                                exoPlayer.setPlaybackSpeed(2f)
                                controlsVisible = true
                                controlsTick++
                            }
                        },
                        onPress = {
                            tryAwaitRelease()
                            if (longPressActive) {
                                longPressActive = false
                                exoPlayer.setPlaybackSpeed(latestSpeed)
                            }
                        }
                    )
                }
        )

        if (!infoExpanded && playbackState == Player.STATE_BUFFERING && errorMessage == null) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(36.dp)
            )
        }

        if (isFullscreen) {
            if (controlsVisible && !infoExpanded && !screenLocked) {
                PlayerTopBar(
                    title = request.movieTitle,
                    infoExpanded = infoExpanded,
                    isFullscreen = true,
                    onBack = onToggleFullscreen,
                    onOpenSourceEpisode = {
                        sourceEpisodeDialogExpanded = true
                        controlsTick++
                    },
                    onToggleInfo = {
                        infoExpanded = !infoExpanded
                        controlsTick++
                    },
                    onToggleSettings = {
                        settingsExpanded = true
                        controlsTick++
                    },
                    onToggleLock = toggleLock,
                    onToggleFullscreen = {
                        onToggleFullscreen()
                        controlsTick++
                    },
                    onInteraction = { controlsTick++ }
                )

                PlayerControlBar(
                    isPlaying = isPlaying,
                    isFullscreen = true,
                    currentPositionMs = displayPositionMs,
                    durationMs = maxDurationMs,
                    progressFraction = progressFraction,
                    bufferedFraction = bufferedFraction,
                    currentSpeed = currentSpeed,
                    isSeeking = seekPositionMs != null,
                    onSeekPreview = handleSeekPreview,
                    onSeekCommit = handleSeekCommit,
                    onSeekCancel = handleSeekCancel,
                    onRewind = { seekBy(-SEEK_STEP_MS) },
                    onPlayPause = togglePlay,
                    onForward = { seekBy(SEEK_STEP_MS) },
                    onSpeedClick = {
                        val next = nextSpeed(currentSpeed)
                        currentSpeed = next
                        viewModel.setPlaybackSpeed(next)
                        controlsTick++
                    },
                    onInteraction = { controlsTick++ },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        } else {
            if (controlsVisible && !infoExpanded && !screenLocked) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onExitPlayback) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = request.movieTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        infoExpanded = true
                        controlsTick++
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "播放信息",
                            tint = Color.White
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatTime(displayPositionMs),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall
                        )
                        PlayerProgressBar(
                            progressFraction = progressFraction,
                            bufferedFraction = bufferedFraction,
                            enabled = maxDurationMs > 0L,
                            isSeeking = seekPositionMs != null,
                            onSeekPreview = handleSeekPreview,
                            onSeekCommit = handleSeekCommit,
                            onSeekCancel = handleSeekCancel,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp),
                            touchHeight = EMBEDDED_PROGRESS_TOUCH_HEIGHT
                        )
                        Text(
                            text = formatTime(maxDurationMs),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = playPrevEpisode,
                            enabled = hasPrevEpisode,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "上一集",
                                tint = Color.White.copy(alpha = if (hasPrevEpisode) 1f else 0.3f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(
                            onClick = togglePlay,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "暂停" else "播放",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        IconButton(
                            onClick = playNextEpisode,
                            enabled = hasNextEpisode,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "下一集",
                                tint = Color.White.copy(alpha = if (hasNextEpisode) 1f else 0.3f),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    val next = nextSpeed(currentSpeed)
                                    currentSpeed = next
                                    viewModel.setPlaybackSpeed(next)
                                    controlsTick++
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = formatSpeed(currentSpeed),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(
                            onClick = {
                                sourceEpisodeDialogExpanded = true
                                controlsTick++
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.List,
                                contentDescription = "选集与换源",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                settingsExpanded = true
                                controlsTick++
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "播放设置",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = toggleLock,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "锁定屏幕",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                onToggleFullscreen()
                                controlsTick++
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fullscreen,
                                contentDescription = "全屏",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!screenLocked && infoExpanded) {
            PlayerInfoOverlay(
                request = request,
                resolutionText = resolutionText,
                qualityText = qualityText,
                bitrateText = bitrateText,
                isFullscreen = isFullscreen,
                onDismiss = {
                    infoExpanded = false
                    controlsTick++
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (!screenLocked && settingsExpanded) {
            PlaybackSettingsOverlay(
                currentSpeed = currentSpeed,
                autoNext = autoNext,
                longPress2x = longPress2xEnabled,
                rememberProgress = rememberProgress,
                isFullscreen = isFullscreen,
                onSelectSpeed = { speed ->
                    currentSpeed = speed
                    viewModel.setPlaybackSpeed(speed)
                },
                onToggleAutoNext = { viewModel.setAutoNextEpisode(it) },
                onToggleLongPress = { viewModel.setLongPressSpeed2x(it) },
                onToggleRemember = { viewModel.setRememberProgress(it) },
                onDismiss = {
                    settingsExpanded = false
                    controlsTick++
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (!screenLocked && sourceEpisodeDialogExpanded) {
            FullscreenSourceEpisodeOverlay(
                state = detailState,
                isFullscreen = isFullscreen,
                onSelectSource = viewModel::selectSource,
                onEpisodeClick = { sourceIndex, episodeIndex ->
                    viewModel.playEpisode(sourceIndex, episodeIndex)
                    sourceEpisodeDialogExpanded = false
                    controlsTick++
                },
                onSeasonSelect = viewModel::selectTvSeason,
                onEpisodeModeSelect = viewModel::selectEpisodeViewMode,
                onRetrySearch = viewModel::retryCmsSearch,
                onDismiss = {
                    sourceEpisodeDialogExpanded = false
                    controlsTick++
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (screenLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable {
                        screenLocked = false
                        controlsVisible = true
                        controlsTick++
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.LockOpen,
                    contentDescription = "解锁",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        val currentError = errorMessage
        if (currentError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = currentError,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onClose) {
                                Text("返回换线路")
                            }
                            if (hasOtherSources) {
                                TextButton(onClick = {
                                    errorMessage = null
                                    viewModel.playNextSource()
                                }) {
                                    Text("下一线路")
                                }
                            }
                            Button(
                                onClick = {
                                    errorMessage = null
                                    bitrateBps = -1L
                                    videoWidth = 0
                                    videoHeight = 0
                                    viewModel.retryPlayback()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("重试")
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ------------------------------ 播放器内浮层 ------------------------------ */

@Composable
private fun FullscreenSourceEpisodeOverlay(
    state: DetailUiState,
    isFullscreen: Boolean,
    onSelectSource: (Int) -> Unit,
    onEpisodeClick: (Int, Int) -> Unit,
    onSeasonSelect: (Int) -> Unit,
    onEpisodeModeSelect: (EpisodeViewMode) -> Unit,
    onRetrySearch: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    MaterialTheme(colorScheme = PlayerOverlayColorScheme) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(OverlayScrim)
                .pointerInput(Unit) {
                    detectTapGestures { onDismiss() }
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = (if (isFullscreen) {
                    Modifier
                        .fillMaxWidth(0.86f)
                        .fillMaxHeight(0.88f)
                } else {
                    Modifier
                        .fillMaxWidth(0.94f)
                        .fillMaxHeight(0.96f)
                })
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { },
                shape = RoundedCornerShape(18.dp),
                color = OverlayPanelColor,
                contentColor = Color.White,
                border = BorderStroke(1.dp, OverlayBorder)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "选集与换源",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.95f),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "关闭",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = OverlayDivider)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        when {
                            state.isSearchingSources -> {
                                LoadingCard("正在聚合搜索采集站…")
                            }

                            state.cmsError != null -> {
                                ErrorCard(
                                    message = state.cmsError.orEmpty(),
                                    actionLabel = "重新搜索",
                                    onAction = onRetrySearch
                                )
                            }

                            state.matches.isEmpty() -> {
                                InfoCard(
                                    title = "没有找到可用线路",
                                    message = buildString {
                                        append("采集站未匹配到「")
                                        append(state.movieTitle)
                                        state.movieYear?.let { append(" ($it)") }
                                        append("」的片源。")
                                    },
                                    tone = InfoTone.Neutral
                                )
                            }

                            else -> {
                                SourceSelector(state = state, onSelect = onSelectSource)
                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = OverlayDivider)
                                Spacer(modifier = Modifier.height(12.dp))
                                EpisodeSelector(
                                    state = state,
                                    onEpisodeClick = onEpisodeClick,
                                    onSeasonSelect = onSeasonSelect,
                                    onEpisodeModeSelect = onEpisodeModeSelect
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackSettingsOverlay(
    currentSpeed: Float,
    autoNext: Boolean,
    longPress2x: Boolean,
    rememberProgress: Boolean,
    isFullscreen: Boolean,
    onSelectSpeed: (Float) -> Unit,
    onToggleAutoNext: (Boolean) -> Unit,
    onToggleLongPress: (Boolean) -> Unit,
    onToggleRemember: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    MaterialTheme(colorScheme = PlayerOverlayColorScheme) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(OverlayScrim)
                .pointerInput(Unit) {
                    detectTapGestures { onDismiss() }
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = (if (isFullscreen) {
                    Modifier
                        .fillMaxWidth(0.5f)
                        .heightIn(max = 420.dp)
                } else {
                    Modifier
                        .fillMaxWidth(0.92f)
                        .fillMaxHeight(0.96f)
                })
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { },
                shape = RoundedCornerShape(18.dp),
                color = OverlayPanelColor,
                contentColor = Color.White,
                border = BorderStroke(1.dp, OverlayBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "播放设置",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.95f)
                    )

                    Text(
                        text = "倍速",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SPEED_OPTIONS.forEach { speed ->
                            val selected = speed == currentSpeed
                            Surface(
                                onClick = { onSelectSpeed(speed) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                contentColor = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Box(
                                    modifier = Modifier.height(36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = formatSpeed(speed),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    SettingSwitchRow(
                        label = "自动下一集",
                        checked = autoNext,
                        onCheckedChange = onToggleAutoNext
                    )
                    SettingSwitchRow(
                        label = "长按 2x 倍速",
                        checked = longPress2x,
                        onCheckedChange = onToggleLongPress
                    )
                    SettingSwitchRow(
                        label = "记住播放进度",
                        checked = rememberProgress,
                        onCheckedChange = onToggleRemember
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("关闭")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

/* ------------------------------ 控制层与信息面板 ------------------------------ */

@Composable
private fun PlayerTopBar(
    title: String,
    infoExpanded: Boolean,
    isFullscreen: Boolean,
    onBack: () -> Unit,
    onOpenSourceEpisode: () -> Unit,
    onToggleInfo: () -> Unit,
    onToggleSettings: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onInteraction: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.65f),
                        Color.Transparent
                    )
                )
            )
            .then(if (isFullscreen) Modifier.statusBarsPadding() else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onInteraction() }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "返回",
                tint = Color.White
            )
        }

        Text(
            text = title,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        IconButton(onClick = onOpenSourceEpisode) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.List,
                contentDescription = "选集与换源",
                tint = Color.White
            )
        }

        IconButton(onClick = onToggleInfo) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = if (infoExpanded) "收起播放信息" else "播放信息",
                tint = Color.White
            )
        }

        IconButton(onClick = onToggleSettings) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "播放设置",
                tint = Color.White
            )
        }

        IconButton(onClick = onToggleLock) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "锁定屏幕",
                tint = Color.White
            )
        }

        IconButton(onClick = onToggleFullscreen) {
            Icon(
                imageVector = if (isFullscreen) {
                    Icons.Filled.FullscreenExit
                } else {
                    Icons.Filled.Fullscreen
                },
                contentDescription = if (isFullscreen) "退出全屏" else "全屏",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun PlayerControlBar(
    isPlaying: Boolean,
    isFullscreen: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    progressFraction: Float,
    bufferedFraction: Float,
    currentSpeed: Float,
    isSeeking: Boolean,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    onSeekCancel: () -> Unit,
    onRewind: () -> Unit,
    onPlayPause: () -> Unit,
    onForward: () -> Unit,
    onSpeedClick: () -> Unit,
    onInteraction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) { onInteraction() }
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    IconButton(
                        onClick = onRewind,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay10,
                            contentDescription = "快退10秒",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.22f),
                                shape = CircleShape
                            )
                            .clickable(onClick = onPlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "暂停" else "播放",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onForward,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forward10,
                            contentDescription = "快进10秒",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onSpeedClick)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = formatSpeed(currentSpeed),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatTime(currentPositionMs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(end = 8.dp)
                )
                PlayerProgressBar(
                    progressFraction = progressFraction,
                    bufferedFraction = bufferedFraction,
                    enabled = durationMs > 0L,
                    isSeeking = isSeeking,
                    onSeekPreview = onSeekPreview,
                    onSeekCommit = onSeekCommit,
                    onSeekCancel = onSeekCancel,
                    modifier = Modifier.weight(1f),
                    touchHeight = 24.dp,
                    centerLine = true
                )
                Text(
                    text = formatTime(durationMs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun PlayerProgressBar(
    progressFraction: Float,
    bufferedFraction: Float,
    enabled: Boolean,
    isSeeking: Boolean,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    onSeekCancel: () -> Unit,
    modifier: Modifier = Modifier,
    touchHeight: Dp = 28.dp,
    centerLine: Boolean = false
) {
    val playedColor = Color(0xFFF5F7FA)
    val bufferedColor = Color.White.copy(alpha = 0.42f)
    val trackColor = Color.White.copy(alpha = 0.22f)
    val currentOnSeekPreview by rememberUpdatedState(onSeekPreview)
    val currentOnSeekCommit by rememberUpdatedState(onSeekCommit)
    val currentOnSeekCancel by rememberUpdatedState(onSeekCancel)

    Canvas(
        modifier = modifier
            .height(touchHeight)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val width = size.width.toFloat()
                    if (width <= 0f) return@awaitEachGesture

                    fun fractionAt(x: Float): Float = (x / width).coerceIn(0f, 1f)

                    down.consume()
                    var lastFraction = fractionAt(down.position.x)
                    currentOnSeekPreview(lastFraction)
                    var committed = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        lastFraction = fractionAt(change.position.x)
                        currentOnSeekPreview(lastFraction)
                        if (!change.pressed) {
                            currentOnSeekCommit(lastFraction)
                            committed = true
                            break
                        }
                    }

                    if (!committed) {
                        currentOnSeekCancel()
                    }
                }
            }
    ) {
        val lineHeight = 5.dp.toPx()
        val lineTop = if (centerLine) {
            (size.height - lineHeight) / 2f
        } else {
            size.height - lineHeight
        }
        val radius = CornerRadius(lineHeight / 2f, lineHeight / 2f)

        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, lineTop),
            size = Size(size.width, lineHeight),
            cornerRadius = radius
        )

        val buffered = bufferedFraction.coerceIn(0f, 1f)
        if (buffered > 0f) {
            drawRoundRect(
                color = bufferedColor,
                topLeft = Offset(0f, lineTop),
                size = Size(size.width * buffered, lineHeight),
                cornerRadius = radius
            )
        }

        val played = progressFraction.coerceIn(0f, 1f)
        if (played > 0f) {
            drawRoundRect(
                color = playedColor,
                topLeft = Offset(0f, lineTop),
                size = Size(size.width * played, lineHeight),
                cornerRadius = radius
            )
        }

        if (enabled) {
            val centerY = lineTop + lineHeight / 2f
            val centerX = size.width * played
            val thumbRadius = if (isSeeking) 8.dp.toPx() else 6.dp.toPx()
            if (isSeeking) {
                drawCircle(
                    color = playedColor.copy(alpha = 0.25f),
                    radius = 14.dp.toPx(),
                    center = Offset(centerX, centerY)
                )
            }
            drawCircle(
                color = playedColor,
                radius = thumbRadius,
                center = Offset(centerX, centerY)
            )
        }
    }
}

@Composable
private fun PlayerInfoOverlay(
    request: PlaybackRequest,
    resolutionText: String,
    qualityText: String,
    bitrateText: String,
    isFullscreen: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val interactionSource = remember { MutableInteractionSource() }

    MaterialTheme(colorScheme = PlayerOverlayColorScheme) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(OverlayScrim)
                .pointerInput(Unit) {
                    detectTapGestures { onDismiss() }
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = (if (isFullscreen) {
                    Modifier.fillMaxWidth(0.78f)
                } else {
                    Modifier.fillMaxSize()
                })
                    .padding(if (isFullscreen) 16.dp else 8.dp)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { },
                shape = RoundedCornerShape(if (isFullscreen) 18.dp else 14.dp),
                color = OverlayPanelColor,
                contentColor = Color.White,
                border = BorderStroke(1.dp, OverlayBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isFullscreen) {
                                Modifier
                            } else {
                                Modifier.verticalScroll(scrollState)
                            }
                        )
                        .padding(
                            horizontal = if (isFullscreen) 16.dp else 12.dp,
                            vertical = if (isFullscreen) 12.dp else 10.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (isFullscreen) 6.dp else 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "播放信息",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.95f),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "关闭播放信息",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    InfoRow("分辨率", "$resolutionText · $qualityText")
                    InfoRow("码率", bitrateText)
                    InfoRow("线路", request.sourceName)
                    InfoRow("站点", request.siteHost)
                    InfoRow("剧集", request.episodeName)
                    InfoRow("地址", request.url, maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, maxLines: Int = 1) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.60f),
            modifier = Modifier.width(52.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.weight(1f),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/* ------------------------------ 片源区域（全屏浮层复用） ------------------------------ */

@Composable
private fun SourceSectionHeader(
    state: DetailUiState
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("片源线路")
            Spacer(modifier = Modifier.width(8.dp))
            if (state.isSearchingSources) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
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

private sealed interface SourceCell {
    data class Source(val index: Int, val ref: CmsSourceRef) : SourceCell
    object More : SourceCell
}

@Composable
private fun SourceSelector(
    state: DetailUiState,
    onSelect: (Int) -> Unit
) {
    val sources: List<CmsSourceRef> = state.allSources
    val total = sources.size
    var expanded by rememberSaveable(state.mediaType, state.movieId) { mutableStateOf(false) }
    val shouldCollapse = total > COLLAPSED_SOURCE_COUNT
    val selectedOutOfCollapsed = state.selectedSourceIndex >= COLLAPSED_SOURCE_COUNT
    val showAll = expanded || !shouldCollapse || selectedOutOfCollapsed

    val cells: List<SourceCell> = buildList {
        sources.forEachIndexed { index, ref ->
            if (showAll || index < COLLAPSED_SOURCE_COUNT) {
                add(SourceCell.Source(index, ref))
            }
        }
        if (shouldCollapse && !selectedOutOfCollapsed) {
            add(SourceCell.More)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "选择线路",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "共 $total 条",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            cells.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { cell ->
                        when (cell) {
                            is SourceCell.Source -> SourceLineButton(
                                label = "线路 ${cell.index + 1}",
                                isSelected = state.selectedSourceIndex == cell.index,
                                onClick = { onSelect(cell.index) },
                                modifier = Modifier.weight(1f)
                            )
                            SourceCell.More -> SourceLineButton(
                                label = if (expanded) "收起" else "更多 ${total - COLLAPSED_SOURCE_COUNT}",
                                isSelected = false,
                                onClick = { expanded = !expanded },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    repeat(3 - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = isSelected },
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
                .padding(horizontal = 10.dp),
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
    onEpisodeClick: (Int, Int) -> Unit,
    onSeasonSelect: (Int) -> Unit,
    onEpisodeModeSelect: (EpisodeViewMode) -> Unit
) {
    val selectedSourceIndex = state.selectedSourceIndex
    val ref = state.selectedSourceRef
    val isTv = state.mediaType == MediaType.TV
    val seasons = state.tvSeasons
    val displayedEpisodes = state.displayedEpisodes
    val originalEpisodes = ref?.source?.episodes.orEmpty()
    val hasDisplayed = displayedEpisodes.isNotEmpty()
    val resolution = state.seasonResolution

    Column(modifier = Modifier.fillMaxWidth()) {
        if (isTv && state.hasMultipleTvSeasons) {
            Text(
                text = "选择季",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(items = seasons, key = { it.seasonNumber }) { season ->
                    SourceLineButton(
                        label = if (season.seasonNumber == 0) {
                            "特别篇"
                        } else {
                            "第${season.seasonNumber}季"
                        },
                        isSelected = state.selectedSeasonNumber == season.seasonNumber,
                        onClick = { onSeasonSelect(season.seasonNumber) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (isTv) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "展示方式",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.weight(1f))
                SourceLineButton(
                    label = "按季",
                    isSelected = state.episodeViewMode == EpisodeViewMode.BY_SEASON,
                    onClick = { onEpisodeModeSelect(EpisodeViewMode.BY_SEASON) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                SourceLineButton(
                    label = "全部",
                    isSelected = state.episodeViewMode == EpisodeViewMode.ALL,
                    onClick = { onEpisodeModeSelect(EpisodeViewMode.ALL) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (state.isLoadingSeasonDetail) {
                SectionLoading("正在加载当前季信息…")
            }
            state.seasonDetailError?.takeIf { it.isNotBlank() }?.let { error ->
                Text(
                    text = "季信息加载失败：$error",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            resolution.message?.takeIf {
                it.isNotBlank() && (state.hasMultipleTvSeasons || !resolution.isReliable)
            }?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.hasMultipleTvSeasons && state.cmsUsedWholeSeriesFallback) {
                Text(
                    text = "按季未命中，已回退搜索整剧源",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "剧集",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = if (hasDisplayed) "共 ${displayedEpisodes.size} 集" else "暂无剧集",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (hasDisplayed) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "点击剧集直接播放",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (hasDisplayed) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                userScrollEnabled = true
            ) {
                itemsIndexed(
                    items = displayedEpisodes,
                    key = { _, item -> item.originalIndex }
                ) { displayIndex, indexedEpisode ->
                    val episode = indexedEpisode.episode
                    val label = if (
                        isTv &&
                        state.episodeViewMode == EpisodeViewMode.BY_SEASON &&
                        resolution.relativeLabels
                    ) {
                        "第${displayIndex + 1}集"
                    } else {
                        episode.name.ifBlank { "第${indexedEpisode.originalIndex + 1}集" }
                    }
                    EpisodeButton(
                        label = label,
                        isSelected = state.selectedEpisodeIndex == indexedEpisode.originalIndex,
                        onClick = {
                            onEpisodeClick(selectedSourceIndex, indexedEpisode.originalIndex)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else if (isTv && originalEpisodes.isNotEmpty()) {
            Text(
                text = "当前季未匹配到剧集，可切换“全部”查看原始全集。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (ref != null && hasDisplayed) {
            Spacer(modifier = Modifier.height(12.dp))
            val selectedIndexed = displayedEpisodes.firstOrNull {
                it.originalIndex == state.selectedEpisodeIndex
            } ?: displayedEpisodes.first()
            val episode = selectedIndexed.episode
            Button(
                onClick = {
                    onEpisodeClick(selectedSourceIndex, selectedIndexed.originalIndex)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("播放 ${episode.name.ifBlank { "第${selectedIndexed.originalIndex + 1}集" }}")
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

/* ------------------------------ 相似剧集 ------------------------------ */

@Composable
private fun SimilarTvSection(
    state: DetailUiState,
    onTvClick: (TmdbTvSummary) -> Unit
) {
    val shows = remember(state.similarTv, state.movieId) {
        state.similarTv.filter { show ->
            show.id != state.movieId && show.id > 0 && show.isReleased
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle("相似剧集")

        Spacer(modifier = Modifier.height(10.dp))

        if (shows.isEmpty()) {
            Text(
                text = "暂无相似剧集",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                shows.forEachIndexed { index, show ->
                    item(key = "similar-tv-$index-${show.id}") {
                        SimilarTvCard(
                            show = show,
                            onClick = { onTvClick(show) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SimilarTvCard(
    show: TmdbTvSummary,
    onClick: () -> Unit
) {
    val extraColors = LocalCinemaColors.current

    Column(
        modifier = Modifier
            .width(112.dp)
            .clickable(onClick = onClick)
    ) {
        RemoteImage(
            path = show.posterPath,
            baseUrl = POSTER_BASE,
            contentDescription = show.name,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 16f)
                .clip(RoundedCornerShape(10.dp)),
            placeholderIcon = Icons.Outlined.Movie,
            iconSize = 28.dp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = show.name.ifBlank { show.originalName }.ifBlank { "未命名剧集" },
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
                text = if (show.voteAverage > 0.0) {
                    String.format(Locale.US, "%.1f", show.voteAverage)
                } else {
                    "暂无评分"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/* ------------------------------ 解析与工具 ------------------------------ */

private data class VideoInfo(
    val width: Int,
    val height: Int,
    val bitrate: Long
)

private fun extractVideoInfo(player: Player): VideoInfo {
    var width = 0
    var height = 0
    var bitrate = -1L

    runCatching {
        val groups = player.currentTracks.groups
        for (group in groups) {
            if (group.type != C.TRACK_TYPE_VIDEO) continue
            for (index in 0 until group.length) {
                val format: Format = group.getTrackFormat(index)
                if (format.width > 0 && format.height > 0) {
                    width = format.width
                    height = format.height
                }
                if (format.bitrate > 0) {
                    bitrate = format.bitrate.toLong()
                }
                if (width > 0 && bitrate > 0L) break
            }
            if (width > 0 && bitrate > 0L) break
        }
    }

    if (width <= 0 || height <= 0) {
        val size = player.videoSize
        if (size.width > 0 && size.height > 0) {
            width = size.width
            height = size.height
        }
    }

    return VideoInfo(width = width, height = height, bitrate = bitrate)
}

private fun qualityLabel(height: Int): String = when {
    height >= 2000 -> "4K"
    height >= 1400 -> "2K"
    height >= 1000 -> "1080P"
    height >= 700 -> "720P"
    height >= 460 -> "480P"
    height >= 340 -> "360P"
    height > 0 -> "${height}P"
    else -> "画质未知"
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private fun nextSpeed(current: Float): Float {
    val idx = SPEED_OPTIONS.indexOfFirst { it == current }
    return SPEED_OPTIONS[(idx + 1) % SPEED_OPTIONS.size]
}

private fun formatSpeed(speed: Float): String = when (speed) {
    0.75f -> "0.75x"
    1f -> "1x"
    1.25f -> "1.25x"
    1.5f -> "1.5x"
    2f -> "2x"
    else -> String.format(Locale.US, "%.2fx", speed)
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
