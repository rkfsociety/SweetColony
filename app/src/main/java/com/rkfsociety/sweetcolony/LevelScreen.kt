package com.rkfsociety.sweetcolony

import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.sqrt

// Стороны лап и усиков муравья: один неизменяемый список на файл
// вместо двух listOf(-1f, 1f) на каждого муравья каждый кадр.
private val ANT_SIDES = listOf(-1f, 1f)

// Константные цвета/градиенты кадра: вынесены на уровень файла, чтобы не
// пересоздавать аллокации при каждой перерисовке. Значения идентичны
// прежним инлайновым (цвета — константы SweetPalette, lighten/darken чистые).
private val sugarShine = Color.White.copy(alpha = 0.48f)
private val boardBackgroundBrush = Brush.verticalGradient(
    listOf(SweetPalette.boardBg.lighten(0.045f), SweetPalette.boardBg.darken(0.13f))
)
private val dockCellBrush = Brush.verticalGradient(
    listOf(SweetPalette.dockBg, SweetPalette.slotBg)
)

@Composable
fun LevelScreen(
    levelNumber: Int,
    sound: SoundEngine,
    onWin: (Int) -> Unit,
    onNext: (Int) -> Unit,
    onBack: () -> Unit,
) {
    var attempt by remember(levelNumber) { mutableIntStateOf(0) }
    val game = remember(levelNumber, attempt) {
        Game(
            levelNumber = levelNumber,
            onPitDrop = { sound.playPitDrop() },
        )
    }
    val totalSugar = remember(game) { game.sugarLeft.coerceAtLeast(1) }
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
            game.won -> {
                sound.playWin()
                onWin(levelNumber)
                dialogShown = 1
            }
            game.lost -> {
                sound.playLose()
                dialogShown = 2
            }
        }
    }

    val progress = (1f - game.sugarLeft.toFloat() / totalSugar).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SweetPalette.screenBrush),
    ) {
        // Верхняя панель: назад, заголовок + прогресс, переключатель скорости 1×/2×
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SweetPalette.dockBg.copy(alpha = 0.85f))
                    .border(1.dp, SweetPalette.boardBorder, CircleShape),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                    tint = SweetPalette.cream,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Уровень $levelNumber",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SweetPalette.cream,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SweetPalette.honey,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .progressSemantics(progress)
                        .height(7.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(SweetPalette.dockBg)
                        .border(0.5.dp, SweetPalette.boardBorder, RoundedCornerShape(3.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(7.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(SweetPalette.honeyBrush),
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Сахара осталось: ${game.sugarLeft} / $totalSugar",
                    color = SweetPalette.muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (fastForward) Brush.verticalGradient(listOf(SweetPalette.honey, SweetPalette.honeyDark))
                        else SweetPalette.cardBrush
                    )
                    .border(
                        width = if (fastForward) 1.5.dp else 1.dp,
                        color = if (fastForward) SweetPalette.honey.lighten(0.25f) else SweetPalette.boardBorder,
                        shape = RoundedCornerShape(14.dp),
                    )
                    .clickable {
                        sound.playTap()
                        fastForward = !fastForward
                    }
                    .padding(horizontal = 15.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (fastForward) "2×" else "1×",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (fastForward) SweetPalette.cocoaText else SweetPalette.cream,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Field(game)
        }

        // поле гнёзд 4×4 внизу экрана
        Spacer(Modifier.height(6.dp))
        NestArrivals(game = game, onPlaced = { sound.playPlaceNest() })
        Spacer(Modifier.height(10.dp))
    }

    if (dialogShown != 0) {
        ResultOverlay(
            levelNumber = levelNumber,
            won = dialogShown == 1,
            sugarLeft = game.sugarLeft,
            totalSugar = totalSugar,
            onNextLevel = { onNext(levelNumber + 1) },
            onRetry = { attempt++; dialogShown = 0 },
            onMap = onBack,
        )
    }
}

/**
 * Карточка итога уровня в новом стиле: номер уровня, фактический итог по
 * собранному сахару и действия («Следующий уровень», «Повторить», «На карту»).
 * Показывается поверх игрового поля: затемнение гасит касания сквозь карточку,
 * системные жесты не перехватываются; на низких экранах содержимое прокручивается.
 */
@Composable
private fun ResultOverlay(
    levelNumber: Int,
    won: Boolean,
    sugarLeft: Int,
    totalSugar: Int,
    onNextLevel: () -> Unit,
    onRetry: () -> Unit,
    onMap: () -> Unit,
) {
    val result = SugarResult.of(totalSugar, sugarLeft)
    val accent = if (won) SweetPalette.success else SweetPalette.danger
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            // гасим касания, чтобы поле под карточкой не реагировало
            .clickable(onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 360.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(SweetPalette.cardBrush)
                .border(1.5.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Чип с номером уровня
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SweetPalette.dockBg)
                    .border(1.dp, SweetPalette.boardBorder, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "Уровень $levelNumber",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SweetPalette.muted,
                )
            }
            // Круглый знак итога: звезда при победе, восклицание при поражении
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    // Фон победы и поражения разведены в отдельные ветки:
                    // каждая даёт строго Brush или строго Color, без общего Any.
                    .then(
                        if (won) {
                            Modifier
                                .background(SweetPalette.honeyBrush)
                                .border(1.5.dp, SweetPalette.honey.lighten(0.25f), CircleShape)
                        } else {
                            Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(accent.copy(alpha = 0.26f), accent.copy(alpha = 0.10f)),
                                    ),
                                )
                                .border(1.5.dp, accent, CircleShape)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (won) "★" else "!",
                    fontSize = if (won) 28.sp else 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (won) SweetPalette.cocoaText else accent,
                )
            }
            Text(
                text = if (won) "Уровень пройден!" else "Поражение",
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (won) "Весь сахар доставлен в яму."
                else "Муравьям нечего собирать: путь к сахару закрыт.",
                fontSize = 13.sp,
                color = SweetPalette.muted,
                textAlign = TextAlign.Center,
            )
            // Реальный итог по собранному сахару
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SweetPalette.dockBg)
                    .border(1.dp, SweetPalette.boardBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Сахар собран",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SweetPalette.muted,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${result.collected} из ${result.total}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SweetPalette.honey,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(SweetPalette.slotBg)
                        .border(0.5.dp, SweetPalette.boardBorder, RoundedCornerShape(4.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(result.fraction.coerceIn(0f, 1f))
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(SweetPalette.honeyBrush),
                    )
                }
                Text(
                    text = "Собрано ${(result.fraction * 100).toInt()}%",
                    fontSize = 11.sp,
                    color = SweetPalette.muted,
                )
            }
            if (won) {
                ResultButton(label = "Следующий уровень", primary = true, onClick = onNextLevel)
                ResultButton(label = "Повторить", primary = false, onClick = onRetry)
            } else {
                ResultButton(label = "Повторить", primary = true, onClick = onRetry)
            }
            ResultButton(label = "На карту", primary = false, onClick = onMap)
        }
    }
}

/** Кнопка карточки итога: primary — медовая акцентная, иначе контурная. */
@Composable
private fun ResultButton(label: String, primary: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            // Аналогично знаку итога: никаких Brush/Color в одном выражении.
            .then(
                if (primary) {
                    Modifier
                        .background(SweetPalette.honeyBrush)
                        .border(1.dp, SweetPalette.honey.lighten(0.25f), RoundedCornerShape(16.dp))
                } else {
                    Modifier
                        .background(SweetPalette.slotBg)
                        .border(1.dp, SweetPalette.slotBorder, RoundedCornerShape(16.dp))
                },
            )
            .clickable(onClick = onClick)
            .padding(vertical = if (primary) 13.dp else 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = if (primary) 16.sp else 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (primary) SweetPalette.cocoaText else SweetPalette.cream,
        )
    }
}

/**
 * Игровое поле: рамка доски, 3D-яма, сахарные кубики, муравьи и док панели гнёзд снизу.
 */
@Composable
private fun Field(game: Game) {
    val lightPalette = remember { levelPalette.map { it.lighten(0.24f) } }
    val darkPalette = remember { levelPalette.map { it.darken(0.24f) } }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val gridRows = Game.H + 2
        val boardPad = 6.dp
        val dockHeight = 46.dp
        val gap = 4.dp
        val cellDp = minOf(
            (maxWidth - boardPad * 2) / Game.W,
            (maxHeight - dockHeight - gap - boardPad * 2) / gridRows,
        )
        val gridWidth = cellDp * Game.W
        val boardWidth = gridWidth + boardPad * 2

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .width(boardWidth)
                    .clip(RoundedCornerShape(16.dp))
                    .background(boardBackgroundBrush)
                    .border(1.5.dp, SweetPalette.boardBorder, RoundedCornerShape(16.dp))
                    .padding(boardPad),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(gridWidth)
                        .height(cellDp * gridRows)
                ) {
                    // фон: 3D-яма и глянцевые сахарные кубики
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val cs = size.width / Game.W
                        // яма (ряд y=0): земляной ободок + глубокая тёмная воронка
                        val pitLeft = Game.PIT_X0 * cs
                        val pitWidth = (Game.PIT_X1 - Game.PIT_X0 + 1) * cs
                        val pitHeight = cs * 1.45f
                        drawRoundRect(
                            color = SweetPalette.slotBorder,
                            topLeft = Offset(pitLeft - cs * 0.45f, -cs * 0.12f),
                            size = Size(pitWidth + cs * 0.9f, pitHeight + cs * 0.28f),
                            cornerRadius = CornerRadius(pitHeight * 0.6f),
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF0A0811), SweetPalette.dockBg),
                                startY = 0f,
                                endY = pitHeight,
                            ),
                            topLeft = Offset(pitLeft, 0f),
                            size = Size(pitWidth, pitHeight),
                            cornerRadius = CornerRadius(pitHeight * 0.5f),
                        )
                        // сахарные кубики с гранями и бликом
                        val sugar = game.sugarLeft
                        val cr = CornerRadius((cs * 0.18f).coerceAtLeast(1f))
                        val pad = (cs * 0.06f).coerceAtLeast(0.3f)
                        val s = cs - pad * 2f
                        // контактные тени всех кубиков одним проходом до тел
                        val dx = cs * 0.10f
                        val dy = cs * 0.10f
                        for (y in 0 until Game.H) for (x in 0 until Game.W) {
                            if (game.grid[y][x] < 0) continue
                            val px = x * cs
                            val py = (y + 1) * cs
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.25f),
                                topLeft = Offset(px + pad + dx, py + pad + dy),
                                size = Size(s, s),
                                cornerRadius = cr,
                            )
                        }
                        for (y in 0 until Game.H) for (x in 0 until Game.W) {
                            val c = game.grid[y][x]
                            if (c < 0) continue
                            val px = x * cs
                            val py = (y + 1) * cs
                            drawRoundRect(
                                color = darkPalette[c],
                                topLeft = Offset(px + pad, py + pad),
                                size = Size(s, s),
                                cornerRadius = cr,
                            )
                            drawRoundRect(
                                color = levelPalette[c],
                                topLeft = Offset(px + pad, py + pad),
                                size = Size(s, s * 0.80f),
                                cornerRadius = cr,
                            )
                            drawRect(
                                color = lightPalette[c],
                                topLeft = Offset(px + pad + 0.3f, py + pad + 0.2f),
                                size = Size((s - 0.6f).coerceAtLeast(0.5f), s * 0.22f),
                            )
                            drawRoundRect(
                                color = sugarShine.copy(alpha = 0.6f),
                                topLeft = Offset(px + pad + 0.5f, py + pad + 0.4f),
                                size = Size(s * 0.28f, s * 0.22f),
                                cornerRadius = cr,
                            )
                        }
                    }
                    // муравьи поверх поля (выходят из верхнего края гнёзд в ряд y = PANEL_Y)
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val cs = size.width / Game.W
                        // Константные стили/цвета кадра: вынесены из цикла по муравьям,
                        // чтобы не аллоцировать их заново для каждого муравья на кадре.
                        // Значения идентичны прежним инлайновым.
                        val legStyle = Stroke(width = cs * 0.05f)
                        val shadowBlack = Color.Black.copy(alpha = 0.45f)   // тень под телом
                        val outlineBlack = Color.Black.copy(alpha = 0.55f)  // лапы и подложка индикатора
                        val stuckRingBlack = Color.Black.copy(alpha = 0.35f) // outer-кольцо застрявшего
                        val stuckOuterStroke = Stroke(width = cs * 0.14f)
                        val stuckInnerStroke = Stroke(width = cs * 0.08f)
                        val sugarCubeCorner = CornerRadius(1.dp.toPx())
                        val sugarInnerCorner = CornerRadius(0.8.dp.toPx())
                        for (ant in game.ants) {
                            if (ant.y > Game.PANEL_Y + 0.5f || ant.y < 0f) continue
                            val cx = (ant.x + 0.5f) * cs
                            val cy = (ant.y + 0.5f) * cs
                            val next = ant.path.firstOrNull()
                            val rawDx = if (next != null) next.x - ant.x else 0f
                            val rawDy = if (next != null) next.y - ant.y else -1f
                            val len = sqrt(rawDx * rawDx + rawDy * rawDy)
                            val dx = if (len > 1e-3f) rawDx / len else 0f
                            val dy = if (len > 1e-3f) rawDy / len else -1f

                            val bodyColor = levelPalette[ant.colorIndex]
                            val darkColor = darkPalette[ant.colorIndex]
                            val r = cs * 0.36f
                            val abdomen = Offset(cx - dx * r * 0.85f, cy - dy * r * 0.85f)
                            val thorax = Offset(cx, cy)
                            val head = Offset(cx + dx * r * 0.75f, cy + dy * r * 0.75f)

                            // мягкая тень под телом
                            drawCircle(shadowBlack, r * 0.95f, abdomen + Offset(0f, 1.5f))
                            drawCircle(shadowBlack, r * 0.75f, head + Offset(0f, 1.5f))
                            // брюшко, грудь, голова
                            drawCircle(darkColor, r * 0.92f, abdomen)
                            drawCircle(bodyColor, r * 0.72f, abdomen - Offset(0f, r * 0.12f))
                            drawCircle(darkColor, r * 0.58f, thorax)
                            drawCircle(bodyColor, r * 0.68f, head)

                            // Анатомия: шесть коротких лап от груди и пара усиков от головы.
                            // Только отрисовка: поза фиксируется направлением движения, детерминизм не зависит.
                            val nX = -dy
                            val nY = dx
                            for (i in 0..2) {
                                val ax = cx + dx * ((i - 1) * r * 0.38f)
                                val ay = cy + dy * ((i - 1) * r * 0.38f)
                                for (side in ANT_SIDES) {
                                    drawLine(
                                        color = outlineBlack,
                                        start = Offset(ax, ay),
                                        end = Offset(
                                            ax + nX * side * r * 0.95f - dx * r * 0.3f,
                                            ay + nY * side * r * 0.95f - dy * r * 0.3f,
                                        ),
                                        strokeWidth = legStyle.width,
                                        cap = legStyle.cap,
                                    )
                                }
                            }
                            for (side in ANT_SIDES) {
                                val antBase = Offset(head.x + nX * side * r * 0.18f, head.y + nY * side * r * 0.18f)
                                val antTip = Offset(
                                    head.x + nX * side * r * 0.72f + dx * r * 0.85f,
                                    head.y + nY * side * r * 0.72f + dy * r * 0.85f,
                                )
                                drawLine(color = darkColor, start = antBase, end = antTip, strokeWidth = cs * 0.045f)
                                drawCircle(darkColor, cs * 0.055f, antTip)
                            }

                            // Муравей застрял (план пути пуст — глухой тупик): серое кольцо
                            // ожидания поверх тела. Маркер статичный: пока симуляция ждёт,
                            // состояние не меняется и кадр не перерисовывается лишний раз.
                            if (ant.stuck) {
                                drawCircle(
                                    color = stuckRingBlack,
                                    radius = r * 1.45f,
                                    center = Offset(cx, cy),
                                    style = stuckOuterStroke,
                                )
                                drawCircle(
                                    color = SweetPalette.muted,
                                    radius = r * 1.35f,
                                    center = Offset(cx, cy),
                                    style = stuckInnerStroke,
                                )
                            }

                            // сахарный кристалл в лапках спереди, если несёт
                            if (ant.carrying) {
                                val sugarPos = Offset(cx + dx * r * 1.55f, cy + dy * r * 1.55f)
                                val cube = cs * 0.52f
                                drawRoundRect(
                                    color = Color.White,
                                    topLeft = Offset(sugarPos.x - cube / 2f, sugarPos.y - cube / 2f),
                                    size = Size(cube, cube),
                                    cornerRadius = sugarCubeCorner,
                                )
                                drawRoundRect(
                                    color = lightPalette[ant.colorIndex],
                                    topLeft = Offset(sugarPos.x - cube * 0.35f, sugarPos.y - cube * 0.35f),
                                    size = Size(cube * 0.7f, cube * 0.7f),
                                    cornerRadius = sugarInnerCorner,
                                )
                            }

                            // Застрял: точка-индикатор над головой (цвет из levelPalette, контраст — тёмная подложка)
                            if (ant.stuck) {
                                val indC = Offset(cx, cy - r * 2.15f)
                                drawCircle(outlineBlack, cs * 0.34f, indC)
                                drawCircle(levelPalette[ant.colorIndex], cs * 0.28f, indC)
                                drawRect(Color.White, topLeft = Offset(indC.x - cs * 0.045f, indC.y - cs * 0.17f), size = Size(cs * 0.09f, cs * 0.17f))
                                drawCircle(Color.White, cs * 0.045f, Offset(indC.x, indC.y + cs * 0.12f))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(gap))
            // панель гнёзд строго под полем — муравьи выходят сверху гнёзд
            NestPanel(
                game = game,
                modifier = Modifier.width(boardWidth),
            )
        }
    }
}

/** Панель 6 ячеек: поставленные гнёзда, из них сверху выбегают муравьи. */
@Composable
private fun NestPanel(game: Game, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SweetPalette.cardBrush)
            .border(1.dp, SweetPalette.boardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(Game.PANEL) { i ->
            val nest = game.panel[i]
            // Цвет рамки и градиент гнёзда зависят только от его colorIndex:
            // считаем через remember, чтобы не пересоздавать на каждой рекомпозиции.
            val cellBorderColor = remember(nest?.colorIndex) {
                if (nest != null) levelPalette[nest.colorIndex].lighten(0.25f)
                else SweetPalette.slotBorder.copy(alpha = 0.7f)
            }
            val cellBrush = remember(nest?.colorIndex) {
                val colorIndex = nest?.colorIndex
                if (colorIndex == null) {
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                } else {
                    val base = levelPalette[colorIndex]
                    Brush.verticalGradient(
                        listOf(base.lighten(0.18f), base.darken(0.18f))
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(dockCellBrush)
                    .border(
                        width = 1.dp,
                        color = cellBorderColor,
                        shape = RoundedCornerShape(9.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (nest == null) {
                    Text(
                        text = "—",
                        color = SweetPalette.muted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(cellBrush),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = nest.antsLeft.toString(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SweetPalette.cream,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(SweetPalette.dockBg.copy(alpha = 0.9f))
                                .padding(horizontal = 3.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        }
    }
}

private val linkColors = listOf(
    Color(0xFF26C6DA), // бирюзовый
    Color(0xFFFF7043), // коралловый
    Color(0xFF66BB6A), // мятный
    Color(0xFFAB47BC), // лавандовый
    Color(0xFF42A5F5), // голубой
)

/** Буфер (поле 4×4 внизу экрана): гнёзда приходят снизу; связанные гнёзда ставятся вместе. */
@Composable
private fun NestArrivals(game: Game, onPlaced: () -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val slotW = 40.dp
        // Контуры, связи и зоны нажатия используют одну и ту же геометрию.
        // На узком экране сначала сокращаем промежутки, а не размеры гнёзд.
        val hGap = minOf(18.dp, maxOf(0.dp, (maxWidth - 48.dp - slotW * Game.COLS) / (Game.COLS - 1)))
        val vGap = 6.dp
        val topSize = 40.dp
        val subSize = 34.dp
        var hintMessage by remember(game) { mutableStateOf<String?>(null) }

        LaunchedEffect(hintMessage) {
            if (hintMessage != null) {
                delay(2500L)
                hintMessage = null
            }
        }

        val density = LocalDensity.current
        // Пунктир скрытых связей зависит только от плотности — считаем один раз через remember.
        val dashEffect = remember(density) {
            PathEffect.dashPathEffect(floatArrayOf(with(density) { 4.dp.toPx() }, with(density) { 4.dp.toPx() }), 0f)
        }
        // Группы точек связок и их порядок кешируются по составу видимых ячеек колонок:
        // при приходке/уходе гнезда ключ меняется и связи пересчитываются, иначе результат
        // берётся из кэша. Тот же детерминированный порядок обхода по linkId (как в Game.kt,
        // isBufferSolvable), меньше аллокаций в фазе композиции и в кадре.
        val columnsKey = game.columns.map { col ->
            (0 until Game.VISIBLE).map { r -> col.getOrNull(r)?.linkId ?: -1 }
        }
        val linkLines = remember(density, hGap, columnsKey) {
            with(density) {
                val sw = slotW.toPx()
                val hg = hGap.toPx()
                val vg = vGap.toPx()
                val ts = topSize.toPx()
                val ss = subSize.toPx()

                fun centerOf(c: Int, r: Int): Offset {
                    val cx = c * (sw + hg) + sw / 2f
                    val cy = if (r == 0) ts / 2f else ts + vg + (r - 1) * (ss + vg) + ss / 2f
                    return Offset(cx, cy)
                }

                val groups = HashMap<Int, MutableList<Offset>>()
                for (c in 0 until Game.COLS) {
                    for (r in 0 until Game.VISIBLE) {
                        val nest = game.columns[c].getOrNull(r) ?: continue
                        if (nest.linkId >= 0) {
                            groups.getOrPut(nest.linkId) { mutableListOf() }.add(centerOf(c, r))
                        }
                    }
                }
                groups.keys.sorted().map { id -> id to groups.getValue(id) }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Очередь гнёзд", color = SweetPalette.cream, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Свободно ${game.panel.count { it == null }} / ${Game.PANEL}",
                    color = SweetPalette.muted,
                    fontSize = 11.sp,
                )
            }
            if (hintMessage != null) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SweetPalette.cardBottom)
                        .border(1.dp, SweetPalette.honey.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = hintMessage ?: "",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SweetPalette.honey,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SweetPalette.cardBrush)
                    .border(1.dp, SweetPalette.boardBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Соединительные линии между видимыми гнёздами одной связки (и вниз, если партнёр ещё скрыт)
                Canvas(
                    modifier = Modifier
                        .width(slotW * Game.COLS + hGap * (Game.COLS - 1))
                        .height(topSize + subSize * (Game.VISIBLE - 1) + vGap * (Game.VISIBLE - 1))
                ) {
                    // Точки и порядок связок подготовлены в фазе композиции (linkLines выше);
                    // здесь только отрисовка — детерминированный порядок по linkId сохранён.
                    for ((linkId, pts) in linkLines) {
                        val lc = linkColors[linkId % linkColors.size]
                        for (i in 0 until pts.size - 1) {
                            drawLine(
                                color = lc.copy(alpha = 0.58f),
                                start = pts[i],
                                end = pts[i + 1],
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                        // Если у связки есть гнёзда, ещё не вошедшие в видимую область 4×4, тянем пунктир вниз
                        if (game.hasHiddenLinkPartner(linkId)) {
                            val lowest = pts.maxByOrNull { it.y } ?: continue
                            drawLine(
                                color = lc.copy(alpha = 0.85f),
                                start = lowest,
                                end = Offset(lowest.x, size.height + 6.dp.toPx()),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = dashEffect,
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(hGap)) {
                    repeat(Game.COLS) { col ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(vGap),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            repeat(Game.VISIBLE) { row ->
                                val nest = game.columns[col].getOrNull(row)
                                val isTop = row == 0 && nest != null
                                val isLinked = nest != null && nest.linkId >= 0
                                val canPlace = nest != null && game.canPlaceNest(col, row)
                                val orbSize = if (row == 0) topSize else subSize
                                val base = if (nest != null) levelPalette[nest.colorIndex] else null
                                val linkColor = if (isLinked && nest != null) linkColors[nest.linkId % linkColors.size] else null
                                // Градиент сферы зависит только от цвета гнезда, canPlace и isTop:
                                // кэшируем Brush по этим ключам, результат тот же.
                                val orbBrush = remember(nest?.colorIndex, canPlace, isTop) {
                                    val orbBase = nest?.colorIndex?.let { levelPalette[it] }
                                    when {
                                        orbBase != null && canPlace -> Brush.radialGradient(
                                            colors = listOf(orbBase.lighten(0.30f), orbBase, orbBase.darken(0.25f)),
                                        )
                                        orbBase != null && isTop -> Brush.verticalGradient(
                                            listOf(orbBase.lighten(0.08f).copy(alpha = 0.90f), orbBase.darken(0.30f).copy(alpha = 0.90f))
                                        )
                                        orbBase != null -> Brush.verticalGradient(
                                            listOf(orbBase.copy(alpha = 0.62f), orbBase.darken(0.24f).copy(alpha = 0.58f))
                                        )
                                        else -> Brush.verticalGradient(
                                            listOf(SweetPalette.slotBg.copy(alpha = 0.65f), SweetPalette.slotBg.copy(alpha = 0.4f))
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .width(slotW)
                                        .height(orbSize),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(orbSize)
                                            .clip(CircleShape)
                                            .background(orbBrush)
                                            .then(
                                                when {
                                                    canPlace -> Modifier.border(2.5.dp, SweetPalette.honey, CircleShape)
                                                    isTop -> Modifier.border(1.5.dp, SweetPalette.slotBorder.lighten(0.25f), CircleShape)
                                                    linkColor != null -> Modifier.border(1.dp, linkColor.copy(alpha = 0.65f), CircleShape)
                                                    else -> Modifier.border(
                                                        1.dp,
                                                        SweetPalette.boardBorder.copy(alpha = 0.4f),
                                                        CircleShape,
                                                    )
                                                }
                                            )
                                            .then(
                                                if (canPlace || isTop) Modifier.clickable {
                                                    if (canPlace) {
                                                        hintMessage = null
                                                        Log.d(Game.TAG, "tap on arrivals col=$col row=$row")
                                                        val ok = game.placeNest(col, row)
                                                        if (ok) onPlaced()
                                                    } else {
                                                        hintMessage = game.blockReason(col, row)
                                                    }
                                                } else Modifier
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (nest != null && base != null) {
                                            Text(
                                                text = nest.antsLeft.toString(),
                                                fontSize = if (row == 0) 13.sp else 11.sp,
                                                fontWeight = if (canPlace) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                color = SweetPalette.cream,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(SweetPalette.dockBg.copy(alpha = if (canPlace) 0.92f else 0.82f))
                                                    .padding(horizontal = 3.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                    // Номер связки повторяется на партнёрах, поэтому
                                    // тонкие линии не обязаны быть единственным ориентиром.
                                    if (linkColor != null && nest != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(15.dp)
                                                .clip(CircleShape)
                                                .background(linkColor)
                                                .border(1.dp, SweetPalette.dockBg, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = (nest.linkId + 1).toString(),
                                                color = contrastTextColor(linkColor),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
