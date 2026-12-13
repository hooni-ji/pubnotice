package kr.pubnotice

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

object Ui {
    val BG: Int = Color.parseColor("#FFF8DC")
    val BAR: Int = Color.parseColor("#3F51B5")
    val BLUE: Int = Color.parseColor("#3F6FD8")
    val RED: Int = Color.parseColor("#D9534F")
    val GREEN: Int = Color.parseColor("#2E9E4F")
    val GRAY: Int = Color.parseColor("#7A7A7A")

    fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density).toInt()

    fun gradient(c: Context, top: Int, bottom: Int, stroke: Int, radiusDp: Int = 20): GradientDrawable {
        val g = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom))
        g.cornerRadius = dp(c, radiusDp).toFloat()
        g.setStroke(dp(c, 2), stroke)
        return g
    }

    fun solid(c: Context, color: Int, radiusDp: Int = 10): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(c, radiusDp).toFloat()
        return g
    }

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

    fun text(c: Context, s: String, sizeSp: Float, bold: Boolean = false, color: Int = Color.BLACK): TextView {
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
        b.setTextColor(Color.BLACK)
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
        b.background = solid(c, color, 10)
        b.minHeight = 0
        b.minimumHeight = 0
        b.minWidth = 0
        b.minimumWidth = 0
        b.setPadding(dp(c, 12), dp(c, 9), dp(c, 12), dp(c, 9))
        b.setOnClickListener { onClick() }
        return b
    }

    fun card(c: Context): LinearLayout {
        val l = LinearLayout(c)
        l.orientation = LinearLayout.VERTICAL
        val g = solid(c, Color.WHITE, 14)
        g.setStroke(dp(c, 1), Color.parseColor("#E3DDB8"))
        l.background = g
        l.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12))
        l.elevation = dp(c, 2).toFloat()
        return l
    }

    /** 상단 바(← 제목)가 있는 하위 화면 틀을 만들고, 내용을 넣을 영역을 돌려줍니다. */
    fun scaffold(a: Activity, title: String): LinearLayout {
        val root = LinearLayout(a)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(BG)

        val bar = LinearLayout(a)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setBackgroundColor(BAR)
        bar.setPadding(dp(a, 16), dp(a, 14), dp(a, 16), dp(a, 14))

        val back = text(a, "←", 26f, true, Color.WHITE)
        back.setPadding(0, 0, dp(a, 18), 0)
        back.setOnClickListener { a.finish() }
        bar.addView(back)
        bar.addView(text(a, title, 20f, true, Color.WHITE))
        root.addView(bar)

        val sv = ScrollView(a)
        val content = LinearLayout(a)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 32))
        sv.addView(content)
        root.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        a.setContentView(root)
        return content
    }
}
