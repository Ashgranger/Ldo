package com.ludopeak.game

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.ludopeak.game.ads.AdFrequencyController
import com.ludopeak.game.ads.AdManager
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
class AdIntegrationTest {

    @Test
    fun frequencyController_enforcesTwoAdsPerMatchAndCooldown() {
        val controller = AdFrequencyController()
        assertEquals(2, controller.remainingAdsThisMatch)

        // No match completed yet — automatic interstitial should not fire
        assertFalse(controller.canShowInterstitial(nowMs = 1_000L, isOnline = true, adReady = true))

        // First match completed — eligible for 1st ad
        controller.onMatchCompleted("match-1")
        assertEquals(2, controller.remainingAdsThisMatch)
        assertTrue(controller.canShowInterstitial(nowMs = 2_000L, isOnline = true, adReady = true))
        assertFalse(controller.canShowInterstitial(nowMs = 2_000L, isOnline = false, adReady = true))
        assertFalse(controller.canShowInterstitial(nowMs = 2_000L, isOnline = true, adReady = false))

        // Re-recording the same match ID must NOT reset the per-match ad counter
        controller.markFullScreenAdShown(nowMs = 10_000L)
        assertEquals(1, controller.remainingAdsThisMatch)
        controller.onMatchCompleted("match-1")
        assertEquals(1, controller.remainingAdsThisMatch)

        // Second ad in the same match uses the final slot; 3rd ad is strictly blocked
        controller.markFullScreenAdShown(nowMs = 60_000L)
        assertEquals(0, controller.remainingAdsThisMatch)
        assertFalse(controller.canShowAnyFullScreenAdInMatch())
        assertFalse(controller.canClaimRewardedInterstitialForMatch("match-1"))
        assertFalse(controller.canShowInterstitial(nowMs = 200_000L, isOnline = true, adReady = true))

        // Completing a NEW match resets the 2-ad budget
        controller.onMatchCompleted("match-2")
        assertEquals(2, controller.remainingAdsThisMatch)
        assertTrue(controller.canShowInterstitial(nowMs = 200_000L, isOnline = true, adReady = true))
    }

    @Test
    fun frequencyController_preventsBackToBackFullScreenAds() {
        val controller = AdFrequencyController()
        controller.onMatchCompleted("match-1")
        controller.markInterstitialShown(nowMs = 10_000L)

        controller.onMatchCompleted("match-2")
        // Blocked during 45s cooldown even though it's a new match
        assertFalse(controller.canShowInterstitial(nowMs = 54_999L, isOnline = true, adReady = true))
        // Allowed once cooldown finishes
        assertTrue(controller.canShowInterstitial(nowMs = 55_000L, isOnline = true, adReady = true))
    }

    @Test
    fun adManager_interstitialContinuesImmediatelyWhenOfflineOrNotReady() {
        val manager = AdManager()
        manager.recordMatchCompleted("m1")

        var continuedCount = 0
        manager.showInterstitialIfEligible(
            activity = null,
            isOnline = false,
            onContinue = { continuedCount++ },
        )
        assertEquals(1, continuedCount)

        manager.showInterstitialIfEligible(
            activity = null,
            isOnline = true,
            onContinue = { continuedCount++ },
        )
        assertEquals(2, continuedCount)
    }

    @Test
    fun playInterstitial_allowsFirstClickEnforcesCooldownAndContinuesWhenUnavailable() {
        val controller = AdFrequencyController()
        assertTrue(controller.canShowPlayInterstitial(nowMs = 1_000L, isOnline = true, adReady = true))
        assertFalse(controller.canShowPlayInterstitial(nowMs = 1_000L, isOnline = false, adReady = true))
        assertFalse(controller.canShowPlayInterstitial(nowMs = 1_000L, isOnline = true, adReady = false))

        controller.markInterstitialShown(nowMs = 10_000L)
        assertFalse(controller.canShowPlayInterstitial(nowMs = 54_999L, isOnline = true, adReady = true))
        assertTrue(controller.canShowPlayInterstitial(nowMs = 55_000L, isOnline = true, adReady = true))

        val manager = AdManager()
        var continued = 0
        manager.showInterstitialOnPlay(
            activity = null,
            isOnline = true,
            onContinue = { continued++ },
        )
        assertEquals(1, continued)
    }

    @Test
    fun adManager_rewardedAdNeverFakeGrantsWhenOfflineOrUnavailable() {
        val manager = AdManager()
        var rewarded = false
        var unavailableReason: String? = null

        manager.showRewardedAd(
            activity = null,
            isOnline = false,
            onRewardEarned = { rewarded = true },
            onUnavailable = { unavailableReason = it },
        )
        assertFalse(rewarded)
        assertNotNull(unavailableReason)

        unavailableReason = null
        manager.showRewardedAd(
            activity = null,
            isOnline = true,
            onRewardEarned = { rewarded = true },
            onUnavailable = { unavailableReason = it },
        )
        assertFalse(rewarded)
        assertNotNull(unavailableReason)
    }

    @Test
    fun adManager_rewardedInterstitialOncePerMatchAndNeverFakeGrants() {
        val controller = AdFrequencyController()
        assertTrue(controller.canClaimRewardedInterstitialForMatch("match-a"))
        controller.markRewardedInterstitialClaimed("match-a")
        assertFalse(controller.canClaimRewardedInterstitialForMatch("match-a"))
        assertTrue(controller.canClaimRewardedInterstitialForMatch("match-b"))

        val manager = AdManager(controller)
        var earned = false
        var unavailable: String? = null
        manager.showRewardedInterstitialForMatch(
            activity = null,
            matchId = "match-b",
            isOnline = false,
            onRewardEarned = { earned = true },
            onUnavailable = { unavailable = it },
        )
        assertFalse(earned)
        assertNotNull(unavailable)
        assertTrue(controller.canClaimRewardedInterstitialForMatch("match-b"))
    }

    @Test
    fun viewModel_grantRewardedAdCoinsPersistsAcrossRestartAndIgnoresInvalidAmounts() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm1 = LudoViewModel(app)
        val initialCoins = vm1.uiState.value.profile.coins
        val initialEarned = vm1.uiState.value.stats.totalCoinsEarned

        // Guard against non-positive amounts
        vm1.grantRewardedAdCoins(0)
        vm1.grantRewardedAdCoins(-50)
        assertEquals(initialCoins, vm1.uiState.value.profile.coins)
        assertEquals(initialEarned, vm1.uiState.value.stats.totalCoinsEarned)

        // Valid earned reward
        vm1.grantRewardedAdCoins(AdFrequencyController.REWARDED_AD_COINS)
        val expectedCoins = initialCoins + AdFrequencyController.REWARDED_AD_COINS
        val expectedEarned = initialEarned + AdFrequencyController.REWARDED_AD_COINS
        assertEquals(expectedCoins, vm1.uiState.value.profile.coins)
        assertEquals(expectedEarned, vm1.uiState.value.stats.totalCoinsEarned)

        // Cold restart verifies persistence
        val vm2 = LudoViewModel(app)
        assertEquals(expectedCoins, vm2.uiState.value.profile.coins)
        assertEquals(expectedEarned, vm2.uiState.value.stats.totalCoinsEarned)
    }
}
