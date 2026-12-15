package kr.pubnotice

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var chip: TextView
    private lateinit var history: Ui.MenuCard
    private lateinit var sources: Ui.MenuCard
    private lateinit var keywords: Ui.MenuCard
    private lateinit var toggle: Ui.MenuCard
    private lateinit var sound: Ui.MenuCard
    private lateinit var schedule: Ui.MenuCard

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Ui.NAVY
        Notifier.ensureChannel(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        Scheduler.start(this)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Ui.BG)

        // ---------- 헤더 ----------
        val header = LinearLayout(this)
        header.orientation = LinearLayout.VERTICAL
        val hb = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Ui.NAVY, Ui.NAVY2))
        val r = Ui.dp(this, 30).toFloat()
        hb.cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, r, r, r, r)
        header.background = hb
        header.elevation = Ui.dp(this, 6).toFloat()
        header.setPadding(Ui.dp(this, 24), Ui.dp(this, 22), Ui.dp(this, 24), Ui.dp(this, 26))

        val titleRow = LinearLayout(this)
        titleRow.orientation = LinearLayout.HORIZONTAL
        titleRow.gravity = Gravity.CENTER_VERTICAL
        val logo = TextView(this)
        logo.text = "🔔"
        logo.textSize = 24f
        logo.gravity = Gravity.CENTER
        logo.background = Ui.circle(Ui.GOLD)
        titleRow.addView(logo, LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)))

        val tcol = LinearLayout(this)
        tcol.orientation = LinearLayout.VERTICAL
        tcol.addView(Ui.text(this, "공공기관 공지알림", 25f, true, Color.WHITE))
        tcol.addView(Ui.text(this, "새 공지를 키워드로 골라 알려드려요", 13f, false, Color.parseColor("#C9D1F0")))
        val tlp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        tlp.marginStart = Ui.dp(this, 14)
        titleRow.addView(tcol, tlp)
        header.addView(titleRow)

        val bar = View(this)
        bar.background = Ui.solid(this, Ui.GOLD, 2)
        val blp = LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 3))
        blp.topMargin = Ui.dp(this, 16)
        header.addView(bar, blp)

        chip = Ui.text(this, "", 12f, false, Color.WHITE)
        chip.background = Ui.solid(this, Color.parseColor("#2EFFFFFF"), 14)
        chip.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7))
        val clp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        clp.topMargin = Ui.dp(this, 14)
        header.addView(chip, clp)
        root.addView(header, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // ---------- 메뉴 ----------
        val sv = ScrollView(this)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), Ui.dp(this, 36))
        sv.addView(col)
        root.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        history = Ui.menuCard(this, "📋", "알림 내역", "받은 알림 보기 · 검색 · 즐겨찾기", Color.parseColor("#E8883A")) {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
        sources = Ui.menuCard(this, "🏛", "기관 수정/등록", "", Ui.BLUE) {
            startActivity(Intent(this, SourcesActivity::class.java))
        }
        keywords = Ui.menuCard(this, "🔑", "키워드 수정/등록", "", Ui.BLUE) {
            startActivity(Intent(this, KeywordsActivity::class.java))
        }
        toggle = Ui.menuCard(this, "🔔", "알림", "", Ui.GREEN) { toggleNotify() }
        sound = Ui.menuCard(this, "🎵", "알림 소리 설정", "", Ui.BLUE) {
            startActivity(Intent(this, SoundActivity::class.java))
        }
        schedule = Ui.menuCard(this, "⏱", "확인 주기 / 시간대", "", Ui.GRAY) {
            startActivity(Intent(this, ScheduleActivity::class.java))
        }

        col.addView(history.root, Ui.matchWrap(this, 8))
        col.addView(sources.root, Ui.matchWrap(this, 12))
        col.addView(keywords.root, Ui.matchWrap(this, 12))
        col.addView(toggle.root, Ui.matchWrap(this, 12))
        col.addView(sound.root, Ui.matchWrap(this, 12))
        col.addView(schedule.root, Ui.matchWrap(this, 12))

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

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
        // 알림 내역
        val unread = History.unreadCount(this)
        if (unread > 0) Ui.badge(this, history, "안 읽음 $unread", Ui.RED) else Ui.chevron(history)

        // 기관 / 키워드
        val all = Prefs.sources(this)
        val on = all.count { it.enabled }
        sources.sub.text = "확인할 사이트 ${on}곳 (등록 ${all.size}곳)"
        keywords.sub.text = "알림 ${Prefs.keywords(this).size}개 · 제외 ${Prefs.excludes(this).size}개"

        // 소리
        sound.sub.text = "현재: ${Notifier.soundLabel(this)}"

        // 주기 / 시간대
        val m = Prefs.intervalMin(this)
        val every = if (m < 60) "${m}분마다" else if (m < 1440) "${m / 60}시간마다" else "하루 1번"
        val s = Prefs.startHour(this)
        val e = Prefs.endHour(this)
        val win = if (s == e) "하루 종일" else "${s}시~${e}시"
        schedule.sub.text = "$every · $win"

        // 알림 켜짐/꺼짐 (색으로 구분)
        val enabled = Prefs.notifyEnabled(this)
        if (enabled) {
            toggle.root.background = Ui.ripple(Ui.rounded(this, Color.parseColor("#E5F6EC"), Ui.GREEN, 2, 18))
            toggle.icon.text = "🔔"
            toggle.icon.background = Ui.circle(Ui.withAlpha(Ui.GREEN, 0x40))
            toggle.title.text = "알림 ON"
            toggle.title.setTextColor(Color.parseColor("#1D7A50"))
            toggle.sub.text = "새 공지를 알려드리는 중 · 누르면 끕니다"
            Ui.badge(this, toggle, "ON", Ui.GREEN)
        } else {
            toggle.root.background = Ui.ripple(Ui.rounded(this, Color.parseColor("#E9EAEE"), Color.parseColor("#B3B7C4"), 2, 18))
            toggle.icon.text = "🔕"
            toggle.icon.background = Ui.circle(Ui.withAlpha(Color.GRAY, 0x40))
            toggle.title.text = "미알림 (꺼짐)"
            toggle.title.setTextColor(Ui.GRAY)
            toggle.sub.text = "알림을 받지 않는 중 · 누르면 켭니다"
            Ui.badge(this, toggle, "OFF", Ui.GRAY)
        }

        chip.text = "기관 ${on}곳 · 키워드 ${Prefs.keywords(this).size}개 · $every"
    }
}
