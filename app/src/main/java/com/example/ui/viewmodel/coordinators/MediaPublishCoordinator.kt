package com.example.ui.viewmodel.coordinators

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.local.CreatorDraftEntity
import com.example.data.local.VibeoLocalDatabase
import com.example.data.model.PostItem
import com.example.data.model.StoryItem
import com.example.data.model.UserProfile
import com.example.data.repository.MediaRepository
import com.example.data.repository.MediaStorageBucket
import com.example.data.repository.PostRepository
import com.example.data.repository.StoryRepository
import com.example.ui.components.InstagramImageProcessor
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Date
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Single canonical publish coordinator for Posts, Reels, Stories, and Room-persisted Creator Drafts.
 *
 * Fixes:
 * - Eliminates the legacy dual-write bug (`syncPostToCloud` + `repository.createPost` creating two IDs).
 * - Prevents accidental double-tap duplicate publications via an atomic publish lock.
 * - Uploads local `file://` media to Firebase Storage BEFORE committing Firestore docs,
 *   and rolls back Storage blobs if Firestore write fails.
 * - Initializes posts with real zero counters (`viewsCount = 0`, `isSpotlightBoosted = false`, `guaranteedReachTarget = 0`).
 * - Persists/restores studio drafts cleanly in Room (`CreatorDraftEntity`).
 */
class MediaPublishCoordinator(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val mediaRepository: MediaRepository,
    private val postRepository: PostRepository,
    private val storyRepository: StoryRepository,
    private val isCloudAuthenticated: () -> Boolean
) {
    companion object {
        private const val TAG = "MediaPublishCoord"
    }

    private val publishingGuard = AtomicBoolean(false)
    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private val _savedDrafts = MutableStateFlow<List<CreatorDraftEntity>>(emptyList())
    val savedDrafts: StateFlow<List<CreatorDraftEntity>> = _savedDrafts.asStateFlow()

    private val draftDao by lazy { VibeoLocalDatabase.getInstance(appContext).creatorDraftDao() }

    fun observeDrafts(ownerUid: String) {
        if (ownerUid.isBlank()) return
        scope.launch {
            try {
                draftDao.observeDrafts(ownerUid).collect { drafts ->
                    _savedDrafts.value = drafts
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Draft observation unavailable: ${e.message}")
            }
        }
    }

    fun saveDraft(
        ownerUid: String,
        draftId: String = "draft_${UUID.randomUUID().toString().replace("-", "").take(12)}",
        mode: String,
        mediaUrls: String,
        caption: String,
        location: String,
        audioTitle: String,
        filterPreset: String,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        vignette: Float,
        isCloseFriends: Boolean
    ) {
        if (ownerUid.isBlank()) return
        scope.launch(Dispatchers.IO) {
            try {
                val urlList = mediaUrls.split("|", ",").map { it.trim() }.filter { it.isNotEmpty() }
                draftDao.saveDraft(
                    CreatorDraftEntity(
                        draftId = draftId,
                        ownerUid = ownerUid,
                        mode = mode,
                        mediaUrls = urlList,
                        caption = caption,
                        location = location,
                        audioTitle = audioTitle,
                        filterPreset = filterPreset,
                        brightness = brightness,
                        contrast = contrast,
                        saturation = saturation,
                        vignette = vignette,
                        isCloseFriendsStory = isCloseFriends,
                        pollQuestion = "",
                        pollOptionA = "🔥 Lit Vibe",
                        pollOptionB = "⚡ Next Level",
                        questionStickerPrompt = "",
                        taggedUsers = "",
                        collaboratorUsername = "",
                        isPinned = false,
                        voiceoverAudioUrl = "",
                        musicVolume = 0.7f,
                        voiceoverVolume = 1.0f,
                        districtOrTehsil = "",
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed saving studio draft: ${e.message}")
            }
        }
    }

    fun deleteDraft(draftId: String) {
        if (draftId.isBlank()) return
        scope.launch(Dispatchers.IO) {
            try {
                draftDao.deleteDraft(draftId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "deleteDraft failed: ${e.javaClass.simpleName}")
            }
        }
    }

    fun tryAcquirePublishLock(): Boolean {
        val acquired = publishingGuard.compareAndSet(false, true)
        if (acquired) _isPublishing.value = true
        return acquired
    }

    fun releasePublishLock() {
        publishingGuard.set(false)
        _isPublishing.value = false
    }

    /**
     * Resolves any local `file://` media paths to cloud Firebase Storage URLs when authenticated.
     * Returns `(resolvedUrlsCsv, resolvedThumbnailUrl, uploadedCloudUrlsForRollback)`.
     */
    suspend fun resolveAndUploadMediaIfNeeded(
        normalizedLocalUrlsCsv: String,
        bucket: MediaStorageBucket,
        isCloseFriends: Boolean = false,
        allowedUids: List<String> = emptyList(),
        isPrivateAuthor: Boolean = false
    ): Result<Triple<String, String, List<String>>> = withContext(Dispatchers.IO) {
        val rawSegments = normalizedLocalUrlsCsv
            .split("|", ",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (rawSegments.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Select a photo or video before publishing"))
        }

        if (!isCloudAuthenticated()) {
            return@withContext Result.success(Triple(rawSegments.joinToString("|"), "", emptyList()))
        }

        val resolvedUrls = mutableListOf<String>()
        val uploadedCloudUrls = mutableListOf<String>()
        var firstThumbUrl = ""

        try {
            for (segment in rawSegments) {
                if (segment.startsWith("https://") || segment.startsWith("http://")) {
                    resolvedUrls.add(segment)
                    continue
                }
                val localPath = when {
                    segment.startsWith("file://") -> Uri.parse(segment).path ?: segment.removePrefix("file://")
                    segment.startsWith("/") -> segment
                    else -> ""
                }
                val file = if (localPath.isNotBlank()) File(localPath) else null
                if (file != null && file.exists() && file.length() > 0L) {
                    val isVideo = InstagramImageProcessor.isVideoMediaUrl(segment)
                    val mime = if (isVideo) "video/mp4" else "image/jpeg"
                    val thumbCandidate = if (isVideo) File("${file.absolutePath}.thumb.jpg").takeIf { it.exists() } else null
                    val uploadRes = mediaRepository.uploadLocalMediaFile(
                        file = file,
                        mimeType = mime,
                        isPrivate = false,
                        thumbnailFile = thumbCandidate,
                        bucket = bucket,
                        isCloseFriends = isCloseFriends,
                        allowedUids = allowedUids,
                        isPrivateAuthor = isPrivateAuthor
                    )
                    if (uploadRes.isSuccess) {
                        val (cloudUrl, thumbUrl) = uploadRes.getOrThrow()
                        resolvedUrls.add(cloudUrl)
                        uploadedCloudUrls.add(cloudUrl)
                        if (thumbUrl.isNotBlank()) {
                            uploadedCloudUrls.add(thumbUrl)
                            if (firstThumbUrl.isBlank()) firstThumbUrl = thumbUrl
                        }
                    } else {
                        Log.w(TAG, "Cloud media upload fallback to local path: ${uploadRes.exceptionOrNull()?.message}")
                        resolvedUrls.add(segment)
                    }
                } else {
                    resolvedUrls.add(segment)
                }
            }
            Result.success(Triple(resolvedUrls.joinToString("|"), firstThumbUrl, uploadedCloudUrls))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Rollback any uploaded blobs if an unexpected error occurs mid-carousel
            uploadedCloudUrls.forEach { url ->
                try {
                    mediaRepository.deleteMediaByUrl(url)
                } catch (rollbackErr: CancellationException) {
                    throw rollbackErr
                } catch (rollbackErr: Exception) {
                    Log.w(TAG, "Upload rollback delete failed: ${rollbackErr.javaClass.simpleName}")
                }
            }
            Result.failure(e)
        }
    }

    suspend fun publishCanonicalPost(
        post: PostItem,
        uploadedCloudUrlsForRollback: List<String> = emptyList()
    ): Result<String> {
        if (!isCloudAuthenticated()) {
            return Result.success(post.id)
        }
        val cleanPost = post.copy(
            likesCount = 0L,
            commentsCount = 0L,
            viewsCount = 0L,
            giftStarsCount = 0L,
            isSpotlightBoosted = false,
            guaranteedReachTarget = 0,
            idempotencyKey = post.idempotencyKey.ifBlank { post.id }
        )
        val res = postRepository.publishPost(cleanPost)
        if (res.isFailure) {
            uploadedCloudUrlsForRollback.forEach { url ->
                try {
                    mediaRepository.deleteMediaByUrl(url)
                } catch (rollbackErr: CancellationException) {
                    throw rollbackErr
                } catch (rollbackErr: Exception) {
                    Log.w(TAG, "Post rollback media delete failed: ${rollbackErr.javaClass.simpleName}")
                }
            }
        }
        return res
    }

    suspend fun publishCanonicalStory(
        story: StoryItem,
        profile: UserProfile,
        uploadedCloudUrlsForRollback: List<String> = emptyList()
    ): Result<String> {
        if (!isCloudAuthenticated()) {
            return Result.success(story.id)
        }
        val allowedViewers = if (story.isCloseFriends) {
            (profile.closeFriendsUids + story.allowedViewerUids + story.userId)
                .filter { it.isNotBlank() }
                .distinct()
        } else {
            emptyList()
        }
        val cleanStory = story.copy(
            expiresAt = story.expiresAt ?: Timestamp(Date(System.currentTimeMillis() + StoryItem.STORY_LIFETIME_MS)),
            allowedViewerUids = allowedViewers,
            isPrivateAuthor = profile.isPrivateAccount,
            pollVotesA = 0,
            pollVotesB = 0
        )
        val res = storyRepository.publishStory(cleanStory)
        if (res.isFailure) {
            uploadedCloudUrlsForRollback.forEach { url ->
                try {
                    mediaRepository.deleteMediaByUrl(url)
                } catch (rollbackErr: CancellationException) {
                    throw rollbackErr
                } catch (rollbackErr: Exception) {
                    Log.w(TAG, "Story rollback media delete failed: ${rollbackErr.javaClass.simpleName}")
                }
            }
        }
        return res
    }
}
