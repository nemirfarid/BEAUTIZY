package com.example

import com.example.data.CatalogPhoto
import com.example.data.CatalogProduct
import com.example.data.CatalogService
import com.example.data.CustomServiceEntity
import com.example.data.InMemoryTestServerStore
import com.example.data.LocalCatalog
import com.example.data.MerchantProductEntity
import com.example.data.PhotoUpload
import com.example.data.PocketBaseTestServer
import com.example.data.ProGalleryEntity
import com.example.data.ProPhotoStore
import com.example.data.Remote
import com.example.data.SalonCatalog
import com.example.data.SalonInfo
import com.example.data.SalonKind
import com.example.data.TestServerResponse
import com.example.data.TestServerTransport
import kotlinx.coroutines.Dispatchers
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
 * What a validated professional's salon looks like on the test server, and how the phone keeps
 * the server copy equal to its own. The server's rules are checked by
 * server/pocketbase/tests/salon_catalog_contract.mjs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SalonCatalogTest {

    // ---------- Plan ----------

    @Test
    fun plan_createsUpdatesAndDeletes_toMatchThePhone() {
        val local = listOf(service("svc_1", price = 3000), service("svc_2"))
        val remote = listOf(
            Remote("r1", service("svc_1", price = 2500)),
            Remote("r9", service("svc_9")),
            Remote("r1bis", service("svc_1", price = 2500))
        )
        val plan = SalonCatalog.plan(local, remote, { it.localKey })
        assertEquals(listOf("svc_2"), plan.creates.map { it.localKey })
        assertEquals(listOf("r1" to 3000), plan.updates.map { it.first to it.second.priceDzd })
        assertEquals(listOf("r9", "r1bis"), plan.deletes)
    }

    @Test
    fun plan_isEmpty_whenTheServerAlreadyMatches() {
        val items = listOf(service("svc_1"), service("svc_2"))
        val plan = SalonCatalog.plan(items, items.mapIndexed { i, s -> Remote("r$i", s) }, { it.localKey })
        assertTrue(plan.isEmpty)
    }

    @Test
    fun photos_compareCaptionAndTagOnly() {
        assertTrue(SalonCatalog.samePhoto(CatalogPhoto("a", "Brushing", "Coiffure"), CatalogPhoto("a", "Brushing", "Coiffure")))
        assertFalse(SalonCatalog.samePhoto(CatalogPhoto("a", "Brushing", "Coiffure"), CatalogPhoto("a", "Chignon", "Coiffure")))
    }

    // ---------- From the phone's tables ----------

    @Test
    fun photoKeys_onlyForPhotosTakenOnThePhone() {
        val key = ProPhotoStore.newKey()
        assertEquals("file:$key.jpg", SalonCatalog.photoDrawableKey(key))
        assertEquals(key, SalonCatalog.photoKeyOf(SalonCatalog.photoDrawableKey(key)))
        assertNull(SalonCatalog.photoKeyOf("coiffure"))
        assertNull(SalonCatalog.photoKeyOf("file:../../secret.jpg"))
        assertNull(SalonCatalog.photoKeyOf("file:abc.png"))
    }

    @Test
    fun photosFrom_leavesTheAppsOwnPicturesOnThePhone() {
        val rows = listOf(
            ProGalleryEntity(captionFr = "Démo", captionAr = "", captionEn = "", tag = "x", drawableKey = "hammam"),
            ProGalleryEntity(captionFr = " Balayage ", captionAr = "", captionEn = "", tag = "Couleur", drawableKey = "file:abc123.jpg")
        )
        assertEquals(listOf(CatalogPhoto("abc123", "Balayage", "Couleur")), SalonCatalog.photosFrom(rows))
    }

    @Test
    fun servicesFrom_keepsThePhoneIdInTheKey() {
        val rows = listOf(
            CustomServiceEntity(id = 7, establishmentId = "est_acc_u1", nameFr = "Brushing", nameAr = "تصفيف", categoryId = "cat_coiffure", durationMinutes = 45, priceDzd = 1500, isAvailable = false)
        )
        val item = SalonCatalog.servicesFrom(rows).single()
        assertEquals("svc_7", item.localKey)
        assertEquals(7, SalonCatalog.serviceIdFromKey(item.localKey))
        assertFalse(item.available)
        assertEquals(7, SalonCatalog.serviceRow(item, "est_acc_u1").id)
        assertNull(SalonCatalog.serviceIdFromKey("svc_x"))
    }

    @Test
    fun productsFrom_neverSendsThePurchasePriceSupplierOrStock() {
        val own = product("prd_1", stock = 12)
        val rows = listOf(own, product("prd_demo", demo = true), product("prd_off", active = false))
        val items = SalonCatalog.productsFrom(rows)
        assertEquals(listOf("prd_1"), items.map { it.localKey })
        val payload = PocketBaseTestServer.productPayload(items.single())
        assertFalse(payload.has("costPriceDzd"))
        assertFalse(payload.has("supplierName"))
        assertFalse(payload.has("stockQuantity"))
        assertTrue(payload.getBoolean("inStock"))
        assertEquals(4200, payload.getInt("salePriceDzd"))
    }

    // ---------- Pictures ----------

    @Test
    fun sampleSize_keepsAtLeastTheTargetSize() {
        assertEquals(1, ProPhotoStore.sampleSizeFor(1600, 1200, 1600))
        assertEquals(2, ProPhotoStore.sampleSizeFor(4000, 3000, 1600))
        assertEquals(4, ProPhotoStore.sampleSizeFor(4000, 3000, 720))
    }

    @Test
    fun multipartBody_hasTheFieldsThenThePicture() {
        val body = SalonCatalog.multipartBody(
            boundary = "B",
            fields = linkedMapOf("owner" to "u1", "caption" to "Légende"),
            fileField = "image",
            fileName = "k.jpg",
            mimeType = "image/jpeg",
            bytes = byteArrayOf(1, 2, 3)
        )
        val text = String(body, Charsets.ISO_8859_1)
        assertTrue(text.startsWith("--B\r\nContent-Disposition: form-data; name=\"owner\"\r\n\r\nu1\r\n"))
        assertTrue(String(body, Charsets.UTF_8).contains("name=\"caption\"\r\n\r\nLégende\r\n"))
        assertTrue(text.contains("name=\"image\"; filename=\"k.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n\u0001\u0002\u0003\r\n--B--\r\n"))
    }

    // ---------- Sending ----------

    private class Call(val method: String, val url: String, val body: String?, val bytes: ByteArray?)

    private class FakeTransport(private val answer: (Call) -> TestServerResponse) : TestServerTransport {
        val calls = mutableListOf<Call>()
        override fun execute(method: String, url: String, headers: Map<String, String>, body: String?, timeoutMs: Int): TestServerResponse {
            val call = Call(method, url, body, null)
            calls += call
            return answer(call)
        }

        override fun executeBytes(method: String, url: String, headers: Map<String, String>, body: ByteArray, timeoutMs: Int): TestServerResponse {
            assertTrue(headers["Content-Type"].orEmpty().startsWith("multipart/form-data; boundary="))
            val call = Call(method, url, null, body)
            calls += call
            return answer(call)
        }
    }

    private fun page(vararg items: String) = TestServerResponse(200, """{"items":[${items.joinToString(",")}]}""")

    /** Runs the same publication against a server that accepts grouped writes or not. */
    private fun publishScenario(batchOn: Boolean): Pair<FakeTransport, List<Call>> = runBlocking {
        val transport = FakeTransport { call ->
            when {
                call.url.endsWith("/auth-with-password") ->
                    TestServerResponse(200, """{"token":"tok","record":{"id":"u1","email":"a@b.dz","name":"A"}}""")
                call.method == "GET" && call.url.contains("/salons/records") -> page(
                    """{"id":"s1","owner":"u1","kind":"PROFESSIONAL","name":"Ancien nom","wilayaCode":31,"communeName":"Oran","address":"","phone":"","openingHours":"","workingDays":"","bookingOpen":true}"""
                )
                call.method == "GET" && call.url.contains("/salonServices/records") -> page(
                    """{"id":"r1","localKey":"svc_1","nameFr":"Brushing","nameAr":"","durationMinutes":30,"priceDzd":1000,"available":true}""",
                    """{"id":"r9","localKey":"svc_9","nameFr":"Ancien","nameAr":"","durationMinutes":30,"priceDzd":1000,"available":true}"""
                )
                call.method == "GET" -> page()
                call.url.endsWith("/api/batch") -> if (batchOn) {
                    val n = JSONObject(call.body!!).getJSONArray("requests").length()
                    TestServerResponse(200, (1..n).joinToString(",", "[", "]") { """{"status":200,"body":{}}""" })
                } else TestServerResponse(403, """{"message":"Batch requests are not allowed."}""")
                else -> TestServerResponse(200, "{}")
            }
        }
        val server = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined).apply {
            setServer("192.168.1.15")
        }
        assertTrue(server.signIn("a@b.dz", "secret-123").isSuccess)
        val local = LocalCatalog(
            salon = SalonInfo(SalonKind.PROFESSIONAL, "Salon Yasmine", 31, "Oran", bookingOpen = true),
            services = listOf(
                CatalogService("svc_1", "Brushing", "", 30, 1200, true),
                CatalogService("svc_2", "Soin", "", 60, 3000, true)
            ),
            photos = listOf(CatalogPhoto("abc123", "Balayage", "Couleur"))
        )
        val summary = server.publishCatalog(local) {
            PhotoUpload(byteArrayOf(9, 9), "image/webp", ".webp", preview = byteArrayOf(7))
        }.getOrThrow()
        assertEquals(2, summary.created)
        assertEquals(2, summary.updated)
        assertEquals(1, summary.deleted)

        // Every write the server received, whether sent alone or inside a group.
        val writes = mutableListOf<Call>()
        transport.calls.filter { it.method != "GET" && !it.url.endsWith("/auth-with-password") }.forEach { call ->
            if (call.url.endsWith("/api/batch")) {
                if (batchOn) {
                    val requests = JSONObject(call.body!!).getJSONArray("requests")
                    for (i in 0 until requests.length()) {
                        val r = requests.getJSONObject(i)
                        writes += Call(r.getString("method"), r.getString("url"), r.optJSONObject("body")?.toString(), null)
                    }
                }
            } else writes += call
        }
        transport to writes
    }

    private fun assertSameWrites(writes: List<Call>) {
        val salonPatch = writes.single { it.method == "PATCH" && it.url.contains("/salons/records/s1") }
        val salonJson = JSONObject(salonPatch.body!!)
        assertEquals("Salon Yasmine", salonJson.getString("name"))
        assertFalse("the owner and kind never change", salonJson.has("owner") || salonJson.has("kind"))
        assertEquals(1200, JSONObject(writes.single { it.url.contains("/salonServices/records/r1") }.body!!).getInt("priceDzd"))
        assertTrue(writes.any { it.method == "DELETE" && it.url.endsWith("/salonServices/records/r9") })
        val created = JSONObject(writes.single { it.method == "POST" && it.url.endsWith("/salonServices/records") }.body!!)
        assertEquals("svc_2", created.getString("localKey"))
        assertEquals("u1", created.getString("owner"))
        val upload = writes.single { it.url.endsWith("/salonPhotos/records") }
        assertEquals("POST", upload.method)
        val text = String(upload.bytes!!, Charsets.UTF_8)
        assertTrue(text.contains("name=\"localKey\"\r\n\r\nabc123\r\n"))
        assertTrue(text.contains("name=\"image\"; filename=\"abc123.webp\"\r\nContent-Type: image/webp"))
        assertTrue(text.contains("name=\"apercu\"; filename=\"abc123_apercu.webp\""))
    }

    @Test
    fun publish_sendsOnlyWhatChanged_inOneGroup() {
        val (transport, writes) = publishScenario(batchOn = true)
        assertSameWrites(writes)
        // The salon goes alone (its prestations need it), the three prestation writes go together.
        assertEquals(1, transport.calls.count { it.url.endsWith("/api/batch") })
        assertEquals(3, JSONObject(transport.calls.single { it.url.endsWith("/api/batch") }.body!!).getJSONArray("requests").length())
    }

    @Test
    fun publish_fallsBackToOneByOne_whenTheServerRefusesGroups() {
        val (transport, writes) = publishScenario(batchOn = false)
        assertSameWrites(writes)
        assertEquals(1, transport.calls.count { it.url.endsWith("/api/batch") })
    }

    @Test
    fun publish_fails_whenTheGroupAnswerIsIncomplete() = runBlocking {
        val transport = FakeTransport { call ->
            when {
                call.url.endsWith("/auth-with-password") ->
                    TestServerResponse(200, """{"token":"tok","record":{"id":"u1","email":"a@b.dz","name":"A"}}""")
                call.method == "GET" -> page()
                call.url.endsWith("/api/batch") -> TestServerResponse(200, """[{"status":200}]""")
                else -> TestServerResponse(200, "{}")
            }
        }
        val server = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined).apply {
            setServer("192.168.1.15")
        }
        assertTrue(server.signIn("a@b.dz", "secret-123").isSuccess)
        val local = LocalCatalog(
            salon = SalonInfo(SalonKind.PROFESSIONAL, "Salon", 31),
            services = listOf(
                CatalogService("svc_1", "A", "", 30, 1000, true),
                CatalogService("svc_2", "B", "", 30, 1000, true)
            )
        )
        assertTrue(server.publishCatalog(local) { null }.isFailure)
    }

    @Test
    fun publish_failsWithoutTouchingAnything_whenNotSignedIn() = runBlocking {
        val transport = FakeTransport { TestServerResponse(200, "{}") }
        val server = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined).apply {
            setServer("192.168.1.15")
        }
        val local = LocalCatalog(SalonInfo(SalonKind.PROFESSIONAL, "Salon", 31))
        assertTrue(server.publishCatalog(local) { null }.isFailure)
        assertTrue(transport.calls.isEmpty())
    }

    @Test
    fun pictures_areOnlyDownloadedFromTheServer() = runBlocking {
        val transport = object : TestServerTransport {
            override fun execute(method: String, url: String, headers: Map<String, String>, body: String?, timeoutMs: Int) =
                TestServerResponse(200, "{}")
            override fun download(url: String, timeoutMs: Int, maxBytes: Int): ByteArray = byteArrayOf(1)
        }
        val server = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined).apply {
            setServer("192.168.1.15")
        }
        val url = server.photoUrl("rec1", "k.jpg", thumb = true)
        assertEquals("http://192.168.1.15:8090/api/files/salonPhotos/rec1/k.jpg?thumb=400x400", url)
        assertTrue(server.downloadPicture(url).isSuccess)
        assertTrue(server.downloadPicture("http://192.168.1.99:8090/api/files/salonPhotos/x/y.jpg").isFailure)
        assertTrue(server.downloadPicture("http://192.168.1.15:8090/api/collections/users/records").isFailure)
    }

    private fun service(key: String, price: Int = 2000) = CatalogService(key, "Soin", "", 30, price, true)

    private fun product(id: String, stock: Int = 3, demo: Boolean = false, active: Boolean = true) = MerchantProductEntity(
        productId = id,
        sku = "SKU",
        categoryId = "pcat_serums",
        nameFr = "Sérum",
        nameAr = "",
        nameEn = "Serum",
        brand = "Marque",
        supplierName = "Fournisseur secret",
        costPriceDzd = 1800,
        salePriceDzd = 4200,
        stockQuantity = stock,
        minStockAlert = 2,
        drawableKey = "elixir",
        isActive = active,
        isDemoRecord = demo,
        ownerUid = "u1",
        shopId = "shop_acc_u1"
    )
}
