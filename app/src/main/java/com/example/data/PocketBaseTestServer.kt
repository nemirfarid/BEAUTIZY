package com.example.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Test server for professional sign-up: PocketBase running on a computer of the local Wi-Fi
 * (see server/pocketbase/test-pc). Only test builds use it; the published app never does.
 *
 * Accounts are e-mail + password accounts of that server. Requests are kept in the
 * `proApplications` collection, whose rules let an account create only its own PENDING request;
 * the server administrator approves or rejects it in the server's dashboard.
 */

/** Address of the test server, as typed in the app. */
object TestServerAddress {
    const val DEFAULT_PORT = 8090

    /**
     * Turns "192.168.1.15:8090", "192.168.1.15" or "http://192.168.1.15:8090/" into
     * "http://192.168.1.15:8090". Plain HTTP is accepted only for a private address of the
     * local network (10.x, 172.16-31.x, 192.168.x); any other server must use HTTPS.
     * Returns null when the address cannot be used.
     */
    fun normalize(raw: String): String? {
        val text = raw.trim().trimEnd('/')
        if (text.isEmpty() || text.length > 200 || text.any { it.isWhitespace() }) return null
        val withScheme = if (text.contains("://")) text else "http://$text"
        val uri = try { URI(withScheme) } catch (_: Exception) { return null }
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (uri.rawUserInfo != null || !uri.rawPath.isNullOrEmpty() || uri.rawQuery != null || uri.rawFragment != null) return null
        val port = when {
            uri.port in 1..65535 -> uri.port
            uri.port == -1 && scheme == "http" -> DEFAULT_PORT
            uri.port == -1 && scheme == "https" -> -1
            else -> return null
        }
        return when (scheme) {
            "http" -> if (isPrivateIpv4(host)) "http://$host:$port" else null
            "https" -> if (port == -1) "https://$host" else "https://$host:$port"
            else -> null
        }
    }

    fun isPrivateIpv4(host: String): Boolean {
        val parts = host.split('.')
        if (parts.size != 4) return false
        val n = parts.map { p -> if (p.isEmpty() || p.length > 3 || p.any { !it.isDigit() }) return false else p.toInt() }
        if (n.any { it > 255 }) return false
        return n[0] == 10 || (n[0] == 172 && n[1] in 16..31) || (n[0] == 192 && n[1] == 168)
    }
}

data class TestServerUser(val id: String, val email: String, val name: String)

/** What the app knows about the test server: its address and the signed-in account. */
data class TestServerState(val serverUrl: String = "", val user: TestServerUser? = null) {
    val isActive: Boolean get() = serverUrl.isNotBlank()
}

/** Why the server refused a request. [code] is PocketBase's validation code, when there is one. */
class TestServerException(val httpStatus: Int, val field: String? = null, val code: String? = null) :
    IOException("HTTP $httpStatus${if (field != null) " $field:$code" else ""}")

data class TestServerResponse(val status: Int, val body: String)

/** HTTP transport, replaced by a fake in the JVM tests. */
fun interface TestServerTransport {
    fun execute(method: String, url: String, headers: Map<String, String>, body: String?, timeoutMs: Int): TestServerResponse

    /** Same as [execute] with a binary body (a photo being sent). */
    fun executeBytes(method: String, url: String, headers: Map<String, String>, body: ByteArray, timeoutMs: Int): TestServerResponse =
        throw UnsupportedOperationException("binary body")

    /** Downloads a file (a photo), refusing anything larger than [maxBytes]. */
    fun download(url: String, timeoutMs: Int, maxBytes: Int): ByteArray =
        throw UnsupportedOperationException("download")

    /**
     * Reads only the first [bytes] bytes of a file (asked with a Range header, and cut off anyway if the
     * server sends the whole file), so a large map file is never downloaded just to check it is there.
     * Returns null when the file is missing.
     */
    fun readStart(url: String, timeoutMs: Int, bytes: Int): ByteArray? =
        throw UnsupportedOperationException("readStart")
}

class UrlConnectionTestServerTransport : TestServerTransport {
    override fun execute(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: String?,
        timeoutMs: Int
    ): TestServerResponse = send(method, url, headers, body?.toByteArray(Charsets.UTF_8), timeoutMs)

    override fun executeBytes(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: ByteArray,
        timeoutMs: Int
    ): TestServerResponse = send(method, url, headers, body, timeoutMs)

    override fun download(url: String, timeoutMs: Int, maxBytes: Int): ByteArray {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = timeoutMs
            connection.readTimeout = timeoutMs
            connection.instanceFollowRedirects = false
            val status = connection.responseCode
            if (status !in 200..299) throw TestServerException(status)
            val out = java.io.ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    if (out.size() > maxBytes) throw IOException("file too large")
                }
            }
            return out.toByteArray()
        } finally {
            connection.disconnect()
        }
    }

    override fun readStart(url: String, timeoutMs: Int, bytes: Int): ByteArray? {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = timeoutMs
            connection.readTimeout = timeoutMs
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Range", "bytes=0-${bytes - 1}")
            val status = connection.responseCode
            if (status != 200 && status != 206) return null
            val out = ByteArray(bytes)
            var read = 0
            connection.inputStream.use { input ->
                while (read < bytes) {
                    val n = input.read(out, read, bytes - read)
                    if (n < 0) break
                    read += n
                }
            }
            return out.copyOf(read)
        } finally {
            connection.disconnect()
        }
    }

    private fun send(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: ByteArray?,
        timeoutMs: Int
    ): TestServerResponse {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = timeoutMs
            connection.readTimeout = timeoutMs
            connection.instanceFollowRedirects = false
            headers.forEach { (k, v) -> connection.setRequestProperty(k, v) }
            if (body != null) {
                connection.doOutput = true
                connection.outputStream.use { it.write(body) }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            return TestServerResponse(status, text)
        } finally {
            connection.disconnect()
        }
    }
}

/** Where the server address and the session token are kept (app-private file, no cloud backup). */
interface TestServerStore {
    fun load(): Pair<TestServerState, String?>
    fun save(state: TestServerState, token: String?)
}

class SharedPrefsTestServerStore(context: Context) : TestServerStore {
    private val prefs = context.getSharedPreferences("beautizy_test_server", Context.MODE_PRIVATE)

    override fun load(): Pair<TestServerState, String?> {
        val url = prefs.getString("url", "").orEmpty()
        val id = prefs.getString("user_id", null)
        val user = if (id.isNullOrBlank()) null else TestServerUser(
            id = id,
            email = prefs.getString("user_email", "").orEmpty(),
            name = prefs.getString("user_name", "").orEmpty()
        )
        return TestServerState(url, user) to prefs.getString("token", null)
    }

    override fun save(state: TestServerState, token: String?) {
        prefs.edit()
            .putString("url", state.serverUrl)
            .putString("token", token)
            .putString("user_id", state.user?.id)
            .putString("user_email", state.user?.email)
            .putString("user_name", state.user?.name)
            .apply()
    }
}

class InMemoryTestServerStore : TestServerStore {
    private var value: Pair<TestServerState, String?> = TestServerState() to null
    override fun load(): Pair<TestServerState, String?> = value
    override fun save(state: TestServerState, token: String?) { value = state to token }
}

class PocketBaseTestServer(
    private val store: TestServerStore,
    private val transport: TestServerTransport = UrlConnectionTestServerTransport(),
    private val pollIntervalMs: Long = 10_000L,
    private val timeoutMs: Int = 10_000,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : ProApplicationsServer {
    companion object {
        const val COLLECTION = "proApplications"

        /** Fields sent for a request: what the applicant typed, always PENDING, never a decision. */
        fun toPayload(draft: ProApplicationDraft): JSONObject = JSONObject()
            .put("requestedRole", draft.requestedRole.code)
            .put("activityType", draft.activityType?.code ?: "")
            .put("businessName", draft.businessName.take(ProApplicationPolicy.BUSINESS_NAME_MAX))
            .put("contactName", draft.contactName.take(ProApplicationPolicy.CONTACT_NAME_MAX))
            .put("phone", draft.phone.take(40))
            .put("wilayaCode", draft.wilayaCode)
            .put("communeCode", draft.communeCode.take(10))
            .put("address", draft.address.take(ProApplicationPolicy.ADDRESS_MAX))
            .put("tradeRegisterNumber", draft.tradeRegisterNumber.take(ProApplicationPolicy.TRADE_REGISTER_MAX))
            .put("message", draft.message.take(ProApplicationPolicy.MESSAGE_MAX))
            .put("status", ProApplicationStatus.PENDING.code)

        fun parseRecord(o: JSONObject): ProApplicationRecord = ProApplicationRecord(
            applicantUid = o.optString("applicant"),
            draft = ProApplicationDraft(
                requestedRole = BusinessRole.fromCode(o.optString("requestedRole")),
                activityType = ProActivityType.fromCode(o.optString("activityType")),
                businessName = o.optString("businessName"),
                contactName = o.optString("contactName"),
                phone = o.optString("phone"),
                wilayaCode = o.optInt("wilayaCode"),
                communeCode = o.optString("communeCode"),
                address = o.optString("address"),
                tradeRegisterNumber = o.optString("tradeRegisterNumber"),
                message = o.optString("message")
            ),
            status = ProApplicationStatus.fromCode(o.optString("status")),
            decisionReason = o.optString("decisionReason"),
            createdAtMillis = parseDate(o.optString("created")),
            decidedAtMillis = parseDate(o.optString("decidedAt"))
        )

        /** PocketBase dates look like "2026-12-16 00:45:09.123Z". */
        fun parseDate(raw: String?): Long {
            if (raw.isNullOrBlank()) return 0L
            return try {
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS'Z'", Locale.US)
                    .apply { timeZone = TimeZone.getTimeZone("UTC") }
                    .parse(raw)?.time ?: 0L
            } catch (_: Exception) {
                0L
            }
        }

        private fun quote(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

        const val SALONS = "salons"
        const val SERVICES = "salonServices"
        const val PRODUCTS = "salonProducts"
        const val PHOTOS = "salonPhotos"
        private const val MAX_PAGES = 20
        const val ESTABLISHMENTS = "etablissements"
        const val ESTABLISHMENTS_MAP = "etablissementsCarte"
        private const val MAP_PAGE_SIZE = 1000
        private const val MAX_MAP_PAGES = 100

        /** One record of the imported list → a map place (null when its position is unusable). */
        const val MAP_STYLE_PATH = "/carte/style.json"
        const val MAP_TILES_PATH = "/carte/algerie.pmtiles"
        private val PMTILES_MAGIC = "PMTiles".toByteArray(Charsets.US_ASCII)

        /** Points the style at this server: tiles, fonts and icons all come from it. */
        fun localizeMapStyle(styleJson: String, serverUrl: String): String =
            styleJson.replace("__SERVEUR__", serverUrl.trimEnd('/'))

        fun parseEstablishment(o: JSONObject): MapPlace? {
            val lat = o.optDouble("latitude", Double.NaN)
            val lon = o.optDouble("longitude", Double.NaN)
            if (lat.isNaN() || lon.isNaN() || !GeoMath.isInAlgeria(lat, lon)) return null
            val name = o.optString("nom").trim()
            if (name.isEmpty()) return null
            val activity = o.optString("activite").trim()
            val wilaya = o.optInt("wilaya", 0).takeIf { it in 1..58 }
            return MapPlace(
                id = o.optString("id"),
                name = name,
                activity = MapActivity.fromText(activity),
                activityLabel = activity,
                wilayaCode = wilaya,
                commune = o.optString("commune").trim(),
                address = o.optString("adresse").trim(),
                phone = o.optString("telephone").trim(),
                latitude = lat,
                longitude = lon
            )
        }
        const val MAX_PICTURE_BYTES = 6 * 1024 * 1024

        private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

        fun salonPayload(info: SalonInfo): JSONObject = JSONObject()
            .put("name", info.name)
            .put("wilayaCode", info.wilayaCode)
            .put("communeName", info.communeName)
            .put("address", info.address)
            .put("phone", info.phone)
            .put("openingHours", info.openingHours)
            .put("workingDays", info.workingDays)
            .put("bookingOpen", info.bookingOpen)

        fun servicePayload(item: CatalogService): JSONObject = JSONObject()
            .put("nameFr", item.nameFr)
            .put("nameAr", item.nameAr)
            .put("durationMinutes", item.durationMinutes)
            .put("priceDzd", item.priceDzd)
            .put("available", item.available)

        fun productPayload(item: CatalogProduct): JSONObject = JSONObject()
            .put("nameFr", item.nameFr)
            .put("nameAr", item.nameAr)
            .put("brand", item.brand)
            .put("salePriceDzd", item.salePriceDzd)
            .put("inStock", item.inStock)

        fun parseSalon(o: JSONObject): ServerSalon = ServerSalon(
            id = o.optString("id"),
            ownerId = o.optString("owner"),
            info = SalonInfo(
                kind = SalonKind.fromCode(o.optString("kind")),
                name = o.optString("name"),
                wilayaCode = o.optInt("wilayaCode"),
                communeName = o.optString("communeName"),
                address = o.optString("address"),
                phone = o.optString("phone"),
                openingHours = o.optString("openingHours"),
                workingDays = o.optString("workingDays"),
                bookingOpen = o.optBoolean("bookingOpen")
            )
        )
    }

    private var token: String?
    private val _state: MutableStateFlow<TestServerState>
    val state: StateFlow<TestServerState>

    init {
        val (saved, savedToken) = store.load()
        val url = TestServerAddress.normalize(saved.serverUrl).orEmpty()
        token = if (url.isEmpty()) null else savedToken
        _state = MutableStateFlow(if (url.isEmpty()) TestServerState() else saved.copy(serverUrl = url, user = saved.user.takeIf { token != null }))
        state = _state.asStateFlow()
    }

    private fun persist() = store.save(_state.value, token)

    // ---------- Address ----------

    /** True when a PocketBase server answers at this (already normalized) address. */
    suspend fun isReachable(url: String): Boolean = withContext(io) {
        try {
            transport.execute("GET", "$url/api/health", emptyMap(), null, timeoutMs).status == 200
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /** Uses this server from now on. Changing server ends the session of the previous one. */
    fun setServer(url: String) {
        val clean = TestServerAddress.normalize(url) ?: throw IllegalArgumentException("address not allowed")
        if (clean != _state.value.serverUrl) {
            token = null
            _state.value = TestServerState(serverUrl = clean)
            persist()
        }
    }

    /** Stops using the test server (and signs out of it). */
    fun clearServer() {
        token = null
        _state.value = TestServerState()
        persist()
    }

    // ---------- Accounts ----------

    suspend fun signIn(email: String, password: String): Result<TestServerUser> = runOnIo {
        val body = JSONObject().put("identity", email.trim()).put("password", password)
        val json = request("POST", "/api/collections/users/auth-with-password", body, auth = false)
        val record = json.getJSONObject("record")
        val user = TestServerUser(record.getString("id"), record.optString("email"), record.optString("name"))
        token = json.getString("token")
        _state.value = _state.value.copy(user = user)
        persist()
        user
    }

    suspend fun signUp(name: String, email: String, password: String): Result<TestServerUser> {
        val created = runOnIo {
            val body = JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .put("passwordConfirm", password)
                .put("name", name.trim().take(120))
            request("POST", "/api/collections/users/records", body, auth = false)
            Unit
        }
        return created.fold(onSuccess = { signIn(email, password) }, onFailure = { Result.failure(it) })
    }

    fun signOut() {
        token = null
        _state.value = _state.value.copy(user = null)
        persist()
    }

    // ---------- Professional requests ----------

    private fun fetchOwn(uid: String): ProApplicationRecord? {
        val filter = URLEncoder.encode("applicant=${quote(uid)}", "UTF-8")
        val json = request("GET", "/api/collections/$COLLECTION/records?perPage=1&filter=$filter", null, auth = true)
        val items = json.optJSONArray("items") ?: return null
        return if (items.length() == 0) null else parseRecord(items.getJSONObject(0))
    }

    private fun fetchOwnId(uid: String): String? {
        val filter = URLEncoder.encode("applicant=${quote(uid)}", "UTF-8")
        val json = request("GET", "/api/collections/$COLLECTION/records?perPage=1&fields=id&filter=$filter", null, auth = true)
        val items = json.optJSONArray("items") ?: return null
        return if (items.length() == 0) null else items.getJSONObject(0).getString("id")
    }

    override fun observeOwnApplication(uid: String): Flow<ProApplicationRecord?> = flow {
        while (true) {
            emit(fetchOwn(uid))
            delay(pollIntervalMs)
        }
    }.flowOn(io)

    /** Decisions are taken in the server's dashboard, not in the app, on the test server. */
    override fun observeIsAdmin(uid: String): Flow<Boolean> = flowOf(false)

    override fun observeAllApplications(): Flow<List<ProApplicationRecord>> = flowOf(emptyList())

    override suspend fun submit(draft: ProApplicationDraft): Result<Unit> = runOnIo {
        val user = _state.value.user ?: throw IllegalStateException("not signed in")
        val clean = ProApplicationPolicy.normalized(draft)
        require(ProApplicationPolicy.validate(clean).isEmpty()) { "invalid request" }
        val payload = toPayload(clean)
        val existingId = fetchOwnId(user.id)
        if (existingId == null) {
            request("POST", "/api/collections/$COLLECTION/records", payload.put("applicant", user.id), auth = true)
        } else {
            // Sent again after a rejection: the server only allows it from REJECTED, and the old
            // reason is cleared.
            request("PATCH", "/api/collections/$COLLECTION/records/$existingId", payload.put("decisionReason", ""), auth = true)
        }
        Unit
    }

    override suspend fun decide(applicantUid: String, approve: Boolean, reason: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("decisions are taken in the server dashboard"))

    // ---------- Salon, services, products and photos ----------

    /** Address of a photo's picture on the server, small ([thumb]) or full size. */
    fun photoUrl(recordId: String, fileName: String, thumb: Boolean): String {
        val base = _state.value.serverUrl
        val path = "$base/api/files/$PHOTOS/${enc(recordId)}/${enc(fileName)}"
        return if (thumb) "$path?thumb=400x400" else path
    }

    /** Downloads a picture of this server (nothing else: the address must start with the server's). */
    suspend fun downloadPicture(url: String): Result<ByteArray> = runOnIo {
        val base = _state.value.serverUrl
        require(base.isNotEmpty() && url.startsWith("$base/api/files/")) { "not a file of this server" }
        transport.download(url, timeoutMs, MAX_PICTURE_BYTES)
    }

    /**
     * The street map of Algeria installed on the test server (style and tiles kept on the owner's
     * computer). The style's "__SERVEUR__" marks become this server's address.
     */
    suspend fun mapPlan(): Result<ServerMapPlan> = runOnIo {
        val base = _state.value.serverUrl
        require(base.isNotEmpty()) { "no test server" }
        val style = transport.execute("GET", "$base$MAP_STYLE_PATH", emptyMap(), null, timeoutMs)
        if (style.status != 200 || !style.body.trimStart().startsWith("{")) {
            return@runOnIo ServerMapPlan(styleJson = null, tilesInstalled = false)
        }
        val head = transport.readStart("$base$MAP_TILES_PATH", timeoutMs, PMTILES_MAGIC.size)
        val tilesOk = head != null && head.contentEquals(PMTILES_MAGIC)
        ServerMapPlan(styleJson = if (tilesOk) localizeMapStyle(style.body, base) else null, tilesInstalled = tilesOk)
    }

    /** Salons customers can see (the server only lists those whose request is still validated). */
    suspend fun listSalons(): Result<List<ServerSalon>> = runOnIo {
        listAll(SALONS, null, "name").map(::parseSalon)
    }

    /**
     * Establishments of the owner's imported list, for the map. Signed in: the full records
     * (address and phone included). Not signed in: the public map view, without address and phone.
     */
    suspend fun listEstablishments(): Result<ServerEstablishments> = runOnIo {
        val signedIn = token != null
        val collection = if (signedIn) ESTABLISHMENTS else ESTABLISHMENTS_MAP
        val fields = if (signedIn) "id,nom,activite,adresse,wilaya,commune,latitude,longitude,telephone"
        else "id,nom,activite,wilaya,commune,latitude,longitude"
        val places = mutableListOf<MapPlace>()
        var page = 1
        var complete = false
        while (page <= MAX_MAP_PAGES) {
            val path = "/api/collections/$collection/records?perPage=$MAP_PAGE_SIZE&page=$page&skipTotal=1&fields=$fields"
            val json = request("GET", path, null, auth = signedIn)
            val items = json.optJSONArray("items")
            if (items == null) { complete = true; break }
            for (i in 0 until items.length()) parseEstablishment(items.getJSONObject(i))?.let(places::add)
            if (items.length() < MAP_PAGE_SIZE) { complete = true; break }
            page++
        }
        ServerEstablishments(places, withContacts = signedIn, complete = complete)
    }

    /** One professional's salon, services, products and photos. */
    suspend fun fetchCatalog(ownerId: String): Result<ServerCatalog> = runOnIo { fetchCatalogNow(ownerId) }

    /**
     * Makes the server copy of the signed-in professional's salon equal to [local]: creates,
     * updates and deletes what differs. [readPicture] returns the bytes of a photo to send
     * (null skips it until next time).
     */
    suspend fun publishCatalog(
        local: LocalCatalog,
        readPicture: (CatalogPhoto) -> ByteArray?
    ): Result<CatalogPublishSummary> = runOnIo {
        val user = _state.value.user ?: throw IllegalStateException("not signed in")
        val remote = fetchCatalogNow(user.id)
        var created = 0
        var updated = 0
        var deleted = 0

        val salon = remote.salon
        if (salon == null) {
            request("POST", "/api/collections/$SALONS/records", salonPayload(local.salon).put("owner", user.id).put("kind", local.salon.kind.code), auth = true)
            created++
        } else if (salon.info.copy(kind = local.salon.kind) != local.salon) {
            request("PATCH", "/api/collections/$SALONS/records/${enc(salon.id)}", salonPayload(local.salon), auth = true)
            updated++
        }

        val services = SalonCatalog.plan(local.services, remote.services, { it.localKey })
        services.deletes.forEach { request("DELETE", "/api/collections/$SERVICES/records/${enc(it)}", null, auth = true); deleted++ }
        services.updates.forEach { (id, item) ->
            request("PATCH", "/api/collections/$SERVICES/records/${enc(id)}", servicePayload(item), auth = true); updated++
        }
        services.creates.forEach { item ->
            request("POST", "/api/collections/$SERVICES/records", servicePayload(item).put("owner", user.id).put("localKey", item.localKey), auth = true); created++
        }

        val products = SalonCatalog.plan(local.products, remote.products, { it.localKey })
        products.deletes.forEach { request("DELETE", "/api/collections/$PRODUCTS/records/${enc(it)}", null, auth = true); deleted++ }
        products.updates.forEach { (id, item) ->
            request("PATCH", "/api/collections/$PRODUCTS/records/${enc(id)}", productPayload(item), auth = true); updated++
        }
        products.creates.forEach { item ->
            request("POST", "/api/collections/$PRODUCTS/records", productPayload(item).put("owner", user.id).put("localKey", item.localKey), auth = true); created++
        }

        val photos = SalonCatalog.plan(
            local.photos,
            remote.photos.map { Remote(it.id, it.photo) },
            { it.localKey },
            SalonCatalog::samePhoto
        )
        photos.deletes.forEach { request("DELETE", "/api/collections/$PHOTOS/records/${enc(it)}", null, auth = true); deleted++ }
        photos.updates.forEach { (id, item) ->
            request("PATCH", "/api/collections/$PHOTOS/records/${enc(id)}", JSONObject().put("caption", item.caption).put("tag", item.tag), auth = true); updated++
        }
        photos.creates.forEach { item ->
            val bytes = readPicture(item) ?: return@forEach
            val fields = linkedMapOf(
                "owner" to user.id,
                "localKey" to item.localKey,
                "caption" to item.caption,
                "tag" to item.tag
            )
            requestMultipart("/api/collections/$PHOTOS/records", fields, "image", "${item.localKey}.jpg", "image/jpeg", bytes)
            created++
        }
        CatalogPublishSummary(created, updated, deleted)
    }

    private fun fetchCatalogNow(ownerId: String): ServerCatalog {
        val filter = "owner=${quote(ownerId)}"
        val salon = listAll(SALONS, filter, null).firstOrNull()?.let(::parseSalon)
        val services = listAll(SERVICES, filter, "created").map { o ->
            Remote(
                o.getString("id"),
                CatalogService(
                    localKey = o.optString("localKey"),
                    nameFr = o.optString("nameFr"),
                    nameAr = o.optString("nameAr"),
                    durationMinutes = o.optInt("durationMinutes"),
                    priceDzd = o.optInt("priceDzd"),
                    available = o.optBoolean("available")
                )
            )
        }
        val products = listAll(PRODUCTS, filter, "created").map { o ->
            Remote(
                o.getString("id"),
                CatalogProduct(
                    localKey = o.optString("localKey"),
                    nameFr = o.optString("nameFr"),
                    nameAr = o.optString("nameAr"),
                    brand = o.optString("brand"),
                    salePriceDzd = o.optInt("salePriceDzd"),
                    inStock = o.optBoolean("inStock")
                )
            )
        }
        val photos = listAll(PHOTOS, filter, "created").map { o ->
            RemotePhoto(
                id = o.getString("id"),
                photo = CatalogPhoto(o.optString("localKey"), o.optString("caption"), o.optString("tag")),
                fileName = o.optString("image")
            )
        }
        return ServerCatalog(ownerId, salon, services, products, photos)
    }

    private fun listAll(collection: String, filter: String?, sort: String?): List<JSONObject> {
        val result = mutableListOf<JSONObject>()
        var page = 1
        while (page <= MAX_PAGES) {
            val query = StringBuilder("?perPage=200&page=$page&skipTotal=1")
            if (filter != null) query.append("&filter=").append(URLEncoder.encode(filter, "UTF-8"))
            if (sort != null) query.append("&sort=").append(URLEncoder.encode(sort, "UTF-8"))
            val json = request("GET", "/api/collections/$collection/records$query", null, auth = true)
            val items = json.optJSONArray("items") ?: break
            for (i in 0 until items.length()) result += items.getJSONObject(i)
            if (items.length() < 200) break
            page++
        }
        return result
    }

    // ---------- HTTP ----------

    private suspend fun <T> runOnIo(block: () -> T): Result<T> = withContext(io) {
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun request(method: String, path: String, body: JSONObject?, auth: Boolean): JSONObject {
        val base = _state.value.serverUrl
        if (base.isEmpty()) throw IllegalStateException("no test server")
        val headers = mutableMapOf("Accept" to "application/json")
        if (body != null) headers["Content-Type"] = "application/json"
        if (auth) {
            val t = token ?: throw TestServerException(401)
            headers["Authorization"] = t
        }
        return parseResponse(transport.execute(method, base + path, headers, body?.toString(), timeoutMs), auth)
    }

    private fun requestMultipart(
        path: String,
        fields: Map<String, String>,
        fileField: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): JSONObject {
        val base = _state.value.serverUrl
        if (base.isEmpty()) throw IllegalStateException("no test server")
        val t = token ?: throw TestServerException(401)
        val boundary = "beautizy" + java.util.UUID.randomUUID().toString().replace("-", "")
        val headers = mapOf(
            "Accept" to "application/json",
            "Authorization" to t,
            "Content-Type" to "multipart/form-data; boundary=$boundary"
        )
        val body = SalonCatalog.multipartBody(boundary, fields, fileField, fileName, mimeType, bytes)
        return parseResponse(transport.executeBytes("POST", base + path, headers, body, timeoutMs * 3), auth = true)
    }

    private fun parseResponse(response: TestServerResponse, auth: Boolean): JSONObject {
        if (response.status in 200..299) {
            return if (response.body.isBlank()) JSONObject() else JSONObject(response.body)
        }
        if (auth && response.status == 401) signOut()
        val data = try { JSONObject(response.body).optJSONObject("data") } catch (_: Exception) { null }
        val field = data?.keys()?.asSequence()?.firstOrNull()
        val code = field?.let { data.optJSONObject(it)?.optString("code") }
        throw TestServerException(response.status, field, code)
    }
}

/** The imported list as the map receives it. [complete] is false when the list was cut short. */
data class ServerEstablishments(
    val places: List<MapPlace>,
    val withContacts: Boolean,
    val complete: Boolean
)

/** The street map installed on the test server. [styleJson] is null when it is not (fully) installed. */
data class ServerMapPlan(
    val styleJson: String?,
    val tilesInstalled: Boolean
)
