package com.mokamusic.player.playback

/** Local, bounded playback timing only. No identifiers, I/O, timers or privileged IPC. */
internal object CoreRecentBuffering {
    private const val TTL = 300_000L
    private var start = -1L
    private var lastStart = -1L
    private var lastEnd = -1L
    private var lastObserved = -1L

    @Synchronized fun observe(buffering: Boolean, now: Long, completed: Boolean = true) {
        if (now < 0) return
        if (lastObserved >= 0 && now < lastObserved) reset()
        lastObserved = now
        expire(now)
        if (buffering) {
            if (start < 0) start = now
        } else if (start >= 0) {
            // A pause, stop, error or item transition is not recovered buffering.
            if (completed && now > start && now - start <= TTL) {
                lastStart = start
                lastEnd = now
            }
            start = -1L
        }
    }

    @Synchronized fun cancelPending() { start = -1L }

    @Synchronized fun snapshot(now: Long): Pair<Long, Long> {
        if (now < 0 || (lastObserved >= 0 && now < lastObserved)) {
            reset()
            return -1L to -1L
        }
        expire(now)
        return lastStart to lastEnd
    }

    private fun expire(now: Long) {
        if (lastEnd >= 0 && (now < lastEnd || now - lastEnd > TTL)) {
            lastStart = -1L
            lastEnd = -1L
        }
    }

    @Synchronized fun reset() {
        start = -1L
        lastStart = -1L
        lastEnd = -1L
        lastObserved = -1L
    }
}
