package com.pulsecord.mobile

import android.app.Application
import com.pulsecord.mobile.data.AppStore

class PulseCordApp : Application() {
    lateinit var store: AppStore
        private set

    override fun onCreate() {
        super.onCreate()
        store = AppStore(this)
    }
}
