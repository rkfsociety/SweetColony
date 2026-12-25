package com.rkfsociety.sweetcolony

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/** Экраны приложения. Навигация пока простая, состоянием в Activity. */
sealed interface Screen {
    data object Menu : Screen
    data object Map : Screen
    data object Settings : Screen
    data class Level(val levelNumber: Int) : Screen
}

@Composable
fun SweetColonyApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { context.getSharedPreferences("progress", Context.MODE_PRIVATE) }
    var unlocked by remember { mutableIntStateOf(prefs.getInt("unlocked", 1)) }
    val sound = remember { SoundEngine(context.applicationContext) }
    val updater = remember { UpdateController(context.applicationContext) }

    DisposableEffect(lifecycleOwner, updater) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) updater.checkAutomatically()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            updater.checkAutomatically()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            updater.close()
        }
    }

    DisposableEffect(lifecycleOwner, sound) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> sound.onResume()
                Lifecycle.Event.ON_PAUSE -> sound.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sound.release()
        }
    }

    var screen by remember { mutableStateOf<Screen>(Screen.Menu) }

    MaterialTheme(colorScheme = sweetColors()) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            // отступ от шторки и системных панелей
            Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
                when (val s = screen) {
                is Screen.Menu -> MenuScreen(
                    versionName = updater.versionName,
                    updateVersion = updater.state.availableVersion(),
                    onPlay = {
                        sound.playTap()
                        screen = Screen.Map
                    },
                    onSettings = {
                        sound.playTap()
                        screen = Screen.Settings
                    },
                )
                is Screen.Settings -> SettingsScreen(
                    sound = sound,
                    updater = updater,
                    onBack = { screen = Screen.Menu },
                )
                is Screen.Map -> MapScreen(
                    unlocked = unlocked,
                    onBack = {
                        sound.playTap()
                        screen = Screen.Menu
                    },
                    onLevelSelected = { level ->
                        sound.playTap()
                        screen = Screen.Level(level)
                    },
                )
                is Screen.Level -> LevelScreen(
                    levelNumber = s.levelNumber,
                    sound = sound,
                    onWin = { level ->
                        // следующий уровень открывается после прохождения предыдущего
                        if (level + 1 > unlocked) {
                            unlocked = level + 1
                            prefs.edit().putInt("unlocked", unlocked).apply()
                        }
                    },
                    onNext = { next ->
                        sound.playTap()
                        screen = Screen.Level(next)
                    },
                    onBack = {
                        sound.playTap()
                        screen = Screen.Map
                    },
                )
                }
            }
        }
    }
}
