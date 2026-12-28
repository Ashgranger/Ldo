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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.ludopeak.game.data.GuestProfile
import com.ludopeak.game.i18n.tr
import com.ludopeak.game.ui.theme.CoinAmber
import com.ludopeak.game.ui.theme.DangerCrimson
import com.ludopeak.game.ui.theme.IvoryText
import com.ludopeak.game.ui.theme.LudoGreen
import com.ludopeak.game.ui.theme.MutedSlate
import com.ludopeak.game.ui.theme.RoyalGold
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.RoyalNavyElevated
import com.ludopeak.game.ui.theme.RoyalNavySurface
import com.ludopeak.game.ui.theme.SuccessEmerald

@Composable
fun ProfileEditorDialog(
    profile: GuestProfile,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit,
) {
    var name by remember(profile.nickname) { mutableStateOf(profile.nickname) }
    var avatarId by remember(profile.avatarId) { mutableIntStateOf(profile.avatarId) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = RoyalNavyElevated,
            border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.55f)),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(22.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Edit Guest Profile",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryText,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MutedSlate)
                    }
                }
                Spacer(Modifier.height(10.dp))
                val frame = profileFramePreset(profile.accentFrameId)
                PlayerAvatarBadge(
                    avatarId = avatarId,
                    size = 76.dp,
                    borderColor = frame.borderColor,
                    borderWidth = 3.dp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Local ID: ${profile.guestId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Choose Avatar (${AVATAR_PRESETS.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate,
                )
                Spacer(Modifier.height(6.dp))
                AVATAR_PRESETS.chunked(4).forEach { rowPresets ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        rowPresets.forEach { preset ->
                            val selected = preset.id == avatarId
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .clickable { avatarId = preset.id },
                            ) {
                                PlayerAvatarBadge(
                                    avatarId = preset.id,
                                    size = 38.dp,
                                    borderColor = if (selected) frame.borderColor else Color.Transparent,
                                    borderWidth = if (selected) 3.dp else 0.dp,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 18) name = it },
                    label = { Text("Nickname (blank = Guest Player)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = frame.borderColor,
                        unfocusedBorderColor = MutedSlate.copy(alpha = 0.5f),
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        focusedLabelColor = RoyalGoldBright,
                        unfocusedLabelColor = MutedSlate,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nickname_input"),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Offline local profile • No login or cloud sync",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate,
                )
                Spacer(Modifier.height(18.dp))
                RoyalGlossButton(
                    text = tr().saveProfile,
                    onClick = { onSave(name, avatarId) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "save_profile_button",
                )
            }
        }
    }
}

@Composable
fun DailyRewardDialog(
    profile: GuestProfile,
    canClaim: Boolean,
    lastClaimedCoins: Int?,
    onClaim: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = RoyalNavyElevated,
            border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.65f)),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(22.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(RoyalGold.copy(alpha = 0.2f))
                        .border(2.dp, RoyalGoldBright, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = "Daily Reward",
                        tint = RoyalGoldBright,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tr().dailyFreeReward,
                    style = MaterialTheme.typography.headlineMedium,
                    color = RoyalGoldBright,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Virtual coins only — no login required!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate,
                )
                Spacer(Modifier.height(16.dp))

                // 7-day reward ladder
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    GuestProfile.DAILY_REWARDS.forEachIndexed { idx, amount ->
                        val dayNum = idx + 1
                        val currentStreakDay = (profile.dailyStreak % 7).let { if (it == 0 && !canClaim && profile.dailyStreak > 0) 7 else it }
                        val claimed = !canClaim && dayNum <= currentStreakDay || (canClaim && dayNum <= (profile.dailyStreak % 7))
                        val isToday = canClaim && dayNum == (profile.dailyStreak % 7) + 1
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isToday -> RoyalGold.copy(alpha = 0.28f)
                                        claimed -> SuccessEmerald.copy(alpha = 0.22f)
                                        else -> RoyalNavySurface
                                    },
                                )
                                .border(
                                    width = if (isToday) 1.5.dp else 1.dp,
                                    color = if (isToday) RoyalGoldBright else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .padding(vertical = 8.dp, horizontal = 2.dp),
                        ) {
                            Text(
                                text = "D$dayNum",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isToday) RoyalGoldBright else MutedSlate,
                            )
                            Spacer(Modifier.height(3.dp))
                            if (claimed) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Claimed",
                                    tint = SuccessEmerald,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.MonetizationOn,
                                    contentDescription = null,
                                    tint = CoinAmber,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "$amount",
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryText,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                if (lastClaimedCoins != null) {
                    Text(
                        text = "+$lastClaimedCoins Virtual Coins collected!",
                        style = MaterialTheme.typography.titleMedium,
                        color = SuccessEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(12.dp))
                    RoyalGlossButton(
                        text = "Awesome!",
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else if (canClaim) {
                    RoyalGlossButton(
                        text = "Claim +${profile.nextDailyRewardAmount()} Coins",
                        icon = Icons.Rounded.MonetizationOn,
                        onClick = onClaim,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "claim_daily_reward_button",
                    )
                } else {
                    Text(
                        text = "Today's reward already claimed. Come back tomorrow!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    RoyalGlossButton(
                        text = tr().close,
                        onClick = onDismiss,
                        gradientColors = listOf(RoyalNavySurface, RoyalNavySurface),
                        contentColor = IvoryText,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
fun ComingSoonDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = RoyalNavyElevated,
            border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.55f)),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(RoyalGold.copy(alpha = 0.18f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = RoyalGoldBright,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                BadgeChip("STAGE 2", RoyalGold, Color(0xFF281A00))
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tr().playWithFriends,
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryText,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Online private rooms, matchmaking, and leaderboards are coming in Stage 2! In Stage 1, play right away in Computer Mode or pass-and-play Local Multiplayer.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedSlate,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                RoyalGlossButton(
                    text = tr().gotIt,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun PauseMenuDialog(
    soundEnabled: Boolean,
    musicEnabled: Boolean = false,
    vibrationEnabled: Boolean,
    onResume: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit = {},
    onToggleVibration: () -> Unit,
    onOpenAudioControls: (() -> Unit)? = null,
    onRestart: () -> Unit,
    onOpenRules: () -> Unit,
    onExitHome: () -> Unit,
    onExitMatchWithoutSaving: () -> Unit = onExitHome,
) {
    val s = tr()
    Dialog(onDismissRequest = onResume) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = RoyalNavyElevated,
            border = BorderStroke(1.8.dp, RoyalGold.copy(alpha = 0.6f)),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(22.dp),
            ) {
                Text(
                    text = s.gamePaused,
                    style = MaterialTheme.typography.headlineLarge,
                    color = RoyalGoldBright,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = s.pauseSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate,
                )
                Spacer(Modifier.height(16.dp))

                // Quick audio & haptic toggles
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RoyalNavySurface)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = null,
                        tint = if (soundEnabled) RoyalGoldBright else MutedSlate,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(s.soundFx, style = MaterialTheme.typography.titleMedium, color = IvoryText, modifier = Modifier.weight(1f))
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = { onToggleSound() },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = LudoGreen),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RoyalNavySurface)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                        contentDescription = null,
                        tint = if (musicEnabled) RoyalGoldBright else MutedSlate,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(s.music, style = MaterialTheme.typography.titleMedium, color = IvoryText, modifier = Modifier.weight(1f))
                    Switch(
                        checked = musicEnabled,
                        onCheckedChange = { onToggleMusic() },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = LudoGreen),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RoyalNavySurface)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Vibration,
                        contentDescription = null,
                        tint = if (vibrationEnabled) RoyalGoldBright else MutedSlate,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(s.vibration, style = MaterialTheme.typography.titleMedium, color = IvoryText, modifier = Modifier.weight(1f))
                    Switch(
                        checked = vibrationEnabled,
                        onCheckedChange = { onToggleVibration() },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = LudoGreen),
                    )
                }
                if (onOpenAudioControls != null) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = onOpenAudioControls,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = RoyalGoldBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.volumeSliders, color = RoyalGoldBright, style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(Modifier.height(12.dp))
                RoyalGlossButton(
                    text = s.resumeGame,
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "resume_button",
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    RoyalGlossButton(
                        text = s.rules,
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        onClick = onOpenRules,
                        gradientColors = listOf(RoyalNavySurface, Color(0xFF1A2847)),
                        contentColor = IvoryText,
                        height = 50.dp,
                        modifier = Modifier.weight(1f),
                    )
                    RoyalGlossButton(
                        text = s.restart,
                        icon = Icons.Rounded.Refresh,
                        onClick = onRestart,
                        gradientColors = listOf(Color(0xFFDC2626), Color(0xFF991B1B)),
                        contentColor = Color.White,
                        height = 50.dp,
                        modifier = Modifier.weight(1f),
                        testTag = "restart_button",
                    )
                }
                Spacer(Modifier.height(10.dp))
                RoyalGlossButton(
                    text = s.saveMatchAndExit,
                    icon = Icons.Rounded.Home,
                    onClick = onExitHome,
                    gradientColors = listOf(RoyalNavySurface, Color(0xFF16213A)),
                    contentColor = RoyalGoldBright,
                    height = 50.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "exit_home_button",
                )
                Spacer(Modifier.height(10.dp))
                RoyalGlossButton(
                    text = s.exitMatch,
                    icon = Icons.AutoMirrored.Rounded.ExitToApp,
                    onClick = onExitMatchWithoutSaving,
                    gradientColors = listOf(Color(0xFF7F1D1D), Color(0xFF450A0A)),
                    contentColor = Color.White,
                    height = 50.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "exit_match_button",
                )
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = true,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = RoyalNavyElevated,
            border = BorderStroke(1.5.dp, (if (isDestructive) DangerCrimson else RoyalGold).copy(alpha = 0.55f)),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(22.dp),
            ) {
                Text(title, style = MaterialTheme.typography.headlineMedium, color = IvoryText)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedSlate,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(tr().cancel, color = MutedSlate, style = MaterialTheme.typography.labelLarge)
                    }
                    RoyalGlossButton(
                        text = confirmText,
                        onClick = onConfirm,
                        gradientColors = if (isDestructive) {
                            listOf(Color(0xFFEF4444), Color(0xFFB91C1C))
                        } else {
                            listOf(RoyalGoldBright, RoyalGold)
                        },
                        contentColor = if (isDestructive) Color.White else Color(0xFF281A00),
                        height = 48.dp,
                        modifier = Modifier.weight(1f),
                        testTag = "confirm_action_button",
                    )
                }
            }
        }
    }
}
