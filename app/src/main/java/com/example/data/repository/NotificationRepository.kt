package com.example.data.repository

import android.content.Context
import com.example.data.model.ActivityNotificationItem
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.reportFirestoreStreamError
import com.example.data.remote.vibeoFirestore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class NotificationRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore = appContext.vibeoFirestore()
) {
    private val auth = Firebase.auth

    fun observeMyNotifications(limit: Long = 40L): Flow<List<ActivityNotificationItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        db.collection("shared_notifications")
            .whereEqualTo("targetUid", uid)
            .limit(limit.coerceIn(1L, 60L))
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    ActivityNotificationItem(
                        id = doc.id,
                        category = doc.getString("category") ?: "Likes",
                        actorUsername = doc.getString("actorUsername") ?: return@mapNotNull null,
                        actorAvatar = doc.getString("actorAvatar") ?: "",
                        actionText = doc.getString("actionText") ?: "",
                        timeAgo = doc.getString("timeAgo") ?: "Just now",
                        postThumbnail = doc.getString("postThumbnail") ?: "",
                        isFollowingBack = doc.getBoolean("isFollowingBack") ?: false
                    )
                }
            }
            .catch { error ->
                reportFirestoreStreamError(error, uid, auth.currentUser?.uid, OperationType.LIST, "shared_notifications")
                emit(emptyList())
            }
            .collect { emit(it) }
    }

    suspend fun createNotification(
        targetUid: String,
        targetUsername: String,
        notification: ActivityNotificationItem,
        targetEntityId: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        val cleanTarget = targetUsername.trim().removePrefix("@").lowercase()
        val resolvedTargetUid = targetUid.trim()
        if (cleanTarget.isBlank() || resolvedTargetUid.isBlank() || resolvedTargetUid == uid) {
            return Result.success(Unit)
        }
        val docId = notification.id.ifBlank { "notif_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        return try {
            // Note: Do NOT store "id" field inside Firestore document to avoid @DocumentId conflicts
            db.collection("shared_notifications").document(docId).set(
                mapOf(
                    "actorUid" to uid,
                    "actorUsername" to notification.actorUsername.take(60),
                    "actorAvatar" to notification.actorAvatar.take(1500),
                    "targetUid" to resolvedTargetUid.take(128),
                    "targetUsername" to cleanTarget.take(60),
                    "category" to notification.category.take(60),
                    "actionText" to notification.actionText.take(300),
                    "timeAgo" to "Just now",
                    "postThumbnail" to notification.postThumbnail.take(1500),
                    "targetEntityId" to targetEntityId.take(128),
                    "isFollowingBack" to notification.isFollowingBack,
                    "isRead" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shared_notifications/$docId")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        if (notificationId.isBlank()) return Result.success(Unit)
        return try {
            db.collection("shared_notifications").document(notificationId).update(
                mapOf(
                    "isRead" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_notifications/$notificationId")
            Result.failure(e)
        }
    }
}
