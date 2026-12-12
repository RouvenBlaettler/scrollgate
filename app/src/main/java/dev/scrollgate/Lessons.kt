package dev.scrollgate

import android.content.Context

data class Question(
    val text: String,
    val options: List<String>,
    val correct: Int,
    val explanation: String,
)

data class Lesson(
    val id: String,
    val title: String,
    val body: String,
    val questions: List<Question>,
)

/**
 * Lädt alle .txt-Lektionen aus dem Ordner app/src/main/assets/lessons
 *
 * Format einer Lektion:
 *   # Titel
 *   Fliesstext, ## Zwischenüberschrift, - Aufzählung
 *   ?? Frage
 *   - falsche Antwort
 *   * richtige Antwort
 *   > Erklärung
 */
object Lessons {
    private var cache: List<Lesson>? = null

    fun all(ctx: Context): List<Lesson> {
        cache?.let { return it }
        val am = ctx.assets
        val files = am.list("lessons")?.filter { it.endsWith(".txt") }?.sorted() ?: emptyList()
        val loaded = files.mapNotNull { f ->
            runCatching {
                val raw = am.open("lessons/$f").bufferedReader(Charsets.UTF_8).use { it.readText() }
                parse(f.removeSuffix(".txt"), raw)
            }.getOrNull()
        }.filter { it.questions.isNotEmpty() }
        cache = loaded
        return loaded
    }

    fun byId(ctx: Context, id: String?): Lesson? = all(ctx).firstOrNull { it.id == id }

    /** Zufällige Lektion, möglichst nicht dieselbe wie zuletzt. */
    fun random(ctx: Context, avoidId: String?): Lesson {
        val list = all(ctx)
        val pool = list.filter { it.id != avoidId }.ifEmpty { list }
        return pool.random()
    }

    fun parse(id: String, raw: String): Lesson {
        var title = id
        val body = StringBuilder()
        val questions = mutableListOf<Question>()

        var qText: String? = null
        var options = mutableListOf<String>()
        var correct = -1
        var explanation = ""

        fun flush() {
            val t = qText
            if (t != null && correct >= 0 && options.size >= 2) {
                questions.add(Question(t, options.toList(), correct, explanation))
            }
            qText = null
            options = mutableListOf()
            correct = -1
            explanation = ""
        }

        for (line in raw.lines()) {
            when {
                line.startsWith("# ") && title == id && body.isBlank() ->
                    title = line.removePrefix("# ").trim()
                line.startsWith("?? ") -> {
                    flush()
                    qText = line.removePrefix("?? ").trim()
                }
                qText != null && line.startsWith("* ") -> {
                    correct = options.size
                    options.add(line.removePrefix("* ").trim())
                }
                qText != null && line.startsWith("- ") -> options.add(line.removePrefix("- ").trim())
                qText != null && line.startsWith("> ") -> explanation = line.removePrefix("> ").trim()
                qText == null -> body.append(line).append('\n')
            }
        }
        flush()
        return Lesson(id, title, body.toString().trim(), questions)
    }
}
