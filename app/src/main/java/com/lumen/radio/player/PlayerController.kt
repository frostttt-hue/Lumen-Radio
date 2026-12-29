package com.lumen.radio.player

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.lumen.radio.LumenApp
import com.lumen.radio.data.Station
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PlayerController(private val context: Context) {
    private val scope = CoroutineScope(Dispatchers.IO)

    fun play(station: Station, queue: List<Station> = listOf(station)) {
        PlaybackHub.requestPlay(station, queue)
        start(RadioPlaybackService.ACTION_PLAY)
        scope.launch { LumenApp.instance.radio.countClick(station.id) }
    }

    fun toggle() = start(RadioPlaybackService.ACTION_TOGGLE)

    fun next() = start(RadioPlaybackService.ACTION_NEXT)

    fun previous() = start(RadioPlaybackService.ACTION_PREV)

    fun stop() {
        context.startService(Intent(context, RadioPlaybackService::class.java).setAction(RadioPlaybackService.ACTION_STOP))
    }

    fun sleep(minutes: Int) {
        start(RadioPlaybackService.ACTION_SLEEP, minutes = minutes)
    }

    fun cancelSleep() = start(RadioPlaybackService.ACTION_CANCEL_SLEEP)

    fun equalizer(preset: String) {
        start(RadioPlaybackService.ACTION_EQUALIZER, preset = preset)
    }

    private fun start(action: String, minutes: Int? = null, preset: String? = null) {
        val intent = Intent(context, RadioPlaybackService::class.java).setAction(action)
        if (minutes != null) intent.putExtra(RadioPlaybackService.EXTRA_MINUTES, minutes)
        if (preset != null) intent.putExtra(RadioPlaybackService.EXTRA_PRESET, preset)
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (error: RuntimeException) {
            PlaybackHub.publish {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    error = "Playback could not start. Try again.",
                )
            }
        }
    }
}
