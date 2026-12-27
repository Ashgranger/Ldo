package com.ludopeak.game.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.ludopeak.game.game.GameMode
import com.ludopeak.game.ui.LudoScreen

/**
 * Safe wrapper around Google Analytics for Firebase (`FirebaseAnalytics`).
 * Records screen views and key gameplay/reward events without requiring sign-in,
 * and safely no-ops in local Robolectric/JVM test environments.
 */
object AnalyticsTracker {
    @Volatile
    private var analytics: FirebaseAnalytics? = null

    private fun instance(context: Context): FirebaseAnalytics? {
        analytics?.let { return it }
        return runCatching {
            FirebaseAnalytics.getInstance(context.applicationContext).also {
                it.setAnalyticsCollectionEnabled(true)
                analytics = it
            }
        }.getOrNull()
    }

    fun initialize(context: Context) {
        instance(context)
    }

    fun logScreenView(context: Context, screen: LudoScreen) {
        runCatching {
            val bundle = Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screen.name.lowercase())
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivity")
            }
            instance(context)?.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
        }
    }

    fun logMatchStarted(context: Context, mode: GameMode, playerCount: Int) {
        runCatching {
            val bundle = Bundle().apply {
                putString("game_mode", mode.name.lowercase())
                putLong("player_count", playerCount.toLong())
            }
            instance(context)?.logEvent("match_started", bundle)
        }
    }

    fun logMatchCompleted(
        context: Context,
        mode: GameMode,
        humanWon: Boolean,
        durationSeconds: Long,
        totalTurns: Int,
    ) {
        runCatching {
            val bundle = Bundle().apply {
                putString("game_mode", mode.name.lowercase())
                putLong("human_won", if (humanWon) 1L else 0L)
                putLong("duration_seconds", durationSeconds)
                putLong("total_turns", totalTurns.toLong())
            }
            instance(context)?.logEvent("match_completed", bundle)
        }
    }

    fun logDailyRewardClaimed(context: Context, coins: Int, streak: Int) {
        runCatching {
            val bundle = Bundle().apply {
                putLong("coins", coins.toLong())
                putLong("streak", streak.toLong())
            }
            instance(context)?.logEvent("daily_reward_claimed", bundle)
        }
    }

    fun logAdRewardEarned(context: Context, placement: String, coins: Int) {
        runCatching {
            val bundle = Bundle().apply {
                putString("placement", placement)
                putLong("coins", coins.toLong())
            }
            instance(context)?.logEvent("ad_reward_earned", bundle)
        }
    }
}
