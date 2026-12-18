package com.xiaoxili.movies

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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

        setContent {
            XiaoxiliTheme {
                AppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // 播放器由 PlayerScreen 的 DisposableEffect 在离开页面时释放。
    }
}

@Composable
private fun AppRoot(viewModel: MainViewModel) {
    var screen by rememberSaveable { mutableStateOf(AppScreen.HOME) }

    BackHandler(enabled = screen != AppScreen.HOME) {
        when (screen) {
            AppScreen.PLAYER -> {
                viewModel.clearPlayback()
                screen = AppScreen.DETAIL
            }

            AppScreen.DETAIL -> {
                viewModel.clearPlayback()
                screen = AppScreen.HOME
            }

            AppScreen.SETTINGS -> {
                screen = AppScreen.HOME
            }

            AppScreen.HOME -> Unit
        }
    }

    when (screen) {
        AppScreen.HOME -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                HomeScreen(
                    viewModel = viewModel,
                    onMovieClick = { movie ->
                        viewModel.openMovie(movie)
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
                onBack = {
                    viewModel.clearPlayback()
                    screen = AppScreen.HOME
                },
                onPlay = {
                    screen = AppScreen.PLAYER
                },
                onSimilarClick = { movie ->
                    viewModel.openMovie(movie)
                    screen = AppScreen.DETAIL
                }
            )
        }

        AppScreen.PLAYER -> {
            PlayerScreen(
                viewModel = viewModel,
                onBack = {
                    viewModel.clearPlayback()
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
                    screen = AppScreen.HOME
                }
            )
        }
    }
}
