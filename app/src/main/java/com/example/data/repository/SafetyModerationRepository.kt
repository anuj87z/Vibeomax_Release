package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.BlockedUserItem
import com.example.data.model.FollowRequestItem
import com.example.data.remote.vibeoFirestore
import com.example.security.SecurityHelpers
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class SafetyModerationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(
        appContext: Context,
        db: FirebaseFirestore = appContext.vibeoFirestore(),
        auth: FirebaseAuth = Firebase.auth
    ) : this(db, auth)
    private val recentReportTimestamps = ConcurrentHashMap<String, Long>()

    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Authentication required for safety & privacy actions.")

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetUid: String = "",
        targetUsername: String = "",
        reporterUsername: String = "",
        reason: String,
        details: String = ""
    ): Result<String> {
        return try {
            val uid = requireUid()
            val validType = targetType.trim().uppercase()
            require(validType in VALID_TARGET_TYPES) { "Invalid report target type: $validType" }

            val validReason = reason.trim().uppercase()
            require(validReason in VALID_REASONS) { "Invalid report reason: $validReason" }

            val cleanTargetId = SecurityHelpers.sanitizeId(targetId)
            require(cleanTargetId.isNotBlank()) { "Target ID is required." }

            val dedupKey = "$uid:$validType:$cleanTargetId"
            val nowMs = System.currentTimeMillis()
            val lastSent = recentReportTimestamps[dedupKey] ?: 0L
            if (nowMs - lastSent < REPORT_COOLDOWN_MS) {
                return Result.failure(IllegalStateException("You already reported this item recently."))
            }

            val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val payload = mapOf<String, Any?>(
                "reporterUid" to uid,
                "reporterUsername" to reporterUsername.trim().removePrefix("@").take(60),
                "targetType" to validType,
                "targetId" to cleanTargetId.take(128),
                "targetUid" to targetUid.trim().take(128),
                "targetUsername" to targetUsername.trim().removePrefix("@").take(60),
                "reason" to validReason,
                "details" to details.trim().take(1000),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }.mapValues { it.value!! }

            db.collection("reports").document(reportId).set(payload).await()
            recentReportTimestamps[dedupKey] = nowMs
            Result.success(reportId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "submitReport failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun blockUser(
        targetUid: String,
        targetUsername: String,
        reason: String = ""
    ): Result<Unit> = try {
        val uid = requireUid()
        val cleanTargetUid = SecurityHelpers.sanitizeId(targetUid)
        require(cleanTargetUid.isNotBlank() && cleanTargetUid != uid) {
            "Cannot block invalid or own user ID."
        }

        val payload = mapOf(
            "targetUid" to cleanTargetUid,
            "targetUsername" to targetUsername.trim().removePrefix("@").lowercase().take(60),
            "reason" to reason.trim().take(200),
            "createdAt" to FieldValue.serverTimestamp()
        )
        val batch = db.batch()
        batch.set(
            db.collection("users").document(uid).collection("blocked_users").document(cleanTargetUid),
            payload
        )
        batch.delete(db.collection("shared_follows").document("${uid}_${cleanTargetUid}"))
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "blockUser failed: ${e.message}")
        Result.failure(e)
    }

    suspend fun unblockUser(targetUid: String): Result<Unit> = try {
        val uid = requireUid()
        val cleanTargetUid = SecurityHelpers.sanitizeId(targetUid)
        require(cleanTargetUid.isNotBlank()) { "Invalid target UID." }
        db.collection("users").document(uid)
            .collection("blocked_users").document(cleanTargetUid)
            .delete()
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "unblockUser failed: ${e.message}")
        Result.failure(e)
    }

    suspend fun restrictUser(targetUid: String, targetUsername: String): Result<Unit> = try {
        val uid = requireUid()
        val cleanTargetUid = SecurityHelpers.sanitizeId(targetUid)
        require(cleanTargetUid.isNotBlank() && cleanTargetUid != uid) {
            "Cannot restrict invalid or own user ID."
        }
        val payload = mapOf(
            "targetUid" to cleanTargetUid,
            "targetUsername" to targetUsername.trim().removePrefix("@").lowercase().take(60),
            "reason" to "Restricted",
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid)
            .collection("restricted_users").document(cleanTargetUid)
            .set(payload)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "restrictUser failed: ${e.message}")
        Result.failure(e)
    }

    suspend fun unrestrictUser(targetUid: String): Result<Unit> = try {
        val uid = requireUid()
        val cleanTargetUid = SecurityHelpers.sanitizeId(targetUid)
        db.collection("users").document(uid)
            .collection("restricted_users").document(cleanTargetUid)
            .delete()
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "unrestrictUser failed: ${e.message}")
        Result.failure(e)
    }

    private fun observeUserModerationList(subcollection: String, label: String): Flow<List<BlockedUserItem>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg: ListenerRegistration = db.collection("users").document(uid)
            .collection(subcollection)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "$label error: ${err.message}")
                    return@addSnapshotListener
                }
                trySend(
                    snap?.documents.orEmpty().mapNotNull { doc ->
                        doc.toObject(BlockedUserItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                )
            }
        awaitClose { reg.remove() }
    }

    fun observeBlockedUsers(): Flow<List<BlockedUserItem>> =
        observeUserModerationList("blocked_users", "observeBlockedUsers")

    fun observeRestrictedUsers(): Flow<List<BlockedUserItem>> =
        observeUserModerationList("restricted_users", "observeRestrictedUsers")

    // -------------------------------------------------------------------------
    // 3. PRIVATE ACCOUNT FOLLOW REQUESTS
    // -------------------------------------------------------------------------
    suspend fun sendFollowRequest(
        requesterUsername: String,
        requesterAvatar: String,
        targetUid: String,
        targetUsername: String
    ): Result<Unit> = try {
        val uid = requireUid()
        val cleanTargetUid = SecurityHelpers.sanitizeId(targetUid)
        require(cleanTargetUid.isNotBlank() && cleanTargetUid != uid) { "Invalid follow target." }
        val reqId = "${uid}_${cleanTargetUid}"
        val payload = mapOf(
            "requesterUid" to uid,
            "targetUid" to cleanTargetUid,
            "requesterUsername" to requesterUsername.trim().removePrefix("@").lowercase().take(60),
            "requesterAvatar" to requesterAvatar.trim().take(1500),
            "targetUsername" to targetUsername.trim().removePrefix("@").lowercase().take(60),
            "status" to "PENDING",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("follow_requests").document(reqId).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "sendFollowRequest failed: ${e.message}")
        Result.failure(e)
    }

    suspend fun acceptFollowRequest(request: FollowRequestItem): Result<Unit> = try {
        val uid = requireUid()
        require(request.targetUid == uid) { "Only the target account owner can accept a follow request." }
        val reqId = "${request.requesterUid}_${uid}"
        val batch = db.batch()
        batch.update(
            db.collection("follow_requests").document(reqId),
            mapOf(
                "status" to "ACCEPTED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("shared_follows").document(reqId),
            mapOf(
                "followerUid" to request.requesterUid,
                "followerUsername" to request.requesterUsername.trim().removePrefix("@").lowercase().take(60),
                "targetUid" to uid,
                "targetUsername" to request.targetUsername.trim().removePrefix("@").lowercase().take(60),
                "isFollowing" to true,
                "updatedAtMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "acceptFollowRequest failed: ${e.message}")
        Result.failure(e)
    }

    suspend fun declineFollowRequest(requesterUid: String): Result<Unit> = try {
        val uid = requireUid()
        val reqId = "${SecurityHelpers.sanitizeId(requesterUid)}_${uid}"
        db.collection("follow_requests").document(reqId)
            .update(
                mapOf(
                    "status" to "DECLINED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "declineFollowRequest failed: ${e.message}")
        Result.failure(e)
    }

    fun observeIncomingFollowRequests(): Flow<List<FollowRequestItem>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = db.collection("follow_requests")
            .whereEqualTo("targetUid", uid)
            .limit(50L)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeIncomingFollowRequests error: ${err.message}")
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc ->
                        doc.toObject(FollowRequestItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                    .filter { it.status.equals("PENDING", ignoreCase = true) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    companion object {
        private const val TAG = "SafetyModerationRepo"
        private const val REPORT_COOLDOWN_MS = 60_000L
        val VALID_TARGET_TYPES = setOf("POST", "REEL", "STORY", "COMMENT", "USER", "MESSAGE")
        val VALID_REASONS = setOf(
            "SPAM", "HARASSMENT", "HATE_SPEECH", "NUDITY",
            "VIOLENCE", "SCAM_FRAUD", "IMPERSONATION", "OTHER"
        )
    }
}
