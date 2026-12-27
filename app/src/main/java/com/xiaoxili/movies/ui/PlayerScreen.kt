package com.xiaoxili.movies.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
private val EMBEDDED_PROGRESS_TOUCH_HEIGHT = 28.dp
private val SPEED_OPTIONS = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)

private val SheetSurfaceColor = Color(0xFF202124)
private val SheetSubSurfaceColor = Color(0xFF1B1C20)
private val SheetButtonColor = Color(0xFF34353A)
private val SheetAccentColor = Color(0xFF92E3B2)
private val SheetAccentContentColor = Color(0xFF102217)
private val SheetSelectedRowColor = Color(0xFF2B3B34)
private val SheetScrimColor = Color.Black.copy(alpha = 0.42f)
private val SheetDividerColor = Color.White.copy(alpha = 0.08f)
private val OverlayPanelColor = Color(0xE614161B)
private val OverlayBorder = Color.White.copy(alpha = 0.12f)

private val InfoLabelColor = Color.White.copy(alpha = 0.60f)
private val InfoValueColor = Color.White.copy(alpha = 0.94f)
private val InfoUnknownColor = Color.White.copy(alpha = 0.45f)

private val PlayerOverlayColorScheme = darkColorScheme(
    primary = SheetAccentColor,
    onPrimary = SheetAccentContentColor,
    primaryContainer = SheetSelectedRowColor,
    onPrimaryContainer = SheetAccentColor,
    secondaryContainer = SheetButtonColor,
    onSecondaryContainer = Color.White,
    surface = SheetSurfaceColor,
    onSurface = Color.White,
    surfaceVariant = SheetButtonColor,
    onSurfaceVariant = Color.White.copy(alpha = 0.64f),
    background = Color(0xFF14161B),
    onBackground = Color.White,
    outlineVariant = SheetDividerColor,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF3A1D1D),
    onErrorContainer = Color(0xFFFFDAD6),
    tertiaryContainer = Color(0xFF3A3220),
    onTertiaryContainer = Color(0xFFFFE7B8),
    surfaceContainer = SheetButtonColor,
    surfaceContainerLow = Color(0xFF2A2B30),
    surfaceContainerHigh = Color(0xFF3C3D43),
    surfaceContainerHighest = Color(0xFF46474F)
)

private data class PlayerMediaInfo(
    val width: Int = 0,
    val height: Int = 0,
    val bitrate: Long = -1L,
    val audioText: String = "未知"
)

private enum class PlayerSheet {
    NONE,
    SOURCE,
    SPEED,
    RESIZE,
    SETTINGS,
    INFO
}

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
    val autoNext by viewModel.autoNextEpisode.collectAsState()
    val longPress2xEnabled by viewModel.longPressSpeed2x.collectAsState()
    val rememberProgress by viewModel.rememberProgress.collectAsState()

    var playerFullscreen by rememberSaveable { mutableStateOf(false) }
    val activeSession = session?.takeIf {
        it.request.mediaType == state.mediaType && it.request.movieId == state.movieId
    }

    var activeSheet by rememberSaveable { mutableStateOf(PlayerSheet.NONE) }
    var sourceFoldInitiallyExpanded by rememberSaveable { mutableStateOf(false) }
    var playerResizeMode by rememberSaveable {
        mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT)
    }
    var isPlayerLocked by remember { mutableStateOf(false) }
    var currentSpeed by remember {
        mutableFloatStateOf(viewModel.playbackSpeed.coerceIn(0.5f, 3f))
    }
    var mediaInfo by remember { mutableStateOf(PlayerMediaInfo()) }

    val closeAllPlayerSheets: () -> Unit = {
        activeSheet = PlayerSheet.NONE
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

    BackHandler(enabled = activeSheet != PlayerSheet.NONE) {
        closeAllPlayerSheets()
    }
    BackHandler(
        enabled = playerFullscreen &&
            activeSheet == PlayerSheet.NONE
    ) {
        playerFullscreen = false
    }
    BackHandler(
        enabled = !playerFullscreen &&
            activeSheet == PlayerSheet.NONE
    ) {
        onBack()
    }

    LaunchedEffect(activeSession) {
        if (activeSession == null) {
            closeAllPlayerSheets()
            isPlayerLocked = false
            mediaInfo = PlayerMediaInfo()
            if (playerFullscreen) {
                playerFullscreen = false
            }
        }
    }

    LaunchedEffect(state.mediaType, state.movieId) {
        closeAllPlayerSheets()
        isPlayerLocked = false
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
    LaunchedEffect(
        state.mediaType,
        state.movieId,
        state.similarMovies,
        state.similarTv,
        state.isLoadingSimilar,
        state.similarError
    ) {
        if (similarRequested) return@LaunchedEffect
        val hasNoSimilar = when (state.mediaType) {
            MediaType.MOVIE -> state.similarMovies.isEmpty()
            MediaType.TV -> state.similarTv.isEmpty()
            else -> false
        }
        if (hasNoSimilar && !state.isLoadingSimilar && state.similarError == null) {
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
        closeAllPlayerSheets()
        viewModel.clearPlayback()
        if (playerFullscreen) {
            playerFullscreen = false
        }
    }

    val handleExitPlayback: () -> Unit = {
        closeAllPlayerSheets()
        viewModel.clearPlayback()
        if (playerFullscreen) {
            playerFullscreen = false
        }
        onBack()
    }

    val updateSpeed: (Float) -> Unit = { speed ->
        currentSpeed = speed
        viewModel.setPlaybackSpeed(speed)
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
                        .padding(horizontal = CinemaSpacing.ScreenH, vertical = 12.dp)
                ) {
                    PlayerTitleBar(state = state)
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = CinemaSpacing.ScreenH),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
                LazyColumn(
                    state = playerListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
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
                            item(key = "source-panel") {
                                PaddedSection {
                                    PlayerSourcePanel(
                                        state = state,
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
                                    onRetry = viewModel::retrySimilar,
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
                    resizeMode = playerResizeMode,
                    currentSpeed = currentSpeed,
                    sheetsVisible = activeSheet != PlayerSheet.NONE,
                    onSpeedChange = updateSpeed,
                    onMediaInfoChanged = { mediaInfo = it },
                    onToggleFullscreen = {
                        playerFullscreen = !playerFullscreen
                    },
                    onOpenInfo = {
                        activeSheet = PlayerSheet.INFO
                    },
                    onOpenSpeed = {
                        activeSheet = PlayerSheet.SPEED
                    },
                    onOpenResize = {
                        activeSheet = PlayerSheet.RESIZE
                    },
                    onOpenSettings = {
                        activeSheet = PlayerSheet.SETTINGS
                    },
                    onOpenSourceEpisode = { openSources ->
                        sourceFoldInitiallyExpanded = openSources
                        activeSheet = PlayerSheet.SOURCE
                    },
                    onLockStateChanged = { locked ->
                        isPlayerLocked = locked
                        if (locked) {
                            closeAllPlayerSheets()
                        }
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

        if (activeSession != null && !isPlayerLocked) {
            AnimatedVisibility(
                visible = activeSheet != PlayerSheet.NONE,
                enter = fadeIn(animationSpec = tween(180)),
                exit = fadeOut(animationSpec = tween(160)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SheetScrimColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { closeAllPlayerSheets() }
                )
            }

            val slideIn = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = tween(220)
            )
            val slideOut = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = tween(180)
            )

            AnimatedVisibility(
                visible = activeSheet == PlayerSheet.SOURCE,
                enter = slideIn,
                exit = slideOut,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                SourceEpisodeSheet(
                    state = state,
                    isFullscreen = playerFullscreen,
                    sourceFoldInitiallyExpanded = sourceFoldInitiallyExpanded,
                    onSelectSource = viewModel::selectSource,
                    onEpisodeClick = { sourceIndex, episodeIndex ->
                        viewModel.playEpisode(sourceIndex, episodeIndex)
                        activeSheet = PlayerSheet.NONE
                    },
                    onSeasonSelect = viewModel::selectTvSeason,
                    onEpisodeModeSelect = viewModel::selectEpisodeViewMode,
                    onRetrySearch = viewModel::retryCmsSearch,
                    onDismiss = { activeSheet = PlayerSheet.NONE }
                )
            }

            AnimatedVisibility(
                visible = activeSheet == PlayerSheet.SPEED,
                enter = slideIn,
                exit = slideOut,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                PlayerSpeedSheet(
                    isFullscreen = playerFullscreen,
                    currentSpeed = currentSpeed,
                    onSelectSpeed = updateSpeed,
                    onDismiss = { activeSheet = PlayerSheet.NONE }
                )
            }

            AnimatedVisibility(
                visible = activeSheet == PlayerSheet.RESIZE,
                enter = slideIn,
                exit = slideOut,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                PlayerResizeSheet(
                    isFullscreen = playerFullscreen,
                    resizeMode = playerResizeMode,
                    onSelectResizeMode = { playerResizeMode = it },
                    onDismiss = { activeSheet = PlayerSheet.NONE }
                )
            }

            AnimatedVisibility(
                visible = activeSheet == PlayerSheet.SETTINGS,
                enter = slideIn,
                exit = slideOut,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                PlayerSettingsSheet(
                    isFullscreen = playerFullscreen,
                    autoNext = autoNext,
                    longPress2x = longPress2xEnabled,
                    rememberProgress = rememberProgress,
                    onToggleAutoNext = { viewModel.setAutoNextEpisode(it) },
                    onToggleLongPress = { viewModel.setLongPressSpeed2x(it) },
                    onToggleRemember = { viewModel.setRememberProgress(it) },
                    onDismiss = { activeSheet = PlayerSheet.NONE }
                )
            }

            AnimatedVisibility(
                visible = activeSheet == PlayerSheet.INFO,
                enter = slideIn,
                exit = slideOut,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                val playbackRequest = activeSession?.request
                if (playbackRequest != null) {
                    PlayerInfoSheet(
                        request = playbackRequest,
                        mediaInfo = mediaInfo,
                        isFullscreen = playerFullscreen,
                        onDismiss = { activeSheet = PlayerSheet.NONE }
                    )
                }
            }
        }
    }
}

/* ------------------------------ 右侧抽屉公共容器 ------------------------------ */

@Composable
private fun PlayerRightSheetSurface(
    isFullscreen: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxHeight()) {
        val sheetWidth = if (isFullscreen) {
            minOf(maxWidth * 0.42f, 400.dp)
        } else {
            minOf(maxWidth * 0.86f, 360.dp)
        }
        Surface(
            modifier = Modifier
                .width(sheetWidth)
                .fillMaxHeight(),
            shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
            color = SheetSurfaceColor,
            contentColor = Color.White,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
            shadowElevation = 8.dp
        ) {
            MaterialTheme(colorScheme = PlayerOverlayColorScheme) {
                content()
            }
        }
    }
}

@Composable
private fun SheetHeader(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    actions: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
        if (actions != null) {
            Spacer(modifier = Modifier.width(8.dp))
            actions()
        }
        Spacer(modifier = Modifier.width(4.dp))
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "关闭",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/* ------------------------------ 选集 + 左侧折叠线路抽屉（全屏使用） ------------------------------ */

@Composable
private fun SourceEpisodeSheet(
    state: DetailUiState,
    isFullscreen: Boolean,
    sourceFoldInitiallyExpanded: Boolean,
    onSelectSource: (Int) -> Unit,
    onEpisodeClick: (Int, Int) -> Unit,
    onSeasonSelect: (Int) -> Unit,
    onEpisodeModeSelect: (EpisodeViewMode) -> Unit,
    onRetrySearch: () -> Unit,
    onDismiss: () -> Unit
) {
    var sourceFoldExpanded by rememberSaveable(
        state.mediaType,
        state.movieId,
        sourceFoldInitiallyExpanded
    ) {
        mutableStateOf(sourceFoldInitiallyExpanded)
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxHeight(),
        contentAlignment = Alignment.CenterEnd
    ) {
        val maxSheetWidth = minOf(
            maxWidth * 0.94f,
            if (isFullscreen) 780.dp else 520.dp
        )
        val collapsedWidth = minOf(
            maxWidth * (if (isFullscreen) 0.42f else 0.86f),
            if (isFullscreen) 400.dp else 350.dp
        )
        val leftTargetWidth = minOf(maxSheetWidth * 0.34f, 230.dp)
        val expandedTotalWidth = minOf(maxSheetWidth, collapsedWidth + leftTargetWidth)
        val actualLeftExpandedWidth = (expandedTotalWidth - collapsedWidth.coerceAtMost(expandedTotalWidth * 0.65f))
            .coerceAtLeast(leftTargetWidth.coerceAtMost(expandedTotalWidth * 0.4f))

        val totalSurfaceWidth by animateDpAsState(
            targetValue = if (sourceFoldExpanded) expandedTotalWidth else collapsedWidth,
            animationSpec = tween(durationMillis = 240),
            label = "sourceSheetWidth"
        )
        val leftPanelWidth by animateDpAsState(
            targetValue = if (sourceFoldExpanded) actualLeftExpandedWidth else 0.dp,
            animationSpec = tween(durationMillis = 240),
            label = "sourceLeftWidth"
        )

        Row(
            modifier = Modifier.fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = !sourceFoldExpanded,
                enter = fadeIn(animationSpec = tween(160)),
                exit = fadeOut(animationSpec = tween(120))
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(108.dp)
                        .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                        .background(SheetSubSurfaceColor)
                        .clickable { sourceFoldExpanded = true },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.SwapHoriz,
                            contentDescription = "展开线路",
                            tint = SheetAccentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "线路",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .width(totalSurfaceWidth)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
                color = SheetSurfaceColor,
                contentColor = Color.White,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                shadowElevation = 8.dp
            ) {
                MaterialTheme(colorScheme = PlayerOverlayColorScheme) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (leftPanelWidth > 0.dp) {
                            Box(
                                modifier = Modifier
                                    .width(leftPanelWidth)
                                    .fillMaxHeight()
                                    .clipToBounds()
                            ) {
                                SourceSidePanelContent(
                                    state = state,
                                    width = actualLeftExpandedWidth,
                                    onSelectSource = onSelectSource,
                                    onCollapse = { sourceFoldExpanded = false }
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(SheetDividerColor)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            EpisodeSheetInnerContent(
                                state = state,
                                onEpisodeClick = onEpisodeClick,
                                onSeasonSelect = onSeasonSelect,
                                onEpisodeModeSelect = onEpisodeModeSelect,
                                onRetrySearch = onRetrySearch,
                                onDismiss = onDismiss
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceSidePanelContent(
    state: DetailUiState,
    width: Dp,
    onSelectSource: (Int) -> Unit,
    onCollapse: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(SheetSubSurfaceColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "线路",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "共 ${state.allSources.size} 条",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.52f)
                )
            }
            IconButton(
                onClick = onCollapse,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = "收起线路",
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(color = SheetDividerColor)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.allSources.forEachIndexed { index, ref ->
                val selected = state.selectedSourceIndex == index
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) SheetSelectedRowColor else SheetButtonColor.copy(alpha = 0.7f)
                        )
                        .clickable { onSelectSource(index) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "线路 ${index + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) SheetAccentColor else Color.White,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = ref.match.siteHost.ifBlank { ref.source.name },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                SheetAccentColor.copy(alpha = 0.8f)
                            } else {
                                Color.White.copy(alpha = 0.5f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = SheetAccentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        state.selectedSourceRef?.let { ref ->
            HorizontalDivider(color = SheetDividerColor)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = ref.source.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${ref.match.siteHost} · ${ref.source.episodeCount} 集",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.52f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EpisodeSheetInnerContent(
    state: DetailUiState,
    onEpisodeClick: (Int, Int) -> Unit,
    onSeasonSelect: (Int) -> Unit,
    onEpisodeModeSelect: (EpisodeViewMode) -> Unit,
    onRetrySearch: () -> Unit,
    onDismiss: () -> Unit
) {
    val displayedEpisodes = state.displayedEpisodes
    val selectedPos = displayedEpisodes.indexOfFirst {
        it.originalIndex == state.selectedEpisodeIndex
    }
    val currentNumber = if (selectedPos >= 0) selectedPos + 1 else 0
    val subtitle = episodeSheetSubtitle(
        state = state,
        currentNumber = currentNumber,
        episodeCount = displayedEpisodes.size
    )
    val headerActions: (@Composable () -> Unit)? =
        if (state.mediaType == MediaType.TV && state.hasMultipleTvSeasons) {
            {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SheetPillChip(
                        label = "按季",
                        selected = state.episodeViewMode == EpisodeViewMode.BY_SEASON,
                        onClick = { onEpisodeModeSelect(EpisodeViewMode.BY_SEASON) }
                    )
                    SheetPillChip(
                        label = "全部",
                        selected = state.episodeViewMode == EpisodeViewMode.ALL,
                        onClick = { onEpisodeModeSelect(EpisodeViewMode.ALL) }
                    )
                }
            }
        } else {
            null
        }

    Column(modifier = Modifier.fillMaxSize()) {
        SheetHeader(
            title = "选集",
            subtitle = subtitle,
            onDismiss = onDismiss,
            actions = headerActions
        )

        when {
            state.isSearchingSources -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = SheetAccentColor,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            state.cmsError != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = state.cmsError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Button(
                        onClick = onRetrySearch,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("重新搜索")
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    EpisodeGridPanel(
                        state = state,
                        onEpisodeClick = onEpisodeClick,
                        onSeasonSelect = onSeasonSelect,
                        onEpisodeModeSelect = onEpisodeModeSelect,
                        showHeaderTitle = false,
                        gridMaxHeight = 560.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodeGridPanel(
    state: DetailUiState,
    onEpisodeClick: (Int, Int) -> Unit,
    onSeasonSelect: (Int) -> Unit,
    onEpisodeModeSelect: (EpisodeViewMode) -> Unit,
    showHeaderTitle: Boolean,
    modifier: Modifier = Modifier,
    gridMaxHeight: Dp = 260.dp
) {
    val displayedEpisodes = state.displayedEpisodes
    val resolution = state.seasonResolution
    val isTv = state.mediaType == MediaType.TV
    val selectedSourceIndex = state.selectedSourceIndex
    val selectedPos = displayedEpisodes.indexOfFirst {
        it.originalIndex == state.selectedEpisodeIndex
    }
    val currentNumber = if (selectedPos >= 0) selectedPos + 1 else 0
    val subtitleText = episodeSheetSubtitle(
        state = state,
        currentNumber = currentNumber,
        episodeCount = displayedEpisodes.size
    )
    val colors = MaterialTheme.colorScheme

    Column(modifier = modifier.fillMaxWidth()) {
        if (showHeaderTitle) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "选集",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isTv && state.hasMultipleTvSeasons) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SheetPillChip(
                            label = "按季",
                            selected = state.episodeViewMode == EpisodeViewMode.BY_SEASON,
                            onClick = { onEpisodeModeSelect(EpisodeViewMode.BY_SEASON) }
                        )
                        SheetPillChip(
                            label = "全部",
                            selected = state.episodeViewMode == EpisodeViewMode.ALL,
                            onClick = { onEpisodeModeSelect(EpisodeViewMode.ALL) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (isTv && state.hasMultipleTvSeasons) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(items = state.tvSeasons, key = { it.seasonNumber }) { season ->
                    val selected = state.selectedSeasonNumber == season.seasonNumber
                    SheetPillChip(
                        label = if (season.seasonNumber == 0) {
                            "特别篇"
                        } else {
                            "第${season.seasonNumber}季"
                        },
                        selected = selected,
                        onClick = { onSeasonSelect(season.seasonNumber) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        val resolutionMessage = resolution.message?.takeIf {
            it.isNotBlank() && (state.hasMultipleTvSeasons || !resolution.isReliable)
        }
        if (resolutionMessage != null) {
            Text(
                text = resolutionMessage,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        if (isTv && state.hasMultipleTvSeasons && state.cmsUsedWholeSeriesFallback) {
            Text(
                text = "按季未命中，已回退搜索整剧源",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        if (state.isLoadingSeasonDetail) {
            SectionLoading("正在加载当前季信息…")
            Spacer(modifier = Modifier.height(6.dp))
        }
        state.seasonDetailError?.takeIf { it.isNotBlank() }?.let { error ->
            Text(
                text = "季信息加载失败：$error",
                style = MaterialTheme.typography.bodySmall,
                color = colors.error
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (displayedEpisodes.isEmpty()) {
            Text(
                text = if (isTv) {
                    "当前季未匹配到剧集，可切换为“全部”查看。"
                } else {
                    "暂无剧集"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = gridMaxHeight),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                userScrollEnabled = true
            ) {
                itemsIndexed(
                    items = displayedEpisodes,
                    key = { _, item -> item.originalIndex }
                ) { displayIndex, indexedEpisode ->
                    val episode = indexedEpisode.episode
                    val selected = state.selectedEpisodeIndex == indexedEpisode.originalIndex
                    val numberLabel = compactEpisodeNumber(
                        rawName = episode.name,
                        fallbackNumber = if (
                            isTv &&
                            state.episodeViewMode == EpisodeViewMode.BY_SEASON &&
                            resolution.relativeLabels
                        ) {
                            displayIndex + 1
                        } else {
                            indexedEpisode.originalIndex + 1
                        }
                    )
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) colors.primary else colors.surfaceContainer
                            )
                            .clickable {
                                onEpisodeClick(selectedSourceIndex, indexedEpisode.originalIndex)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = numberLabel,
                            color = if (selected) colors.onPrimary else colors.onSurface,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainer,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        border = BorderStroke(
            1.dp,
            if (selected) colors.primary.copy(alpha = 0.45f) else Color.Transparent
        )
    ) {
        Box(
            modifier = Modifier
                .height(30.dp)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

/* ------------------------------ 倍速抽屉 ------------------------------ */

@Composable
private fun PlayerSpeedSheet(
    isFullscreen: Boolean,
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    PlayerRightSheetSurface(
        isFullscreen = isFullscreen,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SheetHeader(
                title = "倍速",
                subtitle = formatSpeed(currentSpeed),
                onDismiss = onDismiss
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SPEED_OPTIONS.forEach { speed ->
                    SheetChoiceRow(
                        label = formatSpeed(speed),
                        selected = abs(speed - currentSpeed) < 0.001f,
                        onClick = { onSelectSpeed(speed) }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/* ------------------------------ 画面抽屉（仅画面模式） ------------------------------ */

@Composable
private fun PlayerResizeSheet(
    isFullscreen: Boolean,
    resizeMode: Int,
    onSelectResizeMode: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    PlayerRightSheetSurface(
        isFullscreen = isFullscreen,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SheetHeader(title = "画面", onDismiss = onDismiss)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SheetChoiceRow(
                    label = "适应",
                    selected = resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT,
                    onClick = { onSelectResizeMode(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
                )
                SheetChoiceRow(
                    label = "填充",
                    selected = resizeMode == AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                    onClick = { onSelectResizeMode(AspectRatioFrameLayout.RESIZE_MODE_ZOOM) }
                )
                SheetChoiceRow(
                    label = "拉伸",
                    selected = resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FILL,
                    onClick = { onSelectResizeMode(AspectRatioFrameLayout.RESIZE_MODE_FILL) }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/* ------------------------------ 设置抽屉（播放选项） ------------------------------ */

@Composable
private fun PlayerSettingsSheet(
    isFullscreen: Boolean,
    autoNext: Boolean,
    longPress2x: Boolean,
    rememberProgress: Boolean,
    onToggleAutoNext: (Boolean) -> Unit,
    onToggleLongPress: (Boolean) -> Unit,
    onToggleRemember: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    PlayerRightSheetSurface(
        isFullscreen = isFullscreen,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SheetHeader(title = "设置", onDismiss = onDismiss)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "播放选项",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
                SheetSwitchRow(
                    label = "自动下一集",
                    checked = autoNext,
                    onCheckedChange = onToggleAutoNext
                )
                SheetSwitchRow(
                    label = "长按 2x 倍速",
                    checked = longPress2x,
                    onCheckedChange = onToggleLongPress
                )
                SheetSwitchRow(
                    label = "记住播放进度",
                    checked = rememberProgress,
                    onCheckedChange = onToggleRemember
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SheetChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) SheetSelectedRowColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) SheetAccentColor else Color(0xFFE6E6EA),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "已选中",
                tint = SheetAccentColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SheetSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFFE6E6EA),
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SheetAccentContentColor,
                checkedTrackColor = SheetAccentColor,
                uncheckedThumbColor = Color.White.copy(alpha = 0.75f),
                uncheckedTrackColor = SheetButtonColor
            )
        )
    }
}

/* ------------------------------ 播放信息抽屉（全屏） ------------------------------ */

@Composable
private fun PlayerInfoSheet(
    request: PlaybackRequest,
    mediaInfo: PlayerMediaInfo,
    isFullscreen: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    PlayerRightSheetSurface(
        isFullscreen = isFullscreen,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SheetHeader(title = "播放信息", onDismiss = onDismiss)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val resolutionKnown = mediaInfo.width > 0 && mediaInfo.height > 0
                val bitrateKnown = mediaInfo.bitrate > 0L
                val audioKnown = mediaInfo.audioText.isNotBlank() && mediaInfo.audioText != "未知"
                val qualityBadge: (@Composable () -> Unit)? = if (resolutionKnown) {
                    { QualityBadge(qualityLabel(mediaInfo.height)) }
                } else {
                    null
                }

                SheetInfoCard {
                    SheetInfoRow(
                        label = "分辨率",
                        value = if (resolutionKnown) {
                            "${mediaInfo.width} × ${mediaInfo.height}"
                        } else {
                            "未知"
                        },
                        valueColor = if (resolutionKnown) InfoValueColor else InfoUnknownColor,
                        trailing = qualityBadge
                    )
                    SheetDivider()
                    SheetInfoRow(
                        label = "码率",
                        value = if (bitrateKnown) formatBitrate(mediaInfo.bitrate) else "未知",
                        valueColor = if (bitrateKnown) InfoValueColor else InfoUnknownColor
                    )
                    SheetDivider()
                    SheetInfoRow(
                        label = "音频",
                        value = if (audioKnown) mediaInfo.audioText else "未知",
                        valueColor = if (audioKnown) InfoValueColor else InfoUnknownColor
                    )
                }

                SheetInfoCard {
                    val sourceName = request.sourceName
                    val siteHost = request.siteHost
                    val episodeName = request.episodeName
                    SheetInfoRow(
                        label = "线路",
                        value = sourceName.ifBlank { "未知" },
                        valueColor = if (sourceName.isNotBlank()) InfoValueColor else InfoUnknownColor
                    )
                    SheetDivider()
                    SheetInfoRow(
                        label = "站点",
                        value = siteHost.ifBlank { "未知" },
                        valueColor = if (siteHost.isNotBlank()) InfoValueColor else InfoUnknownColor
                    )
                    SheetDivider()
                    SheetInfoRow(
                        label = "剧集",
                        value = episodeName.ifBlank { "未知" },
                        valueColor = if (episodeName.isNotBlank()) InfoValueColor else InfoUnknownColor
                    )
                }

                SheetInfoCard {
                    val url = request.url
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "地址",
                            style = MaterialTheme.typography.labelSmall,
                            color = InfoLabelColor,
                            modifier = Modifier.width(54.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = url.ifBlank { "未知" },
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                            color = if (url.isNotBlank()) InfoValueColor else InfoUnknownColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun SheetInfoCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SheetButtonColor.copy(alpha = 0.55f),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SheetDivider() {
    HorizontalDivider(color = SheetDividerColor)
}

@Composable
private fun SheetInfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = InfoValueColor,
    trailing: (@Composable () -> Unit)? = null,
    maxLines: Int = 1
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InfoLabelColor,
            modifier = Modifier.width(54.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value.ifBlank { "未知" },
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun QualityBadge(label: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = SheetSelectedRowColor,
        contentColor = SheetAccentColor
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/* ------------------------------ 竖屏播放信息局部浮层 ------------------------------ */

@Composable
private fun PlayerInfoOverlay(
    request: PlaybackRequest,
    mediaInfo: PlayerMediaInfo,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.56f))
            .pointerInput(Unit) {
                detectTapGestures { onDismiss() }
            }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) { },
            shape = RoundedCornerShape(14.dp),
            color = OverlayPanelColor,
            contentColor = Color.White,
            border = BorderStroke(1.dp, OverlayBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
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
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "关闭播放信息",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                InfoRow("分辨率", formatResolution(mediaInfo))
                InfoRow("音频", mediaInfo.audioText)
                InfoRow("码率", formatBitrate(mediaInfo.bitrate))
                val sourceLine = listOf(request.sourceName, request.siteHost)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                InfoRow("线路", sourceLine)
                InfoRow("剧集", request.episodeName)
                InfoRow("地址", request.url, maxLines = 2)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, maxLines: Int = 1) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.58f),
            modifier = Modifier.width(44.dp)
        )
        Text(
            text = value.ifBlank { "未知" },
            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.weight(1f),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/* ------------------------------ 竖屏片名与片源面板 ------------------------------ */

@Composable
private fun PlayerTitleBar(
    state: DetailUiState,
    modifier: Modifier = Modifier
) {
    val episodeName = state.selectedEpisodeName.orEmpty()
    val seasonPrefix = if (state.mediaType == MediaType.TV && state.hasMultipleTvSeasons) {
        if (state.selectedSeasonNumber == 0) "特别篇" else "第${state.selectedSeasonNumber}季"
    } else {
        ""
    }
    val subtitle = listOf(seasonPrefix, episodeName)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = state.movieTitle.ifBlank { "未命名影片" },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlayerSourcePanel(
    state: DetailUiState,
    onSelectSource: (Int) -> Unit,
    onEpisodeClick: (Int, Int) -> Unit,
    onSeasonSelect: (Int) -> Unit,
    onEpisodeModeSelect: (EpisodeViewMode) -> Unit,
    onRetrySearch: () -> Unit
) {
    val totalSources = state.allSources.size
    val safeIndex = state.selectedSourceIndex.coerceIn(0, (totalSources - 1).coerceAtLeast(0))
    var sourceExpanded by rememberSaveable(state.mediaType, state.movieId) {
        mutableStateOf(false)
    }
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        contentColor = colors.onSurface,
        border = BorderStroke(
            1.dp,
            colors.outlineVariant.copy(alpha = 0.65f)
        ),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp)
            ) {
                EpisodeGridPanel(
                    state = state,
                    onEpisodeClick = onEpisodeClick,
                    onSeasonSelect = onSeasonSelect,
                    onEpisodeModeSelect = onEpisodeModeSelect,
                    showHeaderTitle = true,
                    gridMaxHeight = 260.dp
                )
            }

            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { sourceExpanded = !sourceExpanded }
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "线路切换",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "线路 ${safeIndex + 1} · 共 $totalSources 条",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    onClick = onRetrySearch,
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceContainer,
                    contentColor = colors.primary
                ) {
                    Row(
                        modifier = Modifier
                            .height(30.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "刷新片源",
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "刷新",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    imageVector = if (sourceExpanded) {
                        Icons.Outlined.ExpandLess
                    } else {
                        Icons.Outlined.ExpandMore
                    },
                    contentDescription = if (sourceExpanded) "收起线路" else "展开线路",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = sourceExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        userScrollEnabled = true
                    ) {
                        itemsIndexed(
                            items = state.allSources,
                            key = { index, _ -> "source-$index" }
                        ) { index, ref ->
                            val selected = state.selectedSourceIndex == index
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) colors.primary else colors.surfaceContainer
                                    )
                                    .clickable { onSelectSource(index) }
                                    .semantics {
                                        this.selected = selected
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "线路${index + 1}",
                                    color = if (selected) colors.onPrimary else colors.onSurface,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Medium
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ------------------------------ 播放器 ------------------------------ */

@Composable
private fun PlayerPane(
    viewModel: MainViewModel,
    session: PlayerSession,
    isFullscreen: Boolean,
    topInset: Dp,
    hasOtherSources: Boolean,
    resizeMode: Int,
    currentSpeed: Float,
    sheetsVisible: Boolean,
    onSpeedChange: (Float) -> Unit,
    onMediaInfoChanged: (PlayerMediaInfo) -> Unit,
    onToggleFullscreen: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenResize: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSourceEpisode: (openSources: Boolean) -> Unit,
    onLockStateChanged: (Boolean) -> Unit,
    onClose: () -> Unit,
    onExitPlayback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val request = session.request
    val playUrl = session.playUrl
    val exoPlayer = session.player

    val detailState by viewModel.detailState.collectAsState()
    val longPress2xEnabled by viewModel.longPressSpeed2x.collectAsState()

    var errorMessage by remember(exoPlayer) { mutableStateOf<String?>(null) }
    var screenLocked by remember(exoPlayer) { mutableStateOf(false) }
    var lockedUiVisible by remember(exoPlayer) { mutableStateOf(false) }
    var localInfoVisible by remember(exoPlayer) { mutableStateOf(false) }
    var localMediaInfo by remember(exoPlayer) { mutableStateOf(PlayerMediaInfo()) }
    val latestSpeed by rememberUpdatedState(currentSpeed)
    val longPress2xLatest by rememberUpdatedState(longPress2xEnabled)
    val screenLockedLatest by rememberUpdatedState(screenLocked)
    val latestOnMediaInfoChanged by rememberUpdatedState(onMediaInfoChanged)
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

    BackHandler(enabled = localInfoVisible && !isFullscreen) {
        localInfoVisible = false
    }
    BackHandler(enabled = screenLocked) {
        screenLocked = false
        lockedUiVisible = false
        controlsVisible = true
        onLockStateChanged(false)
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
        if (isFullscreen) {
            localInfoVisible = false
        } else {
            screenLocked = false
            lockedUiVisible = false
            onLockStateChanged(false)
        }
    }

    LaunchedEffect(screenLocked) {
        if (screenLocked) {
            localInfoVisible = false
        }
    }

    LaunchedEffect(session.loadToken) {
        errorMessage = null
        positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
        bufferedPositionMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
        durationMs = exoPlayer.duration.coerceAtLeast(0L)
        seekPositionMs = null
        controlsVisible = true
        lockedUiVisible = false
        localInfoVisible = false
        controlsTick++
    }

    LaunchedEffect(exoPlayer, currentSpeed) {
        if (abs(exoPlayer.playbackParameters.speed - currentSpeed) > 0.001f) {
            exoPlayer.setPlaybackSpeed(currentSpeed)
        }
    }

    DisposableEffect(exoPlayer) {
        fun refreshMediaInfo() {
            val info = extractPlayerMediaInfo(exoPlayer)
            if (info != localMediaInfo) {
                localMediaInfo = info
                latestOnMediaInfoChanged(info)
            }
        }

        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                refreshMediaInfo()
            }

            override fun onTracksChanged(tracks: Tracks) {
                refreshMediaInfo()
            }

            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
                if (state == Player.STATE_READY) {
                    if (exoPlayer.duration > 0L) {
                        durationMs = exoPlayer.duration
                        errorMessage = null
                    }
                    refreshMediaInfo()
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
        refreshMediaInfo()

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

    /* 码率等轨道信息有时在 READY 之后才补齐，延迟补刷两次 */
    LaunchedEffect(session.loadToken, playbackState, exoPlayer) {
        if (playbackState != Player.STATE_READY) return@LaunchedEffect
        delay(600L)
        val first = extractPlayerMediaInfo(exoPlayer)
        if (first != localMediaInfo) {
            localMediaInfo = first
            latestOnMediaInfoChanged(first)
        }
        delay(1400L)
        val second = extractPlayerMediaInfo(exoPlayer)
        if (second != localMediaInfo) {
            localMediaInfo = second
            latestOnMediaInfoChanged(second)
        }
    }

    LaunchedEffect(
        controlsVisible,
        isPlaying,
        controlsTick,
        playbackState,
        errorMessage,
        isFullscreen,
        sheetsVisible,
        localInfoVisible,
        seekPositionMs
    ) {
        if (
            controlsVisible &&
            isPlaying &&
            errorMessage == null &&
            seekPositionMs == null &&
            !sheetsVisible &&
            !localInfoVisible
        ) {
            delay(CONTROLS_AUTO_HIDE_MS)
            controlsVisible = false
        }
    }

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
        lockedUiVisible = false
        controlsVisible = false
        localInfoVisible = false
        onLockStateChanged(true)
        controlsTick++
    }

    val playbackEpisodeIndices: List<Int> = remember(
        request.sourceIndex,
        detailState.selectedSourceIndex,
        if (request.sourceIndex == detailState.selectedSourceIndex) {
            detailState.displayedEpisodes
        } else {
            detailState.allSources.getOrNull(request.sourceIndex)?.source?.episodes
        }
    ) {
        if (request.sourceIndex == detailState.selectedSourceIndex) {
            detailState.displayedEpisodes.map { it.originalIndex }
        } else {
            detailState.allSources.getOrNull(request.sourceIndex)
                ?.source
                ?.episodes
                ?.indices
                ?.toList()
                ?: emptyList()
        }
    }
    val currentEpisodePos = playbackEpisodeIndices.indexOf(request.episodeIndex)
    val hasPrevEpisode = currentEpisodePos > 0
    val hasNextEpisode = currentEpisodePos >= 0 &&
        currentEpisodePos < playbackEpisodeIndices.lastIndex
    val playPrevEpisode: () -> Unit = {
        if (hasPrevEpisode) {
            val target = playbackEpisodeIndices[currentEpisodePos - 1]
            viewModel.playEpisode(request.sourceIndex, target)
        }
    }
    val playNextEpisode: () -> Unit = {
        if (hasNextEpisode) {
            val target = playbackEpisodeIndices[currentEpisodePos + 1]
            viewModel.playEpisode(request.sourceIndex, target)
        }
    }

    val seasonPrefix = if (
        detailState.mediaType == MediaType.TV &&
        detailState.hasMultipleTvSeasons
    ) {
        if (detailState.selectedSeasonNumber == 0) {
            "特别篇"
        } else {
            "第${detailState.selectedSeasonNumber}季"
        }
    } else {
        ""
    }
    val episodeName = if (request.sourceIndex == detailState.selectedSourceIndex) {
        detailState.selectedEpisodeName
            .orEmpty()
            .ifBlank { request.episodeName }
    } else {
        request.episodeName
    }
    val fullTitle = listOf(
        request.movieTitle,
        seasonPrefix,
        episodeName
    ).filter { it.isNotBlank() }.joinToString(" ")

    val playerViewRef = remember { arrayOfNulls<PlayerView>(1) }
    val controlInteractionSource = remember { MutableInteractionSource() }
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
                    setResizeMode(resizeMode)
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
                if (view.resizeMode != resizeMode) {
                    view.resizeMode = resizeMode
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
                            } else {
                                lockedUiVisible = !lockedUiVisible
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

        if (playbackState == Player.STATE_BUFFERING && errorMessage == null) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(36.dp)
            )
        }

        if (controlsVisible && !sheetsVisible && !localInfoVisible && !screenLocked) {
            if (isFullscreen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.28f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        .clickable(onClick = togglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "暂停" else "播放",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.72f),
                                    Color.Transparent
                                )
                            )
                        )
                        .statusBarsPadding()
                        .clickable(
                            interactionSource = controlInteractionSource,
                            indication = null
                        ) { controlsTick++ }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        onToggleFullscreen()
                        controlsTick++
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "退出全屏",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = fullTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onOpenInfo) {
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
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                        .navigationBarsPadding()
                        .clickable(
                            interactionSource = controlInteractionSource,
                            indication = null
                        ) { controlsTick++ }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = togglePlay,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "暂停" else "播放",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(
                            onClick = playNextEpisode,
                            enabled = hasNextEpisode,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "下一集",
                                tint = Color.White.copy(alpha = if (hasNextEpisode) 1f else 0.3f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = formatTime(displayPositionMs),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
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
                                .padding(horizontal = 10.dp),
                            touchHeight = EMBEDDED_PROGRESS_TOUCH_HEIGHT,
                            centerLine = true
                        )
                        Text(
                            text = formatTime(maxDurationMs),
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(modifier = Modifier.weight(1f))

                        PlayerTextAction(
                            label = "倍速",
                            onClick = {
                                onOpenSpeed()
                                controlsTick++
                            }
                        )
                        PlayerTextAction(
                            label = "画面",
                            onClick = {
                                onOpenResize()
                                controlsTick++
                            }
                        )
                        PlayerTextAction(
                            label = "设置",
                            onClick = {
                                onOpenSettings()
                                controlsTick++
                            }
                        )
                        PlayerTextAction(
                            label = "选集",
                            onClick = {
                                onOpenSourceEpisode(false)
                                controlsTick++
                            }
                        )
                        IconButton(
                            onClick = {
                                onToggleFullscreen()
                                controlsTick++
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FullscreenExit,
                                contentDescription = "退出全屏",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Transparent
                                )
                            )
                        )
                        .clickable(
                            interactionSource = controlInteractionSource,
                            indication = null
                        ) { controlsTick++ }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        onExitPlayback()
                        controlsTick++
                    }) {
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
                        localInfoVisible = true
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
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.65f)
                                )
                            )
                        )
                        .clickable(
                            interactionSource = controlInteractionSource,
                            indication = null
                        ) { controlsTick++ }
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
                            touchHeight = EMBEDDED_PROGRESS_TOUCH_HEIGHT,
                            centerLine = true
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

        /* 竖屏播放信息：只在播放器区域显示，紧凑居中卡片 */
        if (!isFullscreen && localInfoVisible && !screenLocked) {
            MaterialTheme(colorScheme = PlayerOverlayColorScheme) {
                PlayerInfoOverlay(
                    request = request,
                    mediaInfo = localMediaInfo,
                    onDismiss = { localInfoVisible = false },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        val showLockButton = if (screenLocked) {
            lockedUiVisible
        } else {
            controlsVisible && !sheetsVisible && !localInfoVisible
        }

        AnimatedVisibility(
            visible = showLockButton,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable {
                        if (screenLocked) {
                            screenLocked = false
                            lockedUiVisible = false
                            controlsVisible = true
                            onLockStateChanged(false)
                            controlsTick++
                        } else {
                            toggleLock()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (screenLocked) {
                        Icons.Outlined.Lock
                    } else {
                        Icons.Outlined.LockOpen
                    },
                    contentDescription = if (screenLocked) "解锁" else "锁定屏幕",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(18.dp)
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

@Composable
private fun PlayerTextAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

/* ------------------------------ 进度条 ------------------------------ */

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

/* ------------------------------ 片源区域标题 ------------------------------ */

@Composable
private fun SourceSectionHeader(
    state: DetailUiState
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("片源与选集")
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
    onRetry: () -> Unit,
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

        when {
            state.isLoadingSimilar && shows.isEmpty() -> {
                SectionLoading("正在加载相似剧集…")
            }

            state.similarError != null && shows.isEmpty() -> {
                SectionError(
                    message = "相似剧集加载失败：${state.similarError.orEmpty()}",
                    onRetry = onRetry
                )
            }

            shows.isEmpty() -> {
                Text(
                    text = "暂无相似剧集",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            else -> {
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

/* ------------------------------ 媒体信息与工具 ------------------------------ */

private fun episodeSheetSubtitle(
    state: DetailUiState,
    currentNumber: Int,
    episodeCount: Int
): String {
    val progress = if (episodeCount > 0) {
        "$currentNumber/${episodeCount}集"
    } else {
        "暂无剧集"
    }
    val seasonPrefix = if (state.mediaType == MediaType.TV && state.hasMultipleTvSeasons) {
        if (state.selectedSeasonNumber == 0) "特别篇" else "第${state.selectedSeasonNumber}季"
    } else {
        ""
    }
    return listOf(seasonPrefix, progress)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
}

private fun extractPlayerMediaInfo(player: Player): PlayerMediaInfo {
    var width = 0
    var height = 0
    var videoBitrate = -1L
    var audioBitrate = -1L
    var audioCodec = ""
    var audioChannels = 0
    var audioSampleRate = 0

    runCatching {
        val groups = player.currentTracks.groups
        for (group in groups) {
            if (group.type == C.TRACK_TYPE_VIDEO) {
                for (index in 0 until group.length) {
                    val format: Format = group.getTrackFormat(index)
                    if (format.width > 0 && format.height > 0 &&
                        (width == 0 || format.width * format.height > width * height)
                    ) {
                        width = format.width
                        height = format.height
                    }
                    if (format.bitrate > 0 && videoBitrate < 0) {
                        videoBitrate = format.bitrate.toLong()
                    }
                }
            } else if (group.type == C.TRACK_TYPE_AUDIO && audioCodec.isEmpty() && audioChannels <= 0) {
                for (index in 0 until group.length) {
                    val format: Format = group.getTrackFormat(index)
                    val codec = friendlyAudioCodec(format.sampleMimeType)
                    if (codec.isNotBlank() || format.channelCount > 0 || format.sampleRate > 0) {
                        audioCodec = codec
                        audioChannels = format.channelCount
                        audioSampleRate = format.sampleRate
                        if (format.bitrate > 0) audioBitrate = format.bitrate.toLong()
                        break
                    }
                }
            }
        }
    }

    if (width <= 0 || height <= 0) {
        val size = player.videoSize
        if (size.width > 0 && size.height > 0) {
            width = size.width
            height = size.height
        }
    }

    val bitrate = when {
        videoBitrate > 0 && audioBitrate > 0 -> videoBitrate + audioBitrate
        videoBitrate > 0 -> videoBitrate
        audioBitrate > 0 -> audioBitrate
        else -> -1L
    }

    return PlayerMediaInfo(
        width = width,
        height = height,
        bitrate = bitrate,
        audioText = buildAudioSummary(audioCodec, audioChannels, audioSampleRate)
    )
}

private fun friendlyAudioCodec(mime: String?): String {
    if (mime.isNullOrBlank()) return ""
    return when {
        mime.contains("mp4a", ignoreCase = true) -> "AAC"
        mime.contains("opus", ignoreCase = true) -> "Opus"
        mime.contains("vorbis", ignoreCase = true) -> "Vorbis"
        mime.contains("eac3", ignoreCase = true) -> "E-AC-3"
        mime.contains("ac3", ignoreCase = true) -> "AC-3"
        mime.contains("flac", ignoreCase = true) -> "FLAC"
        mime.contains("mp3", ignoreCase = true) || mime.contains("mpeg", ignoreCase = true) -> "MP3"
        else -> mime.substringAfter('/', mime)
    }
}

private fun buildAudioSummary(codec: String, channels: Int, sampleRate: Int): String {
    if (codec.isBlank() && channels <= 0 && sampleRate <= 0) return "未知"
    val parts = buildList {
        if (codec.isNotBlank()) add(codec)
        when {
            channels >= 8 -> add("7.1 声道")
            channels >= 6 -> add("5.1 声道")
            channels == 2 -> add("立体声")
            channels == 1 -> add("单声道")
            channels > 2 -> add("$channels 声道")
        }
        if (sampleRate > 0) {
            val khz = sampleRate / 1000.0
            add(
                if (abs(khz - khz.toInt()) < 0.05) {
                    "${khz.toInt()} kHz"
                } else {
                    String.format(Locale.US, "%.1f kHz", khz)
                }
            )
        }
    }
    return parts.joinToString(" · ")
}

private fun formatResolution(info: PlayerMediaInfo): String {
    if (info.width <= 0 || info.height <= 0) return "分辨率未知"
    val quality = qualityLabel(info.height)
    return "${info.width} × ${info.height} · $quality"
}

private fun formatBitrate(bps: Long): String {
    return if (bps > 0L) {
        String.format(Locale.US, "%.2f Mbps", bps / 1_000_000.0)
    } else {
        "码率未知"
    }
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

private fun compactEpisodeNumber(rawName: String, fallbackNumber: Int): String {
    val trimmed = rawName.trim()
    if (trimmed.isEmpty()) return fallbackNumber.toString()
    val number = Regex("(\\d+)").find(trimmed)?.groupValues?.getOrNull(1)?.toIntOrNull()
    return number?.toString() ?: fallbackNumber.toString()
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
