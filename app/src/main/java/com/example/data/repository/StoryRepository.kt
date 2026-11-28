package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.StoryItem
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.reportFirestoreStreamError
import com.example.data.remote.vibeoFirestore
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

class StoryRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore = appContext.vibeoFirestore()
) {
    private val auth = Firebase.auth

    private fun observeStoryQuery(uid: String, pathTag: String, query: Query): Flow<List<StoryItem>> =
        query.snapshots()
            .map { it.toObjects(StoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                reportFirestoreStreamError(error, uid, auth.currentUser?.uid, OperationType.LIST, pathTag)
                emit(emptyList())
            }

    fun observeStories(limit: Long = 40L, followedUids: List<String> = emptyList()): Flow<List<StoryItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val bounded = limit.coerceIn(1L, 60L)
        val publicFlow = observeStoryQuery(
            uid,
            "shared_stories:public",
            db.collection("shared_stories")
                .whereEqualTo("isPrivateAuthor", false)
                .whereEqualTo("isCloseFriends", false)
                .limit(bounded)
        )
        val targetFollowed = followedUids.map { it.trim() }.filter { it.isNotBlank() && it != uid }.distinct().take(10)
        val followedFlow: Flow<List<StoryItem>> = if (targetFollowed.isEmpty()) {
            flowOf(emptyList())
        } else {
            observeStoryQuery(
                uid,
                "shared_stories:followed",
                db.collection("shared_stories")
                    .whereIn("userId", targetFollowed)
                    .whereEqualTo("isCloseFriends", false)
                    .limit(30L)
            )
        }
        val closeFriendsFlow = observeStoryQuery(
            uid,
            "shared_stories:close_friends",
            db.collection("shared_stories")
                .whereArrayContains("allowedViewerUids", uid)
                .limit(30L)
        )
        val ownFlow = observeStoryQuery(
            uid,
            "shared_stories:own",
            db.collection("shared_stories")
                .whereEqualTo("userId", uid)
                .limit(30L)
        )

        combine(publicFlow, followedFlow, closeFriendsFlow, ownFlow) { pub, followed, cf, own ->
            val nowMs = System.currentTimeMillis()
            (own + cf + followed + pub)
                .distinctBy { it.id }
                .filter { !it.isExpired(nowMs) }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }.collect { emit(it) }
    }

    suspend fun publishStory(story: StoryItem): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required to publish story"))
        val expiresAt = story.expiresAt ?: Timestamp(Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L))
        val safeStory = story.copy(
            userId = uid,
            expiresAt = expiresAt,
            pollVotesA = 0,
            pollVotesB = 0,
            totalGiftStars = 0L
        )
        return try {
            val payload = safeStory.toCreateMap()
            val batch = db.batch()
            batch.set(db.collection("shared_stories").document(safeStory.id), payload)
            batch.set(db.collection("users").document(uid).collection("stories").document(safeStory.id), payload)
            batch.commit().await()
            Result.success(safeStory.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shared_stories/${safeStory.id}")
            Result.failure(e)
        }
    }

    /**
     * Atomic single-vote poll action backed by /shared_stories/{storyId}/poll_votes/{uid}.
     */
    suspend fun voteStoryPoll(storyId: String, option: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val normalized = option.trim().uppercase()
        if (normalized != "A" && normalized != "B") {
            return Result.failure(IllegalArgumentException("Invalid poll option"))
        }
        val storyRef = db.collection("shared_stories").document(storyId)
        val voteRef = storyRef.collection("poll_votes").document(uid)
        val fieldName = if (normalized == "A") "pollVotesA" else "pollVotesB"
        return try {
            if (voteRef.get().await().exists()) {
                return Result.failure(IllegalStateException("You have already voted on this poll."))
            }
            val batch = db.batch()
            batch.set(
                voteRef,
                mapOf(
                    "userId" to uid,
                    "option" to normalized,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                storyRef,
                mapOf(
                    fieldName to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_stories/$storyId")
            Result.failure(e)
        }
    }

    suspend fun markStoryViewed(storyId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val viewRef = db.collection("shared_stories").document(storyId)
            .collection("views").document(uid)
        return try {
            if (!viewRef.get().await().exists()) {
                viewRef.set(
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("StoryRepository", "Story view tracking skipped for $storyId: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun toggleStoryLike(storyId: String, nowLiked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val likeRef = db.collection("shared_stories").document(storyId)
            .collection("likes").document(uid)
        return try {
            if (nowLiked) {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                likeRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, likeRef.path)
            Result.failure(e)
        }
    }

    suspend fun promoteToHighlight(storyId: String, highlightTitle: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            db.collection("shared_stories").document(storyId).update(
                mapOf(
                    "isHighlight" to true,
                    "highlightTitle" to highlightTitle.trim().take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_stories/$storyId")
            Result.failure(e)
        }
    }

    suspend fun deleteStory(storyId: String, mediaUrlHint: String = ""): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        return try {
            val docRef = db.collection("shared_stories").document(storyId)
            val existingMediaUrl = mediaUrlHint.ifBlank {
                try {
                    docRef.get().await().getString("mediaUrl").orEmpty()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    ""
                }
            }
            val batch = db.batch()
            batch.delete(docRef)
            batch.delete(db.collection("users").document(uid).collection("stories").document(storyId))
            batch.commit().await()
            if (existingMediaUrl.isNotBlank()) {
                val mediaRepo = MediaRepository(appContext, db)
                mediaRepo.deleteMediaByUrl(existingMediaUrl)
                mediaRepo.deleteMediaRecordByUrl(existingMediaUrl)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "shared_stories/$storyId")
            Result.failure(e)
        }
    }
}
