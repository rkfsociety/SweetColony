package com.rkfsociety.sweetcolony

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
            .background(SweetPalette.boardBg)
            .border(1.dp, SweetPalette.boardBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Обновления", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = SweetPalette.cream)
        Text(
            "Установлена версия ${updater.versionName} · GitHub",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when (current) {
            UpdateState.Idle -> Text("Проверить наличие новой версии.")
            UpdateState.Checking -> {
                Text("Проверяем обновления…")
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            UpdateState.Current -> Text("Установлена актуальная версия.")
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
                Text(current.message, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
