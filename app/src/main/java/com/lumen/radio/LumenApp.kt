package com.lumen.radio

import android.app.Application
import com.lumen.radio.data.LibraryStore
import com.lumen.radio.data.RadioBrowserClient
import com.lumen.radio.data.SettingsStore

class LumenApp : Application() {
    lateinit var library: LibraryStore
        private set
    lateinit var settings: SettingsStore
        private set
    val radio = RadioBrowserClient()

    override fun onCreate() {
        super.onCreate()
        instance = this
        library = LibraryStore(this)
        settings = SettingsStore(this)
    }

    companion object {
        lateinit var instance: LumenApp
            private set
    }
}
