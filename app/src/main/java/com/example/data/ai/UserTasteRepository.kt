package com.example.data.ai

import android.content.Context
import com.example.R
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

/**
 * Dual-layer persistence for UserTasteProfile:
 * 1. Fast local SharedPreferences cache for instant 0ms feed ranking on launch.
 * 2. Owner-isolated Firestore sync at `/users/{uid}/taste_profile/main` using named DB ID.
 */
class UserTasteRepository(private val appContext: Context) {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(
            appContext.applicationContext.getString(R.string.firestore_database_id)
        )
    }

    private val auth by lazy { Firebase.auth }

    private fun prefsFor(userKey: String) =
        appContext.getSharedPreferences("vibeo_taste_profile_${userKey.lowercase()}", Context.MODE_PRIVATE)

    fun loadLocalProfile(userKey: String): UserTasteProfile {
        val raw = prefsFor(userKey).getString("profile_json", null)
            ?: return UserTasteProfile(userId = userKey)
        return runCatching { deserializeJson(raw, userKey) }
            .getOrDefault(UserTasteProfile(userId = userKey))
    }

    fun saveLocalProfile(userKey: String, profile: UserTasteProfile) {
        runCatching {
            prefsFor(userKey).edit()
                .putString("profile_json", serializeJson(profile))
                .apply()
        }
    }

    fun clearLocalProfile(userKey: String) {
        runCatching {
            prefsFor(userKey).edit().clear().apply()
        }
    }

    suspend fun fetchCloudProfile(userKey: String): Result<UserTasteProfile?> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) return Result.success(null)
        val path = "users/$uid/taste_profile/main"
        return try {
            val snap = db.collection("users").document(uid)
                .collection("taste_profile").document("main")
                .get()
                .await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                val parsed = parseSnapshot(snap, uid)
                saveLocalProfile(userKey, parsed)
                Result.success(parsed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun syncCloudProfile(profile: UserTasteProfile): Result<Unit> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) return Result.success(Unit)
        val path = "users/$uid/taste_profile/main"
        return try {
            val docRef = db.collection("users").document(uid)
                .collection("taste_profile").document("main")
            docRef.set(profile.toFirestoreCreateMap(uid), SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resetCloudProfile(userKey: String): Result<Unit> {
        clearLocalProfile(userKey)
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) return Result.success(Unit)
        val path = "users/$uid/taste_profile/main"
        return try {
            db.collection("users").document(uid)
                .collection("taste_profile").document("main")
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun parseSnapshot(snap: DocumentSnapshot, uid: String): UserTasteProfile {
        val data = snap.data ?: return UserTasteProfile(userId = uid)
        fun readDoubleMap(field: String): Map<String, Double> {
            val raw = data[field] as? Map<*, *> ?: return emptyMap()
            return raw.entries.mapNotNull { (k, v) ->
                val key = k?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val num = (v as? Number)?.toDouble() ?: return@mapNotNull null
                key to num
            }.toMap()
        }
        fun readStringList(field: String): List<String> {
            val raw = data[field] as? List<*> ?: return emptyList()
            return raw.mapNotNull { it?.toString()?.takeIf { s -> s.isNotBlank() } }
        }
        return UserTasteProfile(
            userId = (data["userId"] as? String) ?: uid,
            topicWeights = readDoubleMap("topicWeights"),
            musicMoodWeights = readDoubleMap("musicMoodWeights"),
            creatorAffinity = readDoubleMap("creatorAffinity"),
            notInterestedPostIds = readStringList("notInterestedPostIds"),
            aiTasteSummary = (data["aiTasteSummary"] as? String).orEmpty(),
            aiPreferredTopics = readStringList("aiPreferredTopics"),
            aiMusicMoods = readStringList("aiMusicMoods"),
            updatedAt = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun serializeJson(profile: UserTasteProfile): String {
        val root = JSONObject()
        root.put("userId", profile.userId)
        root.put("aiTasteSummary", profile.aiTasteSummary)

        val topicsObj = JSONObject()
        profile.topicWeights.forEach { (k, v) -> topicsObj.put(k, v) }
        root.put("topicWeights", topicsObj)

        val musicObj = JSONObject()
        profile.musicMoodWeights.forEach { (k, v) -> musicObj.put(k, v) }
        root.put("musicMoodWeights", musicObj)

        val creatorObj = JSONObject()
        profile.creatorAffinity.forEach { (k, v) -> creatorObj.put(k, v) }
        root.put("creatorAffinity", creatorObj)

        root.put("notInterestedPostIds", JSONArray(profile.notInterestedPostIds))
        root.put("aiPreferredTopics", JSONArray(profile.aiPreferredTopics))
        root.put("aiMusicMoods", JSONArray(profile.aiMusicMoods))
        return root.toString()
    }

    private fun deserializeJson(raw: String, fallbackUid: String): UserTasteProfile {
        val root = JSONObject(raw)
        fun readMap(key: String): Map<String, Double> {
            val obj = root.optJSONObject(key) ?: return emptyMap()
            val out = LinkedHashMap<String, Double>()
            val it = obj.keys()
            while (it.hasNext()) {
                val k = it.next()
                out[k] = obj.optDouble(k, 0.0)
            }
            return out
        }
        fun readList(key: String): List<String> {
            val arr = root.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf { it.isNotBlank() } }
        }
        return UserTasteProfile(
            userId = root.optString("userId", fallbackUid),
            topicWeights = readMap("topicWeights"),
            musicMoodWeights = readMap("musicMoodWeights"),
            creatorAffinity = readMap("creatorAffinity"),
            notInterestedPostIds = readList("notInterestedPostIds"),
            aiTasteSummary = root.optString("aiTasteSummary", ""),
            aiPreferredTopics = readList("aiPreferredTopics"),
            aiMusicMoods = readList("aiMusicMoods")
        )
    }
}
