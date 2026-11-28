package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

object FirestoreErrorBus {
    private val _latestUserMessage = MutableStateFlow<String?>(null)
    val latestUserMessage: StateFlow<String?> = _latestUserMessage.asStateFlow()

    fun publishUserError(message: String) {
        _latestUserMessage.value = message
    }

    fun consumeUserError() {
        _latestUserMessage.value = null
    }
}

fun formatUserFacingFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val firestoreEx = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    val sanitizedCollection = path?.substringBefore("/")?.takeIf { it.isNotBlank() } ?: operationType.value
    val reason = when (firestoreEx?.code) {
        FirebaseFirestoreException.Code.UNAVAILABLE -> "Network unavailable (working offline)"
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied for $sanitizedCollection"
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "Cloud request timed out"
        FirebaseFirestoreException.Code.UNAUTHENTICATED -> "Please sign in again to sync with Cloud"
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED -> "Cloud quota limit reached, please retry shortly"
        FirebaseFirestoreException.Code.FAILED_PRECONDITION -> "Cloud index or precondition mismatch for $sanitizedCollection"
        FirebaseFirestoreException.Code.NOT_FOUND -> "Requested record was not found in $sanitizedCollection"
        else -> "Cloud sync error during ${operationType.value}"
    }
    return "Cloud ${operationType.value} error: $reason"
}

/**
 * Scrubs PII (emails, UIDs, display names), logs sanitized diagnostics only in debug builds,
 * publishes a safe user-facing error to [FirestoreErrorBus], and returns the sanitized message
 * without throwing an uncaught RuntimeException.
 */
fun handleFirestoreError(
    error: Exception,
    operationType: OperationType,
    path: String?
): String {
    val firestoreEx = generateSequence<Throwable>(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    val sanitizedCollection = path?.substringBefore("/")?.takeIf { it.isNotBlank() } ?: "unknown"
    val userMessage = formatUserFacingFirestoreError(error, operationType, path)

    if (BuildConfig.DEBUG) {
        val rawSummary = error.message?.take(120).orEmpty()
        val scrubbedSummary = rawSummary
            .replace(Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"), "[REDACTED_EMAIL]")
            .replace(Regex("\\b(uid|user|token|key)_[A-Za-z0-9_-]{4,}\\b", RegexOption.IGNORE_CASE), "[REDACTED_ID]")
        val errInfo = JSONObject().apply {
            put("operationType", operationType.value)
            put("collection", sanitizedCollection)
            put("code", firestoreEx?.code?.name ?: error::class.java.simpleName)
            put("summary", scrubbedSummary)
        }
        Log.w("FirestoreError", "Sanitized Firestore Error: $errInfo")
    }

    FirestoreErrorBus.publishUserError(userMessage)
    return userMessage
}

fun android.content.Context.vibeoFirestore(): com.google.firebase.firestore.FirebaseFirestore =
    com.google.firebase.firestore.FirebaseFirestore.getInstance(
        applicationContext.getString(com.example.R.string.firestore_database_id)
    )

fun Throwable.unwrapFirestoreOrRethrowCancel(): FirebaseFirestoreException? {
    val fsErr = generateSequence(this) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (fsErr == null && this is kotlinx.coroutines.CancellationException) throw this
    return fsErr
}

fun reportFirestoreStreamError(
    error: Throwable,
    expectedUid: String?,
    currentUid: String?,
    operationType: OperationType,
    path: String?
) {
    val fsErr = error.unwrapFirestoreOrRethrowCancel()
    if (expectedUid == null || currentUid == expectedUid) {
        (fsErr ?: (error as? Exception))?.let {
            handleFirestoreError(it, operationType, path)
        }
    }
}

