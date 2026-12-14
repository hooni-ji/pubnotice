package kr.pubnotice

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class Source(
    val id: String,
    var name: String,
    var url: String,
    var enabled: Boolean,
    var keywords: List<String> = emptyList(),   // 비어 있으면 공통 키워드 사용
    var excludes: List<String> = emptyList()    // 공통 제외 키워드에 추가로 적용
)

object Prefs {
    private val DEFAULTS = listOf(
        Source("jnlib", "전남도립도서관", "https://jnlib.jeonnam-gwangju.go.kr/bbs/board.php?bo_table=INFO01", true),
        Source("mokpolib", "목포시립도서관", "https://www.mokpolib.or.kr/cms/bbs/cms.php?dk_cms=open_09", true),
        Source("muanlib", "무안공공도서관", "https://malib.jge.go.kr/board.es?mid=b50701000000&bid=0215", true),
        Source("mokpocity", "목포시청", "https://www.mokpo.go.kr/www/mokpo_news/notice", true),
        Source("muancity", "무안군청", "https://www.muan.go.kr/www/openmuan/new/notice", true),
        Source("muanculture", "무안문화원", "http://muanculture.or.kr/bbs/board.php?bo_table=notice", true),
        Source("muancp", "행복전남문화지소 무안", "https://www.muancp.or.kr/kr/community/notice.html", true),
        Source("muanmuseum", "무안군 오승우미술관", "https://www.muan.go.kr/museum/participation/notice", true),
        Source("muanculturehall", "무안군 승달문화예술회관", "https://www.muan.go.kr/culture/schedule", true),
        Source("jncf", "전라남도 문화재단", "https://www.jncf.or.kr/jact/open/notice.do", true),
        Source("arte", "한국문화예술교육진흥원", "https://arte.or.kr/information/notice/Notice_BoardList.do", true),
        Source("mpcfshow", "목포문화재단 공연", "https://mpcf.or.kr/bbs/board.php?bo_table=Exhibition_News&sca=%EA%B3%B5%EC%97%B0%EC%A0%84%EC%8B%9C", true),
        Source("mpcfnotice", "목포문화재단 공지", "https://mpcf.or.kr/bbs/board.php?bo_table=notice", true),
        Source("mokpoyouth", "목포청년센터 누리", "https://www.mokpo.go.kr/youthcenter/community/notice", true),
        Source("muanlib2", "무안군립도서관", "https://lib.muan.go.kr/Notice", true),
        Source("muanyouth", "무안군청년센터", "https://www.muan.go.kr/youthcenter_muan/business/application", true),
        Source("muanplatform", "무안군청년플랫폼", "https://www.muan.go.kr/youthcenter_platform/business/program", true),
        Source("mnugifted1", "목포대학교 영재 일반공지", "https://gifted.mokpo.ac.kr/gifted/4765/subview.do?enc=Zm5jdDF8QEB8JTJGYmJzJTJGZ2lmdGVkJTJGNzMwJTJGYXJ0Y2xMaXN0LmRvJTNG", true),
        Source("mnugifted2", "목포대학교 영재 모집요강", "https://gifted.mokpo.ac.kr/gifted/4759/subview.do", true),
        Source("cdu", "초당대학교", "https://lcc.cdu.ac.kr/mod/board/list.do?MID=LCC_B05040200", true),
        Source("mokpoed", "목포 영재교육원", "https://mped.jge.go.kr/mped/na/ntt/selectNttList.do?mi=10186&bbsId=10186", true),
        Source("muaned", "무안 영재교육원", "https://maed.jge.go.kr/maed/na/ntt/selectNttList.do?mi=15727&bbsId=15727", true)
    )
    private val DEFAULT_KEYWORDS = listOf("체험", "프로그램", "행사")

    private fun sp(c: Context) = c.getSharedPreferences("pubnotice", Context.MODE_PRIVATE)

    // ---------- 기관 ----------
    private fun strList(arr: JSONArray?): List<String> {
        val out = mutableListOf<String>()
        if (arr != null) for (i in 0 until arr.length()) out.add(arr.getString(i))
        return out
    }

    private fun jsonList(l: List<String>): JSONArray {
        val a = JSONArray()
        l.forEach { a.put(it) }
        return a
    }

    fun sources(c: Context): MutableList<Source> {
        val raw = sp(c).getString("sources_v3", null)
        val out = mutableListOf<Source>()
        if (raw != null) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    out.add(
                        Source(
                            o.getString("id"), o.getString("name"), o.getString("url"),
                            o.optBoolean("enabled", true),
                            strList(o.optJSONArray("kw")), strList(o.optJSONArray("ex"))
                        )
                    )
                }
            } catch (_: Exception) {
            }
        } else {
            out.addAll(DEFAULTS.map { it.copy() })
        }
        // 새로 추가된 기본 기관을 한 번만 합쳐 줍니다.
        if (raw == null || !sp(c).getBoolean("defaults_v4", false)) {
            if (raw != null) {
                for (d in DEFAULTS) if (out.none { it.id == d.id }) out.add(d.copy())
            }
            saveSources(c, out)
            sp(c).edit().putBoolean("defaults_v4", true).apply()
        }
        return out
    }

    private fun saveSources(c: Context, list: List<Source>) {
        val arr = JSONArray()
        for (s in list) {
            arr.put(
                JSONObject().put("id", s.id).put("name", s.name).put("url", s.url)
                    .put("enabled", s.enabled).put("kw", jsonList(s.keywords)).put("ex", jsonList(s.excludes))
            )
        }
        sp(c).edit().putString("sources_v3", arr.toString()).apply()
    }

    private fun clearState(c: Context, id: String) {
        sp(c).edit().remove("seen2_$id").remove("failSince_$id").remove("failNotified_$id").apply()
    }

    fun addSource(c: Context, name: String, url: String) {
        val list = sources(c)
        list.add(Source("c" + System.currentTimeMillis(), name, url, true))
        saveSources(c, list)
    }

    fun updateSource(c: Context, id: String, name: String, url: String) {
        val list = sources(c)
        val s = list.find { it.id == id } ?: return
        val urlChanged = s.url != url
        s.name = name
        s.url = url
        saveSources(c, list)
        if (urlChanged) clearState(c, id)
    }

    fun setSourceKeywords(c: Context, id: String, kw: List<String>, ex: List<String>) {
        val list = sources(c)
        val s = list.find { it.id == id } ?: return
        s.keywords = kw
        s.excludes = ex
        saveSources(c, list)
    }

    fun setEnabled(c: Context, id: String, enabled: Boolean) {
        val list = sources(c)
        list.find { it.id == id }?.enabled = enabled
        saveSources(c, list)
    }

    fun deleteSource(c: Context, id: String) {
        val list = sources(c)
        list.removeAll { it.id == id }
        saveSources(c, list)
        clearState(c, id)
    }

    /** 삭제했던 기본 기관을 다시 추가합니다. 추가된 개수를 돌려줍니다. */
    fun restoreDefaults(c: Context): Int {
        val list = sources(c)
        var n = 0
        for (d in DEFAULTS) {
            if (list.none { it.id == d.id }) {
                list.add(d.copy())
                n++
            }
        }
        saveSources(c, list)
        return n
    }

    // ---------- 공통 키워드 ----------
    private fun readList(c: Context, key: String, def: List<String>): MutableList<String> {
        val raw = sp(c).getString(key, null) ?: return def.toMutableList()
        val out = mutableListOf<String>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) out.add(arr.getString(i))
        } catch (_: Exception) {
        }
        return out
    }

    private fun writeList(c: Context, key: String, list: List<String>) {
        sp(c).edit().putString(key, jsonList(list).toString()).apply()
    }

    fun keywords(c: Context): MutableList<String> = readList(c, "keywords", DEFAULT_KEYWORDS)
    fun saveKeywords(c: Context, l: List<String>) = writeList(c, "keywords", l)
    fun excludes(c: Context): MutableList<String> = readList(c, "excludes", emptyList())
    fun saveExcludes(c: Context, l: List<String>) = writeList(c, "excludes", l)

    // ---------- 알림 on/off, 소리 ----------
    fun notifyEnabled(c: Context): Boolean = sp(c).getBoolean("notifyEnabled", true)
    fun setNotifyEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean("notifyEnabled", v).apply()

    /** "" = 기본 알림음, "silent" = 무음, 그 외 = 선택한 소리의 Uri 문자열 */
    fun sound(c: Context): String = sp(c).getString("sound", "") ?: ""
    fun setSound(c: Context, v: String) = sp(c).edit().putString("sound", v).apply()

    // ---------- 확인 주기 / 시간대 / 마감일 알림 ----------
    fun intervalMin(c: Context): Int = sp(c).getInt("interval", 30)
    fun setIntervalMin(c: Context, v: Int) = sp(c).edit().putInt("interval", v).apply()
    fun startHour(c: Context): Int = sp(c).getInt("startHour", 0)
    fun endHour(c: Context): Int = sp(c).getInt("endHour", 0)
    fun setWindow(c: Context, s: Int, e: Int) =
        sp(c).edit().putInt("startHour", s).putInt("endHour", e).apply()

    /** 마감 며칠 전부터 알릴지. 0이면 사용 안 함. */
    fun deadlineDays(c: Context): Int = sp(c).getInt("deadlineDays", 1)
    fun setDeadlineDays(c: Context, v: Int) = sp(c).edit().putInt("deadlineDays", v).apply()

    fun inWindow(c: Context): Boolean {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val s = startHour(c)
        val e = endHour(c)
        return when {
            s == e -> true
            s < e -> h >= s && h < e
            else -> h >= s || h < e
        }
    }

    // ---------- 이미 확인한 공지 기록 ----------
    fun hasBaseline(c: Context, id: String) = sp(c).contains("seen2_$id")

    fun seen(c: Context, id: String): MutableSet<String> =
        HashSet(sp(c).getStringSet("seen2_$id", emptySet()) ?: emptySet())

    fun saveSeen(c: Context, id: String, set: Set<String>) {
        val trimmed: Set<String> = if (set.size > 2000) set.toList().takeLast(2000).toSet() else set
        sp(c).edit().putStringSet("seen2_$id", HashSet(trimmed)).apply()
    }

    fun resetBaselines(c: Context) {
        val e = sp(c).edit()
        for (k in sp(c).all.keys) {
            if (k.startsWith("seen2_")) e.remove(k)
        }
        e.apply()
    }

    // ---------- 읽기 실패 추적 ----------
    fun failSince(c: Context, id: String): Long = sp(c).getLong("failSince_$id", 0L)

    fun markFail(c: Context, id: String): Long {
        var t = failSince(c, id)
        if (t == 0L) {
            t = System.currentTimeMillis()
            sp(c).edit().putLong("failSince_$id", t).apply()
        }
        return t
    }

    fun clearFail(c: Context, id: String) {
        sp(c).edit().remove("failSince_$id").remove("failNotified_$id").apply()
    }

    fun failNotified(c: Context, id: String): Boolean = sp(c).getBoolean("failNotified_$id", false)
    fun setFailNotified(c: Context, id: String) = sp(c).edit().putBoolean("failNotified_$id", true).apply()
}
