package kr.pubnotice

import java.time.LocalDate

/** 공지 제목/본문에서 신청·접수 마감일을 추정합니다. (정확하지 않을 수 있어 '추정'으로 표시) */
object Deadline {
    private val DATE = Regex("(?:(\\d{4})\\s*[.\\-/년]\\s*)?(\\d{1,2})\\s*[.\\-/월]\\s*(\\d{1,2})\\s*일?")
    private val KEYS = listOf("마감", "까지", "접수", "신청", "모집", "기한", "기간")

    fun find(text: String, today: LocalDate): LocalDate? {
        val t = text.replace(Regex("\\s+"), " ")
        val cands = mutableListOf<Long>()
        for (key in KEYS) {
            var from = 0
            while (true) {
                val i = t.indexOf(key, from)
                if (i < 0) break
                from = i + key.length
                val window = if (key == "까지") {
                    t.substring(maxOf(0, i - 30), minOf(t.length, i + 1))
                } else {
                    t.substring(maxOf(0, i - 10), minOf(t.length, i + 60))
                }
                val d = lastDate(window, today)
                if (d != null) cands.add(d.toEpochDay())
            }
        }
        val best = cands.filter { it >= today.toEpochDay() }.minOrNull() ?: return null
        return LocalDate.ofEpochDay(best)
    }

    private fun lastDate(w: String, today: LocalDate): LocalDate? {
        var res: LocalDate? = null
        for (m in DATE.findAll(w)) {
            val y = m.groupValues[1]
            val mo = m.groupValues[2].toInt()
            val d = m.groupValues[3].toInt()
            if (mo !in 1..12 || d !in 1..31) continue
            val date = resolve(y, mo, d, today) ?: continue
            res = date
        }
        return res
    }

    private fun resolve(y: String, mo: Int, d: Int, today: LocalDate): LocalDate? {
        return try {
            if (y.isNotEmpty()) {
                LocalDate.of(y.toInt(), mo, d)
            } else {
                var x = LocalDate.of(today.year, mo, d)
                if (x.isBefore(today.minusMonths(6))) x = x.plusYears(1)
                x
            }
        } catch (e: Exception) {
            null
        }
    }

    fun fmtDay(day: Long): String {
        val d = LocalDate.ofEpochDay(day)
        return "%04d.%02d.%02d".format(d.year, d.monthValue, d.dayOfMonth)
    }

    fun format(d: LocalDate): String = "${d.monthValue}월 ${d.dayOfMonth}일"

    fun dday(day: Long): String {
        val left = day - LocalDate.now().toEpochDay()
        return when {
            left < 0 -> "마감 지남"
            left == 0L -> "오늘 마감"
            else -> "D-$left"
        }
    }
}
