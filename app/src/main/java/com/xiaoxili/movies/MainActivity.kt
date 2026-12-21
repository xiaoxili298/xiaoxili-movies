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
}

@Composable
private fun AppRoot(viewModel: MainViewModel) {
    var screen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var detailFromPlayer by rememberSaveable { mutableStateOf(false) }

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
                },
                onPlayEpisode = { sourceIndex, episodeIndex ->
                    viewModel.playEpisode(sourceIndex, episodeIndex)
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
                    screen = AppScreen.HOME
                }
            )
        }
    }
}
