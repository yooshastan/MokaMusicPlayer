package com.mokamusic.player.playback

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import com.mokamusic.player.MainActivity
import com.mokamusic.player.BuildConfig
import com.mokamusic.player.diagnostics.ResearchTelemetry
import com.mokamusic.player.audio.AudioPathMonitor
import com.mokamusic.player.audio.MokaAudioOutputProvider

class PlaybackService : MediaLibraryService() {
    private var mediaSession: MediaLibrarySession? = null
    private var browserCallback: CarLibraryCallback? = null
    private var hybridPlayer: HiFiHybridPlayer? = null
    private var research: ResearchTelemetry? = null

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                hybridPlayer?.pauseForNoisyRoute()
            }
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val musicAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        // Media3 remains the high-quality fallback and handles every format that the direct
        // engine cannot preserve exactly. Float output preserves up to 24-bit integer precision.
        val renderersFactory = DefaultRenderersFactory(this)
            .setEnableAudioFloatOutput(true)

        // Keep normal HTTPS/Media3 playback unchanged. The explicitly allowed
        // WireGuard-only HTTP source uses sockets bound to Android's VPN Network
        // and fails if that network is unavailable, never using Wi-Fi/cellular.
        val mediaSources = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(DefaultDataSource.Factory(
                this, MokaRoutingHttpDataSourceFactory(this)))

        val audioOutputProvider = MokaAudioOutputProvider(this)
        val fallback = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(mediaSources)
            .setAudioOutputProvider(audioOutputProvider)
            .setAudioAttributes(musicAttributes, false) // MokaAudioFocusController owns focus for both engines
            .setHandleAudioBecomingNoisy(false) // handled for both engines by this service
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        fallback.skipSilenceEnabled = false
        fallback.volume = 1f

        if (BuildConfig.DEBUG && BuildConfig.YS_RESEARCH) {
            research = ResearchTelemetry(this)
        }
        val player = HiFiHybridPlayer(this, fallback)
        val recorder = research
        if (recorder != null) player.setResearchAudioSink(recorder::audioMetric)
        hybridPlayer = player

        CoreRecentBuffering.reset()
        player.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                val now = android.os.SystemClock.elapsedRealtime()
                val buffering = player.playbackState == Player.STATE_BUFFERING && player.playWhenReady
                val completed = player.playbackState == Player.STATE_READY && player.playWhenReady && player.playerError == null
                CoreRecentBuffering.observe(buffering, now, completed = completed)
                research?.observe(buffering, completed, now)
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                CoreRecentBuffering.cancelPending()
                research?.cancel(android.os.SystemClock.elapsedRealtime())
                val extras = mediaItem?.mediaMetadata?.extras
                AudioPathMonitor.setSource(
                    sampleRateHz = extras?.getInt(AudioPathMonitor.EXTRA_SAMPLE_RATE_HZ, 0)?.takeIf { it > 0 },
                    bitDepth = extras?.getInt(AudioPathMonitor.EXTRA_BIT_DEPTH, 0)?.takeIf { it > 0 },
                    channels = extras?.getInt(AudioPathMonitor.EXTRA_CHANNEL_COUNT, 0)?.takeIf { it > 0 }
                )
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_IDLE && player.mediaItemCount == 0) {
                    AudioPathMonitor.clearAll()
                }
            }
        })

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_NOW_PLAYING, true)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            1001,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        browserCallback = CarLibraryCallback(this)
        mediaSession = MediaLibrarySession.Builder(this, player, browserCallback!!)
            .setSessionActivity(sessionActivity)
            .build()

        val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(noisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(noisyReceiver, filter)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = mediaSession

    override fun onDestroy() {
        research?.close(android.os.SystemClock.elapsedRealtime())
        research = null
        runCatching { unregisterReceiver(noisyReceiver) }
        mediaSession?.run {
            player.release()
            release()
        }
        CoreRecentBuffering.reset()
        hybridPlayer = null
        browserCallback?.close()
        browserCallback = null
        AudioPathMonitor.clearAll()
        mediaSession = null
        super.onDestroy()
    }
}
