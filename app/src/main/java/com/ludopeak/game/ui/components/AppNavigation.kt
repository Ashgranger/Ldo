package com.ludopeak.game.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ludopeak.game.i18n.tr
import com.ludopeak.game.ui.LudoScreen
import com.ludopeak.game.ui.theme.LocalIsDarkTheme
import com.ludopeak.game.ui.theme.RoyalGoldBright
import com.ludopeak.game.ui.theme.RoyalNavyDark
import com.ludopeak.game.ui.theme.VibrantViolet

data class NavTabItem(
    val screen: LudoScreen,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

val PRIMARY_NAV_TABS: List<NavTabItem> = listOf(
    NavTabItem(LudoScreen.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTabItem(LudoScreen.MODE_SELECT, "Play", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle, "nav_play"),
    NavTabItem(LudoScreen.REWARDS, "Rewards", Icons.Rounded.CardGiftcard, Icons.Outlined.CardGiftcard, "nav_rewards"),
    NavTabItem(LudoScreen.STATS, "Stats", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_stats"),
    NavTabItem(LudoScreen.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
)

val SCREENS_WITH_NAV: Set<LudoScreen> = setOf(
    LudoScreen.HOME,
    LudoScreen.MODE_SELECT,
    LudoScreen.REWARDS,
    LudoScreen.STATS,
    LudoScreen.PROFILE,
)

/**
 * Adaptive 5-tab navigation shell:
 * - Bottom [NavigationBar] on compact phones (respecting gesture bar insets)
 * - Side [NavigationRail] on tablets / expanded landscape windows
 */
@Composable
fun LudoAdaptiveNavShell(
    currentScreen: LudoScreen,
    showNavigation: Boolean,
    canClaimDaily: Boolean,
    onSelectTab: (LudoScreen) -> Unit,
    content: @Composable () -> Unit,
) {
    if (!showNavigation) {
        Box(modifier = Modifier.fillMaxSize()) { content() }
        return
    }

    val s = tr()
    val isDark = LocalIsDarkTheme.current
    val navBg = if (isDark) RoyalNavyDark.copy(alpha = 0.96f) else MaterialTheme.colorScheme.surface
    val indicatorColor = VibrantViolet.copy(alpha = if (isDark) 0.34f else 0.16f)
    val selectedTint = if (isDark) RoyalGoldBright else MaterialTheme.colorScheme.primary
    val unselectedTint = MaterialTheme.colorScheme.onSurfaceVariant

    fun localizedLabel(screen: LudoScreen): String = when (screen) {
        LudoScreen.HOME -> s.navHome
        LudoScreen.MODE_SELECT -> s.navPlay
        LudoScreen.REWARDS -> s.navRewards
        LudoScreen.STATS -> s.navStats
        LudoScreen.PROFILE -> s.navProfile
        else -> ""
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = navBg,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    PRIMARY_NAV_TABS.forEach { tab ->
                        val selected = currentScreen == tab.screen
                        val label = localizedLabel(tab.screen).ifBlank { tab.label }
                        NavigationRailItem(
                            selected = selected,
                            onClick = { onSelectTab(tab.screen) },
                            icon = {
                                NavTabIconWithDot(
                                    icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    label = label,
                                    showRewardDot = tab.screen == LudoScreen.REWARDS && canClaimDaily && !selected,
                                )
                            },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = selectedTint,
                                selectedTextColor = selectedTint,
                                indicatorColor = indicatorColor,
                                unselectedIconColor = unselectedTint,
                                unselectedTextColor = unselectedTint,
                            ),
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    content()
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    content()
                }
                NavigationBar(
                    containerColor = navBg,
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars),
                ) {
                    PRIMARY_NAV_TABS.forEach { tab ->
                        val selected = currentScreen == tab.screen
                        val label = localizedLabel(tab.screen).ifBlank { tab.label }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab.screen) },
                            icon = {
                                NavTabIconWithDot(
                                    icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    label = label,
                                    showRewardDot = tab.screen == LudoScreen.REWARDS && canClaimDaily && !selected,
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = selectedTint,
                                selectedTextColor = selectedTint,
                                indicatorColor = indicatorColor,
                                unselectedIconColor = unselectedTint,
                                unselectedTextColor = unselectedTint,
                            ),
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavTabIconWithDot(
    icon: ImageVector,
    label: String,
    showRewardDot: Boolean,
) {
    Box {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(24.dp),
        )
        if (showRewardDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(RoyalGoldBright)
                    .semantics { contentDescription = "Reward ready" },
            )
        }
    }
}
