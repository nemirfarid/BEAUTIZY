package com.example.data

data class CommuneLaunchDistribution(
    val communeName: String,
    val verifiedEstablishmentsCount: Int,
    val pendingEstablishmentsCount: Int,
    val appointmentsCount: Int,
    val ordersCount: Int
)

data class EstablishmentDossierInspection(
    val establishmentId: String,
    val name: String,
    val wilayaCode: Int,
    val communeName: String,
    val moderationStatus: String,
    val isOfficiallyCertified: Boolean,
    val missingOrInvalidFields: List<String>
)

data class OranLaunchDashboardMetrics(
    val launchWilayaCode: Int = 31,
    val launchWilayaNameFr: String = "Oran",
    val oranOfficialCommunesVerifiedCount: Int,
    val oranOfficialCommunesTotalCount: Int,
    val totalRegisteredEstablishments: Int,
    val verifiedEstablishmentsCount: Int,
    val pendingEstablishmentsCount: Int,
    val suspendedEstablishmentsCount: Int,
    val oranRegisteredEstablishmentsCount: Int,
    val oranVerifiedEstablishmentsCount: Int,
    val oranPendingEstablishmentsCount: Int,
    val activeProfessionalsCount: Int,
    val activeMerchantShopsCount: Int,
    val totalMerchantProductsCount: Int,
    val totalUnitsInStockCount: Int,
    val totalAppointmentsCount: Int,
    val confirmedOrCompletedAppointmentsCount: Int,
    val totalOrdersCount: Int,
    val deliveredOrShippedOrdersCount: Int,
    val oranCommuneBreakdown: List<CommuneLaunchDistribution>,
    val dossierInspections: List<EstablishmentDossierInspection>
)

/**
 * Gestionnaire de lancement progressif à Oran (Wilaya 31) & Tableau de bord de lancement — Phase P7.
 *
 * Garanties :
 * - Tous les indicateurs sont calculés EXCLUSIVEMENT à partir des enregistrements réels présents dans Room.
 * - Aucun chiffre fictif ou simulé n'est ajouté.
 * - Un établissement n'est considéré comme certifié/vérifié que si son statut dans `establishment_moderation` est `"VERIFIED"`.
 * - Détecte automatiquement les informations manquantes dans un dossier établissement (nom, gérant, téléphone, commune).
 */
object OranLaunchManager {

    const val ORAN_WILAYA_CODE = 31

    /**
     * Vérifie si un établissement bénéficie réellement d'une validation administrative officielle dans Room.
     * Ne retourne JAMAIS `true` sans enregistrement `VERIFIED` dans `establishment_moderation`.
     */
    fun isEstablishmentOfficiallyVerified(
        establishmentId: String,
        moderationRecords: List<EstablishmentModerationEntity>
    ): Boolean {
        val record = moderationRecords.find { it.establishmentId == establishmentId } ?: return false
        return record.status == "VERIFIED"
    }

    /**
     * Inspecte un dossier d'établissement et retourne la liste des informations manquantes ou non conformes.
     */
    fun inspectEstablishmentMissingFields(
        record: EstablishmentModerationEntity
    ): List<String> {
        val missing = mutableListOf<String>()
        if (record.nameFr.trim().length < 2) {
            missing.add("Nom commercial (FR) manquant")
        }
        if (record.nameAr.trim().length < 2) {
            missing.add("Nom commercial (AR) manquant")
        }
        if (record.ownerName.trim().length < 2) {
            missing.add("Nom du gérant manquant")
        }
        if (!AlgerianValidation.isValidAlgerianPhone(record.phone)) {
            missing.add("Téléphone algérien invalide")
        }
        if (record.wilayaCode !in 1..58) {
            missing.add("Code wilaya invalide")
        }
        if (record.communeNameFr.isBlank()) {
            missing.add("Commune non renseignée")
        } else {
            val verifiedCommunes = AlgeriaGeoData.getCommunesForWilaya(record.wilayaCode, verifiedOnly = true)
            val matchesVerifiedCommune = verifiedCommunes.any {
                it.nameFr.equals(record.communeNameFr.trim(), ignoreCase = true) ||
                    it.nameAr == record.communeNameAr.trim()
            }
            if (!matchesVerifiedCommune) {
                missing.add("Commune non rattachée au référentiel officiel vérifié de la wilaya ${record.wilayaCode}")
            }
        }
        return missing
    }

    /**
     * Calcule le tableau de bord local de lancement uniquement à partir des listes réelles issues de Room.
     */
    fun computeMetrics(
        establishments: List<EstablishmentModerationEntity>,
        adminUsers: List<AdminUserEntity>,
        merchantProducts: List<MerchantProductEntity>,
        appointments: List<AppointmentEntity>,
        orders: List<OrderEntity>
    ): OranLaunchDashboardMetrics {
        val oranVerifiedCommunes = AlgeriaGeoData.getCommunesForWilaya(ORAN_WILAYA_CODE, verifiedOnly = true)
        val oranAllCommunes = AlgeriaGeoData.getCommunesForWilaya(ORAN_WILAYA_CODE, verifiedOnly = false)

        val verifiedEst = establishments.filter { it.status == "VERIFIED" }
        val pendingEst = establishments.filter { it.status == "PENDING" }
        val suspendedEst = establishments.filter { it.status == "SUSPENDED" }

        val oranEstablishments = establishments.filter { it.wilayaCode == ORAN_WILAYA_CODE }
        val oranVerifiedEst = oranEstablishments.filter { it.status == "VERIFIED" }
        val oranPendingEst = oranEstablishments.filter { it.status == "PENDING" }

        val activeProsFromUsers = adminUsers.count {
            it.role == "PROFESSIONAL" && it.status == "ACTIVE"
        }
        val activeMerchantsFromUsers = adminUsers.count {
            it.role == "MERCHANT" && it.status == "ACTIVE"
        }

        val inspections = establishments.map { record ->
            val missing = inspectEstablishmentMissingFields(record)
            EstablishmentDossierInspection(
                establishmentId = record.establishmentId,
                name = record.nameFr,
                wilayaCode = record.wilayaCode,
                communeName = record.communeNameFr,
                moderationStatus = record.status,
                isOfficiallyCertified = record.status == "VERIFIED" && missing.isEmpty(),
                missingOrInvalidFields = missing
            )
        }

        // Répartition réelle par commune d'Oran
        val oranCommuneBreakdown = oranVerifiedCommunes.map { commune ->
            val estInCommune = oranEstablishments.filter {
                it.communeNameFr.equals(commune.nameFr, ignoreCase = true) ||
                    it.communeNameAr == commune.nameAr
            }
            val verifiedInCommune = estInCommune.count { it.status == "VERIFIED" }
            val pendingInCommune = estInCommune.count { it.status == "PENDING" }
            val estIdsInCommune = estInCommune.map { it.establishmentId }.toSet()

            val apptsInCommune = appointments.count { appt ->
                appt.establishmentId in estIdsInCommune ||
                    appt.establishmentNameFr.contains(commune.nameFr, ignoreCase = true)
            }
            val ordersInCommune = orders.count { order ->
                order.wilayaCode == ORAN_WILAYA_CODE &&
                    order.communeName.equals(commune.nameFr, ignoreCase = true)
            }

            CommuneLaunchDistribution(
                communeName = commune.nameFr,
                verifiedEstablishmentsCount = verifiedInCommune,
                pendingEstablishmentsCount = pendingInCommune,
                appointmentsCount = apptsInCommune,
                ordersCount = ordersInCommune
            )
        }.sortedWith(
            compareByDescending<CommuneLaunchDistribution> {
                it.verifiedEstablishmentsCount + it.pendingEstablishmentsCount + it.appointmentsCount + it.ordersCount
            }.thenBy { it.communeName }
        )

        return OranLaunchDashboardMetrics(
            oranOfficialCommunesVerifiedCount = oranVerifiedCommunes.size,
            oranOfficialCommunesTotalCount = oranAllCommunes.size,
            totalRegisteredEstablishments = establishments.size,
            verifiedEstablishmentsCount = verifiedEst.size,
            pendingEstablishmentsCount = pendingEst.size,
            suspendedEstablishmentsCount = suspendedEst.size,
            oranRegisteredEstablishmentsCount = oranEstablishments.size,
            oranVerifiedEstablishmentsCount = oranVerifiedEst.size,
            oranPendingEstablishmentsCount = oranPendingEst.size,
            activeProfessionalsCount = activeProsFromUsers,
            activeMerchantShopsCount = activeMerchantsFromUsers,
            totalMerchantProductsCount = merchantProducts.size,
            totalUnitsInStockCount = merchantProducts.sumOf { it.stockQuantity.coerceAtLeast(0) },
            totalAppointmentsCount = appointments.size,
            confirmedOrCompletedAppointmentsCount = appointments.count {
                it.status == "UPCOMING" || it.status == "COMPLETED"
            },
            totalOrdersCount = orders.size,
            deliveredOrShippedOrdersCount = orders.count {
                it.status == "DELIVERED" || it.status == "SHIPPED" || it.status == "CONFIRMED"
            },
            oranCommuneBreakdown = oranCommuneBreakdown,
            dossierInspections = inspections
        )
    }
}
