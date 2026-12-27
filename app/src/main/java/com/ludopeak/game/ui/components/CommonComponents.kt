package com.ludopeak.game.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ludopeak.game.R
import com.ludopeak.game.ui.theme.CoinAmber
import com.ludopeak.game.ui.theme.IvoryText
import com.ludopeak.game.ui.theme.LudoBlue
import com.ludopeak.game.ui.theme.LudoGreen
import com.ludopeak.game.ui.theme.LudoRed
import com.ludopeak.game.ui.theme.LudoYellow
import com.ludopeak.game.ui.theme.RoyalGold
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.RoyalGoldDark
import com.ludopeak.game.ui.theme.RoyalNavy
import com.ludopeak.game.ui.theme.RoyalNavyDark
import com.ludopeak.game.ui.theme.RoyalNavyElevated

data class AvatarPreset(
    val id: Int,
    val icon: ImageVector,
    val bgTop: Color,
    val bgBottom: Color,
    val label: String,
)

val AVATAR_PRESETS = listOf(
    AvatarPreset(0, Icons.Rounded.WorkspacePremium, RoyalGoldBright, RoyalGoldDark, "Crown"),
    AvatarPreset(1, Icons.Rounded.Shield, LudoBlue, Color(0xFF153EA3), "Knight"),
    AvatarPreset(2, Icons.Rounded.Pets, LudoRed, Color(0xFF9A1B19), "Lion"),
    AvatarPreset(3, Icons.Rounded.AutoAwesome, LudoGreen, Color(0xFF0B6830), "Mystic"),
    AvatarPreset(4, Icons.Rounded.Star, Color(0xFFA855F7), Color(0xFF6B21A8), "Star"),
    AvatarPreset(5, Icons.Rounded.MilitaryTech, LudoYellow, Color(0xFFB45309), "Champion"),
    AvatarPreset(6, Icons.Rounded.LocalFireDepartment, Color(0xFFFB923C), Color(0xFFC2410C), "Blaze"),
    AvatarPreset(7, Icons.Rounded.Bolt, Color(0xFF38BDF8), Color(0xFF0369A1), "Volt"),
    AvatarPreset(8, Icons.Rounded.Diamond, Color(0xFF2DD4BF), Color(0xFF0F766E), "Jewel"),
    AvatarPreset(9, Icons.Rounded.Explore, Color(0xFF818CF8), Color(0xFF3730A3), "Explorer"),
    AvatarPreset(10, Icons.Rounded.MusicNote, Color(0xFFF472B6), Color(0xFFBE185D), "Melody"),
    AvatarPreset(11, Icons.Rounded.EmojiEvents, Color(0xFFFBBF24), Color(0xFF92400E), "Monarch"),
)

data class ProfileFramePreset(
    val id: Int,
    val label: String,
    val borderColor: Color,
    val bannerTint: Color,
)

val PROFILE_FRAME_PRESETS = listOf(
    ProfileFramePreset(0, "Gold", RoyalGoldBright, Color(0xFF6B4F05)),
    ProfileFramePreset(1, "Violet", Color(0xFFA78BFA), Color(0xFF4C1D95)),
    ProfileFramePreset(2, "Ruby", Color(0xFFF87171), Color(0xFF7F1D1D)),
    ProfileFramePreset(3, "Jade", Color(0xFF34D399), Color(0xFF065F46)),
    ProfileFramePreset(4, "Sky", Color(0xFF60A5FA), Color(0xFF1E3A8A)),
    ProfileFramePreset(5, "Rose", Color(0xFFF472B6), Color(0xFF831843)),
)

fun profileFramePreset(frameId: Int): ProfileFramePreset =
    PROFILE_FRAME_PRESETS[frameId.coerceIn(0, PROFILE_FRAME_PRESETS.lastIndex)]

@Composable
fun RoyalBackdrop(
    useVelvetImage: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = com.ludopeak.game.ui.theme.LocalIsDarkTheme.current
    val bgTop = if (isDark) com.ludopeak.game.ui.theme.RoyalNavyDark else com.ludopeak.game.ui.theme.LightBg
    val bgMid = if (isDark) com.ludopeak.game.ui.theme.RoyalNavy else com.ludopeak.game.ui.theme.LightElevated
    val bgBot = if (isDark) Color(0xFF120B26) else com.ludopeak.game.ui.theme.LightBg

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(colors = listOf(bgTop, bgMid, bgBot)),
            ),
    ) {
        if (useVelvetImage && isDark) {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_board_backdrop)
            } else {
                null
            }
            AsyncImage(
                model = R.drawable.img_board_backdrop,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                alpha = 0.38f,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                com.ludopeak.game.ui.theme.VibrantViolet.copy(alpha = 0.16f),
                                RoyalNavy.copy(alpha = 0.42f),
                                RoyalNavyDark.copy(alpha = 0.86f),
                            ),
                        ),
                    ),
            )
        } else if (!isDark) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                com.ludopeak.game.ui.theme.VibrantVioletLight.copy(alpha = 0.14f),
                                RoyalGold.copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }
        content()
    }
}

@Composable
fun PlayerAvatarBadge(
    avatarId: Int,
    size: Dp = 40.dp,
    borderColor: Color = RoyalGold,
    borderWidth: Dp = 2.dp,
    modifier: Modifier = Modifier,
) {
    val preset = AVATAR_PRESETS[avatarId.coerceIn(0, AVATAR_PRESETS.lastIndex)]
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(preset.bgTop, preset.bgBottom)))
            .border(borderWidth, borderColor, CircleShape),
    ) {
        Icon(
            imageVector = preset.icon,
            contentDescription = preset.label,
            tint = Color.White,
            modifier = Modifier.size(size * 0.58f),
        )
    }
}

@Composable
fun CoinPill(
    coins: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)),
        modifier = modifier.then(clickableModifier),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = "Virtual coins",
                tint = CoinAmber,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "%,d".format(coins),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun RoyalGlossButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    gradientColors: List<Color> = listOf(RoyalGoldBright, RoyalGold, RoyalGoldDark),
    contentColor: Color = Color(0xFF281A00),
    height: Dp = 56.dp,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "btn_scale",
    )

    val actualColors = if (enabled) gradientColors else listOf(Color(0xFF475569), Color(0xFF334155))
    val actualContent = if (enabled) contentColor else Color(0xFFCBD5E1)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .scale(scale)
            .height(height)
            .shadow(elevation = if (enabled) 8.dp else 0.dp, shape = RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(actualColors))
            .border(1.5.dp, Color.White.copy(alpha = if (enabled) 0.45f else 0.1f), RoundedCornerShape(18.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
            )
            .padding(horizontal = 20.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = actualContent,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = actualContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun RoyalCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.90f),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = backgroundColor,
        border = BorderStroke(1.2.dp, borderColor),
        tonalElevation = 4.dp,
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        ),
    ) {
        content()
    }
}

@Composable
fun RoyalTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .testTag("back_button")
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun FourColorBar(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(50)),
    ) {
        Box(Modifier.weight(1f).fillMaxSize().background(LudoRed))
        Box(Modifier.weight(1f).fillMaxSize().background(LudoGreen))
        Box(Modifier.weight(1f).fillMaxSize().background(LudoYellow))
        Box(Modifier.weight(1f).fillMaxSize().background(LudoBlue))
    }
}

@Composable
fun BadgeChip(
    text: String,
    containerColor: Color,
    contentColor: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
fun SectionHeading(
    title: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
fun DecorativeDivider() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(2.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, RoyalGold.copy(alpha = 0.45f), Color.Transparent),
                    ),
                ),
        )
        Spacer(Modifier.height(2.dp))
    }
}
