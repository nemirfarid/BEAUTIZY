package com.example.data

/**
 * Links a validated professional or merchant to their own salon or shop on this phone,
 * in place of the demonstration salon (Maison Vero Luxe) and shop (Vero Botanica).
 *
 * Everything here comes from the request as the server returned it, and only once the server
 * says APPROVED for the account in use: the phone alone cannot give itself a salon.
 */
object ProWorkspaceBinding {
    /** Demonstration salon and shop, used while no validated account is linked. */
    const val DEMO_ESTABLISHMENT_ID = "est_oran_vero_akid"
    const val DEMO_SHOP_ID = "shop_vero_botanica_dz"

    private const val ESTABLISHMENT_PREFIX = "est_acc_"
    private const val SHOP_PREFIX = "shop_acc_"

    const val DEFAULT_OPENING_HOURS = "09:00 - 19:00"
    const val DEFAULT_WORKING_DAYS = "Sam,Dim,Lun,Mar,Mer,Jeu"

    /** Salon and shop the phone should show for the account in use. */
    data class Owned(val establishmentId: String, val shopId: String)

    private fun safe(uid: String): String =
        uid.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(60)

    fun establishmentIdFor(uid: String): String = ESTABLISHMENT_PREFIX + safe(uid)
    fun shopIdFor(uid: String): String = SHOP_PREFIX + safe(uid)

    /** True for a salon or shop created for an account (not the demonstration ones). */
    fun isAccountWorkspace(id: String): Boolean =
        id.startsWith(ESTABLISHMENT_PREFIX) || id.startsWith(SHOP_PREFIX)

    /** The validated request of this account, or null. */
    fun approvedRecordFor(uid: String?, record: ProApplicationRecord?): ProApplicationRecord? {
        if (uid.isNullOrBlank() || record == null) return null
        if (record.applicantUid != uid) return null
        if (record.status != ProApplicationStatus.APPROVED) return null
        if (record.draft.requestedRole != BusinessRole.PROFESSIONAL && record.draft.requestedRole != BusinessRole.MERCHANT) return null
        return record
    }

    /**
     * What the phone should use as "my salon" and "my shop".
     * - Validated professional: their own salon; validated merchant: their own shop.
     * - Otherwise: an account salon or shop left from an earlier account goes back to the
     *   demonstration one; anything else stays as it is.
     */
    fun ownedFor(uid: String?, record: ProApplicationRecord?, current: Owned): Owned {
        val approved = approvedRecordFor(uid, record)
        val resetEst = if (isAccountWorkspace(current.establishmentId)) DEMO_ESTABLISHMENT_ID else current.establishmentId
        val resetShop = if (isAccountWorkspace(current.shopId)) DEMO_SHOP_ID else current.shopId
        if (approved == null || uid == null) return Owned(resetEst, resetShop)
        return when (approved.draft.requestedRole) {
            BusinessRole.PROFESSIONAL -> Owned(establishmentIdFor(uid), resetShop)
            BusinessRole.MERCHANT -> Owned(resetEst, shopIdFor(uid))
            else -> Owned(resetEst, resetShop)
        }
    }

    /** First version of the professional's salon card, filled from the validated request. */
    fun newSalonProfile(uid: String, record: ProApplicationRecord, communeName: String): ProProfileEntity {
        val d = record.draft
        val name = d.businessName.trim().take(ProApplicationPolicy.BUSINESS_NAME_MAX)
        return ProProfileEntity(
            id = establishmentIdFor(uid),
            nameFr = name,
            nameAr = name,
            nameEn = name,
            ownerName = d.contactName.trim(),
            phone = d.phone.trim(),
            address = d.address.trim(),
            wilayaCode = d.wilayaCode,
            communeName = communeName,
            openingHours = DEFAULT_OPENING_HOURS,
            workingDaysCsv = DEFAULT_WORKING_DAYS,
            isBookingOpen = true
        )
    }
}
