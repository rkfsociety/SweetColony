package com.rkfsociety.sweetcolony

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

/**
 * Экран уровня (M0-заглушка): показывает структуру из ГДД —
 * яма сверху, картина из сахара, панель 6 ячеек, поле гнёзд 4×4.
 * Интерактив появится в M1.
 */
@Composable
fun LevelScreen(levelNumber: Int, onBack: () -> Unit) {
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
            Text("Уровень $levelNumber", fontSize = 20.sp)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PitPlaceholder()
            Spacer(Modifier.height(12.dp))
            SugarPicture(levelNumber = levelNumber)
            Spacer(Modifier.height(12.dp))
            NestPanelPlaceholder()
            Spacer(Modifier.height(12.dp))
            NestArrivalsPlaceholder(levelNumber = levelNumber)
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Яма — приёмник сахара над картиной. */
@Composable
private fun PitPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.7f)
            .height(36.dp)
            .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Text("яма", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Картина из сахарных пикселей: раскладка детерминирована номером уровня. */
@Composable
private fun SugarPicture(levelNumber: Int) {
    val cols = 8
    val rows = 10
    val rnd = Random(levelNumber)
    Column(
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .clip(RoundedCornerShape(8.dp))
            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
            .padding(4.dp),
    ) {
        repeat(rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(cols) {
                    val color = levelPalette[rnd.nextInt(levelPalette.size)]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(1.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(color),
                    )
                }
            }
        }
    }
}

/** Панель гнёзд: 6 ячеек под картиной. */
@Composable
private fun NestPanelPlaceholder() {
    Row(
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .clip(RoundedCornerShape(8.dp))
            .border(2.dp, MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(8.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(6) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surface),
            )
        }
    }
}

/** Поле arrivals: гнёзда приходят снизу, ставить можно только верхние. */
@Composable
private fun NestArrivalsPlaceholder(levelNumber: Int) {
    val rnd = Random(levelNumber * 7 + 3)
    Column(
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .clip(RoundedCornerShape(8.dp))
            .border(2.dp, MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(8.dp))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(4) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(4) { col ->
                    val color = levelPalette[rnd.nextInt(levelPalette.size)]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(color.copy(alpha = if (row == 0) 1f else 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = (rnd.nextInt(9) + 2).toString(),
                            fontSize = 12.sp,
                            color = androidx.compose.ui.graphics.Color.Black,
                        )
                    }
                }
            }
        }
    }
}
