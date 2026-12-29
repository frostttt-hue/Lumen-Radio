package com.lumen.radio.player

import com.lumen.radio.data.Station
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NowPlaying(
    val station: Station? = null,
    val queue: List<Station> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val error: String? = null,
    val sleepRemainingMs: Long? = null,
    val equalizerPreset: String = "Flat",
)

object PlaybackHub {
    private val _state = MutableStateFlow(NowPlaying())
    val state: StateFlow<NowPlaying> = _state.asStateFlow()

    @Volatile
    var pendingStation: Station? = null
        private set

    @Volatile
    var pendingQueue: List<Station> = emptyList()
        private set

    fun requestPlay(station: Station, queue: List<Station>) {
        pendingStation = station
        pendingQueue = queue.ifEmpty { listOf(station) }
        _state.value = _state.value.copy(
            station = station,
            queue = pendingQueue,
            error = null,
            isBuffering = true,
            title = "",
            artist = "",
        )
    }

    fun publish(transform: (NowPlaying) -> NowPlaying) {
        _state.value = transform(_state.value)
    }
}

object EqualizerPresets {
    val names = listOf("Flat", "Bass", "Treble", "Vocal", "Rock", "Pop", "Jazz", "Classical")

    fun gains(name: String, bandCount: Int): ShortArray {
        val curve = when (name) {
            "Bass" -> listOf(600, 400, 100, 0, -50)
            "Treble" -> listOf(-100, 0, 100, 350, 550)
            "Vocal" -> listOf(-150, 50, 450, 300, -50)
            "Rock" -> listOf(450, 200, -50, 200, 400)
            "Pop" -> listOf(150, 300, 350, 200, 50)
            "Jazz" -> listOf(300, 150, -50, 150, 350)
            "Classical" -> listOf(350, 200, 0, 200, 400)
            else -> listOf(0, 0, 0, 0, 0)
        }
        if (bandCount <= 0) return shortArrayOf()
        return ShortArray(bandCount) { index ->
            val position = if (bandCount == 1) 0f else index.toFloat() / (bandCount - 1)
            val scaled = position * (curve.lastIndex)
            val left = scaled.toInt().coerceIn(0, curve.lastIndex)
            val right = (left + 1).coerceAtMost(curve.lastIndex)
            val fraction = scaled - left
            val value = curve[left] + ((curve[right] - curve[left]) * fraction)
            value.toInt().toShort()
        }
    }
}
