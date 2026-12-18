package com.xiaoxili.movies.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.xiaoxili.movies.data.AppConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var apiKey by rememberSaveable {
        mutableStateOf(AppConfig.get(context).tmdbApiKey)
    }
    var showKey by remember { mutableStateOf(false) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    var cmsDomainsInput by rememberSaveable {
        mutableStateOf(AppConfig.get(context).cmsDomains.joinToString("\n"))
    }
    var cmsSaveMessage by rememberSaveable { mutableStateOf<String?>(null) }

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
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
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

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = apiKey,
                onValueChange = {
                    apiKey = it
                    if (errorText != null) errorText = null
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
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

            Spacer(modifier = Modifier.height(20.dp))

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
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("保存并返回")
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "申请地址：https://www.themoviedb.org/settings/api",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(28.dp))

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "采集站配置",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "每行填写一个纯苹果CMS v10采集站基础域名，只填写到域名，不要带接口路径。保存时会自动补全 https://、去除末尾斜杠并去重。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = cmsDomainsInput,
                onValueChange = {
                    cmsDomainsInput = it
                    if (cmsSaveMessage != null) cmsSaveMessage = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text("采集站基础域名")
                },
                placeholder = {
                    Text("https://cms-a.example.com\nhttps://cms-b.example.com")
                },
                minLines = 3,
                maxLines = 6
            )

            Spacer(modifier = Modifier.height(20.dp))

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

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
