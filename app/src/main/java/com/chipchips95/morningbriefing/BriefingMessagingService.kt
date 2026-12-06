package com.chipchips95.morningbriefing

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * 새 브리핑이 GitHub 저장소에 올라오면 GitHub Actions가 FCM 토픽 "daily-briefing"으로 알림을 보냅니다.
 *
 * - 앱이 꺼져 있거나 백그라운드일 때: 시스템이 알림을 바로 띄우고, 누르면 MainActivity가
 *   data 값(date)을 인텐트 extra로 받아 그날 상세 브리핑을 엽니다.
 * - 앱이 켜져 있을 때: onMessageReceived가 호출되므로 여기서 같은 모양의 알림을 직접 띄웁니다.
 */
class BriefingMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        val date = message.data["date"]
        val title = message.notification?.title ?: getString(R.string.notif_title)
        val body = message.notification?.body ?: getString(R.string.notif_fallback)
        show(applicationContext, title, body, date)
    }

    override fun onNewToken(token: String) {
        // 토픽 방식이라 토큰을 서버에 보낼 필요는 없고, 새 토큰으로 구독만 다시 걸어 둡니다.
        subscribe()
    }

    companion object {
        const val TOPIC = "daily-briefing"
        private const val NOTIF_ID = 830

        fun subscribe() {
            FirebaseMessaging.getInstance().subscribeToTopic(TOPIC)
        }

        @SuppressLint("MissingPermission")
        fun show(ctx: Context, title: String, body: String, date: String?) {
            val nm = NotificationManagerCompat.from(ctx)
            if (!nm.areNotificationsEnabled()) return

            val open = Intent(ctx, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (Site.isDate(date)) open.putExtra(MainActivity.EXTRA_DATE, date)
            val pi = PendingIntent.getActivity(
                ctx, (date ?: "latest").hashCode(), open,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val n = NotificationCompat.Builder(ctx, BriefingWorker.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(ctx, R.color.slab))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            try {
                nm.notify(NOTIF_ID, n)
            } catch (_: SecurityException) {
            }
        }
    }
}
