package com.example.data

/**
 * Registration of professionals (salons, beauty providers) and merchants (shops).
 *
 * A salon or a shop fills a request. The request stays PENDING until an administrator
 * approves or rejects it. Only the administrator's decision, stored on the server, grants the
 * PROFESSIONAL or MERCHANT workspace: nothing typed or saved on the phone can grant a role.
 *
 * Server side (Firestore today, PocketBase later): see `firestore.rules`
 * (`proApplications/{uid}`, `admins/{uid}`) and docs/INSCRIPTION_PRO.md.
 */
enum class ProApplicationStatus(val code: String) {
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED");

    companion object {
        fun fromCode(code: String?): ProApplicationStatus =
            entries.find { it.code.equals(code?.trim(), ignoreCase = true) } ?: PENDING
    }
}

/** What kind of business is applying. Each kind leads to exactly one workspace. */
enum class ProActivityType(
    val code: String,
    val role: BusinessRole,
    val labelFr: String,
    val labelAr: String,
    val labelEn: String
) {
    HAIR_SALON("HAIR_SALON", BusinessRole.PROFESSIONAL, "Salon de coiffure", "صالون حلاقة نسائية", "Hair salon"),
    BEAUTY_INSTITUTE("BEAUTY_INSTITUTE", BusinessRole.PROFESSIONAL, "Institut de beauté", "معهد تجميل", "Beauty institute"),
    BARBER("BARBER", BusinessRole.PROFESSIONAL, "Barbier", "حلاق رجالي", "Barber"),
    NAIL_BAR("NAIL_BAR", BusinessRole.PROFESSIONAL, "Onglerie", "تجميل الأظافر", "Nail bar"),
    SPA_HAMMAM("SPA_HAMMAM", BusinessRole.PROFESSIONAL, "Spa ou hammam", "سبا أو حمام", "Spa or hammam"),
    MAKEUP_ARTIST("MAKEUP_ARTIST", BusinessRole.PROFESSIONAL, "Maquilleuse", "خبيرة مكياج", "Makeup artist"),
    HOME_BEAUTICIAN("HOME_BEAUTICIAN", BusinessRole.PROFESSIONAL, "Esthéticienne à domicile", "تجميل في المنزل", "Home beautician"),
    COSMETICS_SHOP("COSMETICS_SHOP", BusinessRole.MERCHANT, "Boutique de cosmétiques", "متجر مستحضرات التجميل", "Cosmetics shop"),
    PERFUMERY("PERFUMERY", BusinessRole.MERCHANT, "Parfumerie", "محل عطور", "Perfumery"),
    BEAUTY_WHOLESALER("BEAUTY_WHOLESALER", BusinessRole.MERCHANT, "Grossiste beauté", "تاجر جملة لمواد التجميل", "Beauty wholesaler");

    companion object {
        fun fromCode(code: String?): ProActivityType? =
            entries.find { it.code.equals(code?.trim(), ignoreCase = true) }

        fun forRole(role: BusinessRole): List<ProActivityType> = entries.filter { it.role == role }
    }
}

/** What the applicant typed. Never contains a status or a role decision. */
data class ProApplicationDraft(
    val requestedRole: BusinessRole = BusinessRole.PROFESSIONAL,
    val activityType: ProActivityType? = null,
    val businessName: String = "",
    val contactName: String = "",
    val phone: String = "",
    val wilayaCode: Int = 0,
    val communeCode: String = "",
    val address: String = "",
    val tradeRegisterNumber: String = "",
    val message: String = ""
)

/** A request as stored on the server (or kept on the phone until it can be sent). */
data class ProApplicationRecord(
    val applicantUid: String,
    val applicantEmail: String = "",
    val draft: ProApplicationDraft,
    val status: ProApplicationStatus = ProApplicationStatus.PENDING,
    val decisionReason: String = "",
    val createdAtMillis: Long = 0L,
    val decidedAtMillis: Long = 0L
)

/** Where the applicant's request stands, as the app shows it to them. */
sealed interface ProApplicationUiState {
    /** No request on this phone or on the server. */
    data object None : ProApplicationUiState

    /** Filled in on this phone, not yet on the server (no Google session, or sending failed). */
    data class SavedOnPhone(val draft: ProApplicationDraft) : ProApplicationUiState

    /** On the server: pending, approved or rejected. */
    data class OnServer(val record: ProApplicationRecord) : ProApplicationUiState
}

enum class ProApplicationError {
    ROLE_NOT_REQUESTABLE,
    ACTIVITY_MISSING,
    ACTIVITY_DOES_NOT_MATCH_ROLE,
    BUSINESS_NAME_INVALID,
    CONTACT_NAME_INVALID,
    PHONE_INVALID,
    WILAYA_INVALID,
    COMMUNE_INVALID,
    ADDRESS_INVALID,
    TRADE_REGISTER_TOO_LONG,
    MESSAGE_TOO_LONG
}

object ProApplicationPolicy {
    const val BUSINESS_NAME_MIN = 2
    const val BUSINESS_NAME_MAX = 120
    const val CONTACT_NAME_MIN = 2
    const val CONTACT_NAME_MAX = 80
    const val ADDRESS_MIN = 5
    const val ADDRESS_MAX = 240
    const val TRADE_REGISTER_MAX = 40
    const val MESSAGE_MAX = 500
    const val DECISION_REASON_MIN = 4
    const val DECISION_REASON_MAX = 300

    /** Only these two workspaces can be asked for. ADMIN is never requestable. */
    val requestableRoles: Set<BusinessRole> = setOf(BusinessRole.PROFESSIONAL, BusinessRole.MERCHANT)

    /** Number of required items in the request form (activity, names, phone, wilaya, commune, address). */
    const val REQUIRED_ITEMS = 7

    /** How many required items are already filled correctly, for the form's progress bar. */
    fun completedRequiredItems(draft: ProApplicationDraft): Int {
        val errors = validate(draft).toSet()
        val checks = listOf(
            ProApplicationError.ACTIVITY_MISSING !in errors &&
                ProApplicationError.ACTIVITY_DOES_NOT_MATCH_ROLE !in errors,
            ProApplicationError.BUSINESS_NAME_INVALID !in errors,
            ProApplicationError.CONTACT_NAME_INVALID !in errors,
            ProApplicationError.PHONE_INVALID !in errors,
            ProApplicationError.WILAYA_INVALID !in errors,
            ProApplicationError.WILAYA_INVALID !in errors && ProApplicationError.COMMUNE_INVALID !in errors,
            ProApplicationError.ADDRESS_INVALID !in errors
        )
        return checks.count { it }
    }

    fun validate(draft: ProApplicationDraft): List<ProApplicationError> {
        val errors = mutableListOf<ProApplicationError>()
        if (draft.requestedRole !in requestableRoles) errors += ProApplicationError.ROLE_NOT_REQUESTABLE
        when {
            draft.activityType == null -> errors += ProApplicationError.ACTIVITY_MISSING
            draft.activityType.role != draft.requestedRole -> errors += ProApplicationError.ACTIVITY_DOES_NOT_MATCH_ROLE
        }
        if (draft.businessName.trim().length !in BUSINESS_NAME_MIN..BUSINESS_NAME_MAX) {
            errors += ProApplicationError.BUSINESS_NAME_INVALID
        }
        if (draft.contactName.trim().length !in CONTACT_NAME_MIN..CONTACT_NAME_MAX) {
            errors += ProApplicationError.CONTACT_NAME_INVALID
        }
        if (!AlgerianValidation.isValidAlgerianPhone(draft.phone)) errors += ProApplicationError.PHONE_INVALID
        val wilayaExists = AlgeriaGeoData.allWilayas.any { it.code == draft.wilayaCode }
        if (!wilayaExists) {
            errors += ProApplicationError.WILAYA_INVALID
        } else if (AlgeriaGeoData.getCommunesForWilaya(draft.wilayaCode).none { it.code == draft.communeCode }) {
            errors += ProApplicationError.COMMUNE_INVALID
        }
        if (draft.address.trim().length !in ADDRESS_MIN..ADDRESS_MAX) errors += ProApplicationError.ADDRESS_INVALID
        if (draft.tradeRegisterNumber.trim().length > TRADE_REGISTER_MAX) errors += ProApplicationError.TRADE_REGISTER_TOO_LONG
        if (draft.message.trim().length > MESSAGE_MAX) errors += ProApplicationError.MESSAGE_TOO_LONG
        return errors
    }

    /** Trims every field and writes the phone number in the +213 format. */
    fun normalized(draft: ProApplicationDraft): ProApplicationDraft = draft.copy(
        businessName = draft.businessName.trim(),
        contactName = draft.contactName.trim(),
        phone = AlgerianValidation.formatAlgerianPhone(draft.phone),
        address = draft.address.trim(),
        tradeRegisterNumber = draft.tradeRegisterNumber.trim(),
        message = draft.message.trim()
    )

    /**
     * The workspaces this account may open, computed ONLY from what the server says:
     * the applicant's own request as decided by an administrator, and whether the server lists
     * the account as an administrator. A request kept on the phone, or still pending, grants nothing.
     */
    fun authorizedRolesFromServer(serverRecord: ProApplicationRecord?, isServerAdmin: Boolean): Set<BusinessRole> {
        val roles = linkedSetOf(BusinessRole.CUSTOMER)
        if (serverRecord != null &&
            serverRecord.status == ProApplicationStatus.APPROVED &&
            serverRecord.draft.requestedRole in requestableRoles
        ) {
            roles += serverRecord.draft.requestedRole
        }
        if (isServerAdmin) roles += BusinessRole.ADMIN
        return roles
    }

    fun authorizedRolesCsvFromServer(serverRecord: ProApplicationRecord?, isServerAdmin: Boolean): String =
        BusinessRole.entries
            .filter { it in authorizedRolesFromServer(serverRecord, isServerAdmin) }
            .joinToString(",") { it.code }

    /**
     * The roles to keep on the phone, from what the server has answered so far for [signedInUid];
     * null means "leave the roles saved on the phone as they are".
     *
     * Before the server has answered for this account (cold start, no network, or an answer still
     * about the previous account), nothing is changed: a validated professional or an administrator
     * must not be sent back to the customer space just because the first read has not arrived yet.
     */
    fun grantedRolesCsvOrKeep(
        signedInUid: String?,
        application: ServerAnswer<ProApplicationRecord?>?,
        admin: ServerAnswer<Boolean>?
    ): String? {
        if (signedInUid.isNullOrBlank()) return BusinessRole.CUSTOMER.code
        if (application == null || admin == null) return null
        if (application.uid != signedInUid || admin.uid != signedInUid) return null
        return authorizedRolesCsvFromServer(application.value, admin.value)
    }

    /** The applicant may send a new request when they have none, or when the last one was rejected. */
    fun canSubmit(state: ProApplicationUiState): Boolean = when (state) {
        ProApplicationUiState.None -> true
        is ProApplicationUiState.SavedOnPhone -> true
        is ProApplicationUiState.OnServer -> state.record.status == ProApplicationStatus.REJECTED
    }

    fun isValidDecisionReason(reason: String): Boolean =
        reason.trim().length in DECISION_REASON_MIN..DECISION_REASON_MAX

    fun errorMessage(error: ProApplicationError, pick: (String, String, String) -> String): String = when (error) {
        ProApplicationError.ROLE_NOT_REQUESTABLE -> pick(
            "Choisissez « Professionnel » ou « Commerçant ».",
            "اختاري « مهني » أو « تاجر ».",
            "Choose “Professional” or “Merchant”."
        )
        ProApplicationError.ACTIVITY_MISSING, ProApplicationError.ACTIVITY_DOES_NOT_MATCH_ROLE -> pick(
            "Choisissez votre type d'activité.",
            "اختاري نوع النشاط.",
            "Choose your type of business."
        )
        ProApplicationError.BUSINESS_NAME_INVALID -> pick(
            "Indiquez le nom du salon ou de la boutique.",
            "أدخلي اسم الصالون أو المتجر.",
            "Enter the salon or shop name."
        )
        ProApplicationError.CONTACT_NAME_INVALID -> pick(
            "Indiquez le nom de la personne responsable.",
            "أدخلي اسم الشخص المسؤول.",
            "Enter the name of the person in charge."
        )
        ProApplicationError.PHONE_INVALID -> pick(
            "Numéro algérien invalide (ex. 0555 12 34 56).",
            "رقم جزائري غير صحيح (مثال 0555123456).",
            "Invalid Algerian number (e.g. 0555 12 34 56)."
        )
        ProApplicationError.WILAYA_INVALID -> pick("Choisissez la wilaya.", "اختاري الولاية.", "Choose the wilaya.")
        ProApplicationError.COMMUNE_INVALID -> pick("Choisissez la commune.", "اختاري البلدية.", "Choose the commune.")
        ProApplicationError.ADDRESS_INVALID -> pick(
            "Indiquez l'adresse (au moins 5 caractères).",
            "أدخلي العنوان (5 أحرف على الأقل).",
            "Enter the address (at least 5 characters)."
        )
        ProApplicationError.TRADE_REGISTER_TOO_LONG -> pick(
            "Numéro de registre de commerce trop long.",
            "رقم السجل التجاري طويل جداً.",
            "Trade register number is too long."
        )
        ProApplicationError.MESSAGE_TOO_LONG -> pick(
            "Message trop long (500 caractères au plus).",
            "الرسالة طويلة جداً (500 حرف كحد أقصى).",
            "Message too long (500 characters at most)."
        )
    }
}

/** Password rules for the "create an account" form. */
enum class PasswordCheck { OK, TOO_SHORT, NEEDS_LETTER_AND_DIGIT, MISMATCH }

object PasswordPolicy {
    const val MIN_LENGTH = 8

    fun check(password: String, confirmation: String): PasswordCheck = when {
        password.length < MIN_LENGTH -> PasswordCheck.TOO_SHORT
        password.none { it.isLetter() } || password.none { it.isDigit() } -> PasswordCheck.NEEDS_LETTER_AND_DIGIT
        password != confirmation -> PasswordCheck.MISMATCH
        else -> PasswordCheck.OK
    }

    fun message(result: PasswordCheck, pick: (String, String, String) -> String): String? = when (result) {
        PasswordCheck.OK -> null
        PasswordCheck.TOO_SHORT -> pick(
            "Le mot de passe doit contenir au moins $MIN_LENGTH caractères.",
            "يجب أن تحتوي كلمة المرور على $MIN_LENGTH أحرف على الأقل.",
            "The password must have at least $MIN_LENGTH characters."
        )
        PasswordCheck.NEEDS_LETTER_AND_DIGIT -> pick(
            "Le mot de passe doit contenir au moins une lettre et un chiffre.",
            "يجب أن تحتوي كلمة المرور على حرف ورقم على الأقل.",
            "The password must contain at least one letter and one digit."
        )
        PasswordCheck.MISMATCH -> pick(
            "Les deux mots de passe ne sont pas identiques.",
            "كلمتا المرور غير متطابقتين.",
            "The two passwords do not match."
        )
    }
}

/** What the server answered for one account ([uid]), kept with the account it is about. */
data class ServerAnswer<out T>(val uid: String, val value: T)
