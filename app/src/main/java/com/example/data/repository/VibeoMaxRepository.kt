package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.FirestoreOfflineCacheConfig
import com.example.data.model.ChatMessageItem
import com.example.data.model.CommentItem
import com.example.data.model.PostItem
import com.example.data.model.StoryItem
import com.example.data.model.UserProfile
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
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Primary Firestore Repository facade for Vibeo Max.
 */
class VibeoMaxRepository(private val db: FirebaseFirestore) {

    companion object {
        private const val TAG = "VibeoMaxRepository"
    }

    init {
        FirestoreOfflineCacheConfig.ensureConfigured(db)
    }

    // CRITICAL: Always initialize with R.string.firestore_database_id
    constructor(context: Context) : this(context.vibeoFirestore())

    private val auth = Firebase.auth

    private fun requireCloudUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Google Sign-In required for cloud operations")

    // 1. Observe UserProfile in real-time
    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        val safeUserId = auth.currentUser?.uid ?: return flowOf(null)
        val docRef = db.collection("users").document(safeUserId)
        return docRef.snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                reportFirestoreStreamError(error, safeUserId, auth.currentUser?.uid, OperationType.GET, docRef.path)
                emit(null)
            }
    }

    // 2. Seed creator workspace on first login if empty
    suspend fun ensureUserWorkspaceSeeded(
        userId: String,
        displayName: String?,
        email: String?,
        photoUrl: String?
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching
        val sanitizedHandle = (email?.substringBefore("@") ?: displayName ?: uid)
            .lowercase()
            .replace(Regex("[^a-z0-9_]"), "_")
            .take(24)
            .ifBlank { "vibeo_creator" }

        val initialProfile = UserProfile(
            id = uid,
            userId = uid,
            username = sanitizedHandle,
            fullName = displayName?.takeIf { it.isNotBlank() } ?: "Vibeo Creator",
            avatarUrl = photoUrl?.takeIf { it.isNotBlank() }
                ?: com.example.data.model.VibeoConstants.DEFAULT_AVATAR_URL,
            isVerified = false,
            premiumTier = "FREE"
        )

        val userDocRef = db.collection("users").document(uid)
        val snapshot = try {
            userDocRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, userDocRef.path)
            return@runCatching
        }

        if (!snapshot.exists()) {
            try {
                userDocRef.set(initialProfile.toCreateMap()).await()
                val dirRef = db.collection("directory_profiles").document(sanitizedHandle)
                if (!dirRef.get().await().exists()) {
                    dirRef.set(initialProfile.toDirectoryCreateMap()).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, userDocRef.path)
            }
        }
    }

    private suspend fun updateCurrentUserDoc(uid: String, updates: Map<String, Any>) {
        val docRef = db.collection("users").document(uid)
        try {
            docRef.update(updates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) {
                handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
        }
    }

    // 3. Update User Profile Details (and mirror public-only fields to directory_profiles)
    suspend fun updateProfileDetails(
        fullName: String,
        username: String,
        bio: String,
        category: String,
        website: String,
        avatarUrl: String,
        activeUserId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching
        val cleanHandle = username.trim().removePrefix("@").lowercase()
            .replace(Regex("[^a-z0-9_\\-.]"), "_")
            .trim('_')
            .take(50)
        val updates = mapOf(
            "fullName" to fullName.take(100),
            "username" to cleanHandle,
            "bio" to bio.take(500),
            "category" to category.take(60),
            "website" to website.take(300),
            "avatarUrl" to avatarUrl.take(1500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (cleanHandle.isNotBlank()) {
            try {
                val dirRef = db.collection("directory_profiles").document(cleanHandle)
                val existingDir = dirRef.get().await()
                if (!existingDir.exists()) {
                    dirRef.set(
                        UserProfile(
                            userId = uid,
                            username = cleanHandle,
                            fullName = fullName.take(100),
                            bio = bio.take(500),
                            category = category.take(60),
                            website = website.take(300),
                            avatarUrl = avatarUrl.take(1500)
                        ).toDirectoryCreateMap()
                    ).await()
                } else if (existingDir.getString("userId") == uid) {
                    dirRef.update(updates).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, "directory_profiles/$cleanHandle")
            }
        }
        updateCurrentUserDoc(uid, updates)
    }

    // 4. Update Liquid Glass & Saver Engine settings
    suspend fun updateLiquidGlassSettings(
        animScale: Double,
        blurRadius: Double,
        oledBlackMode: Boolean,
        dataSaverMode: Boolean,
        dataSavedMb: Double,
        activeUserId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching
        updateCurrentUserDoc(
            uid,
            mapOf(
                "animScale" to animScale.coerceIn(0.0, 2.0),
                "blurRadius" to blurRadius.coerceIn(0.0, 32.0),
                "oledBlackMode" to oledBlackMode,
                "dataSaverMode" to dataSaverMode,
                "dataSavedMb" to dataSavedMb.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
    }

    // 6. Update Close Friends list (usernames CSV + resolved UIDs list)
    suspend fun updateCloseFriends(
        closeFriendsCsv: String,
        activeUserId: String = "",
        closeFriendsUids: List<String>? = null
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching
        val updates = mutableMapOf<String, Any>(
            "closeFriendsIds" to closeFriendsCsv.take(2000),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (closeFriendsUids != null) {
            updates["closeFriendsUids"] = closeFriendsUids.distinct().take(100)
        }
        updateCurrentUserDoc(uid, updates)
    }

    // 7. Observe Posts & Reels from Global Shared Discovery (Bounded & Auth-Gated)
    fun observePosts(userId: String): Flow<List<PostItem>> {
        val uid = auth.currentUser?.uid ?: return flowOf(emptyList())
        return db.collection("shared_posts")
            .whereEqualTo("isPrivateAuthor", false)
            .limit(40L)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                reportFirestoreStreamError(error, uid, auth.currentUser?.uid, OperationType.LIST, "shared_posts")
                emit(emptyList())
            }
    }

    // 8. Create a new Post or Reel (Atomic dual write to shared_posts + users/{uid}/posts)
    suspend fun createPost(
        creatorUsername: String,
        creatorAvatar: String,
        mediaUrls: String,
        mediaType: String,
        caption: String,
        location: String,
        audioTitle: String,
        filterPreset: String,
        brightness: Double = 0.0,
        contrast: Double = 1.0,
        saturation: Double = 1.0,
        vignette: Double = 0.0,
        taggedUsers: String = "",
        exploreCategory: String = "Trending India",
        activeUserId: String = "",
        explicitPostId: String = "",
        thumbnailUrl: String = ""
    ): Result<String> = runCatching {
        val uid = requireCloudUid()
        val postId = explicitPostId.ifBlank {
            "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        }
        val post = PostItem(
            id = postId,
            userId = uid,
            creatorUsername = creatorUsername,
            creatorAvatar = creatorAvatar,
            isCreatorVerified = false,
            mediaUrls = mediaUrls,
            mediaType = mediaType,
            caption = caption,
            location = location,
            audioTitle = audioTitle,
            filterPreset = filterPreset,
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            vignette = vignette,
            likesCount = 0L,
            commentsCount = 0L,
            viewsCount = 0L,
            isLiked = false,
            isSaved = false,
            isFavoriteCreator = false,
            isFollowingCreator = false,
            isSpotlightBoosted = false,
            guaranteedReachTarget = 0,
            taggedUsers = PostItem.parseStringList(taggedUsers),
            exploreCategory = exploreCategory,
            thumbnailUrl = thumbnailUrl,
            likedByUserIds = emptyList(),
            savedByUserIds = emptyList()
        )
        val payload = post.toCreateMap()
        val batch = db.batch()
        batch.set(db.collection("shared_posts").document(postId), payload)
        batch.set(db.collection("users").document(uid).collection("posts").document(postId), payload)
        batch.commit().await()
        postId
    }

    suspend fun getPostById(targetUserId: String, postId: String): Result<PostItem?> = runCatching {
        val docRef = db.collection("shared_posts").document(postId)
        try {
            docRef.get().await().toObject(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            null
        }
    }

    suspend fun togglePostLike(
        post: PostItem,
        forceLike: Boolean? = null,
        actorKey: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching
        val postRef = db.collection("shared_posts").document(post.id)
        val likeRef = postRef.collection("likes").document(uid)
        val alreadyLiked = likeRef.get().await().exists()
        val shouldLike = forceLike ?: !alreadyLiked
        if (shouldLike == alreadyLiked) return@runCatching

        val batch = db.batch()
        if (shouldLike) {
            batch.set(likeRef, mapOf("uid" to uid, "createdAt" to FieldValue.serverTimestamp()))
        } else {
            batch.delete(likeRef)
        }
        batch.update(
            postRef,
            mapOf(
                "likesCount" to FieldValue.increment(if (shouldLike) 1L else -1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun updatePostAiMetadata(
        postId: String,
        aiTags: List<String>,
        aiMood: String,
        aiMusicVibe: String,
        exploreCategory: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || postId.isBlank()) return Result.success(Unit)
        val updates = mapOf(
            "aiTags" to aiTags.take(20),
            "aiMood" to aiMood.take(60),
            "aiMusicVibe" to aiMusicVibe.take(80),
            "exploreCategory" to exploreCategory.take(60),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection("shared_posts").document(postId).update(updates).await()
            try {
                db.collection("users").document(uid).collection("posts").document(postId).update(updates).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "User post AI metadata mirror skipped: ${e.message}")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_posts/$postId")
            Result.failure(e)
        }
    }

    suspend fun togglePostSave(
        post: PostItem,
        actorKey: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching
        val saveRef = db.collection("shared_posts").document(post.id).collection("saves").document(uid)
        if (saveRef.get().await().exists()) {
            saveRef.delete().await()
        } else {
            saveRef.set(mapOf("uid" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
        }
    }

    suspend fun toggleFollowCreator(
        post: PostItem,
        activeUserId: String = ""
    ): Result<Unit> = runCatching {
        Log.d(TAG, "toggleFollowCreator delegated to FollowRepository for @${post.creatorUsername}")
    }

    suspend fun toggleFavoriteCreator(
        post: PostItem,
        activeUserId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching
        if (post.userId == uid) {
            db.collection("users").document(uid).collection("posts").document(post.id)
                .update(
                    mapOf(
                        "isFavoriteCreator" to !post.isFavoriteCreator,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }

    suspend fun createStory(
        creatorUsername: String,
        creatorAvatar: String,
        mediaUrl: String,
        caption: String,
        musicTag: String,
        filterPreset: String,
        isCloseFriends: Boolean,
        activeUserId: String = "",
        explicitStoryId: String = "",
        allowedViewerUids: List<String> = emptyList()
    ): Result<String> = runCatching {
        val uid = requireCloudUid()
        val storyId = explicitStoryId.ifBlank {
            "story_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        }
        val expiresAt = Timestamp(java.util.Date(System.currentTimeMillis() + StoryItem.STORY_LIFETIME_MS))
        val story = StoryItem(
            id = storyId,
            userId = uid,
            creatorUsername = creatorUsername,
            creatorAvatar = creatorAvatar,
            isCreatorVerified = false,
            mediaUrl = mediaUrl,
            caption = caption,
            musicTag = musicTag,
            filterPreset = filterPreset,
            isCloseFriends = isCloseFriends,
            allowedViewerUids = if (isCloseFriends) (allowedViewerUids + uid).distinct() else emptyList(),
            expiresAt = expiresAt,
            isSeen = false,
            isLiked = false
        )
        val payload = story.toCreateMap()
        val batch = db.batch()
        batch.set(db.collection("shared_stories").document(storyId), payload)
        batch.set(db.collection("users").document(uid).collection("stories").document(storyId), payload)
        batch.commit().await()
        storyId
    }

    suspend fun markStorySeen(
        story: StoryItem,
        activeUserId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching
        val storyRef = db.collection("shared_stories").document(story.id)
        val viewRef = storyRef.collection("views").document(uid)
        if (viewRef.get().await().exists()) return@runCatching
        val batch = db.batch()
        batch.set(viewRef, mapOf("uid" to uid, "createdAt" to FieldValue.serverTimestamp()))
        batch.update(
            storyRef,
            mapOf(
                "viewsCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun toggleStoryLike(
        story: StoryItem,
        activeUserId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching
        val likeRef = db.collection("shared_stories").document(story.id).collection("likes").document(uid)
        if (likeRef.get().await().exists()) {
            likeRef.delete().await()
        } else {
            likeRef.set(mapOf("uid" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
        }
    }

    // 10. Observe Comments
    fun observeComments(userId: String): Flow<List<CommentItem>> {
        val safeUserId = auth.currentUser?.uid ?: return flowOf(emptyList())
        val path = "users/$safeUserId/comments"
        return db.collection("users").document(safeUserId).collection("comments")
            .whereEqualTo("userId", safeUserId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CommentItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                reportFirestoreStreamError(error, null, auth.currentUser?.uid, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun moveRequestToPrimary(
        message: ChatMessageItem,
        activeUserId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching
        if (message.recipientUid != uid) {
            throw SecurityException("Only the message recipient may accept a message request")
        }
        val batch = db.batch()
        batch.update(
            db.collection("shared_messages").document(message.id),
            mapOf(
                "inboxCategory" to "PRIMARY",
                "isSeen" to true,
                "deliveryState" to "SEEN",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        if (message.threadId.isNotBlank()) {
            batch.update(
                db.collection("conversations").document(message.threadId),
                mapOf(
                    "status" to "ACCEPTED",
                    "inboxCategory" to "PRIMARY",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }
}

