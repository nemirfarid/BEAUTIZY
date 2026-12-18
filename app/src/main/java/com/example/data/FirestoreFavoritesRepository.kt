package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class FirestoreFavoriteSalon(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null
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

sealed interface FirestoreFavoritesUiState {
    data object Unauthenticated : FirestoreFavoritesUiState
    data object Loading : FirestoreFavoritesUiState
    data class Success(val favorites: List<FirestoreFavoriteSalon>) : FirestoreFavoritesUiState
    data class Error(val message: String) : FirestoreFavoritesUiState
}

class FirestoreFavoritesRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before saving favorites.")
    }

    fun observeUserFavorites(userId: String): Flow<List<FirestoreFavoriteSalon>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/favorites"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("favorites")
                // Live (the salon can confirm or cancel), but a bounded list.
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreFavoriteSalon::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addFavorite(establishment: Establishment): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/favorites/${establishment.id}"
        return try {
            val uid = requireUserId()
            val safeEstId = establishment.id.trim().take(80)
            require(safeEstId.isNotBlank() && !safeEstId.contains('/')) { "Invalid establishment ID" }
            val docRef = db.collection("users")
                .document(uid)
                .collection("favorites")
                .document(safeEstId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "establishmentId" to safeEstId,
                "establishmentNameFr" to establishment.nameFr.take(160).ifBlank { "Salon BEAUTIZY" },
                "establishmentNameAr" to establishment.nameAr.take(160),
                "establishmentNameEn" to establishment.nameEn.take(160),
                "communeNameFr" to establishment.communeNameFr.take(100),
                "communeNameAr" to establishment.communeNameAr.take(100),
                "communeNameEn" to establishment.communeNameEn.take(100),
                "wilayaCode" to establishment.wilayaCode.coerceIn(1, 58).toLong(),
                "rating" to establishment.rating.coerceIn(0.0, 5.0),
                "reviewCount" to establishment.reviewCount.coerceIn(0, 1_000_000).toLong(),
                "startingPriceDzd" to establishment.startingPriceDzd.coerceIn(0, 1_000_000).toLong(),
                "heroDrawableKey" to BeautizyCatalog.resolveDrawableKey(establishment.heroImageRes),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFavorite(establishmentId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/favorites/$establishmentId"
        return try {
            val uid = requireUserId()
            val safeEstId = establishmentId.trim().take(80)
            require(safeEstId.isNotBlank() && !safeEstId.contains('/')) { "Invalid establishment ID" }
            val docRef = db.collection("users")
                .document(uid)
                .collection("favorites")
                .document(safeEstId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
