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
        // 알림은 이제 Firebase 푸시로 받습니다. 예전 30분 주기 확인 작업은 중복 알림이 나지 않게 끕니다.
        BriefingWorker.cancel(this)
        BriefingMessagingService.subscribe()
    }
}
