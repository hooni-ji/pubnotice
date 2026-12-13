package kr.pubnotice

import android.content.Context
import org.jsoup.Jsoup

data class Notice(val title: String, val link: String)

object Checker {
    private const val UA =
        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36"

    // 게시글 상세 링크로 보이는 주소 패턴
    private val POST = Regex(
        "((mode|act|dk_mode|dk_act)=view|[?&](idx|seq|no|id|wr_id|list_no|nttId|nttSn|articleNo|bdId|boardSeq|bbsSeq|pidx|bno|b_idx|dk_idx)=\\d+" +
            "|/(view|read|detail)(/|\\.|\\?|$)|/\\d{3,}(\\?|$))",
        RegexOption.IGNORE_CASE
    )

    /** 게시판 목록 페이지에서 공지 제목과 링크를 추출합니다 (사이트 구조 자동 인식). */
    fun fetch(url: String): List<Notice> {
        val doc = Jsoup.connect(url).userAgent(UA).timeout(20000).followRedirects(true).get()
        val out = LinkedHashMap<String, Notice>()
        for (a in doc.select("a[href]")) {
            val href = a.attr("href").trim()
            if (href.isEmpty() || href.startsWith("#") || href.startsWith("mailto", true)) continue
            val title = a.text().replace(Regex("\\s+"), " ").trim()
            if (title.length < 5) continue
            val inCell = a.parents().any { it.tagName() == "td" }

            if (href.startsWith("javascript", true)) {
                // 상세 주소를 알 수 없는 게시판: 제목으로 구분하고 목록 페이지를 엽니다.
                if (inCell) out.putIfAbsent("js:$title", Notice(title, url))
                continue
            }
            val abs = a.absUrl("href")
            if (abs.isEmpty()) continue
            if (POST.containsMatchIn(abs) || inCell) {
                out.putIfAbsent(abs, Notice(title, abs))
            }
        }
        return out.values.toList()
    }

    fun matchedKeyword(title: String, keywords: List<String>): String? =
        keywords.firstOrNull { it.isNotBlank() && title.contains(it.trim(), ignoreCase = true) }

    /** 켜진 기관을 모두 확인하고 새 키워드 공지가 있으면 알림을 보냅니다. 결과 요약을 돌려줍니다. */
    fun run(c: Context): String {
        if (!Prefs.notifyEnabled(c)) return "알림이 꺼져 있습니다. 메인 화면에서 알림을 켜 주세요."
        val keywords = Prefs.keywords(c)
        val excludes = Prefs.excludes(c)
        val sb = StringBuilder()
        var any = false
        for (s in Prefs.sources(c)) {
            if (!s.enabled) continue
            any = true
            try {
                val list = fetch(s.url)
                if (list.isEmpty()) {
                    sb.append("${s.name}: 공지 목록을 찾지 못했습니다. 주소를 확인해 주세요.\n")
                    continue
                }
                val baseline = Prefs.hasBaseline(c, s.id)
                val seen = Prefs.seen(c, s.id)
                var hits = 0
                for (n in list) {
                    if (seen.add(n.link) && baseline) {
                        val kw = matchedKeyword(n.title, keywords)
                        if (kw != null && matchedKeyword(n.title, excludes) == null) {
                            val sub = "키워드 '$kw' · 눌러서 공지 보기"
                            Notifier.show(
                                c, "[${s.name}] ${n.title}", sub, n.link, n.link.hashCode(),
                                "${n.title}\n\n$sub", s.url
                            )
                            History.add(c, s.name, n.title, n.link, kw)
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
                sb.append("${s.name}: 접속 실패 (${e.javaClass.simpleName})\n")
            }
        }
        if (!any) sb.append("알림을 받을 기관이 선택되지 않았습니다.\n")
        return sb.toString().trim()
    }
}
