package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.reportFirestoreStreamError
import com.example.data.remote.vibeoFirestore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

enum class FollowActionOutcome {
    FOLLOWED,
    UNFOLLOWED,
    REQUEST_SENT,
    NO_OP
}

class FollowRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore = appContext.vibeoFirestore(),
    private val safetyRepository: SafetyModerationRepository = SafetyModerationRepository(appContext, db)
) {
    companion object {
        private const val TAG = "FollowRepository"
    }

    private val auth = Firebase.auth

    private fun observeEdgeSide(uid: String, field: String, limit: Long, pathTag: String): Flow<Pair<Set<String>, Set<String>>> =
        db.collection("shared_follows")
            .whereEqualTo(field, uid)
            .limit(limit)
            .snapshots()
            .map { extractEdges(it.documents) }
            .catch { error ->
                reportFirestoreStreamError(error, uid, auth.currentUser?.uid, OperationType.LIST, pathTag)
                emit(emptySet<String>() to emptySet())
            }

    fun observeFollowEdges(limit: Long = 100L): Flow<Pair<Set<String>, Set<String>>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptySet<String>() to emptySet())
            return@flow
        }
        val bounded = limit.coerceIn(1L, 120L)
        combine(
            observeEdgeSide(uid, "followerUid", bounded, "shared_follows:outgoing"),
            observeEdgeSide(uid, "targetUid", bounded, "shared_follows:incoming")
        ) { outPair, inPair ->
            (outPair.first + inPair.first) to (outPair.second + inPair.second)
        }.collect { emit(it) }
    }

    private fun extractEdges(docs: List<DocumentSnapshot>): Pair<Set<String>, Set<String>> {
        val active = mutableSetOf<String>()
        val removed = mutableSetOf<String>()
        docs.forEach { doc ->
            val f = (doc.getString("followerUsername") ?: "").trim().removePrefix("@").lowercase()
            val t = (doc.getString("targetUsername") ?: "").trim().removePrefix("@").lowercase()
            val isActive = doc.getBoolean("isFollowing") ?: doc.getBoolean("active") ?: true
            if (f.isNotBlank() && t.isNotBlank()) {
                if (isActive) active.add("$f->$t") else removed.add("$f->$t")
            }
        }
        return active.toSet() to removed.toSet()
    }

    /**
     * Rule-compliant follow/unfollow edge setter.
     * - Resolves `targetUid` & `isPrivateAccount` from `directory_profiles/{cleanTarget}` if not supplied.
     * - When following a private account, automatically routes to `SafetyModerationRepository.sendFollowRequest`.
     * - Matches `isValidFollowEdge` in `firestore.rules` (includes `targetUid` and forbids self-follow).
     */
    suspend fun setFollowEdge(
        followerUsername: String,
        targetUsername: String,
        active: Boolean,
        targetUid: String = "",
        requesterAvatar: String = ""
    ): Result<FollowActionOutcome> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        val cleanFollower = followerUsername.trim().removePrefix("@").lowercase()
        val cleanTarget = targetUsername.trim().removePrefix("@").lowercase()
        if (cleanFollower.isBlank() || cleanTarget.isBlank() || cleanFollower == cleanTarget) {
            return Result.success(FollowActionOutcome.NO_OP)
        }

        var resolvedTargetUid = targetUid.trim()
        var targetIsPrivate = false
        try {
            val dirDoc = db.collection("directory_profiles").document(cleanTarget).get().await()
            if (dirDoc.exists()) {
                if (resolvedTargetUid.isBlank()) {
                    resolvedTargetUid = dirDoc.getString("userId").orEmpty().trim()
                }
                targetIsPrivate = dirDoc.getBoolean("isPrivateAccount") == true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Directory lookup failed for @$cleanTarget: ${e.message}")
        }

        if (resolvedTargetUid.isBlank() || resolvedTargetUid == uid) {
            return Result.success(FollowActionOutcome.NO_OP)
        }

        // Private account enforcement: send follow request instead of direct follow edge
        if (active && targetIsPrivate) {
            return safetyRepository.sendFollowRequest(
                targetUid = resolvedTargetUid,
                targetUsername = cleanTarget,
                requesterUsername = cleanFollower,
                requesterAvatar = requesterAvatar
            ).map { FollowActionOutcome.REQUEST_SENT }
        }

        val docId = "${uid}_${resolvedTargetUid}"
        return try {
            if (!active) {
                // Clean up canonical and legacy follow edge IDs safely
                runCatching { db.collection("shared_follows").document(docId).delete().await() }
                runCatching { db.collection("shared_follows").document("${uid}__${resolvedTargetUid}").delete().await() }
                runCatching { db.collection("shared_follows").document("${uid}__${cleanTarget}").delete().await() }
                runCatching { db.collection("follow_requests").document("${uid}_${resolvedTargetUid}").delete().await() }
                Result.success(FollowActionOutcome.UNFOLLOWED)
            } else {
                db.collection("shared_follows").document(docId).set(
                    mapOf(
                        "followerUid" to uid,
                        "targetUid" to resolvedTargetUid,
                        "followerUsername" to cleanFollower.take(60),
                        "targetUsername" to cleanTarget.take(60),
                        "isFollowing" to true,
                        "updatedAtMs" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(FollowActionOutcome.FOLLOWED)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "shared_follows/$docId")
            Result.failure(e)
        }
    }
}
