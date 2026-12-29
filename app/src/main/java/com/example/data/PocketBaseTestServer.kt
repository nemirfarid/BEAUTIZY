package com.example.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
class TestServerException(
    val httpStatus: Int,
    val field: String? = null,
    val code: String? = null,
    /** The server's own explanation (BEAUTIZY's hooks write it in French for the customer). */
    val serverMessage: String? = null
) : IOException("HTTP $httpStatus${if (field != null) " $field:$code" else ""}")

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
        } catch (e: Exception) {
            // Only a connection left half-read is closed; a finished one stays open for the next request.
            connection.disconnect()
            throw e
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
            // The answer is read to the end and closed, without disconnect(): Android keeps the
            // connection open and the next request reuses it (no new TCP connection each time).
            return TestServerResponse(status, text)
        } catch (e: Exception) {
            connection.disconnect()
            throw e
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
    private val pollIntervalMs: Long = 15_000L,
    private val timeoutMs: Int = 10_000,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /** Waits before trying a read again after a network failure or a busy server (429, 502-504). */
    private val retryDelaysMs: List<Long> = listOf(500L, 1_500L),
    /** Keeps the map's list on the phone between visits (null: always downloaded). */
    private val mapCache: MapListCache? = null,
    private val random: java.util.Random = java.util.Random()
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

        /** Only the columns the app reads (the server sends nothing else). */
        const val APPLICATION_FIELDS = "id,applicant,requestedRole,activityType,businessName,contactName,phone," +
            "wilayaCode,communeCode,address,tradeRegisterNumber,message,status,decisionReason,created,decidedAt"
        const val SALON_FIELDS = "id,owner,kind,name,wilayaCode,communeName,address,phone,openingHours,workingDays,bookingOpen,activity,latitude,longitude," +
            "loyaltyOn,loyaltyStamps,loyaltyReward"
        /** The public map of salons: no address, no phone. */
        const val SALON_MAP_FIELDS = "id,owner,kind,name,wilayaCode,communeName,activity,latitude,longitude"
        const val SERVICE_FIELDS = "id,localKey,nameFr,nameAr,durationMinutes,priceDzd,available"
        const val PRODUCT_FIELDS = "id,localKey,nameFr,nameAr,brand,salePriceDzd,inStock"
        const val PHOTO_FIELDS = "id,localKey,caption,tag,image,apercu"

        /** Salons shown per page in the customers' list. */
        const val SALONS_PAGE_SIZE = 20

        private val RETRY_STATUSES = setOf(429, 502, 503, 504)

        /** Most writes sent in one grouped request (the server's own limit is 50). */
        const val BATCH_SIZE = 50

        const val SALONS = "salons"
        const val SERVICES = "salonServices"
        const val PRODUCTS = "salonProducts"
        const val PHOTOS = "salonPhotos"
        const val BOOKINGS = "salonBookings"
        const val BOOKING_SETTINGS_FIELDS = "id,kind,seats,autoConfirm"
        const val ORDERS = "salonOrders"
        const val LOYALTY = "loyaltyCards"
        const val LOYALTY_FIELDS = "id,salon,salonName,customer,owner,customerName,stamps,goal,reward,rewardsReady,rewardsUsed," +
            "totalStamps,lastStampAt"
        const val LOYALTY_SALON_FIELDS = "id,kind,loyaltyOn,loyaltyStamps,loyaltyReward"
        const val BOOKING_FIELDS = "id,salon,salonName,customer,owner,customerName,customerPhone,serviceName," +
            "durationMinutes,priceDzd,day,time,notes,status,created"
        const val ORDER_FIELDS = "id,salon,salonName,customer,owner,customerName,customerPhone,items,totalDzd," +
            "deliveryMode,wilayaCode,commune,address,notes,status,created"
        private const val MAX_PAGES = 20
        const val ESTABLISHMENTS = "etablissements"
        const val ESTABLISHMENTS_MAP = "etablissementsCarte"
        const val SALONS_MAP = "salonsCarte"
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
            .put("activity", info.activity)
            // 0 = no position: the salon is not on the map.
            .put("latitude", info.position?.latitude ?: 0.0)
            .put("longitude", info.position?.longitude ?: 0.0)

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
                bookingOpen = o.optBoolean("bookingOpen"),
                activity = o.optString("activity").takeIf { SalonCatalog.isActivityCode(it) }.orEmpty(),
                position = SalonPosition.of(o.optDouble("latitude", Double.NaN), o.optDouble("longitude", Double.NaN))
            ),
            loyalty = LoyaltyCards.offered(o)
        )

        /** A validated salon with a position → a map place (null without a usable position). */
        fun parseSalonPlace(o: JSONObject): MapPlace? {
            val salon = parseSalon(o)
            val position = salon.info.position ?: return null
            if (salon.id.isBlank() || salon.info.name.isBlank()) return null
            return MapPlace(
                id = "salon_" + salon.id,
                name = salon.info.name,
                activity = MapActivity.fromProActivity(salon.info.activity, salon.info.kind),
                activityLabel = "",
                wilayaCode = salon.info.wilayaCode.takeIf { it in 1..58 },
                commune = salon.info.communeName,
                address = salon.info.address,
                phone = salon.info.phone,
                latitude = position.latitude,
                longitude = position.longitude,
                serverSalon = salon
            )
        }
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
            mapCache?.clearAll()
            token = null
            _state.value = TestServerState(serverUrl = clean)
            persist()
        }
    }

    /** Stops using the test server (and signs out of it). */
    fun clearServer() {
        mapCache?.clearAll()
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
        mapCache?.clearContacts()
        token = null
        _state.value = _state.value.copy(user = null)
        persist()
    }

    // ---------- Professional requests ----------

    private suspend fun fetchOwn(uid: String): ProApplicationRecord? {
        val filter = URLEncoder.encode("applicant=${quote(uid)}", "UTF-8")
        val json = request("GET", "/api/collections/$COLLECTION/records?perPage=1&skipTotal=1&fields=$APPLICATION_FIELDS&filter=$filter", null, auth = true)
        val items = json.optJSONArray("items") ?: return null
        return if (items.length() == 0) null else parseRecord(items.getJSONObject(0))
    }

    private suspend fun fetchOwnId(uid: String): String? {
        val filter = URLEncoder.encode("applicant=${quote(uid)}", "UTF-8")
        val json = request("GET", "/api/collections/$COLLECTION/records?perPage=1&skipTotal=1&fields=id&filter=$filter", null, auth = true)
        val items = json.optJSONArray("items") ?: return null
        return if (items.length() == 0) null else items.getJSONObject(0).getString("id")
    }

    /**
     * Reads the account's request again and again. Only a request waiting for a decision is read
     * often; a decided request (or none) much less, since nothing changes without the account
     * itself. A small random part spreads thousands of phones over time instead of all at once.
     */
    override fun observeOwnApplication(uid: String): Flow<ProApplicationRecord?> = flow {
        while (true) {
            val record = fetchOwn(uid)
            emit(record)
            delay(withJitter(pollDelayFor(record?.status)))
        }
    }.flowOn(io)

    /** Time before the next read: often while PENDING, 4× less without a request, 8× less once decided. */
    fun pollDelayFor(status: ProApplicationStatus?): Long = when (status) {
        ProApplicationStatus.PENDING -> pollIntervalMs
        null -> pollIntervalMs * 4
        else -> pollIntervalMs * 8
    }

    private fun withJitter(ms: Long): Long = ms + (random.nextDouble() * ms * 0.2).toLong()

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

    // ---------- Error reports ----------

    /** Sends one error report of the app to the server (rapportsErreurs, read by the admin only). */
    suspend fun sendErrorReport(report: JSONObject): Result<Unit> = runOnIo {
        request("POST", "/api/collections/rapportsErreurs/records", report, auth = false)
        Unit
    }

    // ---------- Salon, services, products and photos ----------

    /** Address of a photo's picture on the server, small ([thumb]) or full size. */
    fun photoUrl(recordId: String, fileName: String, thumb: Boolean, previewName: String = ""): String {
        val base = _state.value.serverUrl
        // The small WebP copy made by the phone, when there is one: the server's own small copy
        // of a WebP picture is a PNG, several times heavier.
        if (thumb && previewName.isNotBlank()) return "$base/api/files/$PHOTOS/${enc(recordId)}/${enc(previewName)}"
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

    /**
     * One page of the salons customers can see ([SALONS_PAGE_SIZE] at a time, by name). The server
     * only lists those whose request is still validated.
     */
    suspend fun listSalonsPage(page: Int): Result<SalonsPage> = runOnIo {
        require(page >= 1) { "page starts at 1" }
        val path = "/api/collections/$SALONS/records?perPage=$SALONS_PAGE_SIZE&page=$page&skipTotal=1" +
            "&sort=name,id&fields=$SALON_FIELDS"
        val items = request("GET", path, null, auth = true).optJSONArray("items")
        val salons = (0 until (items?.length() ?: 0)).map { parseSalon(items!!.getJSONObject(it)) }
        SalonsPage(salons, page = page, hasMore = salons.size == SALONS_PAGE_SIZE)
    }

    /**
     * Establishments of the owner's imported list, for the map. Signed in: the full records
     * (address and phone included). Not signed in: the public map view, without address and phone.
     */
    suspend fun listEstablishments(): Result<ServerEstablishments> = runOnIo {
        val signedIn = token != null
        val cacheKey = _state.value.serverUrl + if (signedIn) "|contacts" else "|public"
        // The list changes only when the owner imports a file: the phone keeps it and asks only for
        // its version. A server without that version (older) always sends the whole list.
        val version = try {
            JSONObject(transport.execute("GET", _state.value.serverUrl + "/api/beautizy/carte-version",
                mapOf("Accept" to "application/json"), null, timeoutMs).takeIf { it.status == 200 }?.body ?: "")
                .optString("version").takeIf { it.isNotEmpty() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (version != null) {
            mapCache?.load(cacheKey)?.takeIf { it.first == version }?.let { (_, saved) ->
                val array = org.json.JSONArray(saved)
                val places = (0 until array.length()).mapNotNull { parseEstablishment(array.getJSONObject(it)) }
                return@runOnIo ServerEstablishments(places, withContacts = signedIn, complete = true)
            }
        }
        val raw = org.json.JSONArray()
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
            for (i in 0 until items.length()) {
                val item = items.getJSONObject(i)
                parseEstablishment(item)?.let { places += it; raw.put(item) }
            }
            if (items.length() < MAP_PAGE_SIZE) { complete = true; break }
            page++
        }
        if (complete && version != null) mapCache?.save(cacheKey, version, raw.toString())
        ServerEstablishments(places, withContacts = signedIn, complete = complete)
    }

    /**
     * Salons and shops of validated professionals that have a position, for the map. Signed in:
     * the full records (address and phone included). Not signed in: the public map, without them.
     */
    suspend fun listSalonPlaces(): Result<List<MapPlace>> = runOnIo {
        val signedIn = token != null
        val collection = if (signedIn) SALONS else SALONS_MAP
        val fields = if (signedIn) SALON_FIELDS else SALON_MAP_FIELDS
        val filter = URLEncoder.encode("latitude != 0 && longitude != 0", "UTF-8")
        val places = mutableListOf<MapPlace>()
        var page = 1
        while (page <= MAX_MAP_PAGES) {
            val path = "/api/collections/$collection/records?perPage=$MAP_PAGE_SIZE&page=$page&skipTotal=1" +
                "&fields=$fields&filter=$filter"
            val items = request("GET", path, null, auth = signedIn).optJSONArray("items") ?: break
            for (i in 0 until items.length()) parseSalonPlace(items.getJSONObject(i))?.let { places += it }
            if (items.length() < MAP_PAGE_SIZE) break
            page++
        }
        places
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
        readPicture: (CatalogPhoto) -> PhotoUpload?
    ): Result<CatalogPublishSummary> = runOnIo {
        val user = _state.value.user ?: throw IllegalStateException("not signed in")
        val remote = fetchCatalogNow(user.id)
        var created = 0
        var updated = 0
        var deleted = 0
        // Every write that has no picture goes into grouped requests (up to [BATCH_SIZE] at once),
        // instead of one request per service or product.
        val writes = mutableListOf<BatchWrite>()

        val salon = remote.salon
        if (salon == null) {
            writes += BatchWrite("POST", "/api/collections/$SALONS/records", salonPayload(local.salon).put("owner", user.id).put("kind", local.salon.kind.code))
            created++
        } else if (salon.info.copy(kind = local.salon.kind) != local.salon) {
            writes += BatchWrite("PATCH", "/api/collections/$SALONS/records/${enc(salon.id)}", salonPayload(local.salon))
            updated++
        }

        val services = SalonCatalog.plan(local.services, remote.services, { it.localKey })
        services.deletes.forEach { writes += BatchWrite("DELETE", "/api/collections/$SERVICES/records/${enc(it)}", null); deleted++ }
        services.updates.forEach { (id, item) ->
            writes += BatchWrite("PATCH", "/api/collections/$SERVICES/records/${enc(id)}", servicePayload(item)); updated++
        }
        services.creates.forEach { item ->
            writes += BatchWrite("POST", "/api/collections/$SERVICES/records", servicePayload(item).put("owner", user.id).put("localKey", item.localKey)); created++
        }

        val products = SalonCatalog.plan(local.products, remote.products, { it.localKey })
        products.deletes.forEach { writes += BatchWrite("DELETE", "/api/collections/$PRODUCTS/records/${enc(it)}", null); deleted++ }
        products.updates.forEach { (id, item) ->
            writes += BatchWrite("PATCH", "/api/collections/$PRODUCTS/records/${enc(id)}", productPayload(item)); updated++
        }
        products.creates.forEach { item ->
            writes += BatchWrite("POST", "/api/collections/$PRODUCTS/records", productPayload(item).put("owner", user.id).put("localKey", item.localKey)); created++
        }

        val photos = SalonCatalog.plan(
            local.photos,
            remote.photos.map { Remote(it.id, it.photo) },
            { it.localKey },
            SalonCatalog::samePhoto
        )
        photos.deletes.forEach { writes += BatchWrite("DELETE", "/api/collections/$PHOTOS/records/${enc(it)}", null); deleted++ }
        photos.updates.forEach { (id, item) ->
            writes += BatchWrite("PATCH", "/api/collections/$PHOTOS/records/${enc(id)}", JSONObject().put("caption", item.caption).put("tag", item.tag)); updated++
        }
        // The salon is created first (its prestations need it), so it never shares a group with them.
        val salonFirst = writes.takeWhile { it.url.startsWith("/api/collections/$SALONS/") }
        sendWrites(salonFirst)
        sendWrites(writes.drop(salonFirst.size))

        photos.creates.forEach { item ->
            val upload = readPicture(item) ?: return@forEach
            val fields = linkedMapOf(
                "owner" to user.id,
                "localKey" to item.localKey,
                "caption" to item.caption,
                "tag" to item.tag
            )
            val files = mutableListOf(MultipartFile("image", item.localKey + upload.extension, upload.mimeType, upload.bytes))
            upload.preview?.let { files += MultipartFile("apercu", item.localKey + "_apercu" + upload.extension, upload.mimeType, it) }
            requestMultipart("/api/collections/$PHOTOS/records", fields, files)
            created++
        }
        CatalogPublishSummary(created, updated, deleted)
    }

    /**
     * Sends [writes] in groups of [BATCH_SIZE]. Each group is all-or-nothing on the server. A server
     * that does not accept groups (not yet updated) gets them one by one, as before.
     */
    private suspend fun sendWrites(writes: List<BatchWrite>) {
        if (writes.isEmpty()) return
        if (writes.size == 1 || !batchAllowed) {
            writes.forEach { request(it.method, it.url, it.body, auth = true) }
            return
        }
        for (group in writes.chunked(BATCH_SIZE)) {
            val requests = org.json.JSONArray()
            group.forEach { w ->
                val r = JSONObject().put("method", w.method).put("url", w.url)
                if (w.body != null) r.put("body", w.body)
                requests.put(r)
            }
            val answer = try {
                requestRaw("POST", "/api/batch", JSONObject().put("requests", requests), auth = true)
            } catch (e: TestServerException) {
                if (e.httpStatus == 403 || e.httpStatus == 404) {
                    // Grouped requests switched off on this server: one by one from now on.
                    batchAllowed = false
                    group.forEach { request(it.method, it.url, it.body, auth = true) }
                    continue
                }
                throw e
            }
            val results = try { org.json.JSONArray(answer) } catch (_: Exception) { null }
            // An answer that does not account for every write is a failure, never a silent success.
            if (results == null || results.length() != group.size) throw TestServerException(0)
            for (i in 0 until results.length()) {
                val status = results.optJSONObject(i)?.optInt("status") ?: 0
                if (status !in 200..299) throw TestServerException(status)
            }
        }
    }

    @Volatile
    private var batchAllowed = true

    // ---------- Bookings and orders sent to salons ----------

    private val signedInId: String
        get() = _state.value.user?.id?.takeIf { token != null } ?: throw TestServerException(401)

    /** Sends a booking request; the server fills in the service name and price. */
    suspend fun sendBooking(booking: BookingRequest): Result<ServerBooking> = runOnIo {
        val json = request("POST", "/api/collections/$BOOKINGS/records", SalonRequests.bookingPayload(signedInId, booking), auth = true)
        SalonRequests.parseBooking(json)
    }

    /** Sends an order (cash on pick-up or delivery); the server prices it from the shop's products. */
    suspend fun sendOrder(order: OrderRequest): Result<ServerOrder> = runOnIo {
        val json = request("POST", "/api/collections/$ORDERS/records", SalonRequests.orderPayload(signedInId, order), auth = true)
        SalonRequests.parseOrder(json)
    }

    /**
     * The bookings and orders of the signed-in account: those it sent ([asOwner] false) or those its
     * salon received ([asOwner] true). Newest first.
     */
    suspend fun listRequests(asOwner: Boolean): Result<SalonRequestsList> = runOnIo {
        coroutineScope {
            val uid = signedInId
            val filter = (if (asOwner) "owner=" else "customer=") + quote(uid)
            val bookings = async(io) { listAll(BOOKINGS, filter, "-created", BOOKING_FIELDS) }
            val orders = async(io) { listAll(ORDERS, filter, "-created", ORDER_FIELDS) }
            SalonRequestsList(
                bookings = bookings.await().map(SalonRequests::parseBooking),
                orders = orders.await().map(SalonRequests::parseOrder)
            )
        }
    }

    /** Only the status is sent; the server checks who may make this change. */
    suspend fun setBookingStatus(id: String, status: RequestStatus): Result<ServerBooking> = runOnIo {
        val json = request("PATCH", "/api/collections/$BOOKINGS/records/${enc(id)}", JSONObject().put("status", status.code), auth = true)
        SalonRequests.parseBooking(json)
    }

    suspend fun setOrderStatus(id: String, status: RequestStatus): Result<ServerOrder> = runOnIo {
        val json = request("PATCH", "/api/collections/$ORDERS/records/${enc(id)}", JSONObject().put("status", status.code), auth = true)
        SalonRequests.parseOrder(json)
    }

    // ---------- Loyalty card ----------

    /**
     * The signed-in professional's loyalty card: the settings of its salon (null id while the salon
     * was never sent to the server) and its customers' cards, rewards waiting first.
     */
    suspend fun loadOwnLoyalty(): Result<OwnLoyalty> = runOnIo {
        coroutineScope {
            val filter = "owner=" + quote(signedInId)
            val salonRows = async(io) { listAll(SALONS, filter, null, LOYALTY_SALON_FIELDS) }
            val cardRows = async(io) { listAll(LOYALTY, filter, "-lastStampAt", LOYALTY_FIELDS) }
            val salon = salonRows.await().firstOrNull()
            OwnLoyalty(
                salonId = salon?.optString("id")?.takeIf { it.isNotEmpty() },
                kind = salon?.let { SalonKind.fromCode(it.optString("kind")) } ?: SalonKind.PROFESSIONAL,
                settings = salon?.let(LoyaltyCards::parseSettings) ?: LoyaltySettings(),
                cards = LoyaltyCards.sorted(cardRows.await().map(LoyaltyCards::parseCard))
            )
        }
    }

    /** Saves the three loyalty settings of the professional's salon; the server checks them. */
    suspend fun saveLoyalty(salonId: String, settings: LoyaltySettings): Result<LoyaltySettings> = runOnIo {
        val json = request("PATCH", "/api/collections/$SALONS/records/${enc(salonId)}?fields=$LOYALTY_SALON_FIELDS",
            LoyaltyCards.settingsPayload(settings), auth = true)
        LoyaltyCards.parseSettings(json)
    }

    /** The signed-in customer's loyalty cards, most recent visit first. */
    suspend fun listMyLoyaltyCards(): Result<List<LoyaltyCard>> = runOnIo {
        LoyaltyCards.sorted(listAll(LOYALTY, "customer=" + quote(signedInId), "-lastStampAt", LOYALTY_FIELDS).map(LoyaltyCards::parseCard))
    }

    /** Marks one reward of a customer's card as used (professional only; the server checks it). */
    suspend fun redeemReward(card: LoyaltyCard): Result<LoyaltyCard> = runOnIo {
        val json = request("PATCH", "/api/collections/$LOYALTY/records/${enc(card.id)}", LoyaltyCards.redeemPayload(card), auth = true)
        LoyaltyCards.parseCard(json)
    }

    // ---------- Free times and online booking settings ----------

    /** Free times of [salonId] for one service on [day] ("yyyy-MM-dd"), computed by the server. */
    suspend fun freeSlots(salonId: String, day: String, serviceKey: String): Result<FreeSlots> = runOnIo {
        val json = request(
            "GET",
            "/api/beautizy/creneaux/${enc(salonId)}?day=${enc(day)}&service=${enc(serviceKey)}",
            null,
            auth = true
        )
        SalonRequests.parseFreeSlots(json)
    }

    /** The signed-in professional's online booking settings (null id while the salon was never sent). */
    suspend fun loadOwnBookingSettings(): Result<BookingSettingsUiState> = runOnIo {
        val salon = listAll(SALONS, "owner=" + quote(signedInId), null, BOOKING_SETTINGS_FIELDS).firstOrNull()
        BookingSettingsUiState(
            salonId = salon?.optString("id")?.takeIf { it.isNotEmpty() },
            kind = salon?.let { SalonKind.fromCode(it.optString("kind")) } ?: SalonKind.PROFESSIONAL,
            settings = salon?.let(SalonRequests::parseBookingSettings) ?: BookingSettings()
        )
    }

    /** Saves the online booking settings of the professional's salon; the server checks them. */
    suspend fun saveBookingSettings(salonId: String, settings: BookingSettings): Result<BookingSettings> = runOnIo {
        val json = request(
            "PATCH",
            "/api/collections/$SALONS/records/${enc(salonId)}?fields=$BOOKING_SETTINGS_FIELDS",
            SalonRequests.bookingSettingsPayload(settings),
            auth = true
        )
        SalonRequests.parseBookingSettings(json)
    }

    private suspend fun fetchCatalogNow(ownerId: String): ServerCatalog = coroutineScope {
        val filter = "owner=${quote(ownerId)}"
        // The four lists are asked at the same time, not one after the other.
        val salonRows = async(io) { listAll(SALONS, filter, null, SALON_FIELDS) }
        val serviceRows = async(io) { listAll(SERVICES, filter, "created", SERVICE_FIELDS) }
        val productRows = async(io) { listAll(PRODUCTS, filter, "created", PRODUCT_FIELDS) }
        val photoRows = async(io) { listAll(PHOTOS, filter, "created", PHOTO_FIELDS) }
        val salon = salonRows.await().firstOrNull()?.let(::parseSalon)
        val services = serviceRows.await().map { o ->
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
        val products = productRows.await().map { o ->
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
        val photos = photoRows.await().map { o ->
            RemotePhoto(
                id = o.getString("id"),
                photo = CatalogPhoto(o.optString("localKey"), o.optString("caption"), o.optString("tag")),
                fileName = o.optString("image"),
                previewName = o.optString("apercu")
            )
        }
        ServerCatalog(ownerId, salon, services, products, photos)
    }

    private suspend fun listAll(collection: String, filter: String?, sort: String?, fields: String): List<JSONObject> {
        val result = mutableListOf<JSONObject>()
        var page = 1
        while (page <= MAX_PAGES) {
            val query = StringBuilder("?perPage=200&page=$page&skipTotal=1&fields=$fields")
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

    private suspend fun <T> runOnIo(block: suspend () -> T): Result<T> = withContext(io) {
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun request(method: String, path: String, body: JSONObject?, auth: Boolean): JSONObject {
        val text = requestRaw(method, path, body, auth)
        return if (text.isBlank()) JSONObject() else JSONObject(text)
    }

    /**
     * Sends one request and returns the body of a 2xx answer. A read (GET) is tried again, a little
     * later each time, when the network fails or the server is busy (429, 502, 503, 504). A write is
     * never sent twice: it could have been done the first time.
     */
    private suspend fun requestRaw(method: String, path: String, body: JSONObject?, auth: Boolean): String {
        val base = _state.value.serverUrl
        if (base.isEmpty()) throw IllegalStateException("no test server")
        val headers = mutableMapOf("Accept" to "application/json")
        if (body != null) headers["Content-Type"] = "application/json"
        if (auth) {
            val t = token ?: throw TestServerException(401)
            headers["Authorization"] = t
        }
        val retries = if (method == "GET") retryDelaysMs else emptyList()
        var attempt = 0
        while (true) {
            val response = try {
                transport.execute(method, base + path, headers, body?.toString(), timeoutMs)
            } catch (e: IOException) {
                if (e is TestServerException || attempt >= retries.size) throw e
                null
            }
            if (response != null && (response.status !in RETRY_STATUSES || attempt >= retries.size)) {
                return checkResponse(response, auth)
            }
            // A pause that stops as soon as the work is cancelled, and holds no thread meanwhile.
            delay(withJitter(retries[attempt]))
            attempt++
        }
    }

    private fun requestMultipart(path: String, fields: Map<String, String>, files: List<MultipartFile>): JSONObject {
        val base = _state.value.serverUrl
        if (base.isEmpty()) throw IllegalStateException("no test server")
        val t = token ?: throw TestServerException(401)
        val boundary = "beautizy" + java.util.UUID.randomUUID().toString().replace("-", "")
        val headers = mapOf(
            "Accept" to "application/json",
            "Authorization" to t,
            "Content-Type" to "multipart/form-data; boundary=$boundary"
        )
        val body = SalonCatalog.multipartBody(boundary, fields, files)
        val text = checkResponse(transport.executeBytes("POST", base + path, headers, body, timeoutMs * 3), auth = true)
        return if (text.isBlank()) JSONObject() else JSONObject(text)
    }

    private fun checkResponse(response: TestServerResponse, auth: Boolean): String {
        if (response.status in 200..299) return response.body
        if (auth && response.status == 401) signOut()
        val json = try { JSONObject(response.body) } catch (_: Exception) { null }
        val data = json?.optJSONObject("data")
        val field = data?.keys()?.asSequence()?.firstOrNull()
        val code = field?.let { data.optJSONObject(it)?.optString("code") }
        val message = json?.optString("message")?.trim()?.takeIf { it.isNotEmpty() }?.take(200)
        throw TestServerException(response.status, field, code, message)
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

/** One page of the customers' salon list. */
data class SalonsPage(val salons: List<ServerSalon>, val page: Int, val hasMore: Boolean)

/** One write of a grouped request ([body] null for a deletion). */
private data class BatchWrite(val method: String, val url: String, val body: JSONObject?)

/**
 * Keeps the map's list on the phone, with the version the server gave for it. Two lists: the
 * public one and the one with addresses and phones (signed in), which is erased at sign-out.
 */
interface MapListCache {
    /** (version, list as JSON) or null. */
    fun load(key: String): Pair<String, String>?
    fun save(key: String, version: String, json: String)
    fun clearContacts()
    fun clearAll()
}

/** [MapListCache] in the app's private cache folder (Android may empty it when space runs out). */
class FileMapListCache(context: Context) : MapListCache {
    private val dir = java.io.File(context.cacheDir, "carte_liste")

    private fun file(key: String): java.io.File {
        val name = java.security.MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
            .joinToString("") { "%02x".format(it) }.take(32)
        val kind = if (key.endsWith("|contacts")) "contacts" else "public"
        return java.io.File(dir, "$kind-$name.json")
    }

    override fun load(key: String): Pair<String, String>? = try {
        val f = file(key)
        if (!f.isFile) null else {
            val text = f.readText()
            val cut = text.indexOf('\n')
            if (cut <= 0) null else text.substring(0, cut) to text.substring(cut + 1)
        }
    } catch (_: Exception) {
        null
    }

    override fun save(key: String, version: String, json: String) {
        try {
            dir.mkdirs()
            val target = file(key)
            val tmp = java.io.File(dir, target.name + ".tmp")
            tmp.writeText(version.replace('\n', ' ') + "\n" + json)
            tmp.renameTo(target)
        } catch (_: Exception) {
        }
    }

    override fun clearContacts() {
        dir.listFiles()?.filter { it.name.startsWith("contacts-") }?.forEach { it.delete() }
    }

    override fun clearAll() {
        dir.listFiles()?.forEach { it.delete() }
    }
}
