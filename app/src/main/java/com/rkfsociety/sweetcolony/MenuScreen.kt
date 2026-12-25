package com.rkfsociety.sweetcolony

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MenuScreen(
    versionName: String,
    updateVersion: String?,
    onPlay: () -> Unit,
    onSettings: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SweetPalette.screenBrush),
    ) {
        // Мягкое медовое свечение за эмблемой
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SweetPalette.honey.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.30f),
                    radius = size.width * 0.65f,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.30f),
                radius = size.width * 0.65f,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            SugarEmblem()
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Sweet Colony",
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SweetPalette.honey,
                letterSpacing = 0.5.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "разбирай сахарные картины колонией муравьёв",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(44.dp))
            Button(
                onClick = onPlay,
                modifier = Modifier
                    .widthIn(min = 240.dp)
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SweetPalette.honey,
                    contentColor = SweetPalette.cocoaText,
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
            ) {
                Text("Играть", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = onSettings,
                modifier = Modifier
                    .widthIn(min = 240.dp)
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, SweetPalette.boardBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = SweetPalette.boardBg.copy(alpha = 0.7f),
                    contentColor = SweetPalette.cream,
                ),
            ) {
                Text("Настройки", fontSize = 17.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(44.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(SweetPalette.dockBg.copy(alpha = 0.7f))
                    .border(1.dp, SweetPalette.boardBorder.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .clickable(enabled = updateVersion != null, onClick = onSettings)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = if (updateVersion == null) "v$versionName" else "v$versionName · Доступно v$updateVersion",
                    fontSize = 12.sp,
                    color = if (updateVersion == null) MaterialTheme.colorScheme.onSurfaceVariant else SweetPalette.honey,
                )
            }
        }
    }
}

/** Декоративная сахарная пиксель-эмблема (сердечко из сахарных кубиков). */
@Composable
private fun SugarEmblem() {
    val heart = listOf(
        ".RR.RR.",
        "RYYRYRR",
        "RYYYYYR",
        "RYYWYYR",
        ".RYYYR.",
        "..RYR..",
        "...R...",
    )
    Box(
        modifier = Modifier
            .size(124.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF3A2214), SweetPalette.dockBg)
                )
            )
            .border(2.dp, SweetPalette.boardBorder, RoundedCornerShape(28.dp))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = heart[0].length
            val rows = heart.size
            val cs = minOf(size.width / cols, size.height / rows)
            val ox = (size.width - cs * cols) / 2f
            val oy = (size.height - cs * rows) / 2f
            for (y in 0 until rows) for (x in 0 until cols) {
                val base = when (heart[y][x]) {
                    'R' -> levelPalette[0]
                    'Y' -> levelPalette[1]
                    'W' -> levelPalette[10]
                    else -> continue
                }
                val px = ox + x * cs
                val py = oy + y * cs
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.35f),
                    topLeft = Offset(px + 1.5f, py + 2.5f),
                    size = Size(cs - 2f, cs - 2f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(base.lighten(0.18f), base.darken(0.18f)),
                        startY = py,
                        endY = py + cs,
                    ),
                    topLeft = Offset(px + 1f, py + 1f),
                    size = Size(cs - 2f, cs - 2f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.42f),
                    topLeft = Offset(px + 2.5f, py + 2.5f),
                    size = Size(cs * 0.34f, cs * 0.24f),
                    cornerRadius = CornerRadius(1.5.dp.toPx()),
                )
            }
        }
    }
}
