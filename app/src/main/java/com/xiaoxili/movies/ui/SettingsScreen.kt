package com.xiaoxili.movies.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.Coil
import com.xiaoxili.movies.data.AppConfig
import com.xiaoxili.movies.data.CmsApi
import com.xiaoxili.movies.data.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.io.walkTopDown

private const val DISCLAIMER_TEXT = """本软件为开源影视聚合播放器框架，仅提供界面与播放能力，不生产、不存储、不托管、不内置任何影视内容、采集站接口或 TMDB API Key。

1. 所有片源地址、采集站域名、TVBox 配置均由用户自行填写和配置。用户应自行确认所配置来源的合法性与稳定性，并自行承担由此产生的全部责任。
2. 本软件不提供任何破解、盗版或规避版权保护的技术。请遵守所在地区法律法规及版权规定，仅将本软件用于个人学习、研究与合法内容播放。
3. 影视元数据来自 TMDB，相关版权归 TMDB 及其权利人所有；播放地址由用户配置的第三方采集站提供，本软件无法控制其内容。
4. 因使用本软件或配置第三方来源导致的任何版权纠纷、数据丢失、设备损坏或其他损失，均由用户自行承担，软件作者与贡献者不承担任何责任。
5. 若你不同意上述条款，请立即停止使用并卸载本软件。继续使用或点击“我已阅读并同意”即表示你已理解并接受本声明。"""

private const val SECTION_APPEARANCE = "appearance"
private const val SECTION_TMDB = "tmdb"
private const val SECTION_CMS = "cms"
private const val SECTION_STORAGE = "storage"
private const val SECTION_DISCLAIMER = "disclaimer"

private enum class ClearTarget {
    CACHE,
    HISTORY,
    PROGRESS
}

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CinemaRadius.Card),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, LocalCinemaColors.current.cardBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
private fun SettingsGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun SettingsInnerDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun SettingsCollapsibleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.size(8.dp))
        Icon(
            imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            contentDescription = if (expanded) "收起" else "展开",
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ThemeOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(CinemaRadius.Item),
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
                LocalCinemaColors.current.cardBorder
            }
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StorageActionRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    actionEnabled: Boolean,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.size(8.dp))
        TextButton(
            onClick = onAction,
            enabled = actionEnabled,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp)
        ) {
            Text(actionLabel, style = MaterialTheme.typography.labelMedium)
        }
    }
}

private fun readClipboardText(context: Context): String {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return ""
    val clip = clipboard.primaryClip ?: return ""
    if (clip.itemCount <= 0) return ""
    return clip.getItemAt(0).coerceToText(context)?.toString()?.trim().orEmpty()
}

private suspend fun calculateCacheSize(context: Context): Long = withContext(Dispatchers.IO) {
    val dir = context.cacheDir
    if (dir == null || !dir.exists()) return@withContext 0L
    runCatching {
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1.0) return "$bytes B"
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onClearHistory: () -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val config = remember { AppConfig.get(context) }

    var expandedSection by rememberSaveable { mutableStateOf("") }

    var apiKey by rememberSaveable { mutableStateOf(config.tmdbApiKey) }
    var savedApiKey by rememberSaveable { mutableStateOf(config.tmdbApiKey) }
    var showKey by remember { mutableStateOf(false) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }
    var tmdbSavedFeedback by remember { mutableStateOf(false) }

    var cmsDomainsInput by rememberSaveable {
        mutableStateOf(config.cmsDomains.joinToString("\n"))
    }
    var savedCmsInput by rememberSaveable {
        mutableStateOf(config.cmsDomains.joinToString("\n"))
    }
    var cmsSaveMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var cmsMessageIsError by rememberSaveable { mutableStateOf(false) }

    var tvBoxUrl by rememberSaveable { mutableStateOf("") }
    var isImporting by remember { mutableStateOf(false) }
    var importMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var importIsError by rememberSaveable { mutableStateOf(false) }

    var disclaimerAccepted by remember { mutableStateOf(config.disclaimerAccepted) }
    var showDisclaimerDialog by remember { mutableStateOf(false) }

    var cacheSizeBytes by remember { mutableStateOf<Long?>(null) }
    var isClearingCache by remember { mutableStateOf(false) }
    var historyCount by remember { mutableStateOf(config.watchHistory.size) }
    var progressCount by remember { mutableStateOf(config.playbackProgress.size) }
    var storageFeedback by remember { mutableStateOf<String?>(null) }
    var pendingClearTarget by remember { mutableStateOf<ClearTarget?>(null) }

    LaunchedEffect(Unit) {
        cacheSizeBytes = calculateCacheSize(context)
    }

    LaunchedEffect(tmdbSavedFeedback) {
        if (tmdbSavedFeedback) {
            delay(1500)
            tmdbSavedFeedback = false
        }
    }

    LaunchedEffect(storageFeedback) {
        if (storageFeedback != null) {
            delay(1500)
            storageFeedback = null
        }
    }

    val tmdbDirty = apiKey.trim() != savedApiKey.trim()
    val cmsDirty = remember(cmsDomainsInput, savedCmsInput) {
        AppConfig.normalizeDomains(cmsDomainsInput.lines()) !=
            AppConfig.normalizeDomains(savedCmsInput.lines())
    }
    val savedCmsCount = remember(savedCmsInput) {
        AppConfig.normalizeDomains(savedCmsInput.lines()).size
    }

    val toggleSection: (String) -> Unit = { key ->
        expandedSection = if (expandedSection == key) "" else key
    }

    if (showDisclaimerDialog) {
        AlertDialog(
            onDismissRequest = { showDisclaimerDialog = false },
            title = { Text("免责声明与使用协议") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = DISCLAIMER_TEXT,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        config.disclaimerAccepted = true
                        disclaimerAccepted = true
                        showDisclaimerDialog = false
                    }
                ) {
                    Text("我已阅读并同意")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisclaimerDialog = false }) {
                    Text("关闭")
                }
            }
        )
    }

    pendingClearTarget?.let { target ->
        val dialogTitle = when (target) {
            ClearTarget.CACHE -> "清除图片缓存"
            ClearTarget.HISTORY -> "清除观看历史"
            ClearTarget.PROGRESS -> "清除播放进度"
        }
        val dialogMessage = when (target) {
            ClearTarget.CACHE -> "确定清除图片缓存？将删除已缓存的封面与剧照，不影响收藏、历史与配置。"
            ClearTarget.HISTORY -> "确定清除观看历史？清除后不可恢复。"
            ClearTarget.PROGRESS -> "确定清除播放进度？清除后不可恢复。"
        }
        AlertDialog(
            onDismissRequest = { pendingClearTarget = null },
            title = { Text(dialogTitle) },
            text = {
                Text(
                    text = dialogMessage,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingClearTarget = null
                        when (target) {
                            ClearTarget.CACHE -> {
                                if (!isClearingCache) {
                                    scope.launch {
                                        isClearingCache = true
                                        try {
                                            withContext(Dispatchers.IO) {
                                                val loader = Coil.imageLoader(context)
                                                loader.memoryCache?.clear()
                                                loader.diskCache?.clear()
                                            }
                                            cacheSizeBytes = calculateCacheSize(context)
                                            storageFeedback = "已清除图片缓存"
                                        } catch (e: Exception) {
                                            storageFeedback = "清除失败"
                                        } finally {
                                            isClearingCache = false
                                        }
                                    }
                                }
                            }

                            ClearTarget.HISTORY -> {
                                onClearHistory()
                                historyCount = 0
                                storageFeedback = "已清除观看历史"
                            }

                            ClearTarget.PROGRESS -> {
                                config.clearAllPlaybackProgress()
                                progressCount = 0
                                storageFeedback = "已清除播放进度"
                            }
                        }
                    }
                ) {
                    Text("清除")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingClearTarget = null }) {
                    Text("取消")
                }
            }
        )
    }

    val themeLabel = when (themeMode) {
        ThemeMode.SYSTEM -> "跟随系统"
        ThemeMode.LIGHT -> "浅色"
        ThemeMode.DARK -> "深色"
    }

    val cacheSizeText = cacheSizeBytes?.let { formatBytes(it) } ?: "计算中…"
    val storageSubtitle = "缓存 $cacheSizeText · 历史 $historyCount · 进度 $progressCount"

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "设置",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = CinemaSpacing.ScreenH,
                    vertical = 8.dp
                ),
            verticalArrangement = Arrangement.spacedBy(CinemaSpacing.SectionGap)
        ) {
            /* 分组：外观 */
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsGroupLabel("外观")
                SettingsCard {
                    SettingsCollapsibleRow(
                        icon = Icons.Outlined.Palette,
                        title = "外观",
                        subtitle = themeLabel,
                        expanded = expandedSection == SECTION_APPEARANCE,
                        onClick = { toggleSection(SECTION_APPEARANCE) }
                    )
                    AnimatedVisibility(
                        visible = expandedSection == SECTION_APPEARANCE,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsInnerDivider()
                            Column(
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 12.dp,
                                    bottom = 16.dp
                                )
                            ) {
                                Text(
                                    text = "跟随系统，或固定浅色 / 深色。切换后立即生效并记住选择。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemeOptionChip(
                                        label = "跟随系统",
                                        selected = themeMode == ThemeMode.SYSTEM,
                                        onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ThemeOptionChip(
                                        label = "浅色",
                                        selected = themeMode == ThemeMode.LIGHT,
                                        onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ThemeOptionChip(
                                        label = "深色",
                                        selected = themeMode == ThemeMode.DARK,
                                        onClick = { onThemeModeChange(ThemeMode.DARK) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            /* 分组：内容源（TMDB + 采集站） */
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsGroupLabel("内容源")
                SettingsCard {
                    /* TMDB API Key */
                    SettingsCollapsibleRow(
                        icon = Icons.Outlined.Key,
                        title = "TMDB API Key",
                        subtitle = if (savedApiKey.isNotBlank()) "已配置" else "未配置",
                        expanded = expandedSection == SECTION_TMDB,
                        onClick = { toggleSection(SECTION_TMDB) }
                    )
                    AnimatedVisibility(
                        visible = expandedSection == SECTION_TMDB,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsInnerDivider()
                            Column(
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 12.dp,
                                    bottom = 16.dp
                                )
                            ) {
                                Text(
                                    text = "首页榜单与筛选数据来自 TMDB。Key 仅保存在本机 SharedPreferences，不会写入源码或上传。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = apiKey,
                                    onValueChange = {
                                        apiKey = it
                                        if (errorText != null) errorText = null
                                        if (tmdbSavedFeedback) tmdbSavedFeedback = false
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(CinemaRadius.Input),
                                    label = { Text("在这里粘贴 API Key") },
                                    placeholder = { Text("TMDB v3 API Key 或 v4 Read Access Token") },
                                    isError = errorText != null,
                                    supportingText = {
                                        if (errorText != null) {
                                            Text(text = errorText.orEmpty())
                                        }
                                    },
                                    visualTransformation = if (showKey) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    trailingIcon = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    val pasted = readClipboardText(context)
                                                    if (pasted.isEmpty()) {
                                                        errorText = "剪贴板为空"
                                                    } else {
                                                        apiKey = pasted
                                                        errorText = null
                                                        tmdbSavedFeedback = false
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ContentPaste,
                                                    contentDescription = "粘贴",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { showKey = !showKey }) {
                                                Icon(
                                                    imageVector = if (showKey) {
                                                        Icons.Outlined.VisibilityOff
                                                    } else {
                                                        Icons.Outlined.Visibility
                                                    },
                                                    contentDescription = if (showKey) "隐藏 Key" else "显示 Key",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        val trimmed = apiKey.trim()
                                        if (trimmed.isEmpty()) {
                                            errorText = "请输入 TMDB API Key"
                                        } else {
                                            config.tmdbApiKey = trimmed
                                            savedApiKey = trimmed
                                            errorText = null
                                            tmdbSavedFeedback = true
                                            onSaved()
                                        }
                                    },
                                    enabled = tmdbDirty && !tmdbSavedFeedback,
                                    shape = RoundedCornerShape(CinemaRadius.Item),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("保存")
                                }
                                if (tmdbSavedFeedback) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "已保存",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "申请地址：https://www.themoviedb.org/settings/api",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    /* 采集站配置 */
                    SettingsCollapsibleRow(
                        icon = Icons.Outlined.Dns,
                        title = "采集站配置",
                        subtitle = if (savedCmsCount > 0) {
                            "已配置 $savedCmsCount 个站点"
                        } else {
                            "未配置"
                        },
                        expanded = expandedSection == SECTION_CMS,
                        onClick = { toggleSection(SECTION_CMS) }
                    )
                    AnimatedVisibility(
                        visible = expandedSection == SECTION_CMS,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsInnerDivider()
                            Column(
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 12.dp,
                                    bottom = 16.dp
                                )
                            ) {
                                Text(
                                    text = "每行填写一个纯苹果CMS v10采集站基础域名，只填写到域名，不要带接口路径。保存时会自动补全 https://、去除末尾斜杠并去重。软件不内置任何源地址。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = cmsDomainsInput,
                                    onValueChange = {
                                        cmsDomainsInput = it
                                        if (cmsSaveMessage != null) {
                                            cmsSaveMessage = null
                                            cmsMessageIsError = false
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(CinemaRadius.Input),
                                    label = { Text("采集站基础域名") },
                                    placeholder = {
                                        Text("https://cms-a.example.com\nhttps://cms-b.example.com")
                                    },
                                    minLines = 3,
                                    maxLines = 6,
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                val pasted = readClipboardText(context)
                                                if (pasted.isEmpty()) {
                                                    cmsSaveMessage = "剪贴板为空"
                                                    cmsMessageIsError = true
                                                } else {
                                                    val existing = cmsDomainsInput
                                                        .lines()
                                                        .map { it.trim() }
                                                        .filter { it.isNotEmpty() }
                                                    val newLines = pasted
                                                        .lines()
                                                        .map { it.trim() }
                                                        .filter { it.isNotEmpty() }
                                                    val merged = (existing + newLines)
                                                        .distinctBy { it.lowercase() }
                                                    cmsDomainsInput = merged.joinToString("\n")
                                                    cmsSaveMessage = null
                                                    cmsMessageIsError = false
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentPaste,
                                                contentDescription = "粘贴",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = "导入 TVBox JSON 聚合源",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "支持单仓 sites/sources，或多仓 urls。会自动提取 type=1 的苹果CMS接口并转为基础域名。软件不内置任何源地址，需自行填写你信任的配置地址。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = tvBoxUrl,
                                    onValueChange = {
                                        tvBoxUrl = it
                                        if (importMessage != null) {
                                            importMessage = null
                                            importIsError = false
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(CinemaRadius.Input),
                                    label = { Text("TVBox JSON 地址") },
                                    placeholder = { Text("https://example.com/tvbox.json") },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                val pasted = readClipboardText(context)
                                                if (pasted.isEmpty()) {
                                                    importMessage = "剪贴板为空"
                                                    importIsError = true
                                                } else {
                                                    val firstLine = pasted
                                                        .lineSequence()
                                                        .map { it.trim() }
                                                        .firstOrNull { it.isNotEmpty() }
                                                        .orEmpty()
                                                    if (firstLine.isEmpty()) {
                                                        importMessage = "剪贴板为空"
                                                        importIsError = true
                                                    } else {
                                                        tvBoxUrl = firstLine
                                                        importMessage = null
                                                        importIsError = false
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentPaste,
                                                contentDescription = "粘贴",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        if (isImporting) return@Button
                                        val url = tvBoxUrl.trim()
                                        if (url.isEmpty()) {
                                            importMessage = "请输入 TVBox JSON 地址"
                                            importIsError = true
                                            return@Button
                                        }

                                        scope.launch {
                                            isImporting = true
                                            importMessage = null
                                            try {
                                                val apis = CmsApi(config).fetchTvBoxApis(url)
                                                if (apis.isEmpty()) {
                                                    importMessage = "未找到 type=1 的苹果CMS接口"
                                                    importIsError = true
                                                } else {
                                                    val existing = cmsDomainsInput
                                                        .lines()
                                                        .map { it.trim() }
                                                        .filter { it.isNotEmpty() }

                                                    val merged = AppConfig.normalizeDomains(existing + apis)
                                                    val mergedText = merged.joinToString("\n")
                                                    cmsDomainsInput = mergedText
                                                    savedCmsInput = mergedText
                                                    config.cmsDomains = merged

                                                    val added = (merged.size - existing.size).coerceAtLeast(0)
                                                    importMessage =
                                                        "已导入 ${apis.size} 个接口（新增 $added 个），当前共 ${merged.size} 个站点，已保存"
                                                    importIsError = false
                                                    cmsSaveMessage =
                                                        "采集站配置已保存（共 ${merged.size} 个站点）"
                                                    cmsMessageIsError = false
                                                    tvBoxUrl = ""
                                                }
                                            } catch (e: Exception) {
                                                importMessage =
                                                    e.message?.takeIf { it.isNotBlank() } ?: "导入失败"
                                                importIsError = true
                                            } finally {
                                                isImporting = false
                                            }
                                        }
                                    },
                                    enabled = !isImporting,
                                    shape = RoundedCornerShape(CinemaRadius.Item),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isImporting) "正在导入…" else "导入 TVBox 源")
                                }
                                importMessage?.let { message ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (importIsError) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        val domains = cmsDomainsInput
                                            .lines()
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }

                                        config.cmsDomains = domains

                                        val saved = config.cmsDomains
                                        val savedText = saved.joinToString("\n")
                                        cmsDomainsInput = savedText
                                        savedCmsInput = savedText
                                        cmsSaveMessage = if (saved.isEmpty()) {
                                            "已保存，当前未配置采集站"
                                        } else {
                                            "采集站配置已保存（共 ${saved.size} 个站点）"
                                        }
                                        cmsMessageIsError = false
                                    },
                                    enabled = cmsDirty,
                                    shape = RoundedCornerShape(CinemaRadius.Item),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("保存采集站")
                                }
                                cmsSaveMessage?.let { message ->
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = message,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (cmsMessageIsError) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            /* 分组：存储与数据 */
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsGroupLabel("存储与数据")
                SettingsCard {
                    SettingsCollapsibleRow(
                        icon = Icons.Outlined.Storage,
                        title = "存储与数据",
                        subtitle = storageSubtitle,
                        expanded = expandedSection == SECTION_STORAGE,
                        onClick = { toggleSection(SECTION_STORAGE) }
                    )
                    AnimatedVisibility(
                        visible = expandedSection == SECTION_STORAGE,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsInnerDivider()
                            StorageActionRow(
                                title = "图片缓存",
                                subtitle = cacheSizeBytes?.let { "已缓存 ${formatBytes(it)}" }
                                    ?: "正在统计…",
                                actionLabel = if (isClearingCache) "清除中…" else "清除",
                                actionEnabled = !isClearingCache,
                                onAction = { pendingClearTarget = ClearTarget.CACHE }
                            )
                            SettingsInnerDivider()
                            StorageActionRow(
                                title = "观看历史",
                                subtitle = "$historyCount 条记录",
                                actionLabel = "清除",
                                actionEnabled = historyCount > 0,
                                onAction = { pendingClearTarget = ClearTarget.HISTORY }
                            )
                            SettingsInnerDivider()
                            StorageActionRow(
                                title = "播放进度",
                                subtitle = "$progressCount 条记录",
                                actionLabel = "清除",
                                actionEnabled = progressCount > 0,
                                onAction = { pendingClearTarget = ClearTarget.PROGRESS }
                            )
                            storageFeedback?.let { message ->
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        bottom = 12.dp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            /* 分组：合规 */
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsGroupLabel("合规")
                SettingsCard {
                    SettingsCollapsibleRow(
                        icon = Icons.Outlined.Description,
                        title = "免责声明",
                        subtitle = if (disclaimerAccepted) "已同意" else "未同意",
                        expanded = expandedSection == SECTION_DISCLAIMER,
                        onClick = { toggleSection(SECTION_DISCLAIMER) }
                    )
                    AnimatedVisibility(
                        visible = expandedSection == SECTION_DISCLAIMER,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsInnerDivider()
                            Column(
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 12.dp,
                                    bottom = 16.dp
                                )
                            ) {
                                Text(
                                    text = "本软件不内置任何影视内容、采集站接口或 API Key。所有片源与配置均由用户自行提供，使用风险由用户自行承担。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                if (disclaimerAccepted) {
                                    OutlinedButton(
                                        onClick = {},
                                        enabled = false,
                                        shape = RoundedCornerShape(CinemaRadius.Item),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("已同意免责声明")
                                    }
                                } else {
                                    Button(
                                        onClick = { showDisclaimerDialog = true },
                                        shape = RoundedCornerShape(CinemaRadius.Item),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("查看并同意免责声明")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
