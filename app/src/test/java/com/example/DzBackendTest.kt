package com.example

import com.example.data.AppointmentDraft
import com.example.data.BeautizyCatalog
import com.example.data.DzBackendConfig
import com.example.data.DzBackendNotConfiguredException
import com.example.data.DzManagedUser
import com.example.data.DzSalonInput
import com.example.data.DzServerException
import com.example.data.DzUser
import com.example.data.HttpResponse
import com.example.data.HttpTransport
import com.example.data.InMemorySessionStore
import com.example.data.LocalOnlyBackend
import com.example.data.PocketBaseBackend
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.URLDecoder

/** Le client du serveur BEAUTIZY (hébergé en Algérie) et le mode local. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DzBackendTest {

    private data class Call(val method: String, val url: String, val headers: Map<String, String>, val body: String?)

    private class FakeTransport(private val handler: (Call) -> HttpResponse) : HttpTransport {
        val calls = mutableListOf<Call>()
        override fun execute(
            method: String,
            url: String,
            headers: Map<String, String>,
            body: String?,
            timeoutMs: Int
        ): HttpResponse {
            val call = Call(method, url, headers, body)
            calls += call
            return handler(call)
        }
    }

    private val base = "https://api.beautizy.test"

    private fun authJson(token: String = "tok-1") = JSONObject()
        .put("token", token)
        .put("record", JSONObject().put("id", "u1").put("email", "amira@beautizy.dz").put("name", "Amira"))
        .toString()

    private fun draft() = AppointmentDraft(
        ticketCode = "VRO-2001",
        establishmentId = "maison-vero-oran",
        establishmentNameFr = "Maison Vero",
        establishmentNameAr = "ميزون فيرو",
        establishmentNameEn = "Maison Vero",
        serviceId = "srv1",
        serviceNameFr = "Brushing",
        serviceNameAr = "تصفيف",
        serviceNameEn = "Blow-dry",
        stylistNameFr = "Lina",
        stylistNameAr = "لينا",
        dateLabel = "Samedi 19",
        timeSlot = "10:00",
        priceDzd = 2500,
        notes = ""
    )

    // ---------- Adresse du serveur ----------

    @Test
    fun serverUrl_acceptsHttpsOnly() {
        assertEquals("https://api.exemple.dz", DzBackendConfig.normalizeServerUrl(" https://api.exemple.dz/ "))
        assertEquals("https://api.exemple.dz/pb", DzBackendConfig.normalizeServerUrl("https://api.exemple.dz/pb"))
        assertNull(DzBackendConfig.normalizeServerUrl(""))
        assertNull(DzBackendConfig.normalizeServerUrl(null))
        assertNull(DzBackendConfig.normalizeServerUrl("http://api.exemple.dz"))
        assertNull(DzBackendConfig.normalizeServerUrl("ftp://api.exemple.dz"))
        assertNull(DzBackendConfig.normalizeServerUrl("https://user:pw@api.exemple.dz"))
        assertNull(DzBackendConfig.normalizeServerUrl("https://api.exemple.dz/?x=1"))
        assertNull(DzBackendConfig.normalizeServerUrl("https://api.exemple.dz/#a"))
        assertNull(DzBackendConfig.normalizeServerUrl("https://"))
    }

    @Test
    fun defaultBuild_isLocalMode() {
        // Sans -Pbeautizy.backendUrl, l'app ne se connecte à aucun serveur.
        assertEquals("", BuildConfig.DZ_BACKEND_URL)
        assertNull(DzBackendConfig.normalizeServerUrl(BuildConfig.DZ_BACKEND_URL))
    }

    // ---------- Mode local ----------

    @Test
    fun localMode_refusesSignInAndWrites_andServesCatalog() = runBlocking {
        val local = LocalOnlyBackend()
        assertFalse(local.isServerMode)
        assertNull(local.serverUrl)
        assertTrue(local.signIn("a@b.dz", "12345678").exceptionOrNull() is DzBackendNotConfiguredException)
        assertTrue(local.signUp("a@b.dz", "12345678", "A").exceptionOrNull() is DzBackendNotConfiguredException)
        assertTrue(local.createAppointment(draft()).isFailure)
        assertTrue(local.addFavorite(BeautizyCatalog.establishments.first()).isFailure)
        assertNull(local.currentUser.value)
        assertTrue(local.observeEstablishments(null, null).first().isNotEmpty())
        assertTrue(local.observeAppointments("u1").first().isEmpty())
        assertTrue(local.observeFavorites("u1").first().isEmpty())
    }

    // ---------- Serveur ----------

    @Test
    fun signIn_postsCredentials_andStoresSession() = runBlocking {
        val transport = FakeTransport { HttpResponse(200, authJson()) }
        val store = InMemorySessionStore()
        val backend = PocketBaseBackend(base, store, transport = transport)

        val user = backend.signIn(" amira@beautizy.dz ", "secret-123").getOrThrow()

        assertEquals(DzUser("u1", "amira@beautizy.dz", "Amira"), user)
        val call = transport.calls.single()
        assertEquals("POST", call.method)
        assertEquals("$base/api/collections/users/auth-with-password", call.url)
        assertFalse(call.headers.containsKey("Authorization"))
        val body = JSONObject(call.body!!)
        assertEquals("amira@beautizy.dz", body.getString("identity"))
        assertEquals("secret-123", body.getString("password"))
        assertEquals("tok-1", store.load()!!.first)
        assertEquals(user, backend.currentUser.value)
    }

    @Test
    fun savedSession_isRestored_andSignOutClearsIt() = runBlocking {
        val store = InMemorySessionStore().apply { save("tok-9", DzUser("u9", "x@y.dz", "X")) }
        val backend = PocketBaseBackend(base, store, transport = FakeTransport { HttpResponse(500, "") })
        assertEquals("u9", backend.currentUser.value?.id)
        backend.signOut()
        assertNull(backend.currentUser.value)
        assertNull(store.load())
    }

    @Test
    fun signUp_createsAccount_thenSignsIn() = runBlocking {
        val transport = FakeTransport { call ->
            if (call.url.endsWith("/users/records")) HttpResponse(200, "{\"id\":\"u1\"}") else HttpResponse(200, authJson())
        }
        val backend = PocketBaseBackend(base, InMemorySessionStore(), transport = transport)
        backend.signUp("amira@beautizy.dz", "secret-123", "Amira").getOrThrow()
        assertEquals(2, transport.calls.size)
        val create = JSONObject(transport.calls[0].body!!)
        assertEquals("secret-123", create.getString("passwordConfirm"))
        assertEquals("Amira", create.getString("name"))
        assertTrue(transport.calls[1].url.endsWith("/auth-with-password"))
    }

    @Test
    fun wrongPassword_returnsServerError() = runBlocking {
        val transport = FakeTransport { HttpResponse(400, "{\"message\":\"Failed to authenticate.\"}") }
        val backend = PocketBaseBackend(base, InMemorySessionStore(), transport = transport)
        val error = backend.signIn("a@b.dz", "bad").exceptionOrNull()
        assertTrue(error is DzServerException)
        assertEquals(400, (error as DzServerException).httpStatus)
        assertEquals("Failed to authenticate.", error.message)
        assertNull(backend.currentUser.value)
    }

    @Test
    fun createAppointment_sendsTokenAndOwner() = runBlocking {
        val store = InMemorySessionStore().apply { save("tok-1", DzUser("u1", "a@b.dz", "A")) }
        val transport = FakeTransport { HttpResponse(200, "{\"id\":\"ap1\"}") }
        val backend = PocketBaseBackend(base, store, transport = transport)

        val id = backend.createAppointment(draft()).getOrThrow()

        assertEquals("ap1", id)
        val call = transport.calls.single()
        assertEquals("$base/api/collections/appointments/records", call.url)
        assertEquals("tok-1", call.headers["Authorization"])
        val body = JSONObject(call.body!!)
        assertEquals("u1", body.getString("user"))
        assertEquals("UPCOMING", body.getString("status"))
        assertEquals(2500L, body.getLong("priceDzd"))
    }

    @Test
    fun writesWithoutSession_failWithoutNetwork() = runBlocking {
        val transport = FakeTransport { HttpResponse(200, "{}") }
        val backend = PocketBaseBackend(base, InMemorySessionStore(), transport = transport)
        assertTrue(backend.createAppointment(draft()).isFailure)
        assertTrue(backend.cancelAppointment("ap1").isFailure)
        assertTrue(backend.removeFavorite("s1").isFailure)
        assertTrue(transport.calls.isEmpty())
    }

    @Test
    fun cancelAppointment_patchesStatusOnly() = runBlocking {
        val store = InMemorySessionStore().apply { save("tok-1", DzUser("u1", "a@b.dz", "A")) }
        val transport = FakeTransport { HttpResponse(200, "{\"id\":\"ap1\"}") }
        val backend = PocketBaseBackend(base, store, transport = transport)
        backend.cancelAppointment("ap 1").getOrThrow()
        val call = transport.calls.single()
        assertEquals("PATCH", call.method)
        assertEquals("$base/api/collections/appointments/records/ap%201", call.url)
        val body = JSONObject(call.body!!)
        assertEquals(listOf("status"), body.keys().asSequence().toList())
        assertEquals("CANCELLED", body.getString("status"))
    }

    @Test
    fun expiredToken_clearsSession() = runBlocking {
        val store = InMemorySessionStore().apply { save("old", DzUser("u1", "a@b.dz", "A")) }
        val transport = FakeTransport { HttpResponse(401, "{\"message\":\"unauthorized\"}") }
        val backend = PocketBaseBackend(base, store, transport = transport)
        assertTrue(backend.cancelAppointment("ap1").isFailure)
        assertNull(backend.currentUser.value)
        assertNull(store.load())
    }

    @Test
    fun removeFavorite_filtersByUserAndSalon_thenDeletes() = runBlocking {
        val store = InMemorySessionStore().apply { save("tok-1", DzUser("u1", "a@b.dz", "A")) }
        val transport = FakeTransport { call ->
            if (call.method == "GET") HttpResponse(200, "{\"items\":[{\"id\":\"f1\"}]}") else HttpResponse(204, "")
        }
        val backend = PocketBaseBackend(base, store, transport = transport)
        backend.removeFavorite("salon\"x").getOrThrow()
        val get = transport.calls[0]
        val filter = URLDecoder.decode(get.url.substringAfter("filter=").substringBefore("&"), "UTF-8")
        assertEquals("user=\"u1\" && establishmentId=\"salon\\\"x\"", filter)
        assertEquals("DELETE", transport.calls[1].method)
        assertTrue(transport.calls[1].url.endsWith("/favorites/records/f1"))
    }

    @Test
    fun quote_escapesQuotesAndBackslashes() {
        assertEquals("\"a\\\"b\\\\c\"", PocketBaseBackend.quote("a\"b\\c"))
    }

    @Test
    fun establishments_parsedFromServer_orCatalogWhenEmpty() = runBlocking {
        val record = JSONObject()
            .put("id", "rec1").put("slug", "salon-tlemcen")
            .put("nameFr", "Salon Tlemcen").put("nameAr", "صالون تلمسان").put("nameEn", "Tlemcen Salon")
            .put("wilayaCode", 13).put("categoryIds", org.json.JSONArray().put("hair"))
            .put("rating", 4.7).put("reviewCount", 12).put("startingPriceDzd", 1500)
        val full = FakeTransport { HttpResponse(200, JSONObject().put("items", org.json.JSONArray().put(record)).toString()) }
        val list = PocketBaseBackend(base, InMemorySessionStore(), transport = full).observeEstablishments(13, null).first()
        assertEquals(1, list.size)
        assertEquals("salon-tlemcen", list.single().id)
        assertEquals(13, list.single().wilayaCode)
        assertFalse(full.calls.single().headers.containsKey("Authorization"))

        val empty = FakeTransport { HttpResponse(200, "{\"items\":[]}") }
        val fallback = PocketBaseBackend(base, InMemorySessionStore(), transport = empty).observeEstablishments(null, null).first()
        assertTrue(fallback.isNotEmpty())
    }

    @Test
    fun parseDate_readsPocketBaseFormat() {
        assertEquals(0L, PocketBaseBackend.parseDateMillis("1970-01-01 00:00:00.000Z"))
        assertNull(PocketBaseBackend.parseDateMillis("pas une date"))
        assertNull(PocketBaseBackend.parseDateMillis(null))
    }

    // ---------- Administration ----------

    private fun adminBackend(handler: (Call) -> HttpResponse): Pair<PocketBaseBackend, FakeTransport> {
        val store = InMemorySessionStore().apply { save("tok-admin", DzUser("adm", "", "Admin", approvedRoles = listOf("ADMIN"))) }
        val transport = FakeTransport(handler)
        return PocketBaseBackend(base, store, transport = transport) to transport
    }

    @Test
    fun accountRequests_areListedWithFilter_andNeverExposeEmail() = runBlocking {
        val (backend, transport) = adminBackend {
            HttpResponse(200, """{"items":[{"id":"u7","name":"Salon Yasmine","email":"y@x.dz","requestedRole":"PROFESSIONAL","approvedRoles":[],"created":"2026-12-12 10:00:00.000Z"}]}""")
        }
        val list = backend.listAccountRequests().getOrThrow()
        assertEquals(1, list.size)
        assertEquals("PROFESSIONAL", list[0].requestedRole)
        assertEquals("2026-12-12", list[0].createdLabel)
        val url = URLDecoder.decode(transport.calls.single().url, "UTF-8")
        assertTrue(url.contains("filter=requestedRole != \"\""))
        assertEquals("tok-admin", transport.calls.single().headers["Authorization"])
    }

    @Test
    fun approvingRequest_grantsOnlyTheRequestedRole_andClearsRequest() = runBlocking {
        val (backend, transport) = adminBackend { HttpResponse(200, "{}") }
        val user = DzManagedUser("u7", "Shop", "MERCHANT", listOf("PROFESSIONAL", "ADMIN"), "2026-12-12")
        backend.decideAccountRequest(user, approve = true).getOrThrow()
        val call = transport.calls.single()
        assertEquals("PATCH", call.method)
        assertEquals("$base/api/collections/users/records/u7", call.url)
        val body = JSONObject(call.body!!)
        assertEquals("", body.getString("requestedRole"))
        val roles = body.getJSONArray("approvedRoles")
        assertEquals(listOf("PROFESSIONAL", "MERCHANT"), (0 until roles.length()).map { roles.getString(it) })
    }

    @Test
    fun refusingRequest_onlyClearsRequest() = runBlocking {
        val (backend, transport) = adminBackend { HttpResponse(200, "{}") }
        backend.decideAccountRequest(DzManagedUser("u7", "Pro", "PROFESSIONAL", emptyList(), ""), approve = false).getOrThrow()
        val body = JSONObject(transport.calls.single().body!!)
        assertEquals("", body.getString("requestedRole"))
        assertFalse(body.has("approvedRoles"))
    }

    @Test
    fun addingSalon_validatesInput_beforeAnyNetworkCall() = runBlocking {
        val (backend, transport) = adminBackend { HttpResponse(200, """{"id":"r1","slug":"s","nameFr":"N","wilayaCode":16}""") }
        val bad = DzSalonInput("", "", 16, "", "", "", "cat_coiffure")
        assertTrue(backend.addServerSalon(bad).isFailure)
        assertTrue(backend.addServerSalon(bad.copy(nameFr = "Salon", wilayaCode = 99)).isFailure)
        assertTrue(transport.calls.isEmpty())

        val salon = backend.addServerSalon(
            DzSalonInput("Salon Élégance Oran", "", 31, "Oran", "Rue Larbi Ben M'hidi", "", "cat_coiffure")
        ).getOrThrow()
        assertEquals("r1", salon.recordId)
        val body = JSONObject(transport.calls.single().body!!)
        assertTrue(body.getString("slug").startsWith("salon-elegance-oran-"))
        assertEquals(31, body.getInt("wilayaCode"))
    }

    @Test
    fun adminCalls_needASession_andLocalModeRefuses() = runBlocking {
        val transport = FakeTransport { HttpResponse(200, "{}") }
        val backend = PocketBaseBackend(base, InMemorySessionStore(), transport = transport)
        assertTrue(backend.listAccountRequests().isFailure)
        assertTrue(backend.deleteServerSalon("r1").isFailure)
        assertTrue(transport.calls.isEmpty())
        assertTrue(LocalOnlyBackend().listAccountRequests().exceptionOrNull() is DzBackendNotConfiguredException)
    }
}
