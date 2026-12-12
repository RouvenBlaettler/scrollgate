package dev.scrollgate

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** Farben und kleine Helfer, damit die UI ohne XML-Layouts auskommt. */
object C {
    const val BG = 0xFF16161D.toInt()
    const val CARD = 0xFF22222C.toInt()
    const val TEXT = 0xFFF1F1F4.toInt()
    const val MUTED = 0xFF9A9AA8.toInt()
    const val GREEN = 0xFF3DDC84.toInt()
    const val GREEN_DARK = 0xFF08210F.toInt()
    const val BLUE = 0xFF5B8CFF.toInt()
    const val RED = 0xFFFF6B6B.toInt()
    const val GHOST = 0xFF2A2A35.toInt()
}

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

fun Context.label(
    s: CharSequence,
    size: Float = 16f,
    color: Int = C.TEXT,
    bold: Boolean = false,
): TextView = TextView(this).apply {
    text = s
    textSize = size
    setTextColor(color)
    if (bold) typeface = Typeface.DEFAULT_BOLD
    setLineSpacing(0f, 1.3f)
}

fun Context.pillButton(s: String, bg: Int, fg: Int, onClick: () -> Unit): Button =
    Button(this).apply {
        text = s
        isAllCaps = false
        textSize = 16f
        setTextColor(fg)
        background = GradientDrawable().apply {
            setCornerRadius(dp(14).toFloat())
            setColor(bg)
        }
        stateListAnimator = null
        setPadding(dp(16), dp(14), dp(16), dp(14))
        setOnClickListener { onClick() }
    }

fun Button.setActive(active: Boolean) {
    isEnabled = active
    alpha = if (active) 1f else 0.4f
}

fun Context.card(): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    background = GradientDrawable().apply {
        setCornerRadius(dp(16).toFloat())
        setColor(C.CARD)
    }
    setPadding(dp(16), dp(16), dp(16), dp(16))
}

fun LinearLayout.add(v: View, topMarginDp: Int = 0): View {
    val lp = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    )
    lp.topMargin = context.dp(topMarginDp)
    addView(v, lp)
    return v
}

/** Android 15 zeichnet randlos: Platz für Status- und Navigationsleiste lassen. */
fun View.padForSystemBars(baseDp: Int) {
    val base = context.dp(baseDp)
    setOnApplyWindowInsetsListener { v, insets ->
        val top: Int
        val bottom: Int
        if (Build.VERSION.SDK_INT >= 30) {
            val i = insets.getInsets(WindowInsets.Type.systemBars())
            top = i.top
            bottom = i.bottom
        } else {
            top = legacyTop(insets)
            bottom = legacyBottom(insets)
        }
        v.setPadding(base, base + top, base, base + bottom)
        insets
    }
}

@Suppress("DEPRECATION")
private fun legacyTop(insets: WindowInsets): Int = insets.systemWindowInsetTop

@Suppress("DEPRECATION")
private fun legacyBottom(insets: WindowInsets): Int = insets.systemWindowInsetBottom

/** Wandelt den Lektionstext in formatierten Text um (## = Überschrift, - = Aufzählung). */
fun renderLesson(body: String): CharSequence {
    val sb = SpannableStringBuilder()
    for (line in body.lines()) {
        when {
            line.startsWith("## ") -> {
                if (sb.isNotEmpty()) sb.append('\n')
                val start = sb.length
                sb.append(line.removePrefix("## "))
                sb.setSpan(StyleSpan(Typeface.BOLD), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(RelativeSizeSpan(1.2f), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.append('\n')
            }
            line.startsWith("- ") -> sb.append("   •  ").append(line.removePrefix("- ")).append('\n')
            else -> sb.append(line).append('\n')
        }
    }
    return sb
}

fun Activity.goHome() {
    startActivity(
        Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
