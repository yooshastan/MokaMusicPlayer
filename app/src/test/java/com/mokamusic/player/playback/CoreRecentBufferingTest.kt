package com.mokamusic.player.playback
import org.junit.Assert.assertEquals
import org.junit.Test
class CoreRecentBufferingTest {
    @Test fun completedAndExpires() {
        CoreRecentBuffering.reset()
        CoreRecentBuffering.observe(true,100)
        CoreRecentBuffering.observe(true,150)
        assertEquals(-1L to -1L,CoreRecentBuffering.snapshot(180))
        CoreRecentBuffering.observe(false,200)
        assertEquals(100L to 200L,CoreRecentBuffering.snapshot(300))
        assertEquals(-1L to -1L,CoreRecentBuffering.snapshot(300201))
    }
    @Test fun resetAndLongInterval() {
        CoreRecentBuffering.reset()
        CoreRecentBuffering.observe(true,100)
        CoreRecentBuffering.observe(false,400000)
        assertEquals(-1L to -1L,CoreRecentBuffering.snapshot(400001))
        CoreRecentBuffering.observe(true,400002)
        CoreRecentBuffering.reset()
        CoreRecentBuffering.observe(false,400010)
        assertEquals(-1L to -1L,CoreRecentBuffering.snapshot(400011))
    }
    @Test fun cancellationIsNotRecovery() {
        CoreRecentBuffering.reset()
        CoreRecentBuffering.observe(true,100)
        CoreRecentBuffering.observe(false,200, completed = false)
        assertEquals(-1L to -1L, CoreRecentBuffering.snapshot(210))
        CoreRecentBuffering.observe(true,300)
        CoreRecentBuffering.cancelPending()
        CoreRecentBuffering.observe(false,400)
        assertEquals(-1L to -1L, CoreRecentBuffering.snapshot(410))
    }

    @Test fun backwardsClockClearsEvidence() {
        CoreRecentBuffering.reset()
        CoreRecentBuffering.observe(true,100)
        CoreRecentBuffering.observe(false,200)
        CoreRecentBuffering.observe(true,50)
        assertEquals(-1L to -1L, CoreRecentBuffering.snapshot(60))
        CoreRecentBuffering.observe(false,80)
        assertEquals(50L to 80L, CoreRecentBuffering.snapshot(90))
        assertEquals(-1L to -1L, CoreRecentBuffering.snapshot(70))
    }

    @Test fun cancelledIntervalPreservesRecentCompletedEvidence() {
        CoreRecentBuffering.reset()
        CoreRecentBuffering.observe(true,100)
        CoreRecentBuffering.observe(false,200)
        CoreRecentBuffering.observe(true,300)
        CoreRecentBuffering.observe(false,350, completed = false)
        assertEquals(100L to 200L, CoreRecentBuffering.snapshot(400))
    }
}
