package com.mokamusic.player.diagnostics

/** Fixed numeric observations, no track metadata or engine log strings. */
internal enum class ResearchAudioEvent(val wire: String, val metric: String) {
    TRANSITION_READY("playback_transition_ready", "duration_ms"),
    TRANSITION_AUDIO_START("playback_transition_audio_start", "duration_ms"),
    DIRECT_UNDERRUN("direct_audio_underrun_delta", "count");
    fun valid(now: Long, value: Long): Boolean =
        now >= 0 && if (this == DIRECT_UNDERRUN) value in 1..Int.MAX_VALUE.toLong()
        else value in 0..minOf(now, 300_000L)
}
