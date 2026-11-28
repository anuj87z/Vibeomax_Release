package com.example.data.repository

import android.content.Context
import com.example.data.model.LiveOtaConfig
import com.example.data.model.UserProfile
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.reportFirestoreStreamError
import com.example.data.remote.unwrapFirestoreOrRethrowCancel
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

class UserRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore = appContext.vibeoFirestore()
) {
    private val auth = Firebase.auth

    private fun parseDirectoryDoc(doc: DocumentSnapshot): UserProfile? {
        if (doc.id == "__vibeo_global_ota_config__") return null
        val uname = (doc.getString("username") ?: doc.id).trim().removePrefix("@").lowercase()
        if (uname.isBlank() || uname == "vibeo_user") return null
        return doc.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.copy(id = "id_$uname", username = uname)
    }

    fun observeDirectoryProfiles(limit: Long = 25L): Flow<List<UserProfile>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        db.collection("directory_profiles")
            .limit(limit.coerceIn(1L, 25L))
            .snapshots()
            .map { snapshot -> snapshot.documents.mapNotNull(::parseDirectoryDoc) }
            .catch { error ->
                reportFirestoreStreamError(error, uid, auth.currentUser?.uid, OperationType.LIST, "directory_profiles")
                emit(emptyList())
            }
            .collect { emit(it) }
    }

    fun observeGlobalOtaConfig(): Flow<LiveOtaConfig?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(null)
            return@flow
        }
        db.collection("app_config")
            .document("ota_release")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    val data = snap.data.orEmpty()
                    val otaVer = (data["otaVersion"] as? String).orEmpty()
                    if (LiveOtaConfig.isCompatibleOtaPayload(otaVer)) LiveOtaConfig.fromMap(data) else null
                } else null
            }
            .catch { error ->
                error.unwrapFirestoreOrRethrowCancel()
                emit(null)
            }
            .collect { emit(it) }
    }

    private fun sanitizeHandleId(raw: String): String =
        raw.trim().removePrefix("@").lowercase()
            .replace(Regex("[^a-z0-9_\\-.]"), "_")
            .trim('_')
            .take(60)

    suspend fun getProfileByUsername(rawUsername: String): Result<UserProfile?> {
        val clean = sanitizeHandleId(rawUsername)
        if (clean.isBlank()) return Result.success(null)
        return try {
            val doc = db.collection("directory_profiles").document(clean).get().await()
            val parsed = if (doc.exists()) {
                doc.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.copy(id = "id_$clean", username = clean)
            } else null
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "directory_profiles/$clean")
            Result.failure(e)
        }
    }

    suspend fun searchDirectoryByPrefix(prefix: String, limit: Long = 20L): Result<List<UserProfile>> {
        auth.currentUser?.uid ?: return Result.success(emptyList())
        val clean = sanitizeHandleId(prefix)
        if (clean.isBlank()) return Result.success(emptyList())
        return try {
            val snapshot = db.collection("directory_profiles")
                .orderBy("username")
                .startAt(clean)
                .endAt(clean + "\uf8ff")
                .limit(limit.coerceIn(1L, 25L))
                .get()
                .await()
            Result.success(snapshot.documents.mapNotNull(::parseDirectoryDoc))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "directory_profiles")
            Result.failure(e)
        }
    }

    suspend fun syncOwnProfile(profile: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required to sync cloud profile"))
        val cleanHandle = sanitizeHandleId(profile.username)
        if (cleanHandle.isBlank() || cleanHandle == "vibeo_user" || cleanHandle == "__vibeo_global_ota_config__") {
            return Result.success(Unit)
        }
        return try {
            val cleanProfile = profile.copy(userId = uid, username = cleanHandle)
            val userDocRef = db.collection("users").document(uid)
            val existingUserSnap = userDocRef.get().await()
            if (!existingUserSnap.exists()) {
                userDocRef.set(cleanProfile.toCreateMap()).await()
            } else {
                userDocRef.update(cleanProfile.toUpdateMap()).await()
            }

            val dirDocRef = db.collection("directory_profiles").document(cleanHandle)
            val existingDirSnap = dirDocRef.get().await()
            if (!existingDirSnap.exists()) {
                dirDocRef.set(cleanProfile.toDirectoryCreateMap()).await()
            } else if (existingDirSnap.getString("userId") == uid) {
                dirDocRef.update(cleanProfile.toDirectoryUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun recordProfileVisit(
        visitor: UserProfile,
        targetUsername: String,
        targetUid: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val cleanTarget = targetUsername.trim().removePrefix("@").lowercase()
        if (cleanTarget.isBlank() || visitor.username.equals(cleanTarget, ignoreCase = true)) {
            return Result.success(Unit)
        }
        return try {
            val visitId = "visit_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            db.collection("shared_visitors").document(visitId).set(
                mapOf(
                    "visitorUid" to uid,
                    "visitorUsername" to visitor.username.take(50),
                    "visitorFullName" to visitor.fullName.take(80),
                    "visitorAvatar" to visitor.avatarUrl.take(1000),
                    "targetUid" to targetUid.take(128),
                    "targetUsername" to cleanTarget.take(50),
                    "actionNote" to "Viewed your profile & Vibe Aura",
                    "visitedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
