package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

/**
 * Bookings and orders that a registered customer sends to a salon or shop of the test server, and
 * that the professional confirms or declines (server/pocketbase/pb_migrations/1766600000_…).
 *
 * The app sends only identifiers: the server fills in the service name, the prices and the total
 * from what the professional published. Payment is always cash, at the salon, on pick-up or on
 * delivery: nothing is paid in the app.
 */
enum class RequestStatus(val code: String) {
    PENDING("PENDING"),
    CONFIRMED("CONFIRMED"),
    DECLINED("DECLINED"),
    CANCELLED("CANCELLED"),
    DELIVERED("DELIVERED"),
    /** The customer came to the appointment (a stamp on her loyalty card when the salon has one). */
    DONE("DONE");

    companion object {
        fun fromCode(code: String?): RequestStatus = entries.find { it.code == code } ?: PENDING
    }
}

enum class DeliveryMode(val code: String) {
    /** Picked up at the shop, paid there. */
    RETRAIT("RETRAIT"),
    /** Delivered to the customer, paid in cash to the delivery person. */
    LIVRAISON("LIVRAISON");

    companion object {
        fun fromCode(code: String?): DeliveryMode = entries.find { it.code == code } ?: RETRAIT
    }
}

/** What the customer fills in before sending a booking. */
data class BookingRequest(
    val salonId: String,
    val serviceKey: String,
    /** "yyyy-MM-dd". */
    val day: String,
    /** "HH:mm". */
    val time: String,
    val customerName: String,
    val customerPhone: String,
    val notes: String = ""
)

data class OrderLine(val key: String, val qty: Int)

/** What the customer fills in before sending an order. */
data class OrderRequest(
    val salonId: String,
    val lines: List<OrderLine>,
    val deliveryMode: DeliveryMode,
    val wilayaCode: Int,
    val commune: String,
    val address: String,
    val customerName: String,
    val customerPhone: String,
    val notes: String = ""
)

data class ServerBooking(
    val id: String,
    val salonId: String,
    val salonName: String,
    val customerId: String,
    val ownerId: String,
    val customerName: String,
    val customerPhone: String,
    val serviceName: String,
    val durationMinutes: Int,
    val priceDzd: Int,
    val day: String,
    val time: String,
    val notes: String,
    val status: RequestStatus,
    val createdAtMillis: Long
)

data class ServerOrderLine(val key: String, val name: String, val nameAr: String, val priceDzd: Int, val qty: Int)

data class ServerOrder(
    val id: String,
    val salonId: String,
    val salonName: String,
    val customerId: String,
    val ownerId: String,
    val customerName: String,
    val customerPhone: String,
    val lines: List<ServerOrderLine>,
    val totalDzd: Int,
    val deliveryMode: DeliveryMode,
    val wilayaCode: Int,
    val commune: String,
    val address: String,
    val notes: String,
    val status: RequestStatus,
    val createdAtMillis: Long
)

/** The bookings and orders of one account, as customer or as the salon's owner. */
data class SalonRequestsList(
    val bookings: List<ServerBooking> = emptyList(),
    val orders: List<ServerOrder> = emptyList()
)

/** Why a booking or an order cannot be sent yet (checked on the phone before sending). */
enum class RequestProblem { NAME, PHONE, DAY, TIME, EMPTY_CART, QUANTITY, ADDRESS, WILAYA }

object SalonRequests {
    const val MAX_QTY = 20
    const val MAX_LINES = 20
    const val BOOKING_DAYS = 14
    const val NOTES_MAX = 300

    private val DAY = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val TIME = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    /** "yyyy-MM-dd" of a day, as the server stores it. */
    fun isoDay(calendar: Calendar): String =
        String.format(
            Locale.US,
            "%04d-%02d-%02d",
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        )

    /** The days offered for a booking, from tomorrow: (iso day, label in the chosen language). */
    fun bookingDays(
        langCode: String,
        count: Int = BOOKING_DAYS,
        today: Calendar = Calendar.getInstance()
    ): List<Pair<String, String>> {
        val day = today.clone() as Calendar
        return List(count.coerceAtLeast(1)) {
            day.add(Calendar.DAY_OF_MONTH, 1)
            isoDay(day) to BookingDates.label(langCode, day)
        }
    }

    /** Times offered, every 30 minutes from 9:00 to 18:30. The salon confirms or proposes another time. */
    val timeSlots: List<String> = (9..18).flatMap { h ->
        listOf(String.format(Locale.US, "%02d:00", h), String.format(Locale.US, "%02d:30", h))
    }

    fun digits(phone: String): Int = phone.count { it.isDigit() }

    fun problems(request: BookingRequest): List<RequestProblem> = buildList {
        if (request.customerName.trim().length < 2) add(RequestProblem.NAME)
        if (digits(request.customerPhone) < 9) add(RequestProblem.PHONE)
        if (!DAY.matches(request.day)) add(RequestProblem.DAY)
        if (!TIME.matches(request.time)) add(RequestProblem.TIME)
    }

    fun problems(request: OrderRequest): List<RequestProblem> = buildList {
        if (request.lines.isEmpty()) add(RequestProblem.EMPTY_CART)
        if (request.lines.size > MAX_LINES || request.lines.any { it.qty !in 1..MAX_QTY }) add(RequestProblem.QUANTITY)
        if (request.deliveryMode == DeliveryMode.LIVRAISON) {
            if (request.wilayaCode !in 1..69) add(RequestProblem.WILAYA)
            if (request.address.trim().length < 5) add(RequestProblem.ADDRESS)
        }
        if (request.customerName.trim().length < 2) add(RequestProblem.NAME)
        if (digits(request.customerPhone) < 9) add(RequestProblem.PHONE)
    }

    /** The order's lines with a quantity, at most [MAX_QTY] each. */
    fun linesFrom(quantities: Map<String, Int>): List<OrderLine> =
        quantities.filter { it.value > 0 }.map { (key, qty) -> OrderLine(key, qty.coerceAtMost(MAX_QTY)) }

    /** Estimated total shown before sending; the server computes the real one from its prices. */
    fun estimatedTotal(quantities: Map<String, Int>, products: List<CatalogProduct>): Int =
        products.sumOf { p -> p.salePriceDzd * (quantities[p.localKey] ?: 0).coerceIn(0, MAX_QTY) }

    // ---------- What the app sends ----------

    /** Only identifiers and what the customer typed: no price, no status, no owner. */
    fun bookingPayload(customerId: String, request: BookingRequest): JSONObject = JSONObject()
        .put("customer", customerId)
        .put("salon", request.salonId)
        .put("serviceKey", request.serviceKey)
        .put("day", request.day)
        .put("time", request.time)
        .put("customerName", request.customerName.trim().take(80))
        .put("customerPhone", request.customerPhone.trim().take(40))
        .put("notes", request.notes.trim().take(NOTES_MAX))

    fun orderPayload(customerId: String, request: OrderRequest): JSONObject {
        val delivery = request.deliveryMode == DeliveryMode.LIVRAISON
        return JSONObject()
            .put("customer", customerId)
            .put("salon", request.salonId)
            .put(
                "items",
                JSONArray().apply {
                    request.lines.forEach { put(JSONObject().put("key", it.key).put("qty", it.qty)) }
                }
            )
            .put("deliveryMode", request.deliveryMode.code)
            .put("wilayaCode", if (delivery) request.wilayaCode else 0)
            .put("commune", if (delivery) request.commune.trim().take(80) else "")
            .put("address", if (delivery) request.address.trim().take(240) else "")
            .put("customerName", request.customerName.trim().take(80))
            .put("customerPhone", request.customerPhone.trim().take(40))
            .put("notes", request.notes.trim().take(NOTES_MAX))
    }

    // ---------- What the server answers ----------

    fun parseBooking(o: JSONObject): ServerBooking = ServerBooking(
        id = o.optString("id"),
        salonId = o.optString("salon"),
        salonName = o.optString("salonName"),
        customerId = o.optString("customer"),
        ownerId = o.optString("owner"),
        customerName = o.optString("customerName"),
        customerPhone = o.optString("customerPhone"),
        serviceName = o.optString("serviceName"),
        durationMinutes = o.optInt("durationMinutes"),
        priceDzd = o.optInt("priceDzd"),
        day = o.optString("day"),
        time = o.optString("time"),
        notes = o.optString("notes"),
        status = RequestStatus.fromCode(o.optString("status")),
        createdAtMillis = PocketBaseTestServer.parseDate(o.optString("created"))
    )

    fun parseOrder(o: JSONObject): ServerOrder {
        val items = o.optJSONArray("items") ?: JSONArray()
        val lines = (0 until items.length()).mapNotNull { i ->
            val line = items.optJSONObject(i) ?: return@mapNotNull null
            ServerOrderLine(
                key = line.optString("key"),
                name = line.optString("name"),
                nameAr = line.optString("nameAr"),
                priceDzd = line.optInt("priceDzd"),
                qty = line.optInt("qty")
            )
        }
        return ServerOrder(
            id = o.optString("id"),
            salonId = o.optString("salon"),
            salonName = o.optString("salonName"),
            customerId = o.optString("customer"),
            ownerId = o.optString("owner"),
            customerName = o.optString("customerName"),
            customerPhone = o.optString("customerPhone"),
            lines = lines,
            totalDzd = o.optInt("totalDzd"),
            deliveryMode = DeliveryMode.fromCode(o.optString("deliveryMode")),
            wilayaCode = o.optInt("wilayaCode"),
            commune = o.optString("commune"),
            address = o.optString("address"),
            notes = o.optString("notes"),
            status = RequestStatus.fromCode(o.optString("status")),
            createdAtMillis = PocketBaseTestServer.parseDate(o.optString("created"))
        )
    }

    // ---------- Who may change what (the server checks the same) ----------

    fun customerMoves(booking: ServerBooking): List<RequestStatus> = when (booking.status) {
        RequestStatus.PENDING, RequestStatus.CONFIRMED -> listOf(RequestStatus.CANCELLED)
        else -> emptyList()
    }

    /** [today] "yyyy-MM-dd": a visit can be marked done on the day of the appointment or after. */
    fun ownerMoves(booking: ServerBooking, today: String = isoDay(Calendar.getInstance())): List<RequestStatus> =
        when (booking.status) {
            RequestStatus.PENDING -> listOf(RequestStatus.CONFIRMED, RequestStatus.DECLINED)
            RequestStatus.CONFIRMED ->
                if (booking.day.isNotEmpty() && booking.day <= today) listOf(RequestStatus.DONE, RequestStatus.CANCELLED)
                else listOf(RequestStatus.CANCELLED)
            else -> emptyList()
        }

    fun customerMoves(order: ServerOrder): List<RequestStatus> = when (order.status) {
        RequestStatus.PENDING -> listOf(RequestStatus.CANCELLED)
        else -> emptyList()
    }

    fun ownerMoves(order: ServerOrder): List<RequestStatus> = when (order.status) {
        RequestStatus.PENDING -> listOf(RequestStatus.CONFIRMED, RequestStatus.DECLINED)
        RequestStatus.CONFIRMED -> listOf(RequestStatus.DELIVERED, RequestStatus.CANCELLED)
        else -> emptyList()
    }

    /** Requests waiting for the salon's answer, shown as a count on its card. */
    fun pendingCount(list: SalonRequestsList): Int =
        list.bookings.count { it.status == RequestStatus.PENDING } + list.orders.count { it.status == RequestStatus.PENDING }
}

/** The customer's name, phone and wilaya, used to fill in a booking or an order. */
data class CustomerContact(val name: String = "", val phone: String = "", val wilayaCode: Int = 0)

/** A list of bookings and orders on screen. [signedIn] is false without a test-server account. */
data class SalonRequestsUiState(
    val loading: Boolean = false,
    val failed: Boolean = false,
    val signedIn: Boolean = true,
    val list: SalonRequestsList = SalonRequestsList()
)

/** The services and products of the salon selected on the map (signed-in customers only). */
data class SalonOfferUiState(
    val salonId: String,
    val loading: Boolean = true,
    val failed: Boolean = false,
    val catalog: ServerCatalog? = null
)
