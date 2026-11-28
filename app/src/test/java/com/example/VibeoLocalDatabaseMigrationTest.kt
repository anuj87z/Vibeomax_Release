package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CreatorDraftEntity
import com.example.data.local.PendingOfflineActionEntity
import com.example.data.local.VibeoLocalDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VibeoLocalDatabaseMigrationTest {

    @Test
    fun `MIGRATION_1_2 preserves cached posts and messages and creates v2 tables`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "vibeo_migration_test_${System.nanoTime()}.db"

        // 1. Create a v1 SQLite database manually with pre-existing rows
        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `cached_posts` (
                                `id` TEXT NOT NULL,
                                `userId` TEXT NOT NULL,
                                `creatorUsername` TEXT NOT NULL,
                                `creatorAvatar` TEXT NOT NULL,
                                `isCreatorVerified` INTEGER NOT NULL,
                                `creatorPremiumTier` TEXT NOT NULL,
                                `creatorBannerPreset` TEXT NOT NULL,
                                `mediaUrls` TEXT NOT NULL,
                                `mediaType` TEXT NOT NULL,
                                `caption` TEXT NOT NULL,
                                `location` TEXT NOT NULL,
                                `audioTitle` TEXT NOT NULL,
                                `filterPreset` TEXT NOT NULL,
                                `brightness` REAL NOT NULL,
                                `contrast` REAL NOT NULL,
                                `saturation` REAL NOT NULL,
                                `vignette` REAL NOT NULL,
                                `likesCount` INTEGER NOT NULL,
                                `commentsCount` INTEGER NOT NULL,
                                `viewsCount` INTEGER NOT NULL,
                                `isLiked` INTEGER NOT NULL,
                                `isSaved` INTEGER NOT NULL,
                                `isFavoriteCreator` INTEGER NOT NULL,
                                `isFollowingCreator` INTEGER NOT NULL,
                                `taggedUsers` TEXT NOT NULL,
                                `collaboratorUsername` TEXT NOT NULL,
                                `isPinned` INTEGER NOT NULL,
                                `giftStarsCount` INTEGER NOT NULL,
                                `exploreCategory` TEXT NOT NULL,
                                `likedByUserIds` TEXT NOT NULL,
                                `savedByUserIds` TEXT NOT NULL,
                                `isSpotlightBoosted` INTEGER NOT NULL,
                                `guaranteedReachTarget` INTEGER NOT NULL,
                                `creatorPostNumber` INTEGER NOT NULL,
                                `voiceoverAudioUrl` TEXT NOT NULL,
                                `musicVolume` REAL NOT NULL,
                                `voiceoverVolume` REAL NOT NULL,
                                `districtOrTehsil` TEXT NOT NULL,
                                `radiusKm` INTEGER NOT NULL,
                                `creatorUpiId` TEXT NOT NULL,
                                `createdAtEpochMs` INTEGER NOT NULL,
                                `thumbnailUrl` TEXT NOT NULL,
                                `aiTags` TEXT NOT NULL,
                                `aiMood` TEXT NOT NULL,
                                `aiMusicVibe` TEXT NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `cached_messages` (
                                `id` TEXT NOT NULL,
                                `userId` TEXT NOT NULL,
                                `threadId` TEXT NOT NULL,
                                `peerUsername` TEXT NOT NULL,
                                `peerFullName` TEXT NOT NULL,
                                `peerAvatar` TEXT NOT NULL,
                                `peerOnline` INTEGER NOT NULL,
                                `inboxCategory` TEXT NOT NULL,
                                `senderId` TEXT NOT NULL,
                                `text` TEXT NOT NULL,
                                `mediaUrl` TEXT NOT NULL,
                                `voiceDurationSec` INTEGER NOT NULL,
                                `replyToText` TEXT NOT NULL,
                                `reactionEmoji` TEXT NOT NULL,
                                `isSeen` INTEGER NOT NULL,
                                `createdAtEpochMs` INTEGER NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO cached_posts (
                                id, userId, creatorUsername, creatorAvatar, isCreatorVerified,
                                creatorPremiumTier, creatorBannerPreset, mediaUrls, mediaType, caption,
                                location, audioTitle, filterPreset, brightness, contrast, saturation,
                                vignette, likesCount, commentsCount, viewsCount, isLiked, isSaved,
                                isFavoriteCreator, isFollowingCreator, taggedUsers, collaboratorUsername,
                                isPinned, giftStarsCount, exploreCategory, likedByUserIds, savedByUserIds,
                                isSpotlightBoosted, guaranteedReachTarget, creatorPostNumber, voiceoverAudioUrl,
                                musicVolume, voiceoverVolume, districtOrTehsil, radiusKm, creatorUpiId,
                                createdAtEpochMs, thumbnailUrl, aiTags, aiMood, aiMusicVibe
                            ) VALUES (
                                'post_v1_preserved', 'uid_1', 'creator1', '', 0,
                                'FREE', 'MIDNIGHT_SAPPHIRE', 'https://example.com/1.jpg', 'IMAGE', 'Migrated Caption',
                                '', 'Original Audio', 'Original', 0.0, 1.0, 1.0,
                                0.0, 5, 2, 10, 0, 0,
                                0, 1, '', '',
                                0, 0, 'For You', '', '',
                                0, 0, 1, '',
                                0.7, 1.0, 'Satna', 25, '',
                                1700000000000, '', '', '', ''
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO cached_messages (
                                id, userId, threadId, peerUsername, peerFullName, peerAvatar, peerOnline,
                                inboxCategory, senderId, text, mediaUrl, voiceDurationSec, replyToText,
                                reactionEmoji, isSeen, createdAtEpochMs
                            ) VALUES (
                                'msg_v1_preserved', 'uid_1', 'thread_1', 'peer1', 'Peer One', '', 0,
                                'PRIMARY', 'uid_1', 'Hello before migration', '', 0, '',
                                '', 0, 1700000000000
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v1Helper.writableDatabase.close()

        // 2. Reopen via Room v2 with MIGRATION_1_2
        val migratedDb = Room.databaseBuilder(context, VibeoLocalDatabase::class.java, dbName)
            .addMigrations(VibeoLocalDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        try {
            // 3. Verify pre-existing v1 rows survived non-destructively
            val posts = migratedDb.postDao().getAllPostsSync()
            assertEquals(1, posts.size)
            assertEquals("post_v1_preserved", posts.first().id)
            assertEquals("Migrated Caption", posts.first().caption)

            val msgs = migratedDb.messageDao().getAllMessagesSync()
            assertEquals(1, msgs.size)
            assertEquals("msg_v1_preserved", msgs.first().id)
            assertEquals("SENT", msgs.first().deliveryState)

            // 4. Verify new v2 pending_offline_actions table works
            val pending = PendingOfflineActionEntity(
                actionId = "act_1",
                ownerUid = "uid_1",
                actionType = "SEND_MESSAGE",
                targetId = "msg_queued_1",
                payloadJson = """{"text":"Offline queued message"}""",
                status = "PENDING",
                retryCount = 0
            )
            migratedDb.pendingOfflineActionDao().enqueue(pending)
            val queued = migratedDb.pendingOfflineActionDao().getRetryableActions("uid_1", "SEND_MESSAGE")
            assertEquals(1, queued.size)
            assertEquals("act_1", queued.first().actionId)

            // 5. Verify new v2 creator_drafts table works
            val draft = CreatorDraftEntity(
                draftId = "draft_1",
                ownerUid = "uid_1",
                mode = "REEL",
                mediaUrls = listOf("file:///tmp/clip.mp4"),
                caption = "Saved draft caption",
                location = "Bhopal",
                audioTitle = "Original Audio",
                filterPreset = "Original",
                brightness = 0f,
                contrast = 1f,
                saturation = 1f,
                vignette = 0f,
                isCloseFriendsStory = false,
                pollQuestion = "",
                pollOptionA = "A",
                pollOptionB = "B",
                questionStickerPrompt = "",
                taggedUsers = "",
                collaboratorUsername = "",
                isPinned = false,
                voiceoverAudioUrl = "",
                musicVolume = 0.7f,
                voiceoverVolume = 1.0f,
                districtOrTehsil = "Satna"
            )
            migratedDb.creatorDraftDao().saveDraft(draft)
            val observedDrafts = migratedDb.creatorDraftDao().observeDrafts("uid_1").first()
            assertEquals(1, observedDrafts.size)
            assertNotNull(migratedDb.creatorDraftDao().getLatestDraft("uid_1"))
            assertTrue(observedDrafts.first().mediaUrls.contains("file:///tmp/clip.mp4"))
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
