package com.mokamusic.player.diagnostics
import org.junit.Assert.*
import org.junit.Test
class ResearchAudioEventTest {
    @Test fun boundedValues() {
        assertTrue(ResearchAudioEvent.TRANSITION_READY.valid(200, 100))
        assertFalse(ResearchAudioEvent.TRANSITION_READY.valid(200, 201))
        assertFalse(ResearchAudioEvent.TRANSITION_AUDIO_START.valid(400000, 300001))
        assertTrue(ResearchAudioEvent.DIRECT_UNDERRUN.valid(200, 1))
        assertFalse(ResearchAudioEvent.DIRECT_UNDERRUN.valid(200, 0))
        assertFalse(ResearchAudioEvent.DIRECT_UNDERRUN.valid(200, Long.MAX_VALUE))
        assertFalse(ResearchAudioEvent.TRANSITION_READY.valid(-1, 0))
    }
}
