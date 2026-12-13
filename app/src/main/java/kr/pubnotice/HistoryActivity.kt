package kr.pubnotice

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryActivity : Activity() {

    private lateinit var info: TextView
    private lateinit var bar: LinearLayout
    private lateinit var listBox: LinearLayout
    private var items: List<Item> = emptyList()
    private var selectMode = false
    private val selected = HashSet<String>()
    private val boxes = HashMap<String, CheckBox>()
    private val fmt = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.KOREA)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = Ui.scaffold(this, "알림 내역")
        info = Ui.text(this, "", 13f, false, Ui.GRAY)
        content.addView(info, Ui.matchWrap(this))
        bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        content.addView(bar, Ui.matchWrap(this, 8))
        listBox = LinearLayout(this)
        listBox.orientation = LinearLayout.VERTICAL
        content.addView(listBox, Ui.matchWrap(this, 6))
    }

    override fun onResume() {
        super.onResume()
        renderList()
        renderBar()
    }

    private fun reload() {
        items = History.all(this)
        selected.retainAll(items.map { it.id }.toSet())
    }

    private fun addBtn(label: String, color: Int, action: () -> Unit) {
        val b = Ui.smallButton(this, label, color, action)
        val p = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        p.marginEnd = Ui.dp(this, 6)
        bar.addView(b, p)
    }

    private fun renderBar() {
        info.text = "총 ${items.size}개 / 최대 ${History.MAX}개 · 넘으면 오래된 알림부터 자동 삭제"
        bar.removeAllViews()
        if (!selectMode) {
            addBtn("지금 확인", Ui.BLUE) { runNow() }
            addBtn("선택 삭제", Ui.RED) {
                selectMode = true
                selected.clear()
                renderList()
                renderBar()
            }
        } else {
            val allSelected = items.isNotEmpty() && selected.size == items.size
            addBtn(if (allSelected) "전체 해제" else "전체 선택", Ui.BLUE) {
                selected.clear()
                if (!allSelected) items.forEach { selected.add(it.id) }
                renderList()
                renderBar()
            }
            addBtn("삭제 (${selected.size})", Ui.RED) { deleteSelected() }
            addBtn("취소", Ui.GRAY) {
                selectMode = false
                selected.clear()
                renderList()
                renderBar()
            }
        }
    }

    private fun renderList() {
        reload()
        listBox.removeAllViews()
        boxes.clear()
        if (items.isEmpty()) {
            val t = Ui.text(this, "아직 알림 내역이 없습니다.", 16f, false, Ui.GRAY)
            t.gravity = Gravity.CENTER
            listBox.addView(t, Ui.matchWrap(this, 40))
            return
        }
        for (item in items) {
            val row = Ui.card(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL

            if (selectMode) {
                val cb = CheckBox(this)
                cb.isChecked = selected.contains(item.id)
                cb.isClickable = false
                cb.isFocusable = false
                boxes[item.id] = cb
                row.addView(cb)
            }

            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            val t = Ui.text(this, (if (item.read) "" else "● ") + item.title, 16f, !item.read)
            t.maxLines = 2
            t.ellipsize = TextUtils.TruncateAt.END
            col.addView(t)
            col.addView(
                Ui.text(this, "${item.source} · ${fmt.format(Date(item.time))}", 12f, false, Ui.GRAY)
            )
            row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            row.setOnClickListener {
                if (selectMode) toggle(item.id) else showDetail(item)
            }
            row.setOnLongClickListener {
                if (!selectMode) {
                    selectMode = true
                    selected.clear()
                    selected.add(item.id)
                    renderList()
                    renderBar()
                }
                true
            }
            listBox.addView(row, Ui.matchWrap(this, 8))
        }
    }

    private fun toggle(id: String) {
        if (!selected.remove(id)) selected.add(id)
        boxes[id]?.isChecked = selected.contains(id)
        renderBar()
    }

    private fun deleteSelected() {
        if (selected.isEmpty()) {
            Toast.makeText(this, "삭제할 항목을 선택하세요.", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setMessage("선택한 ${selected.size}개를 삭제할까요?")
            .setPositiveButton("삭제") { _, _ ->
                History.delete(this, HashSet(selected))
                selectMode = false
                selected.clear()
                renderList()
                renderBar()
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun showDetail(item: Item) {
        History.markRead(this, item.id)
        val msg = "기관: ${item.source}\n" +
            "알림 시각: ${fmt.format(Date(item.time))}\n" +
            "걸린 키워드: ${item.keyword}\n\n" +
            "제목\n${item.title}\n\n" +
            "주소\n${item.link}"
        val tv = TextView(this)
        tv.text = msg
        tv.textSize = 15f
        tv.setTextColor(Color.BLACK)
        tv.setTextIsSelectable(true)
        tv.setPadding(Ui.dp(this, 22), Ui.dp(this, 16), Ui.dp(this, 22), Ui.dp(this, 8))
        val sv = ScrollView(this)
        sv.addView(tv)
        AlertDialog.Builder(this)
            .setTitle("공지 내용")
            .setView(sv)
            .setPositiveButton("공지 열기") { _, _ -> openLink(item.link) }
            .setNegativeButton("삭제") { _, _ -> History.delete(this, setOf(item.id)) }
            .setNeutralButton("닫기", null)
            .setOnDismissListener {
                renderList()
                renderBar()
            }
            .show()
    }

    private fun openLink(link: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
        } catch (e: Exception) {
            Toast.makeText(this, "주소를 열 수 없습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun runNow() {
        Toast.makeText(this, "확인 중...", Toast.LENGTH_SHORT).show()
        Thread {
            val msg = try {
                Checker.run(this)
            } catch (e: Exception) {
                "오류: ${e.message}"
            }
            runOnUiThread {
                renderList()
                renderBar()
                AlertDialog.Builder(this).setTitle("확인 결과").setMessage(msg)
                    .setPositiveButton("확인", null).show()
            }
        }.start()
    }
}
