package dev.scrollgate

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

/** Startbildschirm: Status, Einrichtung, Einstellungen und Statistik von heute. */
class MainActivity : Activity() {

    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        window.decorView.setBackgroundColor(C.BG)
    }

    override fun onResume() {
        super.onResume()
        render() // Status neu prüfen, z. B. nach Rückkehr aus den Einstellungen
    }

    private fun serviceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { it.startsWith("$packageName/") }
    }

    private fun render() {
        val scroll = ScrollView(this).apply { setBackgroundColor(C.BG) }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.padForSystemBars(20)

        col.add(label("ScrollGate", 30f, bold = true))
        col.add(label("Erst lernen, dann scrollen.", 16f, C.MUTED), 2)

        // ---- Status / Einrichtung
        val status = card()
        if (serviceEnabled()) {
            status.add(label("✅ ScrollGate ist eingerichtet", 17f, C.GREEN, bold = true))
            status.add(label("TikTok, Instagram und YouTube sind jetzt geschützt.", 15f, C.MUTED), 6)
        } else {
            status.add(label("⚠️ Noch nicht aktiv", 17f, C.RED, bold = true))
            status.add(label(
                "1. Tippe auf \"Bedienungshilfen öffnen\" und schalte ScrollGate ein.\n" +
                    "2. Ist der Schalter ausgegraut (\"Eingeschränkte Einstellung\")? Dann zuerst " +
                    "\"App-Info öffnen\" → ⋮ oben rechts → \"Eingeschränkte Einstellungen zulassen\". " +
                    "Danach Schritt 1 wiederholen.",
                15f,
            ), 8)
            status.add(pillButton("Bedienungshilfen öffnen", C.GREEN, C.GREEN_DARK) {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }, 14)
            if (Build.VERSION.SDK_INT >= 33) {
                status.add(pillButton("App-Info öffnen", C.GHOST, C.TEXT) {
                    startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            .setData(Uri.parse("package:$packageName"))
                    )
                }, 8)
            }
        }
        col.add(status, 20)

        // ---- Heute
        col.add(label("HEUTE", 13f, C.MUTED, bold = true), 24)
        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            prefs.today(Prefs.STAT_PASSED) to "Quiz bestanden",
            prefs.today(Prefs.STAT_STOPPED) to "Widerstanden 💪",
            prefs.today(Prefs.STAT_REMINDER_CONTINUE) to "Weitergescrollt",
        ).forEachIndexed { i, (value, name) ->
            val c = card().apply { gravity = Gravity.CENTER_HORIZONTAL }
            c.add(label(value.toString(), 26f, bold = true).apply { gravity = Gravity.CENTER })
            c.add(label(name, 12f, C.MUTED).apply { gravity = Gravity.CENTER })
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            if (i > 0) lp.marginStart = dp(8)
            stats.addView(c, lp)
        }
        col.add(stats, 8)

        // ---- Apps
        col.add(label("GESPERRTE APPS", 13f, C.MUTED, bold = true), 24)
        val apps = card()
        apps.add(switchRow("ScrollGate aktiv", prefs.enabled) { prefs.enabled = it })
        Targets.LABELS.forEach { name ->
            apps.add(switchRow(name, prefs.isBlocked(name)) { prefs.setBlocked(name, it) }, 4)
        }
        col.add(apps, 8)

        // ---- Einstellungen
        col.add(label("EINSTELLUNGEN", 13f, C.MUTED, bold = true), 24)
        val settings = card()
        settings.add(stepper("Mindest-Lesezeit", prefs.minReadSeconds, 30, 600, 30, ::formatSeconds) {
            prefs.minReadSeconds = it
        })
        settings.add(stepper("Freischaltung nach Quiz", prefs.unlockMinutes, 5, 120, 5, { "$it Min" }) {
            prefs.unlockMinutes = it
        }, 8)
        settings.add(stepper("Reminder alle", prefs.reminderMinutes, 1, 30, 1, { "$it Min" }) {
            prefs.reminderMinutes = it
        }, 8)
        settings.add(stepper("Fragen pro Quiz", prefs.questionsPerQuiz, 1, 3, 1, { "$it" }) {
            prefs.questionsPerQuiz = it
        }, 8)
        col.add(settings, 8)

        // ---- Test
        col.add(pillButton("Lektion jetzt ausprobieren", C.BLUE, C.TEXT) {
            startActivity(Intent(this, LockActivity::class.java))
        }, 24)
        if (prefs.isUnlocked()) {
            col.add(pillButton("Freischaltung sofort beenden", C.GHOST, C.TEXT) {
                prefs.unlockedUntil = 0L
                render()
            }, 10)
        }
        col.add(label("${Lessons.all(this).size} Lektionen installiert", 13f, C.MUTED), 16)

        scroll.addView(col)
        setContentView(scroll)
    }

    private fun formatSeconds(s: Int) = "%d:%02d Min".format(s / 60, s % 60)

    private fun switchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit): Switch =
        Switch(this).apply {
            this.text = text
            textSize = 16f
            setTextColor(C.TEXT)
            isChecked = checked
            setPadding(0, dp(8), 0, dp(8))
            setOnCheckedChangeListener { _, v -> onChange(v) }
        }

    private fun stepper(
        title: String,
        initial: Int,
        min: Int,
        max: Int,
        step: Int,
        format: (Int) -> String,
        onChange: (Int) -> Unit,
    ): LinearLayout {
        var value = initial
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val name = label(title, 16f)
        val shown: TextView = label(format(value), 16f, bold = true).apply {
            gravity = Gravity.CENTER
            minWidth = dp(84)
        }
        fun change(delta: Int) {
            value = (value + delta).coerceIn(min, max)
            shown.text = format(value)
            onChange(value)
        }
        val minus = pillButton("−", C.GHOST, C.TEXT) { change(-step) }
        val plus = pillButton("+", C.GHOST, C.TEXT) { change(step) }

        row.addView(name, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(minus, LinearLayout.LayoutParams(dp(48), dp(48)))
        row.addView(shown)
        row.addView(plus, LinearLayout.LayoutParams(dp(48), dp(48)))
        minus.setPadding(0, 0, 0, 0)
        plus.setPadding(0, 0, 0, 0)
        return row
    }
}
