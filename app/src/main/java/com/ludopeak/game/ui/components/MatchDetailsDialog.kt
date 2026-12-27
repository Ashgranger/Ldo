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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ludopeak.game.game.MatchSummary
import com.ludopeak.game.game.formatMatchDuration
import com.ludopeak.game.ui.theme.CoinAmber
import com.ludopeak.game.ui.theme.DangerCrimson
import com.ludopeak.game.ui.theme.IvoryText
import com.ludopeak.game.ui.theme.LudoBlue
import com.ludopeak.game.ui.theme.MutedSlate
import com.ludopeak.game.ui.theme.RoyalGold
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.RoyalNavyDark
import com.ludopeak.game.ui.theme.RoyalNavyElevated
import com.ludopeak.game.ui.theme.RoyalNavySurface
import com.ludopeak.game.ui.theme.SuccessEmerald
import com.ludopeak.game.ui.theme.VibrantViolet
import com.ludopeak.game.ui.theme.palette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MatchDetailsDialog(
    summary: MatchSummary,
    onDismiss: () -> Unit,
) {
    val winnerPalette = summary.winnerColor.palette()
    val formattedDate = remember(summary.timestampMillis) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(summary.timestampMillis))
    }
    val resultBadgeColor = when {
        summary.isLocalMatch -> LudoBlue
        summary.humanWon -> SuccessEmerald
        else -> DangerCrimson
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = RoyalNavyElevated,
            border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .heightIn(max = 680.dp)
                .testTag("match_details_dialog"),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = RoyalGoldBright,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Match Details",
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("match_details_close_icon"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close match details",
                            tint = IvoryText,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                ) {
                    // Winner Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = winnerPalette.primary.copy(alpha = 0.16f),
                        border = BorderStroke(1.5.dp, winnerPalette.primary.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp),
                        ) {
                            PlayerAvatarBadge(
                                avatarId = summary.winnerAvatarId,
                                size = 50.dp,
                                borderWidth = 2.5.dp,
                                borderColor = winnerPalette.primary,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                BadgeChip(
                                    text = summary.resultLabel,
                                    containerColor = resultBadgeColor,
                                    contentColor = Color.White,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${summary.winnerName} (${summary.winnerColor.displayName})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IvoryText,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        append(summary.mode.label)
                                        if (summary.aiDifficulty != null && !summary.isLocalMatch) {
                                            append(" • ${summary.aiDifficulty.label} AI")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlate,
                                )
                            }
                        }
                    }

                    // Duration / Turns / Players Strip
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        DetailMetricTile(
                            icon = Icons.Rounded.Schedule,
                            label = "Duration",
                            value = formatMatchDuration(summary.durationSeconds),
                            accent = LudoBlue,
                            modifier = Modifier.weight(1f),
                        )
                        DetailMetricTile(
                            icon = Icons.Rounded.Tag,
                            label = "Turns",
                            value = "${summary.totalTurns}",
                            accent = RoyalGoldBright,
                            modifier = Modifier.weight(1f),
                        )
                        DetailMetricTile(
                            icon = Icons.Rounded.Group,
                            label = "Players",
                            value = "${summary.players.size}",
                            accent = VibrantViolet,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Rewards Breakdown
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = RoyalNavySurface,
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Text(
                                text = "Rewards Earned",
                                style = MaterialTheme.typography.titleMedium,
                                color = RoyalGoldBright,
                                fontWeight = FontWeight.Bold,
                            )
                            RewardBreakdownRow(
                                icon = Icons.Rounded.MonetizationOn,
                                label = "Match Virtual Coins",
                                value = "+${summary.coinsEarned}",
                                valueColor = CoinAmber,
                            )
                            if (summary.achievementCoinsEarned > 0) {
                                RewardBreakdownRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    label = "Achievement Bonus Coins",
                                    value = "+${summary.achievementCoinsEarned}",
                                    valueColor = CoinAmber,
                                )
                            }
                            if (summary.xpEarned > 0 || summary.achievementXpEarned > 0) {
                                RewardBreakdownRow(
                                    icon = Icons.Rounded.TrendingUp,
                                    label = "Match XP",
                                    value = "+${summary.xpEarned} XP",
                                    valueColor = Color(0xFFC4B5FD),
                                )
                                if (summary.achievementXpEarned > 0) {
                                    RewardBreakdownRow(
                                        icon = Icons.Rounded.AutoAwesome,
                                        label = "Achievement Bonus XP",
                                        value = "+${summary.achievementXpEarned} XP",
                                        valueColor = Color(0xFFC4B5FD),
                                    )
                                }
                            }
                            if (summary.leveledUp) {
                                Text(
                                    text = "Level Up! Lv. ${summary.levelBefore} → Lv. ${summary.levelAfter}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SuccessEmerald,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    // Player Breakdown
                    Text(
                        text = "Player Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                        fontWeight = FontWeight.Bold,
                    )
                    summary.players.forEach { pr ->
                        val pal = pr.color.palette()
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (pr.rank == 1) RoyalGold.copy(alpha = 0.14f) else RoyalNavyDark.copy(alpha = 0.72f),
                            border = BorderStroke(
                                width = if (pr.rank == 1) 1.2.dp else 1.dp,
                                color = if (pr.rank == 1) RoyalGoldBright.copy(alpha = 0.6f) else pal.primary.copy(alpha = 0.28f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (pr.rank == 1) RoyalGoldBright else RoyalNavySurface),
                                ) {
                                    Text(
                                        text = "#${pr.rank}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (pr.rank == 1) Color(0xFF281A00) else IvoryText,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                PlayerAvatarBadge(
                                    avatarId = pr.avatarId,
                                    size = 34.dp,
                                    borderWidth = 2.dp,
                                    borderColor = pal.primary,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            append(pr.name)
                                            if (pr.isAi) {
                                                append(" (AI")
                                                if (pr.aiDifficulty != null) append(" ${pr.aiDifficulty.label}")
                                                append(")")
                                            }
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = IvoryText,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${pr.finishedTokens}/4 Home • ${pr.captures} captures • ${pr.timesCaptured} lost • ${pr.sixesRolled} sixes",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSlate,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(pal.primary)
                                        .border(1.2.dp, Color.White, CircleShape),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                RoyalGlossButton(
                    text = "Close",
                    onClick = onDismiss,
                    height = 50.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "match_details_close_button",
                )
            }
        }
    }
}

@Composable
private fun DetailMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = RoyalNavySurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = IvoryText,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
            )
        }
    }
}

@Composable
private fun RewardBreakdownRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(icon, contentDescription = null, tint = valueColor, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = IvoryText,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor,
            fontWeight = FontWeight.Bold,
        )
    }
}
