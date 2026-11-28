package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import com.example.data.model.PostItem
import com.example.ui.components.InstagramImageProcessor
import com.example.ui.components.SongTrackItem
import com.example.ui.components.VibeoMusicCatalog
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "VibeoAiService"

/**
 * Cloud AI Intelligence Layer powered by Firebase AI Logic (`Firebase.ai`) and App Check.
 * Uses lazy Gemini 3.x models with strict JSON schemas (`Schema.obj`), 45-60s timeouts,
 * cooperative coroutine cancellation, and transparent error propagation.
 */
class VibeoAiService(private val appContext: Context) {

    private val musicRecommendationSchema = Schema.obj(
        properties = mapOf(
            "detectedMood" to Schema.string(description = "Short 1-3 word vibe/mood detected from the media and caption (e.g., Sunset Chill, High-Energy Drive, Festive Celebration)"),
            "energyLevel" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH"),
                description = "Overall energy intensity of the post"
            ),
            "recommendedCategory" to Schema.enumeration(
                values = listOf("Bollywood", "Punjabi", "Phonk", "Hip-Hop", "Lo-Fi", "Pop & Trending", "Devotional"),
                description = "Best matching music category from Vibeo catalog"
            ),
            "reasonSummary" to Schema.string(description = "One short friendly sentence explaining why these songs match"),
            "matchedCatalogSongIds" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 exact song IDs picked from the provided catalog list"
            ),
            "searchQueries" to Schema.array(
                items = Schema.string(),
                description = "1 to 2 specific real song + artist search queries for fresh Indian or global trending tracks"
            ),
            "perSongReasons" to Schema.array(
                items = Schema.string(),
                description = "Short 2-5 word match reason badges corresponding to matchedCatalogSongIds"
            )
        ),
        optionalProperties = listOf("perSongReasons", "searchQueries")
    )

    private val postAutoTagSchema = Schema.obj(
        properties = mapOf(
            "aiTags" to Schema.array(
                items = Schema.string(),
                description = "4 to 8 lowercase semantic topic tags without # (e.g., cars, night_drive, street_food, fitness)"
            ),
            "aiMood" to Schema.string(description = "1-2 word emotional mood of the post"),
            "aiMusicVibe" to Schema.enumeration(
                values = listOf("Bollywood", "Punjabi", "Phonk", "Hip-Hop", "Lo-Fi", "Pop & Trending", "Devotional"),
                description = "Primary musical vibe associated with this post"
            ),
            "exploreCategory" to Schema.enumeration(
                values = listOf("For You", "Travel", "Music", "Fitness", "Food", "Fashion", "Tech", "Comedy", "Cars", "Art"),
                description = "Best Explore category for this post"
            )
        )
    )

    private val tasteInsightSchema = Schema.obj(
        properties = mapOf(
            "tasteSummary" to Schema.string(description = "Concise 1-2 sentence personalized summary of what this user enjoys watching and listening to"),
            "preferredTopics" to Schema.array(
                items = Schema.string(),
                description = "3 to 6 clean, readable interest topic labels (e.g., Night Drives, Travel Cinematics, Lo-Fi Vibes)"
            ),
            "musicMoods" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 preferred music genres from Bollywood, Punjabi, Phonk, Hip-Hop, Lo-Fi, Pop & Trending, Devotional"
            )
        )
    )

    private val musicRecommenderModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = musicRecommendationSchema
            }
        )
    }

    private val postAutoTaggerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = postAutoTagSchema
            }
        )
    }

    private val tasteRefinerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = tasteInsightSchema
            }
        )
    }

    /**
     * Analyzes Create Studio photo/video frame + caption + user's listening taste via Gemini
     * and returns real playable songs from VibeoMusicCatalog + worldwide live search.
     */
    suspend fun recommendMusicForCreation(
        mediaUrl: String,
        caption: String,
        creationMode: String,
        tasteProfile: UserTasteProfile
    ): Result<AiMusicRecommendationUiState.Success> {
        return try {
            val previewBitmap = withContext(Dispatchers.IO) {
                loadSmallPreviewBitmap(mediaUrl)
            }

            val catalogPromptList = VibeoMusicCatalog.allSongs.joinToString("\n") { s ->
                "- id=${s.id} | title=${s.title} | artist=${s.artist} | category=${s.category} | bpm=${s.bpm}"
            }
            val topUserMoods = VibeoRecommendationEngine.topMusicMoods(tasteProfile, 4)
            val userMoodContext = if (topUserMoods.isNotEmpty()) {
                "User's preferred music moods: ${topUserMoods.joinToString(", ")}."
            } else {
                "User has no prior listening history yet; prioritize viral Indian & global fits."
            }

            val promptText = buildString {
                appendLine("You are Vibeo Max's expert social-media music supervisor.")
                appendLine("Analyze the creator's $creationMode visual preview (if attached) and caption to recommend the best matching background songs.")
                appendLine("Caption: \"${caption.trim().ifBlank { "(No caption yet)" }}\"")
                appendLine(userMoodContext)
                appendLine("Pick 2 to 4 exact matching song IDs from this playable catalog:")
                appendLine(catalogPromptList)
                appendLine("Also suggest 1-2 real song+artist search queries that perfectly fit this mood.")
            }

            val response = withTimeout(45_000L) {
                musicRecommenderModel.generateContent(
                    content {
                        if (previewBitmap != null) {
                            image(previewBitmap)
                        }
                        text(promptText)
                    }
                )
            }

            val rawJson = response.text?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalStateException("Gemini returned an empty music recommendation."))

            val json = JSONObject(rawJson)
            val detectedMood = json.optString("detectedMood", "Trending Vibe").ifBlank { "Trending Vibe" }
            val energyLevel = json.optString("energyLevel", "MEDIUM")
            val recommendedCategory = json.optString("recommendedCategory", "Pop & Trending")
            val reasonSummary = json.optString("reasonSummary", "Matched to your media mood and vibe.")

            val catalogIds = mutableListOf<String>()
            val idsArray = json.optJSONArray("matchedCatalogSongIds")
            if (idsArray != null) {
                for (i in 0 until idsArray.length()) {
                    idsArray.optString(i).takeIf { it.isNotBlank() }?.let { catalogIds.add(it) }
                }
            }

            val perSongReasons = mutableListOf<String>()
            val reasonsArray = json.optJSONArray("perSongReasons")
            if (reasonsArray != null) {
                for (i in 0 until reasonsArray.length()) {
                    reasonsArray.optString(i).takeIf { it.isNotBlank() }?.let { perSongReasons.add(it) }
                }
            }

            val searchQueries = mutableListOf<String>()
            val queriesArray = json.optJSONArray("searchQueries")
            if (queriesArray != null) {
                for (i in 0 until queriesArray.length()) {
                    queriesArray.optString(i).takeIf { it.isNotBlank() }?.let { searchQueries.add(it) }
                }
            }

            val byId = VibeoMusicCatalog.allSongs.associateBy { it.id }
            val pickedTracks = mutableListOf<AiRecommendedTrack>()
            val seenIds = HashSet<String>()

            catalogIds.forEachIndexed { idx, id ->
                val song = byId[id]
                if (song != null && seenIds.add(song.id)) {
                    pickedTracks.add(
                        AiRecommendedTrack(
                            song = song,
                            matchReason = perSongReasons.getOrNull(idx) ?: detectedMood,
                            moodTag = song.category
                        )
                    )
                }
            }

            // Enrich with 1-2 live searchable tracks from Gemini's searchQueries
            if (searchQueries.isNotEmpty() && pickedTracks.size < 5) {
                val query = searchQueries.first()
                val liveHits = runCatching {
                    withTimeout(6_000L) {
                        VibeoMusicCatalog.searchWorldwideSongsRemote(query, "All Songs")
                    }
                }.getOrDefault(emptyList())
                liveHits.take(2).forEach { liveSong ->
                    if (seenIds.add(liveSong.id) && pickedTracks.size < 5) {
                        pickedTracks.add(
                            AiRecommendedTrack(
                                song = liveSong,
                                matchReason = "AI Pick • $detectedMood",
                                moodTag = recommendedCategory
                            )
                        )
                    }
                }
            }

            // Fill remaining slots from the AI-recommended catalog category if needed
            if (pickedTracks.size < 3) {
                VibeoMusicCatalog.allSongs
                    .filter { it.category.equals(recommendedCategory, ignoreCase = true) }
                    .forEach { song ->
                        if (seenIds.add(song.id) && pickedTracks.size < 4) {
                            pickedTracks.add(
                                AiRecommendedTrack(
                                    song = song,
                                    matchReason = detectedMood,
                                    moodTag = song.category
                                )
                            )
                        }
                    }
            }

            if (pickedTracks.isEmpty()) {
                return Result.failure(IllegalStateException("No matching songs found for this media."))
            }

            Result.success(
                AiMusicRecommendationUiState.Success(
                    detectedMood = detectedMood,
                    energyLevel = energyLevel,
                    recommendedCategory = recommendedCategory,
                    reasonSummary = reasonSummary,
                    tracks = pickedTracks.take(5)
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI music recommendation timed out", e)
            Result.failure(IllegalStateException("AI music suggestion timed out. Tap Retry to try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI music recommendation failed", e)
            Result.failure(e)
        }
    }

    /**
     * Generates hidden semantic metadata (aiTags, aiMood, aiMusicVibe, exploreCategory)
     * once at post publish time so posts without manual hashtags reach the right audience.
     */
    suspend fun autoTagPost(
        caption: String,
        mediaUrl: String,
        audioTitle: String,
        mediaType: String
    ): Result<AiPostMetadata> {
        return try {
            val previewBitmap = withContext(Dispatchers.IO) {
                loadSmallPreviewBitmap(mediaUrl)
            }
            val promptText = buildString {
                appendLine("Classify this Vibeo Max $mediaType post for scalable feed recommendations.")
                appendLine("Caption: \"${caption.trim().ifBlank { "(empty)" }}\"")
                appendLine("Audio: \"${audioTitle.trim().ifBlank { "Original Audio" }}\"")
                appendLine("Generate clean semantic aiTags (4-8 lowercase keywords), aiMood, aiMusicVibe, and exploreCategory.")
            }
            val response = withTimeout(45_000L) {
                postAutoTaggerModel.generateContent(
                    content {
                        if (previewBitmap != null) {
                            image(previewBitmap)
                        }
                        text(promptText)
                    }
                )
            }
            val rawJson = response.text?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalStateException("Empty auto-tag response from Gemini."))
            val json = JSONObject(rawJson)
            val tags = mutableListOf<String>()
            val tagsArray = json.optJSONArray("aiTags")
            if (tagsArray != null) {
                for (i in 0 until tagsArray.length()) {
                    val clean = VibeoRecommendationEngine.normalizeTag(tagsArray.optString(i))
                    if (clean.length >= 2) tags.add(clean)
                }
            }
            val aiMood = json.optString("aiMood", "Authentic").take(60)
            val aiMusicVibe = json.optString("aiMusicVibe", "Pop & Trending").take(80)
            val exploreCategory = json.optString("exploreCategory", "For You").take(60)
            Result.success(
                AiPostMetadata(
                    aiTags = tags.distinct().take(12),
                    aiMood = aiMood,
                    aiMusicVibe = aiMusicVibe,
                    exploreCategory = exploreCategory
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI post auto-tagging timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI post auto-tagging failed", e)
            Result.failure(e)
        }
    }

    /**
     * Synthesizes the user's recent interaction weights and liked/saved posts into a refined
     * AI Taste Summary, preferred topics, and music moods via Gemini.
     */
    suspend fun synthesizeTasteInsights(
        profile: UserTasteProfile,
        recentEngagedPosts: List<PostItem>
    ): Result<AiTasteInsightResult> {
        return try {
            val topTopicsSummary = profile.topicWeights.entries
                .sortedByDescending { it.value }
                .take(12)
                .joinToString(", ") { "${it.key} (${"%.1f".format(it.value)})" }
            val topMusicSummary = profile.musicMoodWeights.entries
                .sortedByDescending { it.value }
                .take(8)
                .joinToString(", ") { "${it.key} (${"%.1f".format(it.value)})" }
            val postsSummary = recentEngagedPosts.take(10).joinToString("\n") { p ->
                "- @${p.creatorUsername} [${p.mediaType}] audio=${p.audioTitle} category=${p.exploreCategory} caption=${p.caption.take(80)}"
            }

            val prompt = buildString {
                appendLine("Summarize this Vibeo Max user's personalized content and music taste.")
                appendLine("Weighted topic signals: ${topTopicsSummary.ifBlank { "Fresh user starting out" }}")
                appendLine("Weighted music mood signals: ${topMusicSummary.ifBlank { "Open to trending music" }}")
                if (postsSummary.isNotBlank()) {
                    appendLine("Recent engaged posts:")
                    appendLine(postsSummary)
                }
                appendLine("Return a warm 1-2 sentence tasteSummary, 3-6 readable preferredTopics, and 2-4 musicMoods.")
            }

            val response = withTimeout(45_000L) {
                tasteRefinerModel.generateContent(prompt)
            }
            val rawJson = response.text?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalStateException("Gemini returned an empty taste insight."))
            val json = JSONObject(rawJson)
            val summary = json.optString("tasteSummary", "").trim().take(400)
            val topics = mutableListOf<String>()
            json.optJSONArray("preferredTopics")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotBlank() }?.let { topics.add(it.take(36)) }
                }
            }
            val moods = mutableListOf<String>()
            json.optJSONArray("musicMoods")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotBlank() }?.let { moods.add(it.take(36)) }
                }
            }
            Result.success(
                AiTasteInsightResult(
                    tasteSummary = summary.ifBlank { "Your feed adapts as you watch Reels, save posts, and explore music." },
                    preferredTopics = topics.distinct().take(8),
                    musicMoods = moods.distinct().take(6)
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI taste synthesis timed out", e)
            Result.failure(IllegalStateException("AI Taste Insight timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI taste synthesis failed", e)
            Result.failure(e)
        }
    }

    /**
     * Loads a compact downscaled bitmap (max 512px, well under 20MB inline limit) for multimodal Gemini calls.
     */
    private fun loadSmallPreviewBitmap(mediaUrl: String): Bitmap? {
        val clean = mediaUrl.trim().substringBefore("|")
        if (clean.isBlank()) return null
        return runCatching {
            if (InstagramImageProcessor.isVideoMediaUrl(clean)) {
                val retriever = MediaMetadataRetriever()
                try {
                    when {
                        clean.startsWith("content://") -> retriever.setDataSource(appContext, Uri.parse(clean))
                        clean.startsWith("file://") -> retriever.setDataSource(Uri.parse(clean).path)
                        clean.startsWith("http://") || clean.startsWith("https://") -> retriever.setDataSource(clean, emptyMap())
                        else -> retriever.setDataSource(clean)
                    }
                    val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    frame?.let { downscaleBitmap(it, 512) }
                } finally {
                    runCatching { retriever.release() }
                }
            } else {
                val rawBytes = when {
                    clean.startsWith("content://") -> appContext.contentResolver.openInputStream(Uri.parse(clean))?.use { it.readBytes() }
                    clean.startsWith("file://") -> File(Uri.parse(clean).path ?: return null).takeIf { it.exists() }?.readBytes()
                    clean.startsWith("http://") || clean.startsWith("https://") -> {
                        val conn = (URL(clean).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 4_000
                            readTimeout = 4_000
                            instanceFollowRedirects = true
                        }
                        try {
                            if (conn.responseCode in 200..299) conn.inputStream.use { it.readBytes() } else null
                        } finally {
                            conn.disconnect()
                        }
                    }
                    else -> File(clean).takeIf { it.exists() }?.readBytes()
                } ?: return null
                decodeSampledBitmap(rawBytes, 512)
            }
        }.getOrNull()
    }

    private fun decodeSampledBitmap(bytes: ByteArray, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while ((bounds.outWidth / sample) > maxDim * 2 || (bounds.outHeight / sample) > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        return downscaleBitmap(decoded, maxDim)
    }

    private fun downscaleBitmap(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
        val targetW = (w * scale).toInt().coerceAtLeast(1)
        val targetH = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
