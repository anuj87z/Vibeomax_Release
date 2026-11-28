package com.example.data.ai

import androidx.annotation.Keep
import com.example.ui.components.SongTrackItem
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Owner-isolated user taste & personalization profile stored at
 * `/users/{userId}/taste_profile/main` and cached locally for 0ms scroll ranking.
 */
@Keep
@IgnoreExtraProperties
data class UserTasteProfile(
    val userId: String = "",
    val topicWeights: Map<String, Double> = emptyMap(),
    val musicMoodWeights: Map<String, Double> = emptyMap(),
    val creatorAffinity: Map<String, Double> = emptyMap(),
    val notInterestedPostIds: List<String> = emptyList(),
    val aiTasteSummary: String = "",
    val aiPreferredTopics: List<String> = emptyList(),
    val aiMusicMoods: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFirestoreCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "topicWeights" to topicWeights.entries.take(60).associate { it.key.take(40) to it.value },
        "musicMoodWeights" to musicMoodWeights.entries.take(30).associate { it.key.take(40) to it.value },
        "creatorAffinity" to creatorAffinity.entries.take(60).associate { it.key.take(50) to it.value },
        "notInterestedPostIds" to notInterestedPostIds.take(200),
        "aiTasteSummary" to aiTasteSummary.take(400),
        "aiPreferredTopics" to aiPreferredTopics.take(20),
        "aiMusicMoods" to aiMusicMoods.take(15),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toFirestoreUpdateMap(): Map<String, Any> = mapOf(
        "topicWeights" to topicWeights.entries.take(60).associate { it.key.take(40) to it.value },
        "musicMoodWeights" to musicMoodWeights.entries.take(30).associate { it.key.take(40) to it.value },
        "creatorAffinity" to creatorAffinity.entries.take(60).associate { it.key.take(50) to it.value },
        "notInterestedPostIds" to notInterestedPostIds.take(200),
        "aiTasteSummary" to aiTasteSummary.take(400),
        "aiPreferredTopics" to aiPreferredTopics.take(20),
        "aiMusicMoods" to aiMusicMoods.take(15),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class TasteSignal(val deltaWeight: Double) {
    LIKE(2.0),
    COMMENT(3.0),
    SHARE(4.0),
    FOLLOW(4.0),
    SAVE(5.0),
    AUDIO_TAP(3.0),
    WATCH_COMPLETE(3.5),
    REPLAY(5.0),
    QUICK_SKIP(-1.5),
    NOT_INTERESTED(-6.0)
}

data class AiRecommendedTrack(
    val song: SongTrackItem,
    val matchReason: String,
    val moodTag: String
)

data class AiPostMetadata(
    val aiTags: List<String>,
    val aiMood: String,
    val aiMusicVibe: String,
    val exploreCategory: String
)

data class AiTasteInsightResult(
    val tasteSummary: String,
    val preferredTopics: List<String>,
    val musicMoods: List<String>
)

sealed interface AiMusicRecommendationUiState {
    data object Idle : AiMusicRecommendationUiState
    data object Loading : AiMusicRecommendationUiState
    data class Success(
        val detectedMood: String,
        val energyLevel: String,
        val recommendedCategory: String,
        val reasonSummary: String,
        val tracks: List<AiRecommendedTrack>
    ) : AiMusicRecommendationUiState
    data class Error(val message: String) : AiMusicRecommendationUiState
}

sealed interface AiTasteInsightUiState {
    data object Idle : AiTasteInsightUiState
    data object Loading : AiTasteInsightUiState
    data class Success(val result: AiTasteInsightResult) : AiTasteInsightUiState
    data class Error(val message: String) : AiTasteInsightUiState
}
