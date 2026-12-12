package kr.pubnotice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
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

    fun show(c: Context, title: String, text: String, url: String, id: Int, bigText: String = text, boardUrl: String? = null) {
        ensureChannel(c)
        val nm = c.getSystemService(NotificationManager::class.java)
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(c, id, intent, flags)
        val builder = Notification.Builder(c, CH)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().setBigContentTitle(title).bigText(bigText))
            .setContentIntent(pi)
            .setAutoCancel(true)
        if (boardUrl != null) {
            val boardIntent = Intent(Intent.ACTION_VIEW, Uri.parse(boardUrl))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val boardPi = PendingIntent.getActivity(c, id * 31 + 7, boardIntent, flags)
            builder.addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(c, android.R.drawable.ic_menu_view),
                    "공지 목록(홈페이지)",
                    boardPi
                ).build()
            )
        }
        nm.notify(id, builder.build())
    }
}
