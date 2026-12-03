package io.github.abusaeedbd.unseen.scam

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.abusaeedbd.unseen.R
import io.github.abusaeedbd.unseen.data.AppNames
import io.github.abusaeedbd.unseen.data.EventLog
import io.github.abusaeedbd.unseen.data.Prefs
import io.github.abusaeedbd.unseen.data.ScamText
import io.github.abusaeedbd.unseen.dns.Blocklist
import io.github.abusaeedbd.unseen.ui.LinkCheckActivity
import java.util.concurrent.Executors

/**
 * Reads new notifications (SMS, WhatsApp, Messenger and others) on the phone and warns when
 * one looks like a scam. Nothing is stored or sent anywhere: the text is checked in memory
 * and dropped. Only works after the user turns on Notification access for Unseen.
 */
class ScamWatchService : NotificationListenerService() {

    private val worker = Executors.newSingleThreadExecutor()
    private val recent = LinkedHashMap<String, Long>()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val n = sbn ?: return
        if (n.packageName == packageName) return
        if (n.isOngoing) return
        if (!Prefs.scamWatch(this)) return
        val extras = n.notification?.extras ?: return
        val text = listOfNotNull(
            extras.getCharSequence(Notification.EXTRA_TITLE),
            extras.getCharSequence(Notification.EXTRA_TEXT),
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT),
        ).joinToString(" \n").take(2000)
        if (text.length < 8) return
        // The same message is often posted several times (updates, summaries): check once.
        val key = n.packageName + "|" + text.hashCode()
        synchronized(recent) {
            val now = System.currentTimeMillis()
            recent.entries.removeAll { now - it.value > 10 * 60_000L }
            if (recent.containsKey(key)) return
            recent[key] = now
        }
        worker.execute {
            try {
                Blocklist.awaitLoaded(3)
                val warning = ScamText.check(text) { Blocklist.categoryOf(it) } ?: return@execute
                warn(n.packageName, text, warning)
            } catch (e: Exception) {
                android.util.Log.w("Unseen", "Scam check failed", e)
            }
        }
    }

    private fun warn(fromPackage: String, text: String, w: ScamText.Warning) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Scam message warnings", NotificationManager.IMPORTANCE_HIGH))
        val bn = Prefs.language(this) == "bn"
        val app = AppNames.label(this, fromPackage)
        val title = (if (bn) w.titleBn else w.titleEn) + " · " + app
        val body = if (bn) w.adviceBn else w.adviceEn
        val open = PendingIntent.getActivity(
            this, 7,
            Intent(this, LinkCheckActivity::class.java)
                .setAction(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, text)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_unseen)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(BASE_ID + (text.hashCode() and 0xFFF), notification)
        } catch (e: SecurityException) { }
        EventLog.add(this, "Possible scam message in $app: ${w.titleEn}", warning = true)
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "scam_messages"
        private const val BASE_ID = 9000
    }
}
