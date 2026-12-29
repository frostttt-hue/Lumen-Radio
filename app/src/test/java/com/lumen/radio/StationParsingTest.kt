package com.lumen.radio

import com.lumen.radio.data.Station
import com.lumen.radio.data.StreamUrl
import com.lumen.radio.player.EqualizerPresets
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StationParsingTest {
    @Test
    fun playableUrlsRequireHttp() {
        assertTrue(StreamUrl.isPlayable("https://stream.example/live.mp3"))
        assertTrue(StreamUrl.isPlayable("http://stream.example/live"))
        assertFalse(StreamUrl.isPlayable("javascript:alert(1)"))
        assertFalse(StreamUrl.isPlayable("ftp://stream.example"))
    }

    @Test
    fun parsesDirectoryStation() {
        val json = JSONObject(
            """
            {
              "stationuuid": "abc",
              "name": "Night Wave",
              "url": "http://example.com/raw",
              "url_resolved": "https://example.com/live.mp3",
              "favicon": "https://example.com/icon.png",
              "tags": "jazz,night",
              "country": "Canada",
              "countrycode": "CA",
              "language": "english",
              "codec": "MP3",
              "bitrate": 128,
              "votes": 12,
              "clickcount": 4,
              "hls": 0,
              "lastcheckok": 1
            }
            """.trimIndent(),
        )
        val station = Station.fromApi(json)
        assertNotNull(station)
        assertEquals("https://example.com/live.mp3", station!!.streamUrl)
        assertEquals(listOf("jazz", "night"), station.tags)
        assertEquals("Canada · english · 128 kbps · MP3", station.subtitle)
    }

    @Test
    fun ignoresJsonNullFavicon() {
        val json = JSONObject(
            """
            {
              "stationuuid": "abc",
              "name": "Night Wave",
              "url_resolved": "https://example.com/live.mp3",
              "favicon": null,
              "country": null
            }
            """.trimIndent(),
        )
        val station = Station.fromApi(json)
        assertNotNull(station)
        assertEquals("", station!!.favicon)
        assertEquals("", station.country)
    }

    @Test
    fun equalizerCurveMatchesBandCount() {
        val gains = EqualizerPresets.gains("Bass", 5)
        assertEquals(5, gains.size)
        assertTrue(gains[0] > gains[4])
    }
}
