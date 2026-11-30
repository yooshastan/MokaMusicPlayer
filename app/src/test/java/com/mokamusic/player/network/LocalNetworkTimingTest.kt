package com.mokamusic.player.network

import org.junit.Assert.*
import org.junit.Test

class LocalNetworkTimingTest {
    @Test fun separatesLoginAndCatalog() {
        assertEquals("Login check: 150 ms · First album page: 250 ms",
            LocalNetworkTiming.catalog(100, 250, 500))
    }
    @Test fun rejectsInvalidAndUnboundedIntervals() {
        assertNull(LocalNetworkTiming.duration(-1, 5))
        assertNull(LocalNetworkTiming.duration(10, 9))
        assertNull(LocalNetworkTiming.duration(0, 300001))
        assertEquals(300000L, LocalNetworkTiming.duration(0, 300000))
        assertEquals("Stream check: unavailable", LocalNetworkTiming.label("Stream check", 50, 40))
    }
    @Test fun handlesZeroAndLargeMonotonicValues() {
        assertEquals(0L, LocalNetworkTiming.duration(0, 0))
        assertEquals(5L, LocalNetworkTiming.duration(Long.MAX_VALUE - 5, Long.MAX_VALUE))
    }
}
