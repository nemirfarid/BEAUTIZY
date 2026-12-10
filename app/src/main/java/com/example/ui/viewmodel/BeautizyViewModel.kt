package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AuthManager
import com.example.data.AdminAuditLogEntity
import com.example.data.AdminCategoryEntity
import com.example.data.AdminUserEntity
import com.example.data.AlgeriaGeoData
import com.example.data.B2BookingEngine
import com.example.data.B2CancelOutcome
import com.example.data.B2CompleteOutcome
import com.example.data.B2ConfirmedBooking
import com.example.data.B2Keys
import com.example.data.FirestoreB2BookingGateway
import com.example.data.AlgerianValidation
import com.example.data.AppointmentEntity
import com.example.data.BackupPreviewSummary
import com.example.data.BackupRestoreManager
import com.example.data.BeautizyCatalog
import com.example.data.BeautizyDatabase
import com.example.data.AppointmentStatus
import com.example.data.BeautizyIds
import com.example.data.OrderStatus
import com.example.data.RemoteRoleGrant
import com.example.data.RemoteRoleRepository
import com.example.data.BeautizyPreferencesRepository
import com.example.data.BusinessRole
import com.example.data.CartItemEntity
import com.example.data.CommuneInfo
import com.example.data.CustomServiceEntity
import com.example.data.Establishment
import com.example.data.EstablishmentModerationEntity
import com.example.data.ExportedReportResult
import com.example.data.FavoriteEntity
import com.example.data.MerchantProductEntity
import com.example.data.MerchantTransactionEntity
import com.example.data.NotificationEntity
import com.example.data.OfflineLocalSyncGateway
import com.example.data.OrderEntity
import com.example.data.ProClientEntity
import com.example.data.ProGalleryEntity
import com.example.data.ProProfileEntity
import com.example.data.ProTeamMemberEntity
import com.example.data.ProfessionalProfile
import com.example.data.ProtectedPermission
import com.example.data.ReportExportManager
import com.example.data.RestoreExecutionResult
import com.example.data.RestoreStrategy
import com.example.data.RoleSecurityManager
import com.example.data.SecurityCheckResult
import com.example.data.ServiceOffering
import com.example.data.SupplierEntity
import com.example.data.SyncArchitectureManager
import com.example.data.SyncOutboxEntity
import com.example.data.DzUiPreferencesRepository
import com.example.data.DzUiPreferencesState
import com.example.data.UserPreferencesState
import com.example.data.WilayaInfo
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.R
import com.example.data.FirestoreAppointment
import com.example.data.FirestoreAppointmentsRepository
import com.example.data.FirestoreAppointmentsUiState
import com.example.data.FirestoreEstablishmentRepository
import com.example.data.FirestoreFavoriteSalon
import com.example.data.FirestoreFavoritesRepository
import com.example.data.FirestoreFavoritesUiState
import com.example.data.filterEstablishments
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BeautizyScreen {
    ONBOARDING,
    HOME,
    EXPLORE,
    WILAYA_COMMUNE_PICKER,
    ESTABLISHMENT_DETAIL,
    PRO_PROFILE_DETAIL,
    PHOTO_GALLERY,
    BOOKING_WIZARD,
    APPOINTMENTS,
    MARKETPLACE,
    PRODUCT_DETAIL,
    CART_CHECKOUT,
    FAVORITES,
    NOTIFICATIONS,
    PROFILE_SETTINGS,
    AUTH_ACCOUNT,
    PRO_DASHBOARD,
    MERCHANT_DASHBOARD,
    ADMIN_MODERATION,
    AI_BEAUTY_ASSISTANT,
    FIRESTORE_SALONS
}

class BeautizyViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val database = BeautizyDatabase.getInstance(application)
    private val dao = database.dao()
    private val prefsRepo = BeautizyPreferencesRepository(application)
    private val dzUiPrefsRepo = DzUiPreferencesRepository(application)

    val userPrefs: StateFlow<UserPreferencesState> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferencesState()
    )

    val detectedAutoRenderTier: DzRenderTier
        get() = try {
            dzUiPrefsRepo.detectSafeAutoTier()
        } catch (_: Throwable) {
            DzRenderTier.LITE
        }

    val dzUiPrefs: StateFlow<DzUiPreferencesState> = dzUiPrefsRepo.uiPreferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DzUiPreferencesState(
            themePreset = DzThemePreset.BEAUTY_LUXURY,
            renderTier = detectedAutoRenderTier,
            isAutoDetectedTier = true,
            manualRenderTierOverride = null,
            persistedDarkThemeOverride = null
        )
    )

    val appointments: StateFlow<List<AppointmentEntity>> = dao.getAllAppointments().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val favorites: StateFlow<List<FavoriteEntity>> = dao.getAllFavorites().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val cartItems: StateFlow<List<CartItemEntity>> = dao.getAllCartItems().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val customProServices: StateFlow<List<CustomServiceEntity>> = dao.getCustomProServices().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val moderationEstablishments: StateFlow<List<EstablishmentModerationEntity>> =
        dao.getAllModerationEstablishments().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val notifications: StateFlow<List<NotificationEntity>> = dao.getAllNotifications().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // --- V2 Flows: Orders, Merchant, Pro, National Admin ---
    val orders: StateFlow<List<OrderEntity>> = dao.getAllOrders().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val merchantProducts: StateFlow<List<MerchantProductEntity>> = dao.getAllMerchantProducts().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val suppliers: StateFlow<List<SupplierEntity>> = dao.getAllSuppliers().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val merchantTransactions: StateFlow<List<MerchantTransactionEntity>> = dao.getAllMerchantTransactions().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val proProfile: StateFlow<ProProfileEntity?> = dao.getProProfile().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val proTeamMembers: StateFlow<List<ProTeamMemberEntity>> = dao.getAllProTeamMembers().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val proGallery: StateFlow<List<ProGalleryEntity>> = dao.getAllProGallery().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val proClients: StateFlow<List<ProClientEntity>> = dao.getAllProClients().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val adminUsers: StateFlow<List<AdminUserEntity>> = dao.getAllAdminUsers().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val adminCategories: StateFlow<List<AdminCategoryEntity>> = dao.getAllAdminCategories().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val adminAuditLogs: StateFlow<List<AdminAuditLogEntity>> = dao.getAllAdminAuditLogs().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val syncOutboxItems: StateFlow<List<SyncOutboxEntity>> = dao.getAllSyncOutboxItems().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _backStack = MutableStateFlow(listOf(BeautizyScreen.HOME))
    private val _currentScreen = MutableStateFlow(BeautizyScreen.HOME)
    val currentScreen: StateFlow<BeautizyScreen> = _currentScreen.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _selectedProductCategoryId = MutableStateFlow("pcat_all")
    val selectedProductCategoryId: StateFlow<String> = _selectedProductCategoryId.asStateFlow()

    private val _selectedEstablishmentId = MutableStateFlow("est_oran_vero_akid")
    val selectedEstablishmentId: StateFlow<String> = _selectedEstablishmentId.asStateFlow()

    private val _selectedProfessionalId = MutableStateFlow("pro_1")
    val selectedProfessionalId: StateFlow<String> = _selectedProfessionalId.asStateFlow()

    private val _selectedServiceIdForBooking = MutableStateFlow("srv_1")
    val selectedServiceIdForBooking: StateFlow<String> = _selectedServiceIdForBooking.asStateFlow()

    private val _selectedProductId = MutableStateFlow("prod_elixir_barbarie")
    val selectedProductId: StateFlow<String> = _selectedProductId.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _lastExportedReport = MutableStateFlow<ExportedReportResult?>(null)
    val lastExportedReport: StateFlow<ExportedReportResult?> = _lastExportedReport.asStateFlow()

    private val _latestBackupPreview = MutableStateFlow<BackupPreviewSummary?>(null)
    val latestBackupPreview: StateFlow<BackupPreviewSummary?> = _latestBackupPreview.asStateFlow()

    private val isFirebaseAvailable: Boolean = try {
        FirebaseApp.getApps(appContext).isNotEmpty() || FirebaseApp.initializeApp(appContext) != null
    } catch (_: Throwable) {
        false
    }

    private val firebaseAuth: FirebaseAuth? = if (isFirebaseAvailable) {
        try { Firebase.auth } catch (_: Throwable) { null }
    } else null

    private val firestoreDb: FirebaseFirestore? = if (isFirebaseAvailable) {
        try {
            FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
        } catch (_: Throwable) {
            null
        }
    } else null

    private val firestoreEstRepo: FirestoreEstablishmentRepository? =
        if (firestoreDb != null && firebaseAuth != null) {
            FirestoreEstablishmentRepository(firestoreDb, firebaseAuth)
        } else null

    private val firestoreApptRepo: FirestoreAppointmentsRepository? =
        if (firestoreDb != null && firebaseAuth != null) {
            FirestoreAppointmentsRepository(firestoreDb, firebaseAuth)
        } else null

    private val remoteRoleRepo: RemoteRoleRepository? = firestoreDb?.let { RemoteRoleRepository(it) }

    private val firestoreFavRepo: FirestoreFavoritesRepository? =
        if (firestoreDb != null && firebaseAuth != null) {
            FirestoreFavoritesRepository(firestoreDb, firebaseAuth)
        } else null

    /**
     * LOT 2d B2: booking engine on the Firestore professional catalogue and agendas; null when
     * Firebase is not available on this device (the wizard then refuses to book).
     */
    val b2BookingEngine: B2BookingEngine? =
        if (firestoreDb != null && firebaseAuth != null) {
            B2BookingEngine(
                gateway = FirestoreB2BookingGateway(firestoreDb, firebaseAuth),
                newTicketCode = {
                    BeautizyIds.generateUnique(BeautizyIds.APPOINTMENT_PREFIX) {
                        dao.countAppointmentsWithTicket(it) > 0
                    }
                }
            )
        } else null

    private val _currentFirebaseUid = MutableStateFlow(firebaseAuth?.currentUser?.uid)
    val currentFirebaseUid: StateFlow<String?> = _currentFirebaseUid.asStateFlow()

    private val _currentFirebaseEmail = MutableStateFlow(firebaseAuth?.currentUser?.email)
    val currentFirebaseEmail: StateFlow<String?> = _currentFirebaseEmail.asStateFlow()

    val firestoreEstablishments: StateFlow<List<Establishment>> =
        (firestoreEstRepo?.observeEstablishments() ?: flowOf(BeautizyCatalog.establishments))
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(BeautizyCatalog.establishments)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = BeautizyCatalog.establishments
            )

    private val _firestoreSearchQuery = MutableStateFlow("")
    val firestoreSearchQuery: StateFlow<String> = _firestoreSearchQuery.asStateFlow()

    private val _selectedFirestoreWilayaCode = MutableStateFlow<Int?>(null)
    val selectedFirestoreWilayaCode: StateFlow<Int?> = _selectedFirestoreWilayaCode.asStateFlow()

    private val _selectedFirestoreCategoryId = MutableStateFlow<String?>(null)
    val selectedFirestoreCategoryId: StateFlow<String?> = _selectedFirestoreCategoryId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredFirestoreEstablishments: StateFlow<List<Establishment>> =
        combine(
            _selectedFirestoreWilayaCode,
            _selectedFirestoreCategoryId,
            _firestoreSearchQuery
        ) { wilayaCode, categoryId, query ->
            Triple(wilayaCode, categoryId, query)
        }.flatMapLatest { (wilayaCode, categoryId, query) ->
            val baseFlow = firestoreEstRepo?.observeEstablishmentsFiltered(wilayaCode, categoryId)
                ?: flowOf(FirestoreEstablishmentRepository.fallbackEstablishmentsForFilters(wilayaCode, categoryId))
            baseFlow
                .map { list -> filterEstablishments(list, query, wilayaCode, categoryId) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val fallback = FirestoreEstablishmentRepository.fallbackEstablishmentsForFilters(wilayaCode, categoryId)
                    emit(filterEstablishments(fallback, query, wilayaCode, categoryId))
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = BeautizyCatalog.establishments
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val firestoreAppointmentsState: StateFlow<FirestoreAppointmentsUiState> =
        _currentFirebaseUid.flatMapLatest { uid ->
            val repo = firestoreApptRepo
            if (uid.isNullOrBlank() || repo == null) {
                flowOf(FirestoreAppointmentsUiState.Unauthenticated)
            } else {
                repo.observeUserAppointments(uid)
                    .map<List<FirestoreAppointment>, FirestoreAppointmentsUiState> { list ->
                        FirestoreAppointmentsUiState.Success(
                            upcoming = list.filter { it.status == "UPCOMING" },
                            past = list.filter { it.status != "UPCOMING" }
                        )
                    }
                    .onStart { emit(FirestoreAppointmentsUiState.Loading) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        emit(
                            FirestoreAppointmentsUiState.Error(
                                rootError.localizedMessage ?: "Failed to load Firebase appointments"
                            )
                        )
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = if (firebaseAuth?.currentUser != null) {
                FirestoreAppointmentsUiState.Loading
            } else {
                FirestoreAppointmentsUiState.Unauthenticated
            }
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val firestoreFavoritesState: StateFlow<FirestoreFavoritesUiState> =
        _currentFirebaseUid.flatMapLatest { uid ->
            val repo = firestoreFavRepo
            if (uid.isNullOrBlank() || repo == null) {
                flowOf(FirestoreFavoritesUiState.Unauthenticated)
            } else {
                repo.observeUserFavorites(uid)
                    .map<List<FirestoreFavoriteSalon>, FirestoreFavoritesUiState> { list ->
                        FirestoreFavoritesUiState.Success(favorites = list)
                    }
                    .onStart { emit(FirestoreFavoritesUiState.Loading) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        emit(
                            FirestoreFavoritesUiState.Error(
                                rootError.localizedMessage ?: "Failed to load saved salons"
                            )
                        )
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = if (firebaseAuth?.currentUser != null) {
                FirestoreFavoritesUiState.Loading
            } else {
                FirestoreFavoritesUiState.Unauthenticated
            }
        )

    val favoriteSalonIds: StateFlow<Set<String>> = combine(
        favorites,
        firestoreFavoritesState
    ) { localFavs, fsState ->
        when (fsState) {
            is FirestoreFavoritesUiState.Success -> fsState.favorites.map { it.establishmentId }.toSet()
            else -> localFavs.filter { it.itemType == "ESTABLISHMENT" }.map { it.itemId }.toSet()
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptySet()
    )

    val effectiveFavorites: StateFlow<List<FavoriteEntity>> = combine(
        favorites,
        firestoreFavoritesState
    ) { localFavs, fsState ->
        when (fsState) {
            is FirestoreFavoritesUiState.Success -> {
                val nonSalonFavs = localFavs.filter { it.itemType != "ESTABLISHMENT" }
                val salonFavs = fsState.favorites.map { fav ->
                    FavoriteEntity(itemId = fav.establishmentId, itemType = "ESTABLISHMENT")
                }
                salonFavs + nonSalonFavs
            }
            else -> localFavs
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        _currentFirebaseUid.value = user?.uid
        _currentFirebaseEmail.value = user?.email
        // LOT 1: no demo data is written to the production Firestore anymore (previously the
        // sample catalog and demo appointments were seeded on every sign-in). Instead, the
        // server-side role grant roles/{uid} is read and applied; signed-out => CUSTOMER only.
        viewModelScope.launch {
            val grant = if (user != null) {
                remoteRoleRepo?.fetchGrant(user.uid) ?: RemoteRoleGrant.CUSTOMER_ONLY
            } else {
                RemoteRoleGrant.CUSTOMER_ONLY
            }
            prefsRepo.applyRoleGrant(grant)
        }
    }

    private var activeRoleInMemory: String = "CUSTOMER"
    // Accessed only by the single preferences collector in init.
    private var demoSeedStarted: Boolean = false
    private var latestPersistedPrefs: UserPreferencesState = UserPreferencesState(
        activeRole = "CUSTOMER",
        authorizedRolesCsv = "CUSTOMER"
    )

    init {
        firebaseAuth?.addAuthStateListener(authStateListener)
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                latestPersistedPrefs = prefs
                activeRoleInMemory = prefs.activeRole
                // Demo records are opt-in. A normal/production session must never
                // populate Room with fictitious customers, appointments or admin users.
                if (prefs.isOfflineDemoMode && !demoSeedStarted) {
                    demoSeedStarted = true
                    seedInitialDemoRecordsIfNeeded()
                }
            }
        }
    }

    override fun onCleared() {
        firebaseAuth?.removeAuthStateListener(authStateListener)
        super.onCleared()
    }

    private fun seedInitialDemoRecordsIfNeeded() {
        viewModelScope.launch {
            try {
            if (dao.getAllAppointments().first().isEmpty()) {
                dao.insertAppointment(
                    AppointmentEntity(
                        ticketCode = "VRO-3109",
                        establishmentId = "est_oran_vero_akid",
                        establishmentNameFr = "Maison Vero Luxe — Akid Lotfi [DÉMO]",
                        establishmentNameAr = "ميزون فيرو لوكس — العقيد لطفي [تجريبي]",
                        serviceId = "srv_1",
                        serviceNameFr = "Balayage Signature Or & Brushing Wavy",
                        serviceNameAr = "بالياج ذهبي خاص مع سيشوار مموج",
                        stylistNameFr = "Yasmine Khelifi",
                        stylistNameAr = "ياسمين خليفي",
                        dateLabel = "Sam 30 Nov",
                        timeSlot = "14:00",
                        priceDzd = 8500,
                        status = "UPCOMING",
                        customerPhone = "+213 558 42 19 80",
                        notes = "Nuance miel doré"
                    )
                )
                dao.insertAppointment(
                    AppointmentEntity(
                        ticketCode = "VRO-2841",
                        establishmentId = "est_oran_dar_elhanna",
                        establishmentNameFr = "Dar El Hanna Hammam & Spa [DÉMO]",
                        establishmentNameAr = "دار الحنة حمام وسبا ملكي [تجريبي]",
                        serviceId = "srv_5",
                        serviceNameFr = "Rituel Hammam Sultane d'Oran (90 min)",
                        serviceNameAr = "طقوس حمام سلطانة وهران الملكي (90 دقيقة)",
                        stylistNameFr = "Khadidja Mansouri",
                        stylistNameAr = "خديجة منصوري",
                        dateLabel = "Jeu 21 Nov",
                        timeSlot = "11:00",
                        priceDzd = 5500,
                        status = "COMPLETED",
                        customerPhone = "+213 558 42 19 80",
                        notes = "Savon noir eucalyptus"
                    )
                )
            }

            if (dao.getAllModerationEstablishments().first().isEmpty()) {
                dao.upsertModerationEstablishment(
                    EstablishmentModerationEntity(
                        establishmentId = "mod_oran_1",
                        nameFr = "Maison Vero Luxe — Akid Lotfi [DÉMO]",
                        nameAr = "ميزون فيرو لوكس — العقيد لطفي [تجريبي]",
                        ownerName = "Yasmine Khelifi",
                        phone = "+213 41 72 40 15",
                        wilayaCode = 31,
                        communeNameFr = "Bir El Djir",
                        communeNameAr = "بئر الجير",
                        status = "VERIFIED",
                        submittedAt = "RC 31/00-482910B24"
                    )
                )
                dao.upsertModerationEstablishment(
                    EstablishmentModerationEntity(
                        establishmentId = "mod_oran_2",
                        nameFr = "Institut Bahia Rose — Es Senia [DÉMO]",
                        nameAr = "معهد الباهية روز — السانية [تجريبي]",
                        ownerName = "Salima Rahmani",
                        phone = "+213 552 19 84 00",
                        wilayaCode = 31,
                        communeNameFr = "Es Senia",
                        communeNameAr = "السانية",
                        status = "PENDING",
                        submittedAt = "RC 31/00-519203B25"
                    )
                )
                dao.upsertModerationEstablishment(
                    EstablishmentModerationEntity(
                        establishmentId = "mod_alger_3",
                        nameFr = "Spa El Djazairia — Chéraga [DÉMO]",
                        nameAr = "سبا الجزائرية — الشراقة [تجريبي]",
                        ownerName = "Nadia Ait Oumeziane",
                        phone = "+213 661 40 99 12",
                        wilayaCode = 16,
                        communeNameFr = "Chéraga",
                        communeNameAr = "الشراقة",
                        status = "PENDING",
                        submittedAt = "RC 16/00-991042B25"
                    )
                )
            }

            if (dao.getAllNotifications().first().isEmpty()) {
                dao.insertNotification(
                    NotificationEntity(
                        titleFr = "Rendez-vous confirmé #VRO-3109",
                        titleAr = "تم تأكيد الموعد #VRO-3109",
                        messageFr = "Votre Balayage Signature Or chez Maison Vero Luxe (Bir El Djir, Oran) est confirmé pour Sam 30 Nov à 14h00.",
                        messageAr = "موعدك لخدمة بالياج ذهبي في ميزون فيرو لوكس (بئر الجير، وهران) مؤكد ليوم السبت 30 نوفمبر على الساعة 14:00.",
                        timeLabelFr = "Il y a 10 min",
                        timeLabelAr = "منذ 10 دقائق",
                        isRead = false,
                        type = "BOOKING"
                    )
                )
                dao.insertNotification(
                    NotificationEntity(
                        titleFr = "BEAUTIZY DZ — Oran & 58 Wilayas",
                        titleAr = "BEAUTIZY DZ — وهران و58 ولاية",
                        messageFr = "4 espaces métiers actifs (Client, Pro, Commerçant POS & Admin National) en FR / AR / EN.",
                        messageAr = "4 فضاءات مهنية نشطة (زبون، مهني، تاجر POS وإدارة وطنية) بثلاث لغات.",
                        timeLabelFr = "Aujourd'hui",
                        timeLabelAr = "اليوم",
                        isRead = false,
                        type = "PROMO"
                    )
                )
            }

            // --- Seed V2 Merchant Products linked to Catalog ---
            if (dao.getAllMerchantProducts().first().isEmpty()) {
                val seededProducts = listOf(
                    MerchantProductEntity(
                        productId = "prod_elixir_barbarie",
                        sku = "DZ-ELX-001",
                        categoryId = "pcat_serums",
                        nameFr = "Élixir Pur Figue de Barbarie 30ml [DÉMO]",
                        nameAr = "إكسير زيت التين الشوكي 30مل [تجريبي]",
                        nameEn = "Pure Prickly Pear Elixir 30ml [DEMO]",
                        brand = "Vero Botanica DZ",
                        supplierName = "Coopérative Aurès Bio",
                        costPriceDzd = 2900,
                        salePriceDzd = 4800,
                        stockQuantity = 18,
                        minStockAlert = 5,
                        drawableKey = "elixir"
                    ),
                    MerchantProductEntity(
                        productId = "prod_argan_tindouf",
                        sku = "DZ-ARG-002",
                        categoryId = "pcat_cheveux",
                        nameFr = "Sérum Capillaire Or Argan 50ml [DÉMO]",
                        nameAr = "سيروم الشعر الذهبي بالأركان 50مل [تجريبي]",
                        nameEn = "Golden Argan Hair Serum 50ml [DEMO]",
                        brand = "Trésors de Tindouf",
                        supplierName = "Laboratoire Sahara Or",
                        costPriceDzd = 1950,
                        salePriceDzd = 3200,
                        stockQuantity = 25,
                        minStockAlert = 6,
                        drawableKey = "elixir"
                    ),
                    MerchantProductEntity(
                        productId = "prod_savon_noir_eucalyptus",
                        sku = "DZ-HAM-003",
                        categoryId = "pcat_hammam",
                        nameFr = "Coffret Savon Noir & Rhassoul [DÉMO]",
                        nameAr = "مجموعة الصابون البلدي والغاسول [تجريبي]",
                        nameEn = "Beldi Black Soap & Rhassoul Box [DEMO]",
                        brand = "Dar El Hanna Oran",
                        supplierName = "Artisans Kabylie & Oran",
                        costPriceDzd = 1600,
                        salePriceDzd = 2900,
                        stockQuantity = 4, // Triggers low-stock alert visually
                        minStockAlert = 6,
                        drawableKey = "hammam"
                    ),
                    MerchantProductEntity(
                        productId = "prod_brume_jasmin_blida",
                        sku = "DZ-BRM-004",
                        categoryId = "pcat_parfums",
                        nameFr = "Brume Fleur d'Oranger & Ambre 100ml [DÉMO]",
                        nameAr = "معطر زهر البرتقال والعنبر 100مل [تجريبي]",
                        nameEn = "Orange Blossom & Amber Mist 100ml [DEMO]",
                        brand = "Maison Vero Luxe",
                        supplierName = "Distillerie Mitidja Blida",
                        costPriceDzd = 2100,
                        salePriceDzd = 3600,
                        stockQuantity = 14,
                        minStockAlert = 5,
                        drawableKey = "elixir"
                    ),
                    MerchantProductEntity(
                        productId = "prod_masque_keratine_or",
                        sku = "DZ-KER-005",
                        categoryId = "pcat_cheveux",
                        nameFr = "Masque Réparateur Kératine Or 24K [DÉMO]",
                        nameAr = "ماسك الترميم بالكيراتين الذهبي [تجريبي]",
                        nameEn = "24K Gold Keratin Repair Mask [DEMO]",
                        brand = "Vero Pro Salon",
                        supplierName = "Oran Pro Distribution",
                        costPriceDzd = 2500,
                        salePriceDzd = 4100,
                        stockQuantity = 21,
                        minStockAlert = 5,
                        drawableKey = "coiffure"
                    )
                )
                seededProducts.forEach { dao.upsertMerchantProduct(it) }
            }

            if (dao.getAllSuppliers().first().isEmpty()) {
                dao.insertSupplier(
                    SupplierEntity(
                        name = "Coopérative Aurès Bio [DÉMO]",
                        phone = "+213 551 34 89 10",
                        wilayaCode = 41,
                        specialty = "Huile de pépins de figue de barbarie certifiée",
                        balanceDzd = 18000
                    )
                )
                dao.insertSupplier(
                    SupplierEntity(
                        name = "Oran Pro Distribution Beauté [DÉMO]",
                        phone = "+213 41 55 12 90",
                        wilayaCode = 31,
                        specialty = "Gammes capillaires, kératine & consommables salon",
                        balanceDzd = 24500
                    )
                )
            }

            if (dao.getAllMerchantTransactions().first().isEmpty()) {
                dao.insertMerchantTransaction(
                    MerchantTransactionEntity(
                        type = "REVENUE",
                        category = "Vente POS [DÉMO]",
                        description = "Coffret Élixir Figue de Barbarie x2 — Oran",
                        amountDzd = 9600,
                        referenceCode = "POS-3101"
                    )
                )
                dao.insertMerchantTransaction(
                    MerchantTransactionEntity(
                        type = "EXPENSE",
                        category = "Approvisionnement [DÉMO]",
                        description = "Réassort flacons ambre & savon noir",
                        amountDzd = 4200,
                        referenceCode = "EXP-3102"
                    )
                )
            }

            if (dao.getProProfile().first() == null) {
                dao.upsertProProfile(
                    ProProfileEntity(
                        id = "est_oran_vero_akid",
                        nameFr = "Maison Vero Luxe — Akid Lotfi [DÉMO]",
                        nameAr = "ميزون فيرو لوكس — العقيد لطفي [تجريبي]",
                        nameEn = "Maison Vero Luxe — Akid Lotfi [DEMO]",
                        ownerName = "Yasmine Khelifi",
                        phone = "+213 41 72 40 15",
                        address = "Boulevard Akid Lotfi, Bir El Djir, Oran",
                        wilayaCode = 31,
                        communeName = "Bir El Djir",
                        openingHours = "09:00 - 20:00",
                        workingDaysCsv = "Sam,Dim,Lun,Mar,Mer,Jeu",
                        isBookingOpen = true
                    )
                )
            }

            if (dao.getAllProTeamMembers().first().isEmpty()) {
                dao.insertProTeamMember(
                    ProTeamMemberEntity(
                        name = "Yasmine Khelifi",
                        roleTitle = "Directrice Artistique & Coloriste",
                        phone = "+213 550 11 22 33",
                        specialties = "Balayage Or, Kératine Bio, Mariée",
                        isAvailable = true
                    )
                )
                dao.insertProTeamMember(
                    ProTeamMemberEntity(
                        name = "Meriem Bensalah",
                        roleTitle = "Facialiste Hydrafacial",
                        phone = "+213 661 44 55 66",
                        specialties = "Hydrafacial, Soin Éclat",
                        isAvailable = true
                    )
                )
            }

            if (dao.getAllProGallery().first().isEmpty()) {
                dao.insertProGalleryPhoto(
                    ProGalleryEntity(
                        captionFr = "Espace Coiffure Warm Luxe — Oran",
                        captionAr = "جناح التصفيف الفاخر — وهران",
                        captionEn = "Warm Luxe Hair Lounge — Oran",
                        tag = "Intérieur",
                        drawableKey = "hero_oran"
                    )
                )
                dao.insertProGalleryPhoto(
                    ProGalleryEntity(
                        captionFr = "Balayage Signature Champagne Or",
                        captionAr = "بالياج شامبانيا ذهبي",
                        captionEn = "Signature Champagne Gold Balayage",
                        tag = "Coiffure",
                        drawableKey = "coiffure"
                    )
                )
            }

            if (dao.getAllProClients().first().isEmpty()) {
                dao.insertProClient(
                    ProClientEntity(
                        fullName = "Amira Benali [DÉMO]",
                        phone = "+213 558 42 19 80",
                        notes = "Préfère les tons miel doré sans ammoniaque",
                        visitsCount = 5,
                        totalSpentDzd = 34500,
                        loyaltyPoints = 240,
                        lastVisitLabel = "21 Nov"
                    )
                )
                dao.insertProClient(
                    ProClientEntity(
                        fullName = "Ines Boudiaf [DÉMO]",
                        phone = "+213 770 88 12 45",
                        notes = "Mariée prévue Décembre — Forfait Tasdira",
                        visitsCount = 2,
                        totalSpentDzd = 18000,
                        loyaltyPoints = 120,
                        lastVisitLabel = "15 Nov"
                    )
                )
            }

            if (dao.getAllAdminUsers().first().isEmpty()) {
                dao.insertAdminUser(
                    AdminUserEntity(
                        fullName = "Amira Benali [DÉMO]",
                        phone = "+213 558 42 19 80",
                        email = "amira.benali@beautizy.dz",
                        role = "CUSTOMER",
                        wilayaCode = 31,
                        status = "ACTIVE",
                        isVerified = true
                    )
                )
                dao.insertAdminUser(
                    AdminUserEntity(
                        fullName = "Yasmine Khelifi [DÉMO]",
                        phone = "+213 41 72 40 15",
                        email = "yasmine@maisonvero.dz",
                        role = "PROFESSIONAL",
                        wilayaCode = 31,
                        status = "ACTIVE",
                        isVerified = true
                    )
                )
                dao.insertAdminUser(
                    AdminUserEntity(
                        fullName = "Karim Benmeziane [DÉMO]",
                        phone = "+213 554 90 11 22",
                        email = "karim@verobotanica.dz",
                        role = "MERCHANT",
                        wilayaCode = 16,
                        status = "ACTIVE",
                        isVerified = true
                    )
                )
                dao.insertAdminUser(
                    AdminUserEntity(
                        fullName = "Salima Rahmani [DÉMO]",
                        phone = "+213 552 19 84 00",
                        email = "salima@bahiarose.dz",
                        role = "PROFESSIONAL",
                        wilayaCode = 31,
                        status = "ACTIVE",
                        isVerified = false
                    )
                )
            }

            if (dao.getAllAdminCategories().first().isEmpty()) {
                BeautizyCatalog.beautyCategories.forEachIndexed { index, cat ->
                    dao.upsertAdminCategory(
                        AdminCategoryEntity(
                            id = cat.id,
                            nameFr = cat.nameFr,
                            nameAr = cat.nameAr,
                            nameEn = cat.nameEn,
                            isActive = true,
                            sortOrder = index
                        )
                    )
                }
            }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                android.util.Log.e("BeautizyViewModel", "Failed to seed initial Room records", e)
            }
        }
    }

    fun showFeedback(message: String) {
        _snackbarMessage.value = message
    }

    fun clearFeedback() {
        _snackbarMessage.value = null
    }

    private fun requiredRoleForScreen(screen: BeautizyScreen): BusinessRole? = when (screen) {
        BeautizyScreen.PRO_DASHBOARD -> BusinessRole.PROFESSIONAL
        BeautizyScreen.MERCHANT_DASHBOARD -> BusinessRole.MERCHANT
        BeautizyScreen.ADMIN_MODERATION -> BusinessRole.ADMIN
        else -> null
    }

    private suspend fun verifyPrivilegedAction(
        permission: ProtectedPermission,
        targetEstablishmentId: String? = null,
        targetShopId: String? = null,
        adminDecisionReason: String? = null
    ): UserPreferencesState? {
        val latestPrefs = prefsRepo.preferencesFlow.first()
        val check = when {
            adminDecisionReason != null -> RoleSecurityManager.checkAdminModerationAction(
                prefs = latestPrefs,
                permission = permission,
                decisionReason = adminDecisionReason
            )
            targetEstablishmentId != null -> RoleSecurityManager.checkProEstablishmentOwnership(
                prefs = latestPrefs,
                targetEstablishmentId = targetEstablishmentId,
                permission = permission
            )
            targetShopId != null -> RoleSecurityManager.checkMerchantShopOwnership(
                prefs = latestPrefs,
                targetShopId = targetShopId,
                permission = permission
            )
            else -> RoleSecurityManager.checkPermission(
                prefs = latestPrefs,
                permission = permission
            )
        }
        if (check is SecurityCheckResult.Denied) {
            showFeedback(check.messageForLang(latestPrefs.languageCode))
            return null
        }
        return latestPrefs
    }

    fun navigateTo(screen: BeautizyScreen) {
        val requiredRole = requiredRoleForScreen(screen)
        if (requiredRole != null) {
            val currentPrefs = latestPersistedPrefs
            val transitionCheck = RoleSecurityManager.canTransitionToRole(currentPrefs, requiredRole.code)
            if (transitionCheck is SecurityCheckResult.Denied) {
                showFeedback(transitionCheck.messageForLang(currentPrefs.languageCode))
                return
            }
            val effectiveActiveRole = BusinessRole.fromCode(activeRoleInMemory)
            val persistedActiveRole = BusinessRole.fromCode(currentPrefs.activeRole)
            if (effectiveActiveRole != requiredRole && persistedActiveRole != requiredRole) {
                val permForRole = when (requiredRole) {
                    BusinessRole.PROFESSIONAL -> ProtectedPermission.PRO_MANAGE_OWN_SERVICES
                    BusinessRole.MERCHANT -> ProtectedPermission.MERCHANT_POS_CHECKOUT
                    BusinessRole.ADMIN -> ProtectedPermission.ADMIN_VIEW_AUDIT_TRAIL
                    BusinessRole.CUSTOMER -> ProtectedPermission.CUSTOMER_MANAGE_OWN_PROFILE
                }
                val denied = RoleSecurityManager.checkPermission(currentPrefs, permForRole)
                if (denied is SecurityCheckResult.Denied) {
                    showFeedback(denied.messageForLang(currentPrefs.languageCode))
                }
                return
            }
        }
        val current = _currentScreen.value
        if (current != screen) {
            _backStack.value = _backStack.value + screen
            _currentScreen.value = screen
        }
    }

    fun openAiAssistant() {
        navigateTo(BeautizyScreen.AI_BEAUTY_ASSISTANT)
    }

    fun openFirestoreSalons() {
        navigateTo(BeautizyScreen.FIRESTORE_SALONS)
    }

    fun navigateBack(): Boolean {
        val stack = _backStack.value
        return if (stack.size > 1) {
            val newStack = stack.dropLast(1)
            _backStack.value = newStack
            _currentScreen.value = newStack.last()
            true
        } else {
            false
        }
    }

    fun switchBottomTab(screen: BeautizyScreen) {
        if (requiredRoleForScreen(screen) != null) {
            navigateTo(screen)
            return
        }
        _backStack.value = listOf(screen)
        _currentScreen.value = screen
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            prefsRepo.setLanguage(code)
        }
    }

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDarkTheme(isDark)
        }
    }

    fun setDzThemePreset(preset: DzThemePreset) {
        viewModelScope.launch {
            dzUiPrefsRepo.setThemePreset(preset)
        }
    }

    fun setDzRenderTier(tier: DzRenderTier) {
        viewModelScope.launch {
            dzUiPrefsRepo.setRenderTier(tier)
        }
    }

    fun resetDzRenderTierToAuto() {
        viewModelScope.launch {
            dzUiPrefsRepo.resetRenderTierToAuto()
        }
    }

    fun completeOnboarding() {
        switchBottomTab(BeautizyScreen.HOME)
        viewModelScope.launch {
            prefsRepo.setOnboardingCompleted(true)
        }
    }

    fun openOnboarding() {
        navigateTo(BeautizyScreen.ONBOARDING)
    }

    fun setWilayaAndCommune(wilayaCode: Int, communeCode: String) {
        viewModelScope.launch {
            prefsRepo.setLocation(wilayaCode, communeCode)
        }
    }

    fun setActiveRole(role: String) {
        val currentPrefs = latestPersistedPrefs
        val normalizedRole = BusinessRole.entries.find {
            it.code.equals(role.trim(), ignoreCase = true)
        }
        if (normalizedRole == null) {
            showFeedback(
                RoleSecurityManager.canTransitionToRole(currentPrefs, role)
                    .let { if (it is SecurityCheckResult.Denied) it.messageForLang(currentPrefs.languageCode) else "Rôle invalide." }
            )
            return
        }
        val check = RoleSecurityManager.canTransitionToRole(currentPrefs, normalizedRole.code)
        if (check is SecurityCheckResult.Denied) {
            showFeedback(check.messageForLang(currentPrefs.languageCode))
            return
        }
        activeRoleInMemory = normalizedRole.code
        when (normalizedRole) {
            BusinessRole.PROFESSIONAL -> navigateTo(BeautizyScreen.PRO_DASHBOARD)
            BusinessRole.MERCHANT -> navigateTo(BeautizyScreen.MERCHANT_DASHBOARD)
            BusinessRole.ADMIN -> navigateTo(BeautizyScreen.ADMIN_MODERATION)
            BusinessRole.CUSTOMER -> switchBottomTab(BeautizyScreen.HOME)
        }
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            val persistedCheck = RoleSecurityManager.canTransitionToRole(latestPrefs, normalizedRole.code)
            if (persistedCheck is SecurityCheckResult.Denied) {
                activeRoleInMemory = latestPrefs.activeRole
                switchBottomTab(BeautizyScreen.HOME)
                showFeedback(persistedCheck.messageForLang(latestPrefs.languageCode))
                return@launch
            }
            prefsRepo.setActiveRole(normalizedRole.code)
        }
    }

    fun setOfflineDemoMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setOfflineDemoMode(enabled)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateFirestoreSearchQuery(query: String) {
        _firestoreSearchQuery.value = query
    }

    fun selectFirestoreWilaya(wilayaCode: Int?) {
        _selectedFirestoreWilayaCode.value = wilayaCode?.coerceIn(1, 58)
    }

    fun selectFirestoreCategory(categoryId: String?) {
        _selectedFirestoreCategoryId.value = categoryId?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun resetFirestoreFilters() {
        _firestoreSearchQuery.value = ""
        _selectedFirestoreWilayaCode.value = null
        _selectedFirestoreCategoryId.value = null
    }

    fun selectCategory(categoryId: String?) {
        _selectedCategoryId.value = categoryId
        navigateTo(BeautizyScreen.EXPLORE)
    }

    fun selectProductCategory(categoryId: String) {
        _selectedProductCategoryId.value = categoryId
    }

    fun resolveEstablishment(establishmentId: String): Establishment {
        return firestoreEstablishments.value.find { it.id == establishmentId }
            ?: BeautizyCatalog.establishments.find { it.id == establishmentId }
            ?: BeautizyCatalog.establishments.first()
    }

    fun openEstablishmentDetail(establishmentId: String) {
        _selectedEstablishmentId.value = establishmentId
        val firstService = BeautizyCatalog.services.firstOrNull { it.establishmentId == establishmentId }
            ?: BeautizyCatalog.services.first()
        _selectedServiceIdForBooking.value = firstService.id
        navigateTo(BeautizyScreen.ESTABLISHMENT_DETAIL)
    }

    fun openProfessionalDetail(professionalId: String) {
        _selectedProfessionalId.value = professionalId
        navigateTo(BeautizyScreen.PRO_PROFILE_DETAIL)
    }

    fun openPhotoGallery(establishmentId: String) {
        _selectedEstablishmentId.value = establishmentId
        navigateTo(BeautizyScreen.PHOTO_GALLERY)
    }

    fun startBookingForService(establishmentId: String, serviceId: String, proId: String? = null) {
        _selectedEstablishmentId.value = establishmentId
        _selectedServiceIdForBooking.value = serviceId
        if (proId != null) {
            _selectedProfessionalId.value = proId
        } else {
            val matchingPro = BeautizyCatalog.professionals.firstOrNull { it.establishmentId == establishmentId }
                ?: BeautizyCatalog.professionals.first()
            _selectedProfessionalId.value = matchingPro.id
        }
        navigateTo(BeautizyScreen.BOOKING_WIZARD)
    }

    fun openProductDetail(productId: String) {
        _selectedProductId.value = productId
        navigateTo(BeautizyScreen.PRODUCT_DETAIL)
    }

    fun toggleFavorite(itemId: String, itemType: String) {
        if (itemType == "ESTABLISHMENT") {
            toggleEstablishmentFavorite(resolveEstablishment(itemId))
            return
        }
        viewModelScope.launch {
            val current = favorites.value.any { it.itemId == itemId }
            if (current) {
                dao.deleteFavorite(itemId)
            } else {
                dao.insertFavorite(FavoriteEntity(itemId = itemId, itemType = itemType))
            }
        }
    }

    fun toggleEstablishmentFavorite(establishment: Establishment) {
        viewModelScope.launch {
            val isCurrentlyFavorite = favoriteSalonIds.value.contains(establishment.id)
            if (isCurrentlyFavorite) {
                dao.deleteFavorite(establishment.id)
            } else {
                dao.insertFavorite(FavoriteEntity(itemId = establishment.id, itemType = "ESTABLISHMENT"))
            }
            val lang = userPrefs.value.languageCode
            if (firebaseAuth?.currentUser != null && firestoreFavRepo != null) {
                val result = if (isCurrentlyFavorite) {
                    firestoreFavRepo.removeFavorite(establishment.id)
                } else {
                    firestoreFavRepo.addFavorite(establishment)
                }
                if (result.isSuccess) {
                    showFeedback(
                        if (isCurrentlyFavorite) {
                            when (lang) {
                                "ar" -> "تمت إزالة الصالون من المفضلة السحابية"
                                "en" -> "Salon removed from Firestore favorites"
                                else -> "Salon retiré de vos favoris Firestore"
                            }
                        } else {
                            when (lang) {
                                "ar" -> "تم حفظ الصالون في ملفك السحابي"
                                "en" -> "Salon saved to your Firestore profile"
                                else -> "Salon enregistré dans votre profil Firestore"
                            }
                        }
                    )
                } else {
                    showFeedback(
                        result.exceptionOrNull()?.localizedMessage
                            ?: "Erreur de synchronisation Firestore"
                    )
                }
            } else {
                showFeedback(
                    if (isCurrentlyFavorite) {
                        when (lang) {
                            "ar" -> "تمت الإزالة من المفضلة المحلية"
                            "en" -> "Removed from local favorites"
                            else -> "Retiré des favoris locaux"
                        }
                    } else {
                        when (lang) {
                            "ar" -> "تم الحفظ محلياً • سجّل الدخول بجوجل للمزامنة مع السحابة"
                            "en" -> "Saved locally • Sign in with Google in Profile to sync"
                            else -> "Enregistré localement • Connectez-vous avec Google dans Profil pour synchroniser"
                        }
                    }
                )
            }
        }
    }

    fun removeFirestoreFavorite(establishmentId: String) {
        viewModelScope.launch {
            dao.deleteFavorite(establishmentId)
            val res = firestoreFavRepo?.removeFavorite(establishmentId)
            val lang = userPrefs.value.languageCode
            if (res?.isSuccess == true) {
                showFeedback(
                    when (lang) {
                        "ar" -> "تمت إزالة الصالون من المفضلة"
                        "en" -> "Salon removed from favorites"
                        else -> "Salon retiré des favoris"
                    }
                )
            } else if (res != null && res.isFailure) {
                showFeedback(res.exceptionOrNull()?.localizedMessage ?: "Erreur lors de la suppression Firestore")
            }
        }
    }

    /**
     * LOT 2d B2: records locally a booking that Firestore has ALREADY accepted (booking + agenda
     * transaction committed). The local row keeps the real ISO date as dateLabel, which is how a
     * B2 appointment is recognised later (cancellation must release its agenda cells).
     */
    fun recordConfirmedB2Booking(booking: B2ConfirmedBooking) {
        viewModelScope.launch {
            val price = booking.priceDzd.coerceAtLeast(0)
            val notes = buildString {
                append(booking.notes)
                booking.ritual?.let { r ->
                    if (isNotEmpty()) append(" • ")
                    append("Rituel: ${r.nameFr}")
                }
            }.take(300)
            val insertedLocally = dao.insertAppointmentIfAbsent(
                AppointmentEntity(
                    ticketCode = booking.ticketCode,
                    establishmentId = booking.establishmentId,
                    establishmentNameFr = resolveEstablishment(booking.establishmentId).nameFr,
                    establishmentNameAr = resolveEstablishment(booking.establishmentId).nameAr,
                    serviceId = booking.service.id,
                    serviceNameFr = booking.service.nameFr,
                    serviceNameAr = booking.service.nameAr,
                    stylistNameFr = booking.professional.nameFr,
                    stylistNameAr = booking.professional.nameAr,
                    dateLabel = booking.date.iso,
                    timeSlot = booking.startTime,
                    priceDzd = price,
                    status = "UPCOMING",
                    customerPhone = userPrefs.value.userPhone,
                    notes = notes
                )
            )
            if (insertedLocally) {
                prefsRepo.addLoyaltyPoints((price / 100).coerceAtLeast(10))
                dao.insertNotification(
                    NotificationEntity(
                        titleFr = "Nouveau RDV Confirmé #${booking.ticketCode}",
                        titleAr = "تم تأكيد موعد جديد #${booking.ticketCode}",
                        messageFr = "${booking.service.nameFr} avec ${booking.professional.nameFr} le ${booking.date.iso} à ${booking.startTime} ($price DA).",
                        messageAr = "${booking.service.nameAr} مع ${booking.professional.nameAr} يوم ${booking.date.iso} على الساعة ${booking.startTime} ($price د.ج).",
                        timeLabelFr = "À l'instant",
                        timeLabelAr = "الآن",
                        isRead = false,
                        type = "BOOKING"
                    )
                )
                SyncArchitectureManager.enqueueLocalOperation(
                    dao = dao,
                    entityTable = "appointments",
                    recordUuid = booking.ticketCode,
                    operationType = "CREATE_APPOINTMENT",
                    actorRole = "CUSTOMER",
                    payloadSummary = "${booking.ticketCode} (${booking.service.nameFr} - $price DA)"
                )
            }
            if (firebaseAuth?.currentUser != null) {
                val est = resolveEstablishment(booking.establishmentId)
                firestoreApptRepo?.createAppointment(
                    ticketCode = booking.ticketCode,
                    establishmentId = booking.establishmentId,
                    establishmentNameFr = est.nameFr,
                    establishmentNameAr = est.nameAr,
                    establishmentNameEn = est.nameEn,
                    serviceId = booking.service.id,
                    serviceNameFr = booking.service.nameFr,
                    serviceNameAr = booking.service.nameAr,
                    serviceNameEn = booking.service.nameEn,
                    stylistNameFr = booking.professional.nameFr,
                    stylistNameAr = booking.professional.nameAr,
                    dateLabel = booking.date.iso,
                    timeSlot = booking.startTime,
                    priceDzd = price.toLong(),
                    status = "UPCOMING",
                    notes = notes
                )
            }
        }
    }

    fun cancelFirestoreAppointment(appointmentId: String) {
        viewModelScope.launch {
            val res = firestoreApptRepo?.updateAppointmentStatus(appointmentId, "CANCELLED")
            if (res?.isSuccess == true) {
                showFeedback(
                    when (userPrefs.value.languageCode) {
                        "ar" -> "تم إلغاء الموعد في السحابة"
                        "en" -> "Appointment cancelled in Firebase"
                        else -> "Rendez-vous annulé dans Firebase"
                    }
                )
            } else {
                showFeedback(res?.exceptionOrNull()?.localizedMessage ?: "Erreur lors de l'annulation Firebase")
            }
        }
    }

    fun rebookFromFirestoreAppointment(appt: FirestoreAppointment) {
        val srvId = appt.serviceId.ifBlank { BeautizyCatalog.services.first().id }
        val estId = appt.establishmentId.ifBlank { BeautizyCatalog.establishments.first().id }
        startBookingForService(estId, srvId)
    }

    fun rescheduleAppointment(appointmentId: Int, newDateLabel: String, newTimeSlot: String, newNotes: String) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            val targetAppt = dao.getAllAppointments().first().find { it.id == appointmentId }
            val check = if (BusinessRole.fromCode(latestPrefs.activeRole) == BusinessRole.PROFESSIONAL) {
                RoleSecurityManager.checkPermission(latestPrefs, ProtectedPermission.PRO_MANAGE_OWN_APPOINTMENTS)
            } else {
                RoleSecurityManager.checkCustomerAppointmentOwnership(
                    prefs = latestPrefs,
                    appointmentCustomerPhone = targetAppt?.customerPhone.orEmpty()
                )
            }
            if (check is SecurityCheckResult.Denied) {
                showFeedback(check.messageForLang(latestPrefs.languageCode))
                return@launch
            }
            // LOT 2d B2: a booking held in a professional's agenda is frozen on the server (B4);
            // moving it means cancelling it (which frees its cells) and booking again.
            if (targetAppt != null && B2Keys.isB2DateLabel(targetAppt.dateLabel)) {
                showFeedback(b2RescheduleRefusedMessage(latestPrefs.languageCode))
                return@launch
            }
            // LOT 2: only an UPCOMING appointment can be rescheduled (atomic compare-and-set).
            val moved = dao.rescheduleAppointment(
                id = appointmentId,
                dateLabel = newDateLabel,
                timeSlot = newTimeSlot,
                notes = newNotes
            )
            if (!moved) {
                showFeedback(invalidTransitionMessage(latestPrefs.languageCode))
                return@launch
            }
            dao.insertNotification(
                NotificationEntity(
                    titleFr = "Rendez-vous modifié",
                    titleAr = "تم تعديل الموعد",
                    messageFr = "Votre créneau a été déplacé au $newDateLabel à $newTimeSlot.",
                    messageAr = "تم نقل موعدك إلى $newDateLabel على الساعة $newTimeSlot.",
                    timeLabelFr = "À l'instant",
                    timeLabelAr = "الآن",
                    isRead = false,
                    type = "BOOKING"
                )
            )
        }
    }

    fun completeAppointment(appointmentId: Int) {
        viewModelScope.launch {
            val prefs = verifyPrivilegedAction(permission = ProtectedPermission.PRO_MANAGE_OWN_APPOINTMENTS) ?: return@launch
            val targetAppt = dao.getAllAppointments().first().find { it.id == appointmentId }
            val isB2Upcoming = targetAppt != null &&
                B2Keys.isB2DateLabel(targetAppt.dateLabel) &&
                AppointmentStatus.fromCode(targetAppt.status) == AppointmentStatus.UPCOMING

            // B2 is server-authoritative: only mark Room after Firestore accepts completion.
            // Unlike cancellation, completion deliberately leaves the professional's agenda intact.
            if (isB2Upcoming) {
                val outcome = b2BookingEngine?.complete(targetAppt!!.establishmentId, targetAppt.ticketCode)
                    ?: B2CompleteOutcome.Failure("Firebase unavailable")
                if (outcome != B2CompleteOutcome.Completed) {
                    showFeedback(
                        when (outcome) {
                            B2CompleteOutcome.NotSignedIn -> when (prefs.languageCode) {
                                "ar" -> "يرجى تسجيل الدخول لإكمال الحجز."
                                "en" -> "Sign in to complete this booking."
                                else -> "Connectez-vous pour terminer cette réservation."
                            }
                            B2CompleteOutcome.Denied -> when (prefs.languageCode) {
                                "ar" -> "ليس لديك صلاحية إكمال هذا الحجز."
                                "en" -> "You are not authorized to complete this booking."
                                else -> "Vous n'êtes pas autorisé à terminer cette réservation."
                            }
                            B2CompleteOutcome.Network -> when (prefs.languageCode) {
                                "ar" -> "تعذر الاتصال. لم يتم تأكيد إكمال الحجز."
                                "en" -> "Connection failed. Booking completion was not confirmed."
                                else -> "Connexion impossible. La fin du rendez-vous n'est pas confirmée."
                            }
                            B2CompleteOutcome.NotCompletable -> when (prefs.languageCode) {
                                "ar" -> "هذا الحجز لم يعد قابلاً للإكمال."
                                "en" -> "This booking can no longer be completed."
                                else -> "Cette réservation ne peut plus être terminée."
                            }
                            is B2CompleteOutcome.Failure -> outcome.message
                            B2CompleteOutcome.Completed -> ""
                        }
                    )
                    return@launch
                }
            }

            if (!transitionAppointment(appointmentId, AppointmentStatus.COMPLETED)) {
                showFeedback(invalidTransitionMessage(prefs.languageCode))
            }
        }
    }

    fun cancelAppointment(appointmentId: Int) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            val targetAppt = dao.getAllAppointments().first().find { it.id == appointmentId }
            val check = if (BusinessRole.fromCode(latestPrefs.activeRole) == BusinessRole.PROFESSIONAL) {
                RoleSecurityManager.checkPermission(latestPrefs, ProtectedPermission.PRO_MANAGE_OWN_APPOINTMENTS)
            } else {
                RoleSecurityManager.checkCustomerAppointmentOwnership(
                    prefs = latestPrefs,
                    appointmentCustomerPhone = targetAppt?.customerPhone.orEmpty()
                )
            }
            if (check is SecurityCheckResult.Denied) {
                showFeedback(check.messageForLang(latestPrefs.languageCode))
                return@launch
            }
            // LOT 2d B2: the authoritative booking and its agenda are cancelled atomically first.
            // Room and the legacy history projection are reconciled only after server acceptance.
            val isB2Upcoming = targetAppt != null &&
                B2Keys.isB2DateLabel(targetAppt.dateLabel) &&
                AppointmentStatus.fromCode(targetAppt.status) == AppointmentStatus.UPCOMING
            if (isB2Upcoming) {
                val engine = b2BookingEngine
                val outcome = engine?.cancel(targetAppt!!.establishmentId, targetAppt.ticketCode)
                    ?: B2CancelOutcome.Failure("Firebase unavailable")
                if (outcome != B2CancelOutcome.Cancelled) {
                    showFeedback(b2CancelRefusedMessage(outcome, latestPrefs.languageCode))
                    return@launch
                }
            }

            val localChanged = transitionAppointment(appointmentId, AppointmentStatus.CANCELLED)
            if (!localChanged) {
                showFeedback(invalidTransitionMessage(latestPrefs.languageCode))
            }

            // The user/{uid}/appointments document is only a compatibility projection for
            // existing history consumers; keep its status aligned with the authoritative B2 row.
            // The compatibility projection lives under users/{customerUid}/appointments.
            // A professional/admin must never try to update it under their own UID; B2's
            // establishment booking is authoritative for those actors.
            if (
                isB2Upcoming &&
                BusinessRole.fromCode(latestPrefs.activeRole) == BusinessRole.CUSTOMER &&
                firebaseAuth?.currentUser != null
            ) {
                val mirrorResult = firestoreApptRepo?.updateAppointmentStatus(targetAppt!!.ticketCode, "CANCELLED")
                if (mirrorResult?.isFailure == true) {
                    showFeedback(
                        when (latestPrefs.languageCode) {
                            "ar" -> "تم إلغاء الحجز، لكن تعذّرت مزامنة سجل المواعيد السحابي."
                            "en" -> "Booking cancelled, but the cloud appointment history could not be synchronized."
                            else -> "Réservation annulée, mais l'historique cloud n'a pas pu être synchronisé."
                        }
                    )
                }
            }
        }
    }

    private fun b2RescheduleRefusedMessage(lang: String): String = when (lang) {
        "ar" -> "لا يمكن تعديل هذا الحجز: ألغه ثم احجز موعداً جديداً."
        "en" -> "This booking cannot be moved: cancel it, then book a new slot."
        else -> "Cette réservation ne peut pas être déplacée : annulez-la puis réservez un nouveau créneau."
    }

    private fun b2CancelRefusedMessage(outcome: B2CancelOutcome, lang: String): String = when (outcome) {
        B2CancelOutcome.NotSignedIn -> when (lang) {
            "ar" -> "سجّل الدخول بجوجل لإلغاء هذا الحجز."
            "en" -> "Sign in with Google to cancel this booking."
            else -> "Connectez-vous avec Google pour annuler cette réservation."
        }
        B2CancelOutcome.Network -> when (lang) {
            "ar" -> "تعذّر الاتصال بالشبكة: لم يتم إلغاء الحجز."
            "en" -> "No network connection: the booking was not cancelled."
            else -> "Connexion réseau impossible : la réservation n'a pas été annulée."
        }
        else -> when (lang) {
            "ar" -> "رفض الخادم الإلغاء: لم يتم تغيير الحجز."
            "en" -> "The server refused the cancellation: the booking is unchanged."
            else -> "Annulation refusée par le serveur : la réservation est inchangée."
        }
    }

    /**
     * LOT 2 — Applies an appointment status change only if the lifecycle allows it, atomically
     * (the row must still hold the status that was read). Returns false otherwise.
     */
    private suspend fun transitionAppointment(appointmentId: Int, target: AppointmentStatus): Boolean =
        dao.transitionAppointment(appointmentId, target)

    private fun invalidTransitionMessage(lang: String): String = when (lang) {
        "ar" -> "لا يمكن تطبيق هذا التغيير على حالته الحالية."
        "en" -> "This change is not allowed in its current status."
        else -> "Cette modification n'est pas possible dans son statut actuel."
    }

    fun addToCart(productId: String) {
        viewModelScope.launch {
            val stockItem = merchantProducts.value.find { it.productId == productId }
            val currentQty = cartItems.value.find { it.productId == productId }?.quantity ?: 0
            if (stockItem != null && currentQty >= stockItem.stockQuantity) {
                showFeedback("Stock max atteint (${stockItem.stockQuantity})")
                return@launch
            }
            dao.upsertCartItem(CartItemEntity(productId = productId, quantity = currentQty + 1))
        }
    }

    fun updateCartQuantity(productId: String, newQty: Int) {
        viewModelScope.launch {
            if (newQty <= 0) {
                dao.deleteCartItem(productId)
            } else {
                val stockItem = merchantProducts.value.find { it.productId == productId }
                val capped = if (stockItem != null) newQty.coerceAtMost(stockItem.stockQuantity) else newQty
                dao.upsertCartItem(CartItemEntity(productId = productId, quantity = capped))
            }
        }
    }

    fun checkoutCartOrder(
        wilayaCode: Int,
        wilayaNameFr: String,
        wilayaNameAr: String,
        communeName: String,
        subtotalDzd: Int,
        deliveryFeeDzd: Int,
        totalDzd: Int,
        discountDzd: Int = 0,
        deliveryMode: String = "DOMICILE"
    ) {
        viewModelScope.launch {
            val currentCart = cartItems.value
            if (currentCart.isEmpty()) return@launch
            val orderCode = BeautizyIds.generateUnique(BeautizyIds.ORDER_PREFIX) {
                dao.countOrdersWithCode(it) > 0
            }

            // Decrement real merchant inventory in Room
            val summaryParts = mutableListOf<String>()
            val currentStockMap = merchantProducts.value.associateBy { it.productId }
            currentCart.forEach { line ->
                val prod = currentStockMap[line.productId]
                if (prod != null) {
                    val remaining = (prod.stockQuantity - line.quantity).coerceAtLeast(0)
                    dao.updateProductStock(prod.productId, remaining)
                    summaryParts.add("${line.quantity}x ${prod.nameFr}")
                } else {
                    summaryParts.add("${line.quantity}x ${line.productId}")
                }
            }

            val modeSuffix = if (deliveryMode == "STOP_DESK") " [Stop-Desk]" else ""
            val earnedPoints = (totalDzd / 100).coerceAtLeast(10)
            dao.insertOrder(
                OrderEntity(
                    orderCode = orderCode,
                    source = "MARKETPLACE",
                    customerName = userPrefs.value.userFullName,
                    customerPhone = userPrefs.value.userPhone,
                    wilayaCode = wilayaCode,
                    communeName = communeName,
                    itemsSummary = summaryParts.joinToString(", ") + modeSuffix,
                    subtotalDzd = subtotalDzd,
                    discountDzd = discountDzd.coerceAtLeast(0),
                    deliveryFeeDzd = deliveryFeeDzd,
                    totalDzd = totalDzd,
                    paymentMethod = "COD",
                    status = "PENDING",
                    loyaltyPointsEarned = earnedPoints
                )
            )
            dao.insertMerchantTransaction(
                MerchantTransactionEntity(
                    type = "REVENUE",
                    category = "Commande Marketplace",
                    description = "Commande $orderCode — $wilayaNameFr$modeSuffix",
                    amountDzd = totalDzd,
                    referenceCode = orderCode
                )
            )
            prefsRepo.addLoyaltyPoints(earnedPoints)
            dao.clearCart()
            dao.insertNotification(
                NotificationEntity(
                    titleFr = "Commande Cosmétique #$orderCode",
                    titleAr = "طلب مستحضرات تجميل #$orderCode",
                    messageFr = "Commande de $totalDzd DA enregistrée vers $wilayaNameFr (Paiement à la livraison).",
                    messageAr = "تم تسجيل طلبك بقيمة $totalDzd د.ج للتوصيل إلى ولاية $wilayaNameAr (الدفع عند الاستلام).",
                    timeLabelFr = "À l'instant",
                    timeLabelAr = "الآن",
                    isRead = false,
                    type = "ORDER"
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                entityTable = "orders",
                recordUuid = orderCode,
                operationType = "CREATE_MARKETPLACE_ORDER",
                actorRole = "CUSTOMER",
                payloadSummary = "$orderCode ($totalDzd DA - Wilaya $wilayaCode)"
            )
        }
    }

    // --- Account & Auth ---
    fun saveUserAccount(fullName: String, phone: String, email: String) {
        viewModelScope.launch {
            prefsRepo.updateAccount(
                isLoggedIn = true,
                fullName = fullName.trim(),
                phone = phone.trim(),
                email = email.trim()
            )
        }
    }

    fun logoutUser(context: android.content.Context? = null) {
        viewModelScope.launch {
            if (context != null) {
                AuthManager(context).signOut()
            } else {
                firebaseAuth?.signOut()
            }
            prefsRepo.updateAccount(
                isLoggedIn = false,
                fullName = "",
                phone = "",
                email = ""
            )
            // LOT 1: signing out always drops every non-CUSTOMER role.
            prefsRepo.applyRoleGrant(RemoteRoleGrant.CUSTOMER_ONLY)
            activeRoleInMemory = BusinessRole.CUSTOMER.code
        }
    }

    fun signInWithGoogle(context: android.content.Context, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val authManager = AuthManager(context)
            val result = authManager.signInWithGoogle()
            if (result.isSuccess) {
                val email = authManager.getCurrentUserEmail().orEmpty()
                val name = authManager.getCurrentUserName().orEmpty()
                // Keep the phone the user typed themselves; never inject a fictitious number.
                val currentPhone = prefsRepo.preferencesFlow.first().userPhone
                prefsRepo.updateAccount(
                    isLoggedIn = true,
                    fullName = name,
                    phone = currentPhone,
                    email = email
                )
                withContext(Dispatchers.Main) { onSuccess() }
            } else {
                val err = result.exceptionOrNull()?.localizedMessage ?: "Échec de l'authentification Google"
                withContext(Dispatchers.Main) { onError(err) }
            }
        }
    }

    // --- Professional Space ---
    fun addCustomProService(nameFr: String, nameAr: String, priceDzd: Int, durationMinutes: Int) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            val targetEstId = latestPrefs.ownedEstablishmentId
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_MANAGE_OWN_SERVICES,
                targetEstablishmentId = targetEstId
            ) ?: return@launch
            val safeNameFr = nameFr.ifBlank { "Soin Signature Oran [DÉMO]" }
            dao.insertCustomProService(
                CustomServiceEntity(
                    establishmentId = targetEstId,
                    nameFr = safeNameFr,
                    nameAr = nameAr.ifBlank { "عناية خاصة وهران [تجريبي]" },
                    categoryId = "cat_coiffure",
                    durationMinutes = durationMinutes.coerceIn(15, 300),
                    priceDzd = priceDzd.coerceAtLeast(500),
                    isAvailable = true
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                entityTable = "custom_pro_services",
                recordUuid = "srv_${System.currentTimeMillis()}",
                operationType = "UPSERT_PRO_SERVICE",
                actorRole = "PROFESSIONAL",
                payloadSummary = "$safeNameFr (${priceDzd.coerceAtLeast(500)} DA)"
            )
        }
    }

    fun toggleCustomProServiceAvailability(item: CustomServiceEntity) {
        viewModelScope.launch {
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_MANAGE_OWN_SERVICES,
                targetEstablishmentId = item.establishmentId
            ) ?: return@launch
            dao.updateCustomProService(item.id, !item.isAvailable, item.priceDzd)
        }
    }

    fun updateCustomProServicePrice(item: CustomServiceEntity, newPriceDzd: Int) {
        viewModelScope.launch {
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_MANAGE_OWN_SERVICES,
                targetEstablishmentId = item.establishmentId
            ) ?: return@launch
            dao.updateCustomProService(item.id, item.isAvailable, newPriceDzd.coerceAtLeast(500))
        }
    }

    fun deleteCustomProService(id: Int) {
        viewModelScope.launch {
            val targetService = dao.getCustomProServices().first().find { it.id == id }
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_MANAGE_OWN_SERVICES,
                targetEstablishmentId = targetService?.establishmentId ?: latestPrefs.ownedEstablishmentId
            ) ?: return@launch
            dao.deleteCustomProService(id)
        }
    }

    fun saveProProfile(profile: ProProfileEntity) {
        viewModelScope.launch {
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_EDIT_OWN_ESTABLISHMENT,
                targetEstablishmentId = profile.id
            ) ?: return@launch
            dao.upsertProProfile(profile)
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                entityTable = "pro_profile",
                recordUuid = profile.id,
                operationType = "UPDATE_PRO_PROFILE",
                actorRole = "PROFESSIONAL",
                payloadSummary = "${profile.nameFr} (${profile.openingHours})"
            )
        }
    }

    fun addProTeamMember(name: String, roleTitle: String, phone: String, specialties: String) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_MANAGE_OWN_CLIENTS_AND_TEAM,
                targetEstablishmentId = latestPrefs.ownedEstablishmentId
            ) ?: return@launch
            dao.insertProTeamMember(
                ProTeamMemberEntity(
                    name = name.trim(),
                    roleTitle = roleTitle.trim(),
                    phone = phone.trim(),
                    specialties = specialties.trim(),
                    isAvailable = true
                )
            )
        }
    }

    fun toggleProTeamAvailability(member: ProTeamMemberEntity) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_MANAGE_OWN_CLIENTS_AND_TEAM,
                targetEstablishmentId = latestPrefs.ownedEstablishmentId
            ) ?: return@launch
            dao.updateProTeamAvailability(member.id, !member.isAvailable)
        }
    }

    fun deleteProTeamMember(id: Int) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_MANAGE_OWN_CLIENTS_AND_TEAM,
                targetEstablishmentId = latestPrefs.ownedEstablishmentId
            ) ?: return@launch
            dao.deleteProTeamMember(id)
        }
    }

    fun addProGalleryPhoto(captionFr: String, captionAr: String, tag: String, drawableKey: String) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_EDIT_OWN_ESTABLISHMENT,
                targetEstablishmentId = latestPrefs.ownedEstablishmentId
            ) ?: return@launch
            dao.insertProGalleryPhoto(
                ProGalleryEntity(
                    captionFr = captionFr.ifBlank { "Ambiance Salon" },
                    captionAr = captionAr.ifBlank { "أجواء الصالون" },
                    captionEn = captionFr.ifBlank { "Salon Ambience" },
                    tag = tag.ifBlank { "Portfolio" },
                    drawableKey = drawableKey
                )
            )
        }
    }

    fun deleteProGalleryPhoto(id: Int) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_EDIT_OWN_ESTABLISHMENT,
                targetEstablishmentId = latestPrefs.ownedEstablishmentId
            ) ?: return@launch
            dao.deleteProGalleryPhoto(id)
        }
    }

    fun addProClient(fullName: String, phone: String, notes: String) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_MANAGE_OWN_CLIENTS_AND_TEAM,
                targetEstablishmentId = latestPrefs.ownedEstablishmentId
            ) ?: return@launch
            dao.insertProClient(
                ProClientEntity(
                    fullName = fullName.trim(),
                    phone = phone.trim(),
                    notes = notes.trim(),
                    visitsCount = 1,
                    totalSpentDzd = 0,
                    loyaltyPoints = 20,
                    lastVisitLabel = "Aujourd'hui"
                )
            )
        }
    }

    fun logProClientVisit(clientId: Int, amountDzd: Int) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_MANAGE_OWN_CLIENTS_AND_TEAM,
                targetEstablishmentId = latestPrefs.ownedEstablishmentId
            ) ?: return@launch
            dao.logClientVisit(
                id = clientId,
                amountDzd = amountDzd.coerceAtLeast(500),
                points = (amountDzd / 100).coerceAtLeast(10),
                visitLabel = "Aujourd'hui"
            )
        }
    }

    fun registerNewProEstablishment(
        nameFr: String,
        nameAr: String,
        ownerName: String,
        phone: String,
        wilaya: WilayaInfo,
        commune: CommuneInfo
    ) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_EDIT_OWN_ESTABLISHMENT,
                targetEstablishmentId = latestPrefs.ownedEstablishmentId
            ) ?: return@launch
            val id = "mod_custom_${System.currentTimeMillis()}"
            dao.upsertModerationEstablishment(
                EstablishmentModerationEntity(
                    establishmentId = id,
                    nameFr = nameFr,
                    nameAr = nameAr,
                    ownerName = ownerName,
                    phone = phone,
                    wilayaCode = wilaya.code,
                    communeNameFr = commune.nameFr,
                    communeNameAr = commune.nameAr,
                    status = "PENDING",
                    submittedAt = "RC ${wilaya.codeStr}/00-${(100000..999999).random()}B26"
                )
            )
        }
    }

    // --- Merchant & POS Space ---
    fun recordPosSale(
        posBasket: Map<String, Int>,
        customerName: String,
        customerPhone: String,
        discountDzd: Int
    ) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.MERCHANT_POS_CHECKOUT,
                targetShopId = latestPrefs.ownedMerchantShopId
            ) ?: return@launch
            if (posBasket.isEmpty()) return@launch
            val stockMap = merchantProducts.value.associateBy { it.productId }
            var subtotal = 0
            val summary = mutableListOf<String>()

            posBasket.forEach { (prodId, qty) ->
                val prod = stockMap[prodId]
                if (prod != null && qty > 0) {
                    val actualQty = qty.coerceAtMost(prod.stockQuantity)
                    if (actualQty > 0) {
                        subtotal += prod.salePriceDzd * actualQty
                        dao.updateProductStock(prod.productId, (prod.stockQuantity - actualQty).coerceAtLeast(0))
                        summary.add("${actualQty}x ${prod.nameFr}")
                    }
                }
            }
            if (subtotal <= 0) return@launch

            val safeDiscount = discountDzd.coerceIn(0, subtotal)
            val finalTotal = (subtotal - safeDiscount).coerceAtLeast(0)
            val orderCode = BeautizyIds.generateUnique(BeautizyIds.POS_PREFIX) {
                dao.countOrdersWithCode(it) > 0
            }
            val points = (finalTotal / 100).coerceAtLeast(5)

            dao.insertOrder(
                OrderEntity(
                    orderCode = orderCode,
                    source = "POS",
                    customerName = customerName.ifBlank { "Client Comptoir" },
                    customerPhone = customerPhone.ifBlank { "+213 550 00 00 00" },
                    wilayaCode = latestPrefs.selectedWilayaCode,
                    communeName = AlgeriaGeoData.getWilayaByCode(latestPrefs.selectedWilayaCode).nameFr,
                    itemsSummary = summary.joinToString(", "),
                    subtotalDzd = subtotal,
                    discountDzd = safeDiscount,
                    deliveryFeeDzd = 0,
                    totalDzd = finalTotal,
                    paymentMethod = "CASH_POS",
                    status = "DELIVERED",
                    loyaltyPointsEarned = points
                )
            )
            dao.insertMerchantTransaction(
                MerchantTransactionEntity(
                    type = "REVENUE",
                    category = "Caisse POS",
                    description = "Ticket $orderCode (${summary.joinToString(", ")})",
                    amountDzd = finalTotal,
                    referenceCode = orderCode
                )
            )
            prefsRepo.addLoyaltyPoints(points)
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                entityTable = "orders",
                recordUuid = orderCode,
                operationType = "CREATE_POS_SALE",
                actorRole = "MERCHANT",
                payloadSummary = "$orderCode ($finalTotal DA)"
            )
        }
    }

    fun addMerchantProduct(
        nameFr: String,
        nameAr: String,
        brand: String,
        supplierName: String,
        costPriceDzd: Int,
        salePriceDzd: Int,
        stockQty: Int
    ) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.MERCHANT_MANAGE_OWN_STOCK_AND_PRICES,
                targetShopId = latestPrefs.ownedMerchantShopId
            ) ?: return@launch
            val sku = BeautizyIds.generateUnique(BeautizyIds.SKU_PREFIX) {
                dao.countProductsWithSku(it) > 0
            }
            val id = "prod_custom_${sku.lowercase()}"
            dao.upsertMerchantProduct(
                MerchantProductEntity(
                    productId = id,
                    sku = sku,
                    categoryId = "pcat_serums",
                    nameFr = nameFr.ifBlank { "Nouveau Produit DZ" },
                    nameAr = nameAr.ifBlank { "منتج تجميل جديد" },
                    nameEn = nameFr.ifBlank { "New Beauty Product" },
                    brand = brand.ifBlank { "BEAUTIZY DZ" },
                    supplierName = supplierName.ifBlank { "Fournisseur Local" },
                    costPriceDzd = costPriceDzd.coerceAtLeast(100),
                    salePriceDzd = salePriceDzd.coerceAtLeast(200),
                    stockQuantity = stockQty.coerceAtLeast(0),
                    minStockAlert = 5,
                    drawableKey = "elixir",
                    isActive = true,
                    isDemoRecord = false
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                entityTable = "merchant_products",
                recordUuid = id,
                operationType = "UPSERT_MERCHANT_PRODUCT",
                actorRole = "MERCHANT",
                payloadSummary = "$sku (${nameFr.ifBlank { "Nouveau Produit DZ" }})"
            )
        }
    }

    fun adjustProductStock(product: MerchantProductEntity, delta: Int) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.MERCHANT_MANAGE_OWN_STOCK_AND_PRICES,
                targetShopId = latestPrefs.ownedMerchantShopId
            ) ?: return@launch
            val updated = (product.stockQuantity + delta).coerceAtLeast(0)
            dao.updateProductStock(product.productId, updated)
        }
    }

    fun updateMerchantProductPrice(productId: String, newPrice: Int) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.MERCHANT_MANAGE_OWN_STOCK_AND_PRICES,
                targetShopId = latestPrefs.ownedMerchantShopId
            ) ?: return@launch
            dao.updateProductPrice(productId, newPrice.coerceAtLeast(100))
        }
    }

    fun updateOrderStatus(orderId: Int, newStatus: String) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.MERCHANT_MANAGE_OWN_ORDERS_AND_SUPPLIERS,
                targetShopId = latestPrefs.ownedMerchantShopId
            ) ?: return@launch
            // LOT 2: enforce the order lifecycle (PENDING → CONFIRMED → SHIPPED → DELIVERED, or CANCELLED).
            val allowed = dao.transitionOrder(orderId, OrderStatus.fromCode(newStatus))
            if (!allowed) showFeedback(invalidTransitionMessage(latestPrefs.languageCode))
        }
    }

    fun addSupplier(name: String, phone: String, wilayaCode: Int, specialty: String, balanceDzd: Int) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.MERCHANT_MANAGE_OWN_ORDERS_AND_SUPPLIERS,
                targetShopId = latestPrefs.ownedMerchantShopId
            ) ?: return@launch
            dao.insertSupplier(
                SupplierEntity(
                    name = name.trim(),
                    phone = phone.trim(),
                    wilayaCode = wilayaCode,
                    specialty = specialty.trim(),
                    balanceDzd = balanceDzd.coerceAtLeast(0),
                    isDemoRecord = false
                )
            )
        }
    }

    fun paySupplier(supplier: SupplierEntity, paymentDzd: Int) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.MERCHANT_MANAGE_OWN_FINANCES_AND_EXPORT,
                targetShopId = latestPrefs.ownedMerchantShopId
            ) ?: return@launch
            val paid = paymentDzd.coerceAtLeast(500)
            val newBalance = (supplier.balanceDzd - paid).coerceAtLeast(0)
            dao.updateSupplierBalance(supplier.id, newBalance)
            dao.insertMerchantTransaction(
                MerchantTransactionEntity(
                    type = "EXPENSE",
                    category = "Règlement Fournisseur",
                    description = "Paiement ${supplier.name}",
                    amountDzd = paid,
                    referenceCode = "SUP-${supplier.id}-${(100..999).random()}"
                )
            )
        }
    }

    fun addMerchantFinancialTransaction(type: String, category: String, description: String, amountDzd: Int) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.MERCHANT_MANAGE_OWN_FINANCES_AND_EXPORT,
                targetShopId = latestPrefs.ownedMerchantShopId
            ) ?: return@launch
            dao.insertMerchantTransaction(
                MerchantTransactionEntity(
                    type = type,
                    category = category.ifBlank { if (type == "REVENUE") "Recette" else "Dépense" },
                    description = description.ifBlank { "Opération caisse" },
                    amountDzd = amountDzd.coerceAtLeast(100),
                    referenceCode = "${if (type == "REVENUE") "REC" else "DEP"}-${(1000..9999).random()}"
                )
            )
        }
    }

    fun exportMerchantReport(format: String) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.MERCHANT_MANAGE_OWN_FINANCES_AND_EXPORT,
                targetShopId = latestPrefs.ownedMerchantShopId
            ) ?: return@launch
            val result = withContext(Dispatchers.IO) {
                when (format.uppercase()) {
                    "CSV" -> ReportExportManager.exportCsv(
                        context = appContext,
                        transactions = merchantTransactions.value,
                        products = merchantProducts.value,
                        orders = orders.value
                    )
                    "Z_REPORT" -> ReportExportManager.exportDailyZReport(
                        context = appContext,
                        transactions = merchantTransactions.value,
                        products = merchantProducts.value,
                        orders = orders.value
                    )
                    else -> ReportExportManager.exportTxt(
                        context = appContext,
                        transactions = merchantTransactions.value,
                        products = merchantProducts.value,
                        orders = orders.value
                    )
                }
            }
            _lastExportedReport.value = result
        }
    }

    fun dismissExportPreview() {
        _lastExportedReport.value = null
    }

    // --- National Admin Console (Auditable real administrative actions) ---
    fun updateEstablishmentModeration(
        establishmentId: String,
        targetName: String,
        wilayaCode: Int,
        newStatus: String,
        decisionNote: String
    ) {
        viewModelScope.launch {
            verifyPrivilegedAction(
                permission = ProtectedPermission.ADMIN_MODERATE_ESTABLISHMENT,
                adminDecisionReason = decisionNote
            ) ?: return@launch
            dao.updateModerationStatus(establishmentId, newStatus)
            dao.insertAdminAuditLog(
                AdminAuditLogEntity(
                    actionType = if (newStatus == "VERIFIED") "VERIFY_ESTABLISHMENT" else "SUSPEND_ESTABLISHMENT",
                    targetLabel = targetName,
                    wilayaCode = wilayaCode,
                    actorRole = "ADMIN_NATIONAL",
                    notes = decisionNote.trim()
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                entityTable = "moderation_establishments",
                recordUuid = establishmentId,
                operationType = "MODERATION_$newStatus",
                actorRole = "ADMIN",
                payloadSummary = "$targetName -> $newStatus (${decisionNote.trim()})"
            )
        }
    }

    fun adminToggleUserStatus(user: AdminUserEntity, decisionReason: String) {
        viewModelScope.launch {
            verifyPrivilegedAction(
                permission = ProtectedPermission.ADMIN_MODERATE_USER_ACCOUNT,
                adminDecisionReason = decisionReason
            ) ?: return@launch
            val nextStatus = if (user.status == "ACTIVE") "SUSPENDED" else "ACTIVE"
            dao.updateAdminUserStatus(user.id, nextStatus, user.isVerified)
            dao.insertAdminAuditLog(
                AdminAuditLogEntity(
                    actionType = "USER_STATUS",
                    targetLabel = "${user.fullName} (${user.role})",
                    wilayaCode = user.wilayaCode,
                    actorRole = "ADMIN_NATIONAL",
                    notes = decisionReason.trim()
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                entityTable = "admin_users",
                recordUuid = "user_${user.id}",
                operationType = "USER_STATUS_$nextStatus",
                actorRole = "ADMIN",
                payloadSummary = "${user.fullName} -> $nextStatus (${decisionReason.trim()})"
            )
        }
    }

    fun adminToggleUserVerified(user: AdminUserEntity, decisionReason: String) {
        viewModelScope.launch {
            verifyPrivilegedAction(
                permission = ProtectedPermission.ADMIN_MODERATE_USER_ACCOUNT,
                adminDecisionReason = decisionReason
            ) ?: return@launch
            val nextVerified = !user.isVerified
            dao.updateAdminUserStatus(user.id, user.status, nextVerified)
            dao.insertAdminAuditLog(
                AdminAuditLogEntity(
                    actionType = "USER_VERIFY",
                    targetLabel = "${user.fullName} (${user.role})",
                    wilayaCode = user.wilayaCode,
                    actorRole = "ADMIN_NATIONAL",
                    notes = decisionReason.trim()
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                entityTable = "admin_users",
                recordUuid = "user_${user.id}",
                operationType = "USER_VERIFY_$nextVerified",
                actorRole = "ADMIN",
                payloadSummary = "${user.fullName} verified=$nextVerified (${decisionReason.trim()})"
            )
        }
    }

    fun adminAddCategory(nameFr: String, nameAr: String, nameEn: String) {
        viewModelScope.launch {
            verifyPrivilegedAction(
                permission = ProtectedPermission.ADMIN_MANAGE_NATIONAL_CATEGORIES
            ) ?: return@launch
            val id = "cat_custom_${System.currentTimeMillis()}"
            dao.upsertAdminCategory(
                AdminCategoryEntity(
                    id = id,
                    nameFr = nameFr.trim(),
                    nameAr = nameAr.ifBlank { nameFr.trim() },
                    nameEn = nameEn.ifBlank { nameFr.trim() },
                    isActive = true,
                    sortOrder = adminCategories.value.size + 1
                )
            )
            dao.insertAdminAuditLog(
                AdminAuditLogEntity(
                    actionType = "CATEGORY_ADDED",
                    targetLabel = nameFr.trim(),
                    wilayaCode = 31,
                    actorRole = "ADMIN_NATIONAL",
                    notes = "Nouvelle catégorie nationale créée"
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                entityTable = "admin_categories",
                recordUuid = id,
                operationType = "UPSERT_CATEGORY",
                actorRole = "ADMIN",
                payloadSummary = nameFr.trim()
            )
        }
    }

    fun adminToggleCategory(cat: AdminCategoryEntity) {
        viewModelScope.launch {
            verifyPrivilegedAction(
                permission = ProtectedPermission.ADMIN_MANAGE_NATIONAL_CATEGORIES
            ) ?: return@launch
            dao.updateAdminCategoryActive(cat.id, !cat.isActive)
            dao.insertAdminAuditLog(
                AdminAuditLogEntity(
                    actionType = "CATEGORY_STATUS",
                    targetLabel = cat.nameFr,
                    wilayaCode = 31,
                    actorRole = "ADMIN_NATIONAL",
                    notes = if (!cat.isActive) "Catégorie activée" else "Catégorie masquée"
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                entityTable = "admin_categories",
                recordUuid = cat.id,
                operationType = "TOGGLE_CATEGORY",
                actorRole = "ADMIN",
                payloadSummary = "${cat.nameFr} active=${!cat.isActive}"
            )
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            dao.markAllNotificationsRead()
        }
    }

    // --- Phase O3 & O4: Local Backup, Confirmed Restore & Sync Outbox Inspection ---
    fun createLocalJsonBackup(isPreMigration: Boolean = false) {
        viewModelScope.launch {
            val summary = withContext(Dispatchers.IO) {
                BackupRestoreManager.createFullJsonBackup(
                    context = appContext,
                    dao = dao,
                    prefs = userPrefs.value,
                    isPreMigration = isPreMigration
                )
            }
            prefsRepo.setLastBackupLabel("${summary.createdAtLabel} (${summary.fileName})")
            _latestBackupPreview.value = summary
            showFeedback(
                when (userPrefs.value.languageCode) {
                    "ar" -> "تم إنشاء النسخة الاحتياطية بنجاح (${summary.totalRecordsCount} سجل)"
                    "en" -> "JSON Backup created (${summary.totalRecordsCount} records, SHA-256 verified)"
                    else -> "Sauvegarde JSON créée (${summary.totalRecordsCount} enregistrements, SHA-256 vérifié)"
                }
            )
        }
    }

    fun restoreFromBackupJson(
        rawJson: String,
        strategy: RestoreStrategy,
        userConfirmedDestructiveReplace: Boolean
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                BackupRestoreManager.restoreFromBackup(
                    dao = dao,
                    rawJson = rawJson,
                    strategy = strategy,
                    userConfirmedDestructiveReplace = userConfirmedDestructiveReplace,
                    database = database
                )
            }
            when (result) {
                is RestoreExecutionResult.Success -> {
                    _latestBackupPreview.value = null
                    showFeedback(
                        when (userPrefs.value.languageCode) {
                            "ar" -> result.messageAr
                            "en" -> result.messageEn
                            else -> result.messageFr
                        }
                    )
                }
                is RestoreExecutionResult.Failure -> {
                    showFeedback(
                        when (userPrefs.value.languageCode) {
                            "ar" -> result.errorAr
                            "en" -> result.errorEn
                            else -> result.errorFr
                        }
                    )
                }
            }
        }
    }

    fun dismissBackupPreview() {
        _latestBackupPreview.value = null
    }

    fun triggerSyncStatusCheck() {
        viewModelScope.launch {
            val result = OfflineLocalSyncGateway.pushOutboxBatch(syncOutboxItems.value)
            showFeedback(
                when (userPrefs.value.languageCode) {
                    "ar" -> result.statusMessageAr
                    "en" -> result.statusMessageEn
                    else -> result.statusMessageFr
                }
            )
        }
    }
}
