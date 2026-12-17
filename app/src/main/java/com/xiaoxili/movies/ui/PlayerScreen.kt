package com.xiaoxili.movies.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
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
import com.xiaoxili.movies.MainViewModel
import com.xiaoxili.movies.PlaybackRequest
import okhttp3.OkHttpClient
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun PlayerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val request by viewModel.playback.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (request == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "没有正在播放的剧集",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBack) {
                    Text("返回")
                }
            }
            return@Box
        }

        PlayerContent(
            request = requireNotNull(request),
            onBack = onBack
        )
    }
}

@Composable
private fun PlayerContent(
    request: PlaybackRequest,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val playUrl = remember(request.url) { extractEpisodeUrl(request.url) }
    var retryKey by remember(playUrl) { mutableIntStateOf(0) }
    var errorMessage by remember(playUrl) { mutableStateOf<String?>(null) }

    var videoWidth by remember(playUrl) { mutableIntStateOf(0) }
    var videoHeight by remember(playUrl) { mutableIntStateOf(0) }
    var bitrateBps by remember(playUrl) { mutableLongStateOf(-1L) }
    var infoExpanded by remember { mutableStateOf(false) }

    if (playUrl.isBlank() || !playUrl.startsWith("http", ignoreCase = true)) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "无效的播放地址",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBack) { Text("返回") }
            }
        }
        return
    }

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

    val activity = remember(context) { context.findActivity() }
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val info = extractVideoInfo(exoPlayer)
                if (info.width > 0 && info.height > 0) {
                    videoWidth = info.width
                    videoHeight = info.height
                }
                if (info.bitrate > 0) {
                    bitrateBps = info.bitrate
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val info = extractVideoInfo(exoPlayer)
                    if (info.width > 0 && info.height > 0) {
                        videoWidth = info.width
                        videoHeight = info.height
                    }
                    if (info.bitrate > 0) {
                        bitrateBps = info.bitrate
                    }
                    if (exoPlayer.duration > 0 && errorMessage != null) {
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
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    val bitrateText = remember(bitrateBps) {
        if (bitrateBps > 0) {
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

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = true
                    controllerShowTimeoutMs = 3000
                    controllerAutoShow = true
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setKeepContentOnPlayerReset(true)
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        tint = Color.White
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.movieTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${request.episodeName} · ${request.sourceName}",
                        color = Color(0xFFD0CEE0),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    modifier = Modifier
                        .clickable { infoExpanded = !infoExpanded },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    contentColor = Color.White
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "播放信息",
                            modifier = Modifier.size(15.dp),
                            tint = Color(0xFFE8B66B)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "$qualityText · $bitrateText",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }

            if (infoExpanded) {
                Surface(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    contentColor = Color.White
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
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

        errorMessage?.let { message ->
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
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
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onBack) {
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

/* ------------------------------ 信息行 ------------------------------ */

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

/**
 * 采集站剧集串常见形态：
 *  - "第1集$https://a.com/1.m3u8#第2集$https://a.com/2.m3u8"
 *  - 多线路组用 "$$$" 分隔
 * 这里只取第一条可播放的地址，保证传进来的脏串也能播。
 */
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
                    bitrate = format.bitrate
                }
                if (width > 0 && bitrate > 0) break
            }
            if (width > 0 && bitrate > 0) break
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

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
