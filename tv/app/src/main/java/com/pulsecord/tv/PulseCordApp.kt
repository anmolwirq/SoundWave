package com.pulsecord.tv

import android.app.Application
import com.pulsecord.tv.data.AppStore

class PulseCordApp : Application() {
    lateinit var store: AppStore
        private set

    override fun onCreate() {
        super.onCreate()
        store = AppStore(this)
    }
}
