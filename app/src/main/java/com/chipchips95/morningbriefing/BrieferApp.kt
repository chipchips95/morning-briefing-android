package com.chipchips95.morningbriefing

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class BrieferApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(
            BriefingWorker.CHANNEL_ID,
            getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = getString(R.string.channel_desc) }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        BriefingWorker.schedule(this)
    }
}
