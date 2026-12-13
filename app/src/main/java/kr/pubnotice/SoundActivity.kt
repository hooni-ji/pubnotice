package kr.pubnotice

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.TextView
import android.widget.Toast

class SoundActivity : Activity() {

    private lateinit var current: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = Ui.scaffold(this, "알림 소리 설정")

        val card = Ui.card(this)
        card.addView(Ui.text(this, "현재 알림 소리", 14f, false, Ui.GRAY))
        current = Ui.text(this, "", 20f, true)
        current.setPadding(0, Ui.dp(this, 4), 0, 0)
        card.addView(current)
        content.addView(card, Ui.matchWrap(this))

        content.addView(
            Ui.smallButton(this, "🎵  알림 소리 선택", Ui.BLUE) { pick() }.also { it.textSize = 17f },
            Ui.matchWrap(this, 16)
        )
        content.addView(
            Ui.smallButton(this, "🔊  테스트 알림 보내기", Ui.GREEN) {
                Notifier.show(this, "공지알림 테스트", "이 알림이 선택한 소리입니다.", "https://www.google.com", 1)
            }.also { it.textSize = 17f },
            Ui.matchWrap(this, 10)
        )
        content.addView(
            Ui.smallButton(this, "기본 알림음으로 되돌리기", Ui.GRAY) {
                Prefs.setSound(this, "")
                Notifier.ensureChannel(this)
                refresh()
            },
            Ui.matchWrap(this, 10)
        )
        content.addView(
            Ui.smallButton(this, "시스템 알림 설정 열기 (진동 등)", Ui.GRAY) {
                startActivity(
                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                        .putExtra(Settings.EXTRA_CHANNEL_ID, Notifier.ensureChannel(this))
                )
            },
            Ui.matchWrap(this, 10)
        )
        content.addView(
            Ui.text(
                this,
                "알림 소리를 바꾸면 이후 오는 알림부터 적용됩니다. 소리가 안 나면 폰이 무음/방해 금지 모드인지 확인해 주세요.",
                13f, false, Ui.GRAY
            ),
            Ui.matchWrap(this, 16)
        )
        refresh()
    }

    private fun refresh() {
        val key = Prefs.sound(this)
        current.text = when (key) {
            "" -> "기본 알림음"
            "silent" -> "무음"
            else -> try {
                RingtoneManager.getRingtone(this, Uri.parse(key))?.getTitle(this) ?: "선택한 소리"
            } catch (e: Exception) {
                "선택한 소리"
            }
        }
    }

    private fun pick() {
        val key = Prefs.sound(this)
        val existing: Uri? = when (key) {
            "" -> Settings.System.DEFAULT_NOTIFICATION_URI
            "silent" -> null
            else -> Uri.parse(key)
        }
        val i = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "알림 소리 선택")
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
        i.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
        startActivityForResult(i, 100)
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {
            val uri = data.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            Prefs.setSound(this, uri?.toString() ?: "silent")
            Notifier.ensureChannel(this)
            refresh()
            Toast.makeText(this, "알림 소리를 바꿨습니다.", Toast.LENGTH_SHORT).show()
        }
    }
}
