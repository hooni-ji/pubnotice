package kr.pubnotice

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.Toast

class SourcesActivity : Activity() {

    private lateinit var listBox: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = Ui.scaffold(this, "기관 수정/등록")
        content.addView(
            Ui.text(
                this,
                "공지사항 '목록' 페이지 주소를 등록하세요. 스위치로 기관별 확인을 켜고 끌 수 있고, [테스트]로 공지가 제대로 읽히는지 확인할 수 있어요.",
                13f, false, Ui.GRAY
            ),
            Ui.matchWrap(this)
        )

        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        val add = Ui.smallButton(this, "＋ 기관 추가", Ui.GREEN) { editDialog(null) }
        val restore = Ui.smallButton(this, "기본 기관 복원", Ui.GRAY) {
            val n = Prefs.restoreDefaults(this)
            Toast.makeText(this, if (n > 0) "${n}곳을 복원했습니다." else "복원할 기본 기관이 없습니다.", Toast.LENGTH_SHORT).show()
            render()
        }
        val p1 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        p1.marginEnd = Ui.dp(this, 6)
        bar.addView(add, p1)
        bar.addView(restore, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(bar, Ui.matchWrap(this, 10))

        listBox = LinearLayout(this)
        listBox.orientation = LinearLayout.VERTICAL
        content.addView(listBox, Ui.matchWrap(this, 6))
        render()
    }

    private fun render() {
        listBox.removeAllViews()
        val list = Prefs.sources(this)
        if (list.isEmpty()) {
            val t = Ui.text(this, "등록된 기관이 없습니다.", 16f, false, Ui.GRAY)
            t.gravity = Gravity.CENTER
            listBox.addView(t, Ui.matchWrap(this, 30))
            return
        }
        for (s in list) {
            val card = Ui.card(this)

            val head = LinearLayout(this)
            head.orientation = LinearLayout.HORIZONTAL
            head.gravity = Gravity.CENTER_VERTICAL
            head.addView(
                Ui.text(this, s.name, 18f, true),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            val sw = Switch(this)
            sw.isChecked = s.enabled
            sw.setOnCheckedChangeListener { _, v -> Prefs.setEnabled(this, s.id, v) }
            head.addView(sw)
            card.addView(head)

            val url = Ui.text(this, s.url, 12f, false, Ui.GRAY)
            url.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 8))
            card.addView(url)

            val btns = LinearLayout(this)
            btns.orientation = LinearLayout.HORIZONTAL
            fun addBtn(label: String, color: Int, action: () -> Unit) {
                val b = Ui.smallButton(this, label, color, action)
                val p = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                p.marginEnd = Ui.dp(this, 6)
                btns.addView(b, p)
            }
            addBtn("테스트", Ui.BLUE) { testSource(s) }
            addBtn("수정", Ui.GRAY) { editDialog(s) }
            addBtn("삭제", Ui.RED) { confirmDelete(s) }
            card.addView(btns)

            listBox.addView(card, Ui.matchWrap(this, 10))
        }
    }

    private fun editDialog(src: Source?) {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), 0)
        val name = EditText(this)
        name.hint = "기관 이름"
        name.setSingleLine()
        name.setText(src?.name ?: "")
        val url = EditText(this)
        url.hint = "공지사항 목록 주소 (https://...)"
        url.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        url.setText(src?.url ?: "")
        box.addView(name)
        box.addView(url)

        AlertDialog.Builder(this)
            .setTitle(if (src == null) "기관 추가" else "기관 수정")
            .setView(box)
            .setPositiveButton("저장") { _, _ ->
                val n = name.text.toString().trim()
                var u = url.text.toString().trim()
                if (n.isEmpty() || u.isEmpty()) {
                    Toast.makeText(this, "이름과 주소를 모두 입력하세요.", Toast.LENGTH_SHORT).show()
                } else {
                    if (!u.startsWith("http", true)) u = "https://$u"
                    if (src == null) Prefs.addSource(this, n, u) else Prefs.updateSource(this, src.id, n, u)
                    render()
                }
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun confirmDelete(s: Source) {
        AlertDialog.Builder(this)
            .setMessage("'${s.name}' 기관을 삭제할까요?")
            .setPositiveButton("삭제") { _, _ ->
                Prefs.deleteSource(this, s.id)
                render()
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun testSource(s: Source) {
        Toast.makeText(this, "확인 중...", Toast.LENGTH_SHORT).show()
        Thread {
            val msg = try {
                val l = Checker.fetch(s.url)
                if (l.isEmpty()) {
                    "공지 목록을 찾지 못했습니다.\n공지사항 '목록' 페이지 주소인지 확인해 주세요."
                } else {
                    "공지 ${l.size}건을 읽었습니다.\n\n" + l.take(5).joinToString("\n") { "• " + it.title }
                }
            } catch (e: Exception) {
                "접속 실패 (${e.javaClass.simpleName})\n주소와 인터넷 연결을 확인해 주세요."
            }
            runOnUiThread {
                AlertDialog.Builder(this).setTitle(s.name).setMessage(msg)
                    .setPositiveButton("확인", null).show()
            }
        }.start()
    }
}
