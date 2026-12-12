package com.example.data

import android.content.Context
import com.example.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.net.URI

/** Utilisateur connecté au serveur BEAUTIZY. */
data class DzUser(
    val id: String,
    val email: String,
    val name: String,
    /** Espace demandé à l'inscription (PROFESSIONAL ou MERCHANT), "" pour un client. */
    val requestedRole: String = "",
    /** Espaces accordés par un administrateur du serveur. Jamais choisis par l'utilisateur. */
    val approvedRoles: List<String> = emptyList()
)

/** Types de compte qu'on peut demander à l'inscription. « ADMIN » ne se demande jamais. */
object AccountTypeRequest {
    const val CUSTOMER = ""
    const val PROFESSIONAL = "PROFESSIONAL"
    const val MERCHANT = "MERCHANT"

    /** Garde seulement une demande permise ; tout le reste (dont ADMIN) devient client. */
    fun sanitize(raw: String?): String = when (raw?.trim()?.uppercase()) {
        PROFESSIONAL -> PROFESSIONAL
        MERCHANT -> MERCHANT
        else -> CUSTOMER
    }

    /** Rôles utilisables : toujours CUSTOMER, plus ceux qu'un administrateur a accordés. */
    fun authorizedRolesCsv(approvedRoles: List<String>): String {
        val known = setOf("PROFESSIONAL", "MERCHANT", "ADMIN")
        val granted = approvedRoles.map { it.trim().uppercase() }.filter { it in known }.distinct()
        return (listOf("CUSTOMER") + granted).joinToString(",")
    }
}

/**
 * Accès aux données « cloud » de BEAUTIZY.
 *
 * Deux implémentations, et aucune ne parle à Google/Firebase :
 * - [LocalOnlyBackend] : pas de serveur, les données restent sur le téléphone (Room).
 * - [PocketBaseBackend] : serveur PocketBase auto-hébergé chez un hébergeur en Algérie.
 */
interface DzBackend {
    /** Vrai quand un serveur est configuré (sinon mode local). */
    val isServerMode: Boolean

    /** Adresse du serveur, ou null en mode local. */
    val serverUrl: String?

    val currentUser: StateFlow<DzUser?>

    suspend fun signIn(email: String, password: String): Result<DzUser>
    suspend fun signUp(email: String, password: String, name: String, requestedRole: String = ""): Result<DzUser>
    suspend fun signOut()

    fun observeEstablishments(wilayaCode: Int?, categoryId: String?): Flow<List<Establishment>>

    fun observeAppointments(userId: String): Flow<List<CloudAppointment>>
    suspend fun createAppointment(draft: AppointmentDraft): Result<String>
    suspend fun cancelAppointment(appointmentId: String): Result<Unit>

    fun observeFavorites(userId: String): Flow<List<CloudFavoriteSalon>>
    suspend fun addFavorite(establishment: Establishment): Result<Unit>
    suspend fun removeFavorite(establishmentId: String): Result<Unit>

    // ---------- Administration (compte avec le rôle ADMIN accordé par le serveur) ----------
    // Le serveur vérifie le rôle à chaque requête : l'app ne fait qu'afficher.

    /** Comptes qui attendent la validation d'un espace Marchand ou Professionnel. */
    suspend fun listAccountRequests(): Result<List<DzManagedUser>> =
        Result.failure(DzBackendNotConfiguredException())

    /** Accorde l'espace demandé (approve = true) ou refuse la demande. */
    suspend fun decideAccountRequest(user: DzManagedUser, approve: Boolean): Result<Unit> =
        Result.failure(DzBackendNotConfiguredException())

    /** Salons réellement enregistrés sur le serveur (sans le catalogue intégré). */
    suspend fun listServerSalons(): Result<List<DzServerSalon>> =
        Result.failure(DzBackendNotConfiguredException())

    suspend fun addServerSalon(input: DzSalonInput): Result<DzServerSalon> =
        Result.failure(DzBackendNotConfiguredException())

    suspend fun deleteServerSalon(recordId: String): Result<Unit> =
        Result.failure(DzBackendNotConfiguredException())
}

/** État de l'onglet « Serveur » de l'espace administrateur. */
data class ServerAdminUiState(
    val isServerMode: Boolean = false,
    val loading: Boolean = false,
    val requests: List<DzManagedUser> = emptyList(),
    val salons: List<DzServerSalon> = emptyList(),
    val message: String? = null,
    val isError: Boolean = false
)

/** Un compte vu par l'administrateur : jamais l'e-mail ni le mot de passe. */
data class DzManagedUser(
    val id: String,
    val name: String,
    val requestedRole: String,
    val approvedRoles: List<String>,
    val createdLabel: String
)

/** Un salon tel qu'enregistré sur le serveur. */
data class DzServerSalon(
    val recordId: String,
    val slug: String,
    val nameFr: String,
    val wilayaCode: Int,
    val communeNameFr: String,
    val addressFr: String,
    val phone: String
)

/** Saisie d'un nouveau salon par l'administrateur. */
data class DzSalonInput(
    val nameFr: String,
    val nameAr: String,
    val wilayaCode: Int,
    val communeNameFr: String,
    val addressFr: String,
    val phone: String,
    val categoryId: String
) {
    /** Texte d'erreur à afficher, ou null si la saisie est valide. */
    fun validationError(): String? = when {
        nameFr.isBlank() -> "Le nom du salon est obligatoire."
        nameFr.trim().length > 160 || nameAr.trim().length > 160 -> "Nom trop long (160 caractères au plus)."
        wilayaCode !in 1..58 -> "Choisissez une wilaya (1 à 58)."
        addressFr.trim().length > 240 -> "Adresse trop longue (240 caractères au plus)."
        phone.isNotBlank() && !AlgerianValidation.isValidAlgerianPhone(AlgerianValidation.formatAlgerianPhone(phone)) ->
            "Numéro de téléphone algérien invalide."
        else -> null
    }

    /** Identifiant lisible et unique, tiré du nom (ex. « salon-yasmine-oran-k3f9 »). */
    fun slug(suffix: String): String {
        val base = java.text.Normalizer.normalize(nameFr.trim().lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(60)
            .ifBlank { "salon" }
        return "$base-${suffix.lowercase().filter { it.isLetterOrDigit() }.take(8)}"
    }
}

/** Données d'un rendez-vous à créer (le propriétaire est toujours l'utilisateur connecté). */
data class AppointmentDraft(
    val ticketCode: String,
    val establishmentId: String,
    val establishmentNameFr: String,
    val establishmentNameAr: String,
    val establishmentNameEn: String,
    val serviceId: String,
    val serviceNameFr: String,
    val serviceNameAr: String,
    val serviceNameEn: String,
    val stylistNameFr: String,
    val stylistNameAr: String,
    val dateLabel: String,
    val timeSlot: String,
    val priceDzd: Long,
    val notes: String
)

class DzBackendNotConfiguredException :
    IllegalStateException("Mode local : aucun serveur BEAUTIZY n'est configuré dans cette version.")

object DzBackendConfig {
    /**
     * Valide l'adresse du serveur. Seul HTTPS est accepté, sans identifiants dans l'adresse.
     * Renvoie l'adresse normalisée (sans « / » final) ou null si vide ou invalide.
     */
    fun normalizeServerUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val uri = try { URI(trimmed) } catch (_: Exception) { return null }
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (uri.host.isNullOrBlank()) return null
        if (uri.rawUserInfo != null || uri.rawQuery != null || uri.rawFragment != null) return null
        return trimmed
    }

    fun create(context: Context): DzBackend {
        val url = normalizeServerUrl(BuildConfig.DZ_BACKEND_URL)
        return if (url == null) {
            LocalOnlyBackend()
        } else {
            PocketBaseBackend(
                baseUrl = url,
                sessionStore = SharedPrefsSessionStore(context.applicationContext)
            )
        }
    }
}
