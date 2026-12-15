package kr.pubnotice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Icon
import android.media.RingtoneManager
import android.media.AudioAttributes
import android.net.Uri
import android.provider.Settings

object Notifier {
    private const val PREFIX = "notices"
    private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    /** 선택한 알림음마다 채널 ID가 달라집니다. (안드로이드는 만든 뒤 채널 소리를 앱이 바꿀 수 없어서) */
    fun ensureChannel(c: Context): String {
        val nm = c.getSystemService(NotificationManager::class.java)
        val key = Prefs.sound(c)
        val id = PREFIX + "_" + Integer.toHexString(key.hashCode())

        for (ch in nm.notificationChannels) {
            if (ch.id.startsWith(PREFIX) && ch.id != id) nm.deleteNotificationChannel(ch.id)
        }
        if (nm.getNotificationChannel(id) == null) {
            val ch = NotificationChannel(id, "공지 알림", NotificationManager.IMPORTANCE_HIGH)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            when (key) {
                "" -> ch.setSound(Settings.System.DEFAULT_NOTIFICATION_URI, attrs)
                "silent" -> ch.setSound(null, null)
                else -> ch.setSound(Uri.parse(key), attrs)
            }
            nm.createNotificationChannel(ch)
        }
        return id
    }

    fun soundLabel(c: Context): String {
        val key = Prefs.sound(c)
        return when (key) {
            "" -> "기본 알림음"
            "silent" -> "무음"
            else -> try {
                RingtoneManager.getRingtone(c, Uri.parse(key))?.getTitle(c) ?: "선택한 소리"
            } catch (e: Exception) {
                "선택한 소리"
            }
        }
    }

    fun show(
        c: Context, title: String, text: String, url: String, id: Int,
        bigText: String = text, boardUrl: String? = null
    ) {
        val channel = ensureChannel(c)
        val nm = c.getSystemService(NotificationManager::class.java)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(c, id, intent, FLAGS)
        val builder = Notification.Builder(c, channel)
            .setSmallIcon(R.drawable.ic_stat_notice)
            .setColor(Color.parseColor("#1E2A4A"))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().setBigContentTitle(title).bigText(bigText))
            .setContentIntent(pi)
            .setAutoCancel(true)
        if (boardUrl != null) {
            val boardIntent = Intent(Intent.ACTION_VIEW, Uri.parse(boardUrl))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val boardPi = PendingIntent.getActivity(c, id * 31 + 7, boardIntent, FLAGS)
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

    /** 기관을 읽지 못할 때 보내는 경고. 누르면 [기관 수정/등록] 화면이 열립니다. */
    fun warn(c: Context, title: String, text: String, id: Int) {
        val channel = ensureChannel(c)
        val nm = c.getSystemService(NotificationManager::class.java)
        val intent = Intent(c, SourcesActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(c, id, intent, FLAGS)
        val n = Notification.Builder(c, channel)
            .setSmallIcon(R.drawable.ic_stat_notice)
            .setColor(Color.parseColor("#D1495B"))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().setBigContentTitle(title).bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        nm.notify(id, n)
    }
}
