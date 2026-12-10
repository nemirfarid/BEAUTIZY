package com.example

import com.example.data.B2BookingEngine
import com.example.data.B2BookingGateway
import com.example.data.B2BookingPlan
import com.example.data.B2Catalogue
import com.example.data.B2Cells
import com.example.data.B2CommitResult
import com.example.data.B2Date
import com.example.data.B2Keys
import com.example.data.B2Professional
import com.example.data.B2Ritual
import com.example.data.B2Service
import java.util.concurrent.atomic.AtomicInteger

/**
 * LOT 2d B2 — In-memory stand-in for Firestore used by the JVM tests. It reproduces what the
 * security rules of commit 5e41281 enforce on a booking transaction (professional of this
 * establishment, active, performs the service, catalogue duration and price, working hours,
 * cells free, atomic per agenda) so the Android flow can be tested without a network. The real
 * rules are tested on the emulator (firestore.test.js).
 */
class B2FakeServer {
    enum class ActorRole { CUSTOMER, PROFESSIONAL, ESTABLISHMENT, ADMIN }

    /** 2026-12-07 08:00 UTC = Monday 09:00 in Africa/Algiers. */
    val nowMillis: Long = 1_796_630_400_000L

    val catalogues = mutableMapOf<String, B2Catalogue>()
    val agendas = mutableMapOf<String, String>()
    val bookings = mutableMapOf<String, MutableMap<String, Any>>()
    val commits = AtomicInteger(0)

    @Volatile var networkDown = false
    @Volatile var commitReachesServerThenNetworkFails = false
    @Volatile var catalogueFails = false
    /** Called inside the "transaction", after the read and before the write (to inject races). */
    @Volatile var beforeWrite: ((B2BookingPlan) -> Unit)? = null

    private val lock = Any()

    fun gateway(
        uid: String?,
        role: ActorRole = ActorRole.CUSTOMER,
        establishmentIds: Set<String> = emptySet()
    ): B2BookingGateway = Gateway(uid, role, establishmentIds)

    fun engine(
        uid: String? = "uid_alice",
        role: ActorRole = ActorRole.CUSTOMER,
        establishmentIds: Set<String> = emptySet()
    ): B2BookingEngine {
        val n = AtomicInteger(0)
        return B2BookingEngine(
            gateway(uid, role, establishmentIds),
            newTicketCode = { "BZY-261207-TEST-${uid}-${n.incrementAndGet()}-${System.nanoTime()}" },
            nowMillis = { nowMillis }
        )
    }

    fun agenda(est: String, proId: String, date: B2Date): String =
        agendas["$est/${B2Keys.agendaId(proId, date)}"] ?: B2Cells.ZEROS

    fun occupy(est: String, proId: String, date: B2Date, startMinutes: Int, minutes: Int) {
        val key = "$est/${B2Keys.agendaId(proId, date)}"
        agendas[key] = B2Cells.mark(agendas[key] ?: B2Cells.ZEROS, startMinutes / 5, minutes / 5, '1')
    }

    private inner class Gateway(
        override val currentUid: String?,
        private val role: ActorRole,
        private val establishmentIds: Set<String>
    ) : B2BookingGateway {
        override suspend fun fetchCatalogue(establishmentId: String): B2Catalogue {
            if (networkDown || catalogueFails) throw IllegalStateException("UNAVAILABLE")
            return catalogues[establishmentId] ?: B2Catalogue(establishmentId, emptyList(), emptyList())
        }

        override suspend fun fetchAgendaCells(establishmentId: String, agendaId: String): String? {
            if (networkDown) throw IllegalStateException("UNAVAILABLE")
            return agendas["$establishmentId/$agendaId"]
        }

        override suspend fun commitBooking(plan: B2BookingPlan): B2CommitResult {
            if (networkDown) return B2CommitResult.Network
            val uid = currentUid ?: return B2CommitResult.Denied
            val result = synchronized(lock) {
                val key = "${plan.establishmentId}/${plan.agendaId}"
                val before = agendas[key] ?: B2Cells.ZEROS
                beforeWrite?.invoke(plan)
                val now = agendas[key] ?: B2Cells.ZEROS
                if (now != before) return@synchronized B2CommitResult.SlotTaken // transaction retried, cells gone
                if (!B2Cells.allAre(now, plan.firstCell, plan.cellCount, '0')) return@synchronized B2CommitResult.SlotTaken
                if (!rulesAccept(uid, plan, now)) return@synchronized B2CommitResult.Denied
                if (bookings.containsKey("${plan.establishmentId}/${plan.bookingId}")) return@synchronized B2CommitResult.Denied
                agendas[key] = B2Cells.mark(now, plan.firstCell, plan.cellCount, '1')
                bookings["${plan.establishmentId}/${plan.bookingId}"] = plan.bookingFields.toMutableMap()
                commits.incrementAndGet()
                B2CommitResult.Committed
            }
            if (result == B2CommitResult.Committed && commitReachesServerThenNetworkFails) return B2CommitResult.Network
            return result
        }

        override suspend fun bookingExists(establishmentId: String, bookingId: String): Boolean {
            if (networkDown && !commitReachesServerThenNetworkFails) throw IllegalStateException("UNAVAILABLE")
            return bookings["$establishmentId/$bookingId"]?.get("customerUid") == currentUid
        }

        override suspend fun commitCancellation(establishmentId: String, bookingId: String): B2CommitResult {
            if (networkDown) return B2CommitResult.Network
            val uid = currentUid ?: return B2CommitResult.Denied
            return synchronized(lock) {
                val b = bookings["$establishmentId/$bookingId"] ?: return@synchronized B2CommitResult.Denied
                val authorized = when (role) {
                    ActorRole.CUSTOMER -> b["customerUid"] == uid
                    ActorRole.PROFESSIONAL -> establishmentId in establishmentIds
                    ActorRole.ADMIN -> true
                    ActorRole.ESTABLISHMENT -> false
                }
                if (!authorized) return@synchronized B2CommitResult.Denied
                if (b["status"] != "UPCOMING") return@synchronized B2CommitResult.NotApplicable
                val date = B2Date.parse(b["slotDate"] as String)!!
                val first = B2Cells.timeToMinutes(b["startTime"] as String)!! / 5
                val count = ((b["durationMinutes"] as Long).toInt()) / 5
                val key = "$establishmentId/${B2Keys.agendaId(b["professionalId"] as String, date)}"
                val cells = agendas[key] ?: return@synchronized B2CommitResult.NotApplicable
                if (!B2Cells.allAre(cells, first, count, '1')) return@synchronized B2CommitResult.NotApplicable
                agendas[key] = B2Cells.mark(cells, first, count, '0')
                b["status"] = "CANCELLED"
                B2CommitResult.Committed
            }.let { result ->
                if (result == B2CommitResult.Committed && commitReachesServerThenNetworkFails) B2CommitResult.Network else result
            }
        }

        override suspend fun commitCompletion(establishmentId: String, bookingId: String): B2CommitResult {
            if (networkDown) return B2CommitResult.Network
            val uid = currentUid ?: return B2CommitResult.Denied
            return synchronized(lock) {
                val b = bookings["$establishmentId/$bookingId"] ?: return@synchronized B2CommitResult.Denied
                val authorized = role == ActorRole.ADMIN ||
                    (role == ActorRole.PROFESSIONAL && establishmentId in establishmentIds)
                if (!authorized) return@synchronized B2CommitResult.Denied
                if (b["status"] != "UPCOMING") return@synchronized B2CommitResult.NotApplicable
                b["status"] = "COMPLETED"
                B2CommitResult.Committed
            }.let { result ->
                if (result == B2CommitResult.Committed && commitReachesServerThenNetworkFails) B2CommitResult.Network else result
            }
        }

        override suspend fun fetchBookingStatus(establishmentId: String, bookingId: String): String? {
            if (networkDown) throw IllegalStateException("UNAVAILABLE")
            val uid = currentUid ?: return null
            val b = bookings["${establishmentId}/${bookingId}"] ?: return null
            val authorized = when (role) {
                ActorRole.CUSTOMER -> b["customerUid"] == uid
                ActorRole.PROFESSIONAL -> establishmentId in establishmentIds
                ActorRole.ADMIN -> true
                ActorRole.ESTABLISHMENT -> false
            }
            return if (authorized) b["status"] as? String else null
        }
    }

    /** Same checks as the Firestore rules for a new agenda booking (server authority). */
    private fun rulesAccept(uid: String, plan: B2BookingPlan, cells: String): Boolean {
        val f = plan.bookingFields
        val cat = catalogues[plan.establishmentId] ?: return false
        val pro = cat.professionals.firstOrNull { it.id == f["professionalId"] } ?: return false
        val service = cat.service(f["serviceId"] as String) ?: return false
        val ritual = (f["ritualId"] as String?)?.let { service.ritual(it) ?: return false }
        val date = B2Date.parse(f["slotDate"] as String) ?: return false
        val start = B2Cells.timeToMinutes(f["startTime"] as String) ?: return false
        val duration = (f["durationMinutes"] as Long).toInt()
        return f["customerUid"] == uid &&
            pro.active && service.id in pro.serviceIds &&
            duration == service.totalDuration(ritual) &&
            (f["priceDzd"] as Long).toInt() == service.totalPrice(ritual) &&
            f["slotId"] == B2Keys.slotId(pro.id, date, start) &&
            plan.agendaId == B2Keys.agendaId(pro.id, date) &&
            plan.firstCell == start / 5 && plan.cellCount == duration / 5 &&
            B2Cells.allAre(pro.workingCells(date), start / 5, duration / 5, '1') &&
            B2Cells.allAre(cells, start / 5, duration / 5, '0')
    }

    companion object {
        const val EST_A = "est_oran_vero_akid"
        const val EST_B = "est_other"
        const val EST_EMPTY = "est_without_pro"

        val TODAY = B2Date(2026, 12, 7)      // Monday
        val TOMORROW = B2Date(2026, 12, 8)   // Tuesday
        val SUNDAY = B2Date(2026, 12, 13)
        val CLOSED_DAY = B2Date(2026, 12, 9) // exception: closed

        fun cellsBetween(from: String, to: String): String {
            val a = B2Cells.timeToMinutes(from)!! / 5
            val b = B2Cells.timeToMinutes(to)!! / 5
            return B2Cells.mark(B2Cells.ZEROS, a, b - a, '1')
        }

        val WORKDAY = cellsBetween("09:00", "18:00")
        private val WEEKLY = (1..6).associate { it.toString() to WORKDAY } + ("7" to B2Cells.ZEROS)

        fun pro(id: String, services: Set<String>, active: Boolean = true) = B2Professional(
            id = id, nameFr = "Pro $id", nameAr = "Pro $id", nameEn = "Pro $id", active = active,
            serviceIds = services, weeklyCells = WEEKLY, exceptions = mapOf(CLOSED_DAY.iso to B2Cells.ZEROS)
        )

        val CUT = B2Service("srv_cut", "Coupe", "قص", "Cut", 45, 1500, emptyList())
        val COLOR = B2Service(
            "srv_color", "Coloration", "تلوين", "Colour", 120, 6000,
            listOf(B2Ritual("rit_gold", 25, 1200, "Rituel Or"))
        )

        fun standard(): B2FakeServer = B2FakeServer().apply {
            catalogues[EST_A] = B2Catalogue(
                EST_A,
                listOf(pro("pro_a1", setOf("srv_cut", "srv_color")), pro("pro_a2", setOf("srv_cut")), pro("pro_off", setOf("srv_cut"), active = false)),
                listOf(CUT, COLOR)
            )
            catalogues[EST_B] = B2Catalogue(EST_B, listOf(pro("pro_b1", setOf("srv_cut", "srv_color"))), listOf(CUT, COLOR))
            catalogues[EST_EMPTY] = B2Catalogue(EST_EMPTY, emptyList(), listOf(CUT))
        }
    }
}
