package dev.scrollgate

import android.app.Activity
import android.os.Bundle
import android.view.ViewGroup

/** Kleiner Dialog, der alle paar Minuten über TikTok & Co. erscheint. */
class ReminderActivity : Activity() {

    companion object {
        const val EXTRA_APP = "app"
        const val EXTRA_MINUTES = "minutes"
    }

    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        setFinishOnTouchOutside(false)
        render()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        render()
    }

    private fun render() {
        val app = intent.getStringExtra(EXTRA_APP) ?: "Social Media"
        val minutes = intent.getLongExtra(EXTRA_MINUTES, prefs.reminderMinutes.toLong())

        val col = card().apply { setPadding(dp(22), dp(22), dp(22), dp(22)) }
        col.add(label("⏰ Seit $minutes Min auf $app", 15f, C.MUTED))
        col.add(label("Willst du wirklich weiter scrollen?", 22f, bold = true), 6)
        col.add(label("Kurz ehrlich sein: Bringt dir das gerade etwas?", 15f, C.MUTED), 8)

        col.add(pillButton("Nein, ich hör auf 💪", C.GREEN, C.GREEN_DARK) {
            prefs.inc(Prefs.STAT_STOPPED)
            prefs.unlockedUntil = 0L // nächstes Mal wieder Lektion
            goHome()
            finish()
        }, 20)
        col.add(pillButton("Ja, noch ${prefs.reminderMinutes} Min", C.GHOST, C.TEXT) {
            prefs.inc(Prefs.STAT_REMINDER_CONTINUE)
            finish()
        }, 10)

        setContentView(col)
        window.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        window.setBackgroundDrawableResource(android.R.color.transparent)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Bewusst keine Flucht per Zurück-Taste: man soll sich entscheiden
    }
}
