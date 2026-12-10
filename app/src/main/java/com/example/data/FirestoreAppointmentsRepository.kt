package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class FirestoreAppointment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ticketCode: String = "",
    val establishmentId: String = "",
    val establishmentNameFr: String = "",
    val establishmentNameAr: String = "",
    val establishmentNameEn: String = "",
    val serviceId: String = "",
    val serviceNameFr: String = "",
    val serviceNameAr: String = "",
    val serviceNameEn: String = "",
    val stylistNameFr: String = "",
    val stylistNameAr: String = "",
    val dateLabel: String = "",
    val timeSlot: String = "",
    val priceDzd: Long = 0L,
    val status: String = "UPCOMING", // "UPCOMING", "COMPLETED", "CANCELLED"
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface FirestoreAppointmentsUiState {
    data object Unauthenticated : FirestoreAppointmentsUiState
    data object Loading : FirestoreAppointmentsUiState
    data class Success(
        val upcoming: List<FirestoreAppointment>,
        val past: List<FirestoreAppointment>
    ) : FirestoreAppointmentsUiState
    data class Error(val message: String) : FirestoreAppointmentsUiState
}

/**
 * Applies authoritative B2 statuses without replacing the descriptive legacy projection.
 * The composite key prevents a ticket collision across two establishments from cross-updating
 * another appointment.
 */
internal fun reconcileAppointmentStatuses(
    appointments: List<FirestoreAppointment>,
    authoritativeStatuses: Map<Pair<String, String>, String>
): List<FirestoreAppointment> =
    appointments.map { appointment ->
        authoritativeStatuses[appointment.establishmentId to appointment.ticketCode]
            ?.takeIf { it in setOf("UPCOMING", "COMPLETED", "CANCELLED") }
            ?.let { status -> appointment.copy(status = status) }
            ?: appointment
    }.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }

class FirestoreAppointmentsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing bookings.")
    }

    fun observeUserAppointments(userId: String): Flow<List<FirestoreAppointment>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/appointments"
        val legacyAppointments = db.collection("users")
            .document(userId)
            .collection("appointments")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreAppointment::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

        emitAll(
            legacyAppointments
                // Only listen to B2 bookings for establishments already represented in this
                // customer's history. This avoids a global collectionGroup query and limits reads.
                .flatMapLatest { appointments ->
                    val bookingFlows = appointments
                        .map { it.establishmentId }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .map { establishmentId ->
                            db.collection("establishments")
                                .document(establishmentId)
                                .collection("bookings")
                                .whereEqualTo("customerUid", userId)
                                .snapshots()
                                .map { bookingSnapshot ->
                                    bookingSnapshot.documents.mapNotNull { booking ->
                                        val ticket = booking.getString("ticketCode")
                                        val status = booking.getString("status")
                                        if (ticket.isNullOrBlank() ||
                                            status == null ||
                                            status !in setOf("UPCOMING", "COMPLETED", "CANCELLED")
                                        ) {
                                            null
                                        } else {
                                            (establishmentId to ticket) to status
                                        }
                                    }.toMap()
                                }
                        }

                    if (bookingFlows.isEmpty()) {
                        flowOf(appointments)
                    } else {
                        combine(bookingFlows) { perEstablishment ->
                            val authoritativeStatuses = perEstablishment
                                .flatMap { it.entries }
                                .associate { it.key to it.value }
                            reconcileAppointmentStatuses(appointments, authoritativeStatuses)
                        }
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createAppointment(
        ticketCode: String,
        establishmentId: String,
        establishmentNameFr: String,
        establishmentNameAr: String,
        establishmentNameEn: String,
        serviceId: String,
        serviceNameFr: String,
        serviceNameAr: String,
        serviceNameEn: String,
        stylistNameFr: String,
        stylistNameAr: String,
        dateLabel: String,
        timeSlot: String,
        priceDzd: Long,
        status: String = "UPCOMING",
        notes: String = ""
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments"
        return try {
            val uid = requireUserId()
            val safeStatus = if (status in setOf("UPCOMING", "COMPLETED", "CANCELLED")) status else "UPCOMING"
            // B2 uses its immutable ticket as the projection document ID. A retry after a lost
            // response reads the existing document instead of creating another random document.
            val safeTicketCode = ticketCode.take(40).ifBlank { "VRO-1001" }
            val docRef = db.collection("users").document(uid).collection("appointments").document(safeTicketCode)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "ticketCode" to safeTicketCode,
                "establishmentId" to establishmentId.take(80).ifBlank { "est_oran_vero_akid" },
                "establishmentNameFr" to establishmentNameFr.take(120).ifBlank { "Salon BEAUTIZY" },
                "establishmentNameAr" to establishmentNameAr.take(120).ifBlank { "صالون بيوتيزي" },
                "establishmentNameEn" to establishmentNameEn.take(120).ifBlank { "BEAUTIZY Salon" },
                "serviceId" to serviceId.take(80).ifBlank { "srv_1" },
                "serviceNameFr" to serviceNameFr.take(120).ifBlank { "Soin Signature" },
                "serviceNameAr" to serviceNameAr.take(120).ifBlank { "عناية فاخرة" },
                "serviceNameEn" to serviceNameEn.take(120).ifBlank { "Signature Care" },
                "stylistNameFr" to stylistNameFr.take(80).ifBlank { "Équipe Salon" },
                "stylistNameAr" to stylistNameAr.take(80).ifBlank { "فريق الصالون" },
                "dateLabel" to dateLabel.take(60).ifBlank { "Sam 30 Nov" },
                "timeSlot" to timeSlot.take(30).ifBlank { "14:00" },
                "priceDzd" to priceDzd.coerceIn(0L, 1_000_000L),
                "status" to safeStatus,
                "notes" to notes.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.runTransaction { transaction ->
                val existing = transaction.get(docRef)
                if (existing.exists()) {
                    // A ticket may be retried, but it must never be rebound to another user.
                    val identityFields = listOf(
                        "userId", "ticketCode", "establishmentId", "serviceId", "dateLabel", "timeSlot"
                    )
                    check(identityFields.all { field -> existing.get(field) == payload[field] }) {
                        "Appointment ticket collision"
                    }
                } else {
                    transaction.set(docRef, payload)
                }
                docRef.id
            }.await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAppointmentStatus(appointmentId: String, newStatus: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments/$appointmentId"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank()) { "Appointment ID must not be blank" }
            require(newStatus in setOf("UPCOMING", "COMPLETED", "CANCELLED")) { "Invalid appointment status" }
            val docRef = db.collection("users").document(uid)
                .collection("appointments").document(appointmentId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedInitialUserAppointmentsIfEmpty(userId: String): Result<Unit> {
        val path = "users/$userId/appointments"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val colRef = db.collection("users").document(uid).collection("appointments")
            val existing = colRef.limit(1).get().await()
            if (existing.isEmpty) {
                val samples = listOf(
                    mapOf(
                        "userId" to uid,
                        "ticketCode" to "VRO-3109",
                        "establishmentId" to "est_oran_vero_akid",
                        "establishmentNameFr" to "Maison Vero Luxe — Akid Lotfi [DÉMO]",
                        "establishmentNameAr" to "ميزون فيرو لوكس — العقيد لطفي [تجريبي]",
                        "establishmentNameEn" to "Maison Vero Luxe — Akid Lotfi [DEMO]",
                        "serviceId" to "srv_1",
                        "serviceNameFr" to "Balayage Signature Or & Brushing Wavy",
                        "serviceNameAr" to "بالياج ذهبي خاص مع سيشوار مموج",
                        "serviceNameEn" to "Signature Gold Balayage & Wavy Blowout",
                        "stylistNameFr" to "Yasmine Khelifi",
                        "stylistNameAr" to "ياسمين خليفي",
                        "dateLabel" to "Sam 30 Nov",
                        "timeSlot" to "14:00",
                        "priceDzd" to 8500L,
                        "status" to "UPCOMING",
                        "notes" to "Nuance miel doré",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    mapOf(
                        "userId" to uid,
                        "ticketCode" to "VRO-2841",
                        "establishmentId" to "est_oran_dar_elhanna",
                        "establishmentNameFr" to "Dar El Hanna Hammam & Spa [DÉMO]",
                        "establishmentNameAr" to "دار الحنة حمام وسبا ملكي [تجريبي]",
                        "establishmentNameEn" to "Dar El Hanna Hammam & Spa [DEMO]",
                        "serviceId" to "srv_5",
                        "serviceNameFr" to "Rituel Hammam Sultane d'Oran (90 min)",
                        "serviceNameAr" to "طقوس حمام سلطانة وهران الملكي (90 دقيقة)",
                        "serviceNameEn" to "Royal Oran Hammam Ritual (90 min)",
                        "stylistNameFr" to "Khadidja Mansouri",
                        "stylistNameAr" to "خديجة منصوري",
                        "dateLabel" to "Jeu 21 Nov",
                        "timeSlot" to "11:00",
                        "priceDzd" to 5500L,
                        "status" to "COMPLETED",
                        "notes" to "Savon noir eucalyptus",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                samples.forEach { data ->
                    colRef.document().set(data).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
