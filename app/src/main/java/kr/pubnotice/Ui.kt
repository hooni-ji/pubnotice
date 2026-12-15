package kr.pubnotice

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** 앱 전체 색상/모양을 한 곳에서 관리합니다. 색을 바꾸고 싶으면 아래 값만 고치면 됩니다. */
object Ui {
    val NAVY: Int = Color.parseColor("#1E2A4A")     // 진한 남색 (헤더)
    val NAVY2: Int = Color.parseColor("#3A4C85")    // 헤더 그라데이션 끝색
    val GOLD: Int = Color.parseColor("#D4AF55")     // 포인트 금색
    val BG: Int = Color.parseColor("#F6F3EA")       // 아이보리 배경
    val INK: Int = Color.parseColor("#1F2430")      // 기본 글자색
    val LINE: Int = Color.parseColor("#E8E2D2")     // 카드 테두리
    val BAR: Int = NAVY
    val BLUE: Int = Color.parseColor("#3F5EA8")
    val RED: Int = Color.parseColor("#D1495B")
    val GREEN: Int = Color.parseColor("#2F9E6D")
    val GRAY: Int = Color.parseColor("#7C8294")

    fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density).toInt()

    fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha shl 24)

    fun gradient(c: Context, top: Int, bottom: Int, stroke: Int, radiusDp: Int = 20): GradientDrawable {
        val g = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom))
        g.cornerRadius = dp(c, radiusDp).toFloat()
        g.setStroke(dp(c, 2), stroke)
        return g
    }

    fun solid(c: Context, color: Int, radiusDp: Int = 12): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(c, radiusDp).toFloat()
        return g
    }

    fun rounded(c: Context, fill: Int, stroke: Int, strokeDp: Int = 1, radiusDp: Int = 16): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(fill)
        g.cornerRadius = dp(c, radiusDp).toFloat()
        g.setStroke(dp(c, strokeDp), stroke)
        return g
    }

    fun circle(color: Int): GradientDrawable {
        val g = GradientDrawable()
        g.shape = GradientDrawable.OVAL
        g.setColor(color)
        return g
    }

    fun ripple(bg: Drawable): RippleDrawable =
        RippleDrawable(ColorStateList.valueOf(Color.parseColor("#22000000")), bg, null)

    fun matchWrap(c: Context, topDp: Int = 0): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        p.topMargin = dp(c, topDp)
        return p
    }

    fun matchFixed(c: Context, heightDp: Int, topDp: Int = 0): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, heightDp))
        p.topMargin = dp(c, topDp)
        return p
    }

    fun text(c: Context, s: String, sizeSp: Float, bold: Boolean = false, color: Int = INK): TextView {
        val t = TextView(c)
        t.text = s
        t.textSize = sizeSp
        t.setTextColor(color)
        if (bold) t.setTypeface(t.typeface, Typeface.BOLD)
        return t
    }

    fun bigButton(
        c: Context, label: String, top: Int, bottom: Int, stroke: Int, onClick: () -> Unit
    ): Button {
        val b = Button(c)
        b.text = label
        b.isAllCaps = false
        b.textSize = 20f
        b.setTypeface(b.typeface, Typeface.BOLD)
        b.setTextColor(INK)
        b.background = gradient(c, top, bottom, stroke)
        b.elevation = dp(c, 5).toFloat()
        b.setOnClickListener { onClick() }
        return b
    }

    fun smallButton(c: Context, label: String, color: Int, onClick: () -> Unit): Button {
        val b = Button(c)
        b.text = label
        b.isAllCaps = false
        b.textSize = 14f
        b.setTextColor(Color.WHITE)
        b.background = ripple(solid(c, color, 12))
        b.minHeight = 0
        b.minimumHeight = 0
        b.minWidth = 0
        b.minimumWidth = 0
        b.stateListAnimator = null
        b.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10))
        b.setOnClickListener { onClick() }
        return b
    }

    fun card(c: Context): LinearLayout {
        val l = LinearLayout(c)
        l.orientation = LinearLayout.VERTICAL
        l.background = rounded(c, Color.WHITE, LINE, 1, 16)
        l.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14))
        l.elevation = dp(c, 3).toFloat()
        return l
    }

    // ---------- 메인 화면 메뉴 카드 ----------
    class MenuCard(
        val root: LinearLayout,
        val icon: TextView,
        val title: TextView,
        val sub: TextView,
        val trailing: TextView
    )

    fun menuCard(
        c: Context, emoji: String, title: String, sub: String, accent: Int, onClick: () -> Unit
    ): MenuCard {
        val root = LinearLayout(c)
        root.orientation = LinearLayout.HORIZONTAL
        root.gravity = Gravity.CENTER_VERTICAL
        root.setPadding(dp(c, 16), dp(c, 14), dp(c, 14), dp(c, 14))
        root.background = ripple(rounded(c, Color.WHITE, LINE, 1, 18))
        root.elevation = dp(c, 3).toFloat()
        root.isClickable = true
        root.setOnClickListener { onClick() }

        val icon = TextView(c)
        icon.text = emoji
        icon.textSize = 22f
        icon.gravity = Gravity.CENTER
        icon.background = circle(withAlpha(accent, 0x2E))
        root.addView(icon, LinearLayout.LayoutParams(dp(c, 50), dp(c, 50)))

        val col = LinearLayout(c)
        col.orientation = LinearLayout.VERTICAL
        val t = text(c, title, 18f, true, INK)
        val s = text(c, sub, 12f, false, GRAY)
        s.setPadding(0, dp(c, 2), 0, 0)
        col.addView(t)
        col.addView(s)
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        lp.marginStart = dp(c, 14)
        lp.marginEnd = dp(c, 8)
        root.addView(col, lp)

        val tr = text(c, "›", 28f, false, GRAY)
        root.addView(tr)
        return MenuCard(root, icon, t, s, tr)
    }

    fun chevron(m: MenuCard) {
        m.trailing.text = "›"
        m.trailing.textSize = 28f
        m.trailing.setTextColor(GRAY)
        m.trailing.background = null
        m.trailing.setPadding(0, 0, 0, 0)
    }

    fun badge(c: Context, m: MenuCard, label: String, color: Int) {
        m.trailing.text = label
        m.trailing.textSize = 13f
        m.trailing.setTextColor(Color.WHITE)
        m.trailing.setTypeface(m.trailing.typeface, Typeface.BOLD)
        m.trailing.background = solid(c, color, 14)
        m.trailing.setPadding(dp(c, 11), dp(c, 5), dp(c, 11), dp(c, 5))
    }

    /** 상단 바(← 제목)가 있는 하위 화면 틀을 만들고, 내용을 넣을 영역을 돌려줍니다. */
    fun scaffold(a: Activity, title: String): LinearLayout {
        a.window.statusBarColor = NAVY

        val root = LinearLayout(a)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(BG)

        val bar = LinearLayout(a)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(NAVY, NAVY2))
        bar.elevation = dp(a, 6).toFloat()
        bar.setPadding(dp(a, 18), dp(a, 15), dp(a, 18), dp(a, 15))

        val back = text(a, "←", 26f, true, Color.WHITE)
        back.setPadding(0, 0, dp(a, 18), 0)
        back.setOnClickListener { a.finish() }
        bar.addView(back)
        bar.addView(text(a, title, 20f, true, Color.WHITE))
        root.addView(bar)

        val sv = ScrollView(a)
        val content = LinearLayout(a)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(a, 16), dp(a, 14), dp(a, 16), dp(a, 36))
        sv.addView(content)
        root.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        a.setContentView(root)
        return content
    }
}
