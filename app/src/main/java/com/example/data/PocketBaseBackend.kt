package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private const val TAG = "PocketBaseBackend"

/** Erreur renvoyée par le serveur (code HTTP et message lisible). */
class DzServerException(val httpStatus: Int, message: String) : IOException(message)

data class HttpResponse(val status: Int, val body: String)

/** Transport HTTP, remplaçable dans les tests JVM. */
fun interface HttpTransport {
    fun execute(method: String, url: String, headers: Map<String, String>, body: String?, timeoutMs: Int): HttpResponse
}

/** Transport Android (HttpURLConnection d'Android accepte GET, POST, PATCH et DELETE). */
class UrlConnectionTransport : HttpTransport {
    override fun execute(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: String?,
        timeoutMs: Int
    ): HttpResponse {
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
            return HttpResponse(status, text)
        } finally {
            connection.disconnect()
        }
    }
}

/** Où garder le jeton de session (fichier privé de l'app ; la sauvegarde cloud Android est coupée). */
interface SessionStore {
    fun load(): Pair<String, DzUser>?
    fun save(token: String, user: DzUser)
    fun clear()
}

class SharedPrefsSessionStore(context: Context) : SessionStore {
    private val prefs = context.getSharedPreferences("dz_backend_session", Context.MODE_PRIVATE)

    override fun load(): Pair<String, DzUser>? {
        val token = prefs.getString("token", null) ?: return null
        val id = prefs.getString("user_id", null) ?: return null
        return token to DzUser(
            id = id,
            email = prefs.getString("user_email", "").orEmpty(),
            name = prefs.getString("user_name", "").orEmpty()
        )
    }

    override fun save(token: String, user: DzUser) {
        prefs.edit()
            .putString("token", token)
            .putString("user_id", user.id)
            .putString("user_email", user.email)
            .putString("user_name", user.name)
            .apply()
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }
}

class InMemorySessionStore : SessionStore {
    private var value: Pair<String, DzUser>? = null
    override fun load(): Pair<String, DzUser>? = value
    override fun save(token: String, user: DzUser) { value = token to user }
    override fun clear() { value = null }
}

/**
 * Client du serveur BEAUTIZY (PocketBase, API REST), sans bibliothèque tierce.
 * Les règles d'accès sont appliquées par le serveur (server/pocketbase/pb_migrations).
 */
class PocketBaseBackend(
    baseUrl: String,
    private val sessionStore: SessionStore,
    private val pollIntervalMs: Long = 30_000L,
    private val timeoutMs: Int = 15_000,
    private val transport: HttpTransport = UrlConnectionTransport()
) : DzBackend {
    private val base = baseUrl.trimEnd('/')

    override val isServerMode: Boolean = true
    override val serverUrl: String = base

    private var token: String? = null
    private val _currentUser = MutableStateFlow<DzUser?>(null)
    override val currentUser: StateFlow<DzUser?> = _currentUser.asStateFlow()

    /** Change à chaque écriture pour relire tout de suite les listes. */
    private val refreshTick = MutableStateFlow(0L)

    init {
        sessionStore.load()?.let { (savedToken, user) ->
            token = savedToken
            _currentUser.value = user
        }
    }

    // ---------- Comptes ----------

    override suspend fun signIn(email: String, password: String): Result<DzUser> = runCatchingIo {
        val body = JSONObject()
            .put("identity", email.trim())
            .put("password", password)
        val json = request("POST", "/api/collections/users/auth-with-password", body, auth = false)
        val user = parseUser(json.getJSONObject("record"))
        token = json.getString("token")
        sessionStore.save(json.getString("token"), user)
        _currentUser.value = user
        user
    }

    override suspend fun signUp(email: String, password: String, name: String, requestedRole: String): Result<DzUser> {
        val created = runCatchingIo {
            val body = JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .put("passwordConfirm", password)
                .put("name", name.trim().take(120))
            // Une simple demande : le serveur refuse toute attribution de rôle par l'utilisateur.
            val wanted = AccountTypeRequest.sanitize(requestedRole)
            if (wanted.isNotEmpty()) body.put("requestedRole", wanted)
            request("POST", "/api/collections/users/records", body, auth = false)
            Unit
        }
        return created.fold(onSuccess = { signIn(email, password) }, onFailure = { Result.failure(it) })
    }

    override suspend fun signOut() {
        token = null
        sessionStore.clear()
        _currentUser.value = null
    }

    // ---------- Salons ----------

    override fun observeEstablishments(wilayaCode: Int?, categoryId: String?): Flow<List<Establishment>> =
        polling {
            val filter = wilayaCode?.let { "wilayaCode=${it.coerceIn(1, 58)}" }
            val items = listRecords("establishments", filter = filter, sort = "nameFr", auth = false)
            val parsed = items.mapNotNull { obj ->
                try { parseEstablishmentDoc(obj).toEstablishment() } catch (e: Exception) {
                    Log.w(TAG, "Salon illisible ignoré", e); null
                }
            }
            val cleanCategory = categoryId?.trim()?.takeIf { it.isNotEmpty() }
            val filtered = parsed.filter { cleanCategory == null || it.categoryIds.contains(cleanCategory) }
            // Serveur encore vide : on garde le catalogue intégré à l'app.
            filtered.ifEmpty { EstablishmentFallback.fallbackEstablishmentsForFilters(wilayaCode, cleanCategory) }
        }

    // ---------- Rendez-vous ----------

    override fun observeAppointments(userId: String): Flow<List<CloudAppointment>> = polling {
        listRecords("appointments", filter = "user=${quote(userId)}", sort = "-created", auth = true)
            .map(::parseAppointment)
    }

    override suspend fun createAppointment(draft: AppointmentDraft): Result<String> = runCatchingIo {
        val user = requireUser()
        val body = JSONObject()
            .put("user", user.id)
            .put("ticketCode", draft.ticketCode.take(40).ifBlank { "VRO-1001" })
            .put("establishmentId", draft.establishmentId.take(80))
            .put("establishmentNameFr", draft.establishmentNameFr.take(120))
            .put("establishmentNameAr", draft.establishmentNameAr.take(120))
            .put("establishmentNameEn", draft.establishmentNameEn.take(120))
            .put("serviceId", draft.serviceId.take(80))
            .put("serviceNameFr", draft.serviceNameFr.take(120))
            .put("serviceNameAr", draft.serviceNameAr.take(120))
            .put("serviceNameEn", draft.serviceNameEn.take(120))
            .put("stylistNameFr", draft.stylistNameFr.take(80))
            .put("stylistNameAr", draft.stylistNameAr.take(80))
            .put("dateLabel", draft.dateLabel.take(60))
            .put("timeSlot", draft.timeSlot.take(30))
            .put("priceDzd", draft.priceDzd.coerceIn(0L, 1_000_000L))
            .put("status", "UPCOMING")
            .put("notes", draft.notes.take(300))
        val json = request("POST", "/api/collections/appointments/records", body, auth = true)
        refreshTick.value++
        json.getString("id")
    }

    override suspend fun cancelAppointment(appointmentId: String): Result<Unit> = runCatchingIo {
        require(appointmentId.isNotBlank()) { "Identifiant de rendez-vous vide" }
        requireUser()
        request(
            "PATCH",
            "/api/collections/appointments/records/${encode(appointmentId)}",
            JSONObject().put("status", "CANCELLED"),
            auth = true
        )
        refreshTick.value++
        Unit
    }

    // ---------- Favoris ----------

    override fun observeFavorites(userId: String): Flow<List<CloudFavoriteSalon>> = polling {
        listRecords("favorites", filter = "user=${quote(userId)}", sort = "-created", auth = true)
            .map(::parseFavorite)
    }

    override suspend fun addFavorite(establishment: Establishment): Result<Unit> = runCatchingIo {
        val user = requireUser()
        val body = JSONObject()
            .put("user", user.id)
            .put("establishmentId", establishment.id.take(80))
            .put("establishmentNameFr", establishment.nameFr.take(120))
            .put("establishmentNameAr", establishment.nameAr.take(120))
            .put("establishmentNameEn", establishment.nameEn.take(120))
            .put("communeNameFr", establishment.communeNameFr.take(120))
            .put("communeNameAr", establishment.communeNameAr.take(120))
            .put("communeNameEn", establishment.communeNameEn.take(120))
            .put("wilayaCode", establishment.wilayaCode.coerceIn(1, 58))
            .put("rating", establishment.rating.coerceIn(0.0, 5.0))
            .put("reviewCount", establishment.reviewCount.coerceAtLeast(0))
            .put("startingPriceDzd", establishment.startingPriceDzd.coerceAtLeast(0))
            .put("heroDrawableKey", BeautizyCatalog.resolveDrawableKey(establishment.heroImageRes))
        request("POST", "/api/collections/favorites/records", body, auth = true)
        refreshTick.value++
        Unit
    }

    override suspend fun removeFavorite(establishmentId: String): Result<Unit> = runCatchingIo {
        val user = requireUser()
        val matches = listRecords(
            "favorites",
            filter = "user=${quote(user.id)} && establishmentId=${quote(establishmentId)}",
            sort = null,
            auth = true
        )
        for (item in matches) {
            request("DELETE", "/api/collections/favorites/records/${encode(item.getString("id"))}", null, auth = true)
        }
        refreshTick.value++
        Unit
    }

    // ---------- Administration ----------
    // Les règles du serveur (1765590000_beautizy_app_admin.js) n'autorisent ces
    // appels qu'à un compte ayant le rôle ADMIN ; sinon le serveur refuse.

    override suspend fun listAccountRequests(): Result<List<DzManagedUser>> = runCatchingIo {
        requireUser()
        listRecords("users", filter = "requestedRole != \"\"", sort = "created", auth = true)
            .map(::parseManagedUser)
            .filter { it.requestedRole.isNotEmpty() }
    }

    override suspend fun decideAccountRequest(user: DzManagedUser, approve: Boolean): Result<Unit> = runCatchingIo {
        requireUser()
        val role = AccountTypeRequest.sanitize(user.requestedRole)
        val body = JSONObject().put("requestedRole", "")
        if (approve) {
            require(role.isNotEmpty()) { "Cette demande n'est plus valable." }
            val roles = (user.approvedRoles.filter { it == "PROFESSIONAL" || it == "MERCHANT" } + role).distinct()
            body.put("approvedRoles", JSONArray(roles))
        }
        request("PATCH", "/api/collections/users/records/${encode(user.id)}", body, auth = true)
        Unit
    }

    override suspend fun listServerSalons(): Result<List<DzServerSalon>> = runCatchingIo {
        listRecords("establishments", filter = null, sort = "nameFr", auth = false).map(::parseServerSalon)
    }

    override suspend fun addServerSalon(input: DzSalonInput): Result<DzServerSalon> = runCatchingIo {
        requireUser()
        input.validationError()?.let { throw IllegalArgumentException(it) }
        val phone = input.phone.trim().takeIf { it.isNotEmpty() }?.let { AlgerianValidation.formatAlgerianPhone(it) }.orEmpty()
        val body = JSONObject()
            .put("slug", input.slug(java.util.UUID.randomUUID().toString()))
            .put("nameFr", input.nameFr.trim())
            .put("nameAr", input.nameAr.trim())
            .put("wilayaCode", input.wilayaCode)
            .put("communeNameFr", input.communeNameFr.trim().take(120))
            .put("addressFr", input.addressFr.trim())
            .put("phone", phone)
            .put("categoryIds", JSONArray(listOf(input.categoryId.ifBlank { "cat_coiffure" })))
        val created = request("POST", "/api/collections/establishments/records", body, auth = true)
        refreshTick.value = refreshTick.value + 1
        parseServerSalon(created)
    }

    override suspend fun deleteServerSalon(recordId: String): Result<Unit> = runCatchingIo {
        requireUser()
        request("DELETE", "/api/collections/establishments/records/${encode(recordId)}", null, auth = true)
        refreshTick.value = refreshTick.value + 1
        Unit
    }

    // ---------- Outils ----------

    private fun requireUser(): DzUser =
        _currentUser.value ?: throw IllegalStateException("Connectez-vous à votre compte BEAUTIZY d'abord.")

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> polling(fetch: suspend () -> T): Flow<T> =
        refreshTick.flatMapLatest {
            flow {
                while (true) {
                    emit(withContext(Dispatchers.IO) { fetch() })
                    delay(pollIntervalMs)
                }
            }
        }

    private suspend fun <T> runCatchingIo(block: suspend () -> T): Result<T> = try {
        Result.success(withContext(Dispatchers.IO) { block() })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Requête serveur échouée : ${e.message}")
        Result.failure(e)
    }

    private suspend fun listRecords(
        collection: String,
        filter: String?,
        sort: String?,
        auth: Boolean
    ): List<JSONObject> {
        val result = mutableListOf<JSONObject>()
        var page = 1
        while (true) {
            val query = buildString {
                append("?page=").append(page).append("&perPage=200&skipTotal=1")
                if (filter != null) append("&filter=").append(encode(filter))
                if (sort != null) append("&sort=").append(encode(sort))
            }
            val json = request("GET", "/api/collections/$collection/records$query", null, auth)
            val items = json.optJSONArray("items") ?: JSONArray()
            for (i in 0 until items.length()) result.add(items.getJSONObject(i))
            if (items.length() < 200 || page >= 20) break
            page++
        }
        return result
    }

    private suspend fun request(method: String, path: String, body: JSONObject?, auth: Boolean): JSONObject =
        withContext(Dispatchers.IO) {
            val headers = mutableMapOf("Accept" to "application/json")
            if (auth) {
                headers["Authorization"] = token ?: throw IllegalStateException("Session expirée : reconnectez-vous.")
            }
            if (body != null) headers["Content-Type"] = "application/json; charset=utf-8"
            val response = transport.execute(method, base + path, headers, body?.toString(), timeoutMs)
            if (response.status == 401 && auth) {
                // Jeton refusé : on ferme la session locale.
                token = null
                sessionStore.clear()
                _currentUser.value = null
            }
            if (response.status !in 200..299) {
                val message = try { JSONObject(response.body).optString("message") } catch (_: Exception) { "" }
                throw DzServerException(response.status, message.ifBlank { "Erreur serveur (${response.status})" })
            }
            if (response.body.isBlank()) JSONObject() else JSONObject(response.body)
        }

    companion object {
        private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

        /** Met une valeur entre guillemets pour un filtre PocketBase, sans injection possible. */
        fun quote(value: String): String =
            "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

        private val pbDateFormats = listOf("yyyy-MM-dd HH:mm:ss.SSS'Z'", "yyyy-MM-dd HH:mm:ss'Z'")

        fun parseDateMillis(raw: String?): Long? {
            if (raw.isNullOrBlank()) return null
            for (pattern in pbDateFormats) {
                try {
                    val fmt = SimpleDateFormat(pattern, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
                    return fmt.parse(raw)?.time
                } catch (_: Exception) {
                }
            }
            return null
        }

        fun parseUser(obj: JSONObject): DzUser = DzUser(
            id = obj.getString("id"),
            email = obj.optString("email"),
            name = obj.optString("name"),
            requestedRole = AccountTypeRequest.sanitize(obj.optString("requestedRole")),
            approvedRoles = obj.optJSONArray("approvedRoles")?.let { arr ->
                (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
            } ?: emptyList()
        )

        fun parseManagedUser(obj: JSONObject): DzManagedUser = DzManagedUser(
            id = obj.getString("id"),
            name = obj.optString("name").ifBlank { "Sans nom" },
            requestedRole = AccountTypeRequest.sanitize(obj.optString("requestedRole")),
            approvedRoles = obj.optJSONArray("approvedRoles")?.let { arr ->
                (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
            } ?: emptyList(),
            createdLabel = obj.optString("created").take(10)
        )

        fun parseServerSalon(obj: JSONObject): DzServerSalon = DzServerSalon(
            recordId = obj.getString("id"),
            slug = obj.optString("slug"),
            nameFr = obj.optString("nameFr"),
            wilayaCode = obj.optInt("wilayaCode", 0),
            communeNameFr = obj.optString("communeNameFr"),
            addressFr = obj.optString("addressFr"),
            phone = obj.optString("phone")
        )

        fun parseEstablishmentDoc(obj: JSONObject): CloudEstablishmentDoc {
            val cats = obj.optJSONArray("categoryIds")
            val categoryIds = if (cats == null) emptyList() else (0 until cats.length()).map { cats.optString(it) }
            return CloudEstablishmentDoc(
                id = obj.optString("slug").ifBlank { obj.optString("id") },
                nameFr = obj.optString("nameFr"),
                nameAr = obj.optString("nameAr"),
                nameEn = obj.optString("nameEn"),
                taglineFr = obj.optString("taglineFr"),
                taglineAr = obj.optString("taglineAr"),
                taglineEn = obj.optString("taglineEn"),
                wilayaCode = obj.optLong("wilayaCode", 31L),
                communeNameFr = obj.optString("communeNameFr"),
                communeNameAr = obj.optString("communeNameAr"),
                communeNameEn = obj.optString("communeNameEn"),
                addressFr = obj.optString("addressFr"),
                addressAr = obj.optString("addressAr"),
                addressEn = obj.optString("addressEn"),
                openingHoursFr = obj.optString("openingHoursFr"),
                openingHoursAr = obj.optString("openingHoursAr"),
                openingHoursEn = obj.optString("openingHoursEn"),
                categoryIds = categoryIds,
                rating = obj.optDouble("rating", 5.0),
                reviewCount = obj.optLong("reviewCount", 0L),
                phone = obj.optString("phone"),
                startingPriceDzd = obj.optLong("startingPriceDzd", 1500L),
                heroDrawableKey = obj.optString("heroDrawableKey").ifBlank { "salon_luxury_spa" }
            )
        }

        fun parseAppointment(obj: JSONObject): CloudAppointment = CloudAppointment(
            id = obj.getString("id"),
            userId = obj.optString("user"),
            ticketCode = obj.optString("ticketCode"),
            establishmentId = obj.optString("establishmentId"),
            establishmentNameFr = obj.optString("establishmentNameFr"),
            establishmentNameAr = obj.optString("establishmentNameAr"),
            establishmentNameEn = obj.optString("establishmentNameEn"),
            serviceId = obj.optString("serviceId"),
            serviceNameFr = obj.optString("serviceNameFr"),
            serviceNameAr = obj.optString("serviceNameAr"),
            serviceNameEn = obj.optString("serviceNameEn"),
            stylistNameFr = obj.optString("stylistNameFr"),
            stylistNameAr = obj.optString("stylistNameAr"),
            dateLabel = obj.optString("dateLabel"),
            timeSlot = obj.optString("timeSlot"),
            priceDzd = obj.optLong("priceDzd", 0L),
            status = obj.optString("status").ifBlank { "UPCOMING" },
            notes = obj.optString("notes"),
            createdAtMillis = parseDateMillis(obj.optString("created")),
            updatedAtMillis = parseDateMillis(obj.optString("updated"))
        )

        fun parseFavorite(obj: JSONObject): CloudFavoriteSalon = CloudFavoriteSalon(
            id = obj.getString("id"),
            userId = obj.optString("user"),
            establishmentId = obj.optString("establishmentId"),
            establishmentNameFr = obj.optString("establishmentNameFr"),
            establishmentNameAr = obj.optString("establishmentNameAr"),
            establishmentNameEn = obj.optString("establishmentNameEn"),
            communeNameFr = obj.optString("communeNameFr"),
            communeNameAr = obj.optString("communeNameAr"),
            communeNameEn = obj.optString("communeNameEn"),
            wilayaCode = obj.optLong("wilayaCode", 31L),
            rating = obj.optDouble("rating", 4.8),
            reviewCount = obj.optLong("reviewCount", 0L),
            startingPriceDzd = obj.optLong("startingPriceDzd", 0L),
            heroDrawableKey = obj.optString("heroDrawableKey").ifBlank { "hero_oran" },
            createdAtMillis = parseDateMillis(obj.optString("created"))
        )
    }
}
