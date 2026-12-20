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
}
