package com.example.data

import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Test

class FirestoreAppointmentReconciliationTest {

    @Test
    fun authoritativeB2StatusOverridesLegacyStatusAndKeepsProjectionDetails() {
        val legacy = FirestoreAppointment(
            id = "ticket-1",
            ticketCode = "ticket-1",
            establishmentId = "est-a",
            establishmentNameFr = "Salon A",
            serviceNameFr = "Coupe",
            stylistNameFr = "Nadia",
            dateLabel = "2026-12-12",
            timeSlot = "10:30",
            priceDzd = 2500L,
            status = "UPCOMING",
            createdAt = Timestamp(100, 0)
        )

        val result = reconcileAppointmentStatuses(
            listOf(legacy),
            mapOf(("est-a" to "ticket-1") to "CANCELLED")
        )

        assertEquals(1, result.size)
        assertEquals("CANCELLED", result.single().status)
        assertEquals("Salon A", result.single().establishmentNameFr)
        assertEquals("Coupe", result.single().serviceNameFr)
        assertEquals("Nadia", result.single().stylistNameFr)
        assertEquals("2026-12-12", result.single().dateLabel)
        assertEquals("10:30", result.single().timeSlot)
        assertEquals(2500L, result.single().priceDzd)
        assertNotSame(legacy, result.single())
    }

    @Test
    fun ticketFromAnotherEstablishmentCannotOverrideThisAppointment() {
        val appointment = FirestoreAppointment(
            ticketCode = "shared-ticket",
            establishmentId = "est-a",
            status = "UPCOMING"
        )

        val result = reconcileAppointmentStatuses(
            listOf(appointment),
            mapOf(("est-b" to "shared-ticket") to "COMPLETED")
        )

        assertEquals("UPCOMING", result.single().status)
    }

    @Test
    fun unknownOrMissingAuthoritativeStatusLeavesLegacyStatusUntouched() {
        val appointment = FirestoreAppointment(
            ticketCode = "ticket-2",
            establishmentId = "est-a",
            status = "UPCOMING"
        )

        val result = reconcileAppointmentStatuses(
            listOf(appointment),
            mapOf(("est-a" to "ticket-2") to "UNKNOWN")
        )

        assertEquals("UPCOMING", result.single().status)
    }

    @Test
    fun reconciliationPreservesAllAppointmentsWithoutMatchingB2Ticket() {
        val first = FirestoreAppointment(ticketCode = "ticket-1", establishmentId = "est-a")
        val second = FirestoreAppointment(ticketCode = "ticket-2", establishmentId = "est-a")

        val result = reconcileAppointmentStatuses(
            listOf(first, second),
            mapOf(("est-a" to "ticket-1") to "COMPLETED")
        )

        assertEquals(listOf("COMPLETED", "UPCOMING"), result.map { it.status })
        assertEquals(listOf("ticket-1", "ticket-2"), result.map { it.ticketCode })
    }
}
