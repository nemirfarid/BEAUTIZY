package com.example.data

import java.util.Calendar

/**
 * Dates offered in the booking screens.
 *
 * Before: fixed labels ("Sam 30 Nov", "Dim 01 Déc"...) that were in the past and
 * whose week days did not match the calendar. Now: the next days from tomorrow,
 * with the right week day, in the chosen language.
 *
 * java.util.Calendar is used (not java.time) because minSdk is 24 without desugaring.
 */
object BookingDates {
    const val DEFAULT_DAYS = 7

    private val daysFr = listOf("Dim", "Lun", "Mar", "Mer", "Jeu", "Ven", "Sam")
    private val daysEn = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    private val daysAr = listOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")

    private val monthsFr = listOf("Jan", "Fév", "Mar", "Avr", "Mai", "Juin", "Juil", "Août", "Sep", "Oct", "Nov", "Déc")
    private val monthsEn = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val monthsAr = listOf(
        "جانفي", "فيفري", "مارس", "أفريل", "ماي", "جوان",
        "جويلية", "أوت", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    /** Label of one day, e.g. "Lun 21 Déc", "Mon 21 Dec", "الإثنين 21 ديسمبر". */
    fun label(langCode: String, calendar: Calendar): String {
        val dayIndex = calendar.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val month = calendar.get(Calendar.MONTH)
        val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        return when (langCode) {
            "ar" -> "${daysAr[dayIndex]} $dayOfMonth ${monthsAr[month]}"
            "en" -> "${daysEn[dayIndex]} $dayOfMonth ${monthsEn[month]}"
            else -> "${daysFr[dayIndex]} $dayOfMonth ${monthsFr[month]}"
        }
    }

    /**
     * The [count] days that follow [today] (tomorrow first). Today is left out because the
     * time slots of the day may already be past.
     */
    fun upcoming(
        langCode: String,
        count: Int = DEFAULT_DAYS,
        today: Calendar = Calendar.getInstance()
    ): List<String> {
        val day = today.clone() as Calendar
        return List(count.coerceAtLeast(1)) {
            day.add(Calendar.DAY_OF_MONTH, 1)
            label(langCode, day)
        }
    }

    /**
     * A server day ("2027-01-09") written for people, in [langCode]: "Sam 09 Jan",
     * "Sat 09 Jan", "السبت 09 جانفي". Anything that is not such a day is returned unchanged.
     */
    fun isoDisplay(iso: String, langCode: String): String {
        val parts = iso.trim().split("-")
        if (parts.size != 3) return iso
        val year = parts[0].toIntOrNull() ?: return iso
        val month = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return iso
        val day = parts[2].toIntOrNull()?.takeIf { it in 1..31 } ?: return iso
        val calendar = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day)
        }
        return label(langCode, calendar)
    }

    /**
     * A saved day label shown in [langCode]. A booking keeps the label of the language it was made
     * in ("Sam 30 Nov"); this re-reads its week day and month in any of the three languages and
     * writes them in the language now on screen ("السبت 30 نوفمبر"). A label that is not a
     * "day number month" label is returned unchanged.
     */
    fun display(label: String, langCode: String): String {
        val parts = label.trim().split(Regex("\\s+"))
        if (parts.size != 3 || parts[1].toIntOrNull() == null) return label
        val dayIndex = listOf(daysFr, daysEn, daysAr)
            .firstNotNullOfOrNull { days -> days.indexOfFirst { it.equals(parts[0], ignoreCase = true) }.takeIf { it >= 0 } }
            ?: return label
        val month = listOf(monthsFr, monthsEn, monthsAr)
            .firstNotNullOfOrNull { months -> months.indexOfFirst { it.equals(parts[2], ignoreCase = true) }.takeIf { it >= 0 } }
            ?: return label
        val (days, months) = when (langCode) {
            "ar" -> daysAr to monthsAr
            "en" -> daysEn to monthsEn
            else -> daysFr to monthsFr
        }
        return "${days[dayIndex]} ${parts[1]} ${months[month]}"
    }

    /**
     * The days offered when moving an existing booking: the next days, plus the booking's current
     * day first when it is not among them, so the dialog opens on what is already chosen.
     */
    fun rescheduleChoices(currentLabel: String, upcoming: List<String>): List<String> =
        if (currentLabel.isBlank() || currentLabel in upcoming) upcoming else listOf(currentLabel) + upcoming
}
