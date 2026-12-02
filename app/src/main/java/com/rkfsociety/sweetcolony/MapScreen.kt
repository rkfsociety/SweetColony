package com.rkfsociety.sweetcolony

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Бесконечная карта уровней: путь из узлов с мини-превью сахарной картины.
 * Базово доступен только первый уровень; следующий открывается
 * после прохождения предыдущего (прогресс в SharedPreferences).
 */
@Composable
fun MapScreen(unlocked: Int, onBack: () -> Unit, onLevelSelected: (Int) -> Unit) {
    val completedCount = (unlocked - 1).coerceAtLeast(0)
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (unlocked - 2).coerceAtLeast(0),
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SweetPalette.screenBrush),
    ) {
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
                    .background(SweetPalette.dockBg.copy(alpha = 0.8f))
                    .border(1.dp, SweetPalette.boardBorder, CircleShape),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                    tint = SweetPalette.cream,
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Карта уровней",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = SweetPalette.cream,
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(SweetPalette.dockBg)
                    .border(1.dp, SweetPalette.boardBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "✓ $completedCount",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SweetPalette.honey,
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(count = Int.MAX_VALUE, key = { it }) { index ->
                val level = index + 1
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LevelNode(
                        level = level,
                        unlockedMax = unlocked,
                        onClick = { onLevelSelected(level) },
                    )
                    val lit = level < unlocked
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(22.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (lit) SweetPalette.honey.copy(alpha = 0.7f)
                                else SweetPalette.boardBorder.copy(alpha = 0.5f)
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelNode(level: Int, unlockedMax: Int, onClick: () -> Unit) {
    val unlocked = level <= unlockedMax
    val completed = level < unlockedMax
    val isCurrent = level == unlockedMax
    val cardBg = when {
        isCurrent -> Brush.horizontalGradient(listOf(Color(0xFF422716), Color(0xFF2B170C)))
        unlocked -> Brush.horizontalGradient(listOf(Color(0xFF321D11), Color(0xFF23130A)))
        else -> Brush.horizontalGradient(listOf(Color(0xFF23150E), Color(0xFF1B100A)))
    }
    val borderColor = when {
        isCurrent -> SweetPalette.honey
        completed -> Color(0xFF66BB6A).copy(alpha = 0.75f)
        else -> SweetPalette.boardBorder.copy(alpha = 0.55f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(if (isCurrent) 2.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
            .then(if (unlocked) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (unlocked) SweetPalette.dockBg else Color(0xFF2A1D16))
                .border(
                    width = if (isCurrent) 2.dp else 1.dp,
                    color = if (isCurrent) SweetPalette.honey else SweetPalette.boardBorder,
                    shape = RoundedCornerShape(14.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (unlocked) {
                MiniPicturePreview(level = level, modifier = Modifier.fillMaxSize().padding(5.dp))
            } else {
                Text(text = "🔒", fontSize = 20.sp)
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Уровень $level",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = if (unlocked) SweetPalette.cream else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = when {
                    completed -> "Пройден ✓"
                    isCurrent -> "Доступен — нажми, чтобы играть"
                    else -> "Откроется после уровня ${level - 1}"
                },
                fontSize = 12.sp,
                color = when {
                    completed -> Color(0xFF81C784)
                    isCurrent -> SweetPalette.honey
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                },
            )
        }
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(SweetPalette.honey)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "Старт",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SweetPalette.cocoaText,
                )
            }
        }
    }
}

/** Миниатюра сахарной картины уровня (сэмплируется с шагом 2 для скорости). */
@Composable
private fun MiniPicturePreview(level: Int, modifier: Modifier = Modifier) {
    val grid = remember(level) { Pictures.generate(level) }
    Canvas(modifier = modifier) {
        val step = 2
        val cols = Pictures.W / step
        val rows = Pictures.H / step
        val cs = minOf(size.width / cols, size.height / rows)
        val ox = (size.width - cs * cols) / 2f
        val oy = (size.height - cs * rows) / 2f
        for (ry in 0 until rows) for (rx in 0 until cols) {
            val c = grid[ry * step][rx * step]
            if (c < 0) continue
            drawRect(
                color = levelPalette[c],
                topLeft = Offset(ox + rx * cs, oy + ry * cs),
                size = Size(cs + 0.5f, cs + 0.5f),
            )
        }
    }
}
