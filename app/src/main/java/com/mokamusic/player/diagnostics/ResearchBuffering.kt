package com.mokamusic.player.diagnostics

/** Playback-thread-confined transition model. No IO, identifiers or playback control. */
internal class ResearchBuffering(private val emit: (Event, Long, Long?) -> Unit) {
    enum class Event(val wire: String) {
        START("playback_buffering_start"),
        END("playback_buffering_end"),
        CANCEL("playback_buffering_cancel")
    }
    private var start: Long? = null
    private var previous = -1L
    fun observe(buffering: Boolean, completed: Boolean, now: Long) {
        if (now < 0) return
        if (now < previous) start = null
        previous = now
        if (buffering) {
            if (start == null) {
                start = now
                emit(Event.START, now, null)
            }
        } else {
            val began = start ?: return
            start = null
            val duration = now - began
            if (completed && duration in 1..300_000)
                emit(Event.END, now, duration)
            else emit(Event.CANCEL, now, null)
        }
    }
    fun cancel(now: Long) = observe(false, false, now)
}
