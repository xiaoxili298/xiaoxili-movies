package com.xiaoxili.movies.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.ViewCompat
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.xiaoxili.movies.PlaybackRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import okhttp3.OkHttpClient
import java.util.Locale
import java.util.concurrent.TimeUnit

private val PlayerAccent = Color(0xFFE8B66B)
private const val CONTROLS_AUTO_HIDE_MS = 3500L
private const val SEEK_STEP_MS = 10_000L
private val EMBEDDED_PROGRESS_TOUCH_HEIGHT = 40.dp

/**
 * 详情页顶部内嵌使用的播放器。
 * 播放器自身不决定页面层级：由调用方通过 modifier 控制内嵌 16:9 区域或全屏覆盖，
 * 但内部 ExoPlayer 始终在同一个调用位置创建，横屏/退出全屏不会重建播放器。
 */
@Composable
fun PlayerPane(
    request: PlaybackRequest,
    isFullscreen: Boolean,
    topInset: Dp,
    onToggleFullscreen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val playUrl = remember(request.url) { extractEpisodeUrl(request.url) }
    var retryKey by remember(playUrl) { mutableIntStateOf(0) }
    var errorMessage by remember(playUrl) { mutableStateOf<String?>(null) }

    var videoWidth by remember(playUrl) { mutableIntStateOf(0) }
    var videoHeight by remember(playUrl) { mutableIntStateOf(0) }
    var bitrateBps by remember(playUrl) { mutableLongStateOf(-1L) }
    var infoExpanded by remember { mutableStateOf(false) }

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

    /* ------------------------ 全屏 / 系统栏 / 屏幕常亮 ------------------------ */

    val activity = remember(context) { context.findActivity() }
    val window = activity?.window
    val insetsController = remember(window) {
        window?.let { WindowCompat.getInsetsController(it, it.decorView) }
    }
    // 这些状态用 rememberSaveable 保存，Activity 重建后仍能恢复进入播放器前的值。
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

    // 页面级副作用：播放期间保持屏幕常亮；正常关闭播放器时恢复进入前的方向、系统栏状态与图标颜色。
    // Activity 因配置变更重建时只清理常亮标记，方向和系统栏交给新 Activity 处理。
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

    // 内嵌播放时锁定竖屏；全屏时锁定横屏（允许横屏正反方向）。
    // 只有手动全屏状态（isFullscreen）决定方向，关闭播放器后恢复进入前的方向设置。
    LaunchedEffect(activity, isFullscreen) {
        if (activity != null) {
            activity.requestedOrientation = if (isFullscreen) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
    }

    // 全屏隐藏全部系统栏；内嵌隐藏状态栏但保留导航栏，状态栏高度由详情页黑色占位保留。
    LaunchedEffect(insetsController, isFullscreen) {
        val controller = insetsController ?: return@LaunchedEffect
        if (isFullscreen) {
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

    // 信息面板显示时返回键先关闭面板；全屏时返回键退出全屏。
    BackHandler(enabled = infoExpanded) {
        infoExpanded = false
    }
    BackHandler(enabled = !infoExpanded && isFullscreen) {
        onToggleFullscreen()
    }

    /* ------------------------------ 播放器 ------------------------------ */

    val dataSourceFactory = remember {
        OkHttpDataSource.Factory(
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        ).setUserAgent(
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/122.0 Mobile Safari/537.36"
        )
    }

    val exoPlayer = remember(playUrl, retryKey) {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
            .apply {
                setMediaItem(buildMediaItem(playUrl))
                prepare()
                playWhenReady = true
                setHandleAudioBecomingNoisy(true)
            }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    var isPlaying by remember(exoPlayer) { mutableStateOf(false) }
    var playbackState by remember(exoPlayer) { mutableIntStateOf(Player.STATE_IDLE) }
    var durationMs by remember(exoPlayer) { mutableLongStateOf(0L) }
    var positionMs by remember(exoPlayer) { mutableLongStateOf(0L) }
    var bufferedPositionMs by remember(exoPlayer) { mutableLongStateOf(0L) }
    var seekPositionMs by remember(exoPlayer) { mutableStateOf<Long?>(null) }
    var controlsVisible by remember(exoPlayer) { mutableStateOf(true) }
    var controlsTick by remember(exoPlayer) { mutableIntStateOf(0) }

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

    // 进度轮询：只更新 Compose 状态，不改动播放器控制逻辑。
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

    // 控制层自动隐藏：播放中且未打开播放信息面板时隐藏；暂停、缓冲或出错时保持。
    LaunchedEffect(
        controlsVisible,
        isPlaying,
        controlsTick,
        playbackState,
        errorMessage,
        isFullscreen,
        infoExpanded,
        seekPositionMs
    ) {
        if (
            controlsVisible &&
            isPlaying &&
            errorMessage == null &&
            seekPositionMs == null &&
            !infoExpanded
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

    /* ------------------------------ 播放器界面 ------------------------------ */

    Box(
        modifier = modifier
            .background(Color.Black)
            .clipToBounds()
            .padding(top = topInset)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    setPlayer(exoPlayer)
                    // 不使用 Media3 默认控制栏，控制 UI 全部由 Compose 绘制。
                    setUseController(false)
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    setResizeMode(AspectRatioFrameLayout.RESIZE_MODE_FIT)
                    setKeepContentOnPlayerReset(true)
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    setBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.setPlayer(exoPlayer)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // 非全屏底部渐隐暗角：衬托进度条，并与详情页过渡区域衔接。
        if (!isFullscreen) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(EMBEDDED_PROGRESS_TOUCH_HEIGHT)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.55f)
                        )
                    )
            )
        }

        // 点击视频区域显示 / 隐藏控制层。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures {
                        controlsVisible = !controlsVisible
                        controlsTick++
                        if (!controlsVisible) {
                            infoExpanded = false
                        }
                    }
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
            if (controlsVisible && !infoExpanded) {
                PlayerTopBar(
                    title = request.movieTitle,
                    infoExpanded = infoExpanded,
                    isFullscreen = true,
                    onBack = onToggleFullscreen,
                    onToggleInfo = {
                        infoExpanded = !infoExpanded
                        controlsTick++
                    },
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
                    onSeekPreview = handleSeekPreview,
                    onSeekCommit = handleSeekCommit,
                    onSeekCancel = handleSeekCancel,
                    onRewind = { seekBy(-SEEK_STEP_MS) },
                    onPlayPause = togglePlay,
                    onForward = { seekBy(SEEK_STEP_MS) },
                    onInteraction = { controlsTick++ },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        } else {
            if (controlsVisible && !infoExpanded) {
                // 非全屏：仅保留播放按钮、右下角详情/全屏按钮与贴底进度条。
                if (playbackState != Player.STATE_BUFFERING) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.22f),
                                shape = CircleShape
                            )
                            .clickable(onClick = togglePlay),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) {
                                Icons.Filled.Pause
                            } else {
                                Icons.Filled.PlayArrow
                            },
                            contentDescription = if (isPlaying) "暂停" else "播放",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 8.dp,
                            bottom = EMBEDDED_PROGRESS_TOUCH_HEIGHT + 4.dp
                        ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.22f),
                                shape = CircleShape
                            )
                            .clickable {
                                infoExpanded = !infoExpanded
                                controlsVisible = true
                                controlsTick++
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "播放信息",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.22f),
                                shape = CircleShape
                            )
                            .clickable {
                                onToggleFullscreen()
                                controlsTick++
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fullscreen,
                            contentDescription = "全屏",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                PlayerProgressBar(
                    progressFraction = progressFraction,
                    bufferedFraction = bufferedFraction,
                    enabled = maxDurationMs > 0L,
                    onSeekPreview = handleSeekPreview,
                    onSeekCommit = handleSeekCommit,
                    onSeekCancel = handleSeekCancel,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    touchHeight = EMBEDDED_PROGRESS_TOUCH_HEIGHT
                )
            }
        }

        if (infoExpanded) {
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
                            Button(
                                onClick = {
                                    errorMessage = null
                                    bitrateBps = -1L
                                    videoWidth = 0
                                    videoHeight = 0
                                    retryKey += 1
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

/* ------------------------------ 控制层与信息面板 ------------------------------ */

@Composable
private fun PlayerTopBar(
    title: String,
    infoExpanded: Boolean,
    isFullscreen: Boolean,
    onBack: () -> Unit,
    onToggleInfo: () -> Unit,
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

        IconButton(onClick = onToggleInfo) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = if (infoExpanded) "收起播放信息" else "播放信息",
                tint = if (infoExpanded) PlayerAccent else Color.White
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
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    onSeekCancel: () -> Unit,
    onRewind: () -> Unit,
    onPlayPause: () -> Unit,
    onForward: () -> Unit,
    onInteraction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.72f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) { onInteraction() }
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatTime(currentPositionMs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(start = 6.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = formatTime(durationMs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }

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
                }
            }
        }

        PlayerProgressBar(
            progressFraction = progressFraction,
            bufferedFraction = bufferedFraction,
            enabled = durationMs > 0L,
            onSeekPreview = onSeekPreview,
            onSeekCommit = onSeekCommit,
            onSeekCancel = onSeekCancel,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PlayerProgressBar(
    progressFraction: Float,
    bufferedFraction: Float,
    enabled: Boolean,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    onSeekCancel: () -> Unit,
    modifier: Modifier = Modifier,
    touchHeight: Dp = 28.dp
) {
    val playedColor = Color.White
    val bufferedColor = Color.White.copy(alpha = 0.30f)
    val trackColor = Color.White.copy(alpha = 0.16f)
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
        val lineHeight = 3.dp.toPx()
        val lineTop = size.height - lineHeight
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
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
            shape = RoundedCornerShape(if (isFullscreen) 14.dp else 10.dp),
            color = Color(0xFF15171F),
            contentColor = Color.White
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
                        horizontal = if (isFullscreen) 14.dp else 10.dp,
                        vertical = if (isFullscreen) 10.dp else 8.dp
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
                        color = PlayerAccent,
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
                            tint = Color.White,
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

@Composable
private fun InfoRow(label: String, value: String, maxLines: Int = 1) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFB6B3C4),
            modifier = Modifier.width(52.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            modifier = Modifier.weight(1f),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/* ------------------------------ 解析与工具 ------------------------------ */

private data class VideoInfo(
    val width: Int,
    val height: Int,
    val bitrate: Long
)

private fun extractEpisodeUrl(raw: String): String {
    var text = raw.trim()
    if (text.isEmpty()) return ""

    if (text.contains("$$$")) {
        val groups = text.split("$$$")
        text = groups.firstOrNull { it.contains("http", ignoreCase = true) } ?: groups.first()
    }

    if (text.contains("#")) {
        val items = text.split("#")
        text = items.firstOrNull {
            it.contains("http://", ignoreCase = true) || it.contains("https://", ignoreCase = true)
        } ?: items.first()
    }

    val dollarIndex = text.indexOf('$')
    if (dollarIndex >= 0) {
        val candidate = text.substring(dollarIndex + 1).trim()
        if (candidate.startsWith("http", ignoreCase = true)) {
            text = candidate
        }
    }

    return text.trim()
}

private fun buildMediaItem(url: String): MediaItem {
    val lower = url.lowercase(Locale.US)
    val builder = MediaItem.Builder().setUri(url)
    when {
        lower.contains(".m3u8") -> builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        lower.contains(".mpd") -> builder.setMimeType(MimeTypes.APPLICATION_MPD)
        lower.contains(".mp4") -> builder.setMimeType(MimeTypes.VIDEO_MP4)
    }
    return builder.build()
}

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

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
