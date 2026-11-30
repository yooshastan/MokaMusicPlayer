package com.mokamusic.player.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Test

class ResearchBufferingTest {
    @Test fun transitionsOnlyAndCompletedDuration() {
        val events = mutableListOf<Triple<ResearchBuffering.Event, Long, Long?>>()
        val t = ResearchBuffering { e, n, d -> events.add(Triple(e,n,d)) }
        t.observe(true,false,100)
        t.observe(true,false,120)
        t.observe(false,true,150)
        t.observe(false,true,200)
        assertEquals(listOf(
            Triple(ResearchBuffering.Event.START,100L,null),
            Triple(ResearchBuffering.Event.END,150L,50L)
        ),events)
    }
    @Test fun cancellationAndInvalidDurationNotSuccess() {
        val events = mutableListOf<ResearchBuffering.Event>()
        val t = ResearchBuffering { e, _, _ -> events.add(e) }
        t.observe(true,false,10)
        t.cancel(20)
        t.observe(true,false,30)
        t.observe(false,true,300031)
        assertEquals(listOf(ResearchBuffering.Event.START,ResearchBuffering.Event.CANCEL,
            ResearchBuffering.Event.START,ResearchBuffering.Event.CANCEL),events)
    }
    @Test fun clockRegressionCannotCompleteStaleEvent() {
        val events = mutableListOf<ResearchBuffering.Event>()
        val t = ResearchBuffering { e, _, _ -> events.add(e) }
        t.observe(true,false,100)
        t.observe(false,true,10)
        assertEquals(listOf(ResearchBuffering.Event.START),events)
    }
}
