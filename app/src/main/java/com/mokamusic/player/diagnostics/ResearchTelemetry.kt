package com.mokamusic.player.diagnostics

import android.content.Context
import com.mokamusic.player.BuildConfig
import java.io.File
import java.util.UUID
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * Owner-only research variant. Explicit local marker checked on worker at service start.
 * One bounded app-private no-backup JSONL file, overwritten for the next enabled service.
 * No networking, IPC, URLs, media IDs, raw logs, permissions or playback control.
 */
internal class ResearchTelemetry(context: Context) {
    companion object {
        // Serialize successive PlaybackService lifetimes so a draining old writer
        // cannot append to the next session's file. Idle worker expires.
        private val executor = ThreadPoolExecutor(
            1, 1, 10L, TimeUnit.SECONDS, ArrayBlockingQueue<Runnable>(32),
            ThreadPoolExecutor.DiscardPolicy()
        ).apply { allowCoreThreadTimeOut(true) }
    }
    @Volatile private var closed = false
    @Volatile private var enabled = false
    private var output: File? = null // worker only
    private var session = "" // worker only
    private var seq = 0L // playback thread only
    private val tracker = ResearchBuffering { event, now, duration ->
        val number = ++seq
        if (number <= 256 && enabled) enqueue {
            val target = output ?: return@enqueue
            val metric = if (duration == null) "" else ",\"duration_ms\":$duration"
            val line = "{\"schema\":1,\"app\":\"moka\",\"build\":${BuildConfig.VERSION_CODE},\"clock\":\"android_elapsed_ms\",\"session_id\":\"$session\",\"seq\":$number,\"elapsed_ms\":$now,\"event\":\"${event.wire}\"$metric}\n"
            if (target.length() + line.length <= 131072) target.appendText(line, Charsets.US_ASCII)
        }
    }

    init {
        val app = context.applicationContext
        enqueue {
            val dir = app.noBackupFilesDir
            val marker = File(dir, "ys-research.enabled")
            if (closed || !BuildConfig.DEBUG || !BuildConfig.YS_RESEARCH || !marker.isFile) return@enqueue
            session = UUID.randomUUID().toString()
            output = File(dir, "ys-research.jsonl").also { it.writeText("") }
            enabled = !closed
        }
    }
    private fun enqueue(work: () -> Unit) {
        // Bounded queue, no waits or file IO on playback callbacks; overflow drops new events.
        runCatching { executor.execute {
            try { work() } catch (_: Exception) { enabled = false; output = null }
        } }
    }
    fun observe(buffering: Boolean, completed: Boolean, now: Long) {
        if (enabled && !closed) tracker.observe(buffering, completed, now)
    }
    fun cancel(now: Long) { if (enabled) tracker.cancel(now) }
    fun close(now: Long) {
        cancel(now)
        closed = true
        enabled = false
        // Drain previously accepted work in FIFO order; the shared idle worker expires.
    }
}
