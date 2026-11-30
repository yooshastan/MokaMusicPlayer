package com.mokamusic.player.network

/** On-screen, ephemeral monotonic timings; no identifiers, logging or IPC. */
internal object LocalNetworkTiming {
    private const val MAX_INTERVAL_MS = 300_000L

    fun duration(start: Long, end: Long): Long? =
        if (start < 0 || end < start || end - start > MAX_INTERVAL_MS) null else end - start

    fun label(name: String, start: Long, end: Long): String =
        duration(start, end)?.let { "$name: $it ms" } ?: "$name: unavailable"

    fun catalog(start: Long, pingEnd: Long, catalogEnd: Long): String =
        listOf(label("Login check", start, pingEnd), label("First album page", pingEnd, catalogEnd))
            .joinToString(" · ")
}
