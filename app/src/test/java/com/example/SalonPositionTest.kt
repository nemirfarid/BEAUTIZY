package com.example

import com.example.data.InMemoryTestServerStore
import com.example.data.MapActivity
import com.example.data.PocketBaseTestServer
import com.example.data.SalonInfo
import com.example.data.SalonKind
import com.example.data.SalonPosition
import com.example.data.TestServerResponse
import com.example.data.TestServerTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The GPS position a validated professional sets for their salon, and the salons it puts on the
 * customers' map. The server's rules are checked by server/pocketbase/tests/salon_position_contract.mjs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SalonPositionTest {

    // ---------- Typed or pasted coordinates ----------

    @Test
    fun parse_readsTheUsualWaysOfWritingCoordinates() {
        val expected = SalonPosition(35.6971, -0.6308)
        assertEquals(expected, SalonPosition.parse("35.6971, -0.6308"))
        assertEquals(expected, SalonPosition.parse("35.6971,-0.6308"))
        assertEquals(expected, SalonPosition.parse("35,6971 -0,6308"))
        assertEquals(expected, SalonPosition.parse("35,6971, -0,6308"))
        assertEquals(expected, SalonPosition.parse("  35.6971 ; -0.6308 "))
        assertEquals(expected, SalonPosition.parse("https://www.google.com/maps/@35.6971,-0.6308,17z"))
    }

    @Test
    fun parse_putsSwappedCoordinatesBackInOrder() {
        assertEquals(SalonPosition(36.1015, 0.4192), SalonPosition.parse("0.4192, 36.1015"))
    }

    @Test
    fun parse_refusesPointsOutsideAlgeriaAndText() {
        assertNull(SalonPosition.parse("48.8566, 2.3522"))
        assertNull(SalonPosition.parse("Sidi Ali"))
        assertNull(SalonPosition.parse("35.6971"))
        assertNull(SalonPosition.parse(""))
        assertNull(SalonPosition.of(Double.NaN, 0.5))
    }

    @Test
    fun of_roundsToSixDecimals() {
        assertEquals(SalonPosition(35.697123, -0.630846), SalonPosition.of(35.69712345, -0.63084567))
    }

    // ---------- Sent with the salon ----------

    @Test
    fun salonPayload_sendsThePositionAndActivity_orZeroWithoutPosition() {
        val info = SalonInfo(SalonKind.PROFESSIONAL, "Salon Yasmine", 27, activity = "HAIR_SALON", position = SalonPosition(36.1015, 0.4192))
        val payload = PocketBaseTestServer.salonPayload(info)
        assertEquals(36.1015, payload.getDouble("latitude"), 0.0)
        assertEquals(0.4192, payload.getDouble("longitude"), 0.0)
        assertEquals("HAIR_SALON", payload.getString("activity"))
        val none = PocketBaseTestServer.salonPayload(info.copy(position = null))
        assertEquals(0.0, none.getDouble("latitude"), 0.0)
        assertEquals(0.0, none.getDouble("longitude"), 0.0)
    }

    @Test
    fun parseSalon_readsThePositionBack_soAnUnchangedSalonIsNotSentAgain() {
        val info = SalonInfo(SalonKind.MERCHANT, "Boutique Lina", 31, communeName = "Oran", activity = "PERFUMERY", position = SalonPosition(35.6971, -0.6308))
        val record = PocketBaseTestServer.salonPayload(info).put("id", "s1").put("owner", "u1").put("kind", "MERCHANT")
        assertEquals(info, PocketBaseTestServer.parseSalon(JSONObject(record.toString())).info)
        val noPosition = JSONObject(record.toString()).put("latitude", 0).put("longitude", 0)
        assertNull(PocketBaseTestServer.parseSalon(noPosition).info.position)
        val badActivity = JSONObject(record.toString()).put("activity", "<b>")
        assertEquals("", PocketBaseTestServer.parseSalon(badActivity).info.activity)
    }

    // ---------- On the map ----------

    @Test
    fun activityOfTheRequest_givesTheMapIcon() {
        assertEquals(MapActivity.COIFFURE, MapActivity.fromProActivity("HAIR_SALON"))
        assertEquals(MapActivity.BARBIER, MapActivity.fromProActivity("BARBER"))
        assertEquals(MapActivity.ONGLERIE, MapActivity.fromProActivity("NAIL_BAR"))
        assertEquals(MapActivity.HAMMAM_SPA, MapActivity.fromProActivity("SPA_HAMMAM"))
        assertEquals(MapActivity.MAQUILLAGE, MapActivity.fromProActivity("MAKEUP_ARTIST"))
        assertEquals(MapActivity.ESTHETIQUE, MapActivity.fromProActivity("HOME_BEAUTICIAN"))
        assertEquals(MapActivity.COSMETIQUES, MapActivity.fromProActivity("PERFUMERY"))
        assertEquals(MapActivity.COSMETIQUES, MapActivity.fromProActivity("", SalonKind.MERCHANT))
        assertEquals(MapActivity.AUTRE, MapActivity.fromProActivity(""))
    }

    @Test
    fun parseSalonPlace_onlyForSalonsWithAPosition() {
        val o = JSONObject()
            .put("id", "s1").put("owner", "u1").put("kind", "PROFESSIONAL").put("name", "Salon Yasmine")
            .put("wilayaCode", 27).put("communeName", "Sidi Ali").put("activity", "HAIR_SALON")
            .put("latitude", 36.1015).put("longitude", 0.4192)
        val place = PocketBaseTestServer.parseSalonPlace(o)
        assertNotNull(place)
        assertEquals("salon_s1", place!!.id)
        assertEquals(MapActivity.COIFFURE, place.activity)
        assertEquals(27, place.wilayaCode)
        assertEquals("u1", place.serverSalon?.ownerId)
        assertNull(PocketBaseTestServer.parseSalonPlace(JSONObject(o.toString()).put("latitude", 0)))
        assertNull(PocketBaseTestServer.parseSalonPlace(JSONObject(o.toString()).put("name", "")))
    }

    private class FakeTransport(private val answer: (String) -> TestServerResponse) : TestServerTransport {
        val urls = mutableListOf<String>()
        val auth = mutableListOf<String?>()
        override fun execute(method: String, url: String, headers: Map<String, String>, body: String?, timeoutMs: Int): TestServerResponse {
            urls += url
            auth += headers["Authorization"]
            return answer(url)
        }
    }

    private val salonJson = """{"id":"s1","owner":"u1","kind":"PROFESSIONAL","name":"Salon Yasmine","wilayaCode":27,""" +
        """"communeName":"Sidi Ali","address":"1 rue","phone":"0555","activity":"HAIR_SALON","latitude":36.1015,"longitude":0.4192}"""

    @Test
    fun listSalonPlaces_withoutAccount_readsThePublicMap() = runBlocking {
        val transport = FakeTransport { TestServerResponse(200, """{"items":[$salonJson]}""") }
        val server = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined).apply {
            setServer("192.168.1.15")
        }
        val places = server.listSalonPlaces().getOrThrow()
        assertEquals(1, places.size)
        val url = transport.urls.single()
        assertTrue(url, url.contains("/api/collections/salonsCarte/records"))
        assertFalse("no address or phone asked", url.contains("address") || url.contains("phone"))
        assertNull(transport.auth.single())
    }

    @Test
    fun listSalonPlaces_signedIn_readsTheFullSalons() = runBlocking {
        val transport = FakeTransport { url ->
            if (url.endsWith("/auth-with-password")) {
                TestServerResponse(200, """{"token":"tok","record":{"id":"u9","email":"a@b.dz","name":"A"}}""")
            } else {
                TestServerResponse(200, """{"items":[$salonJson]}""")
            }
        }
        val server = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined).apply {
            setServer("192.168.1.15")
        }
        assertTrue(server.signIn("a@b.dz", "secret-123").isSuccess)
        val place = server.listSalonPlaces().getOrThrow().single()
        assertEquals("0555", place.phone)
        val url = transport.urls.last()
        assertTrue(url, url.contains("/api/collections/salons/records"))
        assertTrue(url, url.contains("filter=latitude"))
        assertEquals("tok", transport.auth.last())
    }
}
