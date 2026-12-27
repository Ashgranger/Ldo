package com.ludopeak.game

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.ludopeak.game.data.GameSettings
import com.ludopeak.game.data.LocalGuestRepository
import com.ludopeak.game.game.AiDifficulty
import com.ludopeak.game.game.GameConfig
import com.ludopeak.game.game.GameMode
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.game.PlayerSetupConfig
import com.ludopeak.game.ui.LudoViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiceZonesAndAudioTest {

    private fun freshApp(): Application {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences(LocalGuestRepository.PREFS_NAME, 0).edit().clear().commit()
        return app
    }

    @Test
    fun `two three and four player games initialize per-player dice map`() {
        val vm = LudoViewModel(freshApp())

        vm.startGame(
            GameConfig(
                mode = GameMode.LOCAL,
                players = listOf(
                    PlayerSetupConfig(PlayerColor.RED, "Alice", isAi = false),
                    PlayerSetupConfig(PlayerColor.YELLOW, "Bob", isAi = false),
                ),
            ),
        )
        assertEquals(setOf(PlayerColor.RED, PlayerColor.YELLOW), vm.uiState.value.playerDiceValues.keys)

        vm.startGame(
            GameConfig(
                mode = GameMode.LOCAL,
                players = listOf(
                    PlayerSetupConfig(PlayerColor.RED, "A", isAi = false),
                    PlayerSetupConfig(PlayerColor.GREEN, "B", isAi = false),
                    PlayerSetupConfig(PlayerColor.YELLOW, "C", isAi = false),
                ),
            ),
        )
        assertEquals(3, vm.uiState.value.playerDiceValues.size)

        vm.startGame(
            GameConfig(
                mode = GameMode.LOCAL,
                players = listOf(
                    PlayerSetupConfig(PlayerColor.RED, "A", isAi = false),
                    PlayerSetupConfig(PlayerColor.GREEN, "B", isAi = false),
                    PlayerSetupConfig(PlayerColor.YELLOW, "C", isAi = false),
                    PlayerSetupConfig(PlayerColor.BLUE, "D", isAi = false),
                ),
            ),
        )
        assertEquals(4, vm.uiState.value.playerDiceValues.size)
        assertTrue(vm.uiState.value.playerDiceValues.values.all { it == 1 })
    }

    @Test
    fun `tapping inactive player dice zone does not start a roll`() {
        val vm = LudoViewModel(freshApp())
        vm.startGame(
            GameConfig(
                mode = GameMode.LOCAL,
                players = listOf(
                    PlayerSetupConfig(PlayerColor.RED, "Alice", isAi = false),
                    PlayerSetupConfig(PlayerColor.GREEN, "Bob", isAi = false),
                ),
            ),
        )
        assertEquals(PlayerColor.RED, vm.uiState.value.gameState?.currentPlayer?.color)

        // Tap inactive player (GREEN) and vacant seat (BLUE)
        vm.onDiceClicked(PlayerColor.GREEN)
        assertFalse(vm.uiState.value.isRollingDice)
        assertNull(vm.uiState.value.rollingPlayerColor)

        vm.onDiceClicked(PlayerColor.BLUE)
        assertFalse(vm.uiState.value.isRollingDice)
        assertNull(vm.uiState.value.rollingPlayerColor)
    }

    @Test
    fun `pausing game locks active player dice zone`() {
        val vm = LudoViewModel(freshApp())
        vm.startGame(
            GameConfig(
                mode = GameMode.COMPUTER,
                players = listOf(
                    PlayerSetupConfig(PlayerColor.RED, "Hero", isAi = false),
                    PlayerSetupConfig(PlayerColor.YELLOW, "Bot", isAi = true, aiDifficulty = AiDifficulty.EASY),
                ),
            ),
        )
        vm.pauseGame()
        assertTrue(vm.uiState.value.isPaused)

        vm.onDiceClicked(PlayerColor.RED)
        assertFalse(vm.uiState.value.isRollingDice)
        assertNull(vm.uiState.value.rollingPlayerColor)
    }

    @Test
    fun `audio controls persist across repository reload`() {
        val app = freshApp()
        val vm = LudoViewModel(app)
        assertFalse(vm.uiState.value.settings.musicEnabled)
        assertFalse(vm.soundManager.musicEnabled)
        vm.toggleMusic()
        vm.setMusicVolume(0.62f)
        vm.setSfxVolume(0.41f)

        val repo = LocalGuestRepository(app)
        val reloaded: GameSettings = repo.loadSettings()
        assertTrue(reloaded.musicEnabled)
        assertEquals(0.62f, reloaded.musicVolume, 0.01f)
        assertEquals(0.41f, reloaded.sfxVolume, 0.01f)
    }

    @Test
    fun `move history and audio overlay dialogs open and close cleanly`() {
        val vm = LudoViewModel(freshApp())
        vm.startGame(
            GameConfig(
                mode = GameMode.LOCAL,
                players = listOf(
                    PlayerSetupConfig(PlayerColor.RED, "Alice", isAi = false),
                    PlayerSetupConfig(PlayerColor.YELLOW, "Bob", isAi = false),
                ),
            ),
        )

        vm.openMoveHistory()
        assertTrue(vm.uiState.value.showMoveHistorySheet)
        vm.navigateBack()
        assertFalse(vm.uiState.value.showMoveHistorySheet)

        vm.openAudioControls()
        assertTrue(vm.uiState.value.showAudioControlsDialog)
        vm.navigateBack()
        assertFalse(vm.uiState.value.showAudioControlsDialog)

        assertNotNull(vm.uiState.value.gameState)
    }
}
