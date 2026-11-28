package com.example

import com.example.calling.CallState
import com.example.calling.CallStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallStateMachineTest {

    @Test
    fun `legal outgoing call lifecycle transitions succeed`() {
        assertTrue(CallStateMachine.canTransition(CallState.IDLE, CallState.OUTGOING_RINGING))
        assertTrue(CallStateMachine.canTransition(CallState.OUTGOING_RINGING, CallState.CONNECTING))
        assertTrue(CallStateMachine.canTransition(CallState.CONNECTING, CallState.CONNECTED))
        assertTrue(CallStateMachine.canTransition(CallState.CONNECTED, CallState.RECONNECTING))
        assertTrue(CallStateMachine.canTransition(CallState.RECONNECTING, CallState.CONNECTED))
        assertTrue(CallStateMachine.canTransition(CallState.CONNECTED, CallState.ENDED))
    }

    @Test
    fun `legal incoming call lifecycle transitions succeed`() {
        assertTrue(CallStateMachine.canTransition(CallState.IDLE, CallState.INCOMING_RINGING))
        assertTrue(CallStateMachine.canTransition(CallState.INCOMING_RINGING, CallState.CONNECTING))
        assertTrue(CallStateMachine.canTransition(CallState.INCOMING_RINGING, CallState.REJECTED))
        assertTrue(CallStateMachine.canTransition(CallState.INCOMING_RINGING, CallState.BUSY))
        assertTrue(CallStateMachine.canTransition(CallState.CONNECTING, CallState.FAILED))
    }

    @Test
    fun `illegal transitions and terminal reopening are strictly blocked`() {
        // Cannot skip directly from IDLE to CONNECTED or RECONNECTING
        assertFalse(CallStateMachine.canTransition(CallState.IDLE, CallState.CONNECTED))
        assertFalse(CallStateMachine.canTransition(CallState.IDLE, CallState.RECONNECTING))

        // Terminal states CANNOT reopen to active states; they can only reset locally to IDLE
        val terminals = listOf(CallState.ENDED, CallState.REJECTED, CallState.BUSY, CallState.FAILED)
        for (terminal in terminals) {
            assertTrue(terminal.isTerminal())
            assertTrue(CallStateMachine.canTransition(terminal, CallState.IDLE))
            assertFalse(CallStateMachine.canTransition(terminal, CallState.OUTGOING_RINGING))
            assertFalse(CallStateMachine.canTransition(terminal, CallState.INCOMING_RINGING))
            assertFalse(CallStateMachine.canTransition(terminal, CallState.CONNECTING))
            assertFalse(CallStateMachine.canTransition(terminal, CallState.CONNECTED))
            assertEquals(terminal, CallStateMachine.nextOrCurrent(terminal, CallState.CONNECTED))
        }
    }

    @Test
    fun `wire status parsing handles legacy aliases and unknown states safely`() {
        assertEquals(CallState.OUTGOING_RINGING, CallState.fromWire("RINGING"))
        assertEquals(CallState.REJECTED, CallState.fromWire("DECLINED"))
        assertEquals(CallState.BUSY, CallState.fromWire("BUSY"))
        assertEquals(CallState.CONNECTING, CallState.fromWire("connecting"))
        assertEquals(CallState.CONNECTED, CallState.fromWire("CONNECTED"))
        assertEquals(CallState.ENDED, CallState.fromWire("ENDED"))
        assertEquals(CallState.FAILED, CallState.fromWire("UNKNOWN_BOGUS_VALUE"))
        assertEquals(CallState.FAILED, CallState.fromWire(null))
    }

    @Test
    fun `ice failure transitions active or reconnecting calls to terminal FAILED state`() {
        // CONNECTING -> FAILED (e.g., symmetric NAT without TURN)
        assertTrue(CallStateMachine.canTransition(CallState.CONNECTING, CallState.FAILED))
        assertEquals(CallState.FAILED, CallStateMachine.nextOrCurrent(CallState.CONNECTING, CallState.FAILED))

        // CONNECTED -> RECONNECTING -> FAILED (ICE restart timed out after ICE_FAILURE_TIMEOUT_MS)
        assertTrue(CallStateMachine.canTransition(CallState.CONNECTED, CallState.RECONNECTING))
        assertTrue(CallStateMachine.canTransition(CallState.RECONNECTING, CallState.FAILED))
        assertEquals(CallState.FAILED, CallStateMachine.nextOrCurrent(CallState.RECONNECTING, CallState.FAILED))

        // Once FAILED, cannot jump back to CONNECTED without resetting to IDLE
        assertFalse(CallStateMachine.canTransition(CallState.FAILED, CallState.CONNECTED))
        assertEquals(CallState.FAILED, CallStateMachine.nextOrCurrent(CallState.FAILED, CallState.CONNECTED))
        assertTrue(com.example.calling.VibeoWebRtcCallManager.ICE_FAILURE_TIMEOUT_MS > 0L)
    }

    @Test
    fun `TURN configuration helper enforces HTTPS and rejects blank or cleartext URLs`() {
        assertFalse(com.example.calling.VibeoWebRtcCallManager.isTurnConfigured(""))
        assertFalse(com.example.calling.VibeoWebRtcCallManager.isTurnConfigured("   "))
        assertFalse(com.example.calling.VibeoWebRtcCallManager.isTurnConfigured("http://turn.vibeomax.example/creds"))
        assertFalse(com.example.calling.VibeoWebRtcCallManager.isTurnConfigured("https://"))
        assertTrue(com.example.calling.VibeoWebRtcCallManager.isTurnConfigured("https://turn.vibeomax.example/creds"))
    }
}
