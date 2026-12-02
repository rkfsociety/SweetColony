package com.rkfsociety.sweetcolony

import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
    var fastForward by remember { mutableStateOf(false) }

    // Кадровый цикл: симуляция на vsync (~60 FPS), движение муравьёв плавное
    LaunchedEffect(game) {
        var last = withFrameNanos { it }
        while (!game.won && !game.lost) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1e9).coerceAtMost(0.1)
            last = now
            game.tick(if (fastForward) dt * 2.0 else dt)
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
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (fastForward) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                        1.dp,
                        if (fastForward) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        RoundedCornerShape(12.dp),
                    )
                    .clickable { fastForward = !fastForward }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (fastForward) "2×" else "1×",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (fastForward) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Field(game)
        }

        // поле гнёзд 4×4 прибито к низу экрана
        Spacer(Modifier.height(8.dp))
        NestArrivals(game)
        Spacer(Modifier.height(12.dp))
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

/**
 * Игровое поле: яма + картина + коридор + панель гнёзд в одном боксе,
 * муравьи рисуются поверх отдельным слоем.
 */
@Composable
private fun Field(game: Game) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val gridRows = Game.H + 2
        val panelHeight = 28.dp
        val gap = 2.dp
        val cellDp = minOf(maxWidth / Game.W, (maxHeight - panelHeight - gap) / gridRows)
        val fieldWidth = cellDp * Game.W
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .width(fieldWidth)
                    .height(cellDp * gridRows)
            ) {
                // фон: яма, картина из сахара
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cs = size.width / Game.W
                    // яма (ряд y=0)
                    drawRoundRect(
                        color = Color(0xFF120A05),
                        topLeft = Offset(Game.PIT_X0 * cs, 0f),
                        size = Size((Game.PIT_X1 - Game.PIT_X0 + 1) * cs, cs * 1.2f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                    // сахар
                    val sugar = game.sugarLeft
                    for (y in 0 until Game.H) for (x in 0 until Game.W) {
                        val c = game.grid[y][x]
                        if (c < 0) continue
                        drawRoundRect(
                            color = levelPalette[c],
                            topLeft = Offset(x * cs + 0.5f, (y + 1) * cs + 0.5f),
                            size = Size(cs - 1, cs - 1),
                            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                        )
                        drawRect(
                            color = Color.White.copy(alpha = 0.3f),
                            topLeft = Offset(x * cs + 1.5f, (y + 1) * cs + 1.5f),
                            size = Size(cs * 0.32f, cs * 0.32f),
                        )
                    }
                }
                // муравьи поверх поля (выходят из верхнего края гнёзд в ряд y = PANEL_Y)
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cs = size.width / Game.W
                    for (ant in game.ants) {
                        if (ant.y > Game.PANEL_Y + 0.5f || ant.y < 0f) continue
                        drawCircle(
                            color = levelPalette[ant.colorIndex],
                            radius = cs * 0.32f,
                            center = Offset((ant.x + 0.5f) * cs, (ant.y + 0.5f) * cs),
                        )
                        if (ant.carrying) {
                            drawCircle(
                                color = Color.White,
                                radius = cs * 0.14f,
                                center = Offset((ant.x + 0.5f) * cs, (ant.y + 0.5f) * cs),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(gap))
            // панель гнёзд строго под полем — муравьи выходят сверху гнёзд
            NestPanel(
                game = game,
                modifier = Modifier.width(fieldWidth),
            )
        }
    }
}

/** Панель 6 ячеек: поставленные гнёзда, из них выбегают муравьи. */
@Composable
private fun NestPanel(game: Game, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        repeat(Game.PANEL) { i ->
            val nest = game.panel[i]
            Box(
                modifier = Modifier
                    .size(28.dp)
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
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                        )
                    }
                }
            }
        }
    }
}

/** Поле 4×4 внизу экрана: гнёзда приходят снизу; тапать можно только верхнее. */
@Composable
private fun NestArrivals(game: Game) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(Game.COLS) { col ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(Game.VISIBLE) { row ->
                        val nest = game.columns[col].getOrNull(row)
                        val isTop = row == 0 && nest != null
                        Box(
                            modifier = Modifier
                                .size(36.dp)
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
                                    if (isTop) Modifier.clickable {
                                        Log.d(Game.TAG, "tap on arrivals col=$col")
                                        val ok = game.placeTopNest(col)
                                        Log.d(Game.TAG, "placeTopNest -> $ok")
                                    } else Modifier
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
}
