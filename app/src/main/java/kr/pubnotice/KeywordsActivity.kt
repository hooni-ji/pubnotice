package kr.pubnotice

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast

class KeywordsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = Ui.scaffold(this, "키워드 수정/등록")

        content.addView(
            Ui.text(
                this,
                "키워드를 새로 추가해도 이미 올라와 있던 공지는 알림이 오지 않아요. 아래 버튼을 누르면 지금 목록에 있는 공지 중 키워드에 맞는 것을 알림 내역에 넣어 드립니다.",
                13f, false, Ui.GRAY
            ),
            Ui.matchWrap(this)
        )
        val scan = Ui.smallButton(this, "🔎 기존 공지에서 찾기", Ui.BLUE) { scanExisting() }
        scan.textSize = 16f
        content.addView(scan, Ui.matchWrap(this, 8))
        content.addView(
            section(
                "✅ 알림 받을 키워드",
                "공지 제목에 이 단어가 하나라도 들어 있으면 알림을 보냅니다. 기관마다 따로 정하려면 [기관 수정/등록]의 [키워드] 버튼을 쓰세요.",
                { Prefs.keywords(this) }, { Prefs.saveKeywords(this, it) }, Ui.GREEN
            ),
            Ui.matchWrap(this)
        )
        content.addView(
            section(
                "🚫 제외할 키워드",
                "위 키워드에 걸려도, 제목에 이 단어가 들어 있으면 알림을 보내지 않습니다.",
                { Prefs.excludes(this) }, { Prefs.saveExcludes(this, it) }, Ui.RED
            ),
            Ui.matchWrap(this, 16)
        )
    }

    private fun scanExisting() {
        Toast.makeText(this, "기존 공지를 검사하는 중입니다. 잠시만 기다려 주세요...", Toast.LENGTH_LONG).show()
        Thread {
            val msg = try {
                Checker.scanExisting(this)
            } catch (e: Exception) {
                "오류: ${e.message}"
            }
            runOnUiThread {
                AlertDialog.Builder(this)
                    .setTitle("기존 공지 검사 결과")
                    .setMessage(msg)
                    .setPositiveButton("확인", null)
                    .show()
            }
        }.start()
    }

    private fun section(
        title: String, hint: String,
        load: () -> MutableList<String>, save: (List<String>) -> Unit, color: Int
    ): LinearLayout {
        val card = Ui.card(this)
        card.addView(Ui.text(this, title, 19f, true, color))
        val h = Ui.text(this, hint, 13f, false, Ui.GRAY)
        h.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 8))
        card.addView(h)

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        card.addView(box)

        fun render() {
            box.removeAllViews()
            val list = load()
            if (list.isEmpty()) {
                box.addView(Ui.text(this, "등록된 키워드가 없습니다.", 14f, false, Ui.GRAY))
            }
            for (k in list) {
                val row = LinearLayout(this)
                row.orientation = LinearLayout.HORIZONTAL
                row.gravity = Gravity.CENTER_VERTICAL
                row.addView(
                    Ui.text(this, k, 17f),
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                )
                val edit = Ui.smallButton(this, "수정", Ui.GRAY) {
                    val et = EditText(this)
                    et.setText(k)
                    et.setSelection(k.length)
                    et.setSingleLine()
                    val wrap = LinearLayout(this)
                    wrap.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), 0)
                    wrap.addView(et, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    AlertDialog.Builder(this)
                        .setTitle("키워드 수정")
                        .setView(wrap)
                        .setPositiveButton("저장") { _, _ ->
                            val nv = et.text.toString().trim()
                            if (nv.isNotEmpty()) {
                                val l = load()
                                val i = l.indexOf(k)
                                if (i >= 0) l[i] = nv
                                save(l.distinct())
                                render()
                            }
                        }
                        .setNegativeButton("취소", null)
                        .show()
                }
                val del = Ui.smallButton(this, "삭제", Ui.RED) {
                    val l = load()
                    l.remove(k)
                    save(l)
                    render()
                }
                val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                p.marginStart = Ui.dp(this, 6)
                row.addView(edit, p)
                row.addView(del, p)
                box.addView(row, Ui.matchWrap(this, 6))
            }
        }

        val addRow = LinearLayout(this)
        addRow.orientation = LinearLayout.HORIZONTAL
        addRow.gravity = Gravity.CENTER_VERTICAL
        val input = EditText(this)
        input.hint = "새 키워드"
        input.setSingleLine()
        addRow.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val addBtn = Ui.smallButton(this, "추가", color) {
            val k = input.text.toString().trim()
            if (k.isNotEmpty()) {
                val l = load()
                if (l.contains(k)) {
                    Toast.makeText(this, "이미 등록된 키워드입니다.", Toast.LENGTH_SHORT).show()
                } else {
                    l.add(k)
                    save(l)
                    input.setText("")
                    render()
                }
            }
        }
        val ap = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        ap.marginStart = Ui.dp(this, 8)
        addRow.addView(addBtn, ap)
        card.addView(addRow, Ui.matchWrap(this, 10))

        render()
        return card
    }
}
