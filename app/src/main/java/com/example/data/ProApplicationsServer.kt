package com.example.data

import kotlinx.coroutines.flow.Flow

/**
 * Where the professional / merchant requests are kept on a server.
 * Firestore today ([FirestoreProApplicationsRepository]); in test builds, a PocketBase server
 * running on a computer of the local network ([PocketBaseTestServer]).
 * In every case the server alone decides: the phone only sends PENDING requests.
 */
interface ProApplicationsServer {
    /** The signed-in applicant's own request (null when there is none). */
    fun observeOwnApplication(uid: String): Flow<ProApplicationRecord?>

    /** Whether the server lists this account as an administrator who may decide in the app. */
    fun observeIsAdmin(uid: String): Flow<Boolean>

    /** Every request, newest first. Only an administrator is allowed to read this list. */
    fun observeAllApplications(): Flow<List<ProApplicationRecord>>

    /** Sends (or sends again after a rejection) the signed-in account's request, as PENDING. */
    suspend fun submit(draft: ProApplicationDraft): Result<Unit>

    /** Administrator decision. The server refuses it for anyone it does not list as administrator. */
    suspend fun decide(applicantUid: String, approve: Boolean, reason: String): Result<Unit>
}
