package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val TAG = "FirestoreEstRepo"

/** Most establishments read at once from Firestore. */
private const val MAX_LIST = 500L

@Keep
@IgnoreExtraProperties
data class FirestoreEstablishmentDoc(
    @DocumentId val id: String = "",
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

class FirestoreEstablishmentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val collectionRef = db.collection("establishments")

    fun observeEstablishments(): Flow<List<Establishment>> =
        observeEstablishmentsFiltered(wilayaCode = null, categoryId = null)

    fun observeEstablishmentsByWilaya(wilayaCode: Int?): Flow<List<Establishment>> =
        observeEstablishmentsFiltered(wilayaCode = wilayaCode, categoryId = null)

    fun observeEstablishmentsFiltered(
        wilayaCode: Int? = null,
        categoryId: String? = null
    ): Flow<List<Establishment>> {
        val cleanCategoryId = categoryId?.trim()?.takeIf { it.isNotEmpty() }
        // Keep Firestore query single-index safe (no composite index required when combining wilaya + category).
        val query = when {
            wilayaCode != null -> collectionRef.whereEqualTo("wilayaCode", wilayaCode.coerceIn(1, 58).toLong())
            cleanCategoryId != null -> collectionRef.whereArrayContains("categoryIds", cleanCategoryId)
            else -> collectionRef
        }
        // The establishments list does not need live updates (point 19: live only where it is
        // needed): it is read once per screen opening, and never more than MAX_LIST documents.
        return flow { emit(query.limit(MAX_LIST).get().await()) }
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        doc.toObject(
                            FirestoreEstablishmentDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.toEstablishment()
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to parse establishment doc ${doc.id}", e)
                        null
                    }
                }
                if (list.isNotEmpty()) {
                    list
                } else {
                    fallbackEstablishmentsForFilters(wilayaCode, cleanCategoryId)
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, "establishments")
                }
                emit(fallbackEstablishmentsForFilters(wilayaCode, cleanCategoryId))
            }
    }

    suspend fun seedSampleEstablishmentsIfNeeded(): Result<Unit> {
        if (!DemoDataPolicy.seedingAllowed) return Result.success(Unit)
        return try {
            if (auth.currentUser == null) {
                return Result.success(Unit)
            }
            val querySnapshot = collectionRef.limit(1).get().await()
            if (querySnapshot.isEmpty) {
                for (est in BeautizyCatalog.establishments) {
                    val docData = mapOf(
                        "nameFr" to est.nameFr,
                        "nameAr" to est.nameAr,
                        "nameEn" to est.nameEn,
                        "taglineFr" to est.taglineFr,
                        "taglineAr" to est.taglineAr,
                        "taglineEn" to est.taglineEn,
                        "wilayaCode" to est.wilayaCode.toLong(),
                        "communeNameFr" to est.communeNameFr,
                        "communeNameAr" to est.communeNameAr,
                        "communeNameEn" to est.communeNameEn,
                        "addressFr" to est.addressFr,
                        "addressAr" to est.addressAr,
                        "addressEn" to est.addressEn,
                        "openingHoursFr" to est.openingHoursFr,
                        "openingHoursAr" to est.openingHoursAr,
                        "openingHoursEn" to est.openingHoursEn,
                        "categoryIds" to est.categoryIds,
                        "rating" to est.rating,
                        "reviewCount" to est.reviewCount.toLong(),
                        "phone" to est.phone,
                        "startingPriceDzd" to est.startingPriceDzd.toLong(),
                        "heroDrawableKey" to "salon_luxury_spa",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    collectionRef.document(est.id).set(docData).await()
                }
                Log.d(TAG, "Successfully seeded sample Firestore establishments")
            } else {
                for (est in BeautizyCatalog.establishments) {
                    val docRef = collectionRef.document(est.id)
                    val existingDoc = docRef.get().await()
                    if (existingDoc.exists() && existingDoc.get("categoryIds") == null) {
                        docRef.update(
                            mapOf(
                                "categoryIds" to est.categoryIds,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "establishments")
            Result.failure(e)
        }
    }

    companion object {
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
