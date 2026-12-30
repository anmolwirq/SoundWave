package com.soundwave.tv

import android.app.Application
import com.soundwave.tv.data.AppStore

class PulseCordApp : Application() {
    lateinit var store: AppStore
        private set

    override fun onCreate() {
        super.onCreate()
        store = AppStore(this)
    }
}
