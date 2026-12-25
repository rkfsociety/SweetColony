package com.rkfsociety.sweetcolony

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
internal fun SettingsScreen(
    sound: SoundEngine,
    updater: UpdateController,
    onBack: () -> Unit,
) {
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
                onClick = {
                    sound.playTap()
                    onBack()
                },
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
            Text(
                text = "Настройки",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = SweetPalette.cream,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AudioSettingCard(
                title = "Звуковые эффекты",
                subtitle = "Клики, гнёзда, сбор сахара и победа",
                enabled = sound.soundEnabled,
                volume = sound.soundVolume,
                onToggle = {
                    sound.updateSoundEnabled(it)
                    if (it) sound.playTap()
                },
                onVolumeChange = { sound.updateSoundVolume(it) },
            )

            AudioSettingCard(
                title = "Музыка",
                subtitle = "Фоновая мелодия колонии",
                enabled = sound.musicEnabled,
                volume = sound.musicVolume,
                onToggle = {
                    sound.playTap()
                    sound.updateMusicEnabled(it)
                },
                onVolumeChange = { sound.updateMusicVolume(it) },
            )

            Button(
                onClick = { sound.playWin() },
                enabled = sound.soundEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SweetPalette.honey,
                    contentColor = SweetPalette.cocoaText,
                ),
            ) {
                Text("Проверить звук", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            UpdateSettingsCard(updater)
        }
    }
}

@Composable
private fun AudioSettingCard(
    title: String,
    subtitle: String,
    enabled: Boolean,
    volume: Float,
    onToggle: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(listOf(Color(0xFF331E12), Color(0xFF24140B)))
            )
            .border(1.dp, SweetPalette.boardBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = SweetPalette.cream,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = SweetPalette.cocoaText,
                    checkedTrackColor = SweetPalette.honey,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = SweetPalette.dockBg,
                    uncheckedBorderColor = SweetPalette.boardBorder,
                ),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Громкость: ${(volume * 100).roundToInt()}%",
                fontSize = 13.sp,
                color = if (enabled) SweetPalette.honey else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(120.dp),
            )
            Slider(
                value = volume,
                onValueChange = onVolumeChange,
                enabled = enabled,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = SweetPalette.honey,
                    activeTrackColor = SweetPalette.honey,
                    inactiveTrackColor = SweetPalette.dockBg,
                ),
            )
        }
    }
}
