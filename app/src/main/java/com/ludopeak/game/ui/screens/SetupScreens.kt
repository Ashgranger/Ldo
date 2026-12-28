package com.ludopeak.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ludopeak.game.game.AiDifficulty
import com.ludopeak.game.game.GameMode
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.i18n.difficultyLabel
import com.ludopeak.game.i18n.tr
import com.ludopeak.game.ui.SetupDraft
import com.ludopeak.game.ui.components.BadgeChip
import com.ludopeak.game.ui.components.PlayerAvatarBadge
import com.ludopeak.game.ui.components.RoyalBackdrop
import com.ludopeak.game.ui.components.RoyalCard
import com.ludopeak.game.ui.components.RoyalGlossButton
import com.ludopeak.game.ui.components.RoyalTopBar
import com.ludopeak.game.ui.components.SectionHeading
import com.ludopeak.game.ui.theme.IvoryText
import com.ludopeak.game.ui.theme.LudoBlue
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
fun ModeSelectScreen(
    onBack: () -> Unit,
    onSelectComputer: () -> Unit,
    onSelectLocal: () -> Unit,
    onQuickPlay: () -> Unit,
    onSelectFriends: () -> Unit,
) {
    val s = tr()
    RoyalBackdrop(useVelvetImage = true) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
        ) {
            RoyalTopBar(title = s.chooseGameMode, onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ModeBannerCard(
                    title = s.computerMode,
                    subtitle = "Challenge 1 to 3 smart AI opponents across Easy, Medium, and Hard difficulty.",
                    tag = "OFFLINE • 1–3 BOTS",
                    icon = Icons.Rounded.SmartToy,
                    gradientColors = listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)),
                    onClick = onSelectComputer,
                    testTag = "mode_computer_button",
                )
                ModeBannerCard(
                    title = s.localMultiplayer,
                    subtitle = "Pass-and-play with 2, 3, or 4 friends and family right on this device.",
                    tag = "2–4 PLAYERS • SAME DEVICE",
                    icon = Icons.Rounded.People,
                    gradientColors = listOf(Color(0xFFEF4444), Color(0xFFB91C1C)),
                    onClick = onSelectLocal,
                    testTag = "mode_local_button",
                )
                ModeBannerCard(
                    title = s.quickPlay,
                    subtitle = "Jump straight into an instant 1v1 match using your default AI difficulty.",
                    tag = "INSTANT MATCH",
                    icon = Icons.Rounded.Bolt,
                    gradientColors = listOf(Color(0xFF22C55E), Color(0xFF15803D)),
                    onClick = onQuickPlay,
                    testTag = "mode_quick_button",
                )
                ModeBannerCard(
                    title = s.playWithFriends,
                    subtitle = "Online private rooms, invites, matchmaking, and global leaderboards.",
                    tag = s.comingSoon.uppercase(),
                    icon = Icons.Rounded.Group,
                    gradientColors = listOf(Color(0xFF475569), Color(0xFF334155)),
                    locked = true,
                    onClick = onSelectFriends,
                    testTag = "mode_friends_button",
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ModeBannerCard(
    title: String,
    subtitle: String,
    tag: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    locked: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = if (locked) 0.16f else 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(gradientColors))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(18.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.22f)),
            ) {
                Icon(
                    imageVector = if (locked) Icons.Rounded.Lock else icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                BadgeChip(
                    text = tag,
                    containerColor = Color.Black.copy(alpha = 0.26f),
                    contentColor = if (locked) RoyalGoldBright else Color.White,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.90f),
                )
            }
        }
    }
}

@Composable
fun PlayerSetupScreen(
    draft: SetupDraft,
    settings: com.ludopeak.game.data.GameSettings,
    onBack: () -> Unit,
    onModeChange: (GameMode) -> Unit,
    onPlayerCountChange: (Int) -> Unit,
    onDifficultyChange: (AiDifficulty) -> Unit,
    onPlayerNameChange: (Int, String) -> Unit,
    onPlayerAvatarChange: (Int, Int) -> Unit,
    onPlayerColorChange: (Int, PlayerColor) -> Unit,
    onTogglePlayerAi: (Int) -> Unit,
    onPlayerDifficultyChange: (Int, AiDifficulty) -> Unit,
    onSelectBoardTheme: (com.ludopeak.game.data.BoardTheme) -> Unit,
    onSetAnimationSpeed: (com.ludopeak.game.data.AnimationSpeed) -> Unit,
    onToggleHighlightValidMoves: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onStartMatch: () -> Unit,
) {
    val s = tr()
    val validation = androidx.compose.runtime.remember(draft) { draft.validate() }
    var editingAvatarPlayerIdx by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<Int?>(null)
    }

    val isPassAndPlay = draft.aiCount == 0
    val lobbySummaryLabel = when {
        isPassAndPlay -> "${draft.playerCount} ${s.playersSuffix} • ${s.passAndPlay}"
        draft.humanCount == 1 -> "${draft.playerCount} ${s.playersSuffix} • 1v${draft.aiCount} ${s.vsAiBadge}"
        else -> "${draft.playerCount} ${s.playersSuffix} • ${draft.humanCount} + ${draft.aiCount} AI"
    }

    RoyalBackdrop(useVelvetImage = true) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter),
        ) {
            RoyalTopBar(
                title = s.gameLobby,
                onBack = onBack,
                trailing = {
                    BadgeChip(
                        text = if (isPassAndPlay) s.passAndPlay.uppercase() else s.vsAiBadge,
                        containerColor = if (isPassAndPlay) LudoGreen else RoyalGold,
                        contentColor = if (isPassAndPlay) Color.White else Color(0xFF281A00),
                    )
                },
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
            ) {
                // ── Animated Board Preview Card ──
                RoyalCard(
                    borderColor = RoyalGold.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                    ) {
                        com.ludopeak.game.ui.components.LobbyBoardPreview(
                            players = draft.players,
                            boardTheme = settings.boardTheme,
                            modifier = Modifier
                                .fillMaxWidth(0.62f)
                                .widthIn(max = 220.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = lobbySummaryLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalGoldBright,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${settings.boardTheme.label} • ${settings.animationSpeed.label} speed • No login required",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // ── Game Mode Switcher (Human vs Computer / Local Pass-and-Play) ──
                SectionHeading(title = s.gameModeHeading)
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val modeOptions = listOf(
                        Triple(GameMode.COMPUTER, s.vsComputer, Icons.Rounded.SmartToy),
                        Triple(GameMode.LOCAL, s.passAndPlay, Icons.Rounded.People),
                    )
                    modeOptions.forEach { (mode, label, icon) ->
                        val selected = if (mode == GameMode.LOCAL) isPassAndPlay else !isPassAndPlay
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else RoyalNavyElevated,
                            border = BorderStroke(
                                width = 1.5.dp,
                                color = if (selected) RoyalGoldBright else RoyalGold.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onModeChange(mode) }
                                .testTag("lobby_mode_${mode.name.lowercase()}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else MutedSlate,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) Color.White else IvoryText,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // ── Number of Participants (2, 3, 4) ──
                Spacer(Modifier.height(16.dp))
                SectionHeading(title = s.numberOfPlayers)
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    listOf(2, 3, 4).forEach { count ->
                        val selected = draft.playerCount == count
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) RoyalGold else RoyalNavyElevated,
                            border = BorderStroke(
                                width = 1.5.dp,
                                color = if (selected) RoyalGoldBright else RoyalGold.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onPlayerCountChange(count) }
                                .testTag("player_count_$count"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$count ${s.playersSuffix}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) Color(0xFF281A00) else IvoryText,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // ── Global AI Difficulty Preset (when at least 1 AI seat exists) ──
                if (draft.aiCount > 0) {
                    Spacer(Modifier.height(16.dp))
                    SectionHeading(title = s.allAiDifficulty, icon = Icons.Rounded.SmartToy)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AiDifficulty.entries.forEach { diff ->
                            val selected = draft.aiDifficulty == diff
                            val accent = when (diff) {
                                AiDifficulty.EASY -> LudoGreen
                                AiDifficulty.MEDIUM -> LudoYellow
                                AiDifficulty.HARD -> LudoRed
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) accent.copy(alpha = 0.28f) else RoyalNavyElevated,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) accent else RoyalGold.copy(alpha = 0.2f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onDifficultyChange(diff) }
                                    .testTag("difficulty_${diff.name.lowercase()}"),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                ) {
                                    Text(
                                        text = difficultyLabel(diff, s),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) accent else IvoryText,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "+${diff.winCoins} ${s.coinsWord}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSlate,
                                    )
                                }
                            }
                        }
                    }
                }

                // Pass-and-Play Same-Device Notice
                if (draft.humanCount >= 2) {
                    Spacer(Modifier.height(12.dp))
                    RoyalCard(borderColor = LudoGreen.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Rounded.People, contentDescription = null, tint = LudoGreen)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Same-device Pass & Play active: ${draft.humanCount} humans take turns on this screen. Pass the device after each turn!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // ── Player Cards ──
                Spacer(Modifier.height(18.dp))
                SectionHeading(title = "Players, Avatars & Colors")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tap an avatar to customize, edit nicknames, or swap Red / Green / Yellow / Blue.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))

                val canTurnAnyHumanToAi = draft.humanCount > 1
                draft.players.forEachIndexed { idx, player ->
                    com.ludopeak.game.ui.components.LobbyPlayerCard(
                        index = idx,
                        player = player,
                        nameError = validation.playerNameErrors[idx],
                        canToggleToAi = canTurnAnyHumanToAi,
                        onAvatarClick = { editingAvatarPlayerIdx = idx },
                        onNameChange = { onPlayerNameChange(idx, it) },
                        onColorChange = { onPlayerColorChange(idx, it) },
                        onToggleAi = { onTogglePlayerAi(idx) },
                        onDifficultyChange = { onPlayerDifficultyChange(idx, it) },
                    )
                }

                // ── Board Theme Picker (live updates preview) ──
                Spacer(Modifier.height(10.dp))
                SectionHeading(title = "Board Theme")
                Spacer(Modifier.height(8.dp))
                com.ludopeak.game.ui.components.LobbyBoardThemePicker(
                    selectedTheme = settings.boardTheme,
                    onSelectTheme = onSelectBoardTheme,
                )

                // ── Match Settings ──
                Spacer(Modifier.height(16.dp))
                SectionHeading(title = "Match Settings")
                Spacer(Modifier.height(8.dp))
                com.ludopeak.game.ui.components.LobbyMatchSettingsCard(
                    settings = settings,
                    onSetSpeed = onSetAnimationSpeed,
                    onToggleHighlight = onToggleHighlightValidMoves,
                    onToggleSound = onToggleSound,
                    onToggleVibration = onToggleVibration,
                )

                Spacer(Modifier.height(16.dp))
            }

            // ── Sticky Validation Banner + START GAME Button ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xE60B1224), Color(0xFF0B1224)),
                        ),
                    )
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (validation.isValid) LudoGreen.copy(alpha = 0.2f) else LudoRed.copy(alpha = 0.22f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (validation.isValid) LudoGreen.copy(alpha = 0.6f) else LudoRed.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("lobby_validation_banner"),
                ) {
                    Text(
                        text = if (validation.isValid) {
                            "Ready • $lobbySummaryLabel"
                        } else {
                            validation.issues.firstOrNull() ?: "Check player configuration"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (validation.isValid) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
                RoyalGlossButton(
                    text = s.startGame,
                    icon = Icons.Rounded.PlayArrow,
                    enabled = validation.isValid,
                    onClick = onStartMatch,
                    height = 58.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "start_match_button",
                )
            }
        }
    }

    val avatarIdx = editingAvatarPlayerIdx
    if (avatarIdx != null && avatarIdx in draft.players.indices) {
        val target = draft.players[avatarIdx]
        com.ludopeak.game.ui.components.LobbyAvatarPickerDialog(
            playerName = target.name,
            currentAvatarId = target.avatarId,
            accentColor = target.color.palette().primary,
            onSelect = { onPlayerAvatarChange(avatarIdx, it) },
            onDismiss = { editingAvatarPlayerIdx = null },
        )
    }
}
