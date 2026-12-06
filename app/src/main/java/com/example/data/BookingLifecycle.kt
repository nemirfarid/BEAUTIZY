package com.example.data

import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * LOT 2 — Typed lifecycle for appointments and orders.
 *
 * Statuses stay stored as TEXT in Room (no schema rewrite, existing rows untouched); these enums
 * give the allowed values and the allowed transitions. An unknown stored value is read as
 * [AppointmentStatus.UNKNOWN] / [OrderStatus.UNKNOWN] and is never silently rewritten.
 */
enum class AppointmentStatus(val code: String) {
    UPCOMING("UPCOMING"),
    COMPLETED("COMPLETED"),
    CANCELLED("CANCELLED"),
    UNKNOWN("UNKNOWN");

    val isFinal: Boolean get() = this == COMPLETED || this == CANCELLED

    fun canTransitionTo(target: AppointmentStatus): Boolean = when (this) {
        UPCOMING -> target == COMPLETED || target == CANCELLED
        COMPLETED, CANCELLED, UNKNOWN -> false
    }

    /** Only an upcoming appointment can be moved to another slot. */
    val canBeRescheduled: Boolean get() = this == UPCOMING

    companion object {
        fun fromCode(code: String?): AppointmentStatus =
            entries.firstOrNull { it != UNKNOWN && it.code == code?.trim()?.uppercase() } ?: UNKNOWN
    }
}

enum class OrderStatus(val code: String) {
    PENDING("PENDING"),
    CONFIRMED("CONFIRMED"),
    SHIPPED("SHIPPED"),
    DELIVERED("DELIVERED"),
    CANCELLED("CANCELLED"),
    UNKNOWN("UNKNOWN");

    fun canTransitionTo(target: OrderStatus): Boolean = when (this) {
        PENDING -> target == CONFIRMED || target == CANCELLED
        CONFIRMED -> target == SHIPPED || target == CANCELLED
        SHIPPED -> target == DELIVERED || target == CANCELLED
        DELIVERED, CANCELLED, UNKNOWN -> false
    }

    companion object {
        fun fromCode(code: String?): OrderStatus =
            entries.firstOrNull { it != UNKNOWN && it.code == code?.trim()?.uppercase() } ?: UNKNOWN
    }
}

/**
 * LOT 2 — Collision-resistant human-readable identifiers.
 *
 * Format: `PREFIX-YYMMDD-XXXXXX` (UTC date + 6 chars from a 31-symbol alphabet without the
 * ambiguous 0/O/1/I/L). That is 31^6 ≈ 887 million codes per prefix and per day, generated with
 * [SecureRandom]; callers additionally check the database and retry (see [generateUnique]).
 * Previous format `VRO-1000..9999` allowed only 9 000 codes in total.
 */
object BeautizyIds {
    const val APPOINTMENT_PREFIX = "BZY"
    const val ORDER_PREFIX = "ORD"
    const val POS_PREFIX = "POS"
    const val SKU_PREFIX = "SKU"

    private const val ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"
    private const val RANDOM_LENGTH = 6
    private val secureRandom = SecureRandom()

    fun newCode(
        prefix: String,
        nowMillis: Long = System.currentTimeMillis(),
        random: java.util.Random = secureRandom
    ): String {
        val date = SimpleDateFormat("yyMMdd", Locale.ROOT).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(nowMillis))
        val suffix = buildString(RANDOM_LENGTH) {
            repeat(RANDOM_LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
        }
        return "$prefix-$date-$suffix"
    }

    /**
     * Generates a code that [isTaken] reports as free. Gives up after [maxAttempts] (practically
     * unreachable) by throwing, rather than ever reusing an existing code.
     */
    suspend fun generateUnique(
        prefix: String,
        maxAttempts: Int = 8,
        isTaken: suspend (String) -> Boolean
    ): String {
        repeat(maxAttempts) {
            val candidate = newCode(prefix)
            if (!isTaken(candidate)) return candidate
        }
        throw IllegalStateException("Unable to generate a unique $prefix code after $maxAttempts attempts")
    }
}
