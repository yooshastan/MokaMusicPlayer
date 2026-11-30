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
}
