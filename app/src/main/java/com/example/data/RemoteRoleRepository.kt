package com.example.data

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * LOT 1 — Server-side role source: Firestore document `roles/{uid}`.
 *
 * - Roles are granted and revoked ONLY from the Firebase console (see docs/ROLES_ADMIN.md).
 * - firestore.rules forbid any client write on the roles collection; the app only reads its own document.
 * - Missing document, inactive document, read error or no Firebase => CUSTOMER only.
 * - ADMIN is never granted by default.
 */
data class RemoteRoleGrant(
    val roles: Set<BusinessRole>,
    val establishmentIds: List<String>,
    val merchantShopIds: List<String>
) {
    val authorizedRolesCsv: String
        get() = BusinessRole.entries.filter { it in roles }.joinToString(",") { it.code }

    companion object {
        /** The only grant ever applied without a server document. */
        val CUSTOMER_ONLY = RemoteRoleGrant(setOf(BusinessRole.CUSTOMER), emptyList(), emptyList())

        /**
         * Pure mapping of a raw `roles/{uid}` document to a grant. Unknown role names are ignored,
         * CUSTOMER is always included, and a document without `active == true` grants nothing more.
         */
        fun fromDocument(data: Map<String, Any?>?): RemoteRoleGrant {
            if (data == null || data["active"] != true) return CUSTOMER_ONLY
            val rawRoles = (data["roles"] as? List<*>).orEmpty()
            val parsed = rawRoles.mapNotNull { token ->
                val clean = (token as? String)?.trim()?.uppercase() ?: return@mapNotNull null
                BusinessRole.entries.find { it.code == clean }
            }.toSet()
            return RemoteRoleGrant(
                roles = parsed + BusinessRole.CUSTOMER,
                establishmentIds = stringList(data["establishmentIds"]),
                merchantShopIds = stringList(data["merchantShopIds"])
            )
        }

        private fun stringList(value: Any?): List<String> =
            (value as? List<*>).orEmpty().mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
    }
}

class RemoteRoleRepository(private val db: FirebaseFirestore) {

    /** Reads `roles/{uid}` once from the server. Any failure degrades to CUSTOMER only. */
    suspend fun fetchGrant(uid: String): RemoteRoleGrant {
        return try {
            val snapshot = db.collection(COLLECTION).document(uid).get().await()
            RemoteRoleGrant.fromDocument(if (snapshot.exists()) snapshot.data else null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read role document, falling back to CUSTOMER: ${e.message}")
            RemoteRoleGrant.CUSTOMER_ONLY
        }
    }

    companion object {
        const val COLLECTION = "roles"
        private const val TAG = "RemoteRoleRepository"
    }
}
