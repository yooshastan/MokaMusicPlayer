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
 * Bounded rotating app-private no-backup JSONL segments.
 * No networking, IPC, URLs, media IDs, raw logs, permissions or playback control.
 */
internal class ResearchTelemetry(context: Context) {
    companion object {
        // Serialize successive PlaybackService lifetimes so a draining old writer
        // cannot append to the next session's file. Idle worker expires.
        private var activeWriter: ResearchTelemetry? = null // IO worker only
        private val executor = ThreadPoolExecutor(
            1, 1, 10L, TimeUnit.SECONDS, ArrayBlockingQueue<Runnable>(32),
            ThreadPoolExecutor.DiscardPolicy()
        ).apply { allowCoreThreadTimeOut(true) }
    }
    @Volatile private var closed = false
    @Volatile private var enabled = false
    private var output: File? = null // worker only
    private var session = "" // worker only
    private var seq = 0L // IO worker only
    private val tracker = ResearchBuffering { event, now, duration ->
        record(event.wire, now, duration?.let { "duration_ms" }, duration)
    }
    private fun record(event: String, now: Long, metric: String?, value: Long?) {
        if (!enabled || closed || now < 0 || (value != null && value < 0)) return
        enqueue {
            if (activeWriter !== this) return@enqueue
            var target = output ?: return@enqueue
            if (!File(target.parentFile, "ys-research.enabled").isFile) { enabled = false; return@enqueue }
            if (seq >= 256 || target.length() > 131072 - 512) {
                target = ResearchRetention.rotate(requireNotNull(target.parentFile))
                output = target
                session = UUID.randomUUID().toString()
                seq = 0
            }
            val number = ++seq
            val extra = if (metric == null) "" else ",\"$metric\":$value"
            val line = "{\"schema\":1,\"app\":\"moka\",\"build\":${BuildConfig.VERSION_CODE},\"clock\":\"android_elapsed_ms\",\"session_id\":\"$session\",\"seq\":$number,\"elapsed_ms\":$now,\"event\":\"$event\"$extra}\n"
            if (target.length() + line.length <= 131072) target.appendText(line, Charsets.US_ASCII)
        }
    }
    fun audioMetric(event: ResearchAudioEvent, now: Long, value: Long) {
        if (!event.valid(now, value)) return
        record(event.wire, now, event.metric, value)
    }

    init {
        val app = context.applicationContext
        enqueue {
            val dir = app.noBackupFilesDir
            val marker = File(dir, "ys-research.enabled")
            if (closed || !BuildConfig.DEBUG || !BuildConfig.YS_RESEARCH || !marker.isFile) return@enqueue
            session = UUID.randomUUID().toString()
            output = ResearchRetention.rotate(dir)
            activeWriter?.enabled = false
            activeWriter = this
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
