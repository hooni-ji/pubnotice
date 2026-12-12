package kr.pubnotice

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var kwBox: LinearLayout
    private lateinit var kwInput: EditText
    private lateinit var result: TextView

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Notifier.ensureChannel(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        Scheduler.start(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(40))
        }
        val sv = ScrollView(this)
        sv.addView(root)
        setContentView(sv)

        // ---- 기관 ----
        root.addView(header("알림 받을 기관"))
        root.addView(hint("체크하면 해당 기관의 공지를 약 30분마다 확인합니다. 주소는 필요하면 직접 고칠 수 있어요."))
        for (s in Prefs.sources(this)) {
            val cb = CheckBox(this)
            cb.text = s.name
            cb.textSize = 17f
            cb.isChecked = s.enabled
            cb.setOnCheckedChangeListener { _, v -> Prefs.setEnabled(this, s.id, v) }
            root.addView(cb)

            val et = EditText(this)
            et.setText(s.url)
            et.textSize = 12f
            et.setSingleLine()
            et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            et.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
                override fun onTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
                override fun afterTextChanged(e: Editable?) {
                    Prefs.setUrl(this@MainActivity, s.id, e.toString().trim())
                }
            })
            root.addView(et)
        }

        // ---- 키워드 ----
        root.addView(header("키워드"))
        root.addView(hint("공지 제목에 아래 단어가 하나라도 들어 있으면 알림을 보냅니다."))
        kwBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(kwBox)

        val addRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        kwInput = EditText(this)
        kwInput.hint = "새 키워드"
        kwInput.setSingleLine()
        addRow.addView(kwInput, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val addBtn = Button(this)
        addBtn.text = "추가"
        addBtn.setOnClickListener {
            val k = kwInput.text.toString().trim()
            if (k.isNotEmpty()) {
                val list = Prefs.keywords(this)
                if (!list.contains(k)) list.add(k)
                Prefs.saveKeywords(this, list)
                kwInput.setText("")
                refreshKeywords()
            }
        }
        addRow.addView(addBtn)
        root.addView(addRow)
        refreshKeywords()

        // ---- 자동 확인 시간 ----
        root.addView(header("자동 확인 시간"))
        root.addView(hint("확인 간격과 확인할 시간대를 정합니다. 안드로이드 절전 때문에 정확한 시각보다 조금 늦을 수 있어요. (최소 15분)"))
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
                if (m != Prefs.intervalMin(this@MainActivity)) {
                    Prefs.setIntervalMin(this@MainActivity, m)
                    Scheduler.start(this@MainActivity)
                }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        root.addView(spInterval)

        root.addView(hint("확인할 시간대 (시작과 종료가 같으면 하루 종일 확인합니다)"))
        val winRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val spStart = hourSpinner(Prefs.startHour(this))
        val spEnd = hourSpinner(Prefs.endHour(this))
        val saveWindow = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                Prefs.setWindow(this@MainActivity, spStart.selectedItemPosition, spEnd.selectedItemPosition)
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        spStart.onItemSelectedListener = saveWindow
        spEnd.onItemSelectedListener = saveWindow
        winRow.addView(spStart)
        val tilde = TextView(this)
        tilde.text = "  ~  "
        winRow.addView(tilde)
        winRow.addView(spEnd)
        root.addView(winRow)

        // ---- 도구 ----
        root.addView(header("확인 / 설정"))
        root.addView(button("지금 확인하기") { runNow() })
        root.addView(button("테스트 알림 보내기") {
            Notifier.show(this, "공지알림 테스트", "이 알림이 보이면 정상입니다.", "https://www.google.com", 1)
        })
        root.addView(button("알림 설정 열기") {
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            )
        })
        root.addView(button("배터리 최적화 설정 열기 (제한 없음 권장)") {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        })
        result = TextView(this)
        result.textSize = 14f
        result.setPadding(0, dp(12), 0, 0)
        root.addView(result)
    }

    private fun runNow() {
        result.text = "확인 중..."
        Thread {
            val msg = try {
                Checker.run(this)
            } catch (e: Exception) {
                "오류: ${e.message}"
            }
            runOnUiThread { result.text = msg }
        }.start()
    }

    private fun refreshKeywords() {
        kwBox.removeAllViews()
        for (k in Prefs.keywords(this)) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val tv = TextView(this)
            tv.text = k
            tv.textSize = 17f
            row.addView(tv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            val edit = Button(this)
            edit.text = "수정"
            edit.setOnClickListener {
                val list = Prefs.keywords(this)
                list.remove(k)
                Prefs.saveKeywords(this, list)
                kwInput.setText(k)
                kwInput.setSelection(k.length)
                refreshKeywords()
            }
            row.addView(edit)

            val del = Button(this)
            del.text = "삭제"
            del.setOnClickListener {
                val list = Prefs.keywords(this)
                list.remove(k)
                Prefs.saveKeywords(this, list)
                refreshKeywords()
            }
            row.addView(del)
            kwBox.addView(row)
        }
    }

    private fun hourSpinner(selected: Int): Spinner {
        val sp = Spinner(this)
        sp.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, (0..23).map { "${it}시" }
        )
        sp.setSelection(selected.coerceIn(0, 23))
        return sp
    }

    private fun header(t: String): View {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = 20f
        tv.setTypeface(tv.typeface, android.graphics.Typeface.BOLD)
        tv.setPadding(0, dp(24), 0, dp(4))
        return tv
    }

    private fun hint(t: String): View {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = 13f
        tv.setPadding(0, 0, 0, dp(8))
        return tv
    }

    private fun button(label: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = label
        b.setOnClickListener { onClick() }
        return b
    }
}
