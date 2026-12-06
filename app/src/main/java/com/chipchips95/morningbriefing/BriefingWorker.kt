package com.chipchips95.morningbriefing

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * (사용 중지) Firebase 푸시로 바뀌면서 더는 예약하지 않습니다. 이미 설치된 앱의 예약은 BrieferApp에서 cancel()로 지웁니다.
 * 채널 id(CHANNEL_ID)는 푸시 알림에서도 그대로 씁니다.
 *
 * 30분마다 data/index.json 의 가장 최근 날짜를 확인하고, 처음 보는 날짜면 알림을 띄웁니다.
 * 브리핑은 매일 아침 8시 30분쯤 올라오므로 그 뒤 첫 확인 때 알림이 뜹니다.
 */
class BriefingWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            check()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun check(): Result {
        val conn = URL("${Site.INDEX_URL}?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 15_000
        conn.useCaches = false
        val body = try {
            if (conn.responseCode != 200) return Result.retry()
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }

        val arr = JSONArray(body)
        var latest: JSONObject? = null
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (!Site.isDate(o.optString("date"))) continue
            if (latest == null || o.getString("date") > latest.getString("date")) latest = o
        }
        latest ?: return Result.success()
        val date = latest.getString("date")

        val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val seen = prefs.getString(KEY_LAST_SEEN, null)
        if (seen == null) {
            // 설치 직후 첫 확인: 이미 올라와 있던 브리핑으로는 알림을 띄우지 않습니다.
            prefs.edit().putString(KEY_LAST_SEEN, date).apply()
            return Result.success()
        }
        if (date > seen) {
            notify(date, latest.optString("oneLiner"))
            prefs.edit().putString(KEY_LAST_SEEN, date).apply()
        }
        return Result.success()
    }

    @SuppressLint("MissingPermission")
    private fun notify(date: String, oneLiner: String) {
        val ctx = applicationContext
        val nm = NotificationManagerCompat.from(ctx)
        if (!nm.areNotificationsEnabled()) return

        val open = Intent(ctx, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_DATE, date)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi = PendingIntent.getActivity(
            ctx, date.hashCode(), open,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val m = date.substring(5, 7).toInt()
        val d = date.substring(8, 10).toInt()
        val text = oneLiner.ifBlank { "${m}월 ${d}일 브리핑을 확인해 보세요." }

        val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(ctx, R.color.slab))
            .setContentTitle(ctx.getString(R.string.notif_title) + " · ${m}/${d}")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            nm.notify(NOTIF_ID, n)
        } catch (_: SecurityException) {
        }
    }

    companion object {
        const val CHANNEL_ID = "briefing"
        private const val NOTIF_ID = 830
        private const val PREFS = "briefing_worker"
        private const val KEY_LAST_SEEN = "last_seen_date"
        private const val WORK_NAME = "briefing-check"

        fun cancel(ctx: Context) {
            WorkManager.getInstance(ctx).cancelUniqueWork(WORK_NAME)
        }

        fun schedule(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<BriefingWorker>(30, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
