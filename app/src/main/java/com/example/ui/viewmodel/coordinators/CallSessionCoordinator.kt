package com.example.ui.viewmodel.coordinators

import android.util.Log
import com.example.calling.CallState
import com.example.calling.CallStateMachine
import com.example.calling.VibeoWebRtcCallManager
import com.example.data.model.CallRoom
import com.example.data.repository.CallRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Coordinates WebRTC call lifecycle with strict [CallStateMachine] guards,
 * single-attach room listener deduplication, automatic BUSY rejection for
 * concurrent incoming calls, and ringing/connecting/reconnecting watchdogs.
 */
class CallSessionCoordinator(
    private val scope: CoroutineScope,
    private val callRepository: CallRepository,
    private val webRtcCallManager: VibeoWebRtcCallManager,
    private val isCloudAuthenticated: () -> Boolean,
    private val onShowToast: (String) -> Unit
) {
    companion object {
        private const val TAG = "CallSessionCoordinator"
    }

    private val _callState = MutableStateFlow(CallState.IDLE)
    val callState: StateFlow<CallState> = _callState.asStateFlow()

    private var attachedCallRoomId: String? = null
    private var attachedIsCallee: Boolean = false
    private var lastProcessedOfferSdp: String? = null
    private var activeCallRoomJob: Job? = null
    private var timeoutWatchdogJob: Job? = null
    private val appliedRemoteIceKeys = mutableSetOf<String>()

    fun transitionState(next: CallState): Boolean {
        val current = _callState.value
        if (current == next) return true
        if (!CallStateMachine.canTransition(current, next)) {
            Log.w(TAG, "Blocked illegal call transition: $current -> $next")
            return false
        }
        _callState.value = next
        return true
    }

    fun resetToIdle() {
        timeoutWatchdogJob?.cancel()
        timeoutWatchdogJob = null
        activeCallRoomJob?.cancel()
        activeCallRoomJob = null
        attachedCallRoomId = null
        lastProcessedOfferSdp = null
        appliedRemoteIceKeys.clear()
        _callState.value = CallState.IDLE
    }

    fun startTimeoutWatchdog(
        callId: String,
        timeoutMs: Long,
        reasonMessage: String,
        onTimeoutTriggered: () -> Unit
    ) {
        timeoutWatchdogJob?.cancel()
        timeoutWatchdogJob = scope.launch {
            delay(timeoutMs)
            val state = _callState.value
            if (!state.isTerminal() && state != CallState.CONNECTED && state != CallState.IDLE) {
                Log.w(TAG, "Call $callId timed out in state $state after ${timeoutMs}ms")
                transitionState(CallState.FAILED)
                if (isCloudAuthenticated() && callId.isNotBlank()) {
                    try {
                        callRepository.updateCallStatus(callId, CallState.FAILED.wireValue)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed updating timed-out call status: ${e.javaClass.simpleName}")
                    }
                }
                onShowToast(reasonMessage)
                onTimeoutTriggered()
            }
        }
    }

    fun cancelTimeoutWatchdog() {
        timeoutWatchdogJob?.cancel()
        timeoutWatchdogJob = null
    }

    /**
     * Rejects a concurrent incoming call with BUSY if a call is already active.
     * Returns true if the incoming call was auto-rejected as BUSY.
     */
    fun rejectIncomingIfBusy(incomingCallId: String, hasActiveCall: Boolean): Boolean {
        if (!hasActiveCall) return false
        if (isCloudAuthenticated() && incomingCallId.isNotBlank()) {
            scope.launch {
                try {
                    callRepository.updateCallStatus(incomingCallId, CallState.BUSY.wireValue)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Failed marking concurrent call $incomingCallId BUSY: ${e.message}")
                }
            }
        }
        return true
    }

    /**
     * Single-attach guard prevents duplicate Firestore listeners from tearing down
     * SDP/ICE handshakes when both `onOfferCreated` and `startSession` fire.
     */
    fun attachSingleCallRoomListener(
        callId: String,
        isCaller: Boolean,
        initialOfferSdp: String = "",
        onRoomUpdate: (CallRoom) -> Unit,
        onRemoteTerminated: (CallState, String) -> Unit
    ) {
        if (!isCloudAuthenticated() || callId.isBlank()) return
        if (attachedCallRoomId == callId && activeCallRoomJob?.isActive == true) {
            return
        }
        activeCallRoomJob?.cancel()
        attachedCallRoomId = callId
        attachedIsCallee = !isCaller
        lastProcessedOfferSdp = initialOfferSdp.takeIf { it.isNotBlank() }
        appliedRemoteIceKeys.clear()

        activeCallRoomJob = scope.launch {
            callRepository.observeCallRoom(callId).collect { room ->
                if (room == null) return@collect
                val remoteState = CallState.fromWire(room.status)
                if (remoteState.isTerminal()) {
                    transitionState(remoteState)
                    cancelTimeoutWatchdog()
                    val msg = when (remoteState) {
                        CallState.REJECTED -> "Call declined"
                        CallState.BUSY -> "User is busy on another call"
                        CallState.FAILED -> "Call failed to connect"
                        else -> "Call ended"
                    }
                    onRemoteTerminated(remoteState, msg)
                    return@collect
                }

                if (isCaller && room.answerSdp.isNotBlank()) {
                    webRtcCallManager.stopRingAndTone()
                    if (_callState.value == CallState.OUTGOING_RINGING) {
                        transitionState(CallState.CONNECTING)
                        startTimeoutWatchdog(
                            callId = callId,
                            timeoutMs = CallStateMachine.CONNECTING_TIMEOUT_MS,
                            reasonMessage = "Connection timed out while establishing media",
                            onTimeoutTriggered = {
                                onRemoteTerminated(CallState.FAILED, "Connection timed out")
                            }
                        )
                    }
                    webRtcCallManager.applyRemoteAnswer(room.answerSdp)
                } else if (!isCaller && room.offerSdp.isNotBlank() && room.offerSdp != lastProcessedOfferSdp) {
                    // Callee renegotiation (e.g., caller ICE restart after Wi-Fi/cellular handoff)
                    lastProcessedOfferSdp = room.offerSdp
                    webRtcCallManager.applyRemoteOfferAndCreateAnswer(room.offerSdp) { updatedAnswerSdp ->
                        if (isCloudAuthenticated()) {
                            scope.launch {
                                callRepository.publishAnswerSdp(callId, updatedAnswerSdp)
                            }
                        }
                    }
                }

                val remoteCandidates = if (isCaller) room.calleeCandidates else room.callerCandidates
                remoteCandidates.forEach { encoded ->
                    if (appliedRemoteIceKeys.add(encoded)) {
                        try {
                            val obj = org.json.JSONObject(encoded)
                            webRtcCallManager.addRemoteIceCandidate(
                                obj.optString("sdpMid", "0"),
                                obj.optInt("sdpMLineIndex", 0),
                                obj.optString("sdp")
                            )
                        } catch (_: Exception) {
                            val parts = encoded.split("||", limit = 3)
                            if (parts.size == 3) {
                                webRtcCallManager.addRemoteIceCandidate(
                                    parts[0],
                                    parts[1].toIntOrNull() ?: 0,
                                    parts[2]
                                )
                            }
                        }
                    }
                }
                onRoomUpdate(room)
            }
        }
    }

    fun onWebRtcIceStateChanged(callId: String, nextState: CallState, onFailedCleanup: () -> Unit) {
        when (nextState) {
            CallState.CONNECTED -> {
                cancelTimeoutWatchdog()
                transitionState(CallState.CONNECTED)
                if (isCloudAuthenticated() && callId.isNotBlank()) {
                    scope.launch {
                        try {
                            callRepository.markCallConnected(callId, isCallee = attachedIsCallee)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w(TAG, "markCallConnected failed: ${e.javaClass.simpleName}")
                        }
                    }
                }
            }
            CallState.RECONNECTING -> {
                if (transitionState(CallState.RECONNECTING)) {
                    onShowToast("Reconnecting call…")
                    startTimeoutWatchdog(
                        callId = callId,
                        timeoutMs = CallStateMachine.RECONNECTING_TIMEOUT_MS,
                        reasonMessage = "Call disconnected due to unstable network",
                        onTimeoutTriggered = onFailedCleanup
                    )
                }
            }
            CallState.FAILED -> {
                cancelTimeoutWatchdog()
                transitionState(CallState.FAILED)
                if (isCloudAuthenticated() && callId.isNotBlank()) {
                    scope.launch {
                        try {
                            callRepository.updateCallStatus(callId, CallState.FAILED.wireValue)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w(TAG, "Failed updating failed call status: ${e.javaClass.simpleName}")
                        }
                    }
                }
                val failureMsg = if (VibeoWebRtcCallManager.isTurnConfigured()) {
                    "Unable to connect call media due to network failure"
                } else {
                    "Unable to connect call media. Calls may not connect on some mobile networks."
                }
                onShowToast(failureMsg)
                onFailedCleanup()
            }
            else -> Unit
        }
    }
}
