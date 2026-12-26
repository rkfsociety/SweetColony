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
 * Бесконечная карта уровней: отображаются только пройденные уровни и последний
 * открытый (непройденный) в самом верху списка.
 */
@Composable
fun MapScreen(unlocked: Int, onBack: () -> Unit, onLevelSelected: (Int) -> Unit) {
    val visibleCount = unlocked.coerceAtLeast(1)
    val completedCount = (visibleCount - 1).coerceAtLeast(0)
    val listState = rememberLazyListState()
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
            items(count = visibleCount, key = { visibleCount - it }) { index ->
                val level = visibleCount - index
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LevelNode(
                        level = level,
                        isCurrent = level == visibleCount,
                        onClick = { onLevelSelected(level) },
                    )
                    if (level > 1) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(SweetPalette.honey.copy(alpha = 0.45f)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelNode(level: Int, isCurrent: Boolean, onClick: () -> Unit) {
    val completed = !isCurrent
    val cardBg = when {
        isCurrent -> Brush.horizontalGradient(listOf(SweetPalette.cardTop.lighten(0.08f), SweetPalette.cardBottom))
        else -> SweetPalette.cardBrush
    }
    val borderColor = when {
        isCurrent -> SweetPalette.honey
        else -> SweetPalette.success.copy(alpha = 0.6f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(if (isCurrent) 2.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SweetPalette.dockBg)
                .border(
                    width = if (isCurrent) 2.dp else 1.dp,
                    color = if (isCurrent) SweetPalette.honey else SweetPalette.boardBorder,
                    shape = RoundedCornerShape(14.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            MiniPicturePreview(level = level, modifier = Modifier.fillMaxSize().padding(5.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Уровень $level",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = SweetPalette.cream,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (completed) "Пройден ✓" else "Доступен — нажми, чтобы играть",
                fontSize = 12.sp,
                color = if (completed) SweetPalette.success else SweetPalette.honey,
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

/** Миниатюра сахарной картины уровня (сэмплируется с шагом 4 для скорости). */
@Composable
private fun MiniPicturePreview(level: Int, modifier: Modifier = Modifier) {
    val grid = remember(level) { Pictures.generate(level) }
    Canvas(modifier = modifier) {
        val step = 4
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
