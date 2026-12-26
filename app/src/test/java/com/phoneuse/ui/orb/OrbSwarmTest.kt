package com.phoneuse.ui.orb

import com.phoneuse.voice.VoicePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class OrbSwarmTest {
    private fun settled(phase: OrbPhase, level: Float = 0f) = OrbSwarm().also { s -> repeat(300) { s.step(1 / 60f, phase, level) } }

    private fun OrbSwarm.widest() = (0 until count).maxOf { hypot(x[it], y[it]) }

    @Test fun itFormsASphereAndEveryPhaseStaysInsideItsBox() {
        assertEquals(1f, settled(OrbPhase.REST).widest(), 0.12f)
        for (phase in OrbPhase.entries) for (level in listOf(0f, 1f)) {
            val s = settled(phase, level)
            assertTrue("$phase", s.widest() < OrbSwarm.REACH + 0.1f)
            assertTrue("$phase", s.alpha.all { it in 0f..1f })
        }
    }

    @Test fun itGrowsWithTheVoice() {
        fun swing(level: Float) = OrbSwarm().let { s ->
            repeat(300) { s.step(1 / 60f, OrbPhase.LISTENING, level) }
            (0 until 60).maxOf { s.step(1 / 60f, OrbPhase.LISTENING, level); s.widest() }
        }
        assertTrue(swing(1f) > swing(0f) + 0.03f)
    }

    @Test fun whatNeedsTheUserComesFirst() {
        assertEquals(OrbPhase.CONFIRMING, orbPhase(VoicePhase.LISTENING, confirming = true, speaking = true, running = true))
        assertEquals(OrbPhase.LISTENING, orbPhase(VoicePhase.LISTENING, confirming = false, speaking = true, running = true))
        assertEquals(OrbPhase.SPEAKING, orbPhase(VoicePhase.IDLE, confirming = false, speaking = true, running = true))
        assertEquals(OrbPhase.THINKING, orbPhase(VoicePhase.IDLE, confirming = false, speaking = false, running = true))
        assertEquals(OrbPhase.REST, orbPhase(VoicePhase.IDLE, confirming = false, speaking = false, running = false))
    }
}
