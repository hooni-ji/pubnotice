package kr.pubnotice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri

object Notifier {
    private const val CH = "notices"

    fun ensureChannel(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CH) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CH, "공지 알림", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    fun show(c: Context, title: String, text: String, url: String, id: Int) {
        ensureChannel(c)
        val nm = c.getSystemService(NotificationManager::class.java)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        val pi = PendingIntent.getActivity(
            c, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = Notification.Builder(c, CH)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        nm.notify(id, n)
    }
}
