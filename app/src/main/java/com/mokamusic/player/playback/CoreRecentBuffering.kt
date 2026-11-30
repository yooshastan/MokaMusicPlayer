package com.mokamusic.player.playback

/** Last completed play-intended buffering interval only. No identifiers, timers or storage.
 * All timestamps use elapsedRealtime from the existing playback service callbacks.
 * A completed interval is exportable for five minutes; older values are cleared on access.
 */
internal object CoreRecentBuffering {
    private const val TTL = 300_000L
    private var start = -1L
    private var lastStart = -1L
    private var lastEnd = -1L

    @Synchronized fun observe(buffering: Boolean, now: Long) {
        if (now < 0) return
        if (lastEnd >= 0 && (now < lastEnd || now - lastEnd > TTL)) {
            lastStart = -1L
            lastEnd = -1L
        }
        if (buffering) {
            if (start < 0 || now < start) start = now
        } else if (start >= 0) {
            if (now > start && now - start <= TTL) {
                lastStart = start
                lastEnd = now
            }
            start = -1L
        }
    }
    @Synchronized fun snapshot(now: Long): Pair<Long, Long> {
        if (lastEnd < 0 || now < lastEnd || now - lastEnd > TTL) {
            lastStart = -1L
            lastEnd = -1L
        }
        return lastStart to lastEnd
    }
    @Synchronized fun reset() {
        start = -1L
        lastStart = -1L
        lastEnd = -1L
    }
}
