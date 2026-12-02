package com.rkfsociety.sweetcolony

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private const val CELL = 15

@Composable
fun LevelScreen(
    levelNumber: Int,
    onWin: (Int) -> Unit,
    onNext: (Int) -> Unit,
    onBack: () -> Unit,
) {
    var attempt by remember(levelNumber) { mutableIntStateOf(0) }
    val game = remember(levelNumber, attempt) { Game(levelNumber) }
    var dialogShown by remember(game) { mutableIntStateOf(0) } // 0 нет, 1 win, 2 lose
    // счётчик кадров: каждое изменение заставляет Compose перерисовать поле
    var frame by remember(game) { mutableIntStateOf(0) }

    LaunchedEffect(game) {
        while (!game.won && !game.lost) {
            game.tick()
            frame++
            delay(120)
        }
    }
    LaunchedEffect(game.won, game.lost) {
        when {
            game.won -> { onWin(levelNumber); dialogShown = 1 }
            game.lost -> dialogShown = 2
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text("Уровень $levelNumber", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Pit()
            Spacer(Modifier.height(4.dp))
            PictureCanvas(game, frame)
            CorridorCanvas(game, frame)
            NestPanel(game, frame)
            Spacer(Modifier.height(8.dp))
            NestArrivals(game, frame)
        }
    }

    when (dialogShown) {
        1 -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Уровень пройден!") },
            text = { Text("Весь сахар доставлен в яму.") },
            confirmButton = {
                TextButton(onClick = { onNext(levelNumber + 1) }) { Text("Дальше") }
            },
            dismissButton = {
                TextButton(onClick = onBack) { Text("На карту") }
            },
        )
        2 -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Поражение") },
            text = { Text("Муравьям нечего собирать: путь к сахару закрыт.") },
            confirmButton = {
                TextButton(onClick = { attempt++; dialogShown = 0 }) { Text("Заново") }
            },
            dismissButton = {
                TextButton(onClick = onBack) { Text("На карту") }
            },
        )
    }
}

/** Яма — приёмник сахара над картиной. */
@Composable
private fun Pit() {
    Box(
        modifier = Modifier
            .width((Game.W * CELL * 0.5f).dp)
            .height(22.dp)
            .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
            .background(Color(0xFF120A05)),
        contentAlignment = Alignment.Center,
    ) {
        Text("яма", fontSize = 10.sp, color = Color(0xFF8D6E63))
    }
}

@Composable
private fun PictureCanvas(game: Game, @Suppress("UNUSED_PARAMETER") frame: Int) {
    Canvas(Modifier.size((Game.W * CELL).dp, (Game.H * CELL).dp)) {
        val cs = size.width / Game.W
        // сахар
        for (y in 0 until Game.H) for (x in 0 until Game.W) {
            val c = game.grid[y][x]
            if (c < 0) continue
            val base = levelPalette[c]
            drawRoundRect(
                color = base,
                topLeft = Offset(x * cs + 1, y * cs + 1),
                size = Size(cs - 2, cs - 2),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
            // блик «сахарного кубика»
            drawRect(
                color = Color.White.copy(alpha = 0.3f),
                topLeft = Offset(x * cs + 2.5f, y * cs + 2.5f),
                size = Size(cs * 0.32f, cs * 0.32f),
            )
        }
        // муравьи на картине
        for (ant in game.ants) {
            if (ant.y !in 1..Game.H) continue
            drawCircle(
                color = levelPalette[ant.colorIndex],
                radius = cs * 0.3f,
                center = Offset((ant.x + 0.5f) * cs, (ant.y - 0.5f) * cs),
            )
            if (ant.carrying) {
                drawCircle(
                    color = Color.White,
                    radius = cs * 0.13f,
                    center = Offset((ant.x + 0.5f) * cs, (ant.y - 0.5f) * cs),
                )
            }
        }
    }
}

/** Полоска коридора между картиной и панелью — муравьи идут по ней. */
@Composable
private fun CorridorCanvas(game: Game, @Suppress("UNUSED_PARAMETER") frame: Int) {
    Canvas(Modifier.size((Game.W * CELL).dp, CELL.dp)) {
        val cs = size.width / Game.W
        for (ant in game.ants) {
            if (ant.y != Game.CORRIDOR_Y) continue
            drawCircle(
                color = levelPalette[ant.colorIndex],
                radius = cs * 0.3f,
                center = Offset((ant.x + 0.5f) * cs, size.height / 2),
            )
        }
    }
}

/** Панель 6 ячеек: поставленные гнёзда, из них выбегают муравьи. */
@Composable
private fun NestPanel(game: Game, @Suppress("UNUSED_PARAMETER") frame: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(Game.PANEL) { i ->
            val nest = game.panel[i]
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        RoundedCornerShape(6.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (nest != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(levelPalette[nest.colorIndex]),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = nest.antsLeft.toString(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                        )
                    }
                }
            }
        }
    }
}

/** Поле 4×4: гнёзда приходят снизу; тапать можно только верхнее в колонке. */
@Composable
private fun NestArrivals(game: Game, @Suppress("UNUSED_PARAMETER") frame: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(Game.COLS) { col ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(Game.VISIBLE) { row ->
                    val nest = game.columns.getOrNull(col)?.getOrNull(row)
                    val isTop = row == 0 && nest != null
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (nest != null) levelPalette[nest.colorIndex].copy(
                                    alpha = if (isTop) 1f else 0.3f
                                ) else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .then(
                                if (isTop) Modifier.border(
                                    2.dp,
                                    MaterialTheme.colorScheme.primary,
                                    CircleShape,
                                ) else Modifier
                            )
                            .then(
                                if (isTop) Modifier.clickable { game.placeTopNest(col) } else Modifier
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (nest != null) {
                            Text(
                                text = nest.antsLeft.toString(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                            )
                        }
                    }
                }
            }
        }
    }
}
