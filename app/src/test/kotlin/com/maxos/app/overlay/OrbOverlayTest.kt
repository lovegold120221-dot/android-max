package com.maxos.app.overlay

import com.maxos.app.core.AgentPhase
import com.maxos.app.core.AgentState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbOverlayTest {
    @Test fun orbMoodCoversAllSemanticAgentStates() {
        assertEquals(OrbMood.IDLE, orbMood(AgentState(phase = AgentPhase.Idle)))
        assertEquals(OrbMood.DISCONNECTED, orbMood(AgentState(phase = AgentPhase.Connecting)))
        assertEquals(OrbMood.DISCONNECTED, orbMood(AgentState(phase = AgentPhase.Reconnecting)))
        assertEquals(OrbMood.LISTENING, orbMood(AgentState(phase = AgentPhase.Listening)))
        assertEquals(OrbMood.THINKING, orbMood(AgentState(phase = AgentPhase.Thinking)))
        assertEquals(OrbMood.SPEAKING, orbMood(AgentState(phase = AgentPhase.Speaking)))
        assertEquals(OrbMood.EXECUTING, orbMood(AgentState(phase = AgentPhase.Listening, workingIn = "WhatsApp")))
        assertEquals(OrbMood.PAUSED, orbMood(AgentState(phase = AgentPhase.Listening, takenOver = true)))
        assertEquals(OrbMood.ERROR, orbMood(AgentState(phase = AgentPhase.Listening, error = "Disconnected")))
    }

    @Test fun orbAreaSnapsToNearestEdgeAndPreservesRatioAcrossRotations() {
        val margin = 16
        val size = 112
        val (leftX, leftY) = OrbArea.snapToEdge(120, 500, widthPx = 1080, heightPx = 2400, sizePx = size, marginPx = margin)
        assertEquals(margin, leftX)
        assertEquals(500, leftY)

        val (rightX, rightY) = OrbArea.snapToEdge(800, 9999, widthPx = 1080, heightPx = 2400, sizePx = size, marginPx = margin)
        assertEquals(1080 - size - margin, rightX)
        assertEquals(2400 - size - margin, rightY)

        val (rx, ry) = OrbArea.toRatio(rightX, 1200, widthPx = 1080, heightPx = 2400, sizePx = size)
        assertTrue(rx > 0.9f)
        val (rotX, rotY) = OrbArea.fromRatio(rx, ry, widthPx = 2400, heightPx = 1080, sizePx = size, marginPx = margin)
        assertEquals(2400 - size - margin, rotX)
        assertTrue(rotY in margin..(1080 - size - margin))
    }
}
