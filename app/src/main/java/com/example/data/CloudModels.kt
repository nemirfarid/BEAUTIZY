package com.example.data

// Modèles des données « cloud » de BEAUTIZY, indépendants de tout fournisseur.
// Ils remplacent les modèles Firestore : le serveur est désormais auto-hébergé en Algérie
// (voir server/pocketbase) ou absent (mode local, données sur le téléphone seulement).

data class CloudEstablishmentDoc(
    val id: String = "",
    val nameFr: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val taglineFr: String = "",
    val taglineAr: String = "",
    val taglineEn: String = "",
    val wilayaCode: Long = 31L,
    val communeNameFr: String = "",
    val communeNameAr: String = "",
    val communeNameEn: String = "",
    val addressFr: String = "",
    val addressAr: String = "",
    val addressEn: String = "",
    val openingHoursFr: String = "09:00 - 19:00",
    val openingHoursAr: String = "09:00 - 19:00",
    val openingHoursEn: String = "09:00 - 19:00",
    val categoryIds: List<String> = emptyList(),
    val rating: Double = 5.0,
    val reviewCount: Long = 0L,
    val phone: String = "",
    val startingPriceDzd: Long = 1500L,
    val heroDrawableKey: String = "salon_luxury_spa"
) {
    fun toEstablishment(): Establishment {
        val safeNameFr = nameFr.ifBlank { "Maison Beauté DZ" }
        val safeNameAr = nameAr.ifBlank { safeNameFr }
        val safeNameEn = nameEn.ifBlank { safeNameFr }
        val safeCommune = communeNameFr.ifBlank { "Oran" }
        val safeAddress = addressFr.ifBlank { safeCommune }
        val resolvedCategories = categoryIds
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty {
                BeautizyCatalog.establishments.find { it.id == id }?.categoryIds
                    ?: listOf("cat_hammam", "cat_coiffure")
            }
        return Establishment(
            id = id.ifBlank { "est_${System.currentTimeMillis()}" },
            nameFr = safeNameFr,
            nameAr = safeNameAr,
            nameEn = safeNameEn,
            taglineFr = taglineFr.ifBlank { "Institut de beauté & soins" },
            taglineAr = taglineAr.ifBlank { taglineFr.ifBlank { "معهد التجميل والعناية" } },
            taglineEn = taglineEn.ifBlank { taglineFr.ifBlank { "Beauty & wellness studio" } },
            wilayaCode = wilayaCode.toInt().coerceIn(1, 58),
            communeCode = "${wilayaCode.toInt().coerceIn(1, 58)}01",
            communeNameFr = safeCommune,
            communeNameAr = communeNameAr.ifBlank { safeCommune },
            communeNameEn = communeNameEn.ifBlank { safeCommune },
            addressFr = safeAddress,
            addressAr = addressAr.ifBlank { safeAddress },
            addressEn = addressEn.ifBlank { safeAddress },
            distanceKm = 1.2,
            rating = rating.coerceIn(0.0, 5.0),
            reviewCount = reviewCount.toInt().coerceAtLeast(0),
            phone = phone.ifBlank { "+213 41 00 00 00" },
            openingHoursFr = openingHoursFr.ifBlank { "Sam-Jeu : 09:00 - 19:00" },
            openingHoursAr = openingHoursAr.ifBlank { "السبت-الخميس: 09:00 - 19:00" },
            openingHoursEn = openingHoursEn.ifBlank { "Sat-Thu: 09:00 - 19:00" },
            isVerifiedDemo = true,
            categoryIds = resolvedCategories,
            startingPriceDzd = startingPriceDzd.toInt().coerceAtLeast(0),
            heroImageRes = BeautizyCatalog.resolveDrawable(heroDrawableKey)
        )
    }
}

data class CloudAppointment(
    val id: String = "",
    val userId: String = "",
    val ticketCode: String = "",
    val establishmentId: String = "",
    val establishmentNameFr: String = "",
    val establishmentNameAr: String = "",
    val establishmentNameEn: String = "",
    val serviceId: String = "",
    val serviceNameFr: String = "",
    val serviceNameAr: String = "",
    val serviceNameEn: String = "",
    val stylistNameFr: String = "",
    val stylistNameAr: String = "",
    val dateLabel: String = "",
    val timeSlot: String = "",
    val priceDzd: Long = 0L,
    val status: String = "UPCOMING", // "UPCOMING", "COMPLETED", "CANCELLED"
    val notes: String = "",
    val createdAtMillis: Long? = null,
    val updatedAtMillis: Long? = null
)

sealed interface CloudAppointmentsUiState {
    data object Unauthenticated : CloudAppointmentsUiState
    data object Loading : CloudAppointmentsUiState
    data class Success(
        val upcoming: List<CloudAppointment>,
        val past: List<CloudAppointment>
    ) : CloudAppointmentsUiState
    data class Error(val message: String) : CloudAppointmentsUiState
}

data class CloudFavoriteSalon(
    val id: String = "",
    val userId: String = "",
    val establishmentId: String = "",
    val establishmentNameFr: String = "",
    val establishmentNameAr: String = "",
    val establishmentNameEn: String = "",
    val communeNameFr: String = "",
    val communeNameAr: String = "",
    val communeNameEn: String = "",
    val wilayaCode: Long = 31L,
    val rating: Double = 4.8,
    val reviewCount: Long = 0L,
    val startingPriceDzd: Long = 0L,
    val heroDrawableKey: String = "hero_oran",
    val createdAtMillis: Long? = null
) {
    fun toEstablishment(): Establishment {
        val safeId = establishmentId.ifBlank { id }
        val catalogMatch = BeautizyCatalog.establishments.find { it.id == safeId }
        val safeWilaya = wilayaCode.toInt().coerceIn(1, 58)
        return Establishment(
            id = safeId,
            nameFr = establishmentNameFr.ifBlank { catalogMatch?.nameFr ?: safeId },
            nameAr = establishmentNameAr.ifBlank { catalogMatch?.nameAr ?: establishmentNameFr },
            nameEn = establishmentNameEn.ifBlank { catalogMatch?.nameEn ?: establishmentNameFr },
            taglineFr = catalogMatch?.taglineFr ?: "Institut BEAUTIZY favori",
            taglineAr = catalogMatch?.taglineAr ?: "صالون بيوتيزي مفضل",
            taglineEn = catalogMatch?.taglineEn ?: "Saved BEAUTIZY salon",
            wilayaCode = safeWilaya,
            communeCode = catalogMatch?.communeCode ?: "${safeWilaya.toString().padStart(2, '0')}01",
            communeNameFr = communeNameFr.ifBlank { catalogMatch?.communeNameFr ?: "Oran" },
            communeNameAr = communeNameAr.ifBlank { catalogMatch?.communeNameAr ?: communeNameFr },
            communeNameEn = communeNameEn.ifBlank { catalogMatch?.communeNameEn ?: communeNameFr },
            addressFr = catalogMatch?.addressFr ?: communeNameFr.ifBlank { "Algérie" },
            addressAr = catalogMatch?.addressAr ?: communeNameAr.ifBlank { "الجزائر" },
            addressEn = catalogMatch?.addressEn ?: communeNameEn.ifBlank { "Algeria" },
            distanceKm = catalogMatch?.distanceKm ?: 1.5,
            rating = rating.coerceIn(0.0, 5.0),
            reviewCount = reviewCount.toInt().coerceAtLeast(0),
            phone = catalogMatch?.phone ?: "+213 41 00 00 00",
            openingHoursFr = catalogMatch?.openingHoursFr ?: "Sam – Jeu : 09h00 – 20h00",
            openingHoursAr = catalogMatch?.openingHoursAr ?: "السبت – الخميس: 09:00 – 20:00",
            openingHoursEn = catalogMatch?.openingHoursEn ?: "Sat – Thu: 09:00 – 20:00",
            isVerifiedDemo = true,
            categoryIds = catalogMatch?.categoryIds ?: listOf("cat_coiffure"),
            startingPriceDzd = startingPriceDzd.toInt().coerceAtLeast(0),
            heroImageRes = BeautizyCatalog.resolveDrawable(heroDrawableKey)
        )
    }
}

sealed interface CloudFavoritesUiState {
    data object Unauthenticated : CloudFavoritesUiState
    data object Loading : CloudFavoritesUiState
    data class Success(val favorites: List<CloudFavoriteSalon>) : CloudFavoritesUiState
    data class Error(val message: String) : CloudFavoritesUiState
}

object EstablishmentFallback {
    fun fallbackEstablishmentsForWilaya(wilayaCode: Int?): List<Establishment> =
        fallbackEstablishmentsForFilters(wilayaCode = wilayaCode, categoryId = null)

    fun fallbackEstablishmentsForFilters(
        wilayaCode: Int?,
        categoryId: String?
    ): List<Establishment> {
        return BeautizyCatalog.establishments.filter { est ->
            val matchesWilaya = wilayaCode == null || est.wilayaCode == wilayaCode
            val matchesCategory = categoryId.isNullOrBlank() || est.categoryIds.contains(categoryId)
            matchesWilaya && matchesCategory
        }
    }
}

fun filterEstablishmentsByQueryAndWilaya(
    establishments: List<Establishment>,
    query: String,
    wilayaCode: Int?
): List<Establishment> = filterEstablishments(
    establishments = establishments,
    query = query,
    wilayaCode = wilayaCode,
    categoryId = null
)

fun filterEstablishments(
    establishments: List<Establishment>,
    query: String,
    wilayaCode: Int?,
    categoryId: String? = null
): List<Establishment> {
    val trimmedQuery = query.trim().lowercase()
    val cleanCategory = categoryId?.trim()?.takeIf { it.isNotEmpty() }
    return establishments.filter { est ->
        val matchesWilaya = wilayaCode == null || est.wilayaCode == wilayaCode
        if (!matchesWilaya) return@filter false
        val matchesCategory = cleanCategory == null || est.categoryIds.contains(cleanCategory)
        if (!matchesCategory) return@filter false
        if (trimmedQuery.isEmpty()) return@filter true

        val wilaya = AlgeriaGeoData.getWilayaByCode(est.wilayaCode)
        est.nameFr.lowercase().contains(trimmedQuery) ||
            est.nameAr.lowercase().contains(trimmedQuery) ||
            est.nameEn.lowercase().contains(trimmedQuery) ||
            est.taglineFr.lowercase().contains(trimmedQuery) ||
            est.taglineAr.lowercase().contains(trimmedQuery) ||
            est.taglineEn.lowercase().contains(trimmedQuery) ||
            est.communeNameFr.lowercase().contains(trimmedQuery) ||
            est.communeNameAr.lowercase().contains(trimmedQuery) ||
            est.communeNameEn.lowercase().contains(trimmedQuery) ||
            est.addressFr.lowercase().contains(trimmedQuery) ||
            est.addressAr.lowercase().contains(trimmedQuery) ||
            est.addressEn.lowercase().contains(trimmedQuery) ||
            wilaya.nameFr.lowercase().contains(trimmedQuery) ||
            wilaya.nameAr.lowercase().contains(trimmedQuery) ||
            wilaya.nameEn.lowercase().contains(trimmedQuery) ||
            wilaya.codeStr.contains(trimmedQuery) ||
            est.wilayaCode.toString() == trimmedQuery
    }
}
