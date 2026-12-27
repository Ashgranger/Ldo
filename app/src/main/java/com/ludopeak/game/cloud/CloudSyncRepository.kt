package com.ludopeak.game.cloud

import android.content.Context
import com.ludopeak.game.R
import com.ludopeak.game.data.GuestProfile
import com.ludopeak.game.data.PlayerStats
import com.ludopeak.game.game.MatchSummary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Syncs Ludo Peak player profile, progression stats, and recent match summaries to the
 * authenticated user's private Firestore space.
 *
 * Always uses the provisioned named database from R.string.firestore_database_id.
 */
class CloudSyncRepository(
    private val db: FirebaseFirestore?,
) {
    constructor(context: Context) : this(
        try {
            val dbId = context.applicationContext.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        } catch (_: Throwable) {
            null
        },
    )

    private fun requireUserId(): String {
        val uid = try {
            Firebase.auth.currentUser?.uid
        } catch (_: Throwable) {
            null
        }
        return uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before syncing.")
    }

    private fun requireDb(): FirebaseFirestore =
        db ?: throw IllegalStateException("Cloud database is unavailable.")

    /**
     * Uploads local profile & stats to `/users/{uid}`. Uses partial update when the document
     * already exists so `createdAt` remains immutable.
     */
    suspend fun pushProfile(profile: GuestProfile, stats: PlayerStats): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val firestore = requireDb()
            val docRef = firestore.collection("users").document(uid)
            docPath = docRef.path

            val safeNickname = profile.nickname.trim().ifBlank { GuestProfile.DEFAULT_NICKNAME }.take(24)
            val commonFields = mapOf(
                "nickname" to safeNickname,
                "avatarId" to profile.avatarId.coerceIn(0, 20).toLong(),
                "accentFrameId" to profile.accentFrameId.coerceIn(0, 10).toLong(),
                "coins" to profile.coins.coerceIn(0, 100_000_000).toLong(),
                "xp" to stats.totalXp.coerceIn(0, 100_000_000).toLong(),
                "level" to stats.level.coerceIn(1, 1000).toLong(),
                "dailyStreak" to profile.dailyStreak.coerceIn(0, 10_000).toLong(),
                "totalDailyClaims" to profile.totalDailyClaims.coerceIn(0, 100_000).toLong(),
                "totalWins" to stats.gamesWon.coerceIn(0, 1_000_000).toLong(),
                "totalMatches" to stats.gamesPlayed.coerceIn(0, 1_000_000).toLong(),
                "totalCaptures" to stats.tokensCaptured.coerceIn(0, 10_000_000).toLong(),
                "totalSixes" to stats.sixesRolled.coerceIn(0, 10_000_000).toLong(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(commonFields).await()
            } else {
                val createPayload = commonFields + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Fetches the authenticated user's cloud profile if one exists.
     */
    suspend fun fetchProfile(): Result<CloudPlayerProfile?> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val firestore = requireDb()
            val docRef = firestore.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            val model = if (snapshot.exists()) {
                snapshot.toObject(
                    CloudPlayerProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            } else {
                null
            }
            Result.success(model)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    /**
     * Records a completed match summary under `/users/{uid}/matches/{matchId}`.
     * Matches are immutable once created.
     */
    suspend fun pushMatchSummary(summary: MatchSummary): Result<Unit> {
        var docPath = "users/unauthenticated/matches"
        return try {
            val uid = requireUserId()
            val firestore = requireDb()
            val safeId = summary.matchId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { return Result.success(Unit) }
            val docRef = firestore.collection("users").document(uid).collection("matches").document(safeId)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.success(Unit)
            }

            val payload = mapOf(
                "userId" to uid,
                "winnerName" to summary.winnerName.trim().ifBlank { "Player" }.take(40),
                "winnerColor" to summary.winnerColor.name,
                "mode" to summary.mode.name,
                "totalTurns" to summary.totalTurns.coerceIn(0, 100_000).toLong(),
                "durationSeconds" to summary.durationSeconds.coerceIn(0, 864_000).toLong(),
                "coinsAwarded" to summary.totalCoinsAwarded.coerceIn(0, 100_000).toLong(),
                "xpAwarded" to summary.totalXpAwarded.coerceIn(0, 100_000).toLong(),
                "humanWon" to summary.humanWon,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Lists the authenticated user's synced match records from `/users/{uid}/matches`.
     */
    suspend fun fetchMatches(): Result<List<CloudMatchRecord>> {
        var path = "users/unauthenticated/matches"
        return try {
            val uid = requireUserId()
            val firestore = requireDb()
            path = "users/$uid/matches"
            val snapshot = firestore.collection("users").document(uid).collection("matches").get().await()
            val list = snapshot.toObjects(
                CloudMatchRecord::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}
