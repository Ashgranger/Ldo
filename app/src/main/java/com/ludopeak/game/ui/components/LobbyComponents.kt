package com.ludopeak.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.ludopeak.game.data.AnimationSpeed
import com.ludopeak.game.data.BoardTheme
import com.ludopeak.game.data.GameSettings
import com.ludopeak.game.game.AiDifficulty
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.PlayerSetupConfig
import com.ludopeak.game.ui.theme.DangerCrimson
import com.ludopeak.game.ui.theme.IvoryText
import com.ludopeak.game.ui.theme.LudoGreen
import com.ludopeak.game.ui.theme.LudoRed
import com.ludopeak.game.ui.theme.LudoYellow
import com.ludopeak.game.ui.theme.MutedSlate
import com.ludopeak.game.ui.theme.RoyalGold
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.RoyalNavyElevated
import com.ludopeak.game.ui.theme.RoyalNavySurface
import com.ludopeak.game.ui.theme.palette

@Composable
fun LobbyPlayerCard(
    index: Int,
    player: PlayerSetupConfig,
    nameError: String?,
    canToggleToAi: Boolean,
    onAvatarClick: () -> Unit,
    onNameChange: (String) -> Unit,
    onColorChange: (PlayerColor) -> Unit,
    onToggleAi: () -> Unit,
    onDifficultyChange: (AiDifficulty) -> Unit,
) {
    val palette = player.color.palette()
    val borderColor = if (nameError != null) DangerCrimson else palette.primary.copy(alpha = 0.72f)

    RoyalCard(
        borderColor = borderColor,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .testTag("lobby_player_card_$index"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Tappable avatar preview (48.dp touch target)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onAvatarClick)
                        .testTag("setup_avatar_button_$index"),
                ) {
                    PlayerAvatarBadge(
                        avatarId = player.avatarId,
                        size = 48.dp,
                        borderColor = palette.primary,
                        borderWidth = 2.5.dp,
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(RoyalNavyElevated)
                            .border(1.dp, RoyalGoldBright, CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Change avatar for player ${index + 1}",
                            tint = RoyalGoldBright,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                OutlinedTextField(
                    value = player.name,
                    onValueChange = onNameChange,
                    singleLine = true,
                    isError = nameError != null,
                    label = {
                        Text(
                            if (player.isAi) "Bot ${index + 1} Name"
                            else "Player ${index + 1} Nickname",
                        )
                    },
                    supportingText = if (nameError != null) {
                        { Text(nameError, color = DangerCrimson) }
                    } else null,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = RoyalGold.copy(alpha = 0.25f),
                        errorBorderColor = DangerCrimson,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        focusedLabelColor = palette.light,
                        unfocusedLabelColor = MutedSlate,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("setup_player_name_$index"),
                )
            }

            Spacer(Modifier.height(10.dp))

            // Color row + Human/Bot toggle chip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                PlayerColor.entries.forEach { colorOption ->
                    val optPalette = colorOption.palette()
                    val isSelected = player.color == colorOption
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onColorChange(colorOption) }
                            .testTag("color_p${index}_${colorOption.name.lowercase()}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(optPalette.primary)
                                .border(
                                    width = if (isSelected) 3.dp else 1.5.dp,
                                    color = if (isSelected) Color.White else Color.Black.copy(alpha = 0.35f),
                                    shape = CircleShape,
                                ),
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected ${colorOption.displayName}",
                                    tint = optPalette.onPrimary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                // Human / Bot seat toggle (48.dp height touch target)
                val toggleEnabled = player.isAi || canToggleToAi
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (player.isAi) RoyalNavySurface else palette.primary.copy(alpha = 0.24f),
                    border = BorderStroke(
                        width = 1.4.dp,
                        color = if (player.isAi) RoyalGold.copy(alpha = 0.65f) else palette.primary,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = toggleEnabled, onClick = onToggleAi)
                        .testTag("toggle_ai_p$index"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Icon(
                            imageVector = if (player.isAi) Icons.Rounded.SmartToy else Icons.Rounded.Person,
                            contentDescription = null,
                            tint = if (player.isAi) RoyalGoldBright else palette.light,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (player.isAi) "AI Bot" else "Human",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (player.isAi) RoyalGoldBright else IvoryText,
                        )
                    }
                }
            }

            // Per-opponent AI Difficulty pills
            if (player.isAi) {
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AiDifficulty.entries.forEach { diff ->
                        val selected = player.aiDifficulty == diff
                        val accent = when (diff) {
                            AiDifficulty.EASY -> LudoGreen
                            AiDifficulty.MEDIUM -> LudoYellow
                            AiDifficulty.HARD -> LudoRed
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) accent.copy(alpha = 0.26f) else RoyalNavySurface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) accent else Color.White.copy(alpha = 0.12f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onDifficultyChange(diff) }
                                .testTag("p${index}_diff_${diff.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = diff.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) accent else MutedSlate,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "AI Personality: ${player.aiDifficulty.description}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate,
                )
            }
        }
    }
}

@Composable
fun LobbyBoardThemePicker(
    selectedTheme: BoardTheme,
    onSelectTheme: (BoardTheme) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoardTheme.entries.chunked(2).forEach { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                pair.forEach { theme ->
                    val selected = theme == selectedTheme
                    val frameColors = theme.frameColors.map { Color(it) }
                    val borderColors = theme.borderColors.map { Color(it) }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RoyalNavyElevated,
                        border = BorderStroke(
                            width = if (selected) 2.2.dp else 1.dp,
                            color = if (selected) RoyalGoldBright else RoyalGold.copy(alpha = 0.22f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectTheme(theme) }
                            .testTag("lobby_theme_${theme.name.lowercase()}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Brush.linearGradient(frameColors))
                                    .border(1.5.dp, Brush.linearGradient(borderColors), RoundedCornerShape(9.dp)),
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected theme",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(9.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = theme.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) RoyalGoldBright else IvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = theme.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LobbyMatchSettingsCard(
    settings: GameSettings,
    onSetSpeed: (AnimationSpeed) -> Unit,
    onToggleHighlight: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
) {
    RoyalCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = RoyalGoldBright, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Animation Speed",
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                AnimationSpeed.entries.forEach { speed ->
                    val selected = settings.animationSpeed == speed
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) RoyalGold else RoyalNavySurface,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSetSpeed(speed) }
                            .testTag("lobby_speed_${speed.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = speed.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color(0xFF281A00) else IvoryText,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            CompactSettingRow(
                icon = Icons.Rounded.Highlight,
                label = "Highlight Valid Moves",
                checked = settings.highlightValidMoves,
                onToggle = onToggleHighlight,
                testTag = "lobby_highlight_toggle",
            )
            CompactSettingRow(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                label = "Sound Effects",
                checked = settings.soundEnabled,
                onToggle = onToggleSound,
                testTag = "lobby_sound_toggle",
            )
            CompactSettingRow(
                icon = Icons.Rounded.Vibration,
                label = "Haptic Vibration",
                checked = settings.vibrationEnabled,
                onToggle = onToggleVibration,
                testTag = "lobby_vibration_toggle",
            )
        }
    }
}

@Composable
private fun CompactSettingRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 4.dp)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) RoyalGoldBright else MutedSlate,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = IvoryText,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = LudoGreen,
            ),
        )
    }
}

@Composable
fun LobbyAvatarPickerDialog(
    playerName: String,
    currentAvatarId: Int,
    accentColor: Color,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = RoyalNavyElevated,
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.7f)),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(20.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Choose Avatar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryText,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MutedSlate)
                    }
                }
                Text(
                    text = playerName.ifBlank { "Player" },
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                )
                Spacer(Modifier.height(12.dp))
                AVATAR_PRESETS.chunked(4).forEach { rowPresets ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        rowPresets.forEach { preset ->
                            val selected = preset.id == currentAvatarId
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) accentColor.copy(alpha = 0.18f) else Color.Transparent)
                                    .clickable {
                                        onSelect(preset.id)
                                        onDismiss()
                                    }
                                    .padding(vertical = 6.dp)
                                    .testTag("lobby_avatar_choice_${preset.id}"),
                            ) {
                                PlayerAvatarBadge(
                                    avatarId = preset.id,
                                    size = 44.dp,
                                    borderColor = if (selected) accentColor else Color.Transparent,
                                    borderWidth = if (selected) 3.dp else 0.dp,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) accentColor else MutedSlate,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
