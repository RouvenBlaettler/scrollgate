package dev.scrollgate

import android.content.Context
import java.time.LocalDate

/** Apps, die gesperrt werden. Paketname -> Anzeigename. */
object Targets {
    val APPS: Map<String, String> = linkedMapOf(
        "com.zhiliaoapp.musically" to "TikTok",
        "com.ss.android.ugc.trill" to "TikTok",
        "com.instagram.android" to "Instagram",
        "com.google.android.youtube" to "YouTube",
    )
    val LABELS: List<String> = APPS.values.distinct()
    fun label(pkg: String): String = APPS[pkg] ?: pkg
}

/** Alle Einstellungen und Statistiken, gespeichert in SharedPreferences. */
class Prefs(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("scrollgate", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = sp.getBoolean("enabled", true)
        set(v) = sp.edit().putBoolean("enabled", v).apply()

    /** Wie lange man nach bestandenem Quiz freigeschaltet ist. */
    var unlockMinutes: Int
        get() = sp.getInt("unlockMinutes", 20)
        set(v) = sp.edit().putInt("unlockMinutes", v).apply()

    /** Abstand der "Willst du wirklich weiter scrollen?"-Reminder. */
    var reminderMinutes: Int
        get() = sp.getInt("reminderMinutes", 5)
        set(v) = sp.edit().putInt("reminderMinutes", v).apply()

    /** Mindestzeit auf dem Lese-Bildschirm, bevor das Quiz startet. */
    var minReadSeconds: Int
        get() = sp.getInt("minReadSeconds", 180)
        set(v) = sp.edit().putInt("minReadSeconds", v).apply()

    var questionsPerQuiz: Int
        get() = sp.getInt("questionsPerQuiz", 2)
        set(v) = sp.edit().putInt("questionsPerQuiz", v).apply()

    var unlockedUntil: Long
        get() = sp.getLong("unlockedUntil", 0L)
        set(v) = sp.edit().putLong("unlockedUntil", v).apply()

    var unlockedAt: Long
        get() = sp.getLong("unlockedAt", 0L)
        set(v) = sp.edit().putLong("unlockedAt", v).apply()

    /** Angefangene Lektion, damit der Lesefortschritt beim Wegwischen nicht verloren geht. */
    var currentLessonId: String?
        get() = sp.getString("currentLessonId", null)
        set(v) = sp.edit().putString("currentLessonId", v).apply()

    /** Sekunden, die man die aktuelle Lektion schon offen hatte (zählt nur im Vordergrund). */
    var readSeconds: Int
        get() = sp.getInt("readSeconds", 0)
        set(v) = sp.edit().putInt("readSeconds", v).apply()

    var lastLessonId: String?
        get() = sp.getString("lastLessonId", null)
        set(v) = sp.edit().putString("lastLessonId", v).apply()

    fun isBlocked(label: String): Boolean = sp.getBoolean("block_$label", true)
    fun setBlocked(label: String, v: Boolean) = sp.edit().putBoolean("block_$label", v).apply()

    fun isUnlocked(now: Long = System.currentTimeMillis()) = now < unlockedUntil

    // ---- Statistik pro Tag ----
    private fun dayKey(key: String) = "${LocalDate.now()}_$key"
    fun inc(key: String) {
        val k = dayKey(key)
        sp.edit().putInt(k, sp.getInt(k, 0) + 1).apply()
    }
    fun today(key: String): Int = sp.getInt(dayKey(key), 0)

    companion object {
        const val STAT_PASSED = "passed"
        const val STAT_FAILED = "failed"
        const val STAT_REMINDER_CONTINUE = "reminderContinue"
        const val STAT_STOPPED = "stopped"
    }
}
