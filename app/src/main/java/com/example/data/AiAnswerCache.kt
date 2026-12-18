package com.example.data

import java.text.Normalizer
import java.util.Locale

/**
 * Answers of the AI assistant already received, so the same question asked again is answered
 * from the phone instead of paying another call. Kept in memory while the app runs, [maxEntries]
 * questions at most, each for [ttlMs] (advice can change, so not forever).
 *
 * "Routine  peau grasse ?" and "routine peau grasse" are the same question: case, accents of the
 * keyboard, extra spaces and final punctuation do not count.
 */
class AiAnswerCache(
    private val maxEntries: Int = 50,
    private val ttlMs: Long = 24 * 3600 * 1000L,
    private val now: () -> Long = System::currentTimeMillis
) {
    private class Entry(val answer: String, val at: Long)

    private val entries = object : LinkedHashMap<String, Entry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>): Boolean = size > maxEntries
    }

    @Synchronized
    fun get(question: String): String? {
        val key = key(question)
        val entry = entries[key] ?: return null
        if (now() - entry.at > ttlMs) {
            entries.remove(key)
            return null
        }
        return entry.answer
    }

    @Synchronized
    fun put(question: String, answer: String) {
        if (answer.isBlank()) return
        entries[key(question)] = Entry(answer, now())
    }

    @Synchronized
    fun size(): Int = entries.size

    companion object {
        /** One cache for the whole app (all screens that ask the assistant). */
        val shared = AiAnswerCache()

        fun key(question: String): String =
            Normalizer.normalize(question, Normalizer.Form.NFKC)
                .lowercase(Locale.ROOT)
                .replace(Regex("\\s+"), " ")
                .trim()
                .trimEnd('?', '!', '.', '؟', ' ')
    }
}
