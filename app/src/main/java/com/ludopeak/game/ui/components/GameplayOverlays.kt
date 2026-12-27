package com.ludopeak.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.ludopeak.game.data.GameSettings
import com.ludopeak.game.game.MoveHistoryEntry
import com.ludopeak.game.ui.theme.IvoryText
import com.ludopeak.game.ui.theme.LudoGreen
import com.ludopeak.game.ui.theme.MutedSlate
import com.ludopeak.game.ui.theme.RoyalGold
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.RoyalNavyElevated
import com.ludopeak.game.ui.theme.RoyalNavySurface
import com.ludopeak.game.ui.theme.palette
import kotlin.math.roundToInt

/** Scrollable in-game Move History viewer consuming the Part 5 engine log. */
@Composable
fun MoveHistorySheetDialog(
    entries: List<MoveHistoryEntry>,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = RoyalNavyElevated,
            border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("move_history_dialog"),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = RoyalGoldBright,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Move History",
                        style = MaterialTheme.typography.headlineSmall,
                        color = RoyalGoldBright,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close move history",
                            tint = MutedSlate,
                        )
                    }
                }
                Text(
                    text = "${entries.size} recorded events this match",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate,
                )
                Spacer(Modifier.height(10.dp))

                if (entries.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = null,
                            tint = MutedSlate.copy(alpha = 0.6f),
                            modifier = Modifier.size(38.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "No moves yet. Roll the dice to start!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                    ) {
                        items(entries.asReversed()) { entry ->
                            val pal = entry.playerColor.palette()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(RoyalNavySurface.copy(alpha = 0.8f))
                                    .border(1.dp, pal.primary.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(pal.primary)
                                        .border(1.5.dp, Color.White, CircleShape),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = IvoryText,
                                    )
                                    Text(
                                        text = "Turn #${entry.turnNumber} • ${entry.playerName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSlate,
                                    )
                                }
                                if (entry.diceValue != null) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = pal.primary.copy(alpha = 0.25f),
                                        border = BorderStroke(1.dp, pal.primary.copy(alpha = 0.6f)),
                                    ) {
                                        Text(
                                            text = entry.diceValue.toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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

/** Independent Music, Sound FX, Volume, and Haptic controls accessible during gameplay. */
@Composable
fun AudioControlsDialog(
    settings: GameSettings,
    onToggleMusic: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onToggleSound: () -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onToggleVibration: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = RoyalNavyElevated,
            border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("audio_controls_dialog"),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Audio & Feedback",
                        style = MaterialTheme.typography.headlineSmall,
                        color = RoyalGoldBright,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close audio settings",
                            tint = MutedSlate,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                // Music toggle + volume slider
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(RoyalNavySurface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (settings.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                            contentDescription = null,
                            tint = if (settings.musicEnabled) RoyalGoldBright else MutedSlate,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Background Music",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = settings.musicEnabled,
                            onCheckedChange = { onToggleMusic() },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = LudoGreen),
                            modifier = Modifier.testTag("audio_music_toggle"),
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Slider(
                            value = settings.musicVolume,
                            onValueChange = onMusicVolumeChange,
                            enabled = settings.musicEnabled,
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = RoyalGoldBright,
                                activeTrackColor = RoyalGold,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("audio_music_volume_slider"),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${(settings.musicVolume * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate,
                            modifier = Modifier.width(38.dp),
                            textAlign = TextAlign.End,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Sound FX toggle + volume slider
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(RoyalNavySurface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (settings.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = null,
                            tint = if (settings.soundEnabled) RoyalGoldBright else MutedSlate,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Sound Effects",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = settings.soundEnabled,
                            onCheckedChange = { onToggleSound() },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = LudoGreen),
                            modifier = Modifier.testTag("audio_sfx_toggle"),
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Slider(
                            value = settings.sfxVolume,
                            onValueChange = onSfxVolumeChange,
                            enabled = settings.soundEnabled,
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = RoyalGoldBright,
                                activeTrackColor = RoyalGold,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("audio_sfx_volume_slider"),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${(settings.sfxVolume * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate,
                            modifier = Modifier.width(38.dp),
                            textAlign = TextAlign.End,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Vibration toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(RoyalNavySurface)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Vibration,
                        contentDescription = null,
                        tint = if (settings.vibrationEnabled) RoyalGoldBright else MutedSlate,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Haptic Vibration",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = settings.vibrationEnabled,
                        onCheckedChange = { onToggleVibration() },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = LudoGreen),
                        modifier = Modifier.testTag("audio_vibration_toggle"),
                    )
                }

                Spacer(Modifier.height(14.dp))
                RoyalGlossButton(
                    text = "Done",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
