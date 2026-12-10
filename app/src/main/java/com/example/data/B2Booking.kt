package com.example.data

import java.util.TimeZone

/*
 * LOT 2d B2 (2/2) — Android side of the per-professional booking model.
 *
 * Source of truth = Firestore (rules of commit 5e41281):
 *   establishments/{e}/professionals/{proId}  serviceIds, weeklyCells['1'..'7'], exceptions['YYYY-MM-DD'], active
 *   establishments/{e}/services/{serviceId}   durationMinutes, priceDzd, rituals{id: {bonusMinutes, netAddDzd}}
 *   establishments/{e}/agendas/{proId}_{date} cells (288 x 5 min, Africa/Algiers), lastOp
 *   establishments/{e}/bookings/{bookingId}   created / cancelled in the same transaction as its agenda
 *
 * Everything checked here is a convenience for the user; the Firestore rules decide.
 * The hard-coded catalogue (BeautizyCatalog.professionals / availableSlots) is never used.
 */

const val B2_CELLS_PER_DAY = 288
const val B2_CELL_MINUTES = 5
const val B2_BOOKING_WINDOW_DAYS = 30

/** Start times offered to the user, in cells (3 x 5 min = every 15 minutes). */
const val B2_START_STEP_CELLS = 3

const val B2_ZONE_ID = "Africa/Algiers"

private const val MILLIS_PER_DAY = 86_400_000L

/** A calendar date (proleptic Gregorian), without java.time so it works from minSdk 24. */
data class B2Date(val year: Int, val month: Int, val day: Int) : Comparable<B2Date> {
    init {
        require(month in 1..12 && day in 1..31) { "invalid date $year-$month-$day" }
    }

    val iso: String get() = "%04d-%02d-%02d".format(java.util.Locale.ROOT, year, month, day)

    /** Days since 1970-01-01. */
    val epochDay: Long
        get() {
            val y = if (month <= 2) year - 1L else year.toLong()
            val era = Math.floorDiv(y, 400L)
            val yoe = y - era * 400
            val mp = (month + 9) % 12
            val doy = (153 * mp + 2) / 5 + day - 1
            val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
            return era * 146_097 + doe - 719_468
        }

    /** ISO day of week: 1 = Monday ... 7 = Sunday (the key of weeklyCells). */
    val isoDayOfWeek: Int get() = (Math.floorMod(epochDay + 3, 7L) + 1).toInt()

    fun plusDays(days: Long): B2Date = ofEpochDay(epochDay + days)

    override fun compareTo(other: B2Date): Int = epochDay.compareTo(other.epochDay)

    companion object {
        private val ISO = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")

        fun ofEpochDay(epochDay: Long): B2Date {
            val z = epochDay + 719_468
            val era = Math.floorDiv(z, 146_097L)
            val doe = z - era * 146_097
            val yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val d = (doy - (153 * mp + 2) / 5 + 1).toInt()
            val m = (if (mp < 10) mp + 3 else mp - 9).toInt()
            val y = (yoe + era * 400 + if (m <= 2) 1 else 0).toInt()
            return B2Date(y, m, d)
        }

        fun parse(iso: String): B2Date? {
            val m = ISO.matchEntire(iso) ?: return null
            val (y, mo, d) = m.destructured
            return runCatching { B2Date(y.toInt(), mo.toInt(), d.toInt()) }
                .getOrNull()
                ?.takeIf { it.iso == iso && ofEpochDay(it.epochDay) == it }
        }
    }
}

/** "Now" in Africa/Algiers: local date and minute of day. */
data class B2LocalNow(val date: B2Date, val minuteOfDay: Int) {
    companion object {
        fun at(nowMillis: Long, zone: TimeZone = TimeZone.getTimeZone(B2_ZONE_ID)): B2LocalNow {
            val local = nowMillis + zone.getOffset(nowMillis)
            return B2LocalNow(
                date = B2Date.ofEpochDay(Math.floorDiv(local, MILLIS_PER_DAY)),
                minuteOfDay = (Math.floorMod(local, MILLIS_PER_DAY) / 60_000L).toInt()
            )
        }
    }
}

object B2Cells {
    val ZEROS: String = "0".repeat(B2_CELLS_PER_DAY)

    fun isValid(cells: String?): Boolean =
        cells != null && cells.length == B2_CELLS_PER_DAY && cells.all { it == '0' || it == '1' }

    fun cellCount(durationMinutes: Int): Int = durationMinutes / B2_CELL_MINUTES

    fun fits(first: Int, count: Int): Boolean = first >= 0 && count > 0 && first + count <= B2_CELLS_PER_DAY

    /** All cells [first, first + count) hold [ch]. */
    fun allAre(cells: String, first: Int, count: Int, ch: Char): Boolean =
        fits(first, count) && (first until first + count).all { cells[it] == ch }

    fun mark(cells: String, first: Int, count: Int, ch: Char): String {
        require(fits(first, count))
        return cells.substring(0, first) + ch.toString().repeat(count) + cells.substring(first + count)
    }

    fun minutesToTime(minuteOfDay: Int): String =
        "%02d:%02d".format(java.util.Locale.ROOT, minuteOfDay / 60, minuteOfDay % 60)

    fun timeToMinutes(hhmm: String): Int? {
        val m = Regex("^([01][0-9]|2[0-3]):([0-5][0-9])$").matchEntire(hhmm) ?: return null
        return m.groupValues[1].toInt() * 60 + m.groupValues[2].toInt()
    }
}

data class B2Ritual(
    val id: String,
    val bonusMinutes: Int,
    val netAddDzd: Int,
    val nameFr: String = id,
    val nameAr: String = "",
    val nameEn: String = ""
)

data class B2Service(
    val id: String,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String,
    val durationMinutes: Int,
    val priceDzd: Int,
    val rituals: List<B2Ritual>
) {
    fun ritual(id: String?): B2Ritual? = id?.let { rid -> rituals.firstOrNull { it.id == rid } }
    fun totalDuration(ritual: B2Ritual?): Int = durationMinutes + (ritual?.bonusMinutes ?: 0)
    fun totalPrice(ritual: B2Ritual?): Int = priceDzd + (ritual?.netAddDzd ?: 0)
}

data class B2Professional(
    val id: String,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String,
    val active: Boolean,
    val serviceIds: Set<String>,
    val weeklyCells: Map<String, String>,
    val exceptions: Map<String, String>
) {
    fun performs(serviceId: String): Boolean = active && serviceId in serviceIds

    /** Working cells that day: the dated exception replaces the weekly day; unknown = closed. */
    fun workingCells(date: B2Date): String {
        val cells = exceptions[date.iso] ?: weeklyCells[date.isoDayOfWeek.toString()]
        return if (B2Cells.isValid(cells)) cells!! else B2Cells.ZEROS
    }
}

/** Catalogue of ONE establishment, read from its own sub-collections only. */
data class B2Catalogue(
    val establishmentId: String,
    val professionals: List<B2Professional>,
    val services: List<B2Service>
) {
    val activeProfessionals: List<B2Professional> get() = professionals.filter { it.active }

    /** Services that exist in the catalogue AND are performed by at least one active professional. */
    val bookableServices: List<B2Service>
        get() = services.filter { s -> activeProfessionals.any { it.performs(s.id) } }

    fun eligibleProfessionals(serviceId: String): List<B2Professional> =
        activeProfessionals.filter { it.performs(serviceId) }

    fun service(id: String): B2Service? = services.firstOrNull { it.id == id }
}

/** Parses raw Firestore maps; anything malformed is dropped (never replaced by local data). */
object B2CatalogueParser {
    private fun str(v: Any?): String = (v as? String).orEmpty()
    private fun int(v: Any?): Int? = (v as? Number)?.toLong()?.takeIf { it in 0..Int.MAX_VALUE }?.toInt()

    @Suppress("UNCHECKED_CAST")
    private fun stringMap(v: Any?): Map<String, String> =
        (v as? Map<String, Any?>)?.mapNotNull { (k, value) -> (value as? String)?.let { k to it } }?.toMap().orEmpty()

    fun professional(id: String, data: Map<String, Any?>): B2Professional? {
        val nameFr = str(data["nameFr"]).ifBlank { return null }
        val serviceIds = (data["serviceIds"] as? List<*>)?.filterIsInstance<String>()?.toSet() ?: return null
        return B2Professional(
            id = id,
            nameFr = nameFr,
            nameAr = str(data["nameAr"]).ifBlank { nameFr },
            nameEn = str(data["nameEn"]).ifBlank { nameFr },
            active = data["active"] == true,
            serviceIds = serviceIds,
            weeklyCells = stringMap(data["weeklyCells"]).filterValues { B2Cells.isValid(it) },
            exceptions = stringMap(data["exceptions"]).filterValues { B2Cells.isValid(it) }
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun service(id: String, data: Map<String, Any?>): B2Service? {
        val nameFr = str(data["nameFr"]).ifBlank { return null }
        val duration = int(data["durationMinutes"])?.takeIf { it >= B2_CELL_MINUTES && it % B2_CELL_MINUTES == 0 } ?: return null
        val price = int(data["priceDzd"]) ?: return null
        val rituals = (data["rituals"] as? Map<String, Any?>).orEmpty().mapNotNull { (rid, raw) ->
            val r = raw as? Map<String, Any?> ?: return@mapNotNull null
            val bonus = int(r["bonusMinutes"])?.takeIf { it % B2_CELL_MINUTES == 0 } ?: return@mapNotNull null
            val add = int(r["netAddDzd"]) ?: return@mapNotNull null
            val rn = str(r["nameFr"]).ifBlank { rid }
            B2Ritual(rid, bonus, add, rn, str(r["nameAr"]).ifBlank { rn }, str(r["nameEn"]).ifBlank { rn })
        }.sortedBy { it.id }
        return B2Service(
            id = id,
            nameFr = nameFr,
            nameAr = str(data["nameAr"]).ifBlank { nameFr },
            nameEn = str(data["nameEn"]).ifBlank { nameFr },
            durationMinutes = duration,
            priceDzd = price,
            rituals = rituals
        )
    }
}

object B2Keys {
    fun agendaId(proId: String, date: B2Date): String = "${proId}_${date.iso}"

    /** Deterministic slot key checked by the rules: pro + date + HH-mm. */
    fun slotId(proId: String, date: B2Date, startMinutes: Int): String =
        "${proId}_${date.iso}_${B2Cells.minutesToTime(startMinutes).replace(':', '-')}"

    /**
     * B2 appointments are stored locally with their real ISO date as dateLabel; historical
     * (pre-B2) appointments use free localized labels such as "Sam 30 Nov".
     */
    fun isB2DateLabel(dateLabel: String): Boolean = B2Date.parse(dateLabel) != null
}

/** One concrete attempt: this professional, this day, these cells. */
data class B2BookingPlan(
    val establishmentId: String,
    val bookingId: String,
    val agendaId: String,
    val firstCell: Int,
    val cellCount: Int,
    /** Booking document fields, without createdAt / updatedAt (server timestamps added by the gateway). */
    val bookingFields: Map<String, Any>
)

data class B2ConfirmedBooking(
    val establishmentId: String,
    val bookingId: String,
    val ticketCode: String,
    val service: B2Service,
    val ritual: B2Ritual?,
    val professional: B2Professional,
    val date: B2Date,
    val startTime: String,
    val durationMinutes: Int,
    val priceDzd: Int,
    val notes: String
)

/** Result of one Firestore transaction. */
sealed interface B2CommitResult {
    data object Committed : B2CommitResult
    /** The cells were already taken when the transaction read the agenda. */
    data object SlotTaken : B2CommitResult
    /** Rejected by the security rules (PERMISSION_DENIED). */
    data object Denied : B2CommitResult
    /** No connection / timeout: nothing is known to be written. */
    data object Network : B2CommitResult
    /** The booking is not (or no longer) in a state that allows the operation. */
    data object NotApplicable : B2CommitResult
    data class Failure(val message: String) : B2CommitResult
}

/** Firestore access used by the engine; the real one is [FirestoreB2BookingGateway]. */
interface B2BookingGateway {
    val currentUid: String?
    suspend fun fetchCatalogue(establishmentId: String): B2Catalogue
    /** Current cells of the agenda, or null when the document does not exist yet (= all free). */
    suspend fun fetchAgendaCells(establishmentId: String, agendaId: String): String?
    /** Transaction: re-read the agenda, require the cells free, write booking + agenda (BOOK). */
    suspend fun commitBooking(plan: B2BookingPlan): B2CommitResult
    /** True when the booking document exists and belongs to the signed-in user. */
    suspend fun bookingExists(establishmentId: String, bookingId: String): Boolean
    /** Transaction: booking UPCOMING -> CANCELLED and its cells 1 -> 0 (RELEASE), together. */
    suspend fun commitCancellation(establishmentId: String, bookingId: String): B2CommitResult
    /** Transaction: booking UPCOMING -> COMPLETED; the agenda remains occupied. */
    suspend fun commitCompletion(establishmentId: String, bookingId: String): B2CommitResult
    /** Read the authoritative status after an ambiguous transaction result. */
    suspend fun fetchBookingStatus(establishmentId: String, bookingId: String): String?
}

sealed interface B2BookingOutcome {
    data class Confirmed(val booking: B2ConfirmedBooking) : B2BookingOutcome
    data object NotSignedIn : B2BookingOutcome
    /** Mode A: the chosen professional's cells were taken meanwhile. */
    data object SlotTaken : B2BookingOutcome
    /** Mode B: every eligible professional is busy, off or refused. */
    data object NoProfessionalAvailable : B2BookingOutcome
    data object Denied : B2BookingOutcome
    data object Network : B2BookingOutcome
    /** The selection itself is not bookable (outside hours, window, service not performed...). */
    data class Invalid(val reason: String) : B2BookingOutcome
    data class Failure(val message: String) : B2BookingOutcome
}

sealed interface B2CancelOutcome {
    data object Cancelled : B2CancelOutcome
    data object NotSignedIn : B2CancelOutcome
    data object Denied : B2CancelOutcome
    data object Network : B2CancelOutcome
    data object NotCancellable : B2CancelOutcome
    data class Failure(val message: String) : B2CancelOutcome
}

sealed interface B2CompleteOutcome {
    data object Completed : B2CompleteOutcome
    data object NotSignedIn : B2CompleteOutcome
    data object Denied : B2CompleteOutcome
    data object Network : B2CompleteOutcome
    data object NotCompletable : B2CompleteOutcome
    data class Failure(val message: String) : B2CompleteOutcome
}

data class B2BookingSelection(
    val catalogue: B2Catalogue,
    val serviceId: String,
    val ritualId: String?,
    val date: B2Date,
    val startMinutes: Int,
    val notes: String = ""
)

class B2BookingEngine(
    private val gateway: B2BookingGateway,
    private val newTicketCode: suspend () -> String,
    private val nowMillis: () -> Long = System::currentTimeMillis
) {
    val isSignedIn: Boolean get() = gateway.currentUid != null

    suspend fun loadCatalogue(establishmentId: String): B2Catalogue = gateway.fetchCatalogue(establishmentId)

    /** Bookable dates: today ... today + 30 days, Africa/Algiers. */
    fun bookableDates(): List<B2Date> {
        val today = B2LocalNow.at(nowMillis()).date
        return (0..B2_BOOKING_WINDOW_DAYS).map { today.plusDays(it.toLong()) }
    }

    /** Free start minutes of [pro] on [date] for [durationMinutes], from its real agenda. */
    fun freeStarts(pro: B2Professional, date: B2Date, durationMinutes: Int, agendaCells: String?): List<Int> {
        val now = B2LocalNow.at(nowMillis())
        if (date < now.date || date > now.date.plusDays(B2_BOOKING_WINDOW_DAYS.toLong())) return emptyList()
        val count = B2Cells.cellCount(durationMinutes)
        if (count <= 0) return emptyList()
        val working = pro.workingCells(date)
        val agenda = if (B2Cells.isValid(agendaCells)) agendaCells!! else B2Cells.ZEROS
        return (0..B2_CELLS_PER_DAY - count step B2_START_STEP_CELLS)
            .filter { first ->
                val start = first * B2_CELL_MINUTES
                (date > now.date || start > now.minuteOfDay) &&
                    B2Cells.allAre(working, first, count, '1') &&
                    B2Cells.allAre(agenda, first, count, '0')
            }
            .map { it * B2_CELL_MINUTES }
    }

    /** Availability of each professional (already filtered by the caller) on one date. */
    suspend fun availability(
        establishmentId: String,
        pros: List<B2Professional>,
        date: B2Date,
        durationMinutes: Int
    ): Map<String, List<Int>> = pros.associate { pro ->
        pro.id to freeStarts(pro, date, durationMinutes, gateway.fetchAgendaCells(establishmentId, B2Keys.agendaId(pro.id, date)))
    }

    /** Mode A: the user chose [professionalId]. */
    suspend fun bookWithProfessional(selection: B2BookingSelection, professionalId: String): B2BookingOutcome {
        val uid = gateway.currentUid ?: return B2BookingOutcome.NotSignedIn
        val pro = selection.catalogue.activeProfessionals.firstOrNull { it.id == professionalId }
            ?: return B2BookingOutcome.Invalid("professional not in this establishment")
        val ticket = newTicketCode()
        return when (val attempt = attempt(uid, ticket, selection, pro)) {
            is Attempt.Done -> B2BookingOutcome.Confirmed(attempt.booking)
            is Attempt.Rejected -> when (attempt.result) {
                B2CommitResult.SlotTaken -> B2BookingOutcome.SlotTaken
                B2CommitResult.Denied -> B2BookingOutcome.Denied
                else -> B2BookingOutcome.Failure(attempt.result.toString())
            }
            is Attempt.Unbookable -> B2BookingOutcome.Invalid(attempt.reason)
            Attempt.Network -> B2BookingOutcome.Network
            is Attempt.Error -> B2BookingOutcome.Failure(attempt.message)
        }
    }

    /**
     * Mode B: "first available professional". Tries every eligible professional in a stable order
     * and keeps the first booking Firestore actually accepts. A busy or refused professional is
     * skipped; a network error stops everything (nothing is shown as confirmed).
     */
    suspend fun bookFirstAvailable(selection: B2BookingSelection): B2BookingOutcome {
        val uid = gateway.currentUid ?: return B2BookingOutcome.NotSignedIn
        val candidates = selection.catalogue.eligibleProfessionals(selection.serviceId).sortedBy { it.id }
        if (candidates.isEmpty()) return B2BookingOutcome.NoProfessionalAvailable
        val ticket = newTicketCode()
        for (pro in candidates) {
            when (val attempt = attempt(uid, ticket, selection, pro)) {
                is Attempt.Done -> return B2BookingOutcome.Confirmed(attempt.booking)
                Attempt.Network -> return B2BookingOutcome.Network
                is Attempt.Error -> return B2BookingOutcome.Failure(attempt.message)
                is Attempt.Rejected, is Attempt.Unbookable -> Unit // next professional
            }
        }
        return B2BookingOutcome.NoProfessionalAvailable
    }

    suspend fun cancel(establishmentId: String, bookingId: String): B2CancelOutcome {
        if (gateway.currentUid == null) return B2CancelOutcome.NotSignedIn
        return when (val r = gateway.commitCancellation(establishmentId, bookingId)) {
            B2CommitResult.Committed -> B2CancelOutcome.Cancelled
            B2CommitResult.Denied -> B2CancelOutcome.Denied
            B2CommitResult.Network, B2CommitResult.NotApplicable ->
                if (runCatching { gateway.fetchBookingStatus(establishmentId, bookingId) }.getOrNull() == "CANCELLED") {
                    B2CancelOutcome.Cancelled
                } else if (r == B2CommitResult.Network) {
                    B2CancelOutcome.Network
                } else {
                    B2CancelOutcome.NotCancellable
                }
            B2CommitResult.SlotTaken -> B2CancelOutcome.NotCancellable
            is B2CommitResult.Failure -> B2CancelOutcome.Failure(r.message)
        }
    }

    /** Only the owning professional/admin may complete; Firestore rules remain authoritative. */
    suspend fun complete(establishmentId: String, bookingId: String): B2CompleteOutcome {
        if (gateway.currentUid == null) return B2CompleteOutcome.NotSignedIn
        return when (val r = gateway.commitCompletion(establishmentId, bookingId)) {
            B2CommitResult.Committed -> B2CompleteOutcome.Completed
            B2CommitResult.Denied -> B2CompleteOutcome.Denied
            B2CommitResult.Network, B2CommitResult.NotApplicable ->
                if (runCatching { gateway.fetchBookingStatus(establishmentId, bookingId) }.getOrNull() == "COMPLETED") {
                    B2CompleteOutcome.Completed
                } else if (r == B2CommitResult.Network) {
                    B2CompleteOutcome.Network
                } else {
                    B2CompleteOutcome.NotCompletable
                }
            B2CommitResult.SlotTaken -> B2CompleteOutcome.NotCompletable
            is B2CommitResult.Failure -> B2CompleteOutcome.Failure(r.message)
        }
    }

    private sealed interface Attempt {
        data class Done(val booking: B2ConfirmedBooking) : Attempt
        data class Rejected(val result: B2CommitResult) : Attempt
        data class Unbookable(val reason: String) : Attempt
        data object Network : Attempt
        data class Error(val message: String) : Attempt
    }

    private suspend fun attempt(uid: String, ticket: String, s: B2BookingSelection, pro: B2Professional): Attempt {
        val plan = when (val p = plan(uid, ticket, s, pro)) {
            is PlanResult.Ok -> p
            is PlanResult.Ko -> return Attempt.Unbookable(p.reason)
        }
        return when (val r = gateway.commitBooking(plan.plan)) {
            B2CommitResult.Committed -> Attempt.Done(plan.confirmed)
            B2CommitResult.Network ->
                // The commit may have reached the server before the connection dropped: check it.
                if (runCatching { gateway.bookingExists(s.catalogue.establishmentId, ticket) }.getOrDefault(false)) {
                    Attempt.Done(plan.confirmed)
                } else {
                    Attempt.Network
                }
            B2CommitResult.SlotTaken, B2CommitResult.Denied, B2CommitResult.NotApplicable -> Attempt.Rejected(r)
            is B2CommitResult.Failure -> Attempt.Error(r.message)
        }
    }

    private sealed interface PlanResult {
        data class Ok(val plan: B2BookingPlan, val confirmed: B2ConfirmedBooking) : PlanResult
        data class Ko(val reason: String) : PlanResult
    }

    private fun plan(uid: String, ticket: String, s: B2BookingSelection, pro: B2Professional): PlanResult {
        val service = s.catalogue.service(s.serviceId) ?: return PlanResult.Ko("unknown service")
        val ritual = if (s.ritualId == null) null else service.ritual(s.ritualId) ?: return PlanResult.Ko("unknown ritual")
        if (!pro.performs(service.id)) return PlanResult.Ko("professional does not perform this service")
        val duration = service.totalDuration(ritual)
        if (s.startMinutes % B2_CELL_MINUTES != 0) return PlanResult.Ko("start not on the 5-minute grid")
        val first = s.startMinutes / B2_CELL_MINUTES
        val count = B2Cells.cellCount(duration)
        if (!B2Cells.fits(first, count)) return PlanResult.Ko("outside the day")
        val now = B2LocalNow.at(nowMillis())
        if (s.date < now.date || s.date > now.date.plusDays(B2_BOOKING_WINDOW_DAYS.toLong()) ||
            (s.date == now.date && s.startMinutes <= now.minuteOfDay)
        ) return PlanResult.Ko("outside the booking window")
        if (!B2Cells.allAre(pro.workingCells(s.date), first, count, '1')) return PlanResult.Ko("outside working hours")

        val startTime = B2Cells.minutesToTime(s.startMinutes)
        val price = service.totalPrice(ritual)
        val notes = s.notes.trim().take(300)
        val fields = buildMap<String, Any> {
            put("customerUid", uid)
            put("ticketCode", ticket)
            put("serviceId", service.id)
            put("serviceNameFr", service.nameFr.take(120))
            put("professionalId", pro.id)
            put("slotDate", s.date.iso)
            put("startTime", startTime)
            put("durationMinutes", duration.toLong())
            put("slotId", B2Keys.slotId(pro.id, s.date, s.startMinutes))
            put("dateLabel", s.date.iso)
            put("timeSlot", startTime)
            put("priceDzd", price.toLong())
            put("status", "UPCOMING")
            if (notes.isNotEmpty()) put("notes", notes)
            if (ritual != null) put("ritualId", ritual.id)
        }
        val plan = B2BookingPlan(
            establishmentId = s.catalogue.establishmentId,
            bookingId = ticket,
            agendaId = B2Keys.agendaId(pro.id, s.date),
            firstCell = first,
            cellCount = count,
            bookingFields = fields
        )
        val confirmed = B2ConfirmedBooking(
            establishmentId = s.catalogue.establishmentId,
            bookingId = ticket,
            ticketCode = ticket,
            service = service,
            ritual = ritual,
            professional = pro,
            date = s.date,
            startTime = startTime,
            durationMinutes = duration,
            priceDzd = price,
            notes = notes
        )
        return PlanResult.Ok(plan, confirmed)
    }
}
