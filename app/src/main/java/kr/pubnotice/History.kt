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
    val read: Boolean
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
                        o.optBoolean("read", false)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    private fun save(c: Context, list: List<Item>) {
        val arr = JSONArray()
        for (it in list) {
            arr.put(
                JSONObject().put("id", it.id).put("time", it.time).put("source", it.source)
                    .put("title", it.title).put("link", it.link).put("keyword", it.keyword)
                    .put("read", it.read)
            )
        }
        sp(c).edit().putString(KEY, arr.toString()).apply()
    }

    /** 새 알림 기록을 맨 앞에 추가하고, 200개를 넘으면 가장 오래된 것부터 지웁니다. */
    @Synchronized
    fun add(c: Context, source: String, title: String, link: String, keyword: String) {
        val list = all(c)
        list.add(0, Item(UUID.randomUUID().toString(), System.currentTimeMillis(), source, title, link, keyword, false))
        list.sortByDescending { it.time }
        while (list.size > MAX) list.removeAt(list.size - 1)
        save(c, list)
    }

    @Synchronized
    fun delete(c: Context, ids: Set<String>) {
        val list = all(c)
        list.removeAll { ids.contains(it.id) }
        save(c, list)
    }

    @Synchronized
    fun markRead(c: Context, id: String) {
        val list = all(c)
        val i = list.indexOfFirst { it.id == id }
        if (i >= 0 && !list[i].read) {
            list[i] = list[i].copy(read = true)
            save(c, list)
        }
    }

    fun unreadCount(c: Context): Int = all(c).count { !it.read }
}
