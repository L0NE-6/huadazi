package dev.echoreply.app

import android.app.Application

class EchoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        EchoRepo.get(this)
    }
}
