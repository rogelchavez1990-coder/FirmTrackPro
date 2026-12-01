package com.firmtrack.pro

import android.app.Application
import com.firmtrack.pro.worker.AutoScanWorker
import com.firmtrack.pro.worker.NotificationHelper

class FirmTrackApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        AutoScanWorker.schedule(this, enabled = true, intervalMinutes = 30)
    }
}
