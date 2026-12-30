package com.ludopeak.game.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.ludopeak.game.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Offline-safe Google AdMob manager handling SDK initialization, preloading,
 * frequency-capped post-match interstitials, optional rewarded video ads,
 * and optional post-match rewarded interstitial bonus ads.
 */
class AdManager(
    val frequencyController: AdFrequencyController = AdFrequencyController(),
) {
    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _isInterstitialReady = MutableStateFlow(false)
    val isInterstitialReady: StateFlow<Boolean> = _isInterstitialReady.asStateFlow()

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    private val _isRewardedInterstitialReady = MutableStateFlow(false)
    val isRewardedInterstitialReady: StateFlow<Boolean> = _isRewardedInterstitialReady.asStateFlow()

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null

    private var isLoadingInterstitial = false
    private var isLoadingRewarded = false
    private var isLoadingRewardedInterstitial = false
    private var initAttempted = false

    fun initialize(context: Context) {
        if (initAttempted) return
        initAttempted = true
        val appContext = context.applicationContext ?: context
        try {
            MobileAds.initialize(appContext) {
                _isInitialized.value = true
                loadInterstitial(appContext)
                loadRewarded(appContext)
                loadRewardedInterstitial(appContext)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "AdMob initialization skipped: ${t.message}")
            _isInitialized.value = false
        }
    }

    fun preloadAds(context: Context, isOnline: Boolean) {
        if (!isOnline) return
        if (!initAttempted) {
            initialize(context)
            return
        }
        val appContext = context.applicationContext ?: context
        loadInterstitial(appContext)
        loadRewarded(appContext)
        loadRewardedInterstitial(appContext)
    }

    fun recordMatchCompleted(matchId: String? = null) {
        frequencyController.onMatchCompleted(matchId)
    }

    fun canClaimRewardedInterstitialForMatch(matchId: String): Boolean =
        frequencyController.canClaimRewardedInterstitialForMatch(matchId)

    fun loadInterstitial(context: Context) {
        if (interstitialAd != null || isLoadingInterstitial) return
        val appContext = context.applicationContext ?: context
        isLoadingInterstitial = true
        try {
            InterstitialAd.load(
                appContext,
                BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoadingInterstitial = false
                        _isInterstitialReady.value = true
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        interstitialAd = null
                        isLoadingInterstitial = false
                        _isInterstitialReady.value = false
                        Log.d(TAG, "Interstitial failed to load: ${loadAdError.message}")
                    }
                },
            )
        } catch (t: Throwable) {
            isLoadingInterstitial = false
            _isInterstitialReady.value = false
            Log.w(TAG, "Interstitial load skipped: ${t.message}")
        }
    }

    fun loadRewarded(context: Context) {
        if (rewardedAd != null || isLoadingRewarded) return
        val appContext = context.applicationContext ?: context
        isLoadingRewarded = true
        try {
            RewardedAd.load(
                appContext,
                BuildConfig.ADMOB_REWARDED_UNIT_ID,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        isLoadingRewarded = false
                        _isRewardedReady.value = true
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        rewardedAd = null
                        isLoadingRewarded = false
                        _isRewardedReady.value = false
                        Log.d(TAG, "Rewarded ad failed to load: ${loadAdError.message}")
                    }
                },
            )
        } catch (t: Throwable) {
            isLoadingRewarded = false
            _isRewardedReady.value = false
            Log.w(TAG, "Rewarded ad load skipped: ${t.message}")
        }
    }

    fun loadRewardedInterstitial(context: Context) {
        if (rewardedInterstitialAd != null || isLoadingRewardedInterstitial) return
        val appContext = context.applicationContext ?: context
        isLoadingRewardedInterstitial = true
        try {
            RewardedInterstitialAd.load(
                appContext,
                BuildConfig.ADMOB_REWARDED_INTERSTITIAL_UNIT_ID,
                AdRequest.Builder().build(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        rewardedInterstitialAd = ad
                        isLoadingRewardedInterstitial = false
                        _isRewardedInterstitialReady.value = true
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        rewardedInterstitialAd = null
                        isLoadingRewardedInterstitial = false
                        _isRewardedInterstitialReady.value = false
                        Log.d(TAG, "Rewarded interstitial failed to load: ${loadAdError.message}")
                    }
                },
            )
        } catch (t: Throwable) {
            isLoadingRewardedInterstitial = false
            _isRewardedInterstitialReady.value = false
            Log.w(TAG, "Rewarded interstitial load skipped: ${t.message}")
        }
    }

    /**
     * Shows a post-match interstitial only when eligible under frequency caps and online.
     * Guarantees [onContinue] is invoked exactly once so navigation is never blocked.
     */
    fun showInterstitialIfEligible(
        activity: Activity?,
        isOnline: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        onContinue: () -> Unit,
    ) {
        val eligible = frequencyController.canShowInterstitial(
            nowMs = nowMs,
            isOnline = isOnline,
            adReady = interstitialAd != null,
        )
        presentInterstitial(
            activity = activity,
            isOnline = isOnline,
            eligible = eligible,
            nowMs = nowMs,
            onContinue = onContinue,
        )
    }

    /**
     * Shows a cooldown-protected interstitial when the user taps Play.
     * Guarantees [onContinue] is invoked exactly once so navigation is never blocked.
     */
    fun showInterstitialOnPlay(
        activity: Activity?,
        isOnline: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        onContinue: () -> Unit,
    ) {
        val eligible = frequencyController.canShowPlayInterstitial(
            nowMs = nowMs,
            isOnline = isOnline,
            adReady = interstitialAd != null,
        )
        presentInterstitial(
            activity = activity,
            isOnline = isOnline,
            eligible = eligible,
            nowMs = nowMs,
            onContinue = onContinue,
        )
    }

    private fun presentInterstitial(
        activity: Activity?,
        isOnline: Boolean,
        eligible: Boolean,
        nowMs: Long,
        onContinue: () -> Unit,
    ) {
        val ad = interstitialAd
        if (!eligible || activity == null || ad == null) {
            if (isOnline && activity != null && ad == null) {
                loadInterstitial(activity.applicationContext)
            }
            onContinue()
            return
        }

        val continued = AtomicBoolean(false)
        fun continueOnce() {
            if (continued.compareAndSet(false, true)) {
                onContinue()
            }
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                _isInterstitialReady.value = false
                loadInterstitial(activity.applicationContext)
                continueOnce()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                _isInterstitialReady.value = false
                loadInterstitial(activity.applicationContext)
                continueOnce()
            }
        }

        try {
            frequencyController.markInterstitialShown(nowMs)
            ad.show(activity)
        } catch (t: Throwable) {
            interstitialAd = null
            _isInterstitialReady.value = false
            Log.w(TAG, "Interstitial show failed: ${t.message}")
            continueOnce()
        }
    }

    /**
     * Shows an optional rewarded video ad on the Rewards screen.
     * Coins are ONLY awarded inside AdMob's OnUserEarnedRewardListener callback.
     */
    fun showRewardedAd(
        activity: Activity?,
        isOnline: Boolean,
        onRewardEarned: (Int) -> Unit,
        onUnavailable: (String) -> Unit,
    ) {
        if (!isOnline) {
            onUnavailable("Connect to the internet to watch a bonus ad.")
            return
        }
        val ad = rewardedAd
        if (activity == null || ad == null) {
            if (activity != null) {
                loadRewarded(activity.applicationContext)
            }
            onUnavailable("Ad is loading. Please try again in a moment.")
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _isRewardedReady.value = false
                loadRewarded(activity.applicationContext)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                _isRewardedReady.value = false
                loadRewarded(activity.applicationContext)
                onUnavailable("Unable to play video ad right now.")
            }
        }

        try {
            val nowMs = System.currentTimeMillis()
            ad.show(activity) {
                frequencyController.markFullScreenAdShown(nowMs)
                onRewardEarned(AdFrequencyController.REWARDED_AD_COINS)
            }
        } catch (t: Throwable) {
            rewardedAd = null
            _isRewardedReady.value = false
            Log.w(TAG, "Rewarded ad show failed: ${t.message}")
            onUnavailable("Unable to play video ad right now.")
        }
    }

    /**
     * Shows an optional post-match rewarded interstitial bonus ad (once per match).
     * Coins are ONLY awarded inside AdMob's OnUserEarnedRewardListener callback.
     */
    fun showRewardedInterstitialForMatch(
        activity: Activity?,
        matchId: String,
        isOnline: Boolean,
        onRewardEarned: (Int) -> Unit,
        onUnavailable: (String) -> Unit,
    ) {
        if (!frequencyController.canClaimRewardedInterstitialForMatch(matchId)) {
            onUnavailable("Bonus already claimed for this match.")
            return
        }
        if (!isOnline) {
            onUnavailable("Connect to the internet to claim the bonus ad.")
            return
        }
        val ad = rewardedInterstitialAd
        if (activity == null || ad == null) {
            if (activity != null) {
                loadRewardedInterstitial(activity.applicationContext)
            }
            onUnavailable("Bonus ad is loading. Please try again shortly.")
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedInterstitialAd = null
                _isRewardedInterstitialReady.value = false
                loadRewardedInterstitial(activity.applicationContext)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedInterstitialAd = null
                _isRewardedInterstitialReady.value = false
                loadRewardedInterstitial(activity.applicationContext)
                onUnavailable("Unable to play bonus ad right now.")
            }
        }

        try {
            val nowMs = System.currentTimeMillis()
            ad.show(activity) {
                frequencyController.markRewardedInterstitialClaimed(matchId)
                frequencyController.markFullScreenAdShown(nowMs)
                onRewardEarned(AdFrequencyController.REWARDED_INTERSTITIAL_COINS)
            }
        } catch (t: Throwable) {
            rewardedInterstitialAd = null
            _isRewardedInterstitialReady.value = false
            Log.w(TAG, "Rewarded interstitial show failed: ${t.message}")
            onUnavailable("Unable to play bonus ad right now.")
        }
    }

    companion object {
        private const val TAG = "LudoAdManager"
    }
}
