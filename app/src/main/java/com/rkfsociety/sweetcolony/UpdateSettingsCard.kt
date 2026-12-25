package com.rkfsociety.sweetcolony

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun UpdateSettingsCard(updater: UpdateController) {
    val context = LocalContext.current
    val current = updater.state
    val busy = current == UpdateState.Checking || current is UpdateState.Downloading ||
        current is UpdateState.Verifying
    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SweetPalette.cardBrush)
            .border(1.dp, SweetPalette.boardBorder, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Обновления", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = SweetPalette.cream)
                Text("Проверка через GitHub", fontSize = 12.sp, color = SweetPalette.muted)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(SweetPalette.dockBg)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text("v${updater.versionName}", fontSize = 12.sp, color = SweetPalette.honey, fontWeight = FontWeight.Bold)
            }
        }
        when (current) {
            UpdateState.Idle -> Text("Проверить наличие новой версии.")
            UpdateState.Checking -> {
                Text("Проверяем обновления…")
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            UpdateState.Current -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SweetPalette.success.copy(alpha = 0.1f))
                    .border(1.dp, SweetPalette.success.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text("✓  Установлена актуальная версия.", color = SweetPalette.success, fontSize = 13.sp)
            }
            is UpdateState.Available -> {
                Text("Доступна версия ${current.release.version}", color = SweetPalette.honey)
                Button(onClick = updater::download, modifier = Modifier.fillMaxWidth()) {
                    Text("Скачать обновление")
                }
            }
            is UpdateState.Downloading -> {
                val fraction = (current.received.toDouble() / current.release.size).coerceIn(0.0, 1.0)
                Text("Скачивание ${(fraction * 100).toInt()}%")
                LinearProgressIndicator(progress = { fraction.toFloat() }, modifier = Modifier.fillMaxWidth())
            }
            is UpdateState.Verifying -> {
                Text("Проверяем файл и его подпись…")
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            is UpdateState.Ready -> {
                Text("Версия ${current.release.version} проверена.", color = SweetPalette.honey)
                current.message?.let { Text(it, fontSize = 12.sp) }
                Button(onClick = { updater.install(context) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Установить")
                }
            }
            is UpdateState.Failed -> {
                Text(current.message, color = SweetPalette.danger)
                if (current.release != null) {
                    OutlinedButton(onClick = updater::download, modifier = Modifier.fillMaxWidth()) {
                        Text("Повторить скачивание")
                    }
                }
            }
        }
        OutlinedButton(
            onClick = updater::check,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Проверить обновления")
        }
    }
}
