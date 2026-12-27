package com.ludopeak.game

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.ludopeak.game.data.BoardTheme
import com.ludopeak.game.data.ThemeMode
import com.ludopeak.game.game.GameMode
import com.ludopeak.game.ui.LudoScreen
import com.ludopeak.game.ui.LudoViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NavigationAndViewModelTest {

    private fun newVm(): LudoViewModel =
        LudoViewModel(ApplicationProvider.getApplicationContext<Application>())

    @Test
    fun allHomepageRoutesAndInteractions_workEndToEnd() {
        val vm = newVm()

        // Splash -> Home
        assertEquals(LudoScreen.SPLASH, vm.uiState.value.currentScreen)
        vm.completeSplash()
        assertEquals(LudoScreen.HOME, vm.uiState.value.currentScreen)

        // Play Now -> Mode Select -> Back
        vm.navigateTo(LudoScreen.MODE_SELECT)
        assertEquals(LudoScreen.MODE_SELECT, vm.uiState.value.currentScreen)
        vm.navigateBack()
        assertEquals(LudoScreen.HOME, vm.uiState.value.currentScreen)

        // Computer Battle -> Player Setup
        vm.selectModeForSetup(GameMode.COMPUTER)
        assertEquals(LudoScreen.PLAYER_SETUP, vm.uiState.value.currentScreen)
        assertEquals(GameMode.COMPUTER, vm.uiState.value.setupDraft.mode)
        vm.navigateBack()

        // Pass & Play -> Player Setup (Local)
        vm.selectModeForSetup(GameMode.LOCAL)
        assertEquals(LudoScreen.PLAYER_SETUP, vm.uiState.value.currentScreen)
        assertEquals(GameMode.LOCAL, vm.uiState.value.setupDraft.mode)
        vm.navigateBack()

        // Play Online -> Coming Soon dialog
        vm.openComingSoon()
        assertTrue(vm.uiState.value.showComingSoonDialog)
        vm.dismissComingSoon()
        assertFalse(vm.uiState.value.showComingSoonDialog)

        // Rewards tab & daily reward claim
        val coinsBefore = vm.uiState.value.profile.coins
        vm.navigateTo(LudoScreen.REWARDS)
        assertEquals(LudoScreen.REWARDS, vm.uiState.value.currentScreen)
        if (vm.uiState.value.canClaimDaily) {
            vm.claimDailyReward()
            assertTrue(vm.uiState.value.profile.coins > coinsBefore)
        }

        // Statistics tab
        vm.navigateTo(LudoScreen.STATS)
        assertEquals(LudoScreen.STATS, vm.uiState.value.currentScreen)

        // Profile tab & nickname update
        vm.navigateTo(LudoScreen.PROFILE)
        assertEquals(LudoScreen.PROFILE, vm.uiState.value.currentScreen)
        vm.updateProfile("Queen Aria", 3)
        assertEquals("Queen Aria", vm.uiState.value.profile.nickname)
        assertEquals(3, vm.uiState.value.profile.avatarId)

        // Settings & theme switching
        vm.navigateTo(LudoScreen.SETTINGS)
        assertEquals(LudoScreen.SETTINGS, vm.uiState.value.currentScreen)
        vm.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, vm.uiState.value.settings.themeMode)

        // Free Board Theme selection
        vm.setBoardTheme(BoardTheme.VIOLET_GALAXY)
        assertEquals(BoardTheme.VIOLET_GALAXY, vm.uiState.value.settings.boardTheme)

        // How to Play -> Rules
        vm.navigateTo(LudoScreen.RULES)
        assertEquals(LudoScreen.RULES, vm.uiState.value.currentScreen)

        // Quick Play starts active 2-player game board
        vm.startQuickPlay()
        assertEquals(LudoScreen.BOARD, vm.uiState.value.currentScreen)
        assertNotNull(vm.uiState.value.gameState)
        assertEquals(2, vm.uiState.value.gameState!!.players.size)
    }
}
