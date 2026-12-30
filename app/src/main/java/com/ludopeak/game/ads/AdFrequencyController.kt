package com.ludopeak.game.ads

/**
 * Pure Kotlin frequency cap and reward policy controller for light, player-friendly ads.
 * Enforces a hard limit of [MAX_ADS_PER_MATCH] full-screen ads per match cycle and prevents
 * back-to-back full-screen ads via [INTERSTITIAL_COOLDOWN_MS].
 */
class AdFrequencyController(
    private val matchesBetweenInterstitials: Int = MATCHES_BETWEEN_INTERSTITIALS,
    private val cooldownMs: Long = INTERSTITIAL_COOLDOWN_MS,
    private val maxAdsPerMatch: Int = MAX_ADS_PER_MATCH,
) {
    private var completedMatchesSinceAd: Int = 0
    private var lastFullScreenAdShownAtMs: Long = 0L
    private var lastRecordedMatchId: String? = null
    private var adsShownThisMatch: Int = 0
    private val rewardedInterstitialClaimedMatchIds: MutableSet<String> = mutableSetOf()

    val matchesPendingBeforeAd: Int
        get() = (matchesBetweenInterstitials - completedMatchesSinceAd).coerceAtLeast(0)

    val remainingAdsThisMatch: Int
        get() = (maxAdsPerMatch - adsShownThisMatch).coerceAtLeast(0)

    /** Records a completed match once per unique match ID and resets the per-match ad budget. */
    fun onMatchCompleted(matchId: String? = null) {
        if (matchId != null && matchId == lastRecordedMatchId) return
        if (matchId != null) {
            lastRecordedMatchId = matchId
        }
        completedMatchesSinceAd += 1
        adsShownThisMatch = 0
    }

    /** Returns true if the current match has remaining ad budget (< [maxAdsPerMatch]). */
    fun canShowAnyFullScreenAdInMatch(): Boolean = adsShownThisMatch < maxAdsPerMatch

    /** Returns true only when online, ready, within the per-match cap, match count met, and cooled down. */
    fun canShowInterstitial(
        nowMs: Long,
        isOnline: Boolean,
        adReady: Boolean,
    ): Boolean {
        if (!isOnline || !adReady) return false
        if (!canShowAnyFullScreenAdInMatch()) return false
        if (completedMatchesSinceAd < matchesBetweenInterstitials) return false
        if (lastFullScreenAdShownAtMs > 0L && (nowMs - lastFullScreenAdShownAtMs) < cooldownMs) {
            return false
        }
        return true
    }

    /** Returns true when online, ready, and cooled down for an interstitial on tapping Play. */
    fun canShowPlayInterstitial(
        nowMs: Long,
        isOnline: Boolean,
        adReady: Boolean,
    ): Boolean {
        if (!isOnline || !adReady) return false
        if (lastFullScreenAdShownAtMs > 0L && (nowMs - lastFullScreenAdShownAtMs) < cooldownMs) {
            return false
        }
        return true
    }

    /** Records any full-screen ad shown (rewarded or rewarded interstitial) against this match's cap. */
    fun markFullScreenAdShown(nowMs: Long) {
        adsShownThisMatch += 1
        lastFullScreenAdShownAtMs = nowMs
    }

    /** Marks an automatic interstitial as shown and resets the match counter. */
    fun markInterstitialShown(nowMs: Long) {
        completedMatchesSinceAd = 0
        markFullScreenAdShown(nowMs)
    }

    /** Ensures the optional post-match rewarded interstitial bonus is offered at most once per match and within budget. */
    fun canClaimRewardedInterstitialForMatch(matchId: String): Boolean =
        matchId.isNotBlank() &&
            matchId !in rewardedInterstitialClaimedMatchIds &&
            canShowAnyFullScreenAdInMatch()

    fun markRewardedInterstitialClaimed(matchId: String) {
        if (matchId.isNotBlank()) {
            rewardedInterstitialClaimedMatchIds.add(matchId)
        }
    }

    fun reset() {
        completedMatchesSinceAd = 0
        lastFullScreenAdShownAtMs = 0L
        lastRecordedMatchId = null
        adsShownThisMatch = 0
        rewardedInterstitialClaimedMatchIds.clear()
    }

    companion object {
        const val MAX_ADS_PER_MATCH = 2
        const val INTERSTITIAL_COOLDOWN_MS = 45_000L
        const val MATCHES_BETWEEN_INTERSTITIALS = 1
        const val REWARDED_AD_COINS = 100
        const val REWARDED_INTERSTITIAL_COINS = 75
    }
}
