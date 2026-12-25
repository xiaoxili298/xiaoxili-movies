package com.xiaoxili.movies.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.ChevronRight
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
import androidx.compose.ui.text.style.TextAlign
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

private val SheetSurfaceColor = Color(0xFF202124)
private val SheetSubSurfaceColor = Color(0xFF18191C)
private val SheetButtonColor = Color(0xFF34353A)
private val SheetAccentColor = Color(0xFF92E3B2)
private val SheetAccentContentColor = Color(0xFF102217)
private val SheetSelectedRowColor = Color(0xFF2B3B34)
private val SheetScrimColor = Color.Black.copy(alpha = 0.42f)
private val SheetDividerColor = Color.White.copy(alpha = 0.08f)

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

    var playerInfoExpanded by rememberSaveable { mutableStateOf(false) }
    var playerSettingsExpanded by rememberSaveable { mutableStateOf(false) }
    var playerSourceSheetExpanded by rememberSaveable { mutableStateOf(false) }
    var sourceFoldInitiallyExpanded by rememberSaveable { mutableStateOf(false) }
    var playerResizeMode by rememberSaveable {
        mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT)
    }
    var isPlayerLocked by remember { mutableStateOf(false) }

    val closeAllPlayerSheets: () -> Unit = {
        playerInfoExpanded = false
        playerSettingsExpanded = false
        playerSourceSheetExpanded = false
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

    BackHandler(
        enabled = playerInfoExpanded ||
            playerSettingsExpanded ||
            playerSourceSheetExpanded
    ) {
        closeAllPlayerSheets()
    }
    BackHandler(enabled = playerFullscreen && !playerSourceSheetExpanded && !playerSettingsExpanded && !playerInfoExpanded) {
        playerFullscreen = false
    }
    BackHandler(
        enabled = !playerFullscreen &&
            !playerSourceSheetExpanded &&
            !playerSettingsExpanded &&
            !playerInfoExpanded
    ) {
        onBack()
    }

    LaunchedEffect(activeSession, playerFullscreen) {
        if (activeSession == null) {
            closeAllPlayerSheets()
            isPlayerLocked = false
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

    var sourcePanelTab by rememberSaveable(state.mediaType, state.movieId) {
        mutableStateOf("episodes")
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
                                        selectedTab = sourcePanelTab,
                                        onSelectTab = { sourcePanelTab = it },
                                        onOpenRightSheet = { openSources ->
                                            sourceFoldInitiallyExpanded = openSources
                                            playerSourceSheetExpanded = true
                                        },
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
                    resizeMode = playerResizeMode,
                    sheetsVisible = playerInfoExpanded || playerSettingsExpanded || playerSourceSheetExpanded,
                    onToggleFullscreen = {
                        playerFullscreen = !playerFullscreen
                    },
                    onOpenInfo = {
                        playerInfoExpanded = true
                    },
                    onOpenSettings = {
                        playerSettingsExpanded = true
                    },
                    onOpenSourceEpisode = { openSources ->
                        sourceFoldInitiallyExpanded = openSources
                        playerSourceSheetExpanded = true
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
            /* 选集 + 左侧折叠线路 */
            AnimatedVisibility(
                visible = playerSourceSheetExpanded,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SheetScrimColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { playerSourceSheetExpanded = false }
                )
            }
            AnimatedVisibility(
                visible = playerSourceSheetExpanded,
                enter = slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(220)
                ),
                exit = slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(180)
                ),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                SourceEpisodeSheet(
                    state = state,
                    isFullscreen = playerFullscreen,
                    sourceFoldInitiallyExpanded = sourceFoldInitiallyExpanded,
                    onSelectSource = viewModel::selectSource,
                    onEpisodeClick = { sourceIndex, episodeIndex ->
                        viewModel.playEpisode(sourceIndex, episodeIndex)
                        playerSourceSheetExpanded = false
                    },
                    onSeasonSelect = viewModel::selectTvSeason,
                    onEpisodeModeSelect = viewModel::selectEpisodeViewMode,
                    onRetrySearch = viewModel::retryCmsSearch,
                    onDismiss = { playerSourceSheetExpanded = false }
                )
            }

            /* 画面 / 播放设置 */
            AnimatedVisibility(
                visible = playerSettingsExpanded,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SheetScrimColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { playerSettingsExpanded = false }
                )
            }
            AnimatedVisibility(
                visible = playerSettingsExpanded,
                enter = slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(220)
                ),
                exit = slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(180)
                ),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                PlaybackSettingsSheet(
                    isFullscreen = playerFullscreen,
                    currentSpeed = viewModel.playbackSpeed,
                    resizeMode = playerResizeMode,
                    autoNext = viewModel.autoNextEpisode.collectAsState().value,
                    longPress2x = viewModel.longPressSpeed2x.collectAsState().value,
                    rememberProgress = viewModel.rememberProgress.collectAsState().value,
                    onSelectSpeed = { speed ->
                        viewModel.setPlaybackSpeed(speed)
                    },
                    onSelectResizeMode = { mode ->
                        playerResizeMode = mode
                    },
                    onToggleAutoNext = { viewModel.setAutoNextEpisode(it) },
                    onToggleLongPress = { viewModel.setLongPressSpeed2x(it) },
                    onToggleRemember = { viewModel.setRememberProgress(it) },
                    onDismiss = { playerSettingsExpanded = false }
                )
            }

            /* 播放信息 */
            AnimatedVisibility(
                visible = playerInfoExpanded,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SheetScrimColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { playerInfoExpanded = false }
                )
            }
            AnimatedVisibility(
                visible = playerInfoExpanded,
                enter = slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(220)
                ),
                exit = slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(180)
                ),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                val playbackRequest = activeSession?.request
                if (playbackRequest != null) {
                    PlayerInfoSheet(
                        request = playbackRequest,
                        isFullscreen = playerFullscreen,
                        onDismiss = { playerInfoExpanded = false }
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
    onDismiss: () -> Unit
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
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.weight(1f))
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

/* ------------------------------ 选集 + 左侧折叠线路抽屉 ------------------------------ */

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

    BoxWithConstraints(modifier = Modifier.fillMaxHeight()) {
        val maxSheetWidth = minOf(maxWidth * 0.92f, if (isFullscreen) 680.dp else 500.dp)
        val rightWidth = if (sourceFoldExpanded) {
            if (isFullscreen) 380.dp else minOf(maxWidth * 0.58f, 240.dp)
        } else {
            if (isFullscreen) minOf(maxWidth * 0.42f, 400.dp) else minOf(maxWidth * 0.86f, 340.dp)
        }
        val leftWidth = if (isFullscreen) 230.dp else minOf(maxWidth * 0.36f, 150.dp)

        Row(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = maxSheetWidth),
            verticalAlignment = Alignment.CenterVertically
        ) {
            /* 左侧折叠线路弹窗 */
            if (sourceFoldExpanded) {
                Surface(
                    modifier = Modifier
                        .width(leftWidth)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
                    color = SheetSubSurfaceColor,
                    contentColor = Color.White,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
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
                                onClick = { sourceFoldExpanded = false },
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
            } else {
                /* 折叠态竖向小标签 */
                Surface(
                    onClick = { sourceFoldExpanded = true },
                    modifier = Modifier
                        .width(34.dp)
                        .height(112.dp),
                    shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp),
                    color = SheetSubSurfaceColor,
                    contentColor = Color.White
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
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
                            color = Color.White.copy(alpha = 0.86f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(2.dp))

            /* 右侧选集面板 */
            Surface(
                modifier = Modifier
                    .width(rightWidth)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
                color = SheetSurfaceColor,
                contentColor = Color.White,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                shadowElevation = 8.dp
            ) {
                MaterialTheme(colorScheme = PlayerOverlayColorScheme) {
                    EpisodeSheetInnerContent(
                        state = state,
                        isFullscreen = isFullscreen,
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

@Composable
private fun EpisodeSheetInnerContent(
    state: DetailUiState,
    isFullscreen: Boolean,
    onEpisodeClick: (Int, Int) -> Unit,
    onSeasonSelect: (Int) -> Unit,
    onEpisodeModeSelect: (EpisodeViewMode) -> Unit,
    onRetrySearch: () -> Unit,
    onDismiss: () -> Unit
) {
    val displayedEpisodes = state.displayedEpisodes
    val isTv = state.mediaType == MediaType.TV
    val selectedSourceIndex = state.selectedSourceIndex
    val resolution = state.seasonResolution
    val selectedPos = displayedEpisodes.indexOfFirst {
        it.originalIndex == state.selectedEpisodeIndex
    }
    val currentNumber = if (selectedPos >= 0) selectedPos + 1 else 0

    Column(modifier = Modifier.fillMaxSize()) {
        SheetHeader(
            title = "选集",
            subtitle = if (displayedEpisodes.isNotEmpty()) {
                "$currentNumber/${displayedEpisodes.size}集"
            } else {
                "暂无剧集"
            },
            onDismiss = onDismiss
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

            displayedEpisodes.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isTv) {
                            "当前季未匹配到剧集，可切换为“全部”查看。"
                        } else {
                            "暂无剧集"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.62f)
                    )
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    if (isTv && state.hasMultipleTvSeasons) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp)
                            ) {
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
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "展示方式",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.5f)
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                    SheetPillChip(
                                        label = "按季",
                                        selected = state.episodeViewMode == EpisodeViewMode.BY_SEASON,
                                        onClick = { onEpisodeModeSelect(EpisodeViewMode.BY_SEASON) }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    SheetPillChip(
                                        label = "全部",
                                        selected = state.episodeViewMode == EpisodeViewMode.ALL,
                                        onClick = { onEpisodeModeSelect(EpisodeViewMode.ALL) }
                                    )
                                }
                            }
                        }
                    }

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
                                    if (selected) SheetAccentColor else SheetButtonColor
                                )
                                .clickable {
                                    onEpisodeClick(selectedSourceIndex, indexedEpisode.originalIndex)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = numberLabel,
                                color = if (selected) SheetAccentContentColor else Color(0xFFEDEDEF),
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
}

@Composable
private fun SheetPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) SheetSelectedRowColor else SheetButtonColor,
        contentColor = if (selected) SheetAccentColor else Color.White.copy(alpha = 0.8f),
        border = BorderStroke(
            1.dp,
            if (selected) SheetAccentColor.copy(alpha = 0.45f) else Color.Transparent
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

/* ------------------------------ 画面 / 播放设置抽屉 ------------------------------ */

@Composable
private fun PlaybackSettingsSheet(
    isFullscreen: Boolean,
    currentSpeed: Float,
    resizeMode: Int,
    autoNext: Boolean,
    longPress2x: Boolean,
    rememberProgress: Boolean,
    onSelectSpeed: (Float) -> Unit,
    onSelectResizeMode: (Int) -> Unit,
    onToggleAutoNext: (Boolean) -> Unit,
    onToggleLongPress: (Boolean) -> Unit,
    onToggleRemember: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    PlayerRightSheetSurface(
        isFullscreen = isFullscreen,
        modifier = Modifier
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

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = SheetDividerColor
                )

                Text(
                    text = "倍速",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
                SPEED_OPTIONS.forEach { speed ->
                    SheetChoiceRow(
                        label = formatSpeed(speed),
                        selected = abs(speed - currentSpeed) < 0.001f,
                        onClick = { onSelectSpeed(speed) }
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = SheetDividerColor
                )

                Text(
                    text = "播放选项",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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

/* ------------------------------ 播放信息抽屉 ------------------------------ */

@Composable
private fun PlayerInfoSheet(
    request: PlaybackRequest,
    isFullscreen: Boolean,
    onDismiss: () -> Unit
) {
    PlayerRightSheetSurface(
        isFullscreen = isFullscreen,
        modifier = Modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SheetHeader(title = "播放信息", onDismiss = onDismiss)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SheetInfoBlock("线路", request.sourceName)
                SheetInfoBlock("站点", request.siteHost)
                SheetInfoBlock("剧集", request.episodeName)
                SheetInfoBlock("地址", request.url)
            }
        }
    }
}

@Composable
private fun SheetInfoBlock(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.48f)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value.ifBlank { "未知" },
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.92f)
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
    selectedTab: String,
    onSelectTab: (String) -> Unit,
    onOpenRightSheet: (Boolean) -> Unit,
    onSelectSource: (Int) -> Unit,
    onEpisodeClick: (Int, Int) -> Unit,
    onSeasonSelect: (Int) -> Unit,
    onEpisodeModeSelect: (EpisodeViewMode) -> Unit,
    onRetrySearch: () -> Unit
) {
    val isTv = state.mediaType == MediaType.TV
    val showSeasons = isTv && state.hasMultipleTvSeasons
    val effectiveTab = if (selectedTab == "seasons" && !showSeasons) "episodes" else selectedTab
    val selectedRef = state.selectedSourceRef
    val totalSources = state.allSources.size
    val safeIndex = state.selectedSourceIndex.coerceIn(0, (totalSources - 1).coerceAtLeast(0))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenRightSheet(false) }
                    .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "当前线路",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = selectedRef?.source?.name?.takeIf { it.isNotBlank() }
                            ?: "线路 ${safeIndex + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = if (selectedRef != null) {
                        buildList {
                            selectedRef.match.siteHost.takeIf { it.isNotBlank() }?.let { add(it) }
                            add("${selectedRef.source.episodeCount} 集")
                            selectedRef.match.vodRemarks.takeIf { it.isNotBlank() }?.let { add(it) }
                        }.joinToString(" · ")
                    } else {
                        "共 $totalSources 条线路"
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    onClick = { onOpenRightSheet(true) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapHoriz,
                            contentDescription = "切换线路",
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "换源",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    onClick = onRetrySearch,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "刷新片源",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            val tabs = buildList {
                add("episodes" to "选集")
                if (showSeasons) add("seasons" to "选季")
                add("sources" to "线路")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { (key, label) ->
                    val selected = effectiveTab == key
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectTab(key) }
                            .padding(vertical = 8.dp)
                            .semantics { this.selected = selected },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(18.dp)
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
                modifier = Modifier.padding(horizontal = 14.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp)
            ) {
                when (effectiveTab) {
                    "seasons" -> SeasonOptionsContent(
                        state = state,
                        onSeasonSelect = onSeasonSelect,
                        onEpisodeModeSelect = onEpisodeModeSelect
                    )

                    "sources" -> SourceGridContent(
                        state = state,
                        onSelectSource = onSelectSource
                    )

                    else -> EpisodeGridContent(
                        state = state,
                        onEpisodeClick = onEpisodeClick
                    )
                }
            }
        }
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
        Spacer(modifier = Modifier.height(8.dp))
    }
    if (isTv && state.hasMultipleTvSeasons && state.cmsUsedWholeSeriesFallback) {
        Text(
            text = "按季未命中，已回退搜索整剧源",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 200.dp),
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
        Text(
            text = "选择季",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    horizontalPadding = 14.dp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "展示方式",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.weight(1f))
            CompactOptionButton(
                label = "按季",
                selected = state.episodeViewMode == EpisodeViewMode.BY_SEASON,
                onClick = { onEpisodeModeSelect(EpisodeViewMode.BY_SEASON) },
                horizontalPadding = 12.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            CompactOptionButton(
                label = "全部",
                selected = state.episodeViewMode == EpisodeViewMode.ALL,
                onClick = { onEpisodeModeSelect(EpisodeViewMode.ALL) },
                horizontalPadding = 12.dp
            )
        }

        if (state.isLoadingSeasonDetail) {
            Spacer(modifier = Modifier.height(10.dp))
            SectionLoading("正在加载当前季信息…")
        }
        state.seasonDetailError?.takeIf { it.isNotBlank() }?.let { error ->
            Spacer(modifier = Modifier.height(8.dp))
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
        Text(
            text = "选择线路",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 200.dp),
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
    }
}

@Composable
private fun CompactOptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 6.dp
) {
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        )
    ) {
        Box(
            modifier = Modifier
                .height(40.dp)
                .padding(horizontal = horizontalPadding),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    sheetsVisible: Boolean,
    onToggleFullscreen: () -> Unit,
    onOpenInfo: () -> Unit,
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
        if (!isFullscreen) {
            screenLocked = false
            lockedUiVisible = false
            onLockStateChanged(false)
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
        controlsTick++
    }

    LaunchedEffect(exoPlayer, currentSpeed) {
        if (abs(exoPlayer.playbackParameters.speed - currentSpeed) > 0.001f) {
            exoPlayer.setPlaybackSpeed(currentSpeed)
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
                if (state == Player.STATE_READY) {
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
        sheetsVisible,
        seekPositionMs
    ) {
        if (
            controlsVisible &&
            isPlaying &&
            errorMessage == null &&
            seekPositionMs == null &&
            !sheetsVisible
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
        onLockStateChanged(true)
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
    val episodeName = detailState.selectedEpisodeName
        .orEmpty()
        .ifBlank { request.episodeName }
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

        if (controlsVisible && !sheetsVisible && !screenLocked) {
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
                                val next = nextSpeed(currentSpeed)
                                currentSpeed = next
                                viewModel.setPlaybackSpeed(next)
                                controlsTick++
                            }
                        )
                        PlayerTextAction(
                            label = "画面",
                            onClick = {
                                onOpenSettings()
                                controlsTick++
                            }
                        )
                        PlayerTextAction(
                            label = "线路",
                            onClick = {
                                onOpenSourceEpisode(true)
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

        val showLockButton = if (screenLocked) {
            lockedUiVisible
        } else {
            controlsVisible && !sheetsVisible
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

/* ------------------------------ 片源区域（全屏浮层复用） ------------------------------ */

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

private sealed interface SourceCell {
    data class Source(val index: Int, val ref: CmsSourceRef) : SourceCell
    object More : SourceCell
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

private fun compactEpisodeNumber(rawName: String, fallbackNumber: Int): String {
    val trimmed = rawName.trim()
    if (trimmed.isEmpty()) return fallbackNumber.toString()
    val number = Regex("(\\d+)").find(trimmed)?.groupValues?.getOrNull(1)?.toIntOrNull()
    return number?.toString() ?: fallbackNumber.toString()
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
