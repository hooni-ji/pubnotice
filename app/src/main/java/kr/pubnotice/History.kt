package kr.pubnotice

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Item(
    val id: String,
    val time: Long,
    val source: String,
    val title: String,
    val link: String,
    val keyword: String,
    val read: Boolean,
    val fav: Boolean = false,
    val body: String = "",          // "" = 아직 없음, "-" = 미리보기 미지원 게시판
    val deadlineDay: Long = 0L,     // 마감일(epochDay), 0 = 없음
    val reminded: Boolean = false,
    val postDay: Long = 0L          // 기관이 올린 작성일(epochDay), 0 = 알 수 없음
)

object History {
    const val MAX = 200
    private const val KEY = "history"

    private fun sp(c: Context) = c.getSharedPreferences("pubnotice_history", Context.MODE_PRIVATE)

    @Synchronized
    fun all(c: Context): MutableList<Item> {
        val out = mutableListOf<Item>()
        try {
            val arr = JSONArray(sp(c).getString(KEY, "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Item(
                        o.getString("id"), o.getLong("time"), o.optString("source"),
                        o.optString("title"), o.optString("link"), o.optString("keyword"),
                        o.optBoolean("read", false), o.optBoolean("fav", false),
                        o.optString("body"), o.optLong("deadline", 0L), o.optBoolean("reminded", false),
                        o.optLong("post", 0L)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    private fun save(c: Context, list: List<Item>) {
        val arr = JSONArray()
        for (x in list) {
            arr.put(
                JSONObject().put("id", x.id).put("time", x.time).put("source", x.source)
                    .put("title", x.title).put("link", x.link).put("keyword", x.keyword)
                    .put("read", x.read).put("fav", x.fav).put("body", x.body)
                    .put("deadline", x.deadlineDay).put("reminded", x.reminded).put("post", x.postDay)
            )
        }
        sp(c).edit().putString(KEY, arr.toString()).apply()
    }

    /** 새 알림 기록을 맨 앞에 추가하고, 200개를 넘으면 즐겨찾기가 아닌 가장 오래된 것부터 지웁니다. */
    @Synchronized
    fun add(
        c: Context, source: String, title: String, link: String, keyword: String,
        body: String, deadlineDay: Long, postDay: Long = 0L
    ): String {
        val list = all(c)
        val id = UUID.randomUUID().toString()
        list.add(
            0,
            Item(id, System.currentTimeMillis(), source, title, link, keyword, false, false, body, deadlineDay, false, postDay)
        )
        list.sortByDescending { it.time }
        while (list.size > MAX) {
            val idx = list.indexOfLast { !it.fav }
            if (idx < 0) break
            list.removeAt(idx)
        }
        save(c, list)
        return id
    }

    @Synchronized
    private fun update(c: Context, id: String, f: (Item) -> Item) {
        val list = all(c)
        val i = list.indexOfFirst { it.id == id }
        if (i >= 0) {
            list[i] = f(list[i])
            save(c, list)
        }
    }

    @Synchronized
    fun delete(c: Context, ids: Set<String>) {
        val list = all(c)
        list.removeAll { ids.contains(it.id) }
        save(c, list)
    }

    fun markRead(c: Context, id: String) = update(c, id) { it.copy(read = true) }
    fun setFav(c: Context, id: String, v: Boolean) = update(c, id) { it.copy(fav = v) }
    fun markReminded(c: Context, id: String) = update(c, id) { it.copy(reminded = true) }

    fun updateBody(c: Context, id: String, body: String, deadlineDay: Long) = update(c, id) {
        it.copy(body = body, deadlineDay = if (it.deadlineDay == 0L) deadlineDay else it.deadlineDay)
    }

    fun get(c: Context, id: String): Item? = all(c).find { it.id == id }

    fun unreadCount(c: Context): Int = all(c).count { !it.read }
}
