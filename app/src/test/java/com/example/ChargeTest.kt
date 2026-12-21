package com.example

import com.example.data.AiAnswerCache
import com.example.data.ErrorReports
import com.example.data.InMemoryTestServerStore
import com.example.data.MapListCache
import com.example.data.PocketBaseTestServer
import com.example.data.ProApplicationStatus
import com.example.data.RetryBackoff
import com.example.data.TestServerResponse
import com.example.data.TestServerTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What keeps the app usable when many people use it at once (docs/MONTEE_EN_CHARGE.md). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChargeTest {

    // ---------- Assistant answers kept on the phone ----------

    @Test
    fun aiCache_answersTheSameQuestionAgain_whateverTheSpacesAndCase() {
        val cache = AiAnswerCache()
        cache.put("Routine  peau grasse ?", "Nettoyer matin et soir.")
        assertEquals("Nettoyer matin et soir.", cache.get("routine peau grasse"))
        assertEquals("Nettoyer matin et soir.", cache.get("ROUTINE PEAU GRASSE؟"))
        assertNull(cache.get("routine peau sèche"))
    }

    @Test
    fun aiCache_forgetsOldAnswers_andKeepsOnlyTheLatestQuestions() {
        var now = 0L
        val cache = AiAnswerCache(maxEntries = 2, ttlMs = 1_000L, now = { now })
        cache.put("a", "1"); cache.put("b", "2"); cache.put("c", "3")
        assertNull("the oldest question leaves first", cache.get("a"))
        assertEquals("3", cache.get("c"))
        now = 2_000L
        assertNull("an answer older than its lifetime is asked again", cache.get("c"))
        cache.put("d", "   ")
        assertNull("an empty answer is never kept", cache.get("d"))
    }

    // ---------- Waiting after a failure ----------

    @Test
    fun retryBackoff_doublesUpToTwoMinutes_withASpread() {
        val r = java.util.Random(1)
        val d0 = RetryBackoff.delayMs(0, r)
        assertTrue(d0 in 15_000L..18_000L)
        assertTrue(RetryBackoff.delayMs(1, r) in 30_000L..36_000L)
        assertTrue(RetryBackoff.delayMs(9, r) in 120_000L..144_000L)
        assertTrue(RetryBackoff.delayMs(1_000, r) in 120_000L..144_000L)
    }

    @Test
    fun polling_isFrequentOnlyWhileARequestIsPending() {
        val server = PocketBaseTestServer(InMemoryTestServerStore(), { _, _, _, _, _ -> TestServerResponse(404, "{}") },
            pollIntervalMs = 15_000L, io = Dispatchers.Unconfined)
        assertEquals(15_000L, server.pollDelayFor(ProApplicationStatus.PENDING))
        assertEquals(60_000L, server.pollDelayFor(null))
        assertEquals(120_000L, server.pollDelayFor(ProApplicationStatus.APPROVED))
    }

    // ---------- Reads by pages, with only the useful fields ----------

    private class Recorder(private val answer: (String) -> TestServerResponse) : TestServerTransport {
        val urls = mutableListOf<String>()
        override fun execute(method: String, url: String, headers: Map<String, String>, body: String?, timeoutMs: Int): TestServerResponse {
            urls += url
            return answer(url)
        }
    }

    private fun salon(i: Int) = """{"id":"s$i","owner":"u$i","kind":"PROFESSIONAL","name":"Salon $i","wilayaCode":31}"""

    @Test
    fun salons_comeTwentyAtATime_withOnlyTheirFields() = runBlocking {
        val transport = Recorder { url ->
            if (url.endsWith("/auth-with-password")) {
                TestServerResponse(200, """{"token":"tok","record":{"id":"u1","email":"a@b.dz","name":"A"}}""")
            } else {
                val page = Regex("page=(\\d+)").find(url)!!.groupValues[1].toInt()
                val count = if (page == 1) 20 else 3
                TestServerResponse(200, (1..count).joinToString(",", """{"items":[""", "]}") { salon(page * 100 + it) })
            }
        }
        val server = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined).apply {
            setServer("192.168.1.15")
        }
        assertTrue(server.signIn("a@b.dz", "secret-123").isSuccess)
        val first = server.listSalonsPage(1).getOrThrow()
        assertEquals(20, first.salons.size)
        assertTrue(first.hasMore)
        val second = server.listSalonsPage(2).getOrThrow()
        assertEquals(3, second.salons.size)
        assertFalse(second.hasMore)
        val url = transport.urls.first { it.contains("/salons/records") }
        assertTrue(url.contains("perPage=20"))
        assertTrue(url.contains("skipTotal=1"))
        assertTrue(url.contains("fields="))
    }

    // ---------- The map's list kept on the phone ----------

    private class MemoryCache : MapListCache {
        val saved = mutableMapOf<String, Pair<String, String>>()
        override fun load(key: String) = saved[key]
        override fun save(key: String, version: String, json: String) { saved[key] = version to json }
        override fun clearContacts() { saved.keys.removeAll { it.endsWith("|contacts") } }
        override fun clearAll() = saved.clear()
    }

    @Test
    fun mapList_isDownloadedOnce_thenOnlyItsVersionIsAsked() = runBlocking {
        var version = "1-2026-12-01"
        val transport = Recorder { url ->
            when {
                url.endsWith("/api/beautizy/carte-version") -> TestServerResponse(200, """{"version":"$version"}""")
                url.contains("/etablissementsCarte/records") -> TestServerResponse(
                    200,
                    """{"items":[{"id":"e1","nom":"Salon Lina","activite":"Coiffure","wilaya":16,"commune":"Alger","latitude":36.75,"longitude":3.05}]}"""
                )
                else -> TestServerResponse(404, "{}")
            }
        }
        val cache = MemoryCache()
        val server = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined, mapCache = cache).apply {
            setServer("192.168.1.15")
        }
        assertEquals(1, server.listEstablishments().getOrThrow().places.size)
        assertEquals(1, transport.urls.count { it.contains("/etablissementsCarte/records") })

        val again = server.listEstablishments().getOrThrow()
        assertEquals("Salon Lina", again.places.single().name)
        assertEquals("same version: nothing downloaded again", 1, transport.urls.count { it.contains("/etablissementsCarte/records") })

        version = "1-2026-12-18"
        server.listEstablishments().getOrThrow()
        assertEquals("a new import: the list is downloaded again", 2, transport.urls.count { it.contains("/etablissementsCarte/records") })
    }

    @Test
    fun mapList_comesPageByPage_withProgress_untilTheExpectedNumber() = runBlocking {
        // The server sends 500 per page (fewer than asked): the phone goes on until it has all 1200.
        val transport = Recorder { url ->
            when {
                url.endsWith("/api/beautizy/carte-version") -> TestServerResponse(200, """{"version":"1200-2026-12-21"}""")
                url.contains("/etablissementsCarte/records") -> {
                    val page = Regex("[?&]page=(\\d+)").find(url)!!.groupValues[1].toInt()
                    val from = (page - 1) * 500
                    val count = minOf(500, maxOf(0, 1200 - from))
                    val items = (from until from + count).joinToString(",") {
                        """{"id":"e$it","nom":"Salon $it","activite":"Coiffure","wilaya":65,"wilaya58":17,"latitude":35.45,"longitude":2.9,"aConfirmer":true}"""
                    }
                    TestServerResponse(200, """{"items":[$items]}""")
                }
                else -> TestServerResponse(404, "{}")
            }
        }
        val server = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined).apply {
            setServer("192.168.1.15")
        }
        val progress = mutableListOf<Pair<Int, Int?>>()
        val list = server.listEstablishments { loaded, expected -> progress += loaded.size to expected }.getOrThrow()
        assertEquals(1200, list.places.size)
        assertTrue(list.complete)
        assertEquals(listOf(500 to 1200, 1000 to 1200, 1200 to 1200), progress)
        assertEquals(3, transport.urls.count { it.contains("/etablissementsCarte/records") })
        assertEquals(17, list.places.first().wilayaCode)
        assertTrue(list.places.first().toConfirm)
    }

    @Test
    fun mapList_isAlwaysDownloaded_byAServerWithoutVersion() = runBlocking {
        val transport = Recorder { url ->
            if (url.contains("/etablissementsCarte/records")) TestServerResponse(200, """{"items":[]}""")
            else TestServerResponse(404, "{}")
        }
        val cache = MemoryCache()
        val server = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined, mapCache = cache).apply {
            setServer("192.168.1.15")
        }
        server.listEstablishments().getOrThrow()
        server.listEstablishments().getOrThrow()
        assertEquals(2, transport.urls.count { it.contains("/etablissementsCarte/records") })
        assertTrue(cache.saved.isEmpty())
    }

    // ---------- Error reports ----------

    @Test
    fun errorReport_staysWithinTheServerLimits_andCarriesNoUserData() {
        val error = IllegalStateException("x".repeat(2_000))
        val payload = ErrorReports.payload("PLANTAGE", error, "HOME", "1.0", 34, "Pixel")
        assertEquals("PLANTAGE", payload.getString("type"))
        assertTrue(payload.getString("message").length <= 500)
        assertTrue(payload.getString("pile").length <= 8_000)
        assertFalse(payload.has("email") || payload.has("user") || payload.has("owner"))
    }
}
