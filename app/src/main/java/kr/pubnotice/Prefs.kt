package kr.pubnotice

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class Source(val id: String, var name: String, var url: String, var enabled: Boolean)

object Prefs {
    private val DEFAULTS = listOf(
        Source("jnlib", "전남도립도서관", "https://jnlib.jeonnam-gwangju.go.kr/bbs/board.php?bo_table=INFO01", true),
        Source("mokpolib", "목포시립도서관", "https://www.mokpolib.or.kr/cms/bbs/cms.php?dk_cms=open_09", true),
        Source("muanlib", "무안공공도서관", "https://malib.jge.go.kr/board.es?mid=b50701000000&bid=0215", true),
        Source("mokpocity", "목포시청", "https://www.mokpo.go.kr/www/mokpo_news/notice", true),
        Source("muancity", "무안군청", "https://www.muan.go.kr/www/openmuan/new/notice", true)
    )
    private val DEFAULT_KEYWORDS = listOf("체험", "프로그램", "행사")

    private fun sp(c: Context) = c.getSharedPreferences("pubnotice", Context.MODE_PRIVATE)

    // ---------- 기관 ----------
    fun sources(c: Context): MutableList<Source> {
        val raw = sp(c).getString("sources_v3", null)
        if (raw == null) {
            val l = DEFAULTS.map { it.copy() }.toMutableList()
            saveSources(c, l)
            return l
        }
        val out = mutableListOf<Source>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(Source(o.getString("id"), o.getString("name"), o.getString("url"), o.optBoolean("enabled", true)))
            }
        } catch (_: Exception) {
        }
        return out
    }

    private fun saveSources(c: Context, list: List<Source>) {
        val arr = JSONArray()
        for (s in list) {
            arr.put(JSONObject().put("id", s.id).put("name", s.name).put("url", s.url).put("enabled", s.enabled))
        }
        sp(c).edit().putString("sources_v3", arr.toString()).apply()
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
        if (urlChanged) sp(c).edit().remove("seen2_$id").apply()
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
        sp(c).edit().remove("seen2_$id").apply()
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

    // ---------- 키워드 ----------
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
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        sp(c).edit().putString(key, arr.toString()).apply()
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

    // ---------- 확인 주기 / 시간대 ----------
    fun intervalMin(c: Context): Int = sp(c).getInt("interval", 30)
    fun setIntervalMin(c: Context, v: Int) = sp(c).edit().putInt("interval", v).apply()
    fun startHour(c: Context): Int = sp(c).getInt("startHour", 0)
    fun endHour(c: Context): Int = sp(c).getInt("endHour", 0)
    fun setWindow(c: Context, s: Int, e: Int) =
        sp(c).edit().putInt("startHour", s).putInt("endHour", e).apply()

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

    /** 알림을 다시 켤 때, 꺼져 있던 동안의 공지가 한꺼번에 알림으로 쏟아지지 않도록 기준을 새로 잡습니다. */
    fun resetBaselines(c: Context) {
        val e = sp(c).edit()
        for (k in sp(c).all.keys) {
            if (k.startsWith("seen2_")) e.remove(k)
        }
        e.apply()
    }
}
