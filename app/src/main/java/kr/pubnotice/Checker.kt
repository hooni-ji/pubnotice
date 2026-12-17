package kr.pubnotice

import android.content.Context
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.time.LocalDate

data class Notice(val title: String, val link: String, val postDay: Long = 0L)

object Checker {
    private const val UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

    private fun connect(url: String, timeoutMs: Int = 20000) =
        Jsoup.connect(url)
            .userAgent(UA)
            .header("Accept-Language", "ko-KR,ko;q=0.9,en;q=0.6")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .timeout(timeoutMs)
            .followRedirects(true)

    // 게시글 상세 링크로 보이는 주소 패턴
    private val POST = Regex(
        "((mode|act|dk_mode|dk_act)=view|[?&](idx|seq|no|id|wr_id|list_no|nttId|nttSn|articleNo|bdId|boardSeq|bbsSeq|pidx|bno|b_idx|dk_idx)=\\d+" +
            "|/(view|read|detail)(/|\\.|\\?|$)|artclView|/\\d{3,}(\\?|$))",
        RegexOption.IGNORE_CASE
    )

    private val BODY_SELECTORS = listOf(
        "#bo_v_con", ".bo_v_con", ".board_view", ".bbs_view", ".view_content", ".view_con",
        ".view-content", ".boardview", ".tbl_view", ".board-view", ".article-view", ".view_cont",
        ".cont_view", ".txt_view", ".bd_view", ".artclView", ".bbs-view", "#bo_v", "article",
        ".view", "#contents", "#content", ".contents", ".content"
    )

    /** 게시판 목록 페이지에서 공지 제목과 링크를 추출합니다 (사이트 구조 자동 인식). */
    fun fetch(url: String): List<Notice> {
        val doc = connect(url).get()
        val out = LinkedHashMap<String, Notice>()
        val inTable = HashSet<String>()   // 표(table) 안에 있는 링크의 키
        for (a in doc.select("a[href]")) {
            val href = a.attr("href").trim()
            if (href.isEmpty() || href.startsWith("#") || href.startsWith("mailto", true)) continue
            // 팝업·배너 영역의 링크는 공지 목록이 아니므로 제외합니다.
            if (a.closest("[class*=popup],[id*=popup],[class*=Popup],[id*=Popup]") != null) continue
            val title = a.text().replace(Regex("\\s+"), " ").trim()
                .replace(Regex("\\s*(새로운글|새글|NEW|new)$"), "").trim()
            if (title.length < 5) continue
            val inCell = a.parents().any { it.tagName() == "td" }
            val pd = findPostDate(a, title)

            val key: String
            val notice: Notice
            if (href.startsWith("javascript", true)) {
                // 상세 주소를 알 수 없는 게시판: 제목으로 구분하고 목록 페이지를 엽니다.
                if (!inCell) continue
                key = "js:$title"
                notice = Notice(title, url, pd)
            } else {
                val abs = a.absUrl("href")
                if (abs.isEmpty()) continue
                if (!(POST.containsMatchIn(abs) || inCell)) continue
                key = abs
                notice = Notice(title, abs, pd)
            }
            if (out.putIfAbsent(key, notice) == null && a.parents().any { it.tagName() == "table" }) {
                inTable.add(key)
            }
        }
        // 게시판 표가 있으면(3건 이상) 표 안의 공지만 사용해, 표 밖의 배너·바로가기 링크가 섞이지 않게 합니다.
        val tableOnly = out.filterKeys { inTable.contains(it) }
        return if (tableOnly.size >= 3) tableOnly.values.toList() else out.values.toList()
    }

    // ---------- 목록의 작성일 추출 ----------
    private val FULL_DATE = Regex("(\\d{4})\\s*[.\\-/년]\\s*(\\d{1,2})\\s*[.\\-/월]\\s*(\\d{1,2})")
    private val SHORT_DATE = Regex("(?<!\\d)(\\d{2})[.\\-/](\\d{1,2})[.\\-/](\\d{1,2})(?!\\d)")
    private val MD_DATE = Regex("(?<![\\d.\\-/])(\\d{1,2})[.\\-/](\\d{1,2})(?![\\d.\\-/])")

    private fun toDay(y: Int, m: Int, d: Int): Long =
        try {
            LocalDate.of(y, m, d).toEpochDay()
        } catch (e: Exception) {
            0L
        }

    /** 목록의 한 줄(행) 텍스트에서 작성일을 찾습니다. 못 찾으면 0. */
    private fun findPostDate(a: Element, title: String): Long {
        val tr = a.closest("tr")
        var e: Element? = tr ?: a.parent()
        var level = 0
        while (e != null && level < 4) {
            val t = e.text().replace(Regex("\\s+"), " ")
            if (t.length > 400) break
            val d = parseDate(t.replace(title, " "))
            if (d != 0L) return d
            if (tr != null) break
            e = e.parent()
            level++
        }
        return 0L
    }

    private fun parseDate(text: String): Long {
        for (m in FULL_DATE.findAll(text)) {
            val y = m.groupValues[1].toInt()
            if (y in 2000..2100) {
                val r = toDay(y, m.groupValues[2].toInt(), m.groupValues[3].toInt())
                if (r != 0L) return r
            }
        }
        for (m in SHORT_DATE.findAll(text)) {
            val y = m.groupValues[1].toInt()
            if (y in 20..40) {
                val r = toDay(2000 + y, m.groupValues[2].toInt(), m.groupValues[3].toInt())
                if (r != 0L) return r
            }
        }
        val today = LocalDate.now()
        for (m in MD_DATE.findAll(text)) {
            val mo = m.groupValues[1].toInt()
            val d = m.groupValues[2].toInt()
            var r = toDay(today.year, mo, d)
            if (r == 0L) continue
            if (r > today.toEpochDay() + 7) r = toDay(today.year - 1, mo, d)
            if (r != 0L) return r
        }
        return 0L
    }

    /** 사이트가 앱에 어떤 페이지를 돌려주는지 확인하는 진단 정보를 만듭니다. */
    fun diagnose(url: String): String {
        val res = connect(url).ignoreHttpErrors(true).execute()
        val doc = res.parse()
        val sb = StringBuilder()
        sb.append("상태 코드: ${res.statusCode()}\n")
        sb.append("최종 주소: ${res.url()}\n")
        sb.append("페이지 제목: ${doc.title()}\n")
        val anchors = doc.select("a[href]")
        fun inTable(a: Element) = a.parents().any { it.tagName() == "table" }
        val pop = anchors.count { it.closest("[class*=popup],[id*=popup],[class*=Popup],[id*=Popup]") != null }
        sb.append("링크 ${anchors.size}개 · 표 ${doc.select("table").size}개 · 표 안 링크 ${anchors.count { inTable(it) }}개 · 팝업 링크 ${pop}개\n")
        if (anchors.size < 10) {
            sb.append("본문 일부: ${doc.body()?.text()?.take(200) ?: ""}\n")
        }
        fun dump(title: String, list: List<Element>, max: Int) {
            sb.append("\n$title\n")
            var n = 0
            for (a in list) {
                val t = a.text().replace(Regex("\\s+"), " ").trim()
                if (t.length < 3) continue
                sb.append("• ${t.take(30)}\n   → ${a.attr("href").takeLast(70)}\n")
                n++
                if (n >= max) break
            }
            if (n == 0) sb.append("(없음)\n")
        }
        dump("표 안 링크 (앞 10개)", anchors.filter { inTable(it) }, 10)
        dump("표 밖 링크 (앞 8개)", anchors.filter { !inTable(it) }, 8)
        return sb.toString()
    }

    /** 공지 상세 페이지에서 본문 텍스트를 추정해 가져옵니다. (사이트마다 달라 정확하지 않을 수 있음) */
    fun fetchBody(url: String): String {
        val doc = connect(url, 15000).get()
        doc.select("script,style,nav,header,footer,form,select,.gnb,.lnb,#gnb,#lnb,.snb,.location,.breadcrumb,.paging,.pagination,.btn_area,.btnArea").remove()
        for (sel in BODY_SELECTORS) {
            val e = doc.selectFirst(sel) ?: continue
            val t = e.text().replace(Regex("\\s+"), " ").trim()
            if (t.length >= 40) return t.take(2000)
        }
        val body = doc.body() ?: return ""
        return body.text().replace(Regex("\\s+"), " ").trim().take(2000)
    }

    fun matchedKeyword(title: String, keywords: List<String>): String? =
        keywords.firstOrNull { it.isNotBlank() && title.contains(it.trim(), ignoreCase = true) }

    private fun onFail(c: Context, s: Source) {
        val since = Prefs.markFail(c, s.id)
        val hours = (System.currentTimeMillis() - since) / 3600000L
        if (hours >= 12 && !Prefs.failNotified(c, s.id)) {
            Notifier.warn(
                c, "⚠ [${s.name}] 공지를 읽지 못하고 있어요",
                "${hours}시간 넘게 읽지 못했습니다. 사이트 주소가 바뀌었는지 [기관 수정/등록]에서 확인해 주세요.",
                ("fail" + s.id).hashCode()
            )
            Prefs.setFailNotified(c, s.id)
        }
    }

    /** 게시글 상세 주소를 알 수 있을 때만 본문을 가져옵니다. ("-" = 미리보기 미지원, "" = 가져오기 실패) */
    private fun loadBody(s: Source, n: Notice): String {
        if (n.link == s.url) return "-"
        return try {
            fetchBody(n.link)
        } catch (e: Exception) {
            ""
        }
    }

    /** '본 공지' 기록용 키. 상세 주소를 모르는 게시판은 제목으로 구분합니다. */
    private fun seenKey(s: Source, n: Notice): String = if (n.link == s.url) "js:" + n.title else n.link

    private fun notifyNotice(c: Context, s: Source, n: Notice, kw: String) {
        val body = loadBody(s, n)
        val bodyText = if (body == "-") "" else body
        val dl = Deadline.find(n.title + " " + bodyText, LocalDate.now())

        val sub = "키워드 '$kw' · 눌러서 공지 보기"
        val dlText = if (dl != null) "마감(추정) ${Deadline.format(dl)}" else ""
        val big = StringBuilder()
        big.append(n.title).append("\n\n").append(sub)
        if (n.postDay > 0L) big.append("\n작성일 ").append(Deadline.fmtDay(n.postDay))
        if (dlText.isNotEmpty()) big.append("\n").append(dlText)
        if (bodyText.isNotEmpty()) big.append("\n\n").append(bodyText.take(200))

        Notifier.show(
            c, "[${s.name}] ${n.title}",
            if (dlText.isNotEmpty()) "$sub · $dlText" else sub,
            n.link, n.link.hashCode(), big.toString(), s.url
        )
        History.add(c, s.name, n.title, n.link, kw, body.take(2000), dl?.toEpochDay() ?: 0L, n.postDay)
    }

    /** 마감이 가까운 공지를 다시 한 번 알려줍니다. */
    private fun checkDeadlines(c: Context) {
        val days = Prefs.deadlineDays(c)
        if (days <= 0) return
        val today = LocalDate.now().toEpochDay()
        for (item in History.all(c)) {
            if (item.deadlineDay <= 0L || item.reminded) continue
            val left = item.deadlineDay - today
            if (left in 0L..days.toLong()) {
                val label = if (left == 0L) "오늘" else if (left == 1L) "내일" else "${left}일 뒤"
                Notifier.show(
                    c, "⏰ 마감 임박 · [${item.source}] ${item.title}",
                    "마감(추정) $label (${Deadline.format(LocalDate.ofEpochDay(item.deadlineDay))})",
                    item.link, ("dl" + item.id).hashCode()
                )
                History.markReminded(c, item.id)
            }
        }
    }

    /** 지금 올라와 있는 공지 중 현재 키워드에 맞는 것을 알림 내역에 추가합니다. (알림은 보내지 않습니다) */
    fun scanExisting(c: Context): String {
        val globalKw = Prefs.keywords(c)
        val globalEx = Prefs.excludes(c)
        val have = HashSet<String>()
        for (x in History.all(c)) have.add(x.link + "\n" + x.title)
        val sb = StringBuilder()
        var matched = 0
        var added = 0
        var any = false
        for (s in Prefs.sources(c)) {
            if (!s.enabled) continue
            any = true
            try {
                val list = fetch(s.url)
                if (list.isEmpty()) {
                    sb.append("${s.name}: 공지 목록을 읽지 못했습니다.\n")
                    continue
                }
                val kws = if (s.keywords.isNotEmpty()) s.keywords else globalKw
                val exs = globalEx + s.excludes
                var m = 0
                var a = 0
                for (n in list) {
                    val kw = matchedKeyword(n.title, kws) ?: continue
                    if (matchedKeyword(n.title, exs) != null) continue
                    m++
                    val key = n.link + "\n" + n.title
                    if (have.contains(key)) continue
                    have.add(key)
                    val body = loadBody(s, n)
                    val bodyText = if (body == "-") "" else body
                    val dl = Deadline.find(n.title + " " + bodyText, LocalDate.now())
                    History.add(c, s.name, n.title, n.link, kw, body.take(2000), dl?.toEpochDay() ?: 0L, n.postDay)
                    a++
                }
                // 지금 목록의 공지는 '본 공지'로 기록해, 이후에는 새로 올라온 글만 알림을 보냅니다.
                val seen = Prefs.seen(c, s.id)
                for (n in list) seen.add(seenKey(s, n))
                Prefs.saveSeen(c, s.id, seen)
                Prefs.clearFail(c, s.id)
                matched += m
                added += a
                if (m > 0) sb.append("${s.name}: 일치 ${m}건 (내역에 새로 추가 ${a}건)\n")
            } catch (e: Exception) {
                sb.append("${s.name}: 접속 실패 (${e.javaClass.simpleName})\n")
            }
        }
        if (!any) return "확인할 기관이 선택되지 않았습니다."
        val head = if (matched == 0) {
            "현재 올라와 있는 공지 중 키워드에 맞는 공지가 없습니다."
        } else {
            "키워드에 맞는 기존 공지 ${matched}건을 찾았고, 알림 내역에 ${added}건을 새로 추가했습니다. (알림은 보내지 않았어요)"
        }
        return head + "\n\n" + sb.toString().trim()
    }

    /** 켜진 기관을 모두 확인하고 새 키워드 공지가 있으면 알림을 보냅니다. 결과 요약을 돌려줍니다. */
    fun run(c: Context): String {
        if (!Prefs.notifyEnabled(c)) return "알림이 꺼져 있습니다. 메인 화면에서 알림을 켜 주세요."
        val globalKw = Prefs.keywords(c)
        val globalEx = Prefs.excludes(c)
        val sb = StringBuilder()
        var any = false
        for (s in Prefs.sources(c)) {
            if (!s.enabled) continue
            any = true
            try {
                val list = fetch(s.url)
                if (list.isEmpty()) {
                    onFail(c, s)
                    sb.append("${s.name}: 공지 목록을 찾지 못했습니다. 주소를 확인해 주세요.\n")
                    continue
                }
                Prefs.clearFail(c, s.id)
                val kws = if (s.keywords.isNotEmpty()) s.keywords else globalKw
                val exs = globalEx + s.excludes
                val baseline = Prefs.hasBaseline(c, s.id)
                val seen = Prefs.seen(c, s.id)
                var hits = 0
                for (n in list) {
                    if (seen.add(seenKey(s, n)) && baseline) {
                        val kw = matchedKeyword(n.title, kws)
                        if (kw != null && matchedKeyword(n.title, exs) == null) {
                            notifyNotice(c, s, n, kw)
                            hits++
                        }
                    }
                }
                Prefs.saveSeen(c, s.id, seen)
                if (baseline) {
                    sb.append("${s.name}: 공지 ${list.size}건 확인, 알림 ${hits}건\n")
                } else {
                    sb.append("${s.name}: 공지 ${list.size}건 확인 (처음이라 기준만 저장, 이후 새 글부터 알림)\n")
                }
            } catch (e: Exception) {
                onFail(c, s)
                sb.append("${s.name}: 접속 실패 (${e.javaClass.simpleName})\n")
            }
        }
        try {
            checkDeadlines(c)
        } catch (e: Exception) {
        }
        if (!any) sb.append("알림을 받을 기관이 선택되지 않았습니다.\n")
        return sb.toString().trim()
    }
}
