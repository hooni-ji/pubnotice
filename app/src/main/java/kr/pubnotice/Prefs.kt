package kr.pubnotice

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class Source(val id: String, val name: String, var url: String, var enabled: Boolean)

object Prefs {
    private class Def(val id: String, val name: String, val url: String)

    // 기본 주소. 사이트가 개편되었거나 맞지 않으면 앱 화면에서 직접 수정할 수 있습니다.
    private val DEFAULTS = listOf(
        Def("jnlib", "전남도립도서관", "https://jnlib.jeonnam-gwangju.go.kr/bbs/board.php?bo_table=INFO01"),
        Def("mokpolib", "목포시립도서관", "https://www.mokpolib.or.kr/cms/bbs/cms.php?dk_cms=open_09"),
        Def("muanlib", "무안공공도서관", "https://malib.jge.go.kr/board.es?mid=b50701000000&bid=0215"),
        Def("mokpocity", "목포시청", "https://www.mokpo.go.kr/www/mokpo_news/notice"),
        Def("muancity", "무안군청", "https://www.muan.go.kr/www/openmuan/new/notice")
    )

    private val DEFAULT_KEYWORDS = listOf("체험", "프로그램", "행사")

    private fun sp(c: Context) = c.getSharedPreferences("pubnotice", Context.MODE_PRIVATE)

    fun sources(c: Context): List<Source> {
        val saved = HashMap<String, JSONObject>()
        try {
            val arr = JSONArray(sp(c).getString("sources_v2", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                saved[o.getString("id")] = o
            }
        } catch (_: Exception) {
        }
        return DEFAULTS.map { d ->
            val o = saved[d.id]
            val url = o?.optString("url", "").orEmpty().ifBlank { d.url }
            Source(d.id, d.name, url, o?.optBoolean("enabled", true) ?: true)
        }
    }

    private fun saveSources(c: Context, list: List<Source>) {
        val arr = JSONArray()
        for (s in list) {
            arr.put(JSONObject().put("id", s.id).put("url", s.url).put("enabled", s.enabled))
        }
        sp(c).edit().putString("sources_v2", arr.toString()).apply()
    }

    fun setEnabled(c: Context, id: String, enabled: Boolean) {
        val list = sources(c)
        list.find { it.id == id }?.enabled = enabled
        saveSources(c, list)
    }

    fun setUrl(c: Context, id: String, url: String) {
        val list = sources(c)
        val s = list.find { it.id == id } ?: return
        if (s.url == url) return
        s.url = url
        saveSources(c, list)
        // 주소가 바뀌면 다시 기준(이미 올라와 있던 공지)을 저장합니다.
        sp(c).edit().remove("seen2_$id").apply()
    }

    fun keywords(c: Context): MutableList<String> {
        val raw = sp(c).getString("keywords", null) ?: return DEFAULT_KEYWORDS.toMutableList()
        val out = mutableListOf<String>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) out.add(arr.getString(i))
        } catch (_: Exception) {
        }
        return out
    }

    fun saveKeywords(c: Context, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        sp(c).edit().putString("keywords", arr.toString()).apply()
    }

    fun intervalMin(c: Context): Int = sp(c).getInt("interval", 30)
    fun setIntervalMin(c: Context, v: Int) = sp(c).edit().putInt("interval", v).apply()
    fun startHour(c: Context): Int = sp(c).getInt("startHour", 0)
    fun endHour(c: Context): Int = sp(c).getInt("endHour", 0)
    fun setWindow(c: Context, s: Int, e: Int) =
        sp(c).edit().putInt("startHour", s).putInt("endHour", e).apply()

    /** 지금이 확인 시간대 안인지. 시작=종료이면 하루 종일. 자정을 넘기는 시간대도 지원. */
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

    fun hasBaseline(c: Context, id: String) = sp(c).contains("seen2_$id")

    fun seen(c: Context, id: String): MutableSet<String> =
        HashSet(sp(c).getStringSet("seen2_$id", emptySet()) ?: emptySet())

    fun saveSeen(c: Context, id: String, set: Set<String>) {
        val trimmed: Set<String> = if (set.size > 2000) set.toList().takeLast(2000).toSet() else set
        sp(c).edit().putStringSet("seen2_$id", HashSet(trimmed)).apply()
    }
}
