package com.rkfsociety.sweetcolony

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/** Экраны приложения. Навигация пока простая, состоянием в Activity. */
sealed interface Screen {
    data object Menu : Screen
    data object Map : Screen
    data class Level(val levelNumber: Int) : Screen
}

@Composable
fun SweetColonyApp() {
    var screen by remember { mutableStateOf<Screen>(Screen.Menu) }

    MaterialTheme(colorScheme = sweetColors()) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when (val s = screen) {
                is Screen.Menu -> MenuScreen(
                    onPlay = { screen = Screen.Map },
                )
                is Screen.Map -> MapScreen(
                    onBack = { screen = Screen.Menu },
                    onLevelSelected = { level -> screen = Screen.Level(level) },
                )
                is Screen.Level -> LevelScreen(
                    levelNumber = s.levelNumber,
                    onBack = { screen = Screen.Map },
                )
            }
        }
    }
}
