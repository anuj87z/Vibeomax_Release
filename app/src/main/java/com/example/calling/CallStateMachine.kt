package com.example.calling

/**
 * Formal WebRTC call lifecycle states enforced across CallRepository,
 * VibeoWebRtcCallManager, and Firestore call_rooms security rules.
 */
enum class CallState {
    IDLE,
    OUTGOING_RINGING,
    INCOMING_RINGING,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    REJECTED,
    BUSY,
    FAILED,
    ENDED;

    fun isTerminal(): Boolean =
        this == REJECTED || this == BUSY || this == FAILED || this == ENDED

    fun isActiveSession(): Boolean =
        this == OUTGOING_RINGING ||
            this == INCOMING_RINGING ||
            this == CONNECTING ||
            this == CONNECTED ||
            this == RECONNECTING

    fun toWireStatus(): String = name

    val wireValue: String
        get() = toWireStatus()

    companion object {
        fun fromWire(raw: String?): CallState = fromWireStatus(raw)

        fun fromWireStatus(raw: String?): CallState {
            val normalized = raw.orEmpty().trim().uppercase()
            return when (normalized) {
                "IDLE" -> IDLE
                "RINGING", "OUTGOING_RINGING" -> OUTGOING_RINGING
                "INCOMING_RINGING" -> INCOMING_RINGING
                "CONNECTING" -> CONNECTING
                "CONNECTED" -> CONNECTED
                "RECONNECTING" -> RECONNECTING
                "DECLINED", "REJECTED" -> REJECTED
                "BUSY" -> BUSY
                "FAILED" -> FAILED
                "ENDED" -> ENDED
                else -> FAILED
            }
        }
    }
}

/**
 * Pure, deterministic state-transition validator preventing illegal state jumps
 * (such as reopening an ENDED/REJECTED call or double-connecting).
 */
object CallStateMachine {
    const val RINGING_TIMEOUT_MS: Long = 45_000L
    const val CONNECTING_TIMEOUT_MS: Long = 20_000L
    const val RECONNECTING_TIMEOUT_MS: Long = 15_000L

    fun canTransition(from: CallState, to: CallState): Boolean {
        if (from == to) return true
        // Terminal states can only reset cleanly back to IDLE locally
        if (from.isTerminal()) return to == CallState.IDLE

        return when (from) {
            CallState.IDLE -> to == CallState.OUTGOING_RINGING || to == CallState.INCOMING_RINGING
            CallState.OUTGOING_RINGING -> to in setOf(
                CallState.CONNECTING,
                CallState.CONNECTED,
                CallState.REJECTED,
                CallState.BUSY,
                CallState.FAILED,
                CallState.ENDED
            )
            CallState.INCOMING_RINGING -> to in setOf(
                CallState.CONNECTING,
                CallState.REJECTED,
                CallState.BUSY,
                CallState.FAILED,
                CallState.ENDED
            )
            CallState.CONNECTING -> to in setOf(
                CallState.CONNECTED,
                CallState.RECONNECTING,
                CallState.FAILED,
                CallState.ENDED
            )
            CallState.CONNECTED -> to in setOf(
                CallState.RECONNECTING,
                CallState.FAILED,
                CallState.ENDED
            )
            CallState.RECONNECTING -> to in setOf(
                CallState.CONNECTED,
                CallState.FAILED,
                CallState.ENDED
            )
            CallState.REJECTED,
            CallState.BUSY,
            CallState.FAILED,
            CallState.ENDED -> to == CallState.IDLE
        }
    }

    fun nextOrCurrent(current: CallState, requested: CallState): CallState =
        if (canTransition(current, requested)) requested else current
}
