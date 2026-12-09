package com.example.data.admin

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

/** Supplies short-lived Firebase credentials; callers never pass actor UID or role. */
fun interface AdminAppCheckTokenProvider {
    suspend fun getToken(): String?
}

data class AdminApiError(
    val httpStatus: Int,
    val code: String,
    val message: String,
    val retryAfterSeconds: Long? = null
)

sealed interface AdminApiResult<out T> {
    data class Success<T>(val value: T) : AdminApiResult<T>
    data class Failure(val error: AdminApiError) : AdminApiResult<Nothing>
}

data class AdminOperationRequest(
    val requestId: String = UUID.randomUUID().toString(),
    val reason: String,
    val expectedVersion: Long? = null,
    val data: JSONObject = JSONObject()
)

data class AdminOperationResponse(
    val requestId: String,
    val status: String,
    val serverTimestamp: String?,
    val message: String?,
    val version: Long? = null
)

data class AdminAuditPage(
    val items: JSONArray,
    val nextCursor: String?,
    val scanned: Int
)

private val ADMIN_AUDIT_FILTER_KEYS = setOf(
    "action", "actorUid", "targetType", "targetId", "status", "from", "to"
)

/** Prevent arbitrary query keys from overriding pagination or reaching the admin API. */
internal fun hasOnlyAllowedAdminAuditFilters(filters: Set<String>): Boolean =
    filters.all { it in ADMIN_AUDIT_FILTER_KEYS }

/**
 * LOT10-R transport foundation only.
 *
 * This client is deliberately not wired into ViewModels or UI until a real HTTPS endpoint,
 * Firebase project, App Check policy and emulator/staging tests are approved.
 */
class AdminApiClient(
    baseUrl: String,
    private val auth: FirebaseAuth,
    private val appCheck: AdminAppCheckTokenProvider? = null,
    private val connectTimeoutMs: Int = 10_000,
    private val readTimeoutMs: Int = 15_000
) {
    private val root: String = baseUrl.trimEnd('/')

    init {
        validateAdminApiBaseUrl(root)
    }

    suspend fun suspendUser(uid: String, request: AdminOperationRequest) =
        mutate("POST", "/v1/admin/users/${segment(uid)}/suspend", request)

    suspend fun reactivateUser(uid: String, request: AdminOperationRequest) =
        mutate("POST", "/v1/admin/users/${segment(uid)}/reactivate", request)

    suspend fun updateRoles(uid: String, request: AdminOperationRequest) =
        mutate("PUT", "/v1/admin/users/${segment(uid)}/roles", request)

    suspend fun moderateEstablishment(id: String, request: AdminOperationRequest) =
        mutate("POST", "/v1/admin/establishments/${segment(id)}/moderation", request)

    suspend fun putCategory(id: String, request: AdminOperationRequest) =
        mutate("PUT", "/v1/admin/categories/${segment(id)}", request)

    suspend fun getAudit(
        limit: Int = 25,
        cursor: String? = null,
        filters: Map<String, String> = emptyMap()
    ): AdminApiResult<AdminAuditPage> {
        if (limit !in 1..100) return invalid("limit must be between 1 and 100")
        if (!hasOnlyAllowedAdminAuditFilters(filters.keys)) {
            return invalid("unsupported audit filter")
        }
        val query = linkedMapOf("limit" to limit.toString())
        if (!cursor.isNullOrBlank()) query["cursor"] = cursor
        query.putAll(filters.filterValues { it.isNotBlank() })
        val suffix = query.entries.joinToString("&") { "${encode(it.key)}=${encode(it.value)}" }
        return execute("GET", "/v1/admin/audit?$suffix", null) { json ->
            AdminAuditPage(
                items = json.optJSONArray("items") ?: JSONArray(),
                nextCursor = json.optString("nextCursor").takeIf { it.isNotBlank() && it != "null" },
                scanned = json.optInt("scanned", 0)
            )
        }
    }

    private suspend fun mutate(method: String, path: String, request: AdminOperationRequest): AdminApiResult<AdminOperationResponse> {
        val reason = request.reason.trim()
        if (reason.length !in 4..500) return invalid("reason must contain 4 to 500 characters")
        val body = JSONObject()
            .put("requestId", request.requestId)
            .put("reason", reason)
            .put("data", request.data)
        request.expectedVersion?.let { body.put("expectedVersion", it) }
        return execute(method, path, body) { json ->
            AdminOperationResponse(
                requestId = json.optString("requestId", request.requestId),
                status = json.optString("status", "UNKNOWN"),
                serverTimestamp = json.optString("serverTimestamp").takeIf { it.isNotBlank() && it != "null" },
                message = json.optString("message").takeIf { it.isNotBlank() && it != "null" },
                version = if (json.has("version") && !json.isNull("version")) json.optLong("version") else null
            )
        }
    }

    private suspend fun <T> execute(
        method: String,
        path: String,
        body: JSONObject?,
        parse: (JSONObject) -> T
    ): AdminApiResult<T> = withContext(Dispatchers.IO) {
        val user = auth.currentUser ?: return@withContext failure(401, "UNAUTHENTICATED", "Firebase sign-in required")
        val idToken = try {
            user.getIdToken(true).await().token
        } catch (e: Exception) {
            return@withContext failure(401, "UNAUTHENTICATED", "Unable to refresh Firebase ID token")
        } ?: return@withContext failure(401, "UNAUTHENTICATED", "Firebase ID token unavailable")

        val appCheckToken = try {
            appCheck?.getToken()
        } catch (e: Exception) {
            return@withContext failure(401, "APP_CHECK_FAILED", "Unable to obtain App Check token")
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(root + path).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                // Never forward Firebase/App Check credentials to a redirect target.
                preventCredentialRedirects(this)
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer $idToken")
                if (!appCheckToken.isNullOrBlank()) setRequestProperty("X-Firebase-AppCheck", appCheckToken)
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
            }
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(text) }.getOrElse { JSONObject() }
            if (status !in 200..299) {
                val retry = connection.getHeaderField("Retry-After")?.toLongOrNull()
                return@withContext AdminApiResult.Failure(
                    adminApiFailureFromResponse(status, text, retry)
                )
            }
            AdminApiResult.Success(parse(json))
        } catch (e: IOException) {
            failure(0, "NETWORK_ERROR", "Admin API is unreachable")
        } catch (e: Exception) {
            failure(0, "INVALID_RESPONSE", "Admin API returned an unreadable response")
        } finally {
            connection?.disconnect()
        }
    }

    private fun invalid(message: String) = failure<Nothing>(400, "INVALID_ARGUMENT", message)

    private fun <T> failure(status: Int, code: String, message: String, retry: Long? = null): AdminApiResult<T> =
        AdminApiResult.Failure(AdminApiError(status, code, message, retry))

    private fun segment(value: String): String {
        require(value.isNotBlank()) { "Path identifier must not be blank." }
        return encode(value)
    }

    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")
}

/** Only HTTPS endpoints are accepted outside the Android/Firebase local emulator hosts. */
internal fun validateAdminApiBaseUrl(baseUrl: String) {
    val url = URL(baseUrl)
    require(url.host.isNotBlank()) { "baseUrl must contain a valid host." }
    require(url.userInfo == null) { "baseUrl must not contain user credentials." }
    require(url.query == null && url.ref == null) { "baseUrl must not contain a query or fragment." }
    require(url.protocol == "https" || (url.protocol == "http" && url.host in setOf("10.0.2.2", "127.0.0.1", "localhost"))) {
        "Admin API requires HTTPS; cleartext is allowed only for local emulator hosts."
    }
    require(url.path.isNullOrEmpty() || url.path == "/") { "baseUrl must not contain an API path." }
}

/** Redirects are rejected so authorization headers cannot be forwarded to another origin. */
internal fun preventCredentialRedirects(connection: HttpURLConnection) {
    connection.instanceFollowRedirects = false
}

/** Converts an HTTP error response into the stable client error contract. */
internal fun adminApiFailureFromResponse(status: Int, body: String, retryAfterSeconds: Long? = null): AdminApiError {
    val json = runCatching { JSONObject(body) }.getOrElse { JSONObject() }
    val fallbackCode = when (status) {
        401 -> "UNAUTHENTICATED"
        403 -> "PERMISSION_DENIED"
        404 -> "NOT_FOUND"
        409 -> "CONFLICT"
        429 -> "RATE_LIMITED"
        in 500..599 -> "SERVER_ERROR"
        else -> "HTTP_ERROR"
    }
    return AdminApiError(
        httpStatus = status,
        code = json.optString("error").ifBlank { json.optString("code") }.ifBlank { fallbackCode },
        message = json.optString("message").ifBlank { "Admin API request failed" },
        retryAfterSeconds = retryAfterSeconds
    )
}
