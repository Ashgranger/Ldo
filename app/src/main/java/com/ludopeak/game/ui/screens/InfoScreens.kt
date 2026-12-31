package com.ludopeak.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ludopeak.game.data.AchievementsCatalog
import com.ludopeak.game.data.AnimationSpeed
import com.ludopeak.game.data.AppLanguage
import com.ludopeak.game.data.BoardTheme
import com.ludopeak.game.data.DiceStyle
import com.ludopeak.game.data.GameSettings
import com.ludopeak.game.data.GuestProfile
import com.ludopeak.game.data.PlayerStats
import com.ludopeak.game.data.ThemeMode
import com.ludopeak.game.data.TokenStyle
import com.ludopeak.game.i18n.animationSpeedLabel
import com.ludopeak.game.i18n.difficultyLabel
import com.ludopeak.game.i18n.themeModeLabel
import com.ludopeak.game.i18n.tr
import com.ludopeak.game.game.AiDifficulty
import com.ludopeak.game.game.GameMode
import com.ludopeak.game.game.MatchSummary
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.formatMatchDuration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import com.ludopeak.game.ui.components.AVATAR_PRESETS
import com.ludopeak.game.ui.components.AnimatedDice
import com.ludopeak.game.ui.components.BadgeChip
import com.ludopeak.game.ui.components.ConfirmActionDialog
import com.ludopeak.game.ui.components.PlayerAvatarBadge
import com.ludopeak.game.ui.components.RoyalBackdrop
import com.ludopeak.game.ui.components.RoyalCard
import com.ludopeak.game.ui.components.RoyalGlossButton
import com.ludopeak.game.ui.components.RoyalTopBar
import com.ludopeak.game.ui.components.SectionHeading
import com.ludopeak.game.ui.components.profileFramePreset
import com.ludopeak.game.ui.theme.CoinAmber
import com.ludopeak.game.ui.theme.DangerCrimson
import com.ludopeak.game.ui.theme.IvoryText
import com.ludopeak.game.ui.theme.LocalIsDarkTheme
import com.ludopeak.game.ui.theme.LudoBlue
import com.ludopeak.game.ui.theme.LudoGreen
import com.ludopeak.game.ui.theme.LudoRed
import com.ludopeak.game.ui.theme.LudoYellow
import com.ludopeak.game.ui.theme.MutedSlate
import com.ludopeak.game.ui.theme.RoyalGold
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.RoyalNavyElevated
import com.ludopeak.game.ui.theme.RoyalNavySurface
import com.ludopeak.game.ui.theme.SuccessEmerald
import com.ludopeak.game.ui.theme.palette

// ============================================================================
// GAME RULES SCREEN
// ============================================================================

private data class RuleCardData(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accent: Color,
)

@Composable
fun RulesScreen(onBack: () -> Unit) {
    val s = tr()
    val rules = remember(s) {
        listOf(
            RuleCardData(
                title = s.ruleObjective,
                description = "Be the first player to move all 4 of your tokens from your home yard around the 52-cell track and into the center Royal Finish triangle.",
                icon = Icons.Rounded.Flag,
                accent = RoyalGoldBright,
            ),
            RuleCardData(
                title = s.ruleLeavingHome,
                description = "You must roll a 6 to release a token from your home yard onto your colored starting square. Rolling a 6 also awards an extra turn!",
                icon = Icons.Rounded.Casino,
                accent = LudoRed,
            ),
            RuleCardData(
                title = s.ruleThreeSixes,
                description = "Fortune favors restraint: rolling three consecutive 6s in one turn forfeits your turn and passes play to the next player.",
                icon = Icons.Rounded.Bolt,
                accent = LudoYellow,
            ),
            RuleCardData(
                title = s.ruleCapturing,
                description = "Land directly on an opponent's token on any non-safe square to send it back to their home yard. Every capture grants you a bonus extra turn!",
                icon = Icons.Rounded.GpsFixed,
                accent = DangerCrimson,
            ),
            RuleCardData(
                title = s.ruleSafeSquares,
                description = "The 4 colored starting squares and 4 golden star squares are Safe Zones. Tokens resting on them—or inside their own home lane—cannot be captured.",
                icon = Icons.Rounded.Shield,
                accent = LudoGreen,
            ),
            RuleCardData(
                title = s.ruleExactFinish,
                description = "To enter the center finish triangle, you must roll the exact remaining number of spaces. Reaching home grants an extra turn if you still have tokens left.",
                icon = Icons.Rounded.Star,
                accent = LudoBlue,
            ),
            RuleCardData(
                title = s.ruleFairPlay,
                description = "Only legal moves glow and can be tapped. If no token can legally move for your rolled number, your turn automatically skips to the next player.",
                icon = Icons.Rounded.CheckCircle,
                accent = SuccessEmerald,
            ),
        )
    }

    RoyalBackdrop(useVelvetImage = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
        ) {
            RoyalTopBar(title = s.gameRules, onBack = onBack)

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                rules.forEach { r ->
                    RoyalCard(
                        borderColor = r.accent.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(r.accent.copy(alpha = 0.22f)),
                            ) {
                                Icon(r.icon, contentDescription = null, tint = r.accent, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(4.dp))
                                Text(r.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                RoyalGlossButton(
                    text = s.backToGame,
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

// ============================================================================
// SETTINGS SCREEN
// ============================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
    profile: GuestProfile,
    stats: PlayerStats,
    settings: GameSettings,
    isOnline: Boolean,
    onBack: () -> Unit,
    onReturnHome: () -> Unit,
    onEditProfile: () -> Unit,
    onUpdateAvatar: (Int) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSelectBoardTheme: (BoardTheme) -> Unit,
    onSelectDiceStyle: (DiceStyle) -> Unit,
    onSelectTokenStyle: (TokenStyle) -> Unit,
    onSelectDefaultMode: (GameMode) -> Unit,
    onSelectDefaultDifficulty: (AiDifficulty) -> Unit,
    onMasterVolumeChange: (Float) -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onToggleVibration: () -> Unit,
    onToggleDiceAnimation: () -> Unit,
    onToggleTokenAnimation: () -> Unit,
    onSetSpeed: (AnimationSpeed) -> Unit,
    onToggleHighlight: () -> Unit,
    onToggleConfirmRestart: () -> Unit,
    onResetStats: () -> Unit,
    onResetAllProgress: () -> Unit,
) {
    val s = tr()
    var showResetConfirm by remember { mutableStateOf(false) }
    var showResetAllConfirm by remember { mutableStateOf(false) }
    val frame = profileFramePreset(profile.accentFrameId)
    val coroutineScope = rememberCoroutineScope()

    val languageSection = remember { BringIntoViewRequester() }
    val audioSection = remember { BringIntoViewRequester() }
    val gameplaySection = remember { BringIntoViewRequester() }
    val visualsSection = remember { BringIntoViewRequester() }
    val dataSection = remember { BringIntoViewRequester() }

    val effectiveMusicPct = ((if (settings.musicEnabled) settings.masterVolume * settings.musicVolume else 0f) * 100).toInt()
    val effectiveSfxPct = ((if (settings.soundEnabled) settings.masterVolume * settings.sfxVolume else 0f) * 100).toInt()

    RoyalBackdrop(useVelvetImage = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
        ) {
            RoyalTopBar(title = s.settings, onBack = onBack)

            // Quick Section Jump Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 4.dp),
            ) {
                SectionJumpChip(
                    label = s.language,
                    icon = Icons.Rounded.Language,
                    onClick = { coroutineScope.launch { languageSection.bringIntoView() } },
                    testTag = "settings_jump_language",
                )
                SectionJumpChip(
                    label = s.chipAudio,
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    onClick = { coroutineScope.launch { audioSection.bringIntoView() } },
                    testTag = "settings_jump_audio",
                )
                SectionJumpChip(
                    label = s.chipGameplay,
                    icon = Icons.Rounded.SportsEsports,
                    onClick = { coroutineScope.launch { gameplaySection.bringIntoView() } },
                    testTag = "settings_jump_gameplay",
                )
                SectionJumpChip(
                    label = s.chipVisuals,
                    icon = Icons.Rounded.Palette,
                    onClick = { coroutineScope.launch { visualsSection.bringIntoView() } },
                    testTag = "settings_jump_visuals",
                )
                SectionJumpChip(
                    label = s.chipData,
                    icon = Icons.Rounded.Shield,
                    onClick = { coroutineScope.launch { dataSection.bringIntoView() } },
                    testTag = "settings_jump_data",
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                // Live Connectivity Status Banner
                RoyalCard(
                    borderColor = if (isOnline) SuccessEmerald.copy(alpha = 0.55f) else CoinAmber.copy(alpha = 0.65f),
                    backgroundColor = if (isOnline) SuccessEmerald.copy(alpha = 0.12f) else CoinAmber.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_connection_banner"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Icon(
                            imageVector = if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            contentDescription = if (isOnline) "Online" else "Offline",
                            tint = if (isOnline) SuccessEmerald else CoinAmber,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isOnline) "Online — Local Saves Active" else "Offline — Local Mode Ready",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (isOnline) {
                                    "All progress stays safely stored on this device. No cloud login required."
                                } else {
                                    "Playing offline works 100% seamlessly. Games, stats, and rewards save locally."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Guest Profile & Quick Avatar Picker Card
                RoyalCard(
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onEditProfile)
                                .padding(4.dp)
                                .testTag("settings_edit_profile_row"),
                        ) {
                            PlayerAvatarBadge(
                                avatarId = profile.avatarId,
                                size = 56.dp,
                                borderColor = frame.borderColor,
                                borderWidth = 2.5.dp,
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = profile.nickname,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    BadgeChip(
                                        text = "Lv ${stats.level}",
                                        containerColor = RoyalGold,
                                        contentColor = Color(0xFF281A00),
                                    )
                                }
                                Text(
                                    text = "ID: ${profile.guestId} • Offline Guest",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${stats.gamesWon}W / ${stats.gamesLost}L (${stats.winRatePercent}%) • %,d Coins".format(profile.coins),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (LocalIsDarkTheme.current) RoyalGoldBright else Color(0xFFB45309),
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit profile",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = RoyalGoldBright, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = s.quickAvatar,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            AVATAR_PRESETS.forEach { preset ->
                                val selected = profile.avatarId == preset.id
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) RoyalGoldBright else RoyalGold.copy(alpha = 0.25f),
                                            shape = CircleShape,
                                        )
                                        .background(if (selected) RoyalGold.copy(alpha = 0.16f) else Color.Transparent)
                                        .clickable { onUpdateAvatar(preset.id) }
                                        .testTag("setting_avatar_${preset.id}"),
                                ) {
                                    PlayerAvatarBadge(
                                        avatarId = preset.id,
                                        size = 38.dp,
                                        borderWidth = 0.dp,
                                    )
                                }
                            }
                        }
                    }
                }

                // ============================================================
                // LANGUAGE SETTINGS
                // ============================================================
                Spacer(Modifier.height(2.dp))
                Box(modifier = Modifier.bringIntoViewRequester(languageSection)) {
                    SectionHeading(title = s.chooseLanguage, icon = Icons.Rounded.Language)
                }

                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = s.languageSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            BadgeChip(
                                text = settings.language.code.uppercase(),
                                containerColor = RoyalGold.copy(alpha = 0.24f),
                                contentColor = if (LocalIsDarkTheme.current) RoyalGoldBright else Color(0xFFB45309),
                            )
                        }
                        AppLanguage.entries.chunked(2).forEach { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                pair.forEach { lang ->
                                    val selected = settings.language == lang
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) RoyalGold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) RoyalGoldBright else RoyalGold.copy(alpha = 0.22f),
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectLanguage(lang) }
                                            .testTag("setting_language_${lang.code}"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = lang.nativeName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (selected) {
                                                        if (LocalIsDarkTheme.current) RoyalGoldBright else Color(0xFFB45309)
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = lang.englishName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = lang.englishName,
                                                    tint = if (LocalIsDarkTheme.current) RoyalGoldBright else Color(0xFFB45309),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ============================================================
                // AUDIO SETTINGS
                // ============================================================
                Spacer(Modifier.height(2.dp))
                Box(modifier = Modifier.bringIntoViewRequester(audioSection)) {
                    SectionHeading(title = s.audioSettings, icon = Icons.AutoMirrored.Rounded.VolumeUp)
                }

                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (settings.masterVolume <= 0.01f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = if (settings.masterVolume <= 0.01f) DangerCrimson else RoyalGoldBright,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = s.masterVolume,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${(settings.masterVolume * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (settings.masterVolume <= 0.01f) DangerCrimson else if (LocalIsDarkTheme.current) RoyalGoldBright else Color(0xFFB45309),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Slider(
                            value = settings.masterVolume,
                            onValueChange = onMasterVolumeChange,
                            colors = SliderDefaults.colors(
                                thumbColor = RoyalGoldBright,
                                activeTrackColor = RoyalGold,
                            ),
                            modifier = Modifier.testTag("setting_master_volume_slider"),
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = s.musicVolume,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${(settings.musicVolume * 100).toInt()}% (Out: $effectiveMusicPct%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Slider(
                            value = settings.musicVolume,
                            onValueChange = onMusicVolumeChange,
                            enabled = settings.musicEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = RoyalGoldBright,
                                activeTrackColor = RoyalGold,
                            ),
                            modifier = Modifier.testTag("setting_music_volume_slider"),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = s.effectsVolume,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${(settings.sfxVolume * 100).toInt()}% (Out: $effectiveSfxPct%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Slider(
                            value = settings.sfxVolume,
                            onValueChange = onSfxVolumeChange,
                            enabled = settings.soundEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = RoyalGoldBright,
                                activeTrackColor = RoyalGold,
                            ),
                            modifier = Modifier.testTag("setting_sfx_volume_slider"),
                        )
                    }
                }

                SettingToggleRow(
                    icon = Icons.Rounded.MusicNote,
                    title = s.backgroundMusic,
                    subtitle = "Gentle royal board-game melody during matches",
                    checked = settings.musicEnabled,
                    onToggle = onToggleMusic,
                    testTag = "setting_music_toggle",
                )
                SettingToggleRow(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    title = s.soundEffects,
                    subtitle = "Dice rolls, token hops, captures, and victory fanfare",
                    checked = settings.soundEnabled,
                    onToggle = onToggleSound,
                    testTag = "setting_sound_toggle",
                )
                SettingToggleRow(
                    icon = Icons.Rounded.Vibration,
                    title = s.hapticVibration,
                    subtitle = "Gentle tactile pulse on rolls and captures",
                    checked = settings.vibrationEnabled,
                    onToggle = onToggleVibration,
                    testTag = "setting_vibration_toggle",
                )

                // ============================================================
                // GAMEPLAY SETTINGS
                // ============================================================
                Spacer(Modifier.height(2.dp))
                Box(modifier = Modifier.bringIntoViewRequester(gameplaySection)) {
                    SectionHeading(title = s.gameplaySettings, icon = Icons.Rounded.SportsEsports)
                }

                // Default Game Mode
                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(s.defaultGameMode, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "Pre-selected when opening the Match Lobby",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            val modeLabels = listOf(
                                GameMode.COMPUTER to "Computer",
                                GameMode.LOCAL to "Local",
                                GameMode.QUICK_PLAY to "Quick Play",
                            )
                            modeLabels.forEach { (mode, shortLabel) ->
                                val selected = settings.defaultGameMode == mode
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) RoyalGold else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (selected) RoyalGoldBright else RoyalGold.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectDefaultMode(mode) }
                                        .testTag("setting_default_mode_${mode.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = shortLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color(0xFF281A00) else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Default AI Difficulty
                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = RoyalGoldBright, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s.defaultAiDifficulty, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Text(
                            "Used for Quick Play and as the default lobby difficulty",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            AiDifficulty.entries.forEach { diff ->
                                val selected = settings.defaultAiDifficulty == diff
                                val accent = when (diff) {
                                    AiDifficulty.EASY -> LudoGreen
                                    AiDifficulty.MEDIUM -> LudoYellow
                                    AiDifficulty.HARD -> LudoRed
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) accent else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (selected) Color.White.copy(alpha = 0.7f) else accent.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectDefaultDifficulty(diff) }
                                        .testTag("setting_default_ai_${diff.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = difficultyLabel(diff, s),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color(0xFF1A1200) else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingToggleRow(
                    icon = Icons.Rounded.Casino,
                    title = s.diceAnimations,
                    subtitle = "Tumbling roll spin and pulsing ready halo",
                    checked = settings.diceAnimationEnabled,
                    onToggle = onToggleDiceAnimation,
                    testTag = "setting_dice_anim_toggle",
                )
                SettingToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = s.tokenAnimations,
                    subtitle = "Step-by-step hops, lifts, and capture flights",
                    checked = settings.tokenAnimationEnabled,
                    onToggle = onToggleTokenAnimation,
                    testTag = "setting_token_anim_toggle",
                )

                // Animation Speed segmented card
                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = RoyalGoldBright)
                            Spacer(Modifier.width(10.dp))
                            Text(s.animationSpeed, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AnimationSpeed.entries.forEach { speed ->
                                val selected = settings.animationSpeed == speed
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) RoyalGold else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSetSpeed(speed) }
                                        .testTag("setting_speed_${speed.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = animationSpeedLabel(speed, s),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color(0xFF281A00) else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingToggleRow(
                    icon = Icons.Rounded.Highlight,
                    title = s.gameplayHints,
                    subtitle = "Highlight valid movable tokens on your turn",
                    checked = settings.highlightValidMoves,
                    onToggle = onToggleHighlight,
                    testTag = "setting_hints_toggle",
                )
                SettingToggleRow(
                    icon = Icons.Rounded.Refresh,
                    title = s.confirmBeforeRestart,
                    subtitle = "Ask before discarding an active match",
                    checked = settings.confirmRestart,
                    onToggle = onToggleConfirmRestart,
                    testTag = "setting_confirm_restart_toggle",
                )

                // ============================================================
                // VISUAL SETTINGS
                // ============================================================
                Spacer(Modifier.height(2.dp))
                Box(modifier = Modifier.bringIntoViewRequester(visualsSection)) {
                    SectionHeading(title = s.visualSettings, icon = Icons.Rounded.Palette)
                }

                // App Appearance Theme (Dark / Light / System)
                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(s.appearance, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = settings.themeMode == mode
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (selected) RoyalGoldBright else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectTheme(mode) }
                                        .testTag("setting_theme_${mode.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = themeModeLabel(mode, s),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Board Themes (all free & unlocked offline)
                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(s.boardTheme, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            BadgeChip(text = "Free Offline", containerColor = SuccessEmerald.copy(alpha = 0.25f), contentColor = if (LocalIsDarkTheme.current) Color(0xFF86EFAC) else Color(0xFF065F46))
                        }
                        BoardTheme.entries.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { theme ->
                                    val selected = settings.boardTheme == theme
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) RoyalGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) RoyalGoldBright else Color(theme.borderColors.first()).copy(alpha = 0.45f),
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectBoardTheme(theme) }
                                            .testTag("setting_board_theme_${theme.name.lowercase()}"),
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(28.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Brush.horizontalGradient(theme.frameColors.map { Color(it) }))
                                                    .border(2.dp, Color(theme.borderColors.first()), RoundedCornerShape(8.dp)),
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = theme.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) (if (LocalIsDarkTheme.current) RoyalGoldBright else Color(0xFFB45309)) else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = theme.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

                // Dice Styles with live mini previews
                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Style, contentDescription = null, tint = RoyalGoldBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s.diceStyle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        DiceStyle.entries.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { style ->
                                    val selected = settings.diceStyle == style
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) RoyalGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) RoyalGoldBright else RoyalGold.copy(alpha = 0.22f),
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectDiceStyle(style) }
                                            .testTag("setting_dice_style_${style.name.lowercase()}"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(10.dp),
                                        ) {
                                            AnimatedDice(
                                                value = 6,
                                                ownerColor = PlayerColor.RED,
                                                isRolling = false,
                                                isReadyToRoll = false,
                                                enabled = false,
                                                onClick = {},
                                                size = 38.dp,
                                                diceStyle = style,
                                                animationsEnabled = false,
                                                testTag = "preview_dice_${style.name.lowercase()}",
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = style.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) (if (LocalIsDarkTheme.current) RoyalGoldBright else Color(0xFFB45309)) else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Token Styles with live Canvas swatch previews
                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(s.tokenStyle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        TokenStyle.entries.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { style ->
                                    val selected = settings.tokenStyle == style
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) RoyalGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) RoyalGoldBright else RoyalGold.copy(alpha = 0.22f),
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectTokenStyle(style) }
                                            .testTag("setting_token_style_${style.name.lowercase()}"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(10.dp),
                                        ) {
                                            TokenStyleSwatch(tokenStyle = style, color = LudoRed)
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = style.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (selected) (if (LocalIsDarkTheme.current) RoyalGoldBright else Color(0xFFB45309)) else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = style.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

                // ============================================================
                // DATA, RESET & PRIVACY
                // ============================================================
                Spacer(Modifier.height(4.dp))
                Box(modifier = Modifier.bringIntoViewRequester(dataSection)) {
                    SectionHeading(title = s.chipData, icon = Icons.Rounded.Shield)
                }

                RoyalCard(
                    borderColor = DangerCrimson.copy(alpha = 0.45f),
                    onClick = { showResetConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_reset_stats"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = DangerCrimson)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.resetStatsHistory, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Clears local wins, match history, XP bonuses, and achievements. Keeps nickname, coins & settings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                RoyalCard(
                    borderColor = DangerCrimson.copy(alpha = 0.6f),
                    onClick = { showResetAllConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_reset_all_progress"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = DangerCrimson)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.resetAllProgress, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Erases nickname, avatar, coins, XP, daily streak, statistics, achievements & any saved match.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = LudoBlue)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Ludo Peak — Privacy & Data (v1.1)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Play 100% offline with a local guest profile stored on this device — no login required. Virtual coins and themes are free and have zero monetary value.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                RoyalGlossButton(
                    text = s.returnToHome,
                    icon = Icons.Rounded.Home,
                    onClick = onReturnHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_return_home_button"),
                )
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showResetConfirm) {
        ConfirmActionDialog(
            title = s.resetStatsTitle,
            message = "This will permanently clear your recorded wins, losses, captures, sixes, match history, and unlocked achievements on this device. Your nickname, avatar, coins, and settings will remain.",
            confirmText = s.resetStatsTitle.trimEnd('?', '؟'),
            onConfirm = {
                showResetConfirm = false
                onResetStats()
            },
            onDismiss = { showResetConfirm = false },
            isDestructive = true,
        )
    }

    if (showResetAllConfirm) {
        ConfirmActionDialog(
            title = s.resetAllTitle,
            message = "This will permanently erase your Guest Player nickname, avatar choice, earned coins (restored to 500), XP, level, daily streak, statistics, achievements, and any saved match on this device.",
            confirmText = s.resetAllTitle.trimEnd('?', '؟'),
            onConfirm = {
                showResetAllConfirm = false
                onResetAllProgress()
            },
            onDismiss = { showResetAllConfirm = false },
            isDestructive = true,
        )
    }
}

@Composable
private fun SectionJumpChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.35f)),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp),
        ) {
            Icon(icon, contentDescription = null, tint = RoyalGoldBright, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

@Composable
private fun TokenStyleSwatch(
    tokenStyle: TokenStyle,
    color: Color,
) {
    Canvas(modifier = Modifier.size(34.dp)) {
        val r = size.minDimension * 0.44f
        val c = Offset(size.width / 2f, size.height / 2f)
        when (tokenStyle) {
            TokenStyle.ROYAL_JEWEL -> {
                drawCircle(color = Color.White, radius = r, center = c)
                drawCircle(color = color, radius = r * 0.8f, center = c)
                drawCircle(color = Color.White.copy(alpha = 0.65f), radius = r * 0.25f, center = c.copy(x = c.x - r * 0.24f, y = c.y - r * 0.24f))
            }
            TokenStyle.GOLDEN_CROWN -> {
                drawCircle(color = RoyalGoldBright, radius = r, center = c)
                drawCircle(color = color, radius = r * 0.78f, center = c)
                drawCircle(color = RoyalGoldBright, radius = r * 0.28f, center = c)
            }
            TokenStyle.NEON_RING -> {
                drawCircle(color = color, radius = r, center = c)
                drawCircle(color = Color(0xFF0B1020), radius = r * 0.68f, center = c)
                drawCircle(color = Color.White, radius = r * 0.28f, center = c)
            }
            TokenStyle.CLASSIC_MATTE -> {
                drawCircle(color = color, radius = r, center = c)
                drawCircle(color = Color(0xFF1F1F1F).copy(alpha = 0.45f), radius = r, center = c, style = Stroke(width = 2.dp.toPx()))
                drawCircle(color = Color.White.copy(alpha = 0.35f), radius = r * 0.35f, center = c)
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String? = null,
) {
    RoyalCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = if (checked) RoyalGoldBright else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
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
}

// ============================================================================
// STATISTICS & ACHIEVEMENTS SCREEN
// ============================================================================

@Composable
fun StatsScreen(
    profile: GuestProfile,
    stats: PlayerStats,
    isOnline: Boolean = true,
    onOpenMatchDetail: (MatchSummary) -> Unit,
    onBack: () -> Unit,
) {
    RoyalBackdrop(useVelvetImage = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
        ) {
            RoyalTopBar(title = "Stats & Achievements", onBack = onBack)

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                // Hero Profile Strip with Level & XP progress bar
                RoyalCard(borderColor = RoyalGold.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PlayerAvatarBadge(avatarId = profile.avatarId, size = 56.dp, borderWidth = 2.5.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.nickname, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "Level ${stats.level} • Win Rate: ${stats.winRatePercent}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (LocalIsDarkTheme.current) RoyalGoldBright else Color(0xFFB45309),
                                )
                                Text(
                                    text = "Favorite: ${stats.favoriteGameMode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = CoinAmber, modifier = Modifier.size(22.dp))
                                Text("%,d".format(profile.coins), style = MaterialTheme.typography.titleMedium, color = if (LocalIsDarkTheme.current) RoyalGoldBright else Color(0xFFB45309))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { stats.levelProgressFraction.coerceIn(0f, 1f) },
                            color = RoyalGoldBright,
                            trackColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "${stats.levelXpProgress} / ${stats.xpPerLevel} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "${stats.totalXp} Total XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // 3x3 Career Stat Grid
                SectionHeading(title = "Career Overview", icon = Icons.Rounded.EmojiEvents)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTile("Games", "${stats.gamesPlayed}", LudoBlue, Modifier.weight(1f))
                    StatTile("Wins", "${stats.gamesWon}", LudoGreen, Modifier.weight(1f))
                    StatTile("Losses", "${stats.gamesLost}", DangerCrimson, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTile("Win %", "${stats.winRatePercent}%", RoyalGoldBright, Modifier.weight(1f))
                    StatTile("Cur Streak", "${stats.currentWinStreak}", LudoYellow, Modifier.weight(1f))
                    StatTile("Best Streak", "${stats.bestWinStreak}", LudoRed, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTile("Captures", "${stats.tokensCaptured}", LudoRed, Modifier.weight(1f))
                    StatTile("Sixes", "${stats.sixesRolled}", LudoYellow, Modifier.weight(1f))
                    StatTile("Home", "${stats.tokensFinished}", SuccessEmerald, Modifier.weight(1f))
                }

                // Mode & AI Victories Breakdown
                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = RoyalGoldBright)
                            Spacer(Modifier.width(8.dp))
                            Text("Mode & AI Breakdown", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${stats.aiWinsEasy}", style = MaterialTheme.typography.headlineMedium, color = LudoGreen)
                                Text("Easy", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${stats.aiWinsMedium}", style = MaterialTheme.typography.headlineMedium, color = LudoYellow)
                                Text("Medium", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${stats.aiWinsHard}", style = MaterialTheme.typography.headlineMedium, color = LudoRed)
                                Text("Hard", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${stats.localGamesPlayed}", style = MaterialTheme.typography.headlineMedium, color = LudoBlue)
                                Text("Local", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (stats.flawlessWins > 0 || stats.multiAiWins > 0) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Flawless Wins: ${stats.flawlessWins} • Multi-AI Wins: ${stats.multiAiWins}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (LocalIsDarkTheme.current) RoyalGoldBright else Color(0xFFB45309),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                // Subtle Native Ad matching app theme (auto-hides when offline or unavailable)
                com.ludopeak.game.ads.NativeAdCard(
                    isOnline = isOnline,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Achievements Section
                SectionHeading(
                    title = "Achievements (${stats.unlockedAchievementIds.size}/${AchievementsCatalog.ALL.size})",
                    icon = Icons.Rounded.WorkspacePremium,
                )
                AchievementsCatalog.ALL.forEach { ach ->
                    val unlocked = ach.id in stats.unlockedAchievementIds
                    val progress = ach.progressProvider(stats, profile).coerceAtMost(ach.target)
                    val fraction = if (ach.target == 0) 1f else progress.toFloat() / ach.target
                    RoyalCard(
                        borderColor = if (unlocked) RoyalGoldBright.copy(alpha = 0.7f) else RoyalGold.copy(alpha = 0.18f),
                        backgroundColor = if (unlocked) RoyalGold.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (unlocked) RoyalGold else MaterialTheme.colorScheme.surface),
                            ) {
                                Icon(
                                    imageVector = if (unlocked) Icons.Rounded.WorkspacePremium else Icons.Rounded.Lock,
                                    contentDescription = if (unlocked) "Unlocked" else "Locked",
                                    tint = if (unlocked) Color(0xFF281A00) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = ach.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (unlocked) (if (LocalIsDarkTheme.current) RoyalGoldBright else Color(0xFFB45309)) else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    BadgeChip(
                                        text = "+${ach.rewardCoins} • +${ach.rewardXp}XP",
                                        containerColor = if (unlocked) SuccessEmerald else MaterialTheme.colorScheme.surface,
                                        contentColor = if (unlocked) Color.White else CoinAmber,
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    color = if (unlocked) SuccessEmerald else RoyalGold,
                                    trackColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (unlocked) "Completed!" else "$progress / ${ach.target}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (unlocked) (if (LocalIsDarkTheme.current) Color(0xFF86EFAC) else Color(0xFF047857)) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Recent Matches History (tappable to open MatchDetailsDialog)
                SectionHeading(
                    title = "Match History (${stats.recentMatches.size})",
                    icon = Icons.Rounded.History,
                )
                if (stats.recentMatches.isEmpty()) {
                    RoyalCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No matches played yet. Finish a game to see your history and rewards here!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                } else {
                    val dateFmt = remember { SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()) }
                    stats.recentMatches.forEach { m ->
                        val wPal = m.winnerColor.palette()
                        val outcomeColor = when {
                            m.isLocalMatch -> LudoBlue
                            m.humanWon -> SuccessEmerald
                            else -> DangerCrimson
                        }
                        RoyalCard(
                            borderColor = wPal.primary.copy(alpha = 0.45f),
                            onClick = { onOpenMatchDetail(m) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("match_history_item_${m.matchId}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp),
                            ) {
                                PlayerAvatarBadge(
                                    avatarId = m.winnerAvatarId,
                                    size = 38.dp,
                                    borderWidth = 2.dp,
                                    borderColor = wPal.primary,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        BadgeChip(
                                            text = m.resultLabel,
                                            containerColor = outcomeColor,
                                            contentColor = Color.White,
                                        )
                                        Text(
                                            text = dateFmt.format(Date(m.timestampMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "${m.winnerName} won • ${m.mode.label}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${m.players.size}p • ${m.totalTurns} turns • ${formatMatchDuration(m.durationSeconds)}",
                                        style = MaterialTheme.typography.bodySmall,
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
                                            color = Color(0xFFC4B5FD),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    RoyalCard(
        borderColor = accent.copy(alpha = 0.4f),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
