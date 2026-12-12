package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * Mode local : aucun serveur. Les salons viennent du catalogue intégré à l'app,
 * les rendez-vous et favoris restent dans la base Room du téléphone.
 * Rien n'est envoyé sur Internet.
 */
class LocalOnlyBackend : DzBackend {
    override val isServerMode: Boolean = false
    override val serverUrl: String? = null

    private val _currentUser = MutableStateFlow<DzUser?>(null)
    override val currentUser: StateFlow<DzUser?> = _currentUser.asStateFlow()

    override suspend fun signIn(email: String, password: String): Result<DzUser> =
        Result.failure(DzBackendNotConfiguredException())

    override suspend fun signUp(email: String, password: String, name: String, requestedRole: String): Result<DzUser> =
        Result.failure(DzBackendNotConfiguredException())

    override suspend fun signOut() {
        _currentUser.value = null
    }

    override fun observeEstablishments(wilayaCode: Int?, categoryId: String?): Flow<List<Establishment>> =
        flowOf(EstablishmentFallback.fallbackEstablishmentsForFilters(wilayaCode, categoryId))

    override fun observeAppointments(userId: String): Flow<List<CloudAppointment>> = flowOf(emptyList())

    override suspend fun createAppointment(draft: AppointmentDraft): Result<String> =
        Result.failure(DzBackendNotConfiguredException())

    override suspend fun cancelAppointment(appointmentId: String): Result<Unit> =
        Result.failure(DzBackendNotConfiguredException())

    override fun observeFavorites(userId: String): Flow<List<CloudFavoriteSalon>> = flowOf(emptyList())

    override suspend fun addFavorite(establishment: Establishment): Result<Unit> =
        Result.failure(DzBackendNotConfiguredException())

    override suspend fun removeFavorite(establishmentId: String): Result<Unit> =
        Result.failure(DzBackendNotConfiguredException())
}
