package com.lumen.radio.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.lumen.radio.LumenApp
import com.lumen.radio.MainActivity
import com.lumen.radio.R
import com.lumen.radio.data.Station

class RadioPlaybackService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var session: MediaSession? = null
    private var equalizer: Equalizer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var sleepEndsAt: Long? = null
    private var fading = false

    private val sleepTick = object : Runnable {
        override fun run() {
            val ends = sleepEndsAt ?: return
            val remaining = ends - System.currentTimeMillis()
            if (remaining <= 0L) {
                finishSleep()
                return
            }
            if (remaining <= 8_000L && !fading) {
                fading = true
            }
            if (fading) {
                val volume = (remaining / 8_000f).coerceIn(0f, 1f)
                player?.volume = volume
            }
            PlaybackHub.publish { it.copy(sleepRemainingMs = remaining) }
            handler.postDelayed(this, 500L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        enterForeground()
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setChannelName(R.string.playback_channel)
            .build()
        notificationProvider.setSmallIcon(R.drawable.ic_stat_radio)
        setMediaNotificationProvider(notificationProvider)
        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        exo.addListener(playerListener)
        player = exo

        val activity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, exo)
            .setSessionActivity(activity)
            .setCallback(sessionCallback)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        enterForeground()
        try {
            when (intent?.action) {
                ACTION_PLAY -> playPending()
                ACTION_TOGGLE -> toggle()
                ACTION_NEXT -> skip(1)
                ACTION_PREV -> skip(-1)
                ACTION_STOP -> stopPlayback()
                ACTION_SLEEP -> startSleep(intent.getIntExtra(EXTRA_MINUTES, 0))
                ACTION_CANCEL_SLEEP -> cancelSleep(restoreVolume = true)
                ACTION_EQUALIZER -> applyEqualizer(intent.getStringExtra(EXTRA_PRESET) ?: "Flat")
            }
        } catch (error: Exception) {
            PlaybackHub.publish {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    error = "Playback stopped unexpectedly. Try another station.",
                )
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        equalizer?.release()
        equalizer = null
        session?.release()
        session = null
        player?.release()
        player = null
        super.onDestroy()
    }

    private val sessionCallback = object : MediaSession.Callback {}

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            PlaybackHub.publish { it.copy(isPlaying = isPlaying, isBuffering = player?.playbackState == Player.STATE_BUFFERING) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            PlaybackHub.publish {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    isPlaying = player?.isPlaying == true,
                    error = if (playbackState == Player.STATE_READY) null else it.error,
                )
            }
            if (playbackState == Player.STATE_READY) {
                attachEqualizer()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            PlaybackHub.publish {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    error = "This stream could not be played. Try another station.",
                )
            }
        }

        override fun onMetadata(metadata: Metadata) {
            var icyTitle = ""
            for (i in 0 until metadata.length()) {
                val entry = metadata[i]
                if (entry is IcyInfo) {
                    icyTitle = entry.title.orEmpty()
                }
            }
            if (icyTitle.isBlank()) return
            val parts = icyTitle.split(" - ", limit = 2)
            val artist = if (parts.size == 2) parts[0].trim() else ""
            val title = if (parts.size == 2) parts[1].trim() else icyTitle.trim()
            PlaybackHub.publish { it.copy(title = title, artist = artist) }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId ?: return
            val station = PlaybackHub.state.value.queue.firstOrNull { it.id == id } ?: return
            PlaybackHub.publish { it.copy(station = station, title = "", artist = "", error = null) }
            runCatching { LumenApp.instance.library.rememberPlayed(station) }
        }
    }

    private fun playPending() {
        val station = PlaybackHub.pendingStation ?: return
        val queue = PlaybackHub.pendingQueue.ifEmpty { listOf(station) }
        val exo = player ?: return
        cancelSleep(restoreVolume = true)
        exo.volume = 1f
        val items = queue.map { it.toMediaItem() }
        val index = queue.indexOfFirst { it.id == station.id }.coerceAtLeast(0)
        exo.setMediaItems(items, index, C.TIME_UNSET)
        exo.prepare()
        exo.play()
        runCatching { LumenApp.instance.library.rememberPlayed(station) }
        PlaybackHub.publish {
            it.copy(station = station, queue = queue, isBuffering = true, error = null)
        }
    }

    private fun toggle() {
        val exo = player ?: return
        if (exo.isPlaying) exo.pause() else exo.play()
    }

    private fun skip(delta: Int) {
        val exo = player ?: return
        val queue = PlaybackHub.state.value.queue
        if (queue.isEmpty()) return
        val currentId = PlaybackHub.state.value.station?.id
        val index = queue.indexOfFirst { it.id == currentId }.let { if (it < 0) 0 else it }
        val next = (index + delta).mod(queue.size)
        val station = queue[next]
        if (exo.mediaItemCount == queue.size) {
            exo.seekToDefaultPosition(next)
            exo.play()
            PlaybackHub.publish { it.copy(station = station, title = "", artist = "", error = null, isBuffering = true) }
            runCatching { LumenApp.instance.library.rememberPlayed(station) }
        } else {
            PlaybackHub.requestPlay(station, queue)
            playPending()
        }
    }

    private fun stopPlayback() {
        cancelSleep(restoreVolume = true)
        player?.stop()
        PlaybackHub.publish { NowPlaying() }
        stopSelf()
    }

    private fun startSleep(minutes: Int) {
        if (minutes <= 0) {
            cancelSleep(restoreVolume = true)
            return
        }
        cancelSleep(restoreVolume = true)
        sleepEndsAt = System.currentTimeMillis() + minutes * 60_000L
        fading = false
        handler.post(sleepTick)
    }

    private fun cancelSleep(restoreVolume: Boolean) {
        handler.removeCallbacks(sleepTick)
        sleepEndsAt = null
        fading = false
        if (restoreVolume) player?.volume = 1f
        PlaybackHub.publish { it.copy(sleepRemainingMs = null) }
    }

    private fun finishSleep() {
        cancelSleep(restoreVolume = false)
        player?.pause()
        player?.volume = 1f
        PlaybackHub.publish { it.copy(isPlaying = false, sleepRemainingMs = null) }
    }

    private fun attachEqualizer() {
        val sessionId = player?.audioSessionId ?: return
        if (sessionId == 0) return
        if (equalizer == null) {
            equalizer = runCatching { Equalizer(0, sessionId).apply { enabled = true } }.getOrNull()
        }
        applyEqualizer(PlaybackHub.state.value.equalizerPreset)
    }

    private fun applyEqualizer(preset: String) {
        PlaybackHub.publish { it.copy(equalizerPreset = preset) }
        val eq = equalizer ?: return
        val bands = eq.numberOfBands.toInt()
        val range = eq.bandLevelRange
        val gains = EqualizerPresets.gains(preset, bands)
        for (band in 0 until bands) {
            val level = gains[band].toInt().coerceIn(range[0].toInt(), range[1].toInt())
            runCatching { eq.setBandLevel(band.toShort(), level.toShort()) }
        }
    }

    private fun enterForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.playback_channel),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply { description = getString(R.string.playback_channel_desc) },
            )
        }
        val launch = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_radio)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.playback_channel_desc))
            .setContentIntent(launch)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun Station.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(name)
            .setArtist(subtitle.ifBlank { "Live radio" })
            .setArtworkUri(favicon.takeIf { it.startsWith("http") }?.let(Uri::parse))
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(streamUrl)
            .setMediaMetadata(metadata)
            .build()
    }

    companion object {
        const val ACTION_PLAY = "com.lumen.radio.PLAY"
        const val ACTION_TOGGLE = "com.lumen.radio.TOGGLE"
        const val ACTION_NEXT = "com.lumen.radio.NEXT"
        const val ACTION_PREV = "com.lumen.radio.PREV"
        const val ACTION_STOP = "com.lumen.radio.STOP"
        const val ACTION_SLEEP = "com.lumen.radio.SLEEP"
        const val ACTION_CANCEL_SLEEP = "com.lumen.radio.CANCEL_SLEEP"
        const val ACTION_EQUALIZER = "com.lumen.radio.EQUALIZER"
        const val EXTRA_MINUTES = "minutes"
        const val EXTRA_PRESET = "preset"
        private const val CHANNEL_ID = "lumen_playback"
        private const val NOTIFICATION_ID = DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID
    }
}
