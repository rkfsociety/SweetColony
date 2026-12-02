package com.rkfsociety.sweetcolony

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

/** Экраны приложения. Навигация пока простая, состоянием в Activity. */
sealed interface Screen {
    data object Menu : Screen
    data object Map : Screen
    data class Level(val levelNumber: Int) : Screen
}

@Composable
fun SweetColonyApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("progress", Context.MODE_PRIVATE) }
    var unlocked by remember { mutableIntStateOf(prefs.getInt("unlocked", 1)) }

    var screen by remember { mutableStateOf<Screen>(Screen.Menu) }

    MaterialTheme(colorScheme = sweetColors()) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            // отступ от шторки и системных панелей
            Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
                when (val s = screen) {
                is Screen.Menu -> MenuScreen(
                    onPlay = { screen = Screen.Map },
                )
                is Screen.Map -> MapScreen(
                    unlocked = unlocked,
                    onBack = { screen = Screen.Menu },
                    onLevelSelected = { level -> screen = Screen.Level(level) },
                )
                is Screen.Level -> LevelScreen(
                    levelNumber = s.levelNumber,
                    onWin = { level ->
                        // следующий уровень открывается после прохождения предыдущего
                        if (level + 1 > unlocked) {
                            unlocked = level + 1
                            prefs.edit().putInt("unlocked", unlocked).apply()
                        }
                    },
                    onNext = { next -> screen = Screen.Level(next) },
                    onBack = { screen = Screen.Map },
                )
                }
            }
        }
    }
}
