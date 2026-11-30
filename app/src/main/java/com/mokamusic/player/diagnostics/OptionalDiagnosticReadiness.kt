package com.mokamusic.player.diagnostics

/**
 * Local application readiness model only. This is NOT a YS Core protocol,
 * credential verifier, transport or authorization decision. No production
 * caller or privileged provider is registered. Playback never consults it.
 */
internal object OptionalDiagnosticReadiness {
    enum class State { DISABLED, UNAVAILABLE, INCOMPATIBLE, DENIED, WAITING, STALE, READY }

    // Facts supplied by a future independently authenticated SDK adapter.
    // These are not wire values or a substitute for broker authorization.
    data class Observation(
        val generation: Long,
        val observedElapsedMs: Long,
        val expiresElapsedMs: Long,
        val complete: Boolean
    )

    fun evaluate(
        enabled: Boolean = false,
        supported: Boolean = false,
        compatible: Boolean = false,
        authorized: Boolean = false,
        generation: Long = -1,
        nowElapsedMs: Long = -1,
        observation: Observation? = null
    ): State {
        if (!enabled) return State.DISABLED
        if (!supported) return State.UNAVAILABLE
        if (!compatible) return State.INCOMPATIBLE
        if (!authorized) return State.DENIED
        val item = observation ?: return State.WAITING
        if (generation < 0 || item.generation != generation || nowElapsedMs < 0 ||
            item.observedElapsedMs < 0 || item.observedElapsedMs > nowElapsedMs ||
            item.expiresElapsedMs <= item.observedElapsedMs ||
            nowElapsedMs >= item.expiresElapsedMs) return State.STALE
        if (!item.complete) return State.WAITING
        return State.READY
    }
}
