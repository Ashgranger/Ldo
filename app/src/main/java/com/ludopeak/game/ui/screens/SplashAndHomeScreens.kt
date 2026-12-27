package com.ludopeak.game.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ludopeak.game.R
import com.ludopeak.game.data.AchievementsCatalog
import com.ludopeak.game.data.BoardTheme
import com.ludopeak.game.data.GuestProfile
import com.ludopeak.game.data.PlayerStats
import com.ludopeak.game.game.GameState
import com.ludopeak.game.game.MatchSummary
import com.ludopeak.game.game.formatMatchDuration
import com.ludopeak.game.ui.components.AnimatedDice
import com.ludopeak.game.ui.components.BadgeChip
import com.ludopeak.game.ui.components.CoinPill
import com.ludopeak.game.ui.components.FourColorBar
import com.ludopeak.game.ui.components.PlayerAvatarBadge
import com.ludopeak.game.ui.components.RoyalBackdrop
import com.ludopeak.game.ui.components.RoyalCard
import com.ludopeak.game.ui.components.RoyalGlossButton
import com.ludopeak.game.ui.components.SectionHeading
import com.ludopeak.game.ui.theme.CoinAmber
import com.ludopeak.game.ui.theme.IvoryText
import com.ludopeak.game.ui.theme.LocalIsDarkTheme
import com.ludopeak.game.ui.theme.LudoBlue
import com.ludopeak.game.ui.theme.LudoGreen
import com.ludopeak.game.ui.theme.LudoRed
import com.ludopeak.game.ui.theme.LudoYellow
import com.ludopeak.game.ui.theme.MutedSlate
import com.ludopeak.game.ui.theme.RoyalGold
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.RoyalNavyDark
import com.ludopeak.game.ui.theme.RoyalNavyElevated
import com.ludopeak.game.ui.theme.RoyalNavySurface
import com.ludopeak.game.ui.theme.SuccessEmerald
import com.ludopeak.game.ui.theme.VibrantViolet
import com.ludopeak.game.ui.theme.VibrantVioletDark
import com.ludopeak.game.ui.theme.VibrantVioletLight
import com.ludopeak.game.ui.theme.palette
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// ============================================================================
// A. PREMIUM ANIMATED SPLASH SCREEN
// ============================================================================

@Composable
fun SplashScreen(
    onPlayIntro: () -> Unit,
    onFinished: () -> Unit,
) {
    var started by remember { mutableStateOf(false) }
    var splashDice by remember { mutableIntStateOf(6) }

    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.7f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 210f),
        label = "splash_logo_scale",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "splash_alpha",
    )
    val loadingProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0.06f,
        animationSpec = tween(durationMillis = 2050, easing = FastOutSlowInEasing),
        label = "splash_progress",
    )

    val infinite = rememberInfiniteTransition(label = "splash_motion")
    val orbit by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "token_orbit",
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logo_glow",
    )

    LaunchedEffect(Unit) {
        started = true
        onPlayIntro()
        repeat(10) { idx ->
            splashDice = ((idx * 5) % 6) + 1
            delay(175L)
        }
        splashDice = 6
        delay(450L)
        onFinished()
    }

    RoyalBackdrop(useVelvetImage = true) {
        // Floating particles + gentle glowing rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.39f
            val particleColors = listOf(VibrantVioletLight, RoyalGoldBright, LudoRed, LudoGreen, LudoBlue, LudoYellow)
            for (i in 0 until 20) {
                val baseAngle = (i * 18.0 + orbit * (if (i % 2 == 0) 0.4 else -0.3)) * (Math.PI / 180.0)
                val rad = size.minDimension * (0.28f + (i % 5) * 0.065f)
                val px = cx + (cos(baseAngle) * rad).toFloat()
                val py = cy + (sin(baseAngle) * rad).toFloat()
                drawCircle(
                    color = particleColors[i % particleColors.size].copy(alpha = 0.32f),
                    radius = 3.5f + (i % 4) * 2.5f,
                    center = Offset(px, py),
                )
            }
            // Radial golden/violet halo behind logo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        VibrantViolet.copy(alpha = 0.38f),
                        RoyalGold.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.36f * glowPulse,
                ),
                radius = size.minDimension * 0.36f * glowPulse,
                center = Offset(cx, cy),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp)
                .alpha(contentAlpha),
        ) {
            // Center Emblem + 4 Orbiting Colored Ludo Tokens
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(230.dp)) {
                val tokenColors = listOf(LudoRed, LudoGreen, LudoYellow, LudoBlue)
                tokenColors.forEachIndexed { idx, tokenColor ->
                    val angle = Math.toRadians(orbit.toDouble() + idx * 90.0)
                    val dx = (cos(angle) * 98.0).roundToInt()
                    val dy = (sin(angle) * 98.0).roundToInt()
                    GlossyMiniToken(
                        color = tokenColor,
                        sizeDp = 28,
                        modifier = Modifier.offset { IntOffset(dx, dy) },
                    )
                }

                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.ludo_peak_icon_clean)
                } else null

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .scale(logoScale)
                        .size(152.dp)
                        .shadow(22.dp, RoundedCornerShape(34.dp))
                        .clip(RoundedCornerShape(34.dp))
                        .border(2.5.dp, RoyalGoldBright, RoundedCornerShape(34.dp))
                        .background(RoyalNavyDark),
                ) {
                    AsyncImage(
                        model = R.drawable.ludo_peak_icon_clean,
                        contentDescription = "Ludo Peak Logo",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "LUDO",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp, letterSpacing = 4.sp),
                color = RoyalGoldBright,
            )
            Text(
                text = "PEAK",
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp, letterSpacing = 8.sp),
                color = IvoryText,
            )
            Spacer(Modifier.height(8.dp))
            FourColorBar(modifier = Modifier.width(150.dp))
            Spacer(Modifier.height(18.dp))

            // Animated rolling die right on splash screen
            AnimatedDice(
                value = splashDice,
                ownerColor = com.ludopeak.game.game.PlayerColor.YELLOW,
                isRolling = loadingProgress < 0.88f,
                isReadyToRoll = false,
                enabled = false,
                onClick = {},
                size = 48.dp,
            )

            Spacer(Modifier.height(22.dp))
            Box(
                modifier = Modifier
                    .width(210.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(RoyalNavySurface),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(loadingProgress)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(listOf(VibrantViolet, RoyalGoldBright)),
                        ),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Loading the Kingdom...",
                style = MaterialTheme.typography.labelMedium,
                color = MutedSlate,
            )
        }
    }
}

// ============================================================================
// B. PREMIUM GAMING HOMEPAGE DASHBOARD
// ============================================================================

@Composable
fun HomeScreen(
    profile: GuestProfile,
    stats: PlayerStats,
    boardTheme: BoardTheme,
    savedGame: GameState?,
    canClaimDaily: Boolean,
    isOnline: Boolean = true,
    onEditProfile: () -> Unit,
    onOpenDailyReward: () -> Unit,
    onPlayClick: () -> Unit,
    onQuickPlayClick: () -> Unit,
    onComputerModeClick: () -> Unit,
    onLocalMultiplayerClick: () -> Unit,
    onFriendsClick: () -> Unit,
    onResumeGame: () -> Unit,
    onSelectBoardTheme: (BoardTheme) -> Unit,
    onOpenRules: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenMatchDetail: (MatchSummary) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val infinite = rememberInfiniteTransition(label = "home_fx")
    val floatY by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "token_float",
    )
    val diceTilt by infinite.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dice_tilt",
    )
    val coinGlow by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "coin_glow",
    )
    val animatedXp by animateFloatAsState(
        targetValue = stats.levelProgressFraction.coerceIn(0.04f, 1f),
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "xp_bar",
    )

    RoyalBackdrop(useVelvetImage = true) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(rememberScrollState())
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            // ── TOP HEADER: Logo + Guest Profile + Glowing Coins + Settings ──
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onEditProfile)
                        .testTag("profile_chip"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                    ) {
                        PlayerAvatarBadge(
                            avatarId = profile.avatarId,
                            size = 38.dp,
                            borderColor = com.ludopeak.game.ui.components.profileFramePreset(profile.accentFrameId).borderColor,
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.nickname,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "LUDO PEAK • Lv.${stats.level}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .shadow(
                            elevation = (4f + coinGlow * 6f).dp,
                            shape = RoundedCornerShape(50),
                            ambientColor = RoyalGoldBright,
                            spotColor = RoyalGoldBright,
                        ),
                ) {
                    CoinPill(
                        coins = profile.coins,
                        onClick = onOpenDailyReward,
                        modifier = Modifier
                            .border(
                                width = 1.5.dp,
                                color = RoyalGoldBright.copy(alpha = coinGlow),
                                shape = RoundedCornerShape(50),
                            )
                            .testTag("coins_pill"),
                    )
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .testTag("home_settings_button")
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (!isOnline) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF78350F).copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, RoyalGoldBright.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_offline_banner"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = "Offline mode active",
                            tint = RoyalGoldBright,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Offline Mode • Local play, saves & rewards work normally",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFEF3C7),
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // ── HERO BANNER: Animated mini board + floating tokens + die + CTA ──
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.Transparent,
                border = BorderStroke(1.8.dp, RoyalGoldBright.copy(alpha = 0.6f)),
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                if (isDark) listOf(Color(0xFF2D1B69), Color(0xFF1D1342), Color(0xFF12102C))
                                else listOf(Color(0xFF5B21B6), Color(0xFF7C3AED), Color(0xFF4C1D95)),
                            ),
                        )
                        .padding(18.dp),
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1.2f)) {
                                BadgeChip(
                                    text = "ROYAL BOARD GAME",
                                    containerColor = RoyalGold.copy(alpha = 0.25f),
                                    contentColor = RoyalGoldBright,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Your Next Move Awaits!",
                                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 29.sp),
                                    color = Color.White,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Roll the dice. Make your move. Become the champion.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.86f),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            // Animated mini Ludo board + floating tokens + subtle rolling die
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(114.dp),
                            ) {
                                MiniLudoBoardArt(modifier = Modifier.size(94.dp))
                                GlossyMiniToken(
                                    color = LudoRed,
                                    sizeDp = 18,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .offset(y = floatY.dp),
                                )
                                GlossyMiniToken(
                                    color = LudoGreen,
                                    sizeDp = 18,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .offset(y = (-floatY).dp),
                                )
                                GlossyMiniToken(
                                    color = LudoBlue,
                                    sizeDp = 18,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(y = (-floatY * 0.7f).dp),
                                )
                                MiniHeroDie(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 2.dp, y = (floatY * 0.6f).dp)
                                        .rotate(diceTilt),
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        RoyalGlossButton(
                            text = "PLAY NOW",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = onPlayClick,
                            height = 56.dp,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "home_play_button",
                        )
                    }
                }
            }

            // Saved Game Resume Banner (if active match exists)
            if (savedGame != null) {
                Spacer(Modifier.height(12.dp))
                InteractiveScaleCard(
                    borderColor = LudoGreen.copy(alpha = 0.7f),
                    backgroundColor = LudoGreen.copy(alpha = 0.16f),
                    onClick = onResumeGame,
                    modifier = Modifier.fillMaxWidth().testTag("resume_saved_game_card"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Restore,
                            contentDescription = "Resume saved match",
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Resume Saved Match", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${savedGame.mode.label} • Turn ${savedGame.turnNumber} • ${savedGame.currentPlayer.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BadgeChip("RESUME", LudoGreen, Color.White)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // ── GAME MODES (2×2 Grid of Vibrant Interactive Cards) ──
            SectionHeading(title = "Game Modes", icon = Icons.Rounded.PlayArrow)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeModeTile(
                    title = "Computer Battle",
                    subtitle = "Smart AI Bots",
                    icon = Icons.Rounded.SmartToy,
                    accent = LudoBlue,
                    onClick = onComputerModeClick,
                    modifier = Modifier.weight(1f),
                    testTag = "home_computer_mode_card",
                )
                HomeModeTile(
                    title = "Pass & Play",
                    subtitle = "2–4 Local Players",
                    icon = Icons.Rounded.People,
                    accent = LudoRed,
                    onClick = onLocalMultiplayerClick,
                    modifier = Modifier.weight(1f),
                    testTag = "home_local_mode_card",
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HomeModeTile(
                    title = "Quick Play",
                    subtitle = "Instant 1v1 Match",
                    icon = Icons.Rounded.Bolt,
                    accent = LudoGreen,
                    onClick = onQuickPlayClick,
                    modifier = Modifier.weight(1f),
                    testTag = "quick_play_button",
                )
                HomeModeTile(
                    title = "Play Online",
                    subtitle = "Stage 2 Soon",
                    icon = Icons.Rounded.Public,
                    accent = VibrantViolet,
                    badge = "SOON",
                    onClick = onFriendsClick,
                    modifier = Modifier.weight(1f),
                    testTag = "home_friends_mode_card",
                )
            }

            Spacer(Modifier.height(16.dp))

            // ── DAILY FREE REWARDS CARD ──
            InteractiveScaleCard(
                borderColor = if (canClaimDaily) RoyalGoldBright else MaterialTheme.colorScheme.outline,
                backgroundColor = if (canClaimDaily) RoyalGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                onClick = onOpenDailyReward,
                modifier = Modifier.fillMaxWidth().testTag("daily_reward_banner"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(15.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (canClaimDaily) RoyalGold else MaterialTheme.colorScheme.surface),
                    ) {
                        Icon(
                            Icons.Rounded.CardGiftcard,
                            contentDescription = "Daily Free Rewards",
                            tint = if (canClaimDaily) Color(0xFF281A00) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (canClaimDaily) "Daily Free Reward Ready!" else "Daily Rewards",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (canClaimDaily) "Claim +${profile.nextDailyRewardAmount()} virtual coins"
                            else "Streak: ${profile.dailyStreak} days • View 7-day ladder",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BadgeChip(
                        text = if (canClaimDaily) "CLAIM" else "VIEW",
                        containerColor = if (canClaimDaily) RoyalGoldBright else MaterialTheme.colorScheme.primary,
                        contentColor = if (canClaimDaily) Color(0xFF281A00) else Color.White,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // ── PLAYER LEVEL & ANIMATED XP BAR ──
            RoyalCard(
                borderColor = VibrantViolet.copy(alpha = 0.48f),
                onClick = onEditProfile,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BadgeChip("LEVEL ${stats.level}", VibrantViolet, Color.White)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${stats.levelXpProgress} / ${stats.xpPerLevel} XP",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${stats.totalXp} Total",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { animatedXp },
                        color = RoyalGoldBright,
                        trackColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "${stats.xpPerLevel - stats.levelXpProgress} XP to Level ${stats.level + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // ── STATISTICS SUMMARY ──
            SectionHeading(title = "Statistics Summary", icon = Icons.Rounded.EmojiEvents)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                HomeStatMini("Played", "${stats.gamesPlayed}", LudoBlue, Modifier.weight(1f), onOpenStats)
                HomeStatMini("Wins", "${stats.gamesWon}", LudoGreen, Modifier.weight(1f), onOpenStats)
                HomeStatMini("Win %", "${stats.winRatePercent}%", RoyalGold, Modifier.weight(1f), onOpenStats)
                HomeStatMini("Streak", "${stats.bestWinStreak}", LudoRed, Modifier.weight(1f), onOpenStats)
            }

            Spacer(Modifier.height(16.dp))

            // ── ACHIEVEMENT PREVIEWS ──
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                SectionHeading(title = "Achievements", icon = Icons.Rounded.WorkspacePremium, modifier = Modifier.weight(1f))
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(onClick = onOpenStats).padding(4.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                AchievementsCatalog.ALL.take(3).forEach { ach ->
                    val unlocked = ach.id in stats.unlockedAchievementIds
                    val prog = ach.progressProvider(stats, profile).coerceAtMost(ach.target)
                    RoyalCard(
                        borderColor = if (unlocked) RoyalGoldBright else MaterialTheme.colorScheme.outline,
                        onClick = onOpenStats,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(10.dp),
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.WorkspacePremium,
                                contentDescription = ach.title,
                                tint = if (unlocked) SuccessEmerald else CoinAmber,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = ach.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (unlocked) "Done!" else "$prog/${ach.target}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unlocked) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── FREE BOARD THEMES (LIVE, PERSISTED) ──
            SectionHeading(title = "Free Board Themes", icon = Icons.Rounded.Palette)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                BoardTheme.entries.forEach { theme ->
                    val selected = theme == boardTheme
                    val frameTop = Color(theme.frameColors.first())
                    val borderCol = Color(theme.borderColors.first())
                    RoyalCard(
                        borderColor = if (selected) RoyalGoldBright else MaterialTheme.colorScheme.outline,
                        onClick = { onSelectBoardTheme(theme) },
                        modifier = Modifier.weight(1f).testTag("board_theme_${theme.name.lowercase()}"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(frameTop)
                                    .border(2.dp, borderCol, RoundedCornerShape(10.dp)),
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected theme",
                                        tint = RoyalGoldBright,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = theme.label.split(" ").first(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── RECENT MATCH RESULTS ──
            SectionHeading(title = "Recent Matches", icon = Icons.Rounded.History)
            Spacer(Modifier.height(8.dp))
            if (stats.recentMatches.isEmpty()) {
                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No matches yet. Play your first game to record victories here!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                stats.recentMatches.take(2).forEach { m ->
                    val wPal = m.winnerColor.palette()
                    RoyalCard(
                        borderColor = wPal.primary.copy(alpha = 0.45f),
                        onClick = { onOpenMatchDetail(m) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp),
                        ) {
                            PlayerAvatarBadge(
                                avatarId = m.winnerAvatarId,
                                size = 34.dp,
                                borderWidth = 2.dp,
                                borderColor = wPal.primary,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${m.winnerName} won • ${m.mode.label}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${m.resultLabel} • ${m.totalTurns} turns • ${formatMatchDuration(m.durationSeconds)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "+${m.totalCoinsAwarded}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CoinAmber,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (m.totalXpAwarded > 0) {
                                    Text(
                                        text = "+${m.totalXpAwarded} XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VibrantViolet,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // ── HOW TO PLAY ──
            InteractiveScaleCard(
                borderColor = LudoGreen.copy(alpha = 0.45f),
                onClick = onOpenRules,
                modifier = Modifier.fillMaxWidth().testTag("home_rules_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(15.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(LudoGreen.copy(alpha = 0.22f)),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = "How to play",
                            tint = LudoGreen,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("How to Play", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("Learn rules, safe stars & capture bonuses", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.no_login_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
        }
    }
}

// ── Reusable homepage decorative & interactive pieces ──

@Composable
private fun InteractiveScaleCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.90f),
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "card_press_scale",
    )
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = backgroundColor,
        border = BorderStroke(1.2.dp, borderColor),
        tonalElevation = 4.dp,
        modifier = modifier
            .scale(scale)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
            ),
    ) {
        content()
    }
}

@Composable
private fun HomeModeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    testTag: String? = null,
) {
    InteractiveScaleCard(
        borderColor = accent.copy(alpha = 0.58f),
        backgroundColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
        onClick = onClick,
        modifier = modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent)))
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent),
                ) {
                    Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.weight(1f))
                if (badge != null) {
                    BadgeChip(badge, RoyalGoldBright, Color(0xFF281A00))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HomeStatMini(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    RoyalCard(
        borderColor = accent.copy(alpha = 0.35f),
        onClick = onClick,
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp),
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MiniLudoBoardArt(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFFFFDF5))
            .border(2.5.dp, RoyalGoldBright, RoundedCornerShape(16.dp))
            .padding(4.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = size.width
            val q = s * 0.38f
            val c = s * 0.24f
            // 4 quadrants
            drawRoundRect(LudoGreen, Offset.Zero, Size(q, q), CornerRadius(6f, 6f))
            drawRoundRect(LudoYellow, Offset(s - q, 0f), Size(q, q), CornerRadius(6f, 6f))
            drawRoundRect(LudoRed, Offset(0f, s - q), Size(q, q), CornerRadius(6f, 6f))
            drawRoundRect(LudoBlue, Offset(s - q, s - q), Size(q, q), CornerRadius(6f, 6f))

            // White inner home boxes
            val pad = q * 0.20f
            val inner = q - pad * 2
            listOf(Offset(pad, pad), Offset(s - q + pad, pad), Offset(pad, s - q + pad), Offset(s - q + pad, s - q + pad)).forEach {
                drawRoundRect(Color.White, it, Size(inner, inner), CornerRadius(4f, 4f))
            }

            // Center finish diamond
            val cx = s / 2f
            val cy = s / 2f
            val l = q
            val r = s - q
            drawPath(Path().apply { moveTo(l, l); lineTo(r, l); lineTo(cx, cy); close() }, LudoYellow)
            drawPath(Path().apply { moveTo(r, l); lineTo(r, r); lineTo(cx, cy); close() }, LudoBlue)
            drawPath(Path().apply { moveTo(l, r); lineTo(r, r); lineTo(cx, cy); close() }, LudoRed)
            drawPath(Path().apply { moveTo(l, l); lineTo(l, r); lineTo(cx, cy); close() }, LudoGreen)
            drawCircle(RoyalGoldBright, radius = c * 0.22f, center = Offset(cx, cy))
        }
    }
}

@Composable
private fun GlossyMiniToken(color: Color, sizeDp: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(Color.White)
            .padding(2.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), color)),
            ),
    )
}

@Composable
private fun MiniHeroDie(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(28.dp)
            .shadow(6.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .border(1.5.dp, RoyalGold, RoundedCornerShape(8.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
            val w = size.width
            val h = size.height
            val r = w * 0.14f
            listOf(
                Offset(w * 0.2f, h * 0.2f), Offset(w * 0.8f, h * 0.2f),
                Offset(w * 0.5f, h * 0.5f),
                Offset(w * 0.2f, h * 0.8f), Offset(w * 0.8f, h * 0.8f),
            ).forEach { drawCircle(LudoRed, radius = r, center = it) }
        }
    }
}
