package com.example.data.ai

import com.example.data.model.PostItem
import com.example.ui.components.SongTrackItem
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

/**
 * Stage-1 Hybrid Recommendation Engine (0ms scroll latency, zero network per scroll).
 * Combines weighted interest tags, creator affinity, music vibe preferences, engagement velocity,
 * recency decay, and a 5% discovery mix so feeds scale smoothly across large user bases.
 */
object VibeoRecommendationEngine {

    private val hashtagRegex = Regex("#([A-Za-z0-9_]{2,32})")
    private val stopWords = setOf(
        "the", "and", "for", "with", "this", "that", "from", "your", "just", "very",
        "bhai", "mein", "hai", "hain", "karo", "kya", "original", "audio", "vibeo", "max"
    )

    private const val MAX_TOPICS = 50
    private const val MAX_MUSIC_MOODS = 25
    private const val MAX_CREATORS = 50
    private const val MAX_HIDDEN_POSTS = 150

    fun normalizeTag(raw: String): String =
        raw.trim()
            .removePrefix("#")
            .lowercase()
            .replace(Regex("[^a-z0-9_\\- ]"), "")
            .replace(Regex("\\s+"), "_")
            .take(32)

    fun extractPostTopics(post: PostItem): List<String> {
        val tags = LinkedHashSet<String>()

        post.aiTags.forEach { raw ->
            val clean = normalizeTag(raw)
            if (clean.length >= 2) tags.add(clean)
        }
        if (post.aiMood.isNotBlank()) {
            val clean = normalizeTag(post.aiMood)
            if (clean.length >= 2) tags.add(clean)
        }
        if (post.exploreCategory.isNotBlank() && !post.exploreCategory.equals("For You", ignoreCase = true)) {
            val clean = normalizeTag(post.exploreCategory)
            if (clean.length >= 2) tags.add(clean)
        }
        hashtagRegex.findAll(post.caption).forEach { match ->
            val clean = normalizeTag(match.groupValues[1])
            if (clean.length >= 2) tags.add(clean)
        }

        // Light fallback keyword extraction if post has no hashtags or AI tags yet
        if (tags.isEmpty() && post.caption.isNotBlank()) {
            post.caption.lowercase()
                .split(Regex("[^a-z0-9]+"))
                .filter { it.length in 4..18 && it !in stopWords }
                .take(4)
                .forEach { tags.add(it) }
        }
        return tags.take(12).toList()
    }

    fun detectMusicMood(audioTitle: String, fallbackVibe: String = ""): String {
        val combined = "$fallbackVibe $audioTitle".lowercase()
        return when {
            combined.contains("phonk") || combined.contains("drift") || combined.contains("brazil") -> "Phonk"
            combined.contains("punjabi") || combined.contains("aujla") || combined.contains("diljit") || combined.contains("sidhu") -> "Punjabi"
            combined.contains("lo-fi") || combined.contains("lofi") || combined.contains("chill") || combined.contains("ambient") || combined.contains("acoustic") -> "Lo-Fi"
            combined.contains("hip-hop") || combined.contains("hiphop") || combined.contains("rap") || combined.contains("trap") -> "Hip-Hop"
            combined.contains("devotional") || combined.contains("bhakti") || combined.contains("ram") || combined.contains("shiv") || combined.contains("hanuman") -> "Devotional"
            combined.contains("bollywood") || combined.contains("arijit") || combined.contains("kesariya") || combined.contains("romantic") || combined.contains("hindi") -> "Bollywood"
            combined.contains("pop") || combined.contains("trending") || combined.contains("dance") || combined.contains("party") -> "Pop & Trending"
            fallbackVibe.isNotBlank() -> fallbackVibe.trim().take(32)
            else -> ""
        }
    }

    fun recordSignal(
        profile: UserTasteProfile,
        post: PostItem,
        signal: TasteSignal
    ): UserTasteProfile {
        val delta = signal.deltaWeight
        val nextTopics = profile.topicWeights.toMutableMap()
        val postTopics = extractPostTopics(post)

        for (topic in postTopics) {
            val updated = ((nextTopics[topic] ?: 0.0) + delta).coerceIn(-12.0, 40.0)
            if (abs(updated) < 0.05) nextTopics.remove(topic) else nextTopics[topic] = updated
        }

        val nextCreators = profile.creatorAffinity.toMutableMap()
        val creatorKey = post.creatorUsername.trim().removePrefix("@").lowercase()
        if (creatorKey.isNotBlank()) {
            val creatorDelta = when (signal) {
                TasteSignal.FOLLOW -> delta * 1.4
                TasteSignal.NOT_INTERESTED -> -4.5
                TasteSignal.QUICK_SKIP -> -0.6
                else -> delta * 0.7
            }
            val updated = ((nextCreators[creatorKey] ?: 0.0) + creatorDelta).coerceIn(-12.0, 40.0)
            if (abs(updated) < 0.05) nextCreators.remove(creatorKey) else nextCreators[creatorKey] = updated
        }

        val nextMusic = profile.musicMoodWeights.toMutableMap()
        val mood = detectMusicMood(post.audioTitle, post.aiMusicVibe)
        if (mood.isNotBlank()) {
            val musicDelta = when (signal) {
                TasteSignal.AUDIO_TAP -> delta * 1.3
                TasteSignal.REPLAY, TasteSignal.WATCH_COMPLETE -> delta * 0.8
                TasteSignal.NOT_INTERESTED -> -2.0
                else -> delta * 0.45
            }
            val updated = ((nextMusic[mood] ?: 0.0) + musicDelta).coerceIn(-10.0, 35.0)
            if (abs(updated) < 0.05) nextMusic.remove(mood) else nextMusic[mood] = updated
        }

        val nextHidden = if (signal == TasteSignal.NOT_INTERESTED && post.id.isNotBlank()) {
            (listOf(post.id) + profile.notInterestedPostIds.filterNot { it == post.id }).take(MAX_HIDDEN_POSTS)
        } else {
            profile.notInterestedPostIds
        }

        return profile.copy(
            topicWeights = pruneMapByMagnitude(nextTopics, MAX_TOPICS),
            musicMoodWeights = pruneMapByMagnitude(nextMusic, MAX_MUSIC_MOODS),
            creatorAffinity = pruneMapByMagnitude(nextCreators, MAX_CREATORS),
            notInterestedPostIds = nextHidden
        )
    }

    fun recordAudioTaste(
        profile: UserTasteProfile,
        songTitle: String,
        category: String = "",
        delta: Double = TasteSignal.AUDIO_TAP.deltaWeight
    ): UserTasteProfile {
        val mood = detectMusicMood(songTitle, category).ifBlank { category.trim() }
        if (mood.isBlank()) return profile
        val nextMusic = profile.musicMoodWeights.toMutableMap()
        val updated = ((nextMusic[mood] ?: 0.0) + delta).coerceIn(-10.0, 35.0)
        nextMusic[mood] = updated
        return profile.copy(musicMoodWeights = pruneMapByMagnitude(nextMusic, MAX_MUSIC_MOODS))
    }

    fun removeHiddenPost(profile: UserTasteProfile, postId: String): UserTasteProfile {
        if (postId.isBlank()) return profile
        return profile.copy(
            notInterestedPostIds = profile.notInterestedPostIds.filterNot { it == postId }
        )
    }

    fun scorePost(
        post: PostItem,
        profile: UserTasteProfile,
        followedCreators: Set<String> = emptySet(),
        nowEpochMs: Long = System.currentTimeMillis(),
        sessionSalt: Int = 17
    ): Double {
        // 1. Topic & AI Semantic Tag Match (35%)
        val postTopics = extractPostTopics(post)
        val aiPreferredSet = profile.aiPreferredTopics.map { normalizeTag(it) }.toSet()
        var topicSignal = 0.0
        if (postTopics.isNotEmpty()) {
            var sum = 0.0
            for (tag in postTopics) {
                sum += (profile.topicWeights[tag] ?: 0.0)
                if (tag in aiPreferredSet) sum += 4.0
            }
            val avg = sum / postTopics.size
            topicSignal = (avg / 12.0).coerceIn(-1.0, 1.5)
        }

        // 2. Creator Affinity (25%)
        val creatorKey = post.creatorUsername.trim().removePrefix("@").lowercase()
        val isFollowed = creatorKey in followedCreators || post.isFollowingCreator
        val creatorWeight = profile.creatorAffinity[creatorKey] ?: 0.0
        val creatorSignal = ((creatorWeight / 12.0) + if (isFollowed) 0.45 else 0.0).coerceIn(-1.0, 1.5)

        // 3. Music Vibe & Engagement Velocity (20%)
        val musicMood = detectMusicMood(post.audioTitle, post.aiMusicVibe)
        val musicWeight = if (musicMood.isNotBlank()) (profile.musicMoodWeights[musicMood] ?: 0.0) else 0.0
        val aiMusicBoost = if (musicMood.isNotBlank() && profile.aiMusicMoods.any { it.equals(musicMood, ignoreCase = true) }) 0.35 else 0.0
        val musicScore = ((musicWeight / 10.0) + aiMusicBoost).coerceIn(-0.5, 1.0)
        val engagementRaw = post.likesCount * 1.0 + post.commentsCount * 2.5 + post.viewsCount * 0.08 + post.giftStarsCount * 3.0
        val engagementNorm = (ln(1.0 + engagementRaw.coerceAtLeast(0.0)) / 8.5).coerceIn(0.0, 1.2)
        val musicAndEngagementSignal = (musicScore * 0.45 + engagementNorm * 0.55)

        // 4. Freshness Decay (15%) — exponential half-life ~36 hours
        val createdMs = post.createdAt?.toDate()?.time ?: (nowEpochMs - 18L * 3600_000L)
        val ageHours = ((nowEpochMs - createdMs).coerceAtLeast(0L)) / 3_600_000.0
        val freshnessSignal = exp(-ageHours / 48.0).coerceIn(0.05, 1.0)

        // 5. Discovery Diversity Mix (5%) — deterministic per-session jitter to surface fresh creators
        val hash = abs((post.id.hashCode() * 31) xor (sessionSalt * 131)) % 1000
        val discoverySignal = hash / 1000.0

        return (topicSignal * 0.35) +
            (creatorSignal * 0.25) +
            (musicAndEngagementSignal * 0.20) +
            (freshnessSignal * 0.15) +
            (discoverySignal * 0.05)
    }

    fun rankForYouPosts(
        posts: List<PostItem>,
        profile: UserTasteProfile,
        followedCreators: Set<String> = emptySet(),
        currentUsername: String = "",
        nowEpochMs: Long = System.currentTimeMillis(),
        sessionSalt: Int = 17
    ): List<PostItem> {
        val hidden = profile.notInterestedPostIds.toHashSet()
        val visible = posts.filterNot { it.id in hidden }
        if (visible.size <= 1) return visible

        val cleanMe = currentUsername.trim().removePrefix("@").lowercase()
        val hasPersonalization = profile.topicWeights.isNotEmpty() ||
            profile.creatorAffinity.isNotEmpty() ||
            profile.musicMoodWeights.isNotEmpty() ||
            profile.aiPreferredTopics.isNotEmpty()

        return visible.sortedByDescending { post ->
            val ownVeryFreshBoost = if (
                cleanMe.isNotBlank() &&
                post.creatorUsername.equals(cleanMe, ignoreCase = true) &&
                post.createdAt != null &&
                (nowEpochMs - post.createdAt.toDate().time) < 10 * 60_000L
            ) 2.5 else 0.0

            val baseScore = scorePost(
                post = post,
                profile = profile,
                followedCreators = followedCreators,
                nowEpochMs = nowEpochMs,
                sessionSalt = sessionSalt
            )
            // If cold start with zero signals yet, preserve freshness + engagement smoothly
            if (hasPersonalization) baseScore + ownVeryFreshBoost else baseScore + ownVeryFreshBoost
        }
    }

    fun rankReels(
        reels: List<PostItem>,
        profile: UserTasteProfile,
        followedCreators: Set<String> = emptySet(),
        nowEpochMs: Long = System.currentTimeMillis(),
        sessionSalt: Int = 29
    ): List<PostItem> {
        val hidden = profile.notInterestedPostIds.toHashSet()
        val visible = reels.filterNot { it.id in hidden }
        if (visible.size <= 1) return visible
        return visible.sortedByDescending { reel ->
            scorePost(
                post = reel,
                profile = profile,
                followedCreators = followedCreators,
                nowEpochMs = nowEpochMs,
                sessionSalt = sessionSalt
            )
        }
    }

    fun rankExploreSongs(
        songs: List<SongTrackItem>,
        profile: UserTasteProfile
    ): List<SongTrackItem> {
        if (profile.musicMoodWeights.isEmpty() && profile.aiMusicMoods.isEmpty()) return songs
        val aiMoodSet = profile.aiMusicMoods.map { it.lowercase() }.toSet()
        return songs.sortedByDescending { song ->
            val moodWeight = profile.musicMoodWeights[song.category] ?: 0.0
            val aiBoost = if (song.category.lowercase() in aiMoodSet) 5.0 else 0.0
            moodWeight + aiBoost
        }
    }

    fun topInterests(profile: UserTasteProfile, limit: Int = 6): List<String> {
        val combined = LinkedHashSet<String>()
        profile.aiPreferredTopics.forEach { if (it.isNotBlank()) combined.add(it.trim()) }
        profile.topicWeights.entries
            .filter { it.value > 0.5 }
            .sortedByDescending { it.value }
            .forEach { combined.add(it.key.replace('_', ' ').replaceFirstChar { c -> c.uppercase() }) }
        return combined.take(limit).toList()
    }

    fun topMusicMoods(profile: UserTasteProfile, limit: Int = 4): List<String> {
        val combined = LinkedHashSet<String>()
        profile.aiMusicMoods.forEach { if (it.isNotBlank()) combined.add(it.trim()) }
        profile.musicMoodWeights.entries
            .filter { it.value > 0.5 }
            .sortedByDescending { it.value }
            .forEach { combined.add(it.key) }
        return combined.take(limit).toList()
    }

    private fun pruneMapByMagnitude(
        source: Map<String, Double>,
        maxEntries: Int
    ): Map<String, Double> {
        if (source.size <= maxEntries) return source
        return source.entries
            .sortedByDescending { abs(it.value) }
            .take(maxEntries)
            .associate { it.key to it.value }
    }
}
