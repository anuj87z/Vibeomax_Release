package com.example.data.repository

import android.content.Context
import com.example.data.model.PostItem
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.reportFirestoreStreamError
import com.example.data.remote.vibeoFirestore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ReelsRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore = appContext.vibeoFirestore()
) {
    private val auth = Firebase.auth

    fun observeReels(limit: Long = 20L): Flow<List<PostItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        db.collection("shared_posts")
            .whereEqualTo("isPrivateAuthor", false)
            .whereIn("mediaType", listOf("REEL", "VIDEO"))
            .limit(limit.coerceIn(1L, 40L))
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                reportFirestoreStreamError(error, uid, auth.currentUser?.uid, OperationType.LIST, "shared_posts")
                emit(emptyList())
            }
            .collect { emit(it) }
    }

    suspend fun loadReelsPage(pageSize: Long = 15L, lastSnapshot: DocumentSnapshot? = null): Result<PaginatedPostsResult> {
        auth.currentUser?.uid ?: return Result.success(PaginatedPostsResult(emptyList(), null, false))
        return try {
            val bounded = pageSize.coerceIn(1L, 30L)
            var query: Query = db.collection("shared_posts")
                .whereEqualTo("isPrivateAuthor", false)
                .whereIn("mediaType", listOf("REEL", "VIDEO"))
                .limit(bounded)
            if (lastSnapshot != null) {
                query = query.startAfter(lastSnapshot)
            }
            val snap = query.get().await()
            val list = snap.toObjects(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(PaginatedPostsResult(list, snap.documents.lastOrNull(), snap.size() >= bounded.toInt()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "shared_posts")
            Result.failure(e)
        }
    }
}
