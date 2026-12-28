package com.ludopeak.game

import android.app.Application
import android.content.Context
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.ludopeak.game.data.AppLanguage
import com.ludopeak.game.data.GameSettings
import com.ludopeak.game.data.GuestProfile
import com.ludopeak.game.data.LocalGuestRepository
import com.ludopeak.game.data.PlayerStats
import com.ludopeak.game.i18n.ProvideAppLanguage
import com.ludopeak.game.i18n.stringsFor
import com.ludopeak.game.ui.screens.HomeScreen
import com.ludopeak.game.ui.theme.LudoKingdomTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LanguageSupportTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allPopularLanguagesAreCompleteAndUnique() {
        assertEquals(10, AppLanguage.entries.size)
        assertEquals(10, AppLanguage.entries.map { it.code }.toSet().size)
        AppLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            assertTrue("playNow blank for ${lang.code}", s.playNow.isNotBlank())
            assertTrue("settings blank for ${lang.code}", s.settings.isNotBlank())
            assertTrue("chooseLanguage blank for ${lang.code}", s.chooseLanguage.isNotBlank())
            assertTrue("saveMatchAndExit blank for ${lang.code}", s.saveMatchAndExit.isNotBlank())
            assertTrue("exitMatch blank for ${lang.code}", s.exitMatch.isNotBlank())
        }
    }

    @Test
    fun selectedLanguagePersistsInRepository() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences(LocalGuestRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        val repo = LocalGuestRepository(app)
        assertEquals(AppLanguage.ENGLISH, repo.loadSettings().language)

        repo.saveSettings(GameSettings(language = AppLanguage.HINDI))
        assertEquals(AppLanguage.HINDI, repo.loadSettings().language)

        repo.saveSettings(GameSettings(language = AppLanguage.ARABIC))
        assertEquals(AppLanguage.ARABIC, repo.loadSettings().language)
    }

    @Test
    fun arabicAppliesRtlAndLocalizedHomeLabels() {
        var observedDirection: LayoutDirection? = null
        composeRule.setContent {
            LudoKingdomTheme {
                ProvideAppLanguage(language = AppLanguage.ARABIC) {
                    observedDirection = LocalLayoutDirection.current
                    HomeScreen(
                        profile = GuestProfile(),
                        stats = PlayerStats(),
                        savedGame = null,
                        onEditProfile = {},
                        onOpenDailyReward = {},
                        onPlayClick = {},
                        onQuickPlayClick = {},
                        onComputerModeClick = {},
                        onLocalMultiplayerClick = {},
                        onFriendsClick = {},
                        onResumeGame = {},
                        onOpenRules = {},
                        onOpenSettings = {},
                    )
                }
            }
        }
        assertEquals(LayoutDirection.Rtl, observedDirection)
        composeRule.onNodeWithText(stringsFor(AppLanguage.ARABIC).playNow).assertIsDisplayed()
        composeRule.onNodeWithText(stringsFor(AppLanguage.ARABIC).gameModes).assertIsDisplayed()
    }
}
