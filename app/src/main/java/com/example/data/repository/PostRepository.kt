package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.PostItem
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.reportFirestoreStreamError
import com.example.data.remote.vibeoFirestore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class PaginatedPostsResult(
    val posts: List<PostItem>,
    val lastSnapshot: DocumentSnapshot?,
    val hasMore: Boolean
)

class PostRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore = appContext.vibeoFirestore()
) {
    private val auth = Firebase.auth

    private fun observePostQuery(
        expectedUid: String,
        pathTag: String,
        queryBuilder: () -> Query
    ): Flow<List<PostItem>> = queryBuilder()
        .snapshots()
        .map { snapshot ->
            snapshot.toObjects(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
        .catch { error ->
            reportFirestoreStreamError(error, expectedUid, auth.currentUser?.uid, OperationType.LIST, pathTag)
            emit(emptyList())
        }

    fun observeRecentPosts(limit: Long = 30L): Flow<List<PostItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        observePostQuery(uid, "shared_posts") {
            db.collection("shared_posts")
                .whereEqualTo("isPrivateAuthor", false)
                .limit(limit.coerceIn(1L, 60L))
        }.collect { emit(it) }
    }

    suspend fun loadPostsPage(
        pageSize: Long = 20L,
        lastVisible: DocumentSnapshot? = null
    ): Result<PaginatedPostsResult> {
        auth.currentUser?.uid
            ?: return Result.success(PaginatedPostsResult(emptyList(), null, false))
        return try {
            val bounded = pageSize.coerceIn(1L, 40L)
            var query: Query = db.collection("shared_posts")
                .whereEqualTo("isPrivateAuthor", false)
                .limit(bounded)
            if (lastVisible != null) {
                query = query.startAfter(lastVisible)
            }
            val snap = query.get().await()
            val list = snap.toObjects(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            Result.success(
                PaginatedPostsResult(
                    posts = list,
                    lastSnapshot = snap.documents.lastOrNull(),
                    hasMore = snap.size() >= bounded.toInt()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "shared_posts")
            Result.failure(e)
        }
    }

    fun observeFollowedCreatorsPosts(followedUids: List<String>, limit: Long = 30L): Flow<List<PostItem>> = flow {
        val uid = auth.currentUser?.uid
        val targetUids = followedUids.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(10)
        if (uid.isNullOrBlank() || targetUids.isEmpty()) {
            emit(emptyList())
            return@flow
        }
        observePostQuery(uid, "shared_posts:followed") {
            db.collection("shared_posts")
                .whereIn("userId", targetUids)
                .limit(limit.coerceIn(1L, 60L))
        }.collect { emit(it) }
    }

    fun observeOwnPosts(limit: Long = 30L): Flow<List<PostItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        observePostQuery(uid, "shared_posts:own") {
            db.collection("shared_posts")
                .whereEqualTo("userId", uid)
                .limit(limit.coerceIn(1L, 60L))
        }.collect { emit(it) }
    }

    suspend fun publishPost(post: PostItem): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required to publish to cloud"))
        val safePost = post.copy(
            userId = uid,
            likesCount = 0L,
            commentsCount = 0L,
            viewsCount = 0L,
            giftStarsCount = 0L,
            isSpotlightBoosted = false,
            guaranteedReachTarget = 0,
            isCreatorVerified = false
        )
        return try {
            val payload = safePost.toCreateMap()
            val batch = db.batch()
            batch.set(db.collection("shared_posts").document(safePost.id), payload)
            batch.set(db.collection("users").document(uid).collection("posts").document(safePost.id), payload)
            batch.commit().await()
            Result.success(safePost.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shared_posts/${safePost.id}")
            Result.failure(e)
        }
    }

    suspend fun updatePostOwnerMetadata(postId: String, fields: Map<String, Any>): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        val allowedKeys = setOf(
            "caption", "location", "isPinned", "taggedUsers", "collaboratorUsername",
            "exploreCategory", "aiTags", "aiMood", "aiMusicVibe", "districtOrTehsil",
            "radiusKm", "creatorUpiId", "creatorAvatar", "isPrivateAuthor"
        )
        val sanitized = fields.filterKeys { it in allowedKeys } + ("updatedAt" to FieldValue.serverTimestamp())
        return try {
            db.collection("shared_posts").document(postId).update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_posts/$postId")
            Result.failure(e)
        }
    }

    /**
     * Atomic Like/Unlike backed by /shared_posts/{postId}/likes/{uid} + single-step likesCount delta.
     * Prevents duplicate likes and arbitrary counter manipulation.
     */
    suspend fun toggleLikeTransactional(postId: String, actorKey: String, nowLiked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        val postRef = db.collection("shared_posts").document(postId)
        val likeRef = postRef.collection("likes").document(uid)
        return try {
            val existingLike = likeRef.get().await().exists()
            if (nowLiked && existingLike) return Result.success(Unit)
            if (!nowLiked && !existingLike) return Result.success(Unit)

            val batch = db.batch()
            if (nowLiked) {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.delete(likeRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, postRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleSave(postId: String, nowSaved: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        val saveRef = db.collection("shared_posts").document(postId)
            .collection("saves").document(uid)
        return try {
            if (nowSaved) {
                saveRef.set(
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                saveRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, saveRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordUniqueView(postId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.success(Unit)
        val postRef = db.collection("shared_posts").document(postId)
        val viewRef = postRef.collection("views").document(uid)
        return try {
            if (viewRef.get().await().exists()) return Result.success(Unit)
            val batch = db.batch()
            batch.set(
                viewRef,
                mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "viewsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("PostRepository", "View tracking skipped for $postId: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun deletePost(
        postId: String,
        mediaUrlsHint: String = "",
        thumbnailUrlHint: String = "",
        voiceoverUrlHint: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        return try {
            val docRef = db.collection("shared_posts").document(postId)
            val urlsToDelete = mutableSetOf<String>()
            mediaUrlsHint.split("|", ",").map { it.trim() }.filter { it.isNotBlank() }.forEach { urlsToDelete.add(it) }
            if (thumbnailUrlHint.isNotBlank()) urlsToDelete.add(thumbnailUrlHint.trim())
            if (voiceoverUrlHint.isNotBlank()) urlsToDelete.add(voiceoverUrlHint.trim())
            if (urlsToDelete.isEmpty()) {
                try {
                    val snap = docRef.get().await()
                    val rawMedia = snap.getString("mediaUrls").orEmpty()
                    rawMedia.split("|", ",").map { it.trim() }.filter { it.isNotBlank() }.forEach { urlsToDelete.add(it) }
                    snap.getString("thumbnailUrl")?.takeIf { it.isNotBlank() }?.let { urlsToDelete.add(it.trim()) }
                    snap.getString("voiceoverAudioUrl")?.takeIf { it.isNotBlank() }?.let { urlsToDelete.add(it.trim()) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Proceed with Firestore document deletion even if pre-read fails
                }
            }

            val batch = db.batch()
            batch.delete(docRef)
            batch.delete(db.collection("users").document(uid).collection("posts").document(postId))
            batch.commit().await()

            if (urlsToDelete.isNotEmpty()) {
                val mediaRepo = MediaRepository(appContext, db)
                urlsToDelete.forEach { url ->
                    mediaRepo.deleteMediaByUrl(url)
                    mediaRepo.deleteMediaRecordByUrl(url)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "shared_posts/$postId")
            Result.failure(e)
        }
    }
}
