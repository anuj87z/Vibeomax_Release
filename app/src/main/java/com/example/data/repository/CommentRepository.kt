package com.example.data.repository

import android.content.Context
import com.example.data.model.CommentItem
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CommentRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore = appContext.vibeoFirestore()
) {
    private val auth = Firebase.auth

    fun observeSharedComments(limit: Long = 50L): Flow<List<CommentItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        db.collection("shared_comments")
            .whereEqualTo("isPrivatePost", false)
            .limit(limit.coerceIn(1L, 80L))
            .snapshots()
            .map { snap -> snap.toObjects(CommentItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                reportFirestoreStreamError(error, uid, auth.currentUser?.uid, OperationType.LIST, "shared_comments")
                emit(emptyList())
            }
            .collect { emit(it) }
    }

    fun observeCommentsForPost(postId: String, limit: Long = 60L): Flow<List<CommentItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || postId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        db.collection("shared_comments")
            .whereEqualTo("postId", postId)
            .limit(limit.coerceIn(1L, 80L))
            .snapshots()
            .map { snap -> snap.toObjects(CommentItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                reportFirestoreStreamError(error, uid, auth.currentUser?.uid, OperationType.LIST, "shared_comments:$postId")
                emit(emptyList())
            }
            .collect { emit(it) }
    }

    suspend fun addComment(
        postId: String,
        authorUsername: String,
        authorAvatar: String,
        content: String,
        replyToUsername: String = "",
        isPrivatePost: Boolean = false
    ): Result<CommentItem> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required to comment"))
        val cleanContent = content.trim().take(1000)
        if (cleanContent.isEmpty()) {
            return Result.failure(IllegalArgumentException("Comment cannot be empty"))
        }
        val effectivePrivatePost = isPrivatePost || try {
            db.collection("shared_posts").document(postId).get().await()
                .getBoolean("isPrivateAuthor") == true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        val commentId = "comment_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val comment = CommentItem(
            id = commentId,
            userId = uid,
            postId = postId,
            authorUsername = authorUsername.take(50),
            authorAvatar = authorAvatar.take(1000),
            content = cleanContent,
            likesCount = 0L,
            isLiked = false,
            isPinned = false,
            isPrivatePost = effectivePrivatePost,
            replyToUsername = replyToUsername.take(50)
        )
        return try {
            val payload = comment.toCreateMap()
            val batch = db.batch()
            batch.set(db.collection("shared_comments").document(commentId), payload)
            batch.set(db.collection("users").document(uid).collection("comments").document(commentId), payload)
            batch.update(
                db.collection("shared_posts").document(postId),
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(comment)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shared_comments/$commentId")
            Result.failure(e)
        }
    }

    suspend fun toggleCommentLike(commentId: String, nowLiked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        val commentRef = db.collection("shared_comments").document(commentId)
        val likeRef = commentRef.collection("likes").document(uid)
        return try {
            val exists = likeRef.get().await().exists()
            if (nowLiked && exists) return Result.success(Unit)
            if (!nowLiked && !exists) return Result.success(Unit)

            val batch = db.batch()
            if (nowLiked) {
                batch.set(likeRef, mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp()))
                batch.update(
                    commentRef,
                    mapOf("likesCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                )
            } else {
                batch.delete(likeRef)
                batch.update(
                    commentRef,
                    mapOf("likesCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, commentRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleCommentPin(commentId: String, isPinned: Boolean): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        return try {
            db.collection("shared_comments").document(commentId).update(
                mapOf(
                    "isPinned" to isPinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_comments/$commentId")
            Result.failure(e)
        }
    }

    suspend fun deleteComment(commentId: String, postId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        return try {
            val batch = db.batch()
            batch.delete(db.collection("shared_comments").document(commentId))
            batch.delete(db.collection("users").document(uid).collection("comments").document(commentId))
            batch.update(
                db.collection("shared_posts").document(postId),
                mapOf(
                    "commentsCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "shared_comments/$commentId")
            Result.failure(e)
        }
    }
}
