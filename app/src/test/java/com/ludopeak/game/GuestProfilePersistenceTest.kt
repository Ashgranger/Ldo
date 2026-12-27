package com.ludopeak.game

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ludopeak.game.data.BoardTheme
import com.ludopeak.game.data.GameSettings
import com.ludopeak.game.data.GuestProfile
import com.ludopeak.game.data.LocalGuestRepository
import com.ludopeak.game.data.PlayerStats
import com.ludopeak.game.data.ThemeMode
import com.ludopeak.game.game.PlayerColor
import com.ludopeak.game.ui.LudoViewModel
import com.ludopeak.game.ui.components.AVATAR_PRESETS
import com.ludopeak.game.ui.components.PROFILE_FRAME_PRESETS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuestProfilePersistenceTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("ludo_kingdom_local_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun firstLaunch_autoCreatesAndPersistsStableGuestProfile() {
        val repo1 = LocalGuestRepository(app)
        val first = repo1.loadProfile()

        assertEquals("Guest Player", first.nickname)
        assertEquals(0, first.avatarId)
        assertEquals(500, first.coins)
        assertTrue(first.guestId.startsWith("LK-"))
        assertTrue(first.guestId.length >= 11)

        // Simulate cold restart with a brand new repository instance
        val repo2 = LocalGuestRepository(app)
        val second = repo2.loadProfile()

        assertEquals(first.guestId, second.guestId)
        assertEquals(first.createdAtMillis, second.createdAtMillis)
        assertEquals("Guest Player", second.nickname)
    }

    @Test
    fun avatarCatalog_hasAtLeast12DistinctAvatarsAndFramePresets() {
        assertTrue("Expected at least 12 avatars", AVATAR_PRESETS.size >= 12)
        assertEquals(AVATAR_PRESETS.size, AVATAR_PRESETS.map { it.id }.toSet().size)
        assertTrue("Expected at least 6 frame presets", PROFILE_FRAME_PRESETS.size >= 6)
    }

    @Test
    fun customizationAndHighAvatarIndices_persistAcrossRestart() {
        val vm1 = LudoViewModel(app)
        val initialId = vm1.uiState.value.profile.guestId

        vm1.updateProfile(
            nickname = "King Vikram",
            avatarId = 11,
            bio = "Never miss a six!",
            accentFrameId = 3,
            favoriteColor = PlayerColor.BLUE,
        )
        vm1.setThemeMode(ThemeMode.LIGHT)
        vm1.setBoardTheme(BoardTheme.EMERALD_FOREST)
        vm1.claimDailyReward()
        val coinsAfterClaim = vm1.uiState.value.profile.coins
        assertTrue(coinsAfterClaim > 500)

        // Simulate closing and reopening the app
        val vm2 = LudoViewModel(app)
        val reloaded = vm2.uiState.value.profile
        assertEquals(initialId, reloaded.guestId)
        assertEquals("King Vikram", reloaded.nickname)
        assertEquals(11, reloaded.avatarId)
        assertEquals("Never miss a six!", reloaded.bio)
        assertEquals(3, reloaded.accentFrameId)
        assertEquals(PlayerColor.BLUE, reloaded.favoriteColor)
        assertEquals(coinsAfterClaim, reloaded.coins)
        assertEquals(1, reloaded.dailyStreak)
        assertEquals(ThemeMode.LIGHT, vm2.uiState.value.settings.themeMode)
        assertEquals(BoardTheme.EMERALD_FOREST, vm2.uiState.value.settings.boardTheme)
        // Player 1 in setup draft picks up the guest's favorite color
        assertEquals(PlayerColor.BLUE, vm2.uiState.value.setupDraft.players.first().color)
    }

    @Test
    fun blankNickname_defaultsToGuestPlayer() {
        val vm = LudoViewModel(app)
        vm.updateProfile(nickname = "   ", avatarId = 7)
        assertEquals(GuestProfile.DEFAULT_NICKNAME, vm.uiState.value.profile.nickname)
        assertEquals(7, vm.uiState.value.profile.avatarId)
    }

    @Test
    fun statsXpAndAchievements_persistAcrossRestart() {
        val repo1 = LocalGuestRepository(app)
        val stats = PlayerStats(
            gamesPlayed = 4,
            gamesWon = 3,
            tokensCaptured = 7,
            tokensFinished = 10,
            sixesRolled = 18,
            totalCoinsEarned = 420,
            unlockedAchievementIds = listOf("first_crown", "capture_rookie"),
        )
        repo1.saveStats(stats)

        val repo2 = LocalGuestRepository(app)
        val loaded = repo2.loadStats()
        assertEquals(stats.totalXp, loaded.totalXp)
        assertEquals(stats.level, loaded.level)
        assertEquals(listOf("first_crown", "capture_rookie"), loaded.unlockedAchievementIds)
        assertEquals(420, loaded.totalCoinsEarned)
    }

    @Test
    fun resetAllProgress_restoresDefaultsAndClearsSavedGame() {
        val vm = LudoViewModel(app)
        val oldId = vm.uiState.value.profile.guestId
        vm.updateProfile("Aria", 9, "Champion", 2, PlayerColor.GREEN)
        vm.claimDailyReward()
        vm.startQuickPlay()
        val repo = LocalGuestRepository(app)
        repo.saveStats(
            PlayerStats(
                gamesPlayed = 5,
                gamesWon = 2,
                tokensCaptured = 6,
                unlockedAchievementIds = listOf("first_crown"),
            ),
        )
        repo.saveSettings(GameSettings(themeMode = ThemeMode.LIGHT))

        vm.resetAllProgress()

        val state = vm.uiState.value
        assertEquals("Guest Player", state.profile.nickname)
        assertEquals(0, state.profile.avatarId)
        assertEquals(GuestProfile.DEFAULT_BIO, state.profile.bio)
        assertEquals(0, state.profile.accentFrameId)
        assertEquals(PlayerColor.RED, state.profile.favoriteColor)
        assertEquals(500, state.profile.coins)
        assertEquals(0, state.profile.dailyStreak)
        assertEquals(0, state.stats.gamesPlayed)
        assertEquals(0, state.stats.totalXp)
        assertEquals(1, state.stats.level)
        assertTrue(state.stats.unlockedAchievementIds.isEmpty())
        assertNull(state.savedGame)
        assertNull(repo.loadSavedGame())
        assertNotEquals(oldId, state.profile.guestId)

        // Confirm reset persisted to SharedPreferences after reopening
        val vmAfterReopen = LudoViewModel(app)
        assertEquals("Guest Player", vmAfterReopen.uiState.value.profile.nickname)
        assertEquals(500, vmAfterReopen.uiState.value.profile.coins)
        assertEquals(0, vmAfterReopen.uiState.value.stats.gamesPlayed)
        assertNull(vmAfterReopen.uiState.value.savedGame)
    }
}
