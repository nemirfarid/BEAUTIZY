package com.example

import com.example.data.BusinessRole
import com.example.data.InMemoryTestServerStore
import com.example.data.PocketBaseTestServer
import com.example.data.ProActivityType
import com.example.data.ProApplicationDraft
import com.example.data.ProApplicationStatus
import com.example.data.TestServerAddress
import com.example.data.TestServerException
import com.example.data.TestServerResponse
import com.example.data.TestServerTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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

/**
 * Test server for professional sign-up (test builds only): address checks, what the app sends,
 * and how it reads the server's answers. The server's own rules are checked separately by
 * server/pocketbase/tests/pro_applications_contract.mjs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TestServerTest {

    private val validDraft = ProApplicationDraft(
        requestedRole = BusinessRole.PROFESSIONAL,
        activityType = ProActivityType.HAIR_SALON,
        businessName = "Salon Yasmine",
        contactName = "Yasmine B.",
        phone = "0555123456",
        wilayaCode = 31,
        communeCode = "3101",
        address = "12 rue Larbi Ben M'hidi"
    )

    private class Call(val method: String, val url: String, val headers: Map<String, String>, val body: String?)

    /** Answers each call with the first matching rule; records every call. */
    private class FakeTransport(private val rules: List<Pair<(Call) -> Boolean, TestServerResponse>>) : TestServerTransport {
        val calls = mutableListOf<Call>()
        override fun execute(method: String, url: String, headers: Map<String, String>, body: String?, timeoutMs: Int): TestServerResponse {
            val call = Call(method, url, headers, body)
            calls += call
            return rules.firstOrNull { it.first(call) }?.second ?: TestServerResponse(404, "{}")
        }

        /** Files whose start [readStart] returns; any other file is missing. */
        val fileStarts = mutableMapOf<String, ByteArray>()
        val readStarts = mutableListOf<Pair<String, Int>>()
        override fun readStart(url: String, timeoutMs: Int, bytes: Int): ByteArray? {
            readStarts += url to bytes
            return fileStarts[url]?.let { it.copyOf(minOf(bytes, it.size)) }
        }
    }

    private val authOk = TestServerResponse(
        200,
        """{"token":"tok-1","record":{"id":"u1","email":"yasmine@example.dz","name":"Yasmine"}}"""
    )

    private fun server(transport: FakeTransport) =
        PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined).apply {
            setServer("192.168.1.15")
        }

    // ---------- Address ----------

    @Test
    fun address_defaultsToHttpAndPort8090_forTheHomeNetwork() {
        assertEquals("http://192.168.1.15:8090", TestServerAddress.normalize("192.168.1.15"))
        assertEquals("http://192.168.1.15:8090", TestServerAddress.normalize(" http://192.168.1.15:8090/ "))
        assertEquals("http://10.0.0.7:9000", TestServerAddress.normalize("10.0.0.7:9000"))
        assertEquals("http://172.20.3.4:8090", TestServerAddress.normalize("172.20.3.4"))
    }

    @Test
    fun address_refusesPlainHttpOutsideTheHomeNetwork() {
        assertNull(TestServerAddress.normalize("http://8.8.8.8:8090"))
        assertNull(TestServerAddress.normalize("example.com"))
        assertNull(TestServerAddress.normalize("172.32.0.1"))
        assertNull(TestServerAddress.normalize("192.169.1.1"))
        assertNull(TestServerAddress.normalize("192.168.1.300"))
        assertEquals("https://test.example.dz", TestServerAddress.normalize("https://test.example.dz"))
    }

    @Test
    fun address_refusesPathsQueriesAndCredentials() {
        assertNull(TestServerAddress.normalize("192.168.1.15:8090/_/"))
        assertNull(TestServerAddress.normalize("http://192.168.1.15:8090?x=1"))
        assertNull(TestServerAddress.normalize("http://user:pass@192.168.1.15:8090"))
        assertNull(TestServerAddress.normalize("ftp://192.168.1.15"))
        assertNull(TestServerAddress.normalize(""))
        assertNull(TestServerAddress.normalize("192.168.1.15 8090"))
    }

    // ---------- What the app sends ----------

    @Test
    fun payload_isAlwaysPending_andCarriesNoDecision() {
        val payload = PocketBaseTestServer.toPayload(validDraft)
        assertEquals("PENDING", payload.getString("status"))
        assertFalse(payload.has("decisionReason"))
        assertFalse(payload.has("decidedAt"))
        assertFalse(payload.has("applicant"))
        assertEquals("PROFESSIONAL", payload.getString("requestedRole"))
        assertEquals(31, payload.getInt("wilayaCode"))
    }

    @Test
    fun submit_createsTheRequest_whenNoneExists() = runBlocking {
        val transport = FakeTransport(
            listOf(
                { c: Call -> c.url.endsWith("/auth-with-password") } to authOk,
                { c: Call -> c.method == "GET" && c.url.contains("/proApplications/records") } to TestServerResponse(200, """{"items":[]}"""),
                { c: Call -> c.method == "POST" && c.url.endsWith("/proApplications/records") } to TestServerResponse(200, """{"id":"r1"}""")
            )
        )
        val s = server(transport)
        assertTrue(s.signIn("yasmine@example.dz", "motdepasse-test").isSuccess)
        assertTrue(s.submit(validDraft).isSuccess)

        val post = transport.calls.last()
        assertEquals("POST", post.method)
        assertEquals("http://192.168.1.15:8090/api/collections/proApplications/records", post.url)
        assertEquals("tok-1", post.headers["Authorization"])
        val body = JSONObject(post.body!!)
        assertEquals("u1", body.getString("applicant"))
        assertEquals("PENDING", body.getString("status"))
    }

    @Test
    fun submit_sendsAgainWithPatch_afterARejection() = runBlocking {
        val transport = FakeTransport(
            listOf(
                { c: Call -> c.url.endsWith("/auth-with-password") } to authOk,
                { c: Call -> c.method == "GET" } to TestServerResponse(200, """{"items":[{"id":"r9"}]}"""),
                { c: Call -> c.method == "PATCH" } to TestServerResponse(200, """{"id":"r9"}""")
            )
        )
        val s = server(transport)
        s.signIn("yasmine@example.dz", "motdepasse-test")
        assertTrue(s.submit(validDraft).isSuccess)

        val patch = transport.calls.last()
        assertEquals("PATCH", patch.method)
        assertTrue(patch.url.endsWith("/proApplications/records/r9"))
        val body = JSONObject(patch.body!!)
        assertEquals("PENDING", body.getString("status"))
        assertEquals("", body.getString("decisionReason"))
        assertFalse(body.has("applicant"))
    }

    @Test
    fun submit_needsAnAccount() = runBlocking {
        val transport = FakeTransport(emptyList())
        val s = server(transport)
        assertTrue(s.submit(validDraft).isFailure)
        assertTrue(transport.calls.isEmpty())
    }

    @Test
    fun theAppCannotDecide_onTheTestServer() = runBlocking {
        val s = server(FakeTransport(emptyList()))
        assertTrue(s.decide("u1", approve = true, reason = "").isFailure)
    }

    // ---------- Reading answers ----------

    @Test
    fun anExpiredSession_signsOut() = runBlocking {
        val transport = FakeTransport(
            listOf(
                { c: Call -> c.url.endsWith("/auth-with-password") } to authOk,
                { c: Call -> c.method == "GET" } to TestServerResponse(401, """{"status":401,"message":"","data":{}}""")
            )
        )
        val s = server(transport)
        s.signIn("yasmine@example.dz", "motdepasse-test")
        assertTrue(s.state.value.user != null)
        val result = s.submit(validDraft)
        assertTrue(result.isFailure)
        assertEquals(401, (result.exceptionOrNull() as TestServerException).httpStatus)
        assertNull(s.state.value.user)
        assertEquals("http://192.168.1.15:8090", s.state.value.serverUrl)
    }

    @Test
    fun aRefusedSignUp_givesTheFieldAndCode() = runBlocking {
        val transport = FakeTransport(
            listOf(
                { c: Call -> c.url.endsWith("/users/records") } to TestServerResponse(
                    400,
                    """{"status":400,"message":"Failed to create record.","data":{"email":{"code":"validation_not_unique","message":"Value must be unique."}}}"""
                )
            )
        )
        val result = server(transport).signUp("Yasmine", "yasmine@example.dz", "motdepasse-test")
        val error = result.exceptionOrNull() as TestServerException
        assertEquals(400, error.httpStatus)
        assertEquals("email", error.field)
        assertEquals("validation_not_unique", error.code)
    }

    @Test
    fun aServerRecord_isReadBack() {
        val record = PocketBaseTestServer.parseRecord(
            JSONObject(
                """{"id":"r1","applicant":"u1","requestedRole":"MERCHANT","activityType":"HAIR_SALON",
                "businessName":"Boutique","contactName":"Yasmine","phone":"0555","wilayaCode":16,
                "communeCode":"1601","address":"Alger","status":"REJECTED","decisionReason":"Incomplet",
                "created":"2026-12-16 00:45:09.123Z","decidedAt":""}"""
            )
        )
        assertEquals("u1", record.applicantUid)
        assertEquals(BusinessRole.MERCHANT, record.draft.requestedRole)
        assertEquals(ProApplicationStatus.REJECTED, record.status)
        assertEquals("Incomplet", record.decisionReason)
        assertEquals(16, record.draft.wilayaCode)
        assertEquals(1_797_381_909_123L, record.createdAtMillis)
        assertEquals(0L, record.decidedAtMillis)
    }

    @Test
    fun changingServer_endsTheSession() = runBlocking {
        val s = server(FakeTransport(listOf({ c: Call -> c.url.endsWith("/auth-with-password") } to authOk)))
        s.signIn("yasmine@example.dz", "motdepasse-test")
        s.setServer("192.168.1.20")
        assertNull(s.state.value.user)
        assertEquals("http://192.168.1.20:8090", s.state.value.serverUrl)
        s.clearServer()
        assertFalse(s.state.value.isActive)
    }

    // ---------- Street map of Algeria hosted on the test server ----------

    private val mapStyle = """{"version":8,"sources":{"protomaps":{"type":"vector","url":"pmtiles://__SERVEUR__/carte/algerie.pmtiles"}},"glyphs":"__SERVEUR__/carte/fonts/{fontstack}/{range}.pbf","layers":[]}"""

    @Test
    fun mapPlan_isAbsent_whenTheServerHasNoMapStyle() = runBlocking {
        val transport = FakeTransport(emptyList())
        val plan = server(transport).mapPlan().getOrThrow()
        assertNull(plan.styleJson)
        assertFalse(plan.tilesInstalled)
        assertTrue("the map file is not even looked at", transport.readStarts.isEmpty())
    }

    @Test
    fun mapPlan_isAbsent_whenTheAlgeriaFileIsNotInstalledYet() = runBlocking {
        val transport = FakeTransport(listOf({ c: Call -> c.url.endsWith("/carte/style.json") } to TestServerResponse(200, mapStyle)))
        val plan = server(transport).mapPlan().getOrThrow()
        assertNull(plan.styleJson)
        assertFalse(plan.tilesInstalled)
    }

    @Test
    fun mapPlan_isAbsent_whenTheMapFileIsNotAPmtilesFile() = runBlocking {
        val transport = FakeTransport(listOf({ c: Call -> c.url.endsWith("/carte/style.json") } to TestServerResponse(200, mapStyle)))
        transport.fileStarts["http://192.168.1.15:8090/carte/algerie.pmtiles"] = "<html>".toByteArray()
        assertNull(server(transport).mapPlan().getOrThrow().styleJson)
    }

    @Test
    fun mapPlan_pointsTheStyleAtThisServer_andReadsOnlyTheFileStart() = runBlocking {
        val transport = FakeTransport(listOf({ c: Call -> c.url.endsWith("/carte/style.json") } to TestServerResponse(200, mapStyle)))
        transport.fileStarts["http://192.168.1.15:8090/carte/algerie.pmtiles"] = "PMTiles\u0003rest-of-the-file".toByteArray()
        val plan = server(transport).mapPlan().getOrThrow()
        assertTrue(plan.tilesInstalled)
        val style = JSONObject(plan.styleJson!!)
        assertEquals(
            "pmtiles://http://192.168.1.15:8090/carte/algerie.pmtiles",
            style.getJSONObject("sources").getJSONObject("protomaps").getString("url")
        )
        assertEquals("http://192.168.1.15:8090/carte/fonts/{fontstack}/{range}.pbf", style.getString("glyphs"))
        assertEquals(listOf("http://192.168.1.15:8090/carte/algerie.pmtiles" to 7), transport.readStarts)
    }

    @Test
    fun localizeMapStyle_dropsTheTrailingSlashOfTheServer() {
        assertEquals(
            "pmtiles://http://10.0.0.7:8090/carte/algerie.pmtiles",
            PocketBaseTestServer.localizeMapStyle("pmtiles://__SERVEUR__/carte/algerie.pmtiles", "http://10.0.0.7:8090/")
        )
    }

    // ---------- Retries ----------

    @Test
    fun aBusyServer_isTriedAgain_thenTheAnswerIsUsed() = runBlocking {
        var busy = 2
        val transport = object : TestServerTransport {
            var calls = 0
            override fun execute(method: String, url: String, headers: Map<String, String>, body: String?, timeoutMs: Int): TestServerResponse {
                calls++
                if (url.contains("auth-with-password")) return authOk
                return if (busy-- > 0) TestServerResponse(503, "{}") else TestServerResponse(200, """{"items":[]}""")
            }
        }
        val s = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined, retryDelaysMs = listOf(1L, 1L))
            .apply { setServer("192.168.1.15") }
        s.signIn("yasmine@example.dz", "secret-123")
        val page = s.listSalonsPage(1)
        assertTrue(page.isSuccess)
        assertEquals(4, transport.calls)
    }

    @Test
    fun aRetryPause_stopsAtOnce_whenTheWorkIsCancelled() = runBlocking {
        val transport = object : TestServerTransport {
            override fun execute(method: String, url: String, headers: Map<String, String>, body: String?, timeoutMs: Int): TestServerResponse =
                if (url.contains("auth-with-password")) authOk else TestServerResponse(503, "{}")
        }
        val s = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.IO, retryDelaysMs = listOf(60_000L))
            .apply { setServer("192.168.1.15") }
        s.signIn("yasmine@example.dz", "secret-123")
        val job = launch(Dispatchers.IO) { s.listSalonsPage(1) }
        delay(200)
        val started = System.currentTimeMillis()
        job.cancelAndJoin()
        // The old pause (Thread.sleep) held the thread for the whole minute.
        assertTrue(System.currentTimeMillis() - started < 5_000)
    }
}
