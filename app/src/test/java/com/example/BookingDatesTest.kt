package com.example

import com.example.data.BookingDates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.util.GregorianCalendar

class BookingDatesTest {

    @Test
    fun labels_use_the_real_weekday_in_each_language() {
        // 20 December 2026 is a Sunday.
        assertEquals("Dim 20 Déc", BookingDates.label(2026, 12, 20, "fr"))
        assertEquals("Sun 20 Dec", BookingDates.label(2026, 12, 20, "en"))
        assertEquals("الأحد 20 ديسمبر", BookingDates.label(2026, 12, 20, "ar"))
        // 30 November 2026 is a Monday, not the Saturday the old fixed list showed.
        assertEquals("Lun 30 Nov", BookingDates.label(2026, 11, 30, "fr"))
    }

    @Test
    fun upcoming_days_start_tomorrow_and_cross_the_new_year() {
        val today = GregorianCalendar(2026, 11, 29) // 29 December 2026
        val days = BookingDates.upcoming(today, count = 5, lang = "fr")
        assertEquals(listOf("Mer 30 Déc", "Jeu 31 Déc", "Ven 01 Janv", "Sam 02 Janv", "Dim 03 Janv"), days)
        // The calendar passed in is left as it was.
        assertEquals(29, today.get(java.util.Calendar.DAY_OF_MONTH))
        assertFalse("today is never offered", "Mar 29 Déc" in days)
    }

    @Test
    fun reschedule_keeps_the_current_day_first_when_it_is_not_offered() {
        val next = listOf("Lun 21 Déc", "Mar 22 Déc")
        assertEquals(listOf("Sam 19 Déc", "Lun 21 Déc", "Mar 22 Déc"), BookingDates.rescheduleChoices("Sam 19 Déc", next))
        assertEquals(next, BookingDates.rescheduleChoices("Mar 22 Déc", next))
        assertEquals(next, BookingDates.rescheduleChoices("", next))
    }
}
