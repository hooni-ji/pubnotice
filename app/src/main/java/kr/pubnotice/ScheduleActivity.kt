package kr.pubnotice

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner

class ScheduleActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = Ui.scaffold(this, "확인 주기 / 시간대")

        val card1 = Ui.card(this)
        card1.addView(Ui.text(this, "확인 주기", 19f, true))
        card1.addView(
            Ui.text(this, "안드로이드 절전 때문에 정확한 시각보다 조금 늦을 수 있어요. (최소 15분)", 13f, false, Ui.GRAY)
        )
        val intervals = listOf(15, 30, 60, 120, 180, 360, 720, 1440)
        val labels = intervals.map {
            when {
                it < 60 -> "${it}분마다"
                it < 1440 -> "${it / 60}시간마다"
                else -> "하루 1번"
            }
        }
        val spInterval = Spinner(this)
        spInterval.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        spInterval.setSelection(intervals.indexOf(Prefs.intervalMin(this)).coerceAtLeast(1))
        spInterval.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                val m = intervals[pos]
                if (m != Prefs.intervalMin(this@ScheduleActivity)) {
                    Prefs.setIntervalMin(this@ScheduleActivity, m)
                    Scheduler.start(this@ScheduleActivity)
                }
            }

            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        card1.addView(spInterval, Ui.matchWrap(this, 8))
        content.addView(card1, Ui.matchWrap(this))

        val card2 = Ui.card(this)
        card2.addView(Ui.text(this, "확인할 시간대", 19f, true))
        card2.addView(
            Ui.text(this, "이 시간 동안만 확인합니다. 시작과 종료가 같으면 하루 종일 확인해요. (22시~6시처럼 자정을 넘겨도 됩니다)", 13f, false, Ui.GRAY)
        )
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val spStart = hourSpinner(Prefs.startHour(this))
        val spEnd = hourSpinner(Prefs.endHour(this))
        val listener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                Prefs.setWindow(this@ScheduleActivity, spStart.selectedItemPosition, spEnd.selectedItemPosition)
            }

            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        spStart.onItemSelectedListener = listener
        spEnd.onItemSelectedListener = listener
        row.addView(spStart)
        row.addView(Ui.text(this, "  ~  ", 18f))
        row.addView(spEnd)
        card2.addView(row, Ui.matchWrap(this, 8))
        content.addView(card2, Ui.matchWrap(this, 14))

        val card3 = Ui.card(this)
        card3.addView(Ui.text(this, "마감일 알림", 19f, true))
        card3.addView(
            Ui.text(this, "공지 제목·본문에서 신청 마감일을 추정해, 마감이 가까워지면 한 번 더 알려줍니다. (추정이라 틀릴 수 있어요)", 13f, false, Ui.GRAY)
        )
        val dlValues = listOf(0, 1, 2, 3)
        val dlLabels = listOf("사용 안 함", "마감 1일 전부터", "마감 2일 전부터", "마감 3일 전부터")
        val spDl = Spinner(this)
        spDl.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, dlLabels)
        spDl.setSelection(dlValues.indexOf(Prefs.deadlineDays(this)).coerceAtLeast(0))
        spDl.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                Prefs.setDeadlineDays(this@ScheduleActivity, dlValues[pos])
            }

            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        card3.addView(spDl, Ui.matchWrap(this, 8))
        content.addView(card3, Ui.matchWrap(this, 14))

        content.addView(
            Ui.smallButton(this, "배터리 최적화 설정 열기 (제한 없음 권장)", Ui.GRAY) {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            },
            Ui.matchWrap(this, 18)
        )
        content.addView(
            Ui.smallButton(this, "알림 권한/설정 열기", Ui.GRAY) {
                startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                )
            },
            Ui.matchWrap(this, 10)
        )
    }

    private fun hourSpinner(selected: Int): Spinner {
        val sp = Spinner(this)
        sp.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, (0..23).map { "${it}시" }
        )
        sp.setSelection(selected.coerceIn(0, 23))
        return sp
    }
}
