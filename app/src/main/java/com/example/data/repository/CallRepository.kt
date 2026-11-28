package com.example.data.repository

import android.content.Context
import com.example.calling.CallState
import com.example.data.model.CallRoom
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.reportFirestoreStreamError
import com.example.data.remote.vibeoFirestore
import com.google.firebase.Firebase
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

class CallRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore = appContext.vibeoFirestore()
) {
    private val auth = Firebase.auth

    fun observeIncomingCalls(): Flow<List<CallRoom>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        db.collection("call_rooms")
            .whereArrayContains("participantUids", uid)
            .limit(10)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CallRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                reportFirestoreStreamError(error, uid, auth.currentUser?.uid, OperationType.LIST, "call_rooms")
                emit(emptyList())
            }
            .collect { emit(it) }
    }

    fun observeCallRoom(callId: String): Flow<CallRoom?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || callId.isBlank()) {
            emit(null)
            return@flow
        }
        val docRef = db.collection("call_rooms").document(callId)
        docRef.snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(CallRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                reportFirestoreStreamError(error, uid, auth.currentUser?.uid, OperationType.GET, docRef.path)
                emit(null)
            }
            .collect { emit(it) }
    }

    suspend fun createOutgoingCallRoom(
        callId: String,
        callerUsername: String,
        calleeUid: String,
        calleeUsername: String,
        isVideo: Boolean,
        offerSdp: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required for cloud calls"))
        val resolvedCalleeUid = calleeUid.trim().ifBlank {
            return Result.failure(IllegalArgumentException("Callee UID is required for secure call signaling"))
        }
        if (resolvedCalleeUid == uid) {
            return Result.failure(IllegalArgumentException("Cannot initiate a call with yourself"))
        }
        val participants = listOf(uid, resolvedCalleeUid)
        return try {
            val payload = mapOf(
                "callId" to callId.take(128),
                "callerUid" to uid,
                "callerUsername" to callerUsername.take(60),
                "calleeUid" to resolvedCalleeUid.take(128),
                "calleeUsername" to calleeUsername.take(60),
                "participantUids" to participants,
                "status" to CallState.OUTGOING_RINGING.toWireStatus(),
                "isVideo" to isVideo,
                "offerSdp" to offerSdp.take(40_000),
                "answerSdp" to "",
                "callerCandidates" to emptyList<String>(),
                "calleeCandidates" to emptyList<String>(),
                "updatedAtMs" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("call_rooms").document(callId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "call_rooms/$callId")
            Result.failure(e)
        }
    }

    /** Caller-only SDP offer publication */
    suspend fun publishOfferSdp(callId: String, offerSdp: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        return updateRoomFields(callId, mapOf("offerSdp" to offerSdp.take(40_000)))
    }

    /**
     * Callee-only SDP answer publication.
     * Transitions status to CONNECTING (not CONNECTED) until ICE actually connects.
     */
    suspend fun publishAnswerSdp(callId: String, answerSdp: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        return updateRoomFields(
            callId,
            mapOf(
                "answerSdp" to answerSdp.take(40_000),
                "status" to CallState.CONNECTING.toWireStatus()
            )
        )
    }

    suspend fun markCallConnected(callId: String, isCallee: Boolean): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val fields = buildMap<String, Any> {
            put("status", CallState.CONNECTED.toWireStatus())
            if (isCallee) put("connectedAt", FieldValue.serverTimestamp())
        }
        return updateRoomFields(callId, fields)
    }

    suspend fun updateCallStatus(callId: String, status: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val parsed = CallState.fromWireStatus(status)
        val wire = if (parsed == CallState.IDLE) CallState.ENDED.toWireStatus() else parsed.toWireStatus()
        val fields = buildMap<String, Any> {
            put("status", wire)
            if (parsed.isTerminal()) {
                put("endedAt", FieldValue.serverTimestamp())
            }
        }
        return updateRoomFields(callId, fields)
    }

    suspend fun appendIceCandidate(
        callId: String,
        isCallerSide: Boolean,
        sdpMid: String,
        sdpMLineIndex: Int,
        candidateSdp: String
    ): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val serialized = JSONObject().apply {
            put("sdpMid", sdpMid)
            put("sdpMLineIndex", sdpMLineIndex)
            put("sdp", candidateSdp)
        }.toString()
        val fieldName = if (isCallerSide) "callerCandidates" else "calleeCandidates"
        return try {
            db.collection("call_rooms").document(callId)
                .update(
                    mapOf(
                        fieldName to FieldValue.arrayUnion(serialized),
                        "updatedAtMs" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "call_rooms/$callId")
            Result.failure(e)
        }
    }

    private suspend fun updateRoomFields(callId: String, fields: Map<String, Any>): Result<Unit> {
        return try {
            db.collection("call_rooms").document(callId)
                .update(
                    fields + mapOf(
                        "updatedAtMs" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "call_rooms/$callId")
            Result.failure(e)
        }
    }
}
