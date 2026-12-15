package kr.pubnotice

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

class HistoryActivity : Activity() {

    private lateinit var info: TextView
    private lateinit var search: EditText
    private lateinit var srcBtn: Button
    private lateinit var favBtn: Button
    private lateinit var bar: LinearLayout
    private lateinit var listBox: LinearLayout

    private var items: MutableList<Item> = mutableListOf()
    private var shown: List<Item> = emptyList()
    private var selectMode = false
    private var query = ""
    private var srcFilter = ""
    private var favOnly = false
    private val selected = HashSet<String>()
    private val boxes = HashMap<String, CheckBox>()
    private val fmt = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.KOREA)
    private val star = Color.parseColor("#F5A623")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = Ui.scaffold(this, "알림 내역")

        info = Ui.text(this, "", 13f, false, Ui.GRAY)
        content.addView(info, Ui.matchWrap(this))

        search = EditText(this)
        search.hint = "🔍 제목·기관 검색"
        search.setSingleLine()
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(e: Editable?) {
                query = e.toString().trim()
                renderAll()
            }
        })
        content.addView(search, Ui.matchWrap(this, 6))

        val fr = LinearLayout(this)
        fr.orientation = LinearLayout.HORIZONTAL
        srcBtn = Ui.smallButton(this, "", Ui.BLUE) { pickSource() }
        favBtn = Ui.smallButton(this, "★ 즐겨찾기만", Ui.GRAY) {
            favOnly = !favOnly
            renderAll()
        }
        val p1 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        p1.marginEnd = Ui.dp(this, 6)
        fr.addView(srcBtn, p1)
        fr.addView(favBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(fr, Ui.matchWrap(this, 8))

        bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        content.addView(bar, Ui.matchWrap(this, 8))

        listBox = LinearLayout(this)
        listBox.orientation = LinearLayout.VERTICAL
        content.addView(listBox, Ui.matchWrap(this, 6))
    }

    override fun onResume() {
        super.onResume()
        load()
        renderAll()
    }

    private fun load() {
        items = History.all(this).sortedWith(
            compareByDescending<Item> { sortDay(it) }.thenByDescending { it.time }
        ).toMutableList()
        selected.retainAll(items.map { it.id }.toSet())
    }

    /** 정렬 기준일: 기관이 올린 작성일, 없으면 알림 받은 날 */
    private fun sortDay(x: Item): Long =
        if (x.postDay > 0L) x.postDay
        else Instant.ofEpochMilli(x.time).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

    private fun applyFilter() {
        shown = items.filter {
            (srcFilter.isEmpty() || it.source == srcFilter) &&
                (!favOnly || it.fav) &&
                (query.isEmpty() || it.title.contains(query, true) || it.source.contains(query, true))
        }
    }

    private fun renderAll() {
        applyFilter()
        srcBtn.text = "기관: " + (if (srcFilter.isEmpty()) "전체" else srcFilter) + " ▾"
        favBtn.background = Ui.solid(this, if (favOnly) star else Ui.GRAY, 10)
        renderBar()
        renderList()
    }

    private fun pickSource() {
        val names = items.map { it.source }.distinct().sorted()
        val arr = (listOf("전체 기관") + names).toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("기관 선택")
            .setItems(arr) { _, which ->
                srcFilter = if (which == 0) "" else arr[which]
                renderAll()
            }
            .show()
    }

    private fun addBtn(label: String, color: Int, action: () -> Unit) {
        val b = Ui.smallButton(this, label, color, action)
        val p = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        p.marginEnd = Ui.dp(this, 6)
        bar.addView(b, p)
    }

    private fun renderBar() {
        info.text = if (shown.size == items.size) {
            "총 ${items.size}개 / 최대 ${History.MAX}개 · 작성일 최신순 · 넘으면 오래된 알림부터 자동 삭제"
        } else {
            "표시 ${shown.size}개 (전체 ${items.size}개) / 최대 ${History.MAX}개 · 작성일 최신순"
        }
        bar.removeAllViews()
        if (!selectMode) {
            addBtn("지금 확인", Ui.BLUE) { runNow() }
            addBtn("선택 삭제", Ui.RED) {
                selectMode = true
                selected.clear()
                renderAll()
            }
        } else {
            val allSelected = shown.isNotEmpty() && shown.all { selected.contains(it.id) }
            addBtn(if (allSelected) "전체 해제" else "전체 선택", Ui.BLUE) {
                if (allSelected) shown.forEach { selected.remove(it.id) } else shown.forEach { selected.add(it.id) }
                renderAll()
            }
            addBtn("삭제 (${selected.size})", Ui.RED) { deleteSelected() }
            addBtn("취소", Ui.GRAY) {
                selectMode = false
                selected.clear()
                renderAll()
            }
        }
    }

    private fun renderList() {
        listBox.removeAllViews()
        boxes.clear()
        if (shown.isEmpty()) {
            val msg = if (items.isEmpty()) "아직 알림 내역이 없습니다." else "조건에 맞는 알림이 없습니다."
            val t = Ui.text(this, msg, 16f, false, Ui.GRAY)
            t.gravity = Gravity.CENTER
            listBox.addView(t, Ui.matchWrap(this, 40))
            return
        }
        for (item in shown) {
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
            val meta = LinearLayout(this)
            meta.orientation = LinearLayout.HORIZONTAL
            meta.gravity = Gravity.CENTER_VERTICAL
            val pill = Ui.text(this, item.source, 11f, true, Color.WHITE)
            pill.background = Ui.solid(this, Ui.BLUE, 8)
            pill.setPadding(Ui.dp(this, 8), Ui.dp(this, 2), Ui.dp(this, 8), Ui.dp(this, 2))
            meta.addView(pill)
            val postText = if (item.postDay > 0L) "작성일 ${Deadline.fmtDay(item.postDay)}" else "작성일 확인 불가"
            val dateTv = Ui.text(this, postText, 12f, false, Ui.INK)
            dateTv.setPadding(Ui.dp(this, 8), 0, 0, 0)
            meta.addView(dateTv)
            col.addView(meta, Ui.matchWrap(this, 4))
            col.addView(Ui.text(this, "알림 ${fmt.format(Date(item.time))}", 11f, false, Ui.GRAY))
            if (item.deadlineDay > 0L) {
                col.addView(
                    Ui.text(
                        this,
                        "⏰ 마감(추정) ${Deadline.format(LocalDate.ofEpochDay(item.deadlineDay))} · ${Deadline.dday(item.deadlineDay)}",
                        12f, true, Ui.RED
                    )
                )
            }
            row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            val starView = Ui.text(this, if (item.fav) "★" else "☆", 26f, false, star)
            starView.setPadding(Ui.dp(this, 12), 0, 0, 0)
            starView.setOnClickListener {
                val idx = items.indexOfFirst { x -> x.id == item.id }
                if (idx >= 0) {
                    val nv = !items[idx].fav
                    History.setFav(this, item.id, nv)
                    items[idx] = items[idx].copy(fav = nv)
                    starView.text = if (nv) "★" else "☆"
                }
            }
            row.addView(starView)

            row.setOnClickListener {
                if (selectMode) toggle(item.id) else showDetail(item.id)
            }
            row.setOnLongClickListener {
                if (!selectMode) {
                    selectMode = true
                    selected.clear()
                    selected.add(item.id)
                    renderAll()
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
        val favCount = items.count { selected.contains(it.id) && it.fav }
        val extra = if (favCount > 0) "\n(즐겨찾기 ${favCount}개 포함)" else ""
        AlertDialog.Builder(this)
            .setMessage("선택한 ${selected.size}개를 삭제할까요?$extra")
            .setPositiveButton("삭제") { _, _ ->
                History.delete(this, HashSet(selected))
                selectMode = false
                selected.clear()
                load()
                renderAll()
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun detailText(item: Item, blankMsg: String): String {
        val sb = StringBuilder()
        val postText = if (item.postDay > 0L) Deadline.fmtDay(item.postDay) else "확인 불가"
        sb.append("기관: ${item.source}\n")
        sb.append("작성일: $postText\n")
        sb.append("알림 시각: ${fmt.format(Date(item.time))}\n")
        sb.append("걸린 키워드: ${item.keyword}\n")
        if (item.deadlineDay > 0L) {
            sb.append(
                "마감(추정): ${Deadline.format(LocalDate.ofEpochDay(item.deadlineDay))} (${Deadline.dday(item.deadlineDay)})\n"
            )
        }
        sb.append("\n제목\n${item.title}\n\n본문 미리보기\n")
        when {
            item.body == "-" -> sb.append("이 게시판은 본문 미리보기를 지원하지 않습니다. [공지 열기]로 확인하세요.")
            item.body.isBlank() -> sb.append(blankMsg)
            else -> {
                sb.append(item.body.take(600))
                if (item.body.length > 600) sb.append(" …")
            }
        }
        sb.append("\n\n주소\n${item.link}")
        return sb.toString()
    }

    private fun showDetail(id: String) {
        History.markRead(this, id)
        val cur = History.get(this, id) ?: return
        val tv = TextView(this)
        tv.text = detailText(cur, "본문을 불러오는 중...")
        tv.textSize = 15f
        tv.setTextColor(Color.BLACK)
        tv.setTextIsSelectable(true)
        tv.setPadding(Ui.dp(this, 22), Ui.dp(this, 16), Ui.dp(this, 22), Ui.dp(this, 8))
        val sv = ScrollView(this)
        sv.addView(tv)

        // 본문이 아직 없으면 지금 가져와 봅니다.
        if (cur.body.isBlank()) {
            Thread {
                val b = try {
                    Checker.fetchBody(cur.link)
                } catch (e: Exception) {
                    ""
                }
                val updated: Item
                if (b.isNotBlank()) {
                    val dl = Deadline.find(cur.title + " " + b, LocalDate.now())?.toEpochDay() ?: 0L
                    History.updateBody(this, cur.id, b, dl)
                    updated = History.get(this, cur.id) ?: cur
                    runOnUiThread { tv.text = detailText(updated, "") }
                } else {
                    runOnUiThread { tv.text = detailText(cur, "본문을 가져오지 못했습니다. [공지 열기]로 확인하세요.") }
                }
            }.start()
        }

        AlertDialog.Builder(this)
            .setTitle("공지 내용")
            .setView(sv)
            .setPositiveButton("공지 열기") { _, _ -> openLink(cur.link) }
            .setNegativeButton("삭제") { _, _ -> History.delete(this, setOf(cur.id)) }
            .setNeutralButton(if (cur.fav) "★ 해제" else "☆ 즐겨찾기") { _, _ ->
                History.setFav(this, cur.id, !cur.fav)
            }
            .setOnDismissListener {
                load()
                renderAll()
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
                load()
                renderAll()
                AlertDialog.Builder(this).setTitle("확인 결과").setMessage(msg)
                    .setPositiveButton("확인", null).show()
            }
        }.start()
    }
}
