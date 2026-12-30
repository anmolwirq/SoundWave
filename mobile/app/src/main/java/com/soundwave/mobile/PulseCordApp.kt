package com.soundwave.mobile

import android.app.Application
import com.soundwave.mobile.data.AppStore

class PulseCordApp : Application() {
    lateinit var store: AppStore
        private set

    override fun onCreate() {
        super.onCreate()
        store = AppStore(this)
    }
}
