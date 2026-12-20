package com.example.data

import java.util.Calendar
import java.util.GregorianCalendar

/**
 * The days a customer can pick for a booking, written the way the app shows them
 * ("Lun 21 Déc", "Mon 21 Dec", "الإثنين 21 ديسمبر").
 *
 * The days are counted from the phone's date, so a booking can never land on a day that has
 * already passed. java.util.Calendar is used on purpose: java.time needs Android 8 and the app
 * still runs on Android 7 (minSdk 24) without desugaring.
 */
object BookingDates {
    /** How many days the booking screens offer. */
    const val DAYS_OFFERED = 7

    private val daysFr = listOf("Dim", "Lun", "Mar", "Mer", "Jeu", "Ven", "Sam")
    private val daysEn = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    private val daysAr = listOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    private val monthsFr = listOf("Janv", "Févr", "Mars", "Avr", "Mai", "Juin", "Juil", "Août", "Sept", "Oct", "Nov", "Déc")
    private val monthsEn = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    // Month names used in Algeria.
    private val monthsAr = listOf("جانفي", "فيفري", "مارس", "أفريل", "ماي", "جوان", "جويلية", "أوت", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")

    /** One day as the app writes it, in "fr", "ar" or "en" (anything else is French). */
    fun label(year: Int, month: Int, dayOfMonth: Int, lang: String): String {
        val cal = GregorianCalendar(year, month - 1, dayOfMonth)
        val weekday = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sunday
        val day = dayOfMonth.toString().padStart(2, '0')
        return when (lang) {
            "ar" -> "${daysAr[weekday]} $day ${monthsAr[month - 1]}"
            "en" -> "${daysEn[weekday]} $day ${monthsEn[month - 1]}"
            else -> "${daysFr[weekday]} $day ${monthsFr[month - 1]}"
        }
    }

    /**
     * The [count] days that follow [today] (today itself is left out: its time slots may already
     * be over). [today] is not changed.
     */
    fun upcoming(today: Calendar, count: Int = DAYS_OFFERED, lang: String): List<String> {
        val cal = today.clone() as Calendar
        return List(count) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
            label(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH), lang)
        }
    }

    /** The next days from the phone's date. */
    fun upcomingFromNow(lang: String, count: Int = DAYS_OFFERED): List<String> =
        upcoming(Calendar.getInstance(), count, lang)

    /**
     * The days offered when moving an existing booking: the next days, plus the booking's current
     * day first when it is not among them, so the dialog opens on what is already chosen.
     */
    fun rescheduleChoices(currentLabel: String, upcoming: List<String>): List<String> =
        if (currentLabel.isBlank() || currentLabel in upcoming) upcoming else listOf(currentLabel) + upcoming
}
