package com.example.data.local

import android.content.Context
import android.util.Log
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ChatMessageItem
import com.example.data.model.PostItem
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import java.util.Date

class VibeoTypeConverters {
    @TypeConverter
    fun fromStringList(list: List<String>?): String {
        val arr = JSONArray()
        list.orEmpty().forEach { item ->
            val clean = item.trim()
            if (clean.isNotEmpty()) arr.put(clean)
        }
        return arr.toString()
    }

    @TypeConverter
    fun toStringList(serialized: String?): List<String> {
        if (serialized.isNullOrBlank()) return emptyList()
        val trimmed = serialized.trim()
        if (trimmed.startsWith("[")) {
            return try {
                val arr = JSONArray(trimmed)
                buildList {
                    for (i in 0 until arr.length()) {
                        val value = arr.optString(i).trim()
                        if (value.isNotEmpty()) add(value)
                    }
                }
            } catch (e: Exception) {
                Log.w("VibeoTypeConverters", "Malformed JSON string list in cache: ${e.message}")
                emptyList()
            }
        }
        return trimmed
            .split("|", ",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }
}

@Entity(tableName = "cached_posts")
data class CachedPostEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val creatorUsername: String,
    val creatorAvatar: String,
    val isCreatorVerified: Boolean,
    val creatorPremiumTier: String,
    val creatorBannerPreset: String,
    val mediaUrls: String,
    val mediaType: String,
    val caption: String,
    val location: String,
    val audioTitle: String,
    val filterPreset: String,
    val brightness: Double,
    val contrast: Double,
    val saturation: Double,
    val vignette: Double,
    val likesCount: Long,
    val commentsCount: Long,
    val viewsCount: Long,
    val isLiked: Boolean,
    val isSaved: Boolean,
    val isFavoriteCreator: Boolean,
    val isFollowingCreator: Boolean,
    val taggedUsers: List<String>,
    val collaboratorUsername: String,
    val isPinned: Boolean,
    val giftStarsCount: Long,
    val exploreCategory: String,
    val likedByUserIds: List<String>,
    val savedByUserIds: List<String>,
    val isSpotlightBoosted: Boolean,
    val guaranteedReachTarget: Int,
    val creatorPostNumber: Int,
    val voiceoverAudioUrl: String,
    val musicVolume: Double,
    val voiceoverVolume: Double,
    val districtOrTehsil: String,
    val radiusKm: Int,
    val creatorUpiId: String,
    val createdAtEpochMs: Long,
    val thumbnailUrl: String = "",
    val aiTags: List<String> = emptyList(),
    val aiMood: String = "",
    val aiMusicVibe: String = ""
) {
    fun toDomainModel(): PostItem = PostItem(
        id = id,
        userId = userId,
        creatorUsername = creatorUsername,
        creatorAvatar = creatorAvatar,
        isCreatorVerified = isCreatorVerified,
        creatorPremiumTier = creatorPremiumTier,
        creatorBannerPreset = creatorBannerPreset,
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
        likesCount = likesCount,
        commentsCount = commentsCount,
        viewsCount = viewsCount,
        isLiked = isLiked,
        isSaved = isSaved,
        isFavoriteCreator = isFavoriteCreator,
        isFollowingCreator = isFollowingCreator,
        taggedUsers = taggedUsers,
        collaboratorUsername = collaboratorUsername,
        isPinned = isPinned,
        giftStarsCount = giftStarsCount,
        exploreCategory = exploreCategory,
        likedByUserIds = likedByUserIds,
        savedByUserIds = savedByUserIds,
        isSpotlightBoosted = isSpotlightBoosted,
        guaranteedReachTarget = guaranteedReachTarget,
        creatorPostNumber = creatorPostNumber,
        voiceoverAudioUrl = voiceoverAudioUrl,
        musicVolume = musicVolume,
        voiceoverVolume = voiceoverVolume,
        districtOrTehsil = districtOrTehsil,
        radiusKm = radiusKm,
        creatorUpiId = creatorUpiId,
        thumbnailUrl = thumbnailUrl,
        aiTags = aiTags,
        aiMood = aiMood,
        aiMusicVibe = aiMusicVibe,
        createdAt = Timestamp(Date(createdAtEpochMs))
    )

    companion object {
        fun fromDomainModel(post: PostItem): CachedPostEntity = CachedPostEntity(
            id = post.id,
            userId = post.userId,
            creatorUsername = post.creatorUsername,
            creatorAvatar = post.creatorAvatar,
            isCreatorVerified = post.isCreatorVerified,
            creatorPremiumTier = post.creatorPremiumTier,
            creatorBannerPreset = post.creatorBannerPreset,
            mediaUrls = post.mediaUrls,
            mediaType = post.mediaType,
            caption = post.caption,
            location = post.location,
            audioTitle = post.audioTitle,
            filterPreset = post.filterPreset,
            brightness = post.brightness,
            contrast = post.contrast,
            saturation = post.saturation,
            vignette = post.vignette,
            likesCount = post.likesCount,
            commentsCount = post.commentsCount,
            viewsCount = post.viewsCount,
            isLiked = post.isLiked,
            isSaved = post.isSaved,
            isFavoriteCreator = post.isFavoriteCreator,
            isFollowingCreator = post.isFollowingCreator,
            taggedUsers = post.taggedUsers,
            collaboratorUsername = post.collaboratorUsername,
            isPinned = post.isPinned,
            giftStarsCount = post.giftStarsCount,
            exploreCategory = post.exploreCategory,
            likedByUserIds = post.likedByUserIds,
            savedByUserIds = post.savedByUserIds,
            isSpotlightBoosted = post.isSpotlightBoosted,
            guaranteedReachTarget = post.guaranteedReachTarget,
            creatorPostNumber = post.creatorPostNumber,
            voiceoverAudioUrl = post.voiceoverAudioUrl,
            musicVolume = post.musicVolume,
            voiceoverVolume = post.voiceoverVolume,
            districtOrTehsil = post.districtOrTehsil,
            radiusKm = post.radiusKm,
            creatorUpiId = post.creatorUpiId,
            createdAtEpochMs = post.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            thumbnailUrl = post.thumbnailUrl,
            aiTags = post.aiTags,
            aiMood = post.aiMood,
            aiMusicVibe = post.aiMusicVibe
        )
    }
}

@Entity(tableName = "cached_messages")
data class CachedMessageEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val threadId: String,
    val peerUsername: String,
    val peerFullName: String,
    val peerAvatar: String,
    val peerOnline: Boolean,
    val inboxCategory: String,
    val senderId: String,
    val text: String,
    val mediaUrl: String,
    val voiceDurationSec: Long,
    val replyToText: String,
    val reactionEmoji: String,
    val isSeen: Boolean,
    val createdAtEpochMs: Long,
    val senderUsername: String = "",
    val receiverUsername: String = "",
    val recipientUid: String = "",
    val participantUids: List<String> = emptyList(),
    val deliveryState: String = "SENT",
    val clientMessageId: String = ""
) {
    fun toDomainModel(): ChatMessageItem = ChatMessageItem(
        id = id,
        userId = userId,
        threadId = threadId,
        peerUsername = peerUsername,
        peerFullName = peerFullName,
        peerAvatar = peerAvatar,
        peerOnline = peerOnline,
        inboxCategory = inboxCategory,
        senderId = senderId,
        text = text,
        mediaUrl = mediaUrl,
        voiceDurationSec = voiceDurationSec,
        replyToText = replyToText,
        reactionEmoji = reactionEmoji,
        isSeen = isSeen,
        senderUsername = senderUsername,
        receiverUsername = receiverUsername,
        recipientUid = recipientUid,
        participantUids = participantUids,
        deliveryState = deliveryState,
        clientMessageId = clientMessageId,
        createdAt = Timestamp(Date(createdAtEpochMs))
    )

    companion object {
        fun fromDomainModel(msg: ChatMessageItem): CachedMessageEntity = CachedMessageEntity(
            id = msg.id,
            userId = msg.userId,
            threadId = msg.threadId,
            peerUsername = msg.peerUsername,
            peerFullName = msg.peerFullName,
            peerAvatar = msg.peerAvatar,
            peerOnline = msg.peerOnline,
            inboxCategory = msg.inboxCategory,
            senderId = msg.senderId,
            text = msg.text,
            mediaUrl = msg.mediaUrl,
            voiceDurationSec = msg.voiceDurationSec,
            replyToText = msg.replyToText,
            reactionEmoji = msg.reactionEmoji,
            isSeen = msg.isSeen,
            createdAtEpochMs = msg.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            senderUsername = msg.senderUsername,
            receiverUsername = msg.receiverUsername,
            recipientUid = msg.recipientUid,
            participantUids = msg.participantUids,
            deliveryState = msg.deliveryState,
            clientMessageId = msg.clientMessageId
        )
    }
}

/**
 * Durable offline retry queue so unsent DMs, engagement actions, or media uploads
 * survive process death and flush idempotently when connectivity returns.
 */
@Entity(tableName = "pending_offline_actions")
data class PendingOfflineActionEntity(
    @PrimaryKey val actionId: String,
    val actionType: String, // "SEND_DM", "TOGGLE_LIKE", "UPLOAD_POST", etc.
    val ownerUid: String,
    val targetId: String,
    val payloadJson: String,
    val status: String = "PENDING", // PENDING, IN_FLIGHT, FAILED
    val retryCount: Int = 0,
    val lastError: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

/**
 * Durable Creator Studio draft preserving media selection, edits, caption, and settings
 * across app restarts or failed uploads.
 */
@Entity(tableName = "creator_drafts")
data class CreatorDraftEntity(
    @PrimaryKey val draftId: String,
    val ownerUid: String,
    val mode: String, // POST, REEL, STORY
    val mediaUrls: List<String>,
    val caption: String,
    val location: String,
    val audioTitle: String,
    val filterPreset: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val vignette: Float,
    val isCloseFriendsStory: Boolean,
    val pollQuestion: String,
    val pollOptionA: String,
    val pollOptionB: String,
    val questionStickerPrompt: String,
    val taggedUsers: String,
    val collaboratorUsername: String,
    val isPinned: Boolean,
    val voiceoverAudioUrl: String,
    val musicVolume: Float,
    val voiceoverVolume: Float,
    val districtOrTehsil: String,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Dao
interface PostDao {
    @Query("SELECT * FROM cached_posts ORDER BY isPinned DESC, createdAtEpochMs DESC LIMIT 200")
    fun observeAllPosts(): Flow<List<CachedPostEntity>>

    @Query("SELECT * FROM cached_posts ORDER BY isPinned DESC, createdAtEpochMs DESC LIMIT 200")
    fun getAllPostsSync(): List<CachedPostEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPost(post: CachedPostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertPostSync(post: CachedPostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPosts(posts: List<CachedPostEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertPostsSync(posts: List<CachedPostEntity>)

    @Query("DELETE FROM cached_posts WHERE id = :postId")
    suspend fun deletePostById(postId: String)

    @Query("DELETE FROM cached_posts WHERE id = :postId")
    fun deletePostByIdSync(postId: String)

    @Query("DELETE FROM cached_posts WHERE id NOT IN (SELECT id FROM cached_posts ORDER BY isPinned DESC, createdAtEpochMs DESC LIMIT :maxRows)")
    suspend fun trimToLimit(maxRows: Int = 200)

    @Query("DELETE FROM cached_posts")
    suspend fun clearAllPosts()

    @Query("DELETE FROM cached_posts")
    fun clearAllPostsSync()
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM cached_messages ORDER BY createdAtEpochMs ASC LIMIT 400")
    fun observeAllMessages(): Flow<List<CachedMessageEntity>>

    @Query("SELECT * FROM cached_messages ORDER BY createdAtEpochMs ASC LIMIT 400")
    fun getAllMessagesSync(): List<CachedMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: CachedMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertMessageSync(message: CachedMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(messages: List<CachedMessageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertMessagesSync(messages: List<CachedMessageEntity>)

    @Query("DELETE FROM cached_messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: String)

    @Query("DELETE FROM cached_messages WHERE id = :messageId")
    fun deleteMessageByIdSync(messageId: String)

    @Query("DELETE FROM cached_messages WHERE id NOT IN (SELECT id FROM cached_messages ORDER BY createdAtEpochMs DESC LIMIT :maxRows)")
    suspend fun trimToLimit(maxRows: Int = 400)

    @Query("DELETE FROM cached_messages")
    suspend fun clearAllMessages()

    @Query("DELETE FROM cached_messages")
    fun clearAllMessagesSync()
}

@Dao
interface PendingOfflineActionDao {
    @Query("SELECT * FROM pending_offline_actions WHERE ownerUid = :ownerUid AND status != 'COMPLETED' ORDER BY createdAtEpochMs ASC")
    fun observePendingActions(ownerUid: String): Flow<List<PendingOfflineActionEntity>>

    @Query("SELECT * FROM pending_offline_actions WHERE ownerUid = :ownerUid AND actionType = :actionType AND retryCount < :maxRetries ORDER BY createdAtEpochMs ASC")
    suspend fun getRetryableActions(ownerUid: String, actionType: String, maxRetries: Int = 5): List<PendingOfflineActionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(action: PendingOfflineActionEntity)

    @Query("UPDATE pending_offline_actions SET status = :status, retryCount = :retryCount, lastError = :error, updatedAtEpochMs = :updatedAt WHERE actionId = :actionId")
    suspend fun updateAttempt(actionId: String, status: String, retryCount: Int, error: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM pending_offline_actions WHERE actionId = :actionId")
    suspend fun remove(actionId: String)

    @Query("DELETE FROM pending_offline_actions WHERE ownerUid = :ownerUid")
    suspend fun clearForUser(ownerUid: String)

    @Query("DELETE FROM pending_offline_actions")
    suspend fun clearAll()
}

@Dao
interface CreatorDraftDao {
    @Query("SELECT * FROM creator_drafts WHERE ownerUid = :ownerUid ORDER BY updatedAtEpochMs DESC LIMIT 10")
    fun observeDrafts(ownerUid: String): Flow<List<CreatorDraftEntity>>

    @Query("SELECT * FROM creator_drafts WHERE draftId = :draftId LIMIT 1")
    suspend fun getDraft(draftId: String): CreatorDraftEntity?

    @Query("SELECT * FROM creator_drafts WHERE ownerUid = :ownerUid ORDER BY updatedAtEpochMs DESC LIMIT 1")
    suspend fun getLatestDraft(ownerUid: String): CreatorDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDraft(draft: CreatorDraftEntity)

    @Query("DELETE FROM creator_drafts WHERE draftId = :draftId")
    suspend fun deleteDraft(draftId: String)

    @Query("DELETE FROM creator_drafts WHERE ownerUid = :ownerUid")
    suspend fun clearForUser(ownerUid: String)

    @Query("DELETE FROM creator_drafts")
    suspend fun clearAll()
}

@Database(
    entities = [
        CachedPostEntity::class,
        CachedMessageEntity::class,
        PendingOfflineActionEntity::class,
        CreatorDraftEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(VibeoTypeConverters::class)
abstract class VibeoLocalDatabase : RoomDatabase() {
    abstract fun postDao(): PostDao
    abstract fun messageDao(): MessageDao
    abstract fun pendingOfflineActionDao(): PendingOfflineActionDao
    abstract fun creatorDraftDao(): CreatorDraftDao

    companion object {
        @Volatile
        private var INSTANCE: VibeoLocalDatabase? = null

        /**
         * Explicit non-destructive migration from v1 to v2.
         * Preserves all existing cached posts & messages while adding AI metadata,
         * message delivery tracking, durable offline outbox, and Studio drafts.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            private fun addColumnIfMissing(
                db: SupportSQLiteDatabase,
                table: String,
                column: String,
                columnDefinition: String
            ) {
                val existing = mutableSetOf<String>()
                db.query("PRAGMA table_info(`$table`)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0) {
                            existing.add(cursor.getString(nameIndex))
                        }
                    }
                }
                if (column !in existing) {
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $columnDefinition")
                }
            }

            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "cached_posts", "thumbnailUrl", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "cached_posts", "aiTags", "TEXT NOT NULL DEFAULT '[]'")
                addColumnIfMissing(db, "cached_posts", "aiMood", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "cached_posts", "aiMusicVibe", "TEXT NOT NULL DEFAULT ''")

                addColumnIfMissing(db, "cached_messages", "senderUsername", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "cached_messages", "receiverUsername", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "cached_messages", "recipientUid", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "cached_messages", "participantUids", "TEXT NOT NULL DEFAULT '[]'")
                addColumnIfMissing(db, "cached_messages", "deliveryState", "TEXT NOT NULL DEFAULT 'SENT'")
                addColumnIfMissing(db, "cached_messages", "clientMessageId", "TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pending_offline_actions (
                        actionId TEXT NOT NULL PRIMARY KEY,
                        actionType TEXT NOT NULL,
                        ownerUid TEXT NOT NULL,
                        targetId TEXT NOT NULL,
                        payloadJson TEXT NOT NULL,
                        status TEXT NOT NULL,
                        retryCount INTEGER NOT NULL,
                        lastError TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS creator_drafts (
                        draftId TEXT NOT NULL PRIMARY KEY,
                        ownerUid TEXT NOT NULL,
                        mode TEXT NOT NULL,
                        mediaUrls TEXT NOT NULL,
                        caption TEXT NOT NULL,
                        location TEXT NOT NULL,
                        audioTitle TEXT NOT NULL,
                        filterPreset TEXT NOT NULL,
                        brightness REAL NOT NULL,
                        contrast REAL NOT NULL,
                        saturation REAL NOT NULL,
                        vignette REAL NOT NULL,
                        isCloseFriendsStory INTEGER NOT NULL,
                        pollQuestion TEXT NOT NULL,
                        pollOptionA TEXT NOT NULL,
                        pollOptionB TEXT NOT NULL,
                        questionStickerPrompt TEXT NOT NULL,
                        taggedUsers TEXT NOT NULL,
                        collaboratorUsername TEXT NOT NULL,
                        isPinned INTEGER NOT NULL,
                        voiceoverAudioUrl TEXT NOT NULL,
                        musicVolume REAL NOT NULL,
                        voiceoverVolume REAL NOT NULL,
                        districtOrTehsil TEXT NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): VibeoLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VibeoLocalDatabase::class.java,
                    "vibeo_max_local_cache.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object FirestoreOfflineCacheConfig {
    @Volatile
    private var configured = false

    fun ensureConfigured(firestore: FirebaseFirestore) {
        if (configured) return
        synchronized(this) {
            if (configured) return
            try {
                val settings = FirebaseFirestoreSettings.Builder(firestore.firestoreSettings)
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(100L * 1024L * 1024L) // 100 MB native offline cache
                            .build()
                    )
                    .build()
                firestore.firestoreSettings = settings
            } catch (e: Exception) {
                Log.d("FirestoreOfflineCache", "Native cache already active: ${e.message}")
            } finally {
                configured = true
            }
        }
    }
}
