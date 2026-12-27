package com.example

import com.example.data.BookingDates
import org.junit.Assert.assertEquals
import org.junit.Test

/** The next days themselves are covered by UxConfortEcransTest; this checks moving a booking. */
class BookingDatesTest {

    @Test
    fun reschedule_keeps_the_current_day_first_when_it_is_not_offered() {
        val next = listOf("Lun 21 Déc", "Mar 22 Déc")
        assertEquals(listOf("Sam 19 Déc", "Lun 21 Déc", "Mar 22 Déc"), BookingDates.rescheduleChoices("Sam 19 Déc", next))
        assertEquals(next, BookingDates.rescheduleChoices("Mar 22 Déc", next))
        assertEquals(next, BookingDates.rescheduleChoices("", next))
    }

    @Test
    fun a_saved_day_is_shown_in_the_language_on_screen() {
        assertEquals("السبت 30 نوفمبر", BookingDates.display("Sam 30 Nov", "ar"))
        assertEquals("الخميس 21 نوفمبر", BookingDates.display("Jeu 21 Nov", "ar"))
        assertEquals("Mar 22 Déc", BookingDates.display("الثلاثاء 22 ديسمبر", "fr"))
        assertEquals("Tue 03 Mar", BookingDates.display("Mar 03 Mar", "en"))
        assertEquals("Sam 30 Nov", BookingDates.display("Sam 30 Nov", "fr"))
    }

    @Test
    fun a_label_that_is_not_a_day_is_left_as_it_is() {
        assertEquals("Demain", BookingDates.display("Demain", "ar"))
        assertEquals("", BookingDates.display("", "ar"))
        assertEquals("Sam trente Nov", BookingDates.display("Sam trente Nov", "ar"))
    }
}
