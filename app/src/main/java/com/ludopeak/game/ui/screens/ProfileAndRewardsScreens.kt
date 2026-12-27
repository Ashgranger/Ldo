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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ludopeak.game.ads.AdFrequencyController
import com.ludopeak.game.ads.AdaptiveAdBanner
import com.ludopeak.game.data.AchievementsCatalog
import com.ludopeak.game.data.GuestProfile
import com.ludopeak.game.data.PlayerStats
import com.ludopeak.game.data.ThemeMode
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.ui.components.AVATAR_PRESETS
import com.ludopeak.game.ui.components.BadgeChip
import com.ludopeak.game.ui.components.CloudSyncCard
import com.ludopeak.game.ui.components.CoinPill
import com.ludopeak.game.ui.components.ConfirmActionDialog
import com.ludopeak.game.ui.components.PROFILE_FRAME_PRESETS
import com.ludopeak.game.ui.components.PlayerAvatarBadge
import com.ludopeak.game.ui.components.RoyalBackdrop
import com.ludopeak.game.ui.components.RoyalCard
import com.ludopeak.game.ui.components.RoyalGlossButton
import com.ludopeak.game.ui.components.RoyalTopBar
import com.ludopeak.game.ui.components.SectionHeading
import com.ludopeak.game.ui.components.profileFramePreset
import com.ludopeak.game.ui.theme.CoinAmber
import com.ludopeak.game.ui.theme.DangerCrimson
import com.ludopeak.game.ui.theme.RoyalGold
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.SuccessEmerald
import com.ludopeak.game.ui.theme.VibrantViolet
import com.ludopeak.game.ui.theme.VibrantVioletDark
import com.ludopeak.game.ui.theme.palette

@Composable
fun RewardsScreen(
    profile: GuestProfile,
    stats: PlayerStats,
    canClaimDaily: Boolean,
    lastClaimedCoins: Int?,
    isOnline: Boolean = true,
    isRewardedAdReady: Boolean = false,
    onWatchRewardedAd: () -> Unit = {},
    onClaimDaily: () -> Unit,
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
            RoyalTopBar(
                title = "Rewards",
                onBack = onBack,
                trailing = { CoinPill(coins = profile.coins) },
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                // Hero Balance Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, RoyalGoldBright.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(VibrantVioletDark, VibrantViolet, Color(0xFF4C1D95)),
                            ),
                        ),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(RoyalGold.copy(alpha = 0.25f))
                                .border(2.dp, RoyalGoldBright, CircleShape),
                        ) {
                            Icon(
                                Icons.Rounded.CardGiftcard,
                                contentDescription = "Rewards",
                                tint = RoyalGoldBright,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Daily Free Rewards",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Current Streak: ${profile.dailyStreak} day${if (profile.dailyStreak == 1) "" else "s"} • Virtual coins only",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            GuestProfile.DAILY_REWARDS.forEachIndexed { idx, amount ->
                                val dayNum = idx + 1
                                val streakDay = (profile.dailyStreak % 7).let {
                                    if (it == 0 && !canClaimDaily && profile.dailyStreak > 0) 7 else it
                                }
                                val claimed = (!canClaimDaily && dayNum <= streakDay) ||
                                    (canClaimDaily && dayNum <= (profile.dailyStreak % 7))
                                val isToday = canClaimDaily && dayNum == (profile.dailyStreak % 7) + 1
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            when {
                                                isToday -> RoyalGold.copy(alpha = 0.32f)
                                                claimed -> SuccessEmerald.copy(alpha = 0.28f)
                                                else -> Color.Black.copy(alpha = 0.25f)
                                            },
                                        )
                                        .border(
                                            width = if (isToday) 1.5.dp else 1.dp,
                                            color = if (isToday) RoyalGoldBright else Color.White.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .padding(vertical = 8.dp, horizontal = 2.dp),
                                ) {
                                    Text("D$dayNum", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    Spacer(Modifier.height(3.dp))
                                    Icon(
                                        imageVector = if (claimed) Icons.Rounded.CheckCircle else Icons.Rounded.MonetizationOn,
                                        contentDescription = null,
                                        tint = if (claimed) Color(0xFF86EFAC) else CoinAmber,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text("$amount", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        if (lastClaimedCoins != null) {
                            Text(
                                text = "+$lastClaimedCoins virtual coins added!",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF86EFAC),
                                fontWeight = FontWeight.Bold,
                            )
                        } else if (canClaimDaily) {
                            RoyalGlossButton(
                                text = "Claim +${profile.nextDailyRewardAmount()} Coins",
                                icon = Icons.Rounded.MonetizationOn,
                                onClick = onClaimDaily,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "rewards_claim_button",
                            )
                        } else {
                            BadgeChip(
                                text = "CLAIMED TODAY • COME BACK TOMORROW",
                                containerColor = Color.Black.copy(alpha = 0.3f),
                                contentColor = RoyalGoldBright,
                            )
                        }
                    }
                }

                // Optional Rewarded Video Ad Card
                RoyalCard(
                    borderColor = if (isOnline && isRewardedAdReady) RoyalGoldBright.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(CoinAmber.copy(alpha = 0.18f))
                                    .border(1.5.dp, CoinAmber.copy(alpha = 0.6f), CircleShape),
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Rounded.PlayCircle else Icons.Rounded.WifiOff,
                                    contentDescription = if (isOnline) "Watch bonus ad" else "Offline",
                                    tint = if (isOnline) CoinAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Bonus Coins • Optional Ad",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = when {
                                        !isOnline -> "Connect to the internet to watch a short video ad."
                                        !isRewardedAdReady -> "Preparing a video ad. Check back in a moment."
                                        else -> "Watch a short video to earn +${AdFrequencyController.REWARDED_AD_COINS} virtual coins."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            BadgeChip(
                                text = "+${AdFrequencyController.REWARDED_AD_COINS}",
                                containerColor = if (isOnline && isRewardedAdReady) RoyalGoldBright else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = if (isOnline && isRewardedAdReady) Color(0xFF281A00) else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        RoyalGlossButton(
                            text = when {
                                !isOnline -> "Offline — Ad Unavailable"
                                !isRewardedAdReady -> "Loading Ad..."
                                else -> "Watch Ad for +${AdFrequencyController.REWARDED_AD_COINS} Coins"
                            },
                            icon = if (isOnline) Icons.Rounded.PlayCircle else Icons.Rounded.WifiOff,
                            enabled = isOnline && isRewardedAdReady,
                            onClick = onWatchRewardedAd,
                            height = 48.dp,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "rewards_watch_ad_button",
                        )
                    }
                }

                SectionHeading(
                    title = "Achievement Bonuses (${stats.unlockedAchievementIds.size}/${AchievementsCatalog.ALL.size})",
                    icon = Icons.Rounded.WorkspacePremium,
                )
                AchievementsCatalog.ALL.forEach { ach ->
                    val unlocked = ach.id in stats.unlockedAchievementIds
                    val prog = ach.progressProvider(stats, profile).coerceAtMost(ach.target)
                    RoyalCard(
                        borderColor = if (unlocked) SuccessEmerald.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.WorkspacePremium,
                                contentDescription = if (unlocked) "Unlocked" else "Locked",
                                tint = if (unlocked) SuccessEmerald else CoinAmber,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ach.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (unlocked) "Unlocked!" else "Progress: $prog / ${ach.target}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (unlocked) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            BadgeChip(
                                text = if (unlocked) "EARNED" else "+${ach.rewardCoins} • +${ach.rewardXp}XP",
                                containerColor = if (unlocked) SuccessEmerald else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = if (unlocked) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Virtual coins have zero real-world monetary value. No deposits, withdrawals, or betting exist in Ludo Peak.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                AdaptiveAdBanner(
                    isOnline = isOnline,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
fun ProfileScreen(
    profile: GuestProfile,
    stats: PlayerStats,
    themeMode: ThemeMode,
    isOnline: Boolean = true,
    cloudUserEmail: String? = null,
    isCloudSyncing: Boolean = false,
    cloudSyncMessage: String? = null,
    onCloudAuthChanged: () -> Unit = {},
    onCloudSyncNow: () -> Unit = {},
    onCloudAuthError: (String) -> Unit = {},
    onSaveProfile: (String, Int, String, Int, PlayerColor) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onOpenStats: () -> Unit,
    onOpenRewards: () -> Unit,
    onResetAllProgress: () -> Unit,
    onBack: () -> Unit,
) {
    var name by remember(profile.nickname) { mutableStateOf(profile.nickname) }
    var avatarId by remember(profile.avatarId) { mutableIntStateOf(profile.avatarId) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var frameId by remember(profile.accentFrameId) { mutableIntStateOf(profile.accentFrameId) }
    var favoriteColor by remember(profile.favoriteColor) { mutableStateOf(profile.favoriteColor) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val frame = profileFramePreset(frameId)
    val displayName = name.trim().ifBlank { GuestProfile.DEFAULT_NICKNAME }

    RoyalBackdrop(useVelvetImage = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
        ) {
            RoyalTopBar(
                title = "Guest Profile",
                onBack = onBack,
                trailing = { CoinPill(coins = profile.coins) },
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                // Hero Profile Banner tinted by chosen frame accent
                RoyalCard(
                    borderColor = frame.borderColor.copy(alpha = 0.72f),
                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(frame.bannerTint.copy(alpha = 0.85f), Color.Transparent),
                                    ),
                                )
                                .padding(top = 20.dp, bottom = 12.dp, start = 20.dp, end = 20.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                PlayerAvatarBadge(
                                    avatarId = avatarId,
                                    size = 86.dp,
                                    borderColor = frame.borderColor,
                                    borderWidth = 3.5.dp,
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = bio.ifBlank { GuestProfile.DEFAULT_BIO },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(8.dp))
                                BadgeChip(
                                    text = "LEVEL ${stats.level} • OFFLINE GUEST",
                                    containerColor = frame.bannerTint,
                                    contentColor = Color.White,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Local ID: ${profile.guestId}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("profile_guest_id"),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                        ) {
                            // 12 Selectable Avatars (4x3 grid)
                            Text(
                                text = "Choose Avatar (${AVATAR_PRESETS.size} options)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            AVATAR_PRESETS.chunked(4).forEach { rowPresets ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                ) {
                                    rowPresets.forEach { preset ->
                                        val selected = preset.id == avatarId
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (selected) frame.borderColor.copy(alpha = 0.16f)
                                                    else Color.Transparent,
                                                )
                                                .clickable { avatarId = preset.id }
                                                .padding(vertical = 6.dp)
                                                .testTag("avatar_option_${preset.id}"),
                                        ) {
                                            PlayerAvatarBadge(
                                                avatarId = preset.id,
                                                size = 44.dp,
                                                borderColor = if (selected) frame.borderColor else Color.Transparent,
                                                borderWidth = if (selected) 3.dp else 0.dp,
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) frame.borderColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            // Frame Accent Picker (6 swatches)
                            Text(
                                text = "Profile Frame Accent",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                PROFILE_FRAME_PRESETS.forEach { option ->
                                    val selected = option.id == frameId
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .clickable { frameId = option.id }
                                            .testTag("frame_option_${option.id}"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (selected) 36.dp else 28.dp)
                                                .clip(CircleShape)
                                                .background(option.borderColor)
                                                .border(
                                                    width = if (selected) 3.dp else 1.dp,
                                                    color = if (selected) Color.White else Color.Black.copy(alpha = 0.25f),
                                                    shape = CircleShape,
                                                ),
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            // Favorite Board Color Picker (Player 1 default)
                            Text(
                                text = "Favorite Board Color",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                PlayerColor.entries.forEach { color ->
                                    val pal = color.palette()
                                    val selected = color == favoriteColor
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) pal.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) pal.primary else MaterialTheme.colorScheme.outline,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { favoriteColor = color }
                                            .testTag("fav_color_${color.name.lowercase()}"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(pal.primary)
                                                    .border(1.dp, Color.White, CircleShape),
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = color.displayName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            OutlinedTextField(
                                value = name,
                                onValueChange = { if (it.length <= 18) name = it },
                                label = { Text("Nickname (blank = Guest Player)") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = frame.borderColor,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("profile_nickname_input"),
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { if (it.length <= 48) bio = it },
                                label = { Text("Short Motto / Bio") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = frame.borderColor,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("profile_bio_input"),
                            )
                            Spacer(Modifier.height(16.dp))
                            RoyalGlossButton(
                                text = "Save Profile",
                                onClick = { onSaveProfile(name, avatarId, bio, frameId, favoriteColor) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "profile_save_button",
                            )
                        }
                    }
                }

                // Theme Switcher
                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Appearance Theme", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = mode == themeMode
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (selected) RoyalGoldBright else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectTheme(mode) }
                                        .testTag("theme_${mode.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    RoyalGlossButton(
                        text = "Rewards",
                        icon = Icons.Rounded.CardGiftcard,
                        onClick = onOpenRewards,
                        gradientColors = listOf(RoyalGoldBright, RoyalGold),
                        contentColor = Color(0xFF281A00),
                        modifier = Modifier.weight(1f),
                    )
                    RoyalGlossButton(
                        text = "Statistics",
                        icon = Icons.Rounded.BarChart,
                        onClick = onOpenStats,
                        gradientColors = listOf(VibrantViolet, VibrantVioletDark),
                        contentColor = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                }

                CloudSyncCard(
                    signedInEmail = cloudUserEmail,
                    isOnline = isOnline,
                    isSyncing = isCloudSyncing,
                    syncStatusMessage = cloudSyncMessage,
                    onAuthChanged = onCloudAuthChanged,
                    onSyncNow = onCloudSyncNow,
                    onAuthError = onCloudAuthError,
                )

                // Offline notice card
                RoyalCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = SuccessEmerald)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Play Offline Anytime",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Your guest progress stays saved on this device automatically. Signing in with Google is strictly optional for Firebase cloud backup.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Reset All Progress with confirmation
                RoyalCard(
                    borderColor = DangerCrimson.copy(alpha = 0.55f),
                    onClick = { showResetConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_all_progress_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = "Reset all progress", tint = DangerCrimson)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reset All Progress",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Restores default Guest Player, 500 coins, and clears XP, stats, achievements & saved game",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showResetConfirm) {
        ConfirmActionDialog(
            title = "Reset All Progress?",
            message = "This will permanently reset your nickname to Guest Player, restore 500 starting coins, clear XP, daily streak, statistics, achievements, and any saved match on this device.",
            confirmText = "Reset All",
            onConfirm = {
                showResetConfirm = false
                onResetAllProgress()
            },
            onDismiss = { showResetConfirm = false },
            isDestructive = true,
        )
    }
}
