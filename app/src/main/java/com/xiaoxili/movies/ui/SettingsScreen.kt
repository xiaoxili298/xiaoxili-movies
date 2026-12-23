package com.xiaoxili.movies.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.xiaoxili.movies.data.AppConfig
import com.xiaoxili.movies.data.CmsApi
import com.xiaoxili.movies.data.ThemeMode
import kotlinx.coroutines.launch

private const val DISCLAIMER_TEXT = """本软件为开源影视聚合播放器框架，仅提供界面与播放能力，不生产、不存储、不托管、不内置任何影视内容、采集站接口或 TMDB API Key。

1. 所有片源地址、采集站域名、TVBox 配置均由用户自行填写和配置。用户应自行确认所配置来源的合法性与稳定性，并自行承担由此产生的全部责任。
2. 本软件不提供任何破解、盗版或规避版权保护的技术。请遵守所在地区法律法规及版权规定，仅将本软件用于个人学习、研究与合法内容播放。
3. 影视元数据来自 TMDB，相关版权归 TMDB 及其权利人所有；播放地址由用户配置的第三方采集站提供，本软件无法控制其内容。
4. 因使用本软件或配置第三方来源导致的任何版权纠纷、数据丢失、设备损坏或其他损失，均由用户自行承担，软件作者与贡献者不承担任何责任。
5. 若你不同意上述条款，请立即停止使用并卸载本软件。继续使用或点击“我已阅读并同意”即表示你已理解并接受本声明。"""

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
            modifier = Modifier
                .fillMaxWidth()
                .padding(CinemaSpacing.CardPadding),
            content = content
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apiKey by rememberSaveable {
        mutableStateOf(AppConfig.get(context).tmdbApiKey)
    }
    var showKey by remember { mutableStateOf(false) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    var cmsDomainsInput by rememberSaveable {
        mutableStateOf(AppConfig.get(context).cmsDomains.joinToString("\n"))
    }
    var cmsSaveMessage by rememberSaveable { mutableStateOf<String?>(null) }

    var tvBoxUrl by rememberSaveable { mutableStateOf("") }
    var isImporting by remember { mutableStateOf(false) }
    var importMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var importIsError by rememberSaveable { mutableStateOf(false) }

    var disclaimerAccepted by remember {
        mutableStateOf(AppConfig.get(context).disclaimerAccepted)
    }
    var showDisclaimerDialog by remember { mutableStateOf(false) }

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
                        AppConfig.get(context).disclaimerAccepted = true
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
            /* 卡片 0：外观 */
            SettingsCard {
                Text(
                    text = "外观",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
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

            /* 卡片 1：免责声明 */
            SettingsCard {
                Text(
                    text = "免责声明",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "本软件不内置任何影视内容、采集站接口或 API Key。所有片源与配置均由用户自行提供，使用风险由用户自行承担。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showDisclaimerDialog = true },
                    shape = RoundedCornerShape(CinemaRadius.Item),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (disclaimerAccepted) {
                            "已阅读并同意免责声明（点击查看）"
                        } else {
                            "查看并同意免责声明"
                        }
                    )
                }
            }

            /* 卡片 2：TMDB API Key */
            SettingsCard {
                Text(
                    text = "TMDB API Key",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "首页榜单与筛选数据来自 TMDB。Key 仅保存在本机 SharedPreferences，不会写入源码或上传。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = {
                        apiKey = it
                        if (errorText != null) errorText = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(CinemaRadius.Input),
                    label = {
                        Text("在这里粘贴 API Key")
                    },
                    placeholder = {
                        Text("TMDB v3 API Key 或 v4 Read Access Token")
                    },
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
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showKey) "隐藏 Key" else "显示 Key"
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        val trimmed = apiKey.trim()
                        if (trimmed.isEmpty()) {
                            errorText = "请输入 TMDB API Key"
                        } else {
                            AppConfig.get(context).tmdbApiKey = trimmed
                            errorText = null
                            onSaved()
                        }
                    },
                    shape = RoundedCornerShape(CinemaRadius.Item),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("保存并返回")
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "申请地址：https://www.themoviedb.org/settings/api",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            /* 卡片 3：采集站 + TVBox 导入 */
            SettingsCard {
                Text(
                    text = "采集站配置",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "每行填写一个纯苹果CMS v10采集站基础域名，只填写到域名，不要带接口路径。保存时会自动补全 https://、去除末尾斜杠并去重。软件不内置任何源地址。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = cmsDomainsInput,
                    onValueChange = {
                        cmsDomainsInput = it
                        if (cmsSaveMessage != null) cmsSaveMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(CinemaRadius.Input),
                    label = {
                        Text("采集站基础域名")
                    },
                    placeholder = {
                        Text("https://cms-a.example.com\nhttps://cms-b.example.com")
                    },
                    minLines = 3,
                    maxLines = 6
                )

                Spacer(modifier = Modifier.height(18.dp))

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
                        if (importMessage != null) importMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(CinemaRadius.Input),
                    label = {
                        Text("TVBox JSON 地址")
                    },
                    placeholder = {
                        Text("https://example.com/tvbox.json")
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
                                val config = AppConfig.get(context)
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
                                    cmsDomainsInput = merged.joinToString("\n")
                                    config.cmsDomains = merged

                                    val added = (merged.size - existing.size).coerceAtLeast(0)
                                    importMessage = "已导入 ${apis.size} 个接口（新增 $added 个），当前共 ${merged.size} 个站点，已保存"
                                    importIsError = false
                                    cmsSaveMessage = "采集站配置已保存（共 ${merged.size} 个站点）"
                                }
                            } catch (e: Exception) {
                                importMessage = e.message?.takeIf { it.isNotBlank() } ?: "导入失败"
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

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        val domains = cmsDomainsInput
                            .lines()
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }

                        AppConfig.get(context).cmsDomains = domains

                        val savedCount = AppConfig.get(context).cmsDomains.size
                        cmsSaveMessage = if (savedCount == 0) {
                            "已保存，当前未配置采集站"
                        } else {
                            "采集站配置已保存（共 $savedCount 个站点）"
                        }
                    },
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
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
