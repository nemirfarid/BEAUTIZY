package com.example.data

/**
 * Time to wait before trying again after a failure: 15 s, 30 s, 60 s, then 2 min at most, plus a
 * random part of up to 20 %. When a server comes back after a breakdown, the phones that were
 * waiting come back spread out instead of all at the same second.
 */
object RetryBackoff {
    const val FIRST_MS = 15_000L
    const val MAX_MS = 120_000L

    fun delayMs(attempt: Long, random: java.util.Random = java.util.Random()): Long {
        val step = attempt.coerceIn(0L, 10L)
        val base = (FIRST_MS shl step.toInt()).coerceAtMost(MAX_MS)
        return base + (random.nextDouble() * base * 0.2).toLong()
    }
}
