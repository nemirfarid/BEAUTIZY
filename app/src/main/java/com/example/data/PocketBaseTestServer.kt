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
}

class UrlConnectionTestServerTransport : TestServerTransport {
    override fun execute(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: String?,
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
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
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
        val response = transport.execute(method, base + path, headers, body?.toString(), timeoutMs)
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
