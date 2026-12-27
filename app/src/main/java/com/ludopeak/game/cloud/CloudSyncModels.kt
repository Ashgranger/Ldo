package com.ludopeak.game.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudPlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "Player",
    val avatarId: Long = 0L,
    val accentFrameId: Long = 0L,
    val coins: Long = 0L,
    val xp: Long = 0L,
    val level: Long = 1L,
    val dailyStreak: Long = 0L,
    val totalDailyClaims: Long = 0L,
    val totalWins: Long = 0L,
    val totalMatches: Long = 0L,
    val totalCaptures: Long = 0L,
    val totalSixes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudMatchRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val winnerName: String = "Player",
    val winnerColor: String = "RED",
    val mode: String = "COMPUTER",
    val totalTurns: Long = 0L,
    val durationSeconds: Long = 0L,
    val coinsAwarded: Long = 0L,
    val xpAwarded: Long = 0L,
    val humanWon: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)
