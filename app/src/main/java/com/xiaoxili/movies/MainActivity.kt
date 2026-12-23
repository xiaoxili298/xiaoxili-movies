package com.xiaoxili.movies

import android.os.Bundle
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.xiaoxili.movies.data.AppConfig
import com.xiaoxili.movies.data.ThemeMode
import com.xiaoxili.movies.ui.DetailScreen
import com.xiaoxili.movies.ui.HomeScreen
import com.xiaoxili.movies.ui.PlayerScreen
import com.xiaoxili.movies.ui.SettingsScreen
import com.xiaoxili.movies.ui.XiaoxiliTheme

enum class AppScreen {
    HOME,
    DETAIL,
    PLAYER,
    SETTINGS
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val activityWindow = window

        setContent {
            val context = LocalContext.current
            var themeMode by remember {
                mutableStateOf(AppConfig.get(context).themeMode)
            }
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            XiaoxiliTheme(darkTheme = darkTheme) {
                AppRoot(
                    viewModel = viewModel,
                    themeMode = themeMode,
                    darkTheme = darkTheme,
                    onThemeModeChange = { mode ->
                        AppConfig.get(context).themeMode = mode
                        themeMode = mode
                    },
                    window = activityWindow
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppRoot(
    viewModel: MainViewModel,
    themeMode: ThemeMode,
    darkTheme: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    window: Window
) {
    var screen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var detailFromPlayer by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(screen, darkTheme) {
        if (screen != AppScreen.PLAYER) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
            if (screen == AppScreen.DETAIL) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
        }
    }

    val handleDetailBack: () -> Unit = {
        if (detailFromPlayer) {
            if (viewModel.backToPreviousDetail()) {
                detailFromPlayer = false
                screen = AppScreen.PLAYER
            } else {
                detailFromPlayer = false
                viewModel.clearPlayback()
                screen = AppScreen.HOME
            }
        } else {
            viewModel.clearPlayback()
            if (!viewModel.backToPreviousDetail()) {
                screen = AppScreen.HOME
            }
        }
    }

    BackHandler(enabled = screen != AppScreen.HOME && screen != AppScreen.PLAYER) {
        when (screen) {
            AppScreen.DETAIL -> handleDetailBack()
            AppScreen.SETTINGS -> screen = AppScreen.HOME
            else -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (screen) {
            AppScreen.HOME -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                        .navigationBarsPadding()
                ) {
                    HomeScreen(
                        viewModel = viewModel,
                        onMovieClick = { movie ->
                            detailFromPlayer = false
                            viewModel.openMovie(movie)
                            screen = AppScreen.DETAIL
                        },
                        onTvClick = { tv ->
                            detailFromPlayer = false
                            viewModel.openTv(tv)
                            screen = AppScreen.DETAIL
                        },
                        onOpenSettings = {
                            screen = AppScreen.SETTINGS
                        }
                    )
                }
            }

            AppScreen.DETAIL -> {
                DetailScreen(
                    viewModel = viewModel,
                    onBack = handleDetailBack,
                    onPlay = {
                        viewModel.clearPlayback()
                        viewModel.requestAutoPlayForCurrentMovie()
                        detailFromPlayer = false
                        screen = AppScreen.PLAYER
                    }
                )
            }

            AppScreen.PLAYER -> {
                PlayerScreen(
                    viewModel = viewModel,
                    onBack = {
                        viewModel.clearPlayback()
                        detailFromPlayer = false
                        screen = AppScreen.DETAIL
                    },
                    onOpenSimilarDetail = {
                        detailFromPlayer = true
                        screen = AppScreen.DETAIL
                    }
                )
            }

            AppScreen.SETTINGS -> {
                SettingsScreen(
                    onBack = {
                        screen = AppScreen.HOME
                    },
                    onSaved = {
                        viewModel.refreshHome()
                    },
                    onClearHistory = {
                        viewModel.clearHistory()
                    },
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange
                )
            }
        }
    }
}
