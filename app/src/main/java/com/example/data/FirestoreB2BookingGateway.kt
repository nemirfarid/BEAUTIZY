package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * LOT 2d B2 — Firestore implementation of [B2BookingGateway].
 *
 * Bookings and cancellations run in a Firestore transaction that re-reads the agenda, so the
 * cells written are always computed from the latest server state; concurrent writers are
 * retried by the SDK and, in the end, arbitrated by the security rules. A transaction needs
 * the network: offline, it fails instead of pretending to succeed.
 */
class FirestoreB2BookingGateway(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : B2BookingGateway {

    override val currentUid: String? get() = auth.currentUser?.uid

    private fun est(establishmentId: String) = db.collection("establishments").document(establishmentId)

    override suspend fun fetchCatalogue(establishmentId: String): B2Catalogue {
        val pros = est(establishmentId).collection("professionals").get().await()
        val services = est(establishmentId).collection("services").get().await()
        return B2Catalogue(
            establishmentId = establishmentId,
            professionals = pros.documents.mapNotNull { d -> d.data?.let { B2CatalogueParser.professional(d.id, it) } }
                .sortedBy { it.id },
            services = services.documents.mapNotNull { d -> d.data?.let { B2CatalogueParser.service(d.id, it) } }
                .sortedBy { it.id }
        )
    }

    override suspend fun fetchAgendaCells(establishmentId: String, agendaId: String): String? {
        val snap = est(establishmentId).collection("agendas").document(agendaId).get().await()
        return if (snap.exists()) snap.getString("cells") else null
    }

    override suspend fun commitBooking(plan: B2BookingPlan): B2CommitResult = guarded {
        val uid = currentUid ?: return@guarded B2CommitResult.Denied
        val establishmentRef = est(plan.establishmentId)
        val bookingRef = establishmentRef.collection("bookings").document(plan.bookingId)
        val agendaRef = establishmentRef.collection("agendas").document(plan.agendaId)
        val professionalId = plan.bookingFields["professionalId"] as? String
            ?: throw IllegalArgumentException("missing professionalId")
        val serviceId = plan.bookingFields["serviceId"] as? String
            ?: throw IllegalArgumentException("missing serviceId")
        val professionalRef = establishmentRef.collection("professionals").document(professionalId)
        val serviceRef = establishmentRef.collection("services").document(serviceId)
        val appointmentRef = db.collection("users").document(uid)
            .collection("appointments").document(plan.bookingId)

        db.runTransaction { tx ->
            // Read all source documents and the projection collision target before any write.
            val agenda = tx.get(agendaRef)
            val establishment = tx.get(establishmentRef)
            val professional = tx.get(professionalRef)
            val service = tx.get(serviceRef)
            val existingAppointment = tx.get(appointmentRef)
            if (existingAppointment.exists()) throw NotApplicableSignal()
            val before = if (agenda.exists()) agenda.getString("cells") else B2Cells.ZEROS
            if (!B2Cells.isValid(before) || !B2Cells.allAre(before!!, plan.firstCell, plan.cellCount, '0')) {
                throw SlotTakenSignal()
            }

            val establishmentData = establishment.data ?: throw NotApplicableSignal()
            val professionalData = professional.data ?: throw NotApplicableSignal()
            val serviceData = service.data ?: throw NotApplicableSignal()
            val establishmentNameFr = (establishmentData["nameFr"] as? String)?.takeIf { it.isNotBlank() }
                ?: throw NotApplicableSignal()
            val serviceNameFr = (serviceData["nameFr"] as? String)?.takeIf { it.isNotBlank() }
                ?: throw NotApplicableSignal()
            val professionalNameFr = (professionalData["nameFr"] as? String)?.takeIf { it.isNotBlank() }
                ?: throw NotApplicableSignal()
            if (serviceNameFr != plan.bookingFields["serviceNameFr"]) throw NotApplicableSignal()

            val booking = HashMap<String, Any>(plan.bookingFields).apply {
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val projection = hashMapOf<String, Any>(
                "userId" to uid,
                "ticketCode" to plan.bookingId,
                "establishmentId" to plan.establishmentId,
                "establishmentNameFr" to establishmentNameFr,
                "serviceId" to serviceId,
                "serviceNameFr" to serviceNameFr,
                "stylistNameFr" to professionalNameFr,
                "dateLabel" to (plan.bookingFields["dateLabel"] ?: throw NotApplicableSignal()),
                "timeSlot" to (plan.bookingFields["timeSlot"] ?: throw NotApplicableSignal()),
                "priceDzd" to (plan.bookingFields["priceDzd"] ?: throw NotApplicableSignal()),
                "status" to "UPCOMING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            listOf("nameAr", "nameEn").forEach { key ->
                val suffix = key.removePrefix("name")
                (establishmentData[key] as? String)?.takeIf { it.isNotBlank() }?.let {
                    projection["establishmentName$suffix"] = it
                }
                (serviceData[key] as? String)?.takeIf { it.isNotBlank() }?.let {
                    projection["serviceName$suffix"] = it
                }
            }
            (professionalData["nameAr"] as? String)?.takeIf { it.isNotBlank() }?.let {
                projection["stylistNameAr"] = it
            }
            (plan.bookingFields["notes"] as? String)?.takeIf { it.isNotBlank() }?.let {
                projection["notes"] = it
            }

            tx.set(bookingRef, booking)
            tx.set(
                agendaRef,
                mapOf(
                    "cells" to B2Cells.mark(before, plan.firstCell, plan.cellCount, '1'),
                    "lastOp" to "${plan.bookingId}:BOOK"
                )
            )
            tx.set(appointmentRef, projection)
            Unit
        }.await()
        B2CommitResult.Committed
    }

    override suspend fun bookingExists(establishmentId: String, bookingId: String): Boolean {
        val snap = est(establishmentId).collection("bookings").document(bookingId).get().await()
        return snap.exists() && snap.getString("customerUid") == currentUid
    }

    override suspend fun commitCancellation(establishmentId: String, bookingId: String): B2CommitResult = guarded {
        val uid = currentUid ?: return@guarded B2CommitResult.Denied
        val bookingRef = est(establishmentId).collection("bookings").document(bookingId)
        db.runTransaction { tx ->
            val booking = tx.get(bookingRef)
            val proId = booking.getString("professionalId")
            val date = booking.getString("slotDate")?.let { B2Date.parse(it) }
            val start = booking.getString("startTime")?.let { B2Cells.timeToMinutes(it) }
            val duration = booking.getLong("durationMinutes")?.toInt()
            if (!booking.exists() ||
                booking.getString("status") != "UPCOMING" ||
                proId == null || date == null || start == null || duration == null
            ) throw NotApplicableSignal()
            val first = start / B2_CELL_MINUTES
            val count = B2Cells.cellCount(duration)
            val agendaRef = est(establishmentId).collection("agendas").document(B2Keys.agendaId(proId, date))
            val agenda = tx.get(agendaRef)
            val before = agenda.getString("cells")
            if (!agenda.exists() || !B2Cells.isValid(before) || !B2Cells.allAre(before!!, first, count, '1')) {
                throw NotApplicableSignal()
            }
            tx.update(bookingRef, mapOf("status" to "CANCELLED", "updatedAt" to FieldValue.serverTimestamp()))
            tx.set(
                agendaRef,
                mapOf("cells" to B2Cells.mark(before, first, count, '0'), "lastOp" to "$bookingId:RELEASE")
            )
            Unit
        }.await()
        B2CommitResult.Committed
    }

    /**
     * Mark a B2 booking complete without touching its agenda: completed appointments continue
     * to occupy their historical cells. Firestore rules authorize only the linked professional
     * (or an admin); customers are denied by the server.
     */
    override suspend fun commitCompletion(establishmentId: String, bookingId: String): B2CommitResult = guarded {
        if (currentUid == null) return@guarded B2CommitResult.Denied
        val bookingRef = est(establishmentId).collection("bookings").document(bookingId)
        db.runTransaction { tx ->
            val booking = tx.get(bookingRef)
            if (!booking.exists() || booking.getString("status") != "UPCOMING") {
                throw NotApplicableSignal()
            }
            tx.update(
                bookingRef,
                mapOf("status" to "COMPLETED", "updatedAt" to FieldValue.serverTimestamp())
            )
            Unit
        }.await()
        B2CommitResult.Committed
    }

    override suspend fun fetchBookingStatus(establishmentId: String, bookingId: String): String? {
        if (currentUid == null) return null
        val snap = est(establishmentId).collection("bookings").document(bookingId).get().await()
        return snap.getString("status")
    }

    private class SlotTakenSignal : RuntimeException("slot taken")
    private class NotApplicableSignal : RuntimeException("not applicable")

    private inline fun guarded(block: () -> B2CommitResult): B2CommitResult = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        classify(e)
    }

    companion object {
        fun classify(error: Throwable): B2CommitResult {
            val chain = generateSequence(error) { it.cause }.toList()
            if (chain.any { it is SlotTakenSignal }) return B2CommitResult.SlotTaken
            if (chain.any { it is NotApplicableSignal }) return B2CommitResult.NotApplicable
            val fs = chain.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                ?: return B2CommitResult.Failure(error.message ?: error.javaClass.simpleName)
            return when (fs.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED,
                FirebaseFirestoreException.Code.UNAUTHENTICATED -> B2CommitResult.Denied
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> B2CommitResult.Network
                // Too much contention on the same agenda: someone else got the cells.
                FirebaseFirestoreException.Code.ABORTED -> B2CommitResult.SlotTaken
                else -> B2CommitResult.Failure(fs.code.name)
            }
        }
    }
}
