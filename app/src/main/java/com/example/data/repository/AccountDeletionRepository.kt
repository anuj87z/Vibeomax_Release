package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.VibeoLocalDatabase
import com.example.data.model.CrossAccountDirectoryStore
import com.example.data.remote.vibeoFirestore
import com.example.security.SecurityHelpers
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed class AccountDeletionResult {
    data class Success(
        val deletedDocumentsCount: Int,
        val anonymizedMessagesCount: Int
    ) : AccountDeletionResult()

    data object RequiresReauthentication : AccountDeletionResult()
    data class Failure(val message: String) : AccountDeletionResult()
}

class AccountDeletionRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore = appContext.vibeoFirestore(),
    private val auth: FirebaseAuth = com.google.firebase.Firebase.auth,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance(),
    private val localDb: VibeoLocalDatabase = VibeoLocalDatabase.getInstance(appContext)
) {
    suspend fun deleteCurrentAccount(username: String): AccountDeletionResult = withContext(Dispatchers.IO) {
        val user = auth.currentUser
            ?: return@withContext AccountDeletionResult.Failure("No signed-in account found.")
        val uid = user.uid
        val cleanHandle = username.trim().removePrefix("@").lowercase()

        var deletedDocs = 0
        var anonymizedMessages = 0

        try {
            val sentMessages = db.collection("shared_messages")
                .whereArrayContains("participantUids", uid)
                .get()
                .await()
            val toAnonymize = sentMessages.documents.filter { it.getString("senderId") == uid }
            for (chunk in toAnonymize.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "senderName" to "Deleted User",
                            "senderUsername" to "deleted_user",
                            "isAnonymized" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
                anonymizedMessages += chunk.size
            }

            val topLevelOwnedSpecs = listOf(
                "shared_posts" to "userId",
                "shared_stories" to "userId",
                "shared_comments" to "userId",
                "shared_follows" to "followerUid",
                "shared_follows" to "targetUid",
                "follow_requests" to "requesterUid",
                "follow_requests" to "targetUid",
                "shared_media" to "uploaderUid",
                "shared_notifications" to "targetUid",
                "shared_notifications" to "actorUid",
                "shared_visitors" to "targetUid",
                "shared_visitors" to "visitorUid"
            )
            for ((col, field) in topLevelOwnedSpecs) {
                deletedDocs += deleteQueryResults(db.collection(col).whereEqualTo(field, uid))
            }

            val userDoc = db.collection("users").document(uid)
            for (sub in listOf("posts", "stories", "comments", "messages", "taste_profile", "fcm_tokens", "blocked_users", "restricted_users")) {
                deletedDocs += deleteQueryResults(userDoc.collection(sub))
            }

            // Step 4: Delete public directory profile & root user document
            if (cleanHandle.isNotBlank()) {
                try {
                    db.collection("directory_profiles").document(cleanHandle).delete().await()
                    deletedDocs += 1
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Directory profile cleanup failed: ${e.javaClass.simpleName}")
                }
            }
            try {
                userDoc.delete().await()
                deletedDocs += 1
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Root user document cleanup failed: ${e.javaClass.simpleName}")
            }

            // Step 5: Best-effort recursive cleanup of all owned Firebase Storage directories (including private_media)
            deleteStorageFolder("posts/$uid")
            deleteStorageFolder("stories/$uid")
            deleteStorageFolder("avatars/$uid")
            deleteStorageFolder("private_media/$uid")

            // Step 6: Delete Firebase Auth user (truthfully surfaces recent-login requirement!)
            try {
                user.delete().await()
            } catch (reauth: FirebaseAuthRecentLoginRequiredException) {
                Log.w(TAG, "Account deletion requires recent authentication before Auth record removal")
                return@withContext AccountDeletionResult.RequiresReauthentication
            }

            // Step 7: Wipe local caches & secure preferences atomically
            withContext(NonCancellable) {
                localDb.postDao().clearAllPosts()
                localDb.messageDao().clearAllMessages()
                localDb.pendingOfflineActionDao().clearAll()
                localDb.creatorDraftDao().clearAll()
                try {
                    SecurityHelpers.getEncryptedPrefs(appContext, "vibeo_secure_session").edit().clear().apply()
                } catch (e: Exception) {
                    Log.w(TAG, "Secure session prefs clear failed: ${e.javaClass.simpleName}")
                }
                if (cleanHandle.isNotBlank()) {
                    CrossAccountDirectoryStore.markAccountDeletedLocally(appContext, cleanHandle)
                }
                auth.signOut()
            }

            AccountDeletionResult.Success(
                deletedDocumentsCount = deletedDocs,
                anonymizedMessagesCount = anonymizedMessages
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Account deletion failed: ${e.message}", e)
            AccountDeletionResult.Failure(e.message ?: "Account deletion failed. Please try again.")
        }
    }

    private suspend fun deleteQueryResults(query: com.google.firebase.firestore.Query): Int {
        var count = 0
        try {
            val snap = query.get().await()
            for (chunk in snap.documents.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
                count += chunk.size
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Partial query cleanup error: ${e.message}")
        }
        return count
    }

    private suspend fun deleteStorageFolder(path: String) {
        try {
            val listResult = storage.reference.child(path).listAll().await()
            listResult.items.forEach { item ->
                try {
                    item.delete().await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Storage item delete skipped: ${e.javaClass.simpleName}")
                }
            }
            listResult.prefixes.forEach { prefix ->
                deleteStorageFolder(prefix.path.removePrefix("/"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Storage folder cleanup skipped: ${e.javaClass.simpleName}")
        }
    }

    companion object {
        private const val TAG = "AccountDeletionRepo"
    }
}
