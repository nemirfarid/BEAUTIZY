package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

/**
 * Server copy of the professional / merchant requests, in Firestore:
 *  - `proApplications/{uid}`: one request per account, written by its owner with status PENDING;
 *    only an administrator can change the status (see firestore.rules).
 *  - `admins/{uid}`: the accounts allowed to decide. Created by hand in the Firebase console,
 *    never by the app.
 */
class FirestoreProApplicationsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : ProApplicationsServer {
    companion object {
        const val COLLECTION = "proApplications"
        const val ADMINS_COLLECTION = "admins"

        fun toPayload(uid: String, email: String, draft: ProApplicationDraft): Map<String, Any> = mapOf(
            "uid" to uid,
            "email" to email.take(200),
            "requestedRole" to draft.requestedRole.code,
            "activityType" to (draft.activityType?.code ?: ""),
            "businessName" to draft.businessName.take(ProApplicationPolicy.BUSINESS_NAME_MAX),
            "contactName" to draft.contactName.take(ProApplicationPolicy.CONTACT_NAME_MAX),
            "phone" to draft.phone.take(40),
            "wilayaCode" to draft.wilayaCode.toLong(),
            "communeCode" to draft.communeCode.take(10),
            "address" to draft.address.take(ProApplicationPolicy.ADDRESS_MAX),
            "tradeRegisterNumber" to draft.tradeRegisterNumber.take(ProApplicationPolicy.TRADE_REGISTER_MAX),
            "message" to draft.message.take(ProApplicationPolicy.MESSAGE_MAX),
            "status" to ProApplicationStatus.PENDING.code
        )

        fun fromFields(uid: String, data: Map<String, Any?>): ProApplicationRecord = ProApplicationRecord(
            applicantUid = uid,
            applicantEmail = data["email"] as? String ?: "",
            draft = ProApplicationDraft(
                requestedRole = BusinessRole.fromCode(data["requestedRole"] as? String ?: ""),
                activityType = ProActivityType.fromCode(data["activityType"] as? String),
                businessName = data["businessName"] as? String ?: "",
                contactName = data["contactName"] as? String ?: "",
                phone = data["phone"] as? String ?: "",
                wilayaCode = (data["wilayaCode"] as? Number)?.toInt() ?: 0,
                communeCode = data["communeCode"] as? String ?: "",
                address = data["address"] as? String ?: "",
                tradeRegisterNumber = data["tradeRegisterNumber"] as? String ?: "",
                message = data["message"] as? String ?: ""
            ),
            status = ProApplicationStatus.fromCode(data["status"] as? String),
            decisionReason = data["decisionReason"] as? String ?: "",
            createdAtMillis = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L,
            decidedAtMillis = (data["decidedAt"] as? Timestamp)?.toDate()?.time ?: 0L
        )
    }

    private fun toRecord(snapshot: DocumentSnapshot): ProApplicationRecord? {
        if (!snapshot.exists()) return null
        val data = snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return fromFields(snapshot.id, data)
    }

    /** The signed-in applicant's own request (null when there is none). */
    override fun observeOwnApplication(uid: String): Flow<ProApplicationRecord?> =
        db.collection(COLLECTION).document(uid).snapshots().map { toRecord(it) }

    /** Whether the server lists this account as an administrator. */
    override fun observeIsAdmin(uid: String): Flow<Boolean> =
        db.collection(ADMINS_COLLECTION).document(uid).snapshots()
            .map { it.exists() }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(false)
            }

    /** Every request, newest first. Only an administrator is allowed to read this list. */
    override fun observeAllApplications(): Flow<List<ProApplicationRecord>> =
        db.collection(COLLECTION)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(200)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { toRecord(it) } }

    /** Sends (or sends again after a rejection) the signed-in account's request, as PENDING. */
    override suspend fun submit(draft: ProApplicationDraft): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("not signed in"))
            val clean = ProApplicationPolicy.normalized(draft)
            require(ProApplicationPolicy.validate(clean).isEmpty()) { "invalid request" }
            val ref = db.collection(COLLECTION).document(user.uid)
            val existing = ref.get().await()
            val payload = toPayload(user.uid, user.email.orEmpty(), clean) + mapOf(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                // A rejected request is sent again: the rules keep the original creation date
                // and require the old decision to be cleared.
                ref.update(
                    payload + mapOf(
                        "decisionReason" to FieldValue.delete(),
                        "decidedBy" to FieldValue.delete(),
                        "decidedAt" to FieldValue.delete()
                    )
                ).await()
            } else {
                ref.set(payload + mapOf("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Administrator decision. The server refuses it unless the caller is listed in `admins`. */
    override suspend fun decide(applicantUid: String, approve: Boolean, reason: String): Result<Unit> {
        return try {
            val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("not signed in"))
            require(ProApplicationPolicy.isValidDecisionReason(reason)) { "reason required" }
            require(applicantUid.isNotBlank() && !applicantUid.contains('/')) { "invalid id" }
            db.collection(COLLECTION).document(applicantUid).update(
                mapOf(
                    "status" to if (approve) ProApplicationStatus.APPROVED.code else ProApplicationStatus.REJECTED.code,
                    "decisionReason" to reason.trim().take(ProApplicationPolicy.DECISION_REASON_MAX),
                    "decidedBy" to adminUid,
                    "decidedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

/**
 * Keeps a filled-in request on the phone until it can be sent (the applicant has no Google
 * session yet, or the network failed). It is only a copy of what was typed: it never grants a role.
 */
class ProApplicationLocalStore(private val context: Context) {
    private val key = stringPreferencesKey("pro_application_draft_v1")

    val draftFlow: Flow<ProApplicationDraft?> = context.beautizyPrefsData.map { decode(it[key]) }

    suspend fun current(): ProApplicationDraft? = draftFlow.first()

    suspend fun save(draft: ProApplicationDraft) {
        context.editBeautizyPrefs { it[key] = encode(draft) }
    }

    suspend fun clear() {
        context.editBeautizyPrefs { it.remove(key) }
    }

    companion object {
        fun encode(draft: ProApplicationDraft): String = JSONObject()
            .put("requestedRole", draft.requestedRole.code)
            .put("activityType", draft.activityType?.code ?: "")
            .put("businessName", draft.businessName)
            .put("contactName", draft.contactName)
            .put("phone", draft.phone)
            .put("wilayaCode", draft.wilayaCode)
            .put("communeCode", draft.communeCode)
            .put("address", draft.address)
            .put("tradeRegisterNumber", draft.tradeRegisterNumber)
            .put("message", draft.message)
            .toString()

        fun decode(raw: String?): ProApplicationDraft? {
            if (raw.isNullOrBlank()) return null
            return try {
                val o = JSONObject(raw)
                ProApplicationDraft(
                    requestedRole = BusinessRole.fromCode(o.optString("requestedRole")),
                    activityType = ProActivityType.fromCode(o.optString("activityType")),
                    businessName = o.optString("businessName"),
                    contactName = o.optString("contactName"),
                    phone = o.optString("phone"),
                    wilayaCode = o.optInt("wilayaCode"),
                    communeCode = o.optString("communeCode"),
                    address = o.optString("address"),
                    tradeRegisterNumber = o.optString("tradeRegisterNumber"),
                    message = o.optString("message")
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
