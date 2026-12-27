package com.example

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.BookingRequest
import com.example.data.CatalogProduct
import com.example.data.CatalogService
import com.example.data.CustomerAccessPolicy
import com.example.data.CustomerContact
import com.example.data.DeliveryMode
import com.example.data.InMemoryTestServerStore
import com.example.data.OrderLine
import com.example.data.OrderRequest
import com.example.data.PocketBaseTestServer
import com.example.data.Remote
import com.example.data.RequestProblem
import com.example.data.RequestStatus
import com.example.data.SalonInfo
import com.example.data.SalonKind
import com.example.data.SalonRequests
import com.example.data.ServerCatalog
import com.example.data.ServerSalon
import com.example.data.TestServerException
import com.example.data.TestServerResponse
import com.example.data.TestServerTransport
import com.example.data.UserPreferencesState
import com.example.ui.components.ServerProblemNotice
import com.example.ui.screens.ServerSalonOffer
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Locale

/**
 * Bookings and orders sent from the map or a salon's page to the salons of the test server.
 * The server's own checks (prices, who may change what) are tested by
 * server/pocketbase/tests/reservations_commandes_contract.mjs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SalonRequestsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val booking = BookingRequest("salon1", "svc_1", "2026-12-24", "10:30", "Amina", "0555 12 34 56", "Première visite")
    private val order = OrderRequest(
        salonId = "salon2",
        lines = listOf(OrderLine("prod_1", 2)),
        deliveryMode = DeliveryMode.LIVRAISON,
        wilayaCode = 27,
        commune = "Sidi Ali",
        address = "Cité 100 logements",
        customerName = "Amina",
        customerPhone = "0555123456"
    )

    // ---------- Who sees what ----------

    @Test
    fun detailsAndBuyingAreForCustomersWithAnAccount() {
        val guest = UserPreferencesState(isLoggedIn = false, hasRegisteredProfile = false)
        assertFalse(CustomerAccessPolicy.canSeeEstablishmentDetails(guest))
        assertFalse(CustomerAccessPolicy.canBookAndOrder(guest))
        assertTrue(CustomerAccessPolicy.canSeeEstablishmentDetails(guest.copy(isLoggedIn = true)))
        assertTrue(CustomerAccessPolicy.canBookAndOrder(guest.copy(hasRegisteredProfile = true)))
    }

    // ---------- What the app sends ----------

    @Test
    fun bookingPayload_carriesNoPriceStatusOrOwner() {
        val payload = SalonRequests.bookingPayload("u1", booking)
        assertEquals("u1", payload.getString("customer"))
        assertEquals("svc_1", payload.getString("serviceKey"))
        assertEquals("2026-12-24", payload.getString("day"))
        assertFalse(payload.has("priceDzd"))
        assertFalse(payload.has("status"))
        assertFalse(payload.has("owner"))
        assertFalse(payload.has("serviceName"))
    }

    @Test
    fun orderPayload_sendsOnlyKeysAndQuantities() {
        val payload = SalonRequests.orderPayload("u1", order)
        val item = payload.getJSONArray("items").getJSONObject(0)
        assertEquals(setOf("key", "qty"), item.keys().asSequence().toSet())
        assertEquals("LIVRAISON", payload.getString("deliveryMode"))
        assertFalse(payload.has("totalDzd"))
        assertFalse(payload.has("payment"))
        val pickup = SalonRequests.orderPayload("u1", order.copy(deliveryMode = DeliveryMode.RETRAIT))
        assertEquals("", pickup.getString("address"))
        assertEquals(0, pickup.getInt("wilayaCode"))
    }

    @Test
    fun problems_areFoundBeforeSending() {
        assertTrue(SalonRequests.problems(booking).isEmpty())
        assertEquals(listOf(RequestProblem.TIME), SalonRequests.problems(booking.copy(time = "")))
        assertEquals(listOf(RequestProblem.PHONE), SalonRequests.problems(booking.copy(customerPhone = "0555")))
        assertTrue(SalonRequests.problems(order).isEmpty())
        assertTrue(RequestProblem.ADDRESS in SalonRequests.problems(order.copy(address = "")))
        assertTrue(SalonRequests.problems(order.copy(deliveryMode = DeliveryMode.RETRAIT, address = "")).isEmpty())
        assertTrue(RequestProblem.EMPTY_CART in SalonRequests.problems(order.copy(lines = emptyList())))
        assertTrue(RequestProblem.QUANTITY in SalonRequests.problems(order.copy(lines = listOf(OrderLine("p", 21)))))
    }

    @Test
    fun bookingDays_startTomorrow_withIsoDatesInWesternDigits() {
        val saved = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("ar"))
        try {
            val today = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 31) }
            val days = SalonRequests.bookingDays("ar", count = 2, today = today)
            assertEquals("2027-01-01", days[0].first)
            assertEquals("2027-01-02", days[1].first)
            assertEquals("09:00", SalonRequests.timeSlots.first())
            assertEquals("18:30", SalonRequests.timeSlots.last())
        } finally {
            Locale.setDefault(saved)
        }
    }

    @Test
    fun quantities_areCappedAndPricedForTheEstimate() {
        val products = listOf(CatalogProduct("a", "Huile", "", "DZ", 2500, true), CatalogProduct("b", "Savon", "", "", 600, true))
        val quantities = mapOf("a" to 2, "b" to 0, "c" to 99)
        assertEquals(listOf(OrderLine("a", 2), OrderLine("c", 20)), SalonRequests.linesFrom(quantities))
        assertEquals(5000, SalonRequests.estimatedTotal(quantities, products))
    }

    @Test
    fun moves_matchTheServerRules() {
        val b = SalonRequests.parseBooking(JSONObject().put("id", "b1").put("status", "PENDING"))
        assertEquals(listOf(RequestStatus.CANCELLED), SalonRequests.customerMoves(b))
        assertEquals(listOf(RequestStatus.CONFIRMED, RequestStatus.DECLINED), SalonRequests.ownerMoves(b))
        val o = SalonRequests.parseOrder(JSONObject().put("id", "o1").put("status", "CONFIRMED"))
        assertTrue(SalonRequests.customerMoves(o).isEmpty())
        assertEquals(listOf(RequestStatus.DELIVERED, RequestStatus.CANCELLED), SalonRequests.ownerMoves(o))
    }

    // ---------- Talking to the server ----------

    private class Call(val method: String, val url: String, val body: String?)

    private class FakeTransport(private val answer: (Call) -> TestServerResponse) : TestServerTransport {
        val calls = mutableListOf<Call>()
        override fun execute(method: String, url: String, headers: Map<String, String>, body: String?, timeoutMs: Int): TestServerResponse {
            val call = Call(method, url, body)
            calls += call
            return answer(call)
        }
    }

    private val authOk = TestServerResponse(200, """{"token":"tok-1","record":{"id":"u1","email":"amina@example.dz","name":"Amina"}}""")

    private fun signedInServer(transport: FakeTransport) = runBlocking {
        PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined, retryDelaysMs = emptyList()).apply {
            setServer("192.168.1.15")
            assertTrue(signIn("amina@example.dz", "motdepasse-test").isSuccess)
        }
    }

    @Test
    fun sendBooking_readsWhatTheServerFilledIn() = runBlocking {
        val transport = FakeTransport { c ->
            when {
                c.url.endsWith("/auth-with-password") -> authOk
                c.method == "POST" && c.url.endsWith("/salonBookings/records") -> TestServerResponse(
                    200,
                    """{"id":"b1","salon":"salon1","salonName":"Salon Yasmine","customer":"u1","owner":"p1","serviceName":"Brushing","priceDzd":1500,"durationMinutes":45,"day":"2026-12-24","time":"10:30","status":"PENDING"}"""
                )
                else -> TestServerResponse(404, "{}")
            }
        }
        val server = signedInServer(transport)
        val sent = server.sendBooking(booking).getOrThrow()
        assertEquals(1500, sent.priceDzd)
        assertEquals("Brushing", sent.serviceName)
        assertEquals(RequestStatus.PENDING, sent.status)
        assertEquals("u1", JSONObject(transport.calls.last().body!!).getString("customer"))
    }

    @Test
    fun refusal_keepsTheServersExplanation() = runBlocking {
        val transport = FakeTransport { c ->
            if (c.url.endsWith("/auth-with-password")) authOk
            else TestServerResponse(400, """{"status":400,"message":"Ce salon ne prend pas de réservations en ce moment.","data":{}}""")
        }
        val server = signedInServer(transport)
        val error = server.sendBooking(booking).exceptionOrNull() as TestServerException
        assertEquals(400, error.httpStatus)
        assertEquals("Ce salon ne prend pas de réservations en ce moment.", error.serverMessage)
    }

    @Test
    fun lists_areFilteredOnTheAccount_andStatusChangesSendOnlyTheStatus() = runBlocking {
        val transport = FakeTransport { c ->
            when {
                c.url.endsWith("/auth-with-password") -> authOk
                c.method == "GET" && c.url.contains("/salonBookings/records") -> TestServerResponse(
                    200, """{"items":[{"id":"b1","status":"PENDING","customerName":"Amina","customerPhone":"0555123456"}]}"""
                )
                c.method == "GET" && c.url.contains("/salonOrders/records") -> TestServerResponse(
                    200, """{"items":[{"id":"o1","status":"PENDING","totalDzd":5600,"items":[{"key":"a","name":"Huile","priceDzd":2500,"qty":2}]}]}"""
                )
                c.method == "PATCH" -> TestServerResponse(200, """{"id":"b1","status":"CONFIRMED"}""")
                else -> TestServerResponse(404, "{}")
            }
        }
        val server = signedInServer(transport)
        val list = server.listRequests(asOwner = true).getOrThrow()
        assertEquals(1, list.bookings.size)
        assertEquals(5600, list.orders.single().totalDzd)
        assertEquals("Huile", list.orders.single().lines.single().name)
        assertEquals(2, SalonRequests.pendingCount(list))
        assertTrue(transport.calls.filter { it.method == "GET" }.all { java.net.URLDecoder.decode(it.url, "UTF-8").contains("owner=\"u1\"") })

        assertEquals(RequestStatus.CONFIRMED, server.setBookingStatus("b1", RequestStatus.CONFIRMED).getOrThrow().status)
        val patch = JSONObject(transport.calls.last { it.method == "PATCH" }.body!!)
        assertEquals(setOf("status"), patch.keys().asSequence().toSet())
    }

    @Test
    fun withoutAnAccount_nothingIsSent() = runBlocking {
        val transport = FakeTransport { TestServerResponse(200, "{}") }
        val server = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined).apply { setServer("192.168.1.15") }
        val error = server.sendOrder(order).exceptionOrNull()
        assertTrue(error is TestServerException && error.httpStatus == 401)
        assertTrue(transport.calls.none { it.method == "POST" })
        assertNull(server.state.value.user)
    }

    // ---------- On screen ----------

    private val salon = ServerSalon(
        id = "salon2",
        ownerId = "p2",
        info = SalonInfo(kind = SalonKind.PROFESSIONAL, name = "Salon Lina", wilayaCode = 27, bookingOpen = true)
    )
    private val catalog = ServerCatalog(
        ownerId = "p2",
        salon = salon,
        services = listOf(Remote("s1", CatalogService("svc_1", "Brushing", "تسريح", 45, 1500, true))),
        products = listOf(Remote("r1", CatalogProduct("prod_1", "Huile d'argan", "", "DZ", 2500, true)))
    )

    @Test
    fun offer_letsTheCustomerChooseProducts_thenSendsAnOrderPaidInCash() {
        var sent: OrderRequest? = null
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                ServerSalonOffer(
                    strings = AppStrings.forLang("fr"),
                    salon = salon,
                    catalog = catalog,
                    contact = CustomerContact("Amina", "0555123456", 27),
                    sending = false,
                    onSendBooking = { _, _ -> },
                    onSendOrder = { request, onSent -> sent = request; onSent() },
                    onOpenMyRequests = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("offer_order_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("offer_more_prod_1").performClick()
        composeTestRule.onNodeWithTag("offer_more_prod_1").performClick()
        composeTestRule.onNodeWithTag("offer_order_btn").assertIsEnabled().performClick()
        composeTestRule.onNodeWithTag("server_order_dialog").assertExists()
        composeTestRule.onNodeWithTag("order_send_btn").performClick()
        composeTestRule.waitForIdle()
        val order = sent!!
        assertEquals(listOf(OrderLine("prod_1", 2)), order.lines)
        assertEquals(DeliveryMode.RETRAIT, order.deliveryMode)
        composeTestRule.onNodeWithTag("server_order_dialog").assertDoesNotExist()
    }

    @Test
    fun bookingForm_asksForATimeBeforeSending() {
        var sent: BookingRequest? = null
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                ServerSalonOffer(
                    strings = AppStrings.forLang("fr"),
                    salon = salon,
                    catalog = catalog,
                    contact = CustomerContact("Amina", "0555123456", 27),
                    sending = false,
                    onSendBooking = { request, onSent -> sent = request; onSent() },
                    onSendOrder = { _, _ -> },
                    onOpenMyRequests = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("offer_book_svc_1").performClick()
        composeTestRule.onNodeWithTag("booking_send_btn").performClick()
        composeTestRule.onNodeWithTag("booking_problem").assertExists()
        assertNull(sent)
        composeTestRule.onNodeWithTag("booking_time_1030").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("booking_send_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("10:30", sent!!.time)
        assertEquals("svc_1", sent!!.serviceKey)
    }

    @Test
    fun bookingForm_keepsTheFormOpenAndShowsWhyNothingWasSent() {
        val sendError = mutableStateOf<String?>(null)
        var cleared = false
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                ServerSalonOffer(
                    strings = AppStrings.forLang("fr"),
                    salon = salon,
                    catalog = catalog,
                    contact = CustomerContact("Amina", "0555123456", 27),
                    sending = false,
                    // The server did not answer: the form stays open, onSent is never called.
                    onSendBooking = { _, _ -> sendError.value = "Le serveur ne répond pas. Rien n'a été envoyé." },
                    onSendOrder = { _, _ -> },
                    onOpenMyRequests = {},
                    sendError = sendError.value,
                    onClearSendError = { cleared = true; sendError.value = null }
                )
            }
        }
        composeTestRule.onNodeWithTag("offer_book_svc_1").performClick()
        composeTestRule.onNodeWithTag("booking_time_1030").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("booking_send_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("server_booking_dialog").assertExists()
        composeTestRule.onNodeWithTag("booking_send_error").assertExists()
        composeTestRule.onNodeWithTag("booking_close_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(cleared)
    }

    @Test
    fun serverProblemNotice_offersRetryRightUnderTheMessage() {
        var retried = 0
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                ServerProblemNotice(strings = AppStrings.forLang("fr"), onRetry = { retried++ })
            }
        }
        composeTestRule.onNodeWithTag("server_problem_notice").assertExists()
        composeTestRule.onNodeWithTag("server_problem_retry").assertIsEnabled().performClick()
        assertEquals(1, retried)
    }
}
