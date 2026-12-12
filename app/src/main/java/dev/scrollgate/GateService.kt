package dev.scrollgate

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager

/**
 * Herzstück: Android meldet jedem Bedienungshilfe-Dienst, welche App gerade
 * ein neues Fenster zeigt. Ist es TikTok/Instagram/YouTube und man ist nicht
 * freigeschaltet, legen wir die Lese-Sperre darüber. Ein Timer prüft zusätzlich
 * alle 15 Sekunden, ob ein Reminder fällig ist.
 */
class GateService : AccessibilityService() {

    private lateinit var prefs: Prefs
    private val handler = Handler(Looper.getMainLooper())

    private var currentTarget: String? = null // Paketname der gesperrten App im Vordergrund
    private var sessionStart = 0L
    private var lastReminder = 0L
    private var lastLeft = 0L
    private var lastLockLaunch = 0L
    private var ignoredPackages: Set<String> = emptySet()

    private val tick = object : Runnable {
        override fun run() {
            checkTimers()
            handler.postDelayed(this, 15_000)
        }
    }

    override fun onServiceConnected() {
        prefs = Prefs(this)
        ignoredPackages = buildIgnoredPackages()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    /** Tastatur und Systemleiste erzeugen auch Fenster-Events, die wir ignorieren. */
    private fun buildIgnoredPackages(): Set<String> {
        val set = mutableSetOf("com.android.systemui", packageName)
        runCatching {
            val imm = getSystemService(InputMethodManager::class.java)
            imm?.enabledInputMethodList?.forEach { set.add(it.packageName) }
        }
        return set
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (!::prefs.isInitialized) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in ignoredPackages) return // eigene Screens unterbrechen die Sitzung nicht

        val isTarget = Targets.APPS.containsKey(pkg) &&
            prefs.enabled && prefs.isBlocked(Targets.label(pkg))
        if (isTarget) onTargetForeground(pkg) else onOtherForeground()
    }

    private fun onTargetForeground(pkg: String) {
        val now = System.currentTimeMillis()
        if (currentTarget == null && now - lastLeft > 30_000) {
            // Neue Sitzung (wer nur kurz rausgeht, startet keine neue)
            sessionStart = now
            lastReminder = now
        }
        currentTarget = pkg
        if (!prefs.isUnlocked(now)) openLock(pkg)
    }

    private fun onOtherForeground() {
        if (currentTarget != null) {
            currentTarget = null
            lastLeft = System.currentTimeMillis()
        }
    }

    private fun checkTimers() {
        if (!::prefs.isInitialized) return
        val pkg = currentTarget ?: return
        if (!prefs.enabled || !prefs.isBlocked(Targets.label(pkg))) return
        val now = System.currentTimeMillis()

        if (!prefs.isUnlocked(now)) {
            // Freischaltzeit ist abgelaufen, während man noch scrollt
            openLock(pkg)
            return
        }
        val since = maxOf(lastReminder, prefs.unlockedAt)
        if (now - since >= prefs.reminderMinutes * 60_000L) {
            lastReminder = now
            val minutes = ((now - maxOf(sessionStart, prefs.unlockedAt)) / 60_000L).coerceAtLeast(1)
            startActivity(
                Intent(this, ReminderActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra(ReminderActivity.EXTRA_APP, Targets.label(pkg))
                    .putExtra(ReminderActivity.EXTRA_MINUTES, minutes)
            )
        }
    }

    private fun openLock(pkg: String) {
        val now = System.currentTimeMillis()
        if (now - lastLockLaunch < 1500) return
        lastLockLaunch = now
        startActivity(
            Intent(this, LockActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(LockActivity.EXTRA_PACKAGE, pkg)
        )
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }
}
