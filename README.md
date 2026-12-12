# 🚧 ScrollGate

Android-App gegen endloses Scrollen: Wer TikTok, Instagram oder YouTube öffnet, muss zuerst eine kurze Informatik-Lektion lesen und ein Quiz bestehen. Danach erinnert die App alle 5 Minuten: *„Willst du wirklich weiter scrollen?“*

## So funktioniert's

1. Du öffnest TikTok, Instagram oder YouTube.
2. ScrollGate legt sich darüber und zeigt eine CS-Lektion (Big-O, Hashtabellen, Rekursion, Netzwerke, Threads, Graphen ...).
3. Das Quiz wird erst freigeschaltet, wenn die **Mindest-Lesezeit** (Standard 3 Min) abgelaufen ist und du **bis zum Ende gescrollt** hast. Die Zeit läuft nur, solange die Lektion wirklich offen ist.
4. Du beantwortest **2 zufällige Fragen**. Sind alle richtig, bist du für **20 Minuten** freigeschaltet. Ist eine falsch, siehst du die Erklärung, liest die Lektion nochmal (halbe Wartezeit) und bekommst neue Fragen.
5. Alle **5 Minuten** erscheint ein Reminder. „Nein, ich hör auf“ beendet die Freischaltung sofort.

Alle Zeiten, die Anzahl Fragen und die gesperrten Apps kannst du in der App einstellen. Dort siehst du auch deine Statistik von heute.

## Installation

**APK herunterladen:** Auf GitHub unter *Releases* die neueste `ScrollGate.apk` auf dem Handy herunterladen und öffnen. Falls Android fragt, die Installation aus dieser Quelle erlauben. Die APK wird bei jedem Push automatisch von GitHub Actions gebaut.

**Oder selbst bauen:** Den Ordner in Android Studio öffnen und auf ▶ Run klicken (Handy per USB mit aktiviertem USB-Debugging).

### Einrichtung auf dem Handy (wichtig!)

ScrollGate erkennt über die **Bedienungshilfen** (Accessibility Service), welche App gerade offen ist.

1. ScrollGate öffnen → **Bedienungshilfen öffnen** → *Installierte Apps / Heruntergeladene Apps* → **ScrollGate** einschalten.
2. Ist der Schalter ausgegraut („Eingeschränkte Einstellung“)? Das macht Android 13+ bei Apps, die nicht aus dem Play Store kommen. Lösung: In ScrollGate **App-Info öffnen** → ⋮ oben rechts → **Eingeschränkte Einstellungen zulassen**. Danach Schritt 1 wiederholen.
3. Tipp: Akku-Optimierung für ScrollGate ausschalten (App-Info → Akku → *Nicht eingeschränkt*), damit Android den Dienst nicht beendet. Das ist vor allem bei Samsung und Xiaomi wichtig.

**Datenschutz:** Der Dienst liest nur den Paketnamen der App im Vordergrund. Keine Bildschirminhalte, keine Internetverbindung, keine Berechtigung für das Netzwerk.

## Eigene Lektionen hinzufügen

Lege einfach eine neue `.txt`-Datei in `app/src/main/assets/lessons/` an:

```
# Titel der Lektion

Fliesstext. ## leitet eine Zwischenüberschrift ein, - eine Aufzählung.

## Zwischenüberschrift
- Punkt eins
- Punkt zwei

?? Eine Frage?
- falsche Antwort
* richtige Antwort (mit Stern)
- falsche Antwort
> Erklärung, die nach falscher Antwort angezeigt wird
```

Etwa 700–900 Wörter ergeben rund 5 Minuten Lesezeit. Fragen kommen ans Ende, mindestens eine pro Lektion.

## Aufbau

| Datei | Zweck |
|---|---|
| `GateService.kt` | Accessibility Service: erkennt gesperrte Apps, öffnet Sperre und Reminder |
| `LockActivity.kt` | Lektion lesen → Quiz → Ergebnis / Freischaltung |
| `ReminderActivity.kt` | „Willst du wirklich weiter scrollen?“-Dialog |
| `MainActivity.kt` | Einrichtung, Einstellungen, Statistik |
| `Lessons.kt` | Lädt und parst die Lektionen aus `assets/lessons` |
| `Prefs.kt` | Einstellungen und Tagesstatistik (SharedPreferences) |
| `Ui.kt` | Farben und UI-Helfer (keine XML-Layouts, keine externen Libraries) |

Minimum: Android 8.0 (API 26).
