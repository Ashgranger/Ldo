package com.ludopeak.game.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ludopeak.game.R
import com.ludopeak.game.data.PlayerStats
import com.ludopeak.game.game.MatchSummary
import com.ludopeak.game.game.formatMatchDuration
import com.ludopeak.game.i18n.gameModeLabel
import com.ludopeak.game.i18n.tr
import com.ludopeak.game.ui.components.BadgeChip
import com.ludopeak.game.ui.components.PlayerAvatarBadge
import com.ludopeak.game.ui.components.RoyalBackdrop
import com.ludopeak.game.ui.components.RoyalCard
import com.ludopeak.game.ui.components.RoyalGlossButton
import com.ludopeak.game.ui.theme.CoinAmber
import com.ludopeak.game.ui.theme.DangerCrimson
import com.ludopeak.game.ui.theme.IvoryText
import com.ludopeak.game.ui.theme.LudoBlue
import com.ludopeak.game.ui.theme.LudoGreen
import com.ludopeak.game.ui.theme.LudoRed
import com.ludopeak.game.ui.theme.LudoYellow
import com.ludopeak.game.ui.theme.MutedSlate
import com.ludopeak.game.ui.theme.RoyalGold
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.RoyalNavyDark
import com.ludopeak.game.ui.theme.RoyalNavySurface
import com.ludopeak.game.ui.theme.SuccessEmerald
import com.ludopeak.game.ui.theme.VibrantViolet
import com.ludopeak.game.ui.theme.palette
import kotlin.random.Random

private data class ConfettiPiece(
    val xFraction: Float,
    val speed: Float,
    val initialPhase: Float,
    val color: Color,
    val widthDp: Float,
    val heightDp: Float,
)

@Composable
fun ResultScreen(
    summary: MatchSummary,
    stats: PlayerStats,
    unlockedAchievements: List<String>,
    isOnline: Boolean = true,
    showBonusAdOffer: Boolean = false,
    onWatchBonusAd: () -> Unit = {},
    onViewMatchDetails: () -> Unit,
    onPlayAgain: () -> Unit,
    onGoHome: () -> Unit,
) {
    val s = tr()
    val winnerPalette = summary.winnerColor.palette()
    val showCelebration = summary.isLocalMatch || summary.humanWon

    val infinite = rememberInfiniteTransition(label = "victory_confetti")
    val fall by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "confetti_fall",
    )
    val levelPulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "level_up_pulse",
    )

    var targetXpFraction by remember(summary.matchId) { mutableFloatStateOf(0f) }
    LaunchedEffect(summary.matchId, stats.levelProgressFraction) {
        targetXpFraction = stats.levelProgressFraction.coerceIn(0f, 1f)
    }
    val animatedXp by animateFloatAsState(
        targetValue = targetXpFraction,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "result_xp_progress",
    )

    val confetti = remember {
        val colors = listOf(LudoRed, LudoGreen, LudoYellow, LudoBlue, RoyalGoldBright, Color.White)
        List(36) { idx ->
            val r = Random(idx * 97 + 13)
            ConfettiPiece(
                xFraction = r.nextFloat(),
                speed = 0.65f + r.nextFloat() * 0.9f,
                initialPhase = r.nextFloat(),
                color = colors[idx % colors.size],
                widthDp = 8f + r.nextFloat() * 7f,
                heightDp = 12f + r.nextFloat() * 10f,
            )
        }
    }

    val titleText = when {
        summary.isLocalMatch -> s.matchCompleteTitle
        summary.humanWon -> s.victoryTitle
        else -> s.defeatTitle
    }
    val titleColor = when {
        summary.isLocalMatch -> RoyalGoldBright
        summary.humanWon -> RoyalGoldBright
        else -> Color(0xFF93C5FD)
    }
    val subtitleText = when {
        summary.isLocalMatch -> "${summary.winnerName} wins the local crown!"
        summary.humanWon -> "${summary.winnerName} claims the Royal Crown!"
        else -> "${summary.winnerName} won this round — rematch for the crown!"
    }
    val resultChipColor = when {
        summary.isLocalMatch -> LudoBlue
        summary.humanWon -> SuccessEmerald
        else -> DangerCrimson
    }

    RoyalBackdrop(useVelvetImage = true) {
        // Animated confetti shower for victories & local matches
        if (showCelebration) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                confetti.forEach { piece ->
                    val yNorm = (piece.initialPhase + fall * piece.speed) % 1f
                    val x = piece.xFraction * size.width
                    val y = yNorm * size.height
                    rotate(degrees = (yNorm * 360f) + (piece.xFraction * 180f), pivot = Offset(x, y)) {
                        drawRect(
                            color = piece.color.copy(alpha = 0.78f),
                            topLeft = Offset(x - piece.widthDp / 2f, y - piece.heightDp / 2f),
                            size = Size(piece.widthDp, piece.heightDp),
                        )
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .widthIn(max = 580.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BadgeChip(
                    text = summary.resultLabel,
                    containerColor = resultChipColor,
                    contentColor = Color.White,
                )
                BadgeChip(
                    text = gameModeLabel(summary.mode, s).uppercase(),
                    containerColor = winnerPalette.primary,
                    contentColor = winnerPalette.onPrimary,
                )
            }
            Spacer(Modifier.height(10.dp))

            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_victory_crown)
            } else null

            // Winner crown + overlaid winner avatar badge
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier.height(172.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .align(Alignment.TopCenter)
                        .clip(RoundedCornerShape(30.dp))
                        .border(
                            width = 3.dp,
                            color = if (showCelebration) RoyalGoldBright else Color(0xFF64748B),
                            shape = RoundedCornerShape(30.dp),
                        )
                        .background(RoyalNavyDark),
                ) {
                    AsyncImage(
                        model = R.drawable.img_victory_crown,
                        contentDescription = if (showCelebration) "Victory Royal Crown" else "Match Complete Crown",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                PlayerAvatarBadge(
                    avatarId = summary.winnerAvatarId,
                    size = 56.dp,
                    borderWidth = 3.dp,
                    borderColor = winnerPalette.primary,
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = titleText,
                style = MaterialTheme.typography.displayMedium,
                color = titleColor,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            // Winner color & name tag
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(winnerPalette.primary)
                        .border(1.5.dp, Color.White, CircleShape),
                )
                Text(
                    text = "${s.winnerLabel}: ${summary.winnerName} • ${summary.winnerColor.displayName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = winnerPalette.light,
                )
            }

            Spacer(Modifier.height(12.dp))

            // Duration & Turns Quick Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = RoyalNavySurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, LudoBlue.copy(alpha = 0.45f)),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = LudoBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = formatMatchDuration(summary.durationSeconds),
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryText,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = RoyalNavySurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.Tag, contentDescription = null, tint = RoyalGoldBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${summary.totalTurns} ${s.turnsWord}",
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryText,
                        )
                    }
                }
            }

            // Level-Up Celebration Banner
            if (summary.leveledUp) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(2.dp, RoyalGoldBright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(levelPulse)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF4C1D95), VibrantViolet, Color(0xFF78350F)),
                            ),
                        )
                        .testTag("result_level_up_banner"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = "Level up",
                            tint = RoyalGoldBright,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = s.levelUp,
                                style = MaterialTheme.typography.titleLarge,
                                color = RoyalGoldBright,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "${s.levelWord} ${summary.levelBefore} → ${s.levelWord} ${summary.levelAfter}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Coins & XP Rewards Breakdown Card
            RoyalCard(
                borderColor = RoyalGold.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        // Coins Pill
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = RoyalGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, RoyalGoldBright.copy(alpha = 0.55f)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            ) {
                                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = CoinAmber, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "+${summary.totalCoinsAwarded}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = RoyalGoldBright,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (summary.achievementCoinsEarned > 0) {
                                        "${summary.coinsEarned} + ${summary.achievementCoinsEarned} bonus"
                                    } else {
                                        "Virtual Coins"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IvoryText.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        // XP Pill
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VibrantViolet.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color(0xFFA78BFA).copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            ) {
                                Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(22.dp))
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "+${summary.totalXpAwarded} XP",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color(0xFFDDD6FE),
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (summary.achievementXpEarned > 0) {
                                        "${summary.xpEarned} + ${summary.achievementXpEarned} bonus"
                                    } else {
                                        "Experience"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IvoryText.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        BadgeChip("LEVEL ${stats.level}", VibrantViolet, Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${stats.levelXpProgress} / ${stats.xpPerLevel} XP",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${stats.xpPerLevel - stats.levelXpProgress} XP to Lv. ${stats.level + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { animatedXp },
                        color = RoyalGoldBright,
                        trackColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                }
            }

            if (unlockedAchievements.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                RoyalCard(
                    borderColor = SuccessEmerald.copy(alpha = 0.65f),
                    backgroundColor = SuccessEmerald.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Icon(
                            Icons.Rounded.WorkspacePremium,
                            contentDescription = "Achievement unlocked",
                            tint = RoyalGoldBright,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Achievement Unlocked!",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF86EFAC),
                            )
                            Text(
                                text = unlockedAchievements.joinToString(", "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (summary.achievementCoinsEarned > 0 || summary.achievementXpEarned > 0) {
                                Text(
                                    text = "Bonus: +${summary.achievementCoinsEarned} coins • +${summary.achievementXpEarned} XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGoldBright,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Final Podium Rankings
            RoyalCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = RoyalGoldBright, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.finalStandings, style = MaterialTheme.typography.titleLarge, color = RoyalGoldBright)
                        Spacer(Modifier.weight(1f))
                        Text("${summary.players.size} ${s.playersSuffix}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(12.dp))
                    summary.players.forEach { pr ->
                        val pal = pr.color.palette()
                        val rankBadgeColor = when (pr.rank) {
                            1 -> RoyalGoldBright
                            2 -> Color(0xFFCBD5E1)
                            3 -> Color(0xFFCD7F32)
                            else -> MaterialTheme.colorScheme.surface
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (pr.rank == 1) RoyalGold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                                .border(
                                    width = if (pr.rank == 1) 1.5.dp else 0.dp,
                                    color = if (pr.rank == 1) RoyalGoldBright.copy(alpha = 0.65f) else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(rankBadgeColor),
                            ) {
                                Text(
                                    text = "#${pr.rank}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (pr.rank <= 3) Color(0xFF1F1600) else MaterialTheme.colorScheme.onSurface,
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
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pr.name + if (pr.isAi) " (AI)" else "",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${pr.finishedTokens}/4 Home • ${pr.captures} captures • ${pr.sixesRolled} sixes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            if (isOnline && showBonusAdOffer) {
                RoyalGlossButton(
                    text = "Bonus +${com.ludopeak.game.ads.AdFrequencyController.REWARDED_INTERSTITIAL_COINS} Coins • Watch Ad",
                    icon = Icons.Rounded.PlayCircle,
                    onClick = onWatchBonusAd,
                    gradientColors = listOf(SuccessEmerald, Color(0xFF047857)),
                    contentColor = Color.White,
                    height = 50.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "result_bonus_ad_button",
                )
                Spacer(Modifier.height(10.dp))
            }
            RoyalGlossButton(
                text = "View Match Details",
                icon = Icons.Rounded.Assessment,
                onClick = onViewMatchDetails,
                gradientColors = listOf(VibrantViolet, Color(0xFF5B21B6)),
                contentColor = Color.White,
                height = 50.dp,
                modifier = Modifier.fillMaxWidth(),
                testTag = "result_view_details_button",
            )
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                RoyalGlossButton(
                    text = s.navHome,
                    icon = Icons.Rounded.Home,
                    onClick = onGoHome,
                    gradientColors = listOf(RoyalNavySurface, RoyalNavyDark),
                    contentColor = IvoryText,
                    height = 54.dp,
                    modifier = Modifier.weight(1f),
                    testTag = "result_home_button",
                )
                RoyalGlossButton(
                    text = s.playAgain,
                    icon = Icons.Rounded.Refresh,
                    onClick = onPlayAgain,
                    height = 54.dp,
                    modifier = Modifier.weight(1.25f),
                    testTag = "result_play_again_button",
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
