package com.example.data

/**
 * PHASE O2 — Domain & Repository Security Guard for the 4 Business Workspaces.
 *
 * Enforces permissions in business logic and data operations — never relying solely on UI visibility.
 * Note on Local Security Architecture (0 DA / Offline-First):
 * Because BEAUTIZY DZ currently runs without a mandatory remote authentication server,
 * this guard enforces strict local workspace isolation, ownership checks, role-transition authorization,
 * and mandatory administrative audit reasons. It never claims to be a remote JWT/OAuth server session.
 */
enum class BusinessRole(val code: String) {
    CUSTOMER("CUSTOMER"),
    PROFESSIONAL("PROFESSIONAL"),
    MERCHANT("MERCHANT"),
    ADMIN("ADMIN");

    companion object {
        fun fromCode(code: String): BusinessRole {
            return entries.find { it.code.equals(code.trim(), ignoreCase = true) } ?: CUSTOMER
        }
    }
}

enum class ProtectedPermission {
    // Customer scope
    CUSTOMER_MANAGE_OWN_PROFILE,
    CUSTOMER_BOOK_AND_RESCHEDULE_OWN,
    CUSTOMER_ORDER_AND_FAVORITES_OWN,

    // Professional scope
    PRO_EDIT_OWN_ESTABLISHMENT,
    PRO_MANAGE_OWN_SERVICES,
    PRO_MANAGE_OWN_APPOINTMENTS,
    PRO_MANAGE_OWN_CLIENTS_AND_TEAM,

    // Merchant scope
    MERCHANT_POS_CHECKOUT,
    MERCHANT_MANAGE_OWN_STOCK_AND_PRICES,
    MERCHANT_MANAGE_OWN_ORDERS_AND_SUPPLIERS,
    MERCHANT_MANAGE_OWN_FINANCES_AND_EXPORT,

    // National Administration scope
    ADMIN_MODERATE_ESTABLISHMENT,
    ADMIN_MODERATE_USER_ACCOUNT,
    ADMIN_MANAGE_NATIONAL_CATEGORIES,
    ADMIN_VIEW_AUDIT_TRAIL,
    // A device backup holds every account's data on this phone, so only the administrator makes or restores one.
    ADMIN_MANAGE_DEVICE_BACKUPS,
    // The local sync queue and the active role/salon/shop identifiers are technical details for the administrator.
    ADMIN_VIEW_DEVICE_DIAGNOSTICS
}

sealed class SecurityCheckResult {
    data object Allowed : SecurityCheckResult()
    data class Denied(val reasonFr: String, val reasonAr: String, val reasonEn: String) : SecurityCheckResult() {
        fun messageForLang(langCode: String): String = when (langCode) {
            "ar" -> reasonAr
            "en" -> reasonEn
            else -> reasonFr
        }
    }
}

object RoleSecurityManager {

    private val rolePermissions: Map<BusinessRole, Set<ProtectedPermission>> = mapOf(
        BusinessRole.CUSTOMER to setOf(
            ProtectedPermission.CUSTOMER_MANAGE_OWN_PROFILE,
            ProtectedPermission.CUSTOMER_BOOK_AND_RESCHEDULE_OWN,
            ProtectedPermission.CUSTOMER_ORDER_AND_FAVORITES_OWN
        ),
        BusinessRole.PROFESSIONAL to setOf(
            ProtectedPermission.CUSTOMER_MANAGE_OWN_PROFILE,
            ProtectedPermission.PRO_EDIT_OWN_ESTABLISHMENT,
            ProtectedPermission.PRO_MANAGE_OWN_SERVICES,
            ProtectedPermission.PRO_MANAGE_OWN_APPOINTMENTS,
            ProtectedPermission.PRO_MANAGE_OWN_CLIENTS_AND_TEAM
        ),
        BusinessRole.MERCHANT to setOf(
            ProtectedPermission.CUSTOMER_MANAGE_OWN_PROFILE,
            ProtectedPermission.MERCHANT_POS_CHECKOUT,
            ProtectedPermission.MERCHANT_MANAGE_OWN_STOCK_AND_PRICES,
            ProtectedPermission.MERCHANT_MANAGE_OWN_ORDERS_AND_SUPPLIERS,
            ProtectedPermission.MERCHANT_MANAGE_OWN_FINANCES_AND_EXPORT
        ),
        BusinessRole.ADMIN to setOf(
            ProtectedPermission.CUSTOMER_MANAGE_OWN_PROFILE,
            ProtectedPermission.ADMIN_MODERATE_ESTABLISHMENT,
            ProtectedPermission.ADMIN_MODERATE_USER_ACCOUNT,
            ProtectedPermission.ADMIN_MANAGE_NATIONAL_CATEGORIES,
            ProtectedPermission.ADMIN_VIEW_AUDIT_TRAIL,
            ProtectedPermission.ADMIN_MANAGE_DEVICE_BACKUPS,
            ProtectedPermission.ADMIN_VIEW_DEVICE_DIAGNOSTICS
        )
    )

    fun parseAuthorizedRoles(authorizedRolesCsv: String): Set<BusinessRole> {
        return authorizedRolesCsv
            .split(",")
            .mapNotNull { token ->
                val clean = token.trim().uppercase()
                BusinessRole.entries.find { it.code == clean }
            }
            .toSet()
            .ifEmpty { setOf(BusinessRole.CUSTOMER) }
    }

    /**
     * Verifies whether a user is allowed to switch to [targetRoleCode].
     * Prevents role escalation if the account is not granted that workspace in [prefs.authorizedRolesCsv].
     */
    fun canTransitionToRole(prefs: UserPreferencesState, targetRoleCode: String): SecurityCheckResult {
        val target = BusinessRole.fromCode(targetRoleCode)
        val allowedRoles = parseAuthorizedRoles(prefs.authorizedRolesCsv)
        return if (allowedRoles.contains(target)) {
            SecurityCheckResult.Allowed
        } else {
            SecurityCheckResult.Denied(
                reasonFr = "Accès refusé : votre profil local n'est pas habilité pour l'espace ${target.code}.",
                reasonAr = "تم رفض الوصول: حسابك المحلي غير مرخص للدخول إلى فضاء ${target.code}.",
                reasonEn = "Access denied: your local profile is not authorized for role ${target.code}."
            )
        }
    }

    /**
     * Verifies whether the current active role holds [permission].
     */
    fun checkPermission(prefs: UserPreferencesState, permission: ProtectedPermission): SecurityCheckResult {
        val currentRole = BusinessRole.fromCode(prefs.activeRole)
        val allowedRoles = parseAuthorizedRoles(prefs.authorizedRolesCsv)
        if (!allowedRoles.contains(currentRole)) {
            return SecurityCheckResult.Denied(
                reasonFr = "Violation de rôle détectée : rôle actif (${currentRole.code}) non autorisé.",
                reasonAr = "خطأ أمني: الدور النشط (${currentRole.code}) غير مرخص.",
                reasonEn = "Role security violation: active role (${currentRole.code}) is not authorized."
            )
        }
        val granted = rolePermissions[currentRole].orEmpty().contains(permission)
        return if (granted) {
            SecurityCheckResult.Allowed
        } else {
            SecurityCheckResult.Denied(
                reasonFr = "Opération bloquée : l'espace ${currentRole.code} ne possède pas la permission ${permission.name}.",
                reasonAr = "عملية مرفوضة: فضاء ${currentRole.code} لا يملك صلاحية ${permission.name}.",
                reasonEn = "Operation blocked: workspace ${currentRole.code} lacks permission ${permission.name}."
            )
        }
    }

    /**
     * Whether the settings screen shows the device backup card and the sync diagnostics card.
     * Only an authorized ADMIN sees them; customers, professionals and merchants never do.
     */
    fun canSeeDeviceTechnicalTools(prefs: UserPreferencesState): Boolean =
        checkPermission(prefs, ProtectedPermission.ADMIN_MANAGE_DEVICE_BACKUPS) is SecurityCheckResult.Allowed &&
            checkPermission(prefs, ProtectedPermission.ADMIN_VIEW_DEVICE_DIAGNOSTICS) is SecurityCheckResult.Allowed

    /** Workspaces this profile may open, in display order. A plain customer only gets CUSTOMER. */
    fun switchableRoles(prefs: UserPreferencesState): List<BusinessRole> {
        val allowed = parseAuthorizedRoles(prefs.authorizedRolesCsv)
        return BusinessRole.entries.filter { it in allowed }
    }

    /** Whether the Pro, Merchant or Admin entry for [role] is shown: only to a profile granted that workspace. */
    fun canOpenWorkspace(prefs: UserPreferencesState, role: BusinessRole): Boolean =
        role in parseAuthorizedRoles(prefs.authorizedRolesCsv)

    /** The workspace switcher only appears when there is more than one workspace to switch between. */
    fun showsWorkspaceSwitcher(prefs: UserPreferencesState): Boolean = switchableRoles(prefs).size > 1

    const val LOCAL_AUTH_LIMITATION_NOTICE_FR =
        "Session locale appareil (0 DA) : ce profil est stocké dans DataStore/Room sur cet appareil. Il ne s'agit pas d'une session serveur distante."
    const val LOCAL_AUTH_LIMITATION_NOTICE_AR =
        "جلسة محلية على الجهاز (0 د.ج): هذا الحساب محفوظ محلياً في Room/DataStore وليس جلسة خادم سحابي بعيد."
    const val LOCAL_AUTH_LIMITATION_NOTICE_EN =
        "On-device local session (0 DZD): this profile is stored locally in Room/DataStore and is not a remote server session."

    /**
     * Ensures a Professional can only modify data belonging to their own establishment.
     */
    fun checkProEstablishmentOwnership(
        prefs: UserPreferencesState,
        targetEstablishmentId: String,
        permission: ProtectedPermission = ProtectedPermission.PRO_EDIT_OWN_ESTABLISHMENT
    ): SecurityCheckResult {
        val permCheck = checkPermission(prefs, permission)
        if (permCheck is SecurityCheckResult.Denied) return permCheck

        return if (prefs.ownedEstablishmentId == targetEstablishmentId) {
            SecurityCheckResult.Allowed
        } else {
            SecurityCheckResult.Denied(
                reasonFr = "Isolement Pro : impossible de modifier un établissement tiers ($targetEstablishmentId).",
                reasonAr = "حماية المهنيين: لا يمكن تعديل بيانات صالون آخر ($targetEstablishmentId).",
                reasonEn = "Pro isolation: cannot modify another professional's establishment ($targetEstablishmentId)."
            )
        }
    }

    /**
     * Ensures a Merchant can only modify products/stock/finances belonging to their own shop.
     */
    fun checkMerchantShopOwnership(
        prefs: UserPreferencesState,
        targetShopId: String = prefs.ownedMerchantShopId,
        permission: ProtectedPermission = ProtectedPermission.MERCHANT_MANAGE_OWN_STOCK_AND_PRICES
    ): SecurityCheckResult {
        val permCheck = checkPermission(prefs, permission)
        if (permCheck is SecurityCheckResult.Denied) return permCheck

        return if (prefs.ownedMerchantShopId == targetShopId) {
            SecurityCheckResult.Allowed
        } else {
            SecurityCheckResult.Denied(
                reasonFr = "Isolement Commerçant : accès interdit aux données d'une autre boutique ($targetShopId).",
                reasonAr = "حماية التجار: يمنع الوصول إلى بيانات متجر آخر ($targetShopId).",
                reasonEn = "Merchant isolation: cannot modify another merchant's shop ($targetShopId)."
            )
        }
    }

    /**
     * Ensures Administrative actions (Approve, Suspend, Account Status Change) are performed by ADMIN
     * and include a mandatory traceable decision reason (minimum 4 characters).
     */
    fun checkAdminModerationAction(
        prefs: UserPreferencesState,
        permission: ProtectedPermission,
        decisionReason: String
    ): SecurityCheckResult {
        val permCheck = checkPermission(prefs, permission)
        if (permCheck is SecurityCheckResult.Denied) return permCheck

        val trimmed = decisionReason.trim()
        return if (trimmed.length >= 4) {
            SecurityCheckResult.Allowed
        } else {
            SecurityCheckResult.Denied(
                reasonFr = "Traçabilité Admin obligatoire : veuillez saisir un motif officiel (min. 4 caractères).",
                reasonAr = "التدقيق الإداري إجباري: يرجى إدخال سبب رسمي للقرار (4 أحرف على الأقل).",
                reasonEn = "Mandatory Admin Audit: please enter an official decision reason (min. 4 characters)."
            )
        }
    }

    /**
     * Phase P3 — Ensures a Customer can only view or modify an appointment belonging to their own phone/profile.
     * Prevents a customer from viewing, rescheduling, or cancelling another customer's appointment.
     */
    fun checkCustomerAppointmentOwnership(
        prefs: UserPreferencesState,
        appointmentCustomerPhone: String
    ): SecurityCheckResult {
        val permCheck = checkPermission(prefs, ProtectedPermission.CUSTOMER_BOOK_AND_RESCHEDULE_OWN)
        if (permCheck is SecurityCheckResult.Denied) return permCheck

        val activePhone = prefs.userPhone.filter { it.isDigit() }
        val targetPhone = appointmentCustomerPhone.filter { it.isDigit() }
        return if (targetPhone.isEmpty() || activePhone == targetPhone) {
            SecurityCheckResult.Allowed
        } else {
            SecurityCheckResult.Denied(
                reasonFr = "Isolement Client : accès refusé aux rendez-vous privés d'un autre client.",
                reasonAr = "حماية الزبون: يمنع الوصول إلى مواعيد زبون آخر أو تعديلها.",
                reasonEn = "Customer isolation: cannot view or modify another customer's private appointments."
            )
        }
    }

    /**
     * Phase P3 — Ensures a Customer can only view or modify an order belonging to their own phone/profile.
     */
    fun checkCustomerOrderOwnership(
        prefs: UserPreferencesState,
        orderCustomerPhone: String
    ): SecurityCheckResult {
        val permCheck = checkPermission(prefs, ProtectedPermission.CUSTOMER_ORDER_AND_FAVORITES_OWN)
        if (permCheck is SecurityCheckResult.Denied) return permCheck

        val activePhone = prefs.userPhone.filter { it.isDigit() }
        val targetPhone = orderCustomerPhone.filter { it.isDigit() }
        return if (targetPhone.isEmpty() || activePhone == targetPhone) {
            SecurityCheckResult.Allowed
        } else {
            SecurityCheckResult.Denied(
                reasonFr = "Isolement Client : accès refusé aux commandes privées d'un autre client.",
                reasonAr = "حماية الزبون: يمنع الوصول إلى طلبات زبون آخر أو تعديلها.",
                reasonEn = "Customer isolation: cannot view or modify another customer's private orders."
            )
        }
    }

    /**
     * Phase P3 — Ensures a Professional cannot read or modify private CRM/appointments of another establishment.
     */
    fun checkProPrivateDataAccess(
        prefs: UserPreferencesState,
        targetEstablishmentId: String
    ): SecurityCheckResult {
        return checkProEstablishmentOwnership(
            prefs = prefs,
            targetEstablishmentId = targetEstablishmentId,
            permission = ProtectedPermission.PRO_MANAGE_OWN_CLIENTS_AND_TEAM
        )
    }

    /**
     * Phase P3 — Ensures a Merchant cannot view or export financial ledger / transactions of another shop.
     */
    fun checkMerchantFinanceAccess(
        prefs: UserPreferencesState,
        targetShopId: String
    ): SecurityCheckResult {
        return checkMerchantShopOwnership(
            prefs = prefs,
            targetShopId = targetShopId,
            permission = ProtectedPermission.MERCHANT_MANAGE_OWN_FINANCES_AND_EXPORT
        )
    }

    /**
     * Phase P3 — Documentation claire des protections locales vs risques nécessitant un futur serveur centralisé.
     */
    val LOCAL_SECURITY_PROTECTIONS_SUMMARY: List<String> = listOf(
        "Verrouillage de la logique métier par rôle actif (CUSTOMER, PROFESSIONAL, MERCHANT, ADMIN) avant toute écriture Room.",
        "Empêchement d'escalade de rôle via authorizedRolesCsv : un compte non habilité ne peut pas activer un espace métier tiers.",
        "Isolement Client : vérification de propriété par téléphone normalisé sur les rendez-vous et commandes.",
        "Isolement Professionnel : verrouillage sur ownedEstablishmentId empêchant toute modification ou lecture CRM d'un autre salon.",
        "Isolement Commerçant : verrouillage sur ownedMerchantShopId protégeant stocks, ventes POS et bilan financier d'une autre boutique.",
        "Gouvernance Admin : journalisation obligatoire dans admin_audit_logs avec motif d'au moins 4 caractères pour toute suspension ou décision."
    )

    val CENTRALIZED_SERVER_FUTURE_REQUIREMENTS: List<String> = listOf(
        "Authentification cryptographique distante (JWT / OAuth2 / OTP SMS) pour empêcher la falsification locale sur appareil rooté.",
        "Autorisation Row-Level Security (RLS) côté serveur PostgreSQL afin qu'un appareil compromis ne puisse jamais lire les lignes d'un tiers.",
        "Signature serveur des journaux d'audit administratifs (WORM / append-only) pour garantir l'inviolabilité légale hors appareil.",
        "Validation atomique serveur des stocks multi-clients simultanés pour éviter les conditions de course entre plusieurs téléphones."
    )
}



/**
 * What a visitor without an account may see. Visitors see that an establishment exists: its name,
 * its activity and its commune, on the lists and on the map. Everything else (services and prices,
 * products, photos, team, hours, street address and phone) is for customers with an account, who
 * can also book and buy directly.
 */
object CustomerAccessPolicy {
    /** Signed in with Google, or saved their own account details on this phone. */
    fun isRegistered(prefs: UserPreferencesState): Boolean = prefs.isLoggedIn || prefs.hasRegisteredProfile

    fun isGuest(prefs: UserPreferencesState): Boolean = !isRegistered(prefs)

    /** Salon phone numbers and street addresses. */
    fun canSeeEstablishmentContacts(prefs: UserPreferencesState): Boolean = isRegistered(prefs)

    /** A salon's page and map card beyond its name, activity and commune. */
    fun canSeeEstablishmentDetails(prefs: UserPreferencesState): Boolean = isRegistered(prefs)

    /** Booking an appointment or ordering products. */
    fun canBookAndOrder(prefs: UserPreferencesState): Boolean = isRegistered(prefs)
}
