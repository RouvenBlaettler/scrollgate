package dev.scrollgate

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView

/**
 * Die Sperre: zuerst eine CS-Lektion lesen (Mindestzeit + bis ans Ende scrollen),
 * dann Quizfragen. Alles richtig → freigeschaltet. Sonst nochmal lesen.
 */
class LockActivity : Activity() {

    companion object {
        const val EXTRA_PACKAGE = "pkg"
    }

    private lateinit var prefs: Prefs
    private val handler = Handler(Looper.getMainLooper())
    private var ticker: Runnable? = null
    private var targetPkg: String? = null
    private var lesson: Lesson? = null
    private var readingVisible = false
    private var resumed = false

    private val appName: String
        get() = targetPkg?.let { Targets.label(it) } ?: "der App"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        targetPkg = intent.getStringExtra(EXTRA_PACKAGE)
        window.decorView.setBackgroundColor(C.BG)
        showReading()
    }

    // Wird erneut geöffnet (z. B. TikTok nochmal angetippt): Fortschritt behalten
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_PACKAGE)?.let { targetPkg = it }
    }

    override fun onResume() {
        super.onResume()
        resumed = true
    }

    override fun onPause() {
        resumed = false
        super.onPause()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Zurück führt nicht in die gesperrte App, sondern zum Homescreen
        goHome()
    }

    override fun onDestroy() {
        stopTicker()
        super.onDestroy()
    }

    // ---------------------------------------------------------------- Lesen

    private fun currentOrNewLesson(): Lesson? {
        val all = Lessons.all(this)
        if (all.isEmpty()) return null
        Lessons.byId(this, prefs.currentLessonId)?.let { return it }
        val l = Lessons.random(this, prefs.lastLessonId)
        prefs.currentLessonId = l.id
        prefs.lastLessonId = l.id
        prefs.readSeconds = 0
        return l
    }

    private fun showReading() {
        stopTicker()
        val l = currentOrNewLesson()
        if (l == null) {
            showNoLessons()
            return
        }
        lesson = l
        readingVisible = true

        val scroll = ScrollView(this).apply { setBackgroundColor(C.BG) }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.padForSystemBars(20)

        col.add(label("🔒 Bevor's zu $appName geht: kurz etwas lernen", 14f, C.MUTED))
        col.add(label(l.title, 26f, bold = true), 8)
        col.add(label(renderLesson(l.body), 17f), 16)

        val next = pillButton("", C.GREEN, C.GREEN_DARK) { showQuiz() }
        col.add(next, 28)
        col.add(pillButton("Lieber lassen 💪", C.GHOST, C.TEXT) { giveUp() }, 10)

        scroll.addView(col)
        setContentView(scroll)

        var reachedEnd = false
        fun update() {
            val remaining = prefs.minReadSeconds - prefs.readSeconds
            if (!scroll.canScrollVertically(1) && col.height > 0) reachedEnd = true
            next.text = when {
                remaining > 0 -> "Quiz in %d:%02d".format(remaining / 60, remaining % 60)
                !reachedEnd -> "Lies bis zum Ende ↓"
                else -> "Weiter zum Quiz →"
            }
            next.setActive(remaining <= 0 && reachedEnd)
        }
        scroll.setOnScrollChangeListener { _, _, _, _, _ -> update() }

        val r = object : Runnable {
            override fun run() {
                // Lesezeit zählt nur, solange der Bildschirm wirklich offen ist
                if (resumed && readingVisible) prefs.readSeconds = prefs.readSeconds + 1
                update()
                handler.postDelayed(this, 1000)
            }
        }
        ticker = r
        handler.post(r)
    }

    private fun showNoLessons() {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.padForSystemBars(20)
        col.add(label("Keine Lektionen gefunden.", 20f, bold = true))
        col.add(pillButton("Schliessen", C.GHOST, C.TEXT) { goHome() }, 20)
        setContentView(col)
    }

    // ---------------------------------------------------------------- Quiz

    private fun showQuiz() {
        stopTicker()
        readingVisible = false
        val l = lesson ?: return showReading()
        val count = prefs.questionsPerQuiz.coerceIn(1, l.questions.size)
        val qs = l.questions.shuffled().take(count)

        val scroll = ScrollView(this).apply { setBackgroundColor(C.BG) }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.padForSystemBars(20)
        col.add(label("Quiz", 14f, C.MUTED))
        col.add(label(l.title, 24f, bold = true), 4)

        val groups = mutableListOf<RadioGroup>()
        val check = pillButton("Antworten prüfen", C.GREEN, C.GREEN_DARK) {
            val results = qs.mapIndexed { i, q ->
                val rb = groups[i].findViewById<RadioButton>(groups[i].checkedRadioButtonId)
                (rb?.tag as? Int) == q.correct
            }
            showResult(qs, results)
        }
        check.setActive(false)

        qs.forEachIndexed { i, q ->
            val c = card()
            c.add(label("${i + 1}. ${q.text}", 17f, bold = true))
            val rg = RadioGroup(this)
            q.options.indices.shuffled().forEach { idx ->
                rg.addView(RadioButton(this).apply {
                    id = View.generateViewId()
                    tag = idx
                    text = q.options[idx]
                    textSize = 16f
                    setTextColor(C.TEXT)
                    buttonTintList = ColorStateList.valueOf(C.GREEN)
                    setPadding(dp(8), dp(10), dp(4), dp(10))
                })
            }
            rg.setOnCheckedChangeListener { _, _ ->
                check.setActive(groups.all { it.checkedRadioButtonId != -1 })
            }
            c.add(rg, 8)
            groups.add(rg)
            col.add(c, 16)
        }
        col.add(check, 24)
        col.add(pillButton("Nochmal lesen", C.GHOST, C.TEXT) { showReading() }, 10)

        scroll.addView(col)
        setContentView(scroll)
    }

    private fun showResult(qs: List<Question>, results: List<Boolean>) {
        val allCorrect = results.all { it }
        val scroll = ScrollView(this).apply { setBackgroundColor(C.BG) }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.padForSystemBars(20)

        if (allCorrect) {
            prefs.inc(Prefs.STAT_PASSED)
            val now = System.currentTimeMillis()
            prefs.unlockedAt = now
            prefs.unlockedUntil = now + prefs.unlockMinutes * 60_000L
            prefs.currentLessonId = null
            prefs.readSeconds = 0

            col.add(label("✅ Stark!", 28f, C.GREEN, bold = true))
            col.add(label(
                "Du bist für ${prefs.unlockMinutes} Minuten freigeschaltet. " +
                    "Alle ${prefs.reminderMinutes} Minuten fragt dich ScrollGate, ob du wirklich weiterscrollen willst.",
                17f,
            ), 12)
            col.add(pillButton("Weiter zu $appName", C.GREEN, C.GREEN_DARK) { openTarget() }, 28)
            col.add(pillButton("Eigentlich brauch ich's nicht 💪", C.GHOST, C.TEXT) { giveUp() }, 10)
        } else {
            prefs.inc(Prefs.STAT_FAILED)
            // Gleiche Lektion nochmal, aber nur noch die halbe Wartezeit
            prefs.readSeconds = prefs.minReadSeconds / 2

            col.add(label("❌ Nicht ganz", 28f, C.RED, bold = true))
            col.add(label("Lies die Lektion nochmal, dann bekommst du neue Fragen.", 16f, C.MUTED), 8)
            qs.forEachIndexed { i, q ->
                val c = card()
                val mark = if (results[i]) "✅" else "❌"
                c.add(label("$mark ${q.text}", 16f, bold = true))
                c.add(label("Richtig: ${q.options[q.correct]}", 15f, C.GREEN), 8)
                if (q.explanation.isNotBlank()) c.add(label(q.explanation, 15f, C.MUTED), 6)
                col.add(c, 14)
            }
            col.add(pillButton("Nochmal lesen", C.BLUE, C.TEXT) { showReading() }, 24)
            col.add(pillButton("Lieber lassen 💪", C.GHOST, C.TEXT) { giveUp() }, 10)
        }

        scroll.addView(col)
        setContentView(scroll)
    }

    // ---------------------------------------------------------------- Aktionen

    private fun openTarget() {
        val launch = targetPkg?.let { packageManager.getLaunchIntentForPackage(it) }
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
        }
        finish()
    }

    private fun giveUp() {
        prefs.inc(Prefs.STAT_STOPPED)
        goHome()
        finish()
    }

    private fun stopTicker() {
        ticker?.let { handler.removeCallbacks(it) }
        ticker = null
    }
}
