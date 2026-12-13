package kr.pubnotice

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var historyBtn: Button
    private lateinit var toggleBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Notifier.ensureChannel(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        Scheduler.start(this)

        val sv = ScrollView(this)
        sv.setBackgroundColor(Ui.BG)
        sv.isFillViewport = true
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.setPadding(Ui.dp(this, 28), Ui.dp(this, 40), Ui.dp(this, 28), Ui.dp(this, 36))
        sv.addView(col)
        setContentView(sv)

        val title = Ui.text(this, "공공기관 공지알림", 28f, true, Color.parseColor("#303F9F"))
        title.gravity = Gravity.CENTER
        col.addView(title, Ui.matchWrap(this))
        status = Ui.text(this, "", 13f, false, Ui.GRAY)
        status.gravity = Gravity.CENTER
        col.addView(status, Ui.matchWrap(this, 6))

        historyBtn = Ui.bigButton(
            this, "📋  알림 내역",
            Color.parseColor("#FFE3D0"), Color.parseColor("#FFB98A"), Color.parseColor("#F08A3C")
        ) { startActivity(Intent(this, HistoryActivity::class.java)) }
        col.addView(historyBtn, Ui.matchFixed(this, 76, 28))

        col.addView(
            blue("🏛  기관 수정/등록") { startActivity(Intent(this, SourcesActivity::class.java)) },
            Ui.matchFixed(this, 76, 18)
        )
        col.addView(
            blue("🔑  키워드 수정/등록") { startActivity(Intent(this, KeywordsActivity::class.java)) },
            Ui.matchFixed(this, 76, 18)
        )

        toggleBtn = Ui.bigButton(
            this, "", Color.WHITE, Color.WHITE, Color.GRAY
        ) { toggleNotify() }
        col.addView(toggleBtn, Ui.matchFixed(this, 76, 18))

        col.addView(
            blue("🎵  알림 소리 설정") { startActivity(Intent(this, SoundActivity::class.java)) },
            Ui.matchFixed(this, 76, 18)
        )

        val sched = Ui.smallButton(this, "⏱  확인 주기 / 시간대 설정", Ui.GRAY) {
            startActivity(Intent(this, ScheduleActivity::class.java))
        }
        sched.textSize = 15f
        col.addView(sched, Ui.matchWrap(this, 28))
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun blue(label: String, onClick: () -> Unit): Button =
        Ui.bigButton(
            this, label,
            Color.parseColor("#E3EBFF"), Color.parseColor("#A9C3FF"), Color.parseColor("#4F7BD0"), onClick
        )

    private fun toggleNotify() {
        val now = !Prefs.notifyEnabled(this)
        Prefs.setNotifyEnabled(this, now)
        if (now) {
            // 꺼져 있던 동안의 공지가 한꺼번에 알림으로 오지 않도록 기준을 새로 잡습니다.
            Prefs.resetBaselines(this)
            Scheduler.start(this)
            Toast.makeText(this, "알림을 켰습니다. 지금부터 새로 올라오는 공지를 알려드려요.", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, "알림을 껐습니다.", Toast.LENGTH_SHORT).show()
        }
        refresh()
    }

    private fun refresh() {
        val unread = History.unreadCount(this)
        historyBtn.text = if (unread > 0) "📋  알림 내역  (안 읽음 $unread)" else "📋  알림 내역"

        val on = Prefs.notifyEnabled(this)
        if (on) {
            toggleBtn.text = "🔔  알림 ON\n(누르면 알림을 끕니다)"
            toggleBtn.background = Ui.gradient(
                this, Color.parseColor("#D9F9D9"), Color.parseColor("#6FD87A"), Ui.GREEN
            )
        } else {
            toggleBtn.text = "🔕  미알림 (알림 꺼짐)\n(누르면 알림을 켭니다)"
            toggleBtn.background = Ui.gradient(
                this, Color.parseColor("#F2F2F2"), Color.parseColor("#BDBDBD"), Color.parseColor("#757575")
            )
        }

        val srcOn = Prefs.sources(this).count { it.enabled }
        val kw = Prefs.keywords(this).size
        val ex = Prefs.excludes(this).size
        val m = Prefs.intervalMin(this)
        val every = if (m < 60) "${m}분" else if (m < 1440) "${m / 60}시간" else "하루 1번"
        status.text = "기관 ${srcOn}곳 · 키워드 ${kw}개 · 제외 ${ex}개 · 확인 주기 $every"
    }
}
