package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.PendingOfflineActionEntity
import com.example.data.local.VibeoLocalDatabase
import com.example.data.model.ChatMessageItem
import com.example.data.model.ConversationThread
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.reportFirestoreStreamError
import com.example.data.remote.unwrapFirestoreOrRethrowCancel
import com.example.data.remote.vibeoFirestore
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class MessageRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore = appContext.vibeoFirestore(),
    private val localDb: VibeoLocalDatabase = VibeoLocalDatabase.getInstance(appContext)
) {
    private val auth = Firebase.auth
    private val pendingOutbox = ConcurrentHashMap<String, ChatMessageItem>()
    private val seenClientMessageIds = ConcurrentHashMap.newKeySet<String>()

    fun canonicalThreadId(uidA: String, uidB: String): String {
        val sorted = listOf(uidA.trim(), uidB.trim()).filter { it.isNotBlank() }.sorted()
        return if (sorted.size == 2) "${sorted[0]}_${sorted[1]}" else sorted.firstOrNull().orEmpty()
    }

    fun observeParticipantMessages(limit: Long = 50L): Flow<List<ChatMessageItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        db.collection("shared_messages")
            .whereArrayContains("participantUids", uid)
            .limit(limit.coerceIn(1L, 100L))
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatMessageItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                reportFirestoreStreamError(error, uid, auth.currentUser?.uid, OperationType.LIST, "shared_messages")
                emit(emptyList())
            }
            .collect { emit(it) }
    }

    fun observeConversationMetadata(threadId: String): Flow<ConversationThread?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || threadId.isBlank()) {
            emit(null)
            return@flow
        }
        db.collection("conversations").document(threadId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(ConversationThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                error.unwrapFirestoreOrRethrowCancel()
                emit(null)
            }
            .collect { emit(it) }
    }

    suspend fun loadOlderMessages(
        threadId: String,
        beforeTimestamp: Timestamp?,
        pageSize: Long = 30L
    ): Result<List<ChatMessageItem>> {
        val uid = auth.currentUser?.uid
            ?: return Result.success(emptyList())
        return try {
            val snapshot = db.collection("shared_messages")
                .whereArrayContains("participantUids", uid)
                .limit((pageSize * 3L).coerceIn(30L, 150L))
                .get()
                .await()
            val msgs = snapshot.toObjects(
                ChatMessageItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
                .filter { msg ->
                    msg.threadId == threadId &&
                        (beforeTimestamp == null || (msg.createdAt != null && msg.createdAt < beforeTimestamp))
                }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                .take(pageSize.coerceIn(1L, 50L).toInt())
                .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            Result.success(msgs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "shared_messages")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        threadId: String,
        peerUsername: String,
        peerFullName: String,
        peerAvatar: String,
        recipientUid: String,
        text: String,
        mediaUrl: String = "",
        voiceDurationSec: Long = 0L,
        replyToText: String = "",
        inboxCategory: String = "PRIMARY",
        senderUsername: String,
        receiverUsername: String,
        clientMessageId: String = "cmsg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    ): Result<ChatMessageItem> {
        if (!seenClientMessageIds.add(clientMessageId)) {
            pendingOutbox[clientMessageId]?.let { return Result.success(it) }
        }
        val uid = auth.currentUser?.uid
        val msgId = "msg_${clientMessageId.removePrefix("cmsg_").take(24)}"
        val cleanRecipientUid = recipientUid.trim()
        val resolvedThreadId = if (!uid.isNullOrBlank() && cleanRecipientUid.isNotBlank() && uid != cleanRecipientUid) {
            threadId.ifBlank { canonicalThreadId(uid, cleanRecipientUid) }
        } else {
            threadId
        }
        val participants = buildList {
            if (!uid.isNullOrBlank()) add(uid)
            if (cleanRecipientUid.isNotBlank() && cleanRecipientUid != uid) add(cleanRecipientUid)
        }.distinct()

        val validCategory = if (inboxCategory in listOf("PRIMARY", "GENERAL", "REQUESTS", "SECRET")) {
            inboxCategory
        } else {
            "PRIMARY"
        }

        val queuedItem = ChatMessageItem(
            id = msgId,
            userId = uid.orEmpty(),
            threadId = resolvedThreadId,
            peerUsername = peerUsername,
            peerFullName = peerFullName,
            peerAvatar = peerAvatar,
            inboxCategory = validCategory,
            senderId = uid.orEmpty(),
            senderUsername = senderUsername,
            senderName = senderUsername,
            receiverUsername = receiverUsername.ifBlank { peerUsername },
            text = text.take(4000),
            mediaUrl = mediaUrl.take(1500),
            voiceDurationSec = voiceDurationSec,
            replyToText = replyToText.take(300),
            isSeen = false,
            participantUids = participants,
            recipientUid = cleanRecipientUid,
            clientMessageId = clientMessageId,
            deliveryState = "QUEUED"
        )

        if (uid.isNullOrBlank() || participants.size != 2) {
            persistQueuedMessage(uid.orEmpty(), queuedItem)
            return Result.success(queuedItem)
        }

        return try {
            val sentItem = queuedItem.copy(deliveryState = "SENT")
            commitConversationAndMessageAtomically(uid, cleanRecipientUid, sentItem)
            pendingOutbox.remove(clientMessageId)
            runCatching { localDb.pendingOfflineActionDao().remove(clientMessageId) }
            Result.success(sentItem)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            persistQueuedMessage(uid, queuedItem, e.message.orEmpty())
            handleFirestoreError(e, OperationType.CREATE, "shared_messages")
            Result.failure(e)
        }
    }

    private suspend fun commitConversationAndMessageAtomically(
        senderUid: String,
        recipientUid: String,
        sentItem: ChatMessageItem
    ) {
        val convRef = db.collection("conversations").document(sentItem.threadId)
        val convSnap = runCatching { convRef.get().await() }.getOrNull()
        val batch = db.batch()
        if (convSnap != null && convSnap.exists()) {
            batch.update(
                convRef,
                mapOf(
                    "lastMessageText" to sentItem.text.take(240),
                    "lastSenderUid" to senderUid,
                    "typingUid" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            val initialStatus = if (sentItem.inboxCategory == "REQUESTS") "REQUEST" else "ACCEPTED"
            batch.set(
                convRef,
                mapOf(
                    "threadId" to sentItem.threadId.take(128),
                    "participantUids" to listOf(senderUid, recipientUid),
                    "initiatorUid" to senderUid,
                    "recipientUid" to recipientUid,
                    "participantHandles" to listOf(
                        sentItem.senderUsername.take(60),
                        sentItem.receiverUsername.take(60)
                    ),
                    "status" to initialStatus,
                    "inboxCategory" to sentItem.inboxCategory,
                    "lastMessageText" to sentItem.text.take(240),
                    "lastSenderUid" to senderUid,
                    "typingUid" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.set(db.collection("shared_messages").document(sentItem.id), sentItem.toCreateMap())
        batch.set(
            db.collection("users").document(senderUid).collection("messages").document(sentItem.id),
            sentItem.toUserSubcollectionCreateMap()
        )
        batch.commit().await()
    }

    private suspend fun persistQueuedMessage(ownerUid: String, item: ChatMessageItem, error: String = "") {
        pendingOutbox[item.clientMessageId] = item
        try {
            val json = JSONObject().apply {
                put("id", item.id)
                put("threadId", item.threadId)
                put("peerUsername", item.peerUsername)
                put("peerFullName", item.peerFullName)
                put("peerAvatar", item.peerAvatar)
                put("inboxCategory", item.inboxCategory)
                put("senderUsername", item.senderUsername)
                put("receiverUsername", item.receiverUsername)
                put("recipientUid", item.recipientUid)
                put("text", item.text)
                put("mediaUrl", item.mediaUrl)
                put("voiceDurationSec", item.voiceDurationSec)
                put("replyToText", item.replyToText)
                put("clientMessageId", item.clientMessageId)
            }.toString()
            localDb.pendingOfflineActionDao().enqueue(
                PendingOfflineActionEntity(
                    actionId = item.clientMessageId,
                    actionType = ACTION_TYPE_SEND_DM,
                    ownerUid = ownerUid,
                    targetId = item.threadId,
                    payloadJson = json,
                    status = "PENDING",
                    lastError = error.take(250)
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to persist offline DM outbox item: ${e.message}")
        }
    }

    suspend fun flushQueuedMessages(): Int {
        val uid = auth.currentUser?.uid ?: return 0
        var flushed = 0
        val durableActions = runCatching {
            localDb.pendingOfflineActionDao().getRetryableActions(uid, ACTION_TYPE_SEND_DM)
        }.getOrDefault(emptyList())

        for (action in durableActions) {
            try {
                val obj = JSONObject(action.payloadJson)
                val recipientUid = obj.optString("recipientUid").trim()
                if (recipientUid.isBlank() || recipientUid == uid) continue
                val msg = ChatMessageItem(
                    id = obj.optString("id").ifBlank { "msg_${action.actionId.take(20)}" },
                    userId = uid,
                    threadId = obj.optString("threadId").ifBlank { canonicalThreadId(uid, recipientUid) },
                    peerUsername = obj.optString("peerUsername"),
                    peerFullName = obj.optString("peerFullName"),
                    peerAvatar = obj.optString("peerAvatar"),
                    inboxCategory = obj.optString("inboxCategory", "PRIMARY"),
                    senderId = uid,
                    senderUsername = obj.optString("senderUsername"),
                    senderName = obj.optString("senderUsername"),
                    receiverUsername = obj.optString("receiverUsername"),
                    recipientUid = recipientUid,
                    participantUids = listOf(uid, recipientUid),
                    text = obj.optString("text"),
                    mediaUrl = obj.optString("mediaUrl"),
                    voiceDurationSec = obj.optLong("voiceDurationSec", 0L),
                    replyToText = obj.optString("replyToText"),
                    clientMessageId = action.actionId,
                    deliveryState = "SENT"
                )
                commitConversationAndMessageAtomically(uid, recipientUid, msg)
                pendingOutbox.remove(action.actionId)
                localDb.pendingOfflineActionDao().remove(action.actionId)
                flushed++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                runCatching {
                    localDb.pendingOfflineActionDao().updateAttempt(
                        actionId = action.actionId,
                        status = "FAILED",
                        retryCount = action.retryCount + 1,
                        error = e.message.orEmpty().take(250)
                    )
                }
            }
        }
        return flushed
    }

    suspend fun acceptMessageRequest(threadId: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            db.collection("conversations").document(threadId).update(
                mapOf(
                    "status" to "ACCEPTED",
                    "inboxCategory" to "PRIMARY",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$threadId")
            Result.failure(e)
        }
    }

    suspend fun updateTypingIndicator(
        threadId: String,
        participantUids: List<String>,
        senderUsername: String,
        isTyping: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (threadId.isBlank()) return Result.success(Unit)
        return try {
            db.collection("conversations").document(threadId).update(
                mapOf(
                    "typingUid" to if (isTyping) uid else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Typing indicator skipped for $threadId: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun markMessageSeen(messageId: String, senderId: String = ""): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        if (senderId.isNotBlank() && senderId == uid) {
            // Senders cannot mark their own sent messages seen
            return Result.success(Unit)
        }
        return try {
            db.collection("shared_messages").document(messageId)
                .update(
                    mapOf(
                        "isSeen" to true,
                        "deliveryState" to "SEEN",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "markMessageSeen skipped for $messageId: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun reactToMessage(message: ChatMessageItem, emoji: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val updatedEmoji = if (message.reactionEmoji == emoji) "" else emoji
        val updates = mapOf(
            "reactionEmoji" to updatedEmoji.take(16),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection("shared_messages").document(message.id).update(updates).await()
            if (message.userId == uid) {
                runCatching {
                    db.collection("users").document(uid).collection("messages").document(message.id)
                        .update(updates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_messages")
            Result.failure(e)
        }
    }

    suspend fun editMessageText(messageId: String, newText: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val cleanText = newText.trim().take(4000)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Message text cannot be empty"))
        val updates = mapOf(
            "text" to cleanText,
            "isEdited" to true,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection("shared_messages").document(messageId).update(updates).await()
            runCatching {
                db.collection("users").document(uid).collection("messages").document(messageId)
                    .update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_messages")
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(messageId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            val batch = db.batch()
            batch.delete(db.collection("shared_messages").document(messageId))
            batch.delete(db.collection("users").document(uid).collection("messages").document(messageId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "shared_messages")
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "MessageRepository"
        private const val ACTION_TYPE_SEND_DM = "SEND_DM"
    }
}
