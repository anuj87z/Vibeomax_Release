package com.example.data.model

import android.content.Context
import androidx.annotation.Keep
import com.example.data.local.CachedMessageEntity
import com.example.data.local.CachedPostEntity
import com.example.data.local.VibeoLocalDatabase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "vibeo_user",
    val fullName: String = "Vibeo User",
    val avatarUrl: String = VibeoConstants.DEFAULT_AVATAR_URL,
    val bio: String = "✨ Welcome to my Vibeo Max profile",
    val category: String = "Creator",
    val website: String = "",
    @get:PropertyName("isVerified") @PropertyName("isVerified") val isVerified: Boolean = false,
    val verifiedUtrNumber: String = "",
    val premiumTier: String = "FREE", // "FREE", "STANDARD" (₹200), "PREMIUM_MAX" (₹400)
    @get:Exclude val moderationState: String = "NONE", // Local/server moderation standing ("NONE", "SHADOWBANNED")
    val noteText: String = "",
    val noteMusic: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val animScale: Double = 1.2,
    val blurRadius: Double = 18.0,
    val oledBlackMode: Boolean = false,
    val dataSaverMode: Boolean = false,
    val dataSavedMb: Double = 0.0,
    val closeFriendsIds: String = "",
    val themePresetName: String = "OBSIDIAN_GREY",
    val accentPresetName: String = "INSTAGRAM_BLUE",
    val profileBannerPreset: String = "MIDNIGHT_SAPPHIRE",
    val profileAccentHex: String = "INSTAGRAM_BLUE",
    val vibeAuraMood: String = "CREATOR_GRIND",
    @get:Exclude val appLockPin: String = "",
    @get:PropertyName("isPrivateAccount") @PropertyName("isPrivateAccount") val isPrivateAccount: Boolean = false,
    val showActivityStatus: Boolean = true,
    val readReceiptsEnabled: Boolean = true,
    val hideLikesAndViews: Boolean = false,
    val allowStoryReplies: String = "Everyone",
    val allowTagsFrom: String = "Everyone",
    val highQualityUploads: Boolean = true,
    val autoplayVideosWifiOnly: Boolean = false,
    val creatorUpiId: String = "",
    val districtOrTehsil: String = "Satna / Panna",
    val radiusKm: Int = 25,
    val noteVoiceDurationSec: Int = 0,
    val pronouns: String = "",
    val closeFriendsUids: List<String> = emptyList(),
    val showNotificationPreviews: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isPremiumMax: Boolean
        @Exclude get() = isVerified && premiumTier == "PREMIUM_MAX"

    val isShadowbanned: Boolean
        @Exclude get() = moderationState.equals("SHADOWBANNED", ignoreCase = true) ||
            category.contains("SHADOWBAN", ignoreCase = true) ||
            CrossAccountDirectoryStore.isBannedAccount(username)

    val closeFriendsList: List<String>
        @Exclude get() = closeFriendsIds.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    private fun sanitizedHandle(): String =
        username.trim().removePrefix("@").lowercase()
            .replace(Regex("[^a-z0-9_\\-.]"), "_")
            .trim('_')
            .take(60)
            .ifBlank { "user" }

    private fun commonEditableUserFields(): Map<String, Any> = mapOf(
        "username" to sanitizedHandle(),
        "fullName" to fullName.take(100),
        "avatarUrl" to avatarUrl.take(1500),
        "bio" to bio.take(500),
        "category" to category.take(60),
        "website" to website.take(300),
        "noteText" to noteText.take(120),
        "noteMusic" to noteMusic.take(120),
        "animScale" to animScale.coerceIn(0.0, 2.0),
        "blurRadius" to blurRadius.coerceIn(0.0, 32.0),
        "oledBlackMode" to oledBlackMode,
        "dataSaverMode" to dataSaverMode,
        "dataSavedMb" to dataSavedMb.coerceIn(0.0, 1_000_000.0),
        "closeFriendsIds" to closeFriendsIds.take(2000),
        "closeFriendsUids" to closeFriendsUids.distinct().take(100),
        "themePresetName" to themePresetName.take(60),
        "accentPresetName" to accentPresetName.take(60),
        "profileBannerPreset" to profileBannerPreset.take(60),
        "profileAccentHex" to profileAccentHex.take(32),
        "vibeAuraMood" to vibeAuraMood.take(60),
        "isPrivateAccount" to isPrivateAccount,
        "showActivityStatus" to showActivityStatus,
        "readReceiptsEnabled" to readReceiptsEnabled,
        "showNotificationPreviews" to showNotificationPreviews,
        "hideLikesAndViews" to hideLikesAndViews,
        "allowStoryReplies" to allowStoryReplies.take(40),
        "allowTagsFrom" to allowTagsFrom.take(40),
        "highQualityUploads" to highQualityUploads,
        "autoplayVideosWifiOnly" to autoplayVideosWifiOnly,
        "creatorUpiId" to creatorUpiId.take(120),
        "districtOrTehsil" to districtOrTehsil.take(120),
        "radiusKm" to radiusKm.coerceIn(0, 1000),
        "noteVoiceDurationSec" to noteVoiceDurationSec.coerceIn(0, 120),
        "pronouns" to pronouns.take(40),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toCreateMap(): Map<String, Any> =
        commonEditableUserFields() + mapOf(
            "userId" to userId.take(128),
            "isVerified" to false,
            "verifiedUtrNumber" to "",
            "premiumTier" to "FREE",
            "followersCount" to 0L,
            "followingCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp()
        )

    fun toUpdateMap(): Map<String, Any> = commonEditableUserFields()

    /**
     * Public-only update payload for `directory_profiles/{username}`.
     * Excludes immutable identity fields, server-owned verification/tier/counters, and PII.
     */
    fun toDirectoryUpdateMap(): Map<String, Any> = mapOf(
        "fullName" to fullName.take(100),
        "avatarUrl" to avatarUrl.take(1500),
        "bio" to bio.take(500),
        "category" to category.take(60),
        "website" to website.take(300),
        "isPrivateAccount" to isPrivateAccount,
        "noteText" to noteText.take(120),
        "noteMusic" to noteMusic.take(120),
        "profileBannerPreset" to profileBannerPreset.take(60),
        "profileAccentHex" to profileAccentHex.take(32),
        "vibeAuraMood" to vibeAuraMood.take(60),
        "creatorUpiId" to creatorUpiId.take(120),
        "districtOrTehsil" to districtOrTehsil.take(120),
        "radiusKm" to radiusKm.coerceIn(0, 1000),
        "isOnline" to true,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    /**
     * Public-only projection for `directory_profiles/{username}`.
     * Strictly excludes PII, UTR payment numbers, close friends lists, and client settings.
     */
    fun toDirectoryCreateMap(): Map<String, Any> =
        toDirectoryUpdateMap() + mapOf(
            "userId" to userId,
            "username" to username.trim().removePrefix("@").lowercase().take(60),
            "isVerified" to false,
            "isProCreator" to false,
            "premiumTier" to "FREE",
            "followersCount" to 0L,
            "followingCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp()
        )
}

@Keep
@IgnoreExtraProperties
data class PostItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorUsername: String = "",
    val creatorAvatar: String = "",
    @get:PropertyName("isCreatorVerified") @PropertyName("isCreatorVerified") val isCreatorVerified: Boolean = false,
    val creatorPremiumTier: String = "FREE",
    val creatorBannerPreset: String = "MIDNIGHT_SAPPHIRE",
    val mediaUrls: String = "",
    val mediaType: String = "IMAGE", // IMAGE, CAROUSEL, REEL, VIDEO
    val caption: String = "",
    val location: String = "",
    val audioTitle: String = "Original Audio",
    val filterPreset: String = "Original",
    val brightness: Double = 0.0,
    val contrast: Double = 1.0,
    val saturation: Double = 1.0,
    val vignette: Double = 0.0,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val viewsCount: Long = 0L,
    @get:PropertyName("isLiked") @PropertyName("isLiked") val isLiked: Boolean = false,
    @get:PropertyName("isSaved") @PropertyName("isSaved") val isSaved: Boolean = false,
    @get:PropertyName("isFavoriteCreator") @PropertyName("isFavoriteCreator") val isFavoriteCreator: Boolean = false,
    @get:PropertyName("isFollowingCreator") @PropertyName("isFollowingCreator") val isFollowingCreator: Boolean = true,
    val taggedUsers: List<String> = emptyList(),
    val collaboratorUsername: String = "",
    @get:PropertyName("isPinned") @PropertyName("isPinned") val isPinned: Boolean = false,
    val giftStarsCount: Long = 0L,
    val exploreCategory: String = "For You",
    val likedByUserIds: List<String> = emptyList(),
    val savedByUserIds: List<String> = emptyList(),
    @get:PropertyName("isSpotlightBoosted") @PropertyName("isSpotlightBoosted") val isSpotlightBoosted: Boolean = false,
    val guaranteedReachTarget: Int = 0,
    val creatorPostNumber: Int = 1,
    val voiceoverAudioUrl: String = "",
    val musicVolume: Double = 0.7,
    val voiceoverVolume: Double = 1.0,
    val districtOrTehsil: String = "Satna / Panna",
    val radiusKm: Int = 25,
    val creatorUpiId: String = "",
    val thumbnailUrl: String = "",
    val aiTags: List<String> = emptyList(),
    val aiMood: String = "",
    val aiMusicVibe: String = "",
    val idempotencyKey: String = "",
    @get:PropertyName("isPrivateAuthor") @PropertyName("isPrivateAuthor") val isPrivateAuthor: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isCreatorPremiumMax: Boolean
        @Exclude get() = isCreatorVerified && creatorPremiumTier == "PREMIUM_MAX"

    @delegate:Transient
    @get:Exclude
    val mediaUrlList: List<String> by lazy(LazyThreadSafetyMode.NONE) {
        val raw = mediaUrls.trim()
        if (raw.isEmpty()) emptyList()
        else when {
            raw.contains("|") -> raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }
            !raw.startsWith("data:") && (raw.contains(",http") || raw.contains(",file:") || raw.contains(",content:")) ->
                raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            else -> listOf(raw)
        }
    }

    @delegate:Transient
    @get:Exclude
    val likedUsersSet: Set<String> by lazy(LazyThreadSafetyMode.NONE) {
        likedByUserIds
            .flatMap { it.split("|", ",") }
            .map { it.trim().removePrefix("@").lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    @delegate:Transient
    @get:Exclude
    val savedUsersSet: Set<String> by lazy(LazyThreadSafetyMode.NONE) {
        savedByUserIds
            .flatMap { it.split("|", ",") }
            .map { it.trim().removePrefix("@").lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    @delegate:Transient
    @get:Exclude
    val taggedUsersList: List<String> by lazy(LazyThreadSafetyMode.NONE) {
        taggedUsers
            .flatMap { it.split("|", ",") }
            .map { it.trim().removePrefix("@") }
            .filter { it.isNotEmpty() }
    }

    @Exclude
    fun isLikedByUser(userKey: String): Boolean {
        val clean = userKey.trim().removePrefix("@").lowercase()
        if (clean.isEmpty()) return isLiked
        return likedUsersSet.contains(clean) || (likedByUserIds.isEmpty() && isLiked)
    }

    @Exclude
    fun isSavedByUser(userKey: String): Boolean {
        val clean = userKey.trim().removePrefix("@").lowercase()
        if (clean.isEmpty()) return isSaved
        return savedUsersSet.contains(clean) || (savedByUserIds.isEmpty() && isSaved)
    }

    @Exclude
    fun withToggledLike(userKey: String, forceLike: Boolean? = null): PostItem {
        val clean = userKey.trim().removePrefix("@").lowercase().ifBlank { "local_user" }
        val currentSet = likedUsersSet.toMutableSet()
        val currentlyLiked = currentSet.contains(clean) || (currentSet.isEmpty() && isLiked)
        val targetLiked = forceLike ?: !currentlyLiked
        if (targetLiked) {
            currentSet.add(clean)
        } else {
            currentSet.remove(clean)
        }
        val delta = when {
            targetLiked && !currentlyLiked -> 1L
            !targetLiked && currentlyLiked -> -1L
            else -> 0L
        }
        val newLikesCount = maxOf((likesCount + delta).coerceAtLeast(0L), currentSet.size.toLong())
        return copy(
            isLiked = targetLiked,
            likesCount = newLikesCount,
            likedByUserIds = currentSet.toList()
        )
    }

    @Exclude
    fun withToggledSave(userKey: String): PostItem {
        val clean = userKey.trim().removePrefix("@").lowercase().ifBlank { "local_user" }
        val currentSet = savedUsersSet.toMutableSet()
        val currentlySaved = currentSet.contains(clean) || (currentSet.isEmpty() && isSaved)
        val targetSaved = !currentlySaved
        if (targetSaved) {
            currentSet.add(clean)
        } else {
            currentSet.remove(clean)
        }
        return copy(
            isSaved = targetSaved,
            savedByUserIds = currentSet.toList()
        )
    }

    fun toCreateMap(): Map<String, Any> = mapOf<String, Any?>(
        "userId" to userId,
        "creatorUsername" to creatorUsername,
        "creatorAvatar" to creatorAvatar,
        "isCreatorVerified" to false,
        "creatorPremiumTier" to "FREE",
        "creatorBannerPreset" to creatorBannerPreset,
        "mediaUrls" to mediaUrls,
        "mediaType" to mediaType,
        "caption" to caption,
        "location" to location,
        "audioTitle" to audioTitle,
        "filterPreset" to filterPreset,
        "brightness" to brightness,
        "contrast" to contrast,
        "saturation" to saturation,
        "vignette" to vignette,
        "likesCount" to 0L,
        "commentsCount" to 0L,
        "viewsCount" to 0L,
        "isLiked" to false,
        "isSaved" to false,
        "isFavoriteCreator" to isFavoriteCreator,
        "isFollowingCreator" to isFollowingCreator,
        "taggedUsers" to taggedUsers,
        "collaboratorUsername" to collaboratorUsername,
        "isPinned" to isPinned,
        "giftStarsCount" to 0L,
        "exploreCategory" to exploreCategory,
        "likedByUserIds" to emptyList<String>(),
        "savedByUserIds" to emptyList<String>(),
        "isSpotlightBoosted" to false,
        "guaranteedReachTarget" to 0,
        "creatorPostNumber" to creatorPostNumber,
        "voiceoverAudioUrl" to voiceoverAudioUrl,
        "musicVolume" to musicVolume,
        "voiceoverVolume" to voiceoverVolume,
        "districtOrTehsil" to districtOrTehsil,
        "radiusKm" to radiusKm,
        "creatorUpiId" to creatorUpiId,
        "thumbnailUrl" to thumbnailUrl.take(1500),
        "aiTags" to aiTags.take(20),
        "aiMood" to aiMood.take(60),
        "aiMusicVibe" to aiMusicVibe.take(80),
        "isPrivateAuthor" to isPrivateAuthor,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }

    companion object {
        fun parseStringList(raw: Any?): List<String> = when (raw) {
            is List<*> -> raw.mapNotNull { it?.toString()?.trim()?.removePrefix("@") }.filter { it.isNotEmpty() }
            is String -> raw.split("|", ",").map { it.trim().removePrefix("@") }.filter { it.isNotEmpty() }
            else -> emptyList()
        }

        fun parseLowercaseIdList(raw: Any?): List<String> =
            parseStringList(raw).map { it.lowercase() }.distinct()
    }
}

@Keep
@IgnoreExtraProperties
data class StoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorUsername: String = "",
    val creatorAvatar: String = "",
    @get:PropertyName("isCreatorVerified") @PropertyName("isCreatorVerified") val isCreatorVerified: Boolean = false,
    val creatorPremiumTier: String = "FREE",
    val creatorBannerPreset: String = "MIDNIGHT_SAPPHIRE",
    val mediaUrl: String = "",
    val caption: String = "",
    val musicTag: String = "Original Audio",
    val filterPreset: String = "Original",
    @get:PropertyName("isCloseFriends") @PropertyName("isCloseFriends") val isCloseFriends: Boolean = false,
    @get:PropertyName("isHighlight") @PropertyName("isHighlight") val isHighlight: Boolean = false,
    val highlightTitle: String = "",
    val allowedViewerUids: List<String> = emptyList(),
    @get:PropertyName("isSeen") @PropertyName("isSeen") val isSeen: Boolean = false,
    @get:PropertyName("isLiked") @PropertyName("isLiked") val isLiked: Boolean = false,
    // Interactive Story Poll & Question Sticker Fields
    val pollQuestion: String = "",
    val pollOptionA: String = "🔥 Lit Vibe",
    val pollOptionB: String = "⚡ Next Level",
    val pollVotesA: Int = 0,
    val pollVotesB: Int = 0,
    val votedOption: String = "", // "", "A", or "B"
    val questionStickerPrompt: String = "",
    val totalGiftStars: Long = 0L,
    val expiresAt: Timestamp? = null,
    @get:PropertyName("isPrivateAuthor") @PropertyName("isPrivateAuthor") val isPrivateAuthor: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isCreatorPremiumMax: Boolean
        @Exclude get() = isCreatorVerified && creatorPremiumTier == "PREMIUM_MAX"

    @Exclude
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isHighlight) return false
        val explicitExpiry = expiresAt?.toDate()?.time
        if (explicitExpiry != null) return nowMs >= explicitExpiry
        val createdMs = createdAt?.toDate()?.time ?: return false
        return (nowMs - createdMs) >= 24L * 60L * 60L * 1000L
    }

    fun toCreateMap(): Map<String, Any> {
        val computedExpiresAt = expiresAt ?: Timestamp(java.util.Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L))
        return mapOf<String, Any?>(
            "userId" to userId,
            "creatorUsername" to creatorUsername,
            "creatorAvatar" to creatorAvatar,
            "isCreatorVerified" to false,
            "creatorPremiumTier" to "FREE",
            "creatorBannerPreset" to creatorBannerPreset,
            "mediaUrl" to mediaUrl,
            "caption" to caption.take(500),
            "musicTag" to musicTag.take(160),
            "filterPreset" to filterPreset.take(60),
            "isCloseFriends" to isCloseFriends,
            "isHighlight" to isHighlight,
            "highlightTitle" to highlightTitle.take(60),
            "allowedViewerUids" to allowedViewerUids.take(100),
            "isSeen" to false,
            "isLiked" to false,
            "pollQuestion" to pollQuestion.take(200),
            "pollOptionA" to pollOptionA.take(80),
            "pollOptionB" to pollOptionB.take(80),
            "pollVotesA" to 0,
            "pollVotesB" to 0,
            "votedOption" to "",
            "questionStickerPrompt" to questionStickerPrompt.take(200),
            "totalGiftStars" to 0L,
            "expiresAt" to computedExpiresAt,
            "isPrivateAuthor" to isPrivateAuthor,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    companion object {
        const val STORY_LIFETIME_MS: Long = 24L * 60L * 60L * 1000L
    }
}

@Keep
@IgnoreExtraProperties
data class CommentItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val authorUsername: String = "",
    val authorAvatar: String = "",
    val content: String = "",
    val likesCount: Long = 0L,
    @get:PropertyName("isLiked") @PropertyName("isLiked") val isLiked: Boolean = false,
    @get:PropertyName("isPinned") @PropertyName("isPinned") val isPinned: Boolean = false,
    @get:PropertyName("isPrivatePost") @PropertyName("isPrivatePost") val isPrivatePost: Boolean = false,
    val replyToUsername: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf<String, Any?>(
        "userId" to userId,
        "postId" to postId,
        "authorUsername" to authorUsername,
        "authorAvatar" to authorAvatar,
        "content" to content,
        "likesCount" to likesCount,
        "isLiked" to isLiked,
        "isPinned" to isPinned,
        "isPrivatePost" to isPrivatePost,
        "replyToUsername" to replyToUsername,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class ChatMessageItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val threadId: String = "",
    val peerUsername: String = "",
    val peerFullName: String = "",
    val peerAvatar: String = "",
    val peerOnline: Boolean = true,
    val inboxCategory: String = "PRIMARY", // PRIMARY, GENERAL, REQUESTS, BROADCAST, SECRET
    val senderId: String = "",
    val senderUsername: String = "",
    val receiverUsername: String = "",
    val text: String = "",
    val mediaUrl: String = "",
    val voiceDurationSec: Long = 0L,
    val replyToText: String = "",
    val reactionEmoji: String = "",
    @get:PropertyName("isSeen") @PropertyName("isSeen") val isSeen: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val participantUids: List<String> = emptyList(),
    val recipientUid: String = "",
    val clientMessageId: String = "",
    val deliveryState: String = "SENT", // QUEUED, SENT, DELIVERED, SEEN, FAILED
    val senderName: String = "",
    @get:PropertyName("isEdited") @PropertyName("isEdited") val isEdited: Boolean = false,
    @get:PropertyName("isDeleted") @PropertyName("isDeleted") val isDeleted: Boolean = false,
    @get:PropertyName("isAnonymized") @PropertyName("isAnonymized") val isAnonymized: Boolean = false
) {
    fun toCreateMap(): Map<String, Any> {
        val validCategory = if (inboxCategory in listOf("PRIMARY", "GENERAL", "REQUESTS", "SECRET")) {
            inboxCategory
        } else {
            "PRIMARY"
        }
        val safeParticipants = participantUids
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOfNotNull(senderId.takeIf { it.isNotBlank() } ?: userId.takeIf { it.isNotBlank() }, recipientUid.takeIf { it.isNotBlank() }) }
            .distinct()
        return mapOf<String, Any?>(
            "userId" to userId,
            "threadId" to threadId.take(128),
            "peerUsername" to peerUsername.take(60),
            "peerFullName" to peerFullName.take(80),
            "peerAvatar" to peerAvatar.take(1000),
            "peerOnline" to peerOnline,
            "inboxCategory" to validCategory,
            "senderId" to senderId.take(128),
            "senderUsername" to senderUsername.take(60),
            "senderName" to senderName.take(100),
            "receiverUsername" to receiverUsername.take(60),
            "recipientUid" to recipientUid.take(128),
            "participantUids" to safeParticipants,
            "clientMessageId" to clientMessageId.ifBlank { id }.take(128),
            "deliveryState" to if (deliveryState in listOf("QUEUED", "SENT")) deliveryState else "SENT",
            "text" to text.take(4000),
            "mediaUrl" to mediaUrl.take(1500),
            "voiceDurationSec" to voiceDurationSec,
            "replyToText" to replyToText.take(300),
            "reactionEmoji" to reactionEmoji.take(16),
            "isSeen" to false,
            "isEdited" to false,
            "isDeleted" to false,
            "isAnonymized" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    fun toUserSubcollectionCreateMap(): Map<String, Any> = toCreateMap()
}

@Keep
@IgnoreExtraProperties
data class ConversationThread(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val participantUids: List<String> = emptyList(),
    val initiatorUid: String = "",
    val recipientUid: String = "",
    val participantHandles: List<String> = emptyList(),
    val status: String = "ACCEPTED", // REQUEST, ACCEPTED, ARCHIVED
    val inboxCategory: String = "PRIMARY",
    val lastMessageText: String = "",
    val lastSenderUid: String = "",
    val typingUid: String = "",
    val typingUsername: String = "",
    val typingUpdatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallRoom(
    @DocumentId val id: String = "",
    val callId: String = "",
    val callerUid: String = "",
    val callerUsername: String = "",
    val calleeUid: String = "",
    val calleeUsername: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "RINGING", // RINGING, CONNECTED, RECONNECTING, ENDED, DECLINED, FAILED
    @get:PropertyName("isVideo") @PropertyName("isVideo") val isVideo: Boolean = false,
    val offerSdp: String = "",
    val answerSdp: String = "",
    val callerCandidates: List<String> = emptyList(),
    val calleeCandidates: List<String> = emptyList(),
    val updatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class MediaUploadStage {
    IDLE,
    VALIDATING,
    COMPRESSING,
    UPLOADING,
    THUMBNAIL,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class MediaUploadProgress(
    val uploadId: String = "",
    val stage: MediaUploadStage = MediaUploadStage.IDLE,
    val fraction: Float = 0f,
    val bytesTransferred: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadUrl: String = "",
    val thumbnailUrl: String = "",
    val errorMessage: String? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentTransaction(
    @DocumentId val id: String = "",
    val txId: String = "",
    val payerUid: String = "",
    val payerUsername: String = "",
    val recipientUid: String = "",
    val recipientUsername: String = "",
    val payeeUpiId: String = "",
    val amountInr: Int = 0,
    val currency: String = "INR",
    val purpose: String = "CREATOR_TIP", // CREATOR_TIP, BADGE_STANDARD, BADGE_PREMIUM_MAX, POST_BOOST
    val utrNumber: String = "",
    val upiRef: String = "",
    val couponCode: String = "",
    val idempotencyKey: String = "",
    val gatewayResponseRaw: String = "",
    val verificationError: String = "",
    val status: String = "PENDING_SERVER_VERIFICATION", // PENDING_SERVER_VERIFICATION, VERIFIED, UNVERIFIED, FAILED, REFUNDED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val verifiedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowRequestItem(
    @DocumentId val id: String = "",
    val requesterUid: String = "",
    val targetUid: String = "",
    val requesterUsername: String = "",
    val requesterAvatar: String = "",
    val targetUsername: String = "",
    val status: String = "PENDING", // PENDING, ACCEPTED, DECLINED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUserItem(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val targetUsername: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyReportItem(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val reporterUsername: String = "",
    val targetType: String = "POST", // POST, REEL, STORY, COMMENT, USER, MESSAGE
    val targetId: String = "",
    val targetUid: String = "",
    val targetUsername: String = "",
    val reason: String = "SPAM", // SPAM, HARASSMENT, HATE_SPEECH, NUDITY, VIOLENCE, SCAM_FRAUD, IMPERSONATION, OTHER
    val details: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class NoteBubbleItem(
    val username: String,
    val fullName: String,
    val avatarUrl: String,
    val noteText: String,
    val musicTitle: String,
    val voiceDurationSec: Int = 0,
    val isOnline: Boolean = true,
    val isCurrentUser: Boolean = false
)

data class ActivityNotificationItem(
    val id: String,
    val category: String, // Likes, Comments, Follows
    val actorUsername: String,
    val actorAvatar: String,
    val actionText: String,
    val timeAgo: String,
    val postThumbnail: String = "",
    val isFollowingBack: Boolean = false
)

data class StoryHighlightAlbum(
    val id: String,
    val title: String,
    val emoji: String,
    val coverUrl: String,
    val storyCount: Int = 1
)

data class ProfileVisitorItem(
    val username: String,
    val fullName: String,
    val avatarUrl: String,
    val visitedTimeAgo: String,
    val actionNote: String,
    val isVerified: Boolean = false
)

/**
 * Shared Cross-ID Account Directory, Shared Feed/Stories, Real Follow Graph & Live Notifications.
 * Allows multiple accounts (@username) created on Vibeo Max to find each other in search,
 * share 60-char Notes with music, see each other's published Posts/Reels/Stories,
 * collaborate on posts, send Gift Stars, follow each other with synced follower/following counts,
 * receive live notifications, and send real DMs & Broadcasts between IDs.
 */
object CrossAccountDirectoryStore {
    private const val PREFS_NAME = "vibeo_fresh_server_bus_v4"
    private const val KEY_ACCOUNTS = "registered_accounts_json"
    private const val KEY_MESSAGES = "cross_id_messages_json"
    private const val KEY_POSTS = "cross_id_posts_json"
    private const val KEY_STORIES = "cross_id_stories_json"
    private const val KEY_VISITORS = "cross_id_visitors_json"
    private const val KEY_FOLLOW_EDGES = "cross_id_follow_edges_json"
    private const val KEY_NOTIFICATIONS = "cross_id_notifications_json"
    private const val KEY_COMMENTS = "cross_id_comments_json"

    @Volatile
    private var inMemoryAccountsCache: List<UserProfile>? = null

    private val BANNED_HANDLES = setOf("rajyadav19914")

    fun isBannedAccount(rawUsername: String): Boolean {
        val clean = rawUsername.trim().removePrefix("@").lowercase()
        return BANNED_HANDLES.contains(clean)
    }

    fun resetAllLocalDirectoryData(context: Context) {
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        appCtx.getSharedPreferences("vibeo_cross_account_bus", Context.MODE_PRIVATE).edit().clear().apply()
        inMemoryAccountsCache = emptyList()
        locallyDeletedPostIds.clear()
        locallyDeletedStoryIds.clear()
        inMemoryPostsFlow.value = emptyList()
        inMemoryStoriesFlow.value = emptyList()
        inMemoryMessagesFlow.value = emptyList()
        localDbScope.launch {
            try {
                val db = VibeoLocalDatabase.getInstance(appCtx)
                db.postDao().clearAllPosts()
                db.messageDao().clearAllMessages()
            } catch (_: Exception) {}
        }
    }

    fun markAccountDeletedLocally(context: Context, rawUsername: String) {
        val cleanUsername = rawUsername.trim().removePrefix("@").lowercase()
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (cleanUsername.isNotBlank()) {
            val remainingAccounts = getAllAccounts(appCtx).filterNot {
                it.username.equals(cleanUsername, ignoreCase = true)
            }
            saveAccountsList(prefs, remainingAccounts)

            val remainingEdges = getAllFollowEdges(appCtx).filterNot { edge ->
                edge.startsWith("$cleanUsername->") || edge.endsWith("->$cleanUsername")
            }
            val arr = JSONArray()
            remainingEdges.forEach { arr.put(it) }
            prefs.edit().putString(KEY_FOLLOW_EDGES, arr.toString()).apply()

            inMemoryPostsFlow.value = inMemoryPostsFlow.value.filterNot {
                it.creatorUsername.equals(cleanUsername, ignoreCase = true)
            }
            inMemoryStoriesFlow.value = inMemoryStoriesFlow.value.filterNot {
                it.creatorUsername.equals(cleanUsername, ignoreCase = true)
            }
            inMemoryMessagesFlow.value = inMemoryMessagesFlow.value.map { msg ->
                if (msg.senderUsername.equals(cleanUsername, ignoreCase = true)) {
                    msg.copy(
                        senderUsername = "deleted_user",
                        senderName = "Deleted Account",
                        isAnonymized = true
                    )
                } else {
                    msg
                }
            }
        }
    }

    fun upsertAccount(context: Context, profile: UserProfile) {
        upsertAccountsBatch(context, listOf(profile))
    }

    fun upsertAccountsBatch(context: Context, profiles: List<UserProfile>) {
        if (profiles.isEmpty()) return
        val validProfiles = profiles.mapNotNull { profile ->
            val cleanUsername = profile.username.trim().removePrefix("@").lowercase()
            if (cleanUsername.isBlank() ||
                cleanUsername == "vibeo_user" ||
                cleanUsername == "__vibeo_global_ota_config__" ||
                isBannedAccount(cleanUsername)
            ) {
                null
            } else {
                cleanUsername to profile
            }
        }
        if (validProfiles.isEmpty()) return

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = getAllAccounts(context).toMutableList()
        val updatedByUsername = mutableMapOf<String, UserProfile>()

        validProfiles.forEach { (cleanUsername, profile) ->
            val idx = existing.indexOfFirst { it.username.equals(cleanUsername, ignoreCase = true) }
            val realFollowers = getFollowersHandles(context, cleanUsername).size.toLong()
            val realFollowing = getFollowingHandles(context, cleanUsername).size.toLong()
            val syncedProfile = profile.copy(
                id = "id_$cleanUsername",
                username = cleanUsername,
                followersCount = maxOf(profile.followersCount, realFollowers),
                followingCount = maxOf(profile.followingCount, realFollowing)
            )
            if (idx >= 0) {
                existing[idx] = syncedProfile
            } else {
                existing.add(0, syncedProfile)
            }
            updatedByUsername[cleanUsername] = syncedProfile
        }

        saveAccountsList(prefs, existing)

        // Sync updated avatar, badge, tier & colors strictly for posts created by these @usernames in one pass
        var anyPostChanged = false
        val updatedPosts = getAllSharedPosts(context, "").map { post ->
            val authorProfile = updatedByUsername[post.creatorUsername.lowercase()]
            if (authorProfile != null) {
                val newAvatar = if (authorProfile.avatarUrl.isNotBlank()) authorProfile.avatarUrl else post.creatorAvatar
                if (post.creatorAvatar != newAvatar ||
                    post.isCreatorVerified != authorProfile.isVerified ||
                    post.creatorPremiumTier != authorProfile.premiumTier ||
                    post.creatorBannerPreset != authorProfile.profileBannerPreset
                ) {
                    anyPostChanged = true
                    post.copy(
                        creatorUsername = authorProfile.username,
                        creatorAvatar = newAvatar,
                        isCreatorVerified = authorProfile.isVerified,
                        creatorPremiumTier = authorProfile.premiumTier,
                        creatorBannerPreset = authorProfile.profileBannerPreset
                    )
                } else {
                    post
                }
            } else {
                post
            }
        }
        if (anyPostChanged && updatedPosts.isNotEmpty()) {
            syncServerPostsSnapshot(context, updatedPosts)
        }

        // Sync updated avatar, badge, tier & colors strictly for stories created by these @usernames in one pass
        var anyStoryChanged = false
        val updatedStories = getAllSharedStories(context).map { story ->
            val authorProfile = updatedByUsername[story.creatorUsername.lowercase()]
            if (authorProfile != null) {
                val newAvatar = if (authorProfile.avatarUrl.isNotBlank()) authorProfile.avatarUrl else story.creatorAvatar
                if (story.creatorAvatar != newAvatar ||
                    story.isCreatorVerified != authorProfile.isVerified ||
                    story.creatorPremiumTier != authorProfile.premiumTier ||
                    story.creatorBannerPreset != authorProfile.profileBannerPreset
                ) {
                    anyStoryChanged = true
                    story.copy(
                        creatorUsername = authorProfile.username,
                        creatorAvatar = newAvatar,
                        isCreatorVerified = authorProfile.isVerified,
                        creatorPremiumTier = authorProfile.premiumTier,
                        creatorBannerPreset = authorProfile.profileBannerPreset
                    )
                } else {
                    story
                }
            } else {
                story
            }
        }
        if (anyStoryChanged && updatedStories.isNotEmpty()) {
            syncServerStoriesSnapshot(context, updatedStories)
        }
    }

    private fun saveAccountsList(prefs: android.content.SharedPreferences, existing: List<UserProfile>) {
        val filtered = existing.filterNot {
            val uname = it.username.trim().removePrefix("@").lowercase()
            uname.isBlank() || uname == "vibeo_user" || uname == "__vibeo_global_ota_config__" || isBannedAccount(uname)
        }
        inMemoryAccountsCache = filtered
        val arr = JSONArray()
        filtered.forEach { u ->
            arr.put(
                JSONObject().apply {
                    put("id", u.id)
                    put("userId", u.userId)
                    put("username", u.username)
                    put("fullName", u.fullName)
                    put("avatarUrl", u.avatarUrl)
                    put("bio", u.bio)
                    put("category", u.category)
                    put("website", u.website)
                    put("isVerified", u.isVerified)
                    put("verifiedUtrNumber", u.verifiedUtrNumber)
                    put("premiumTier", u.premiumTier)
                    put("noteText", u.noteText)
                    put("noteMusic", u.noteMusic)
                    put("followersCount", u.followersCount)
                    put("followingCount", u.followingCount)
                    put("profileBannerPreset", u.profileBannerPreset)
                    put("profileAccentHex", u.profileAccentHex)
                    put("vibeAuraMood", u.vibeAuraMood)
                    put("creatorUpiId", u.creatorUpiId)
                    put("districtOrTehsil", u.districtOrTehsil)
                    put("radiusKm", u.radiusKm)
                    put("noteVoiceDurationSec", u.noteVoiceDurationSec)
                    put("pronouns", u.pronouns)
                }
            )
        }
        prefs.edit().putString(KEY_ACCOUNTS, arr.toString()).apply()
    }

    fun getAllAccounts(context: Context): List<UserProfile> {
        inMemoryAccountsCache?.let { return it }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ACCOUNTS, null)
        val storedList = if (raw == null) {
            emptyList()
        } else {
            try {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val uname = obj.optString("username", "vibeo_user").trim().removePrefix("@").lowercase()
                        if (uname.isBlank() || uname == "vibeo_user" || uname == "__vibeo_global_ota_config__" || isBannedAccount(uname)) continue
                        add(
                            UserProfile(
                                id = obj.optString("id"),
                                userId = obj.optString("userId"),
                                username = uname,
                                fullName = obj.optString("fullName", "Vibeo User"),
                                avatarUrl = obj.optString("avatarUrl"),
                                bio = obj.optString("bio"),
                                category = obj.optString("category", "Creator"),
                                website = obj.optString("website"),
                                isVerified = obj.optBoolean("isVerified", false),
                                verifiedUtrNumber = obj.optString("verifiedUtrNumber"),
                                premiumTier = obj.optString("premiumTier", "FREE"),
                                noteText = obj.optString("noteText"),
                                noteMusic = obj.optString("noteMusic"),
                                followersCount = obj.optLong("followersCount", 0L),
                                followingCount = obj.optLong("followingCount", 0L),
                                profileBannerPreset = obj.optString("profileBannerPreset", "MIDNIGHT_SAPPHIRE"),
                                profileAccentHex = obj.optString("profileAccentHex", "INSTAGRAM_BLUE"),
                                vibeAuraMood = obj.optString("vibeAuraMood", "CREATOR_GRIND"),
                                creatorUpiId = obj.optString("creatorUpiId", ""),
                                districtOrTehsil = obj.optString("districtOrTehsil", "Satna / Panna"),
                                radiusKm = obj.optInt("radiusKm", 25),
                                noteVoiceDurationSec = obj.optInt("noteVoiceDurationSec", 0),
                                pronouns = obj.optString("pronouns", "")
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
        inMemoryAccountsCache = storedList
        return storedList
    }

    // Cross-ID Bidirectional Follow Graph
    fun isFollowingAccount(context: Context, followerUsername: String, targetUsername: String): Boolean {
        val f = followerUsername.trim().removePrefix("@").lowercase()
        val t = targetUsername.trim().removePrefix("@").lowercase()
        if (f == t) return true
        return getAllFollowEdges(context).contains("$f->$t")
    }

    fun getFollowersHandles(context: Context, targetUsername: String): List<String> {
        val t = targetUsername.trim().removePrefix("@").lowercase()
        return getAllFollowEdges(context)
            .filter { it.endsWith("->$t") }
            .map { it.substringBefore("->") }
            .distinct()
    }

    fun getFollowingHandles(context: Context, followerUsername: String): List<String> {
        val f = followerUsername.trim().removePrefix("@").lowercase()
        return getAllFollowEdges(context)
            .filter { it.startsWith("$f->") }
            .map { it.substringAfter("->") }
            .distinct()
    }

    fun toggleFollowAccount(context: Context, followerUsername: String, targetUsername: String): Boolean {
        val f = followerUsername.trim().removePrefix("@").lowercase()
        val t = targetUsername.trim().removePrefix("@").lowercase()
        if (f.isBlank() || t.isBlank() || f == t) return false

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val edges = getAllFollowEdges(context).toMutableSet()
        val key = "$f->$t"
        val nowFollowing = if (edges.contains(key)) {
            edges.remove(key)
            false
        } else {
            edges.add(key)
            true
        }

        val arr = JSONArray()
        edges.forEach { arr.put(it) }
        prefs.edit().putString(KEY_FOLLOW_EDGES, arr.toString()).apply()

        val updatedAccounts = getAllAccounts(context).map { acc ->
            val followersCount = getFollowersHandles(context, acc.username).size.toLong()
            val followingCount = getFollowingHandles(context, acc.username).size.toLong()
            acc.copy(followersCount = followersCount, followingCount = followingCount)
        }
        saveAccountsList(prefs, updatedAccounts)
        return nowFollowing
    }

    fun mergeServerFollowEdges(context: Context, activeServerEdges: Set<String>, removedServerEdges: Set<String> = emptySet()) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val merged = (getAllFollowEdges(context) + activeServerEdges) - removedServerEdges
        val arr = JSONArray()
        merged.forEach { arr.put(it) }
        prefs.edit().putString(KEY_FOLLOW_EDGES, arr.toString()).apply()

        val updatedAccounts = getAllAccounts(context).map { acc ->
            val followersCount = getFollowersHandles(context, acc.username).size.toLong()
            val followingCount = getFollowingHandles(context, acc.username).size.toLong()
            acc.copy(
                followersCount = maxOf(acc.followersCount, followersCount),
                followingCount = maxOf(acc.followingCount, followingCount)
            )
        }
        saveAccountsList(prefs, updatedAccounts)
    }

    private fun getAllFollowEdges(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_FOLLOW_EDGES, null) ?: return emptySet()
        return try {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    add(arr.optString(i))
                }
            }
        } catch (_: Exception) {
            emptySet()
        }
    }

    // Room + Bounded In-Memory StateFlow Caches (Replaces SharedPreferences JSON Blobs)
    private val inMemoryPostsFlow = MutableStateFlow<List<PostItem>>(emptyList())
    private val inMemoryStoriesFlow = MutableStateFlow<List<StoryItem>>(emptyList())
    private val inMemoryMessagesFlow = MutableStateFlow<List<ChatMessageItem>>(emptyList())
    private val roomHydrationStarted = AtomicBoolean(false)
    private val localDbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val cachedPostsState: StateFlow<List<PostItem>> = inMemoryPostsFlow.asStateFlow()
    val cachedStoriesState: StateFlow<List<StoryItem>> = inMemoryStoriesFlow.asStateFlow()
    val cachedMessagesState: StateFlow<List<ChatMessageItem>> = inMemoryMessagesFlow.asStateFlow()

    private fun ensureHydratedFromRoom(context: Context) {
        if (!roomHydrationStarted.compareAndSet(false, true)) return
        val appCtx = context.applicationContext
        localDbScope.launch {
            try {
                // Purge any legacy oversized JSON blobs from SharedPreferences
                val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                if (prefs.contains(KEY_POSTS) || prefs.contains(KEY_MESSAGES) || prefs.contains(KEY_STORIES)) {
                    prefs.edit()
                        .remove(KEY_POSTS)
                        .remove(KEY_MESSAGES)
                        .remove(KEY_STORIES)
                        .apply()
                }
                val db = VibeoLocalDatabase.getInstance(appCtx)
                val roomPosts = db.postDao().getAllPostsSync()
                    .map { it.toDomainModel() }
                    .filterNot { locallyDeletedPostIds.contains(it.id) }
                if (roomPosts.isNotEmpty()) {
                    val currentIds = inMemoryPostsFlow.value.map { it.id }.toSet()
                    val merged = (inMemoryPostsFlow.value + roomPosts.filterNot { it.id in currentIds }).take(200)
                    inMemoryPostsFlow.value = merged
                }
                val roomMessages = db.messageDao().getAllMessagesSync().map { it.toDomainModel() }
                if (roomMessages.isNotEmpty()) {
                    val currentMsgIds = inMemoryMessagesFlow.value.map { it.id }.toSet()
                    val mergedMsgs = (roomMessages.filterNot { it.id in currentMsgIds } + inMemoryMessagesFlow.value).takeLast(400)
                    inMemoryMessagesFlow.value = mergedMsgs
                }
            } catch (_: Exception) {
                // Safe fallback to in-memory cache if SQLite is unavailable
            }
        }
    }

    private val locallyDeletedPostIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val locallyDeletedStoryIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    // Cross-ID Shared Posts & Reels Persistence (Backed by Room PostDao + In-Memory Cache)
    fun saveSharedPost(context: Context, post: PostItem) {
        ensureHydratedFromRoom(context)
        locallyDeletedPostIds.remove(post.id)
        val current = inMemoryPostsFlow.value.toMutableList()
        val idx = current.indexOfFirst { it.id == post.id }
        if (idx >= 0) {
            current[idx] = post
        } else {
            current.add(0, post)
        }
        inMemoryPostsFlow.value = current.take(200)
        val appCtx = context.applicationContext
        localDbScope.launch {
            try {
                VibeoLocalDatabase.getInstance(appCtx)
                    .postDao()
                    .upsertPost(CachedPostEntity.fromDomainModel(post))
            } catch (_: Exception) {}
        }
    }

    fun deleteSharedPost(context: Context, postId: String) {
        ensureHydratedFromRoom(context)
        locallyDeletedPostIds.add(postId)
        inMemoryPostsFlow.value = inMemoryPostsFlow.value.filterNot { it.id == postId }
        val appCtx = context.applicationContext
        localDbScope.launch {
            try {
                VibeoLocalDatabase.getInstance(appCtx)
                    .postDao()
                    .deletePostById(postId)
            } catch (_: Exception) {}
        }
    }

    fun syncServerPostsSnapshot(context: Context, serverPosts: List<PostItem>) {
        ensureHydratedFromRoom(context)
        val serverMap = serverPosts
            .filterNot { locallyDeletedPostIds.contains(it.id) }
            .associateBy { it.id }
        val existingLocal = inMemoryPostsFlow.value.filterNot { locallyDeletedPostIds.contains(it.id) }
        val merged = buildList {
            // Preserve local order + local-only newly published posts/videos first, updating with server fields if present
            val seenIds = mutableSetOf<String>()
            existingLocal.forEach { localPost ->
                val serverMatch = serverMap[localPost.id]
                if (serverMatch != null) {
                    // Keep local file:// video/image path if it exists locally on disk so playback never breaks
                    val keepLocalMedia = localPost.mediaUrls.startsWith("file://") &&
                        com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(localPost.mediaUrls)
                    add(
                        if (keepLocalMedia) serverMatch.copy(mediaUrls = localPost.mediaUrls)
                        else serverMatch
                    )
                } else {
                    add(localPost)
                }
                seenIds.add(localPost.id)
            }
            serverPosts.forEach { sPost ->
                if (!locallyDeletedPostIds.contains(sPost.id) && seenIds.add(sPost.id)) {
                    add(sPost)
                }
            }
        }.take(200)
        if (inMemoryPostsFlow.value == merged) return
        inMemoryPostsFlow.value = merged
        val appCtx = context.applicationContext
        localDbScope.launch {
            try {
                val dao = VibeoLocalDatabase.getInstance(appCtx).postDao()
                dao.clearAllPosts()
                dao.upsertPosts(merged.map { CachedPostEntity.fromDomainModel(it) })
            } catch (_: Exception) {}
        }
    }

    fun getAllSharedPosts(context: Context, viewerUsername: String): List<PostItem> {
        ensureHydratedFromRoom(context)
        val edges = getAllFollowEdges(context)
        val viewer = viewerUsername.trim().removePrefix("@").lowercase()
        return inMemoryPostsFlow.value.map { post ->
            val creatorClean = post.creatorUsername.lowercase()
            val isFollowing = viewer.isBlank() || viewer == creatorClean || edges.contains("$viewer->$creatorClean")
            val likedSet = post.likedUsersSet
            val savedSet = post.savedUsersSet
            val viewerLiked = if (viewer.isNotBlank() && likedSet.isNotEmpty()) likedSet.contains(viewer) else post.isLiked
            val viewerSaved = if (viewer.isNotBlank() && savedSet.isNotEmpty()) savedSet.contains(viewer) else post.isSaved
            post.copy(
                likesCount = maxOf(post.likesCount, likedSet.size.toLong()),
                isLiked = viewerLiked,
                isSaved = viewerSaved,
                isFollowingCreator = isFollowing
            )
        }
    }

    // Cross-ID Shared Stories & Interactive Polls Persistence (Bounded In-Memory + Firestore Offline Cache)
    fun saveSharedStory(context: Context, story: StoryItem) {
        ensureHydratedFromRoom(context)
        locallyDeletedStoryIds.remove(story.id)
        val current = inMemoryStoriesFlow.value.toMutableList()
        val idx = current.indexOfFirst { it.id == story.id }
        if (idx >= 0) {
            current[idx] = story
        } else {
            current.add(0, story)
        }
        inMemoryStoriesFlow.value = current.take(60)
    }

    fun deleteSharedStory(context: Context, storyId: String) {
        ensureHydratedFromRoom(context)
        locallyDeletedStoryIds.add(storyId)
        inMemoryStoriesFlow.value = inMemoryStoriesFlow.value.filterNot { it.id == storyId }
    }

    fun syncServerStoriesSnapshot(context: Context, serverStories: List<StoryItem>) {
        ensureHydratedFromRoom(context)
        val serverMap = serverStories
            .filterNot { locallyDeletedStoryIds.contains(it.id) }
            .associateBy { it.id }
        val existingLocal = inMemoryStoriesFlow.value.filterNot { locallyDeletedStoryIds.contains(it.id) }
        val merged = buildList {
            val seenIds = mutableSetOf<String>()
            existingLocal.forEach { localStory ->
                val serverMatch = serverMap[localStory.id]
                if (serverMatch != null) {
                    val keepLocalMedia = localStory.mediaUrl.startsWith("file://") &&
                        com.example.ui.components.InstagramImageProcessor.isVideoMediaUrl(localStory.mediaUrl)
                    add(
                        if (keepLocalMedia) serverMatch.copy(mediaUrl = localStory.mediaUrl)
                        else serverMatch
                    )
                } else {
                    add(localStory)
                }
                seenIds.add(localStory.id)
            }
            serverStories.forEach { sStory ->
                if (!locallyDeletedStoryIds.contains(sStory.id) && seenIds.add(sStory.id)) {
                    add(sStory)
                }
            }
        }.take(60)
        if (inMemoryStoriesFlow.value != merged) {
            inMemoryStoriesFlow.value = merged
        }
    }

    fun getAllSharedStories(context: Context): List<StoryItem> {
        ensureHydratedFromRoom(context)
        return inMemoryStoriesFlow.value
    }

    fun canonicalThreadId(userA: String, userB: String): String {
        val a = userA.trim().removePrefix("@").lowercase()
        val b = userB.trim().removePrefix("@").lowercase()
        return if (a <= b) "dm_${a}__${b}" else "dm_${b}__${a}"
    }

    // Cross-ID Messages Persistence (Backed by Room MessageDao + In-Memory Cache)
    fun appendCrossMessage(context: Context, message: ChatMessageItem) {
        ensureHydratedFromRoom(context)
        val current = inMemoryMessagesFlow.value.toMutableList()
        val idx = current.indexOfFirst {
            it.id == message.id ||
                (message.clientMessageId.isNotBlank() && it.clientMessageId == message.clientMessageId)
        }
        if (idx >= 0) {
            current[idx] = message
        } else {
            current.add(message)
        }
        inMemoryMessagesFlow.value = current.takeLast(400)
        val appCtx = context.applicationContext
        localDbScope.launch {
            try {
                VibeoLocalDatabase.getInstance(appCtx)
                    .messageDao()
                    .upsertMessage(CachedMessageEntity.fromDomainModel(message))
            } catch (_: Exception) {}
        }
    }

    fun deleteCrossMessage(context: Context, messageId: String) {
        ensureHydratedFromRoom(context)
        inMemoryMessagesFlow.value = inMemoryMessagesFlow.value.filterNot { it.id == messageId }
        val appCtx = context.applicationContext
        localDbScope.launch {
            try {
                VibeoLocalDatabase.getInstance(appCtx)
                    .messageDao()
                    .deleteMessageById(messageId)
            } catch (_: Exception) {}
        }
    }

    fun syncServerMessagesSnapshot(context: Context, serverMessages: List<ChatMessageItem>) {
        ensureHydratedFromRoom(context)
        val serverMap = serverMessages.associateBy { it.id }
        val pendingLocal = inMemoryMessagesFlow.value.filter {
            it.deliveryState == "QUEUED" && !serverMap.containsKey(it.id)
        }
        val bounded = (serverMessages + pendingLocal).takeLast(400)
        if (inMemoryMessagesFlow.value == bounded) return
        inMemoryMessagesFlow.value = bounded
        val appCtx = context.applicationContext
        localDbScope.launch {
            try {
                val dao = VibeoLocalDatabase.getInstance(appCtx).messageDao()
                dao.clearAllMessages()
                dao.upsertMessages(bounded.map { CachedMessageEntity.fromDomainModel(it) })
            } catch (_: Exception) {}
        }
    }

    private fun updateCrossMessageField(
        context: Context,
        messageId: String,
        transform: (ChatMessageItem) -> ChatMessageItem
    ) {
        ensureHydratedFromRoom(context)
        var updatedMsg: ChatMessageItem? = null
        inMemoryMessagesFlow.value = inMemoryMessagesFlow.value.map { msg ->
            if (msg.id == messageId) transform(msg).also { updatedMsg = it } else msg
        }
        updatedMsg?.let { msg ->
            val appCtx = context.applicationContext
            localDbScope.launch {
                try {
                    VibeoLocalDatabase.getInstance(appCtx)
                        .messageDao()
                        .upsertMessage(CachedMessageEntity.fromDomainModel(msg))
                } catch (_: Exception) {}
            }
        }
    }

    fun updateCrossMessageReaction(context: Context, messageId: String, emoji: String) {
        updateCrossMessageField(context, messageId) { it.copy(reactionEmoji = emoji) }
    }

    fun updateCrossMessageText(context: Context, messageId: String, newText: String) {
        updateCrossMessageField(context, messageId) { it.copy(text = newText) }
    }

    fun markThreadMessagesSeen(context: Context, threadId: String, viewerUsername: String) {
        ensureHydratedFromRoom(context)
        val cleanViewer = viewerUsername.trim().removePrefix("@").lowercase()
        if (threadId.isBlank() || cleanViewer.isBlank()) return
        val updatedEntities = mutableListOf<CachedMessageEntity>()
        inMemoryMessagesFlow.value = inMemoryMessagesFlow.value.map { msg ->
            val isSameThread = msg.threadId.equals(threadId, ignoreCase = true)
            val isIncoming = !msg.senderUsername.equals(cleanViewer, ignoreCase = true)
            if (isSameThread && isIncoming && !msg.isSeen) {
                msg.copy(isSeen = true, deliveryState = "SEEN").also { updatedEntities.add(CachedMessageEntity.fromDomainModel(it)) }
            } else {
                msg
            }
        }
        if (updatedEntities.isNotEmpty()) {
            val appCtx = context.applicationContext
            localDbScope.launch {
                try {
                    val dao = VibeoLocalDatabase.getInstance(appCtx).messageDao()
                    dao.upsertMessages(updatedEntities)
                } catch (_: Exception) {}
            }
        }
    }

    fun getMessagesForAccount(context: Context, myUsername: String): List<ChatMessageItem> {
        ensureHydratedFromRoom(context)
        val cleanMe = myUsername.trim().removePrefix("@").lowercase()
        val accountsMap = getAllAccounts(context).associateBy { it.username.lowercase() }
        return inMemoryMessagesFlow.value
            .filter {
                it.senderUsername.equals(cleanMe, ignoreCase = true) ||
                    it.receiverUsername.equals(cleanMe, ignoreCase = true) ||
                    it.receiverUsername.equals("ALL_BROADCAST", ignoreCase = true)
            }
            .map { msg ->
                val isSentByMe = msg.senderUsername.equals(cleanMe, ignoreCase = true)
                val otherHandle = if (msg.receiverUsername == "ALL_BROADCAST") {
                    msg.senderUsername
                } else if (isSentByMe) {
                    msg.receiverUsername
                } else {
                    msg.senderUsername
                }
                val otherProfile = accountsMap[otherHandle.lowercase()]
                msg.copy(
                    peerUsername = otherHandle,
                    peerFullName = otherProfile?.fullName ?: otherHandle.replaceFirstChar { it.uppercase() },
                    peerAvatar = otherProfile?.avatarUrl?.ifBlank { null }
                        ?: msg.peerAvatar.ifBlank { VibeoConstants.DEFAULT_AVATAR_URL }
                )
            }
    }

    // Live Cross-ID Notifications Persistence (Likes, Comments, Follows, Gifts, Collabs)
    fun appendCrossNotification(
        context: Context,
        targetUsername: String,
        notification: ActivityNotificationItem
    ) {
        val cleanTarget = targetUsername.trim().removePrefix("@").lowercase()
        if (cleanTarget.isBlank() || notification.actorUsername.equals(cleanTarget, ignoreCase = true)) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "${KEY_NOTIFICATIONS}_$cleanTarget"
        val current = getNotificationsForAccount(context, cleanTarget).toMutableList()
        current.removeAll { it.id == notification.id }
        current.add(0, notification)
        val arr = JSONArray()
        current.take(40).forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("category", n.category)
                    put("actorUsername", n.actorUsername)
                    put("actorAvatar", n.actorAvatar)
                    put("actionText", n.actionText)
                    put("timeAgo", n.timeAgo)
                    put("postThumbnail", n.postThumbnail)
                    put("isFollowingBack", n.isFollowingBack)
                }
            )
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    // Shared Comments Persistence Across All Accounts & Devices
    fun saveSharedComment(context: Context, comment: CommentItem) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = getAllSharedComments(context).toMutableList()
        val idx = current.indexOfFirst { it.id == comment.id }
        if (idx >= 0) {
            current[idx] = comment
        } else {
            current.add(0, comment)
        }
        writeSharedComments(prefs, current)
    }

    fun deleteSharedComment(context: Context, commentId: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val filtered = getAllSharedComments(context).filterNot { it.id == commentId }
        writeSharedComments(prefs, filtered)
    }

    fun syncServerCommentsSnapshot(context: Context, serverComments: List<CommentItem>) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        writeSharedComments(prefs, serverComments)
    }

    fun getAllSharedComments(context: Context): List<CommentItem> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_COMMENTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CommentItem(
                            id = o.optString("id"),
                            userId = o.optString("userId"),
                            postId = o.optString("postId"),
                            authorUsername = o.optString("authorUsername"),
                            authorAvatar = o.optString("authorAvatar"),
                            content = o.optString("content"),
                            likesCount = o.optLong("likesCount", 0L),
                            isLiked = o.optBoolean("isLiked", false),
                            isPinned = o.optBoolean("isPinned", false),
                            replyToUsername = o.optString("replyToUsername", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeSharedComments(prefs: android.content.SharedPreferences, list: List<CommentItem>) {
        val arr = JSONArray()
        list.take(200).forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("userId", c.userId)
                    put("postId", c.postId)
                    put("authorUsername", c.authorUsername)
                    put("authorAvatar", c.authorAvatar)
                    put("content", c.content)
                    put("likesCount", c.likesCount)
                    put("isLiked", c.isLiked)
                    put("isPinned", c.isPinned)
                    put("replyToUsername", c.replyToUsername)
                }
            )
        }
        prefs.edit().putString(KEY_COMMENTS, arr.toString()).apply()
    }

    fun getNotificationsForAccount(context: Context, targetUsername: String): List<ActivityNotificationItem> {
        val cleanTarget = targetUsername.trim().removePrefix("@").lowercase()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "${KEY_NOTIFICATIONS}_$cleanTarget"
        val raw = prefs.getString(key, null) ?: return emptyList()
        val followEdges = getAllFollowEdges(context)
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val actor = o.optString("actorUsername")
                    val isFollowingBack = followEdges.contains("$cleanTarget->${actor.lowercase()}")
                    add(
                        ActivityNotificationItem(
                            id = o.optString("id"),
                            category = o.optString("category", "Likes"),
                            actorUsername = actor,
                            actorAvatar = o.optString("actorAvatar"),
                            actionText = o.optString("actionText"),
                            timeAgo = o.optString("timeAgo", "Just now"),
                            postThumbnail = o.optString("postThumbnail", ""),
                            isFollowingBack = isFollowingBack
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun recordProfileVisit(context: Context, visitor: UserProfile, targetUsername: String) {
        if (visitor.username.equals(targetUsername, ignoreCase = true)) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "${KEY_VISITORS}_${targetUsername.lowercase()}"
        val current = getProfileVisitors(context, targetUsername).toMutableList()
        current.removeAll { it.username.equals(visitor.username, ignoreCase = true) }
        current.add(
            0,
            ProfileVisitorItem(
                username = visitor.username,
                fullName = visitor.fullName,
                avatarUrl = visitor.avatarUrl,
                visitedTimeAgo = "Just now",
                actionNote = "Viewed your profile & Vibe Aura",
                isVerified = visitor.isVerified
            )
        )
        val arr = JSONArray()
        current.take(25).forEach { v ->
            arr.put(
                JSONObject().apply {
                    put("username", v.username)
                    put("fullName", v.fullName)
                    put("avatarUrl", v.avatarUrl)
                    put("visitedTimeAgo", v.visitedTimeAgo)
                    put("actionNote", v.actionNote)
                    put("isVerified", v.isVerified)
                }
            )
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    fun getProfileVisitors(context: Context, targetUsername: String): List<ProfileVisitorItem> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "${KEY_VISITORS}_${targetUsername.lowercase()}"
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ProfileVisitorItem(
                            username = o.optString("username"),
                            fullName = o.optString("fullName"),
                            avatarUrl = o.optString("avatarUrl"),
                            visitedTimeAgo = o.optString("visitedTimeAgo", "Recently"),
                            actionNote = o.optString("actionNote", "Checked your profile"),
                            isVerified = o.optBoolean("isVerified", false)
                        )
                    )
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}

data class LiveOtaConfig(
    val otaVersion: String = "v${com.example.BuildConfig.VERSION_NAME}-OTA",
    val latestVersionCode: Int = com.example.BuildConfig.VERSION_CODE,
    val releaseTitle: String = "Balanced Floating Dock, Instagram Themes & Cloud Sync",
    val releaseHighlights: List<String> = emptyList(),
    val otaBannerText: String = "⚡ Vibeo Max v${com.example.BuildConfig.VERSION_NAME} • Live Cloud OTA Active",
    val activeCouponsCsv: String = "DIWALI100,VIBEO50,ANUJVIP,BOOST25",
    val updateUrl: String = "",
    val diwaliFestiveMode: Boolean = false,
    val minimalStudioUiEnabled: Boolean = true,
    val homeFeedFiltersEnabled: Boolean = true,
    val upiDealsEnabled: Boolean = true,
    val themePresetId: String = "OBSIDIAN_GREY",
    val accentPresetId: String = "INSTAGRAM_BLUE",
    val updatedBy: String = "",
    val updatedAtMs: Long = 0L
) {
    val isRemoteUpdateAvailable: Boolean
        get() = latestVersionCode > com.example.BuildConfig.VERSION_CODE

    val activeCouponsList: List<String>
        get() = activeCouponsCsv
            .split(",")
            .map { it.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .distinct()

    companion object {
        fun isCompatibleOtaPayload(otaVersion: String): Boolean = otaVersion.isNotBlank()

        fun fromMap(map: Map<String, Any?>): LiveOtaConfig {
            val ver = (map["otaVersion"] as? String)?.takeIf { it.isNotBlank() }
                ?: "v${com.example.BuildConfig.VERSION_NAME}-OTA"
            val code = (map["latestVersionCode"] as? Number)?.toInt()
                ?: com.example.BuildConfig.VERSION_CODE
            val highlightsRaw = map["releaseHighlights"]
            val highlights = when (highlightsRaw) {
                is List<*> -> highlightsRaw.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
                is String -> highlightsRaw.split("||").map { it.trim() }.filter { it.isNotEmpty() }
                else -> emptyList()
            }
            return LiveOtaConfig(
                otaVersion = ver,
                latestVersionCode = code,
                releaseTitle = (map["releaseTitle"] as? String).orEmpty(),
                releaseHighlights = highlights,
                otaBannerText = (map["otaBannerText"] as? String)?.takeIf { it.isNotBlank() }
                    ?: (map["bio"] as? String)?.takeIf { it.isNotBlank() }
                    ?: "⚡ Vibeo Max v${com.example.BuildConfig.VERSION_NAME} • Live Cloud OTA Active",
                activeCouponsCsv = (map["activeCoupons"] as? String)?.takeIf { it.isNotBlank() }
                    ?: "DIWALI100,VIBEO50,ANUJVIP,BOOST25",
                updateUrl = (map["updateUrl"] as? String).orEmpty(),
                diwaliFestiveMode = map["diwaliFestiveMode"] as? Boolean ?: false,
                minimalStudioUiEnabled = map["minimalStudioUiEnabled"] as? Boolean ?: true,
                homeFeedFiltersEnabled = map["homeFeedFiltersEnabled"] as? Boolean ?: true,
                upiDealsEnabled = map["upiDealsEnabled"] as? Boolean ?: true,
                themePresetId = (map["themePresetId"] as? String)?.takeIf { it.isNotBlank() }
                    ?: (map["themePreset"] as? String)?.takeIf { it.isNotBlank() }
                    ?: "OBSIDIAN_GREY",
                accentPresetId = (map["accentPresetId"] as? String)?.takeIf { it.isNotBlank() }
                    ?: (map["accentPreset"] as? String)?.takeIf { it.isNotBlank() }
                    ?: "INSTAGRAM_BLUE",
                updatedBy = (map["updatedBy"] as? String).orEmpty(),
                updatedAtMs = (map["updatedAtMs"] as? Number)?.toLong() ?: 0L
            )
        }
    }
}

fun isUpiActivityResultVerified(resultCode: Int, responseStr: String?): Boolean {
    if (resultCode != android.app.Activity.RESULT_OK) return false
    val trimmed = responseStr?.trim().orEmpty()
    if (trimmed.isBlank()) return false
    val lower = trimmed.lowercase()
    if (lower.contains("fail") || lower.contains("cancel") || lower.contains("declined") || lower.contains("abort")) {
        return false
    }
    if (lower.contains("status=submitted") || lower.contains("status=pending")) {
        return false
    }
    val hasGatewayStatusSuccess = lower.contains("status=success") || lower.contains("responsecode=00")
    val hasGatewayTxnRef = lower.contains("txnref=") || lower.contains("txnId=".lowercase()) || lower.contains("approvalrefno=")
    return hasGatewayStatusSuccess && (hasGatewayTxnRef || lower.contains("status=success"))
}

