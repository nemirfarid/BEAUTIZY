package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.AuthManager
import com.example.BuildConfig
import com.example.data.AdminAuditLogEntity
import com.example.data.BookingDates
import com.example.data.DemoDataPolicy
import com.example.data.CommerceOperations
import com.example.data.AdminCategoryEntity
import com.example.data.AdminUserEntity
import com.example.data.AlgeriaGeoData
import com.example.data.AlgerianValidation
import com.example.data.AppointmentEntity
import com.example.data.BackupPreviewSummary
import com.example.data.BackupRestoreManager
import com.example.data.BeautizyCatalog
import com.example.data.BeautizyDatabase
import com.example.data.BeautizyPreferencesRepository
import com.example.data.BusinessRole
import com.example.data.CartItemEntity
import com.example.data.CommuneInfo
import com.example.data.CustomServiceEntity
import com.example.data.DemoMapPlaces
import com.example.data.MapFilter
import com.example.data.MapPlace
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
import com.example.data.SalonOffer
import com.example.data.BookingRequest
import com.example.data.BookingReminders
import com.example.data.BookingSettings
import com.example.data.BookingSettingsUiState
import com.example.data.FreeSlots
import com.example.data.LoyaltyCard
import com.example.data.LoyaltyCardsUiState
import com.example.data.LoyaltySettings
import com.example.data.SalonLoyaltyUiState
import com.example.data.CustomerAccessPolicy
import com.example.data.CustomerContact
import com.example.data.OrderRequest
import com.example.data.RequestStatus
import com.example.data.SalonOfferUiState
import com.example.data.SalonRequests
import com.example.data.SalonRequestsUiState
import com.example.data.ServerBooking
import com.example.data.ServerOrder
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
import com.example.data.FirestoreProApplicationsRepository
import com.example.data.PocketBaseTestServer
import com.example.data.ProApplicationsServer
import com.example.data.SharedPrefsTestServerStore
import com.example.data.TestServerAddress
import com.example.data.TestServerException
import com.example.data.TestServerState
import com.example.data.ProApplicationDraft
import com.example.data.ProApplicationLocalStore
import com.example.data.ProApplicationPolicy
import com.example.data.ProApplicationRecord
import com.example.data.ProWorkspaceBinding
import com.example.data.ProApplicationStatus
import com.example.data.ProApplicationUiState
import com.example.data.ServerAnswer
import com.example.data.filterEstablishments
import com.example.data.CatalogDeviceFlags
import com.example.data.CatalogPhoto
import com.example.data.LocalCatalog
import com.example.data.ProPhotoStore
import com.example.data.RemotePhoto
import com.example.data.FileMapListCache
import com.example.data.RetryBackoff
import com.example.data.ErrorReports
import com.example.data.SalonCatalog
import com.example.data.SalonPositionStore
import com.example.data.SalonPosition
import com.example.data.SalonKind
import com.example.data.ServerCatalog
import com.example.data.ServerSalon
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.emptyFlow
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
    FIRESTORE_SALONS,
    PRO_APPLICATION,
    TEST_SERVER_SALONS,
    TEST_SERVER_SALON_DETAIL,
    BEAUTY_MAP,
    /** Bookings and orders the customer sent to salons of the server. */
    MY_SALON_REQUESTS,
    /** Bookings and orders the professional's salon received. */
    RECEIVED_SALON_REQUESTS,
    /** The customer's loyalty cards. */
    MY_LOYALTY_CARDS,
    /** The professional's loyalty card: settings and customers' cards. */
    SALON_LOYALTY
}

class BeautizyViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val database = BeautizyDatabase.getInstance(application)
    private val dao = database.dao()
    private val commerce = CommerceOperations(database)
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

    // V5: each list below shows the data of the account in use ("" = nobody signed in),
    // and merchant lists only the shop it manages. Lazy: _currentFirebaseUid is declared further down.
    @OptIn(ExperimentalCoroutinesApi::class)
    val appointments: StateFlow<List<AppointmentEntity>> by lazy {
        _currentFirebaseUid.flatMapLatest { uid -> dao.getAppointmentsForOwner(uid.orEmpty()) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    /** Bookings made at the salon this professional manages. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val salonAppointments: StateFlow<List<AppointmentEntity>> by lazy {
        prefsRepo.preferencesFlow.map { it.ownedEstablishmentId }
            .flatMapLatest { estId -> dao.getAppointmentsForEstablishment(estId) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val favorites: StateFlow<List<FavoriteEntity>> by lazy {
        _currentFirebaseUid.flatMapLatest { uid -> dao.getFavoritesForOwner(uid.orEmpty()) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val cartItems: StateFlow<List<CartItemEntity>> by lazy {
        _currentFirebaseUid.flatMapLatest { uid -> dao.getCartItemsForOwner(uid.orEmpty()) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    /** (account, establishment) pair the professional's team, gallery and clients are filtered by. */
    private val proScope by lazy {
        combine(_currentFirebaseUid, prefsRepo.preferencesFlow) { uid, prefs ->
            uid.orEmpty() to prefs.ownedEstablishmentId
        }
    }

    /** (account, shop) pair the merchant lists are filtered by. */
    private val merchantScope by lazy {
        combine(_currentFirebaseUid, prefsRepo.preferencesFlow) { uid, prefs ->
            uid.orEmpty() to prefs.ownedMerchantShopId
        }
    }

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

    // Only the notifications of the account in use ("" = no signed-in account).
    // Lazy: _currentFirebaseUid is declared further down.
    @OptIn(ExperimentalCoroutinesApi::class)
    val notifications: StateFlow<List<NotificationEntity>> by lazy {
        _currentFirebaseUid.flatMapLatest { uid -> dao.getNotificationsForOwner(uid.orEmpty()) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    // --- V2 Flows: Orders, Merchant, Pro, National Admin ---
    /** Every order on the device: national admin console only. */
    val orders: StateFlow<List<OrderEntity>> = dao.getAllOrders().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    /** Marketplace orders placed by the account in use. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val customerOrders: StateFlow<List<OrderEntity>> by lazy {
        _currentFirebaseUid.flatMapLatest { uid -> dao.getCustomerOrders(uid.orEmpty()) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    /** Orders handled by the merchant's shop (its till sales and the Marketplace orders it received). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val shopOrders: StateFlow<List<OrderEntity>> by lazy {
        merchantScope.flatMapLatest { (uid, shop) -> dao.getShopOrders(uid, shop) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    /** Public Marketplace catalogue: the products of every shop (customers filter on isActive). */
    val merchantProducts: StateFlow<List<MerchantProductEntity>> = dao.getAllMerchantProducts().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    /** Stock of the merchant's own shop. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val shopProducts: StateFlow<List<MerchantProductEntity>> by lazy {
        merchantScope.flatMapLatest { (uid, shop) -> dao.getShopProducts(uid, shop) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val suppliers: StateFlow<List<SupplierEntity>> by lazy {
        merchantScope.flatMapLatest { (uid, shop) -> dao.getShopSuppliers(uid, shop) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val merchantTransactions: StateFlow<List<MerchantTransactionEntity>> by lazy {
        merchantScope.flatMapLatest { (uid, shop) -> dao.getShopTransactions(uid, shop) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    /** Salon card of the salon this professional manages (their own once validated). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val proProfile: StateFlow<ProProfileEntity?> by lazy {
        prefsRepo.preferencesFlow.map { it.ownedEstablishmentId }
            .distinctUntilChanged()
            .flatMapLatest { estId -> dao.getProProfileById(estId) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )
    }

    /** Name of the merchant's own shop once validated, null for the demonstration shop. */
    val ownShopName: StateFlow<String?> by lazy {
        combine(_currentFirebaseUid, proServerSnapshot) { uid, snapshot ->
            ProWorkspaceBinding.approvedRecordFor(uid, snapshot.record)
                ?.takeIf { it.draft.requestedRole == BusinessRole.MERCHANT }
                ?.draft?.businessName?.trim()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val proTeamMembers: StateFlow<List<ProTeamMemberEntity>> by lazy {
        proScope.flatMapLatest { (uid, est) -> dao.getProTeamForEstablishment(uid, est) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val proGallery: StateFlow<List<ProGalleryEntity>> by lazy {
        proScope.flatMapLatest { (uid, est) -> dao.getProGalleryForEstablishment(uid, est) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val proClients: StateFlow<List<ProClientEntity>> by lazy {
        proScope.flatMapLatest { (uid, est) -> dao.getProClientsForEstablishment(uid, est) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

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

    // Only the pending sync operations of the account in use. Lazy for the same reason as notifications.
    @OptIn(ExperimentalCoroutinesApi::class)
    val syncOutboxItems: StateFlow<List<SyncOutboxEntity>> by lazy {
        _currentFirebaseUid.flatMapLatest { uid -> dao.getSyncOutboxItemsForOwner(uid.orEmpty()) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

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

    /** False in a build without Firebase (the signed release of 27 Dec): no Google sign-in. */
    val googleSignInAvailable: Boolean get() = firebaseAuth != null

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

    private val firestoreFavRepo: FirestoreFavoritesRepository? =
        if (firestoreDb != null && firebaseAuth != null) {
            FirestoreFavoritesRepository(firestoreDb, firebaseAuth)
        } else null

    private val _currentFirebaseUid = MutableStateFlow(firebaseAuth?.currentUser?.uid)
    val currentFirebaseUid: StateFlow<String?> = _currentFirebaseUid.asStateFlow()

    /** Account that owns local notifications and sync operations ("" when nobody is signed in). */
    private fun currentOwnerUid(): String = _currentFirebaseUid.value.orEmpty()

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
        // While a test server is set (test builds), its account is the one in use.
        if (testServerActive) return@AuthStateListener
        val user = auth.currentUser
        _currentFirebaseUid.value = user?.uid
        _currentFirebaseEmail.value = user?.email
        if (user == null) {
            // The local "logged in" flag ends with the Firebase session.
            viewModelScope.launch { prefsRepo.setLoggedIn(false) }
        }
        if (user != null) {
            viewModelScope.launch { claimRowsWrittenBeforeAccounts(user.uid) }
            viewModelScope.launch {
                firestoreEstRepo?.seedSampleEstablishmentsIfNeeded()
                firestoreApptRepo?.seedInitialUserAppointmentsIfEmpty(user.uid)
            }
        }
    }

    private var activeRoleInMemory: String = "CUSTOMER"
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
            }
        }
        seedInitialDemoRecordsIfNeeded()
    }

    // --- Professional / merchant registration ---
    // A salon or a shop sends a request; only an administrator's decision, read back from the
    // server, grants the PROFESSIONAL or MERCHANT workspace. Nothing typed on the phone does.

    private val firestoreProApplicationsRepo: FirestoreProApplicationsRepository? =
        if (firestoreDb != null && firebaseAuth != null) {
            FirestoreProApplicationsRepository(firestoreDb, firebaseAuth)
        } else null

    /**
     * Test builds only: a PocketBase server on a computer of the same Wi-Fi
     * (server/pocketbase/test-pc). The published app never creates it.
     */
    private val testServer: PocketBaseTestServer? =
        if (BuildConfig.DEBUG) {
            PocketBaseTestServer(SharedPrefsTestServerStore(application), mapCache = FileMapListCache(application))
        } else null

    /** Address and account of the test server; null in the published app. */
    val testServerState: StateFlow<TestServerState>? = testServer?.state

    private val testServerActive: Boolean get() = testServer?.state?.value?.isActive == true

    /** The server that keeps the requests: the test server when one is set, otherwise Firestore. */
    private val proApplicationsRepo: ProApplicationsServer?
        get() = if (testServerActive) testServer else firestoreProApplicationsRepo

    private val proApplicationLocalStore = ProApplicationLocalStore(application)

    /** True when this build can reach a server at all (Firebase configured, or a test server set). */
    val proApplicationServerAvailable: Boolean get() = proApplicationsRepo != null

    /** True when the requests go to the test server, whose accounts are e-mail + password. */
    val proApplicationUsesTestServer: Boolean get() = testServerActive

    private data class ProServerSnapshot(
        val uid: String? = null,
        val record: ProApplicationRecord? = null,
        val error: String? = null,
        /** True once the server has answered for [uid] at least once. */
        val answered: Boolean = false
    )

    /**
     * True while the app is on the screen, set by the app's root screen (BeautizyAppRoot).
     * It starts true, so code that runs without a screen (the tests) reads the server as before.
     */
    private val _appOnScreen = MutableStateFlow(true)

    /** Called by the root screen when the app comes on the screen (true) or leaves it (false). */
    fun setAppOnScreen(onScreen: Boolean) {
        _appOnScreen.value = onScreen
    }

    /**
     * Whether the request may be read on the server now. Reading pauses 5 s after the app leaves
     * the screen (so a screen rotation changes nothing) and starts again as soon as it comes back:
     * no battery or mobile data is spent on it while the phone is in a pocket.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val serverReadsAllowed: kotlinx.coroutines.flow.Flow<Boolean> =
        _appOnScreen.transformLatest { onScreen ->
            if (!onScreen) delay(APP_OFF_SCREEN_GRACE_MS)
            emit(onScreen)
        }.distinctUntilChanged()

    /** The last answer about the request, kept so a pause in the reading forgets nothing. */
    private var lastProServerSnapshot = ProServerSnapshot()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val proServerSnapshot: StateFlow<ProServerSnapshot> =
        combine(_currentFirebaseUid, serverReadsAllowed) { uid, allowed -> uid to allowed }
            .distinctUntilChanged()
            .flatMapLatest { (uid, allowed) ->
            val repo = proApplicationsRepo
            if (uid.isNullOrBlank() || repo == null) {
                flowOf(ProServerSnapshot(uid = uid, answered = true))
            } else if (!allowed) {
                // App in the background: nothing is read, the last answer stays as it is.
                emptyFlow()
            } else {
                // On an error the last decision read from the server is kept, and reading starts
                // again a little later: a Wi-Fi hiccup must not close or reopen a workspace.
                // After a pause in the background, reading goes on from the last answer.
                val previous = lastProServerSnapshot.takeIf { it.uid == uid }
                var lastRecord: ProApplicationRecord? = previous?.record
                var answeredOnce = previous?.answered == true
                repo.observeOwnApplication(uid)
                    .map { record ->
                        lastRecord = record
                        answeredOnce = true
                        ProServerSnapshot(uid = uid, record = record, answered = true)
                    }
                    .retryWhen { error, attempt ->
                        if (error is CancellationException) return@retryWhen false
                        emit(
                            ProServerSnapshot(
                                uid = uid,
                                record = lastRecord,
                                error = error.localizedMessage ?: "server error",
                                answered = answeredOnce
                            )
                        )
                        // 15 s, then 30 s, 60 s… up to 2 min, with a random part: when the server
                        // comes back, thousands of phones do not all knock at the same second.
                        delay(RetryBackoff.delayMs(attempt))
                        true
                    }
            }
        }
            .onEach { lastProServerSnapshot = it }
            .stateIn(viewModelScope, SharingStarted.Eagerly, ProServerSnapshot())

    /** The server's answer on "is this account an administrator", kept with the account it is about. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val serverAdminAnswer: StateFlow<ServerAnswer<Boolean>?> =
        _currentFirebaseUid.flatMapLatest { uid ->
            val repo = proApplicationsRepo
            if (uid.isNullOrBlank() || repo == null) flowOf(null)
            else repo.observeIsAdmin(uid).map { ServerAnswer(uid, it) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val isServerAdmin: StateFlow<Boolean> =
        combine(_currentFirebaseUid, serverAdminAnswer) { uid, answer ->
            answer != null && answer.uid == uid && answer.value
        }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Where the applicant's own request stands: nothing, kept on the phone, or on the server. */
    val proApplicationState: StateFlow<ProApplicationUiState> =
        combine(proApplicationLocalStore.draftFlow, proServerSnapshot) { localDraft, server ->
            when {
                server.record != null && (localDraft == null || server.record.status != ProApplicationStatus.REJECTED) ->
                    ProApplicationUiState.OnServer(server.record)
                localDraft != null -> ProApplicationUiState.SavedOnPhone(localDraft)
                else -> ProApplicationUiState.None
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ProApplicationUiState.None)

    val proApplicationServerError: StateFlow<String?> =
        proServerSnapshot.map { it.error }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _proApplicationSending = MutableStateFlow(false)
    val proApplicationSending: StateFlow<Boolean> = _proApplicationSending.asStateFlow()

    /** Every request, for the administrator only (empty for everyone else). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val adminProApplications: StateFlow<List<ProApplicationRecord>> =
        isServerAdmin.flatMapLatest { admin ->
            val repo = proApplicationsRepo
            if (!admin || repo == null) {
                flowOf(emptyList())
            } else {
                repo.observeAllApplications().catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private fun pickLang(fr: String, ar: String, en: String): String = when (latestPersistedPrefs.languageCode) {
        "ar" -> ar
        "en" -> en
        else -> fr
    }

    init {
        // The test server's account is the account in use while a test server is set.
        val server = testServer
        if (server != null) {
            viewModelScope.launch {
                server.state.collect { state ->
                    if (state.isActive) {
                        _currentFirebaseUid.value = state.user?.id
                        _currentFirebaseEmail.value = state.user?.email
                    } else {
                        _currentFirebaseUid.value = firebaseAuth?.currentUser?.uid
                        _currentFirebaseEmail.value = firebaseAuth?.currentUser?.email
                    }
                }
            }
        }
        // Keep the phone's list of workspaces equal to what the server grants. When the server
        // cannot be reached from this build (no Firebase, no test server), the list is left as it is.
        if (firestoreProApplicationsRepo != null || testServer != null) {
            val serverState = testServer?.state ?: flowOf(TestServerState())
            viewModelScope.launch {
                combine(_currentFirebaseUid, proServerSnapshot, serverAdminAnswer, serverState) { uid, server, admin, _ ->
                    if (proApplicationsRepo == null) return@combine null
                    // Nothing changes until the server has answered for this very account.
                    val application = server.uid
                        ?.takeIf { server.answered }
                        ?.let { ServerAnswer(it, server.record) }
                    ProApplicationPolicy.grantedRolesCsvOrKeep(uid, application, admin)?.let { csv ->
                        Triple<String, String?, ProApplicationRecord?>(csv, uid, if (uid.isNullOrBlank()) null else server.record)
                    }
                }.collect { granted ->
                    if (granted != null) {
                        applyOwnedWorkspaces(granted.second, granted.third)
                        applyServerGrantedRoles(granted.first)
                    }
                }
            }
            viewModelScope.launch {
                _currentFirebaseUid.collect { uid ->
                    if (!uid.isNullOrBlank()) sendProApplicationSavedOnPhone(uid)
                }
            }
        }
    }

    /**
     * Shows the validated professional's own salon (or merchant's own shop) instead of the
     * demonstration one. Their salon card is created once from the validated request; later
     * changes they make to it are kept.
     */
    private suspend fun applyOwnedWorkspaces(uid: String?, record: ProApplicationRecord?) {
        val prefs = prefsRepo.preferencesFlow.first()
        val current = ProWorkspaceBinding.Owned(prefs.ownedEstablishmentId, prefs.ownedMerchantShopId)
        val owned = ProWorkspaceBinding.ownedFor(uid, record, current)
        val approved = ProWorkspaceBinding.approvedRecordFor(uid, record)
        if (uid != null && approved != null && approved.draft.requestedRole == BusinessRole.PROFESSIONAL &&
            dao.getProProfileByIdNow(owned.establishmentId) == null
        ) {
            val communeName = AlgeriaGeoData.getCommunesForWilaya(approved.draft.wilayaCode)
                .find { it.code == approved.draft.communeCode }?.nameFr.orEmpty()
            dao.upsertProProfile(ProWorkspaceBinding.newSalonProfile(uid, approved, communeName))
        }
        if (owned != current) prefsRepo.setOwnedWorkspaces(owned.establishmentId, owned.shopId)
    }

    private suspend fun applyServerGrantedRoles(csv: String) {
        val prefs = prefsRepo.preferencesFlow.first()
        if (prefs.authorizedRolesCsv != csv) prefsRepo.setAuthorizedRolesCsv(csv)
        val granted = RoleSecurityManager.parseAuthorizedRoles(csv)
        if (BusinessRole.fromCode(prefs.activeRole) !in granted) {
            prefsRepo.setActiveRole(BusinessRole.CUSTOMER.code)
            activeRoleInMemory = BusinessRole.CUSTOMER.code
        }
        val screenRole = requiredRoleForScreen(_currentScreen.value)
        if (screenRole != null && screenRole !in granted) {
            _backStack.value = listOf(BeautizyScreen.HOME)
            _currentScreen.value = BeautizyScreen.HOME
        }
    }

    /** Sends a request that was filled in before signing in with Google. */
    private suspend fun sendProApplicationSavedOnPhone(uid: String) {
        val repo = proApplicationsRepo ?: return
        val draft = proApplicationLocalStore.current() ?: return
        val onServer = try {
            repo.observeOwnApplication(uid).first()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
        if (onServer != null && onServer.status != ProApplicationStatus.REJECTED) {
            // The server already has a request that is pending or approved: the phone copy is stale.
            proApplicationLocalStore.clear()
            return
        }
        if (repo.submit(draft).isSuccess) {
            proApplicationLocalStore.clear()
            showFeedback(
                pickLang(
                    "Votre demande professionnelle a été envoyée. Elle attend la validation de l'administrateur.",
                    "تم إرسال طلبك المهني. ينتظر موافقة المشرف.",
                    "Your professional request was sent. It is waiting for the administrator."
                )
            )
        }
    }

    // ---------- Real photos, and the salon on the test server ----------

    private val photoStore = ProPhotoStore(application)
    private val catalogFlags = CatalogDeviceFlags(application)
    private val salonPositions = SalonPositionStore(application)

    /** Bumped each time the salon position kept on this phone changes. */
    private val _salonPositionVersion = MutableStateFlow(0)

    private fun salonPositionFlow(uid: String): kotlinx.coroutines.flow.Flow<SalonPosition?> =
        _salonPositionVersion.map { salonPositions.get(uid) }.distinctUntilChanged()

    /** The position of the signed-in professional's salon (or shop), as kept on this phone. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val ownSalonPosition: StateFlow<SalonPosition?> by lazy {
        _currentFirebaseUid.flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(null) else salonPositionFlow(uid)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    }

    /**
     * Puts the salon (or shop) at this position on the map. The point is checked again here: a
     * position outside Algeria is refused.
     */
    fun setSalonPosition(latitude: Double, longitude: Double): Boolean {
        val uid = currentOwnerUid()
        val position = SalonPosition.of(latitude, longitude)
        if (uid.isBlank() || position == null) {
            showFeedback(
                pickLang(
                    "Cette position n'est pas en Algérie. Vérifiez les chiffres.",
                    "هذا الموقع ليس في الجزائر. تحقق من الأرقام.",
                    "This position is not in Algeria. Check the numbers."
                )
            )
            return false
        }
        salonPositions.set(uid, position)
        _salonPositionVersion.value = _salonPositionVersion.value + 1
        showFeedback(
            pickLang(
                "Position du salon enregistrée. Il apparaîtra sur la carte.",
                "تم حفظ موقع الصالون. سيظهر على الخريطة.",
                "Salon position saved. It will show on the map."
            )
        )
        return true
    }

    /** Takes the salon off the map. */
    fun clearSalonPosition() {
        val uid = currentOwnerUid()
        if (uid.isBlank()) return
        salonPositions.set(uid, null)
        _salonPositionVersion.value = _salonPositionVersion.value + 1
        showFeedback(
            pickLang(
                "Position retirée : le salon n'est plus sur la carte.",
                "تمت إزالة الموقع: لم يعد الصالون على الخريطة.",
                "Position removed: the salon is no longer on the map."
            )
        )
    }

    /** Where sending the salon to the test server stands; null when nothing is sent. */
    sealed interface CatalogPublishStatus {
        data object Sending : CatalogPublishStatus
        data class Sent(val atMillis: Long) : CatalogPublishStatus
        data object Failed : CatalogPublishStatus
    }

    private val _catalogPublishStatus = MutableStateFlow<CatalogPublishStatus?>(null)
    val catalogPublishStatus: StateFlow<CatalogPublishStatus?> = _catalogPublishStatus.asStateFlow()

    private val _publishNudge = MutableStateFlow(0)

    /** Sends again now instead of waiting for the next try. */
    fun retryCatalogPublish() {
        _publishNudge.value = _publishNudge.value + 1
    }

    /** The validated account whose salon (or shop) is kept on the test server, as it stands now. */
    private data class CatalogTarget(
        val serverUrl: String,
        val uid: String,
        val kind: SalonKind,
        val record: ProApplicationRecord,
        val establishmentId: String,
        val shopId: String
    )

    /** Address the camera app writes the next photo to. */
    fun newCameraPhotoUri(): android.net.Uri? = try {
        photoStore.newCameraUri()
    } catch (e: Exception) {
        null
    }

    /** Adds a photo taken with the camera or chosen in the phone's gallery to the salon gallery. */
    fun addProGalleryPhotoFromUri(uri: android.net.Uri, captionFr: String, captionAr: String, tag: String) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_EDIT_OWN_ESTABLISHMENT,
                targetEstablishmentId = latestPrefs.ownedEstablishmentId
            ) ?: return@launch
            val key = withContext(Dispatchers.IO) { photoStore.importFrom(uri) }
            if (key == null) {
                showFeedback(
                    pickLang(
                        "Cette photo n'a pas pu être lue. Essayez-en une autre.",
                        "تعذرت قراءة هذه الصورة. جرّب صورة أخرى.",
                        "This photo could not be read. Try another one."
                    )
                )
                return@launch
            }
            dao.insertProGalleryPhoto(
                ProGalleryEntity(
                    captionFr = captionFr.trim().ifBlank { "Ambiance Salon" },
                    captionAr = captionAr.trim().ifBlank { captionFr.trim().ifBlank { "أجواء الصالون" } },
                    captionEn = captionFr.trim().ifBlank { "Salon Ambience" },
                    tag = tag.trim().ifBlank { "Portfolio" },
                    drawableKey = SalonCatalog.photoDrawableKey(key),
                    ownerUid = currentOwnerUid(),
                    establishmentId = latestPrefs.ownedEstablishmentId
                )
            )
            showFeedback(pickLang("Photo ajoutée à la galerie.", "تمت إضافة الصورة إلى المعرض.", "Photo added to the gallery."))
        }
    }

    private val catalogTarget by lazy {
        val serverState = testServer?.state ?: flowOf(TestServerState())
        combine(serverState, _currentFirebaseUid, proServerSnapshot, prefsRepo.preferencesFlow) { state, uid, snapshot, prefs ->
            val user = state.user
            val approved = ProWorkspaceBinding.approvedRecordFor(uid, snapshot.record)
            when {
                testServer == null || !state.isActive || user == null || uid != user.id || approved == null -> null
                approved.draft.requestedRole == BusinessRole.PROFESSIONAL &&
                    prefs.ownedEstablishmentId == ProWorkspaceBinding.establishmentIdFor(user.id) ->
                    CatalogTarget(state.serverUrl, user.id, SalonKind.PROFESSIONAL, approved, prefs.ownedEstablishmentId, prefs.ownedMerchantShopId)
                approved.draft.requestedRole == BusinessRole.MERCHANT &&
                    prefs.ownedMerchantShopId == ProWorkspaceBinding.shopIdFor(user.id) ->
                    CatalogTarget(state.serverUrl, user.id, SalonKind.MERCHANT, approved, prefs.ownedEstablishmentId, prefs.ownedMerchantShopId)
                else -> null
            }
        }.distinctUntilChanged()
    }

    /** What the professional shows, read from the phone's tables, each time it changes. */
    private fun localCatalogFlow(target: CatalogTarget): kotlinx.coroutines.flow.Flow<LocalCatalog?> = when (target.kind) {
        SalonKind.PROFESSIONAL -> combine(
            dao.getProProfileById(target.establishmentId),
            dao.getCustomProServices(),
            dao.getProGalleryForEstablishment(target.uid, target.establishmentId),
            salonPositionFlow(target.uid)
        ) { profile, services, gallery, position ->
            profile?.let {
                LocalCatalog(
                    salon = SalonCatalog.salonFromProfile(
                        it,
                        activity = target.record.draft.activityType?.code.orEmpty(),
                        position = position
                    ),
                    services = SalonCatalog.servicesFrom(services.filter { row -> row.establishmentId == target.establishmentId }),
                    photos = SalonCatalog.photosFrom(gallery)
                )
            }
        }
        SalonKind.MERCHANT -> {
            val communeName = AlgeriaGeoData.getCommunesForWilaya(target.record.draft.wilayaCode)
                .find { it.code == target.record.draft.communeCode }?.nameFr.orEmpty()
            combine(dao.getShopProducts(target.uid, target.shopId), salonPositionFlow(target.uid)) { rows, position ->
                LocalCatalog(
                    salon = SalonCatalog.shopFromRecord(target.record, communeName, position),
                    products = SalonCatalog.productsFrom(rows)
                )
            }
        }
    }

    /**
     * Copies what was saved on a phone the professional used before (a new phone, or the app
     * installed again) before the first sending from this phone. Nothing is added to a list
     * that already has items. Returns how many items were added, or null if the server could
     * not be read (then nothing is sent, so nothing kept on the server is lost).
     */
    private suspend fun restoreCatalog(server: PocketBaseTestServer, target: CatalogTarget): Int? {
        val remote = server.fetchCatalog(target.uid).getOrNull() ?: return null
        var added = 0
        // The salon's position, set on the phone used before.
        val remotePosition = remote.salon?.info?.position
        if (remotePosition != null && salonPositions.get(target.uid) == null) {
            salonPositions.set(target.uid, remotePosition)
            _salonPositionVersion.value = _salonPositionVersion.value + 1
            added++
        }
        when (target.kind) {
            SalonKind.PROFESSIONAL -> {
                val est = target.establishmentId
                val allServices = dao.getCustomProServices().first()
                val gallery = dao.getProGalleryForEstablishment(target.uid, est).first()
                val takePhotos = SalonCatalog.photosFrom(gallery).isEmpty() && remote.photos.isNotEmpty()
                // Pictures first: if one cannot be downloaded, nothing at all is added this time.
                val photosToAdd = mutableListOf<CatalogPhoto>()
                if (takePhotos) {
                    for (remotePhoto in remote.photos) {
                        val key = remotePhoto.photo.localKey
                        if (!SalonCatalog.isValidKey(key) || remotePhoto.fileName.isBlank()) continue
                        val download = server.downloadPicture(server.photoUrl(remotePhoto.id, remotePhoto.fileName, thumb = false))
                        val bytes = download.getOrNull()
                        if (bytes == null) {
                            // A picture the server no longer has (404…) is skipped: one broken photo
                            // must not stop the whole salon from being restored and sent, every 30 s,
                            // forever. A network or server error still tries everything again later.
                            val status = (download.exceptionOrNull() as? TestServerException)?.httpStatus
                            if (status != null && status in 400..499) continue
                            return null
                        }
                        if (!withContext(Dispatchers.IO) { photoStore.save(key, bytes) }) continue
                        photosToAdd += remotePhoto.photo
                    }
                }
                if (allServices.none { it.establishmentId == est }) {
                    val takenIds = allServices.map { it.id }.toMutableSet()
                    remote.services.forEach { item ->
                        if (!SalonCatalog.isValidKey(item.value.localKey)) return@forEach
                        val row = SalonCatalog.serviceRow(item.value, est)
                        val safeRow = if (row.id == 0 || row.id in takenIds) row.copy(id = 0) else row
                        if (safeRow.id != 0) takenIds += safeRow.id
                        dao.insertCustomProService(safeRow)
                        added++
                    }
                }
                photosToAdd.forEach { photo ->
                    dao.insertProGalleryPhoto(SalonCatalog.photoRow(photo, target.uid, est))
                    added++
                }
                val salon = remote.salon?.info
                val profile = dao.getProProfileByIdNow(est)
                if (salon != null && profile != null) {
                    val restoredProfile = profile.copy(
                        nameFr = salon.name.ifBlank { profile.nameFr },
                        phone = salon.phone.ifBlank { profile.phone },
                        address = salon.address.ifBlank { profile.address },
                        wilayaCode = salon.wilayaCode,
                        communeName = salon.communeName.ifBlank { profile.communeName },
                        openingHours = salon.openingHours.ifBlank { profile.openingHours },
                        workingDaysCsv = salon.workingDays.ifBlank { profile.workingDaysCsv },
                        isBookingOpen = salon.bookingOpen
                    )
                    if (restoredProfile != profile) {
                        dao.upsertProProfile(restoredProfile)
                        added++
                    }
                }
            }
            SalonKind.MERCHANT -> {
                if (dao.getShopProducts(target.uid, target.shopId).first().isEmpty()) {
                    remote.products.forEach { item ->
                        if (!SalonCatalog.isValidKey(item.value.localKey)) return@forEach
                        dao.upsertMerchantProduct(SalonCatalog.productRow(item.value, target.uid, target.shopId))
                        added++
                    }
                }
            }
        }
        return added
    }

    /** Takes back what the server kept (once per phone), then makes the server copy equal to the phone. */
    private suspend fun syncCatalog(target: CatalogTarget, local: LocalCatalog) {
        val server = testServer ?: return
        while (true) {
            _catalogPublishStatus.value = CatalogPublishStatus.Sending
            if (!catalogFlags.isReady(target.serverUrl, target.uid)) {
                // Not cancelled half-way: the restored rows go in together.
                val added = withContext(NonCancellable) { restoreCatalog(server, target) }
                if (added == null) {
                    _catalogPublishStatus.value = CatalogPublishStatus.Failed
                    delay(CATALOG_RETRY_MS)
                    continue
                }
                catalogFlags.markReady(target.serverUrl, target.uid)
                // The phone's lists changed: the next round sends them.
                if (added > 0) return
            }
            val result = server.publishCatalog(local) { photo -> photoStore.forUpload(photo.localKey) }
            if (result.isSuccess) {
                _catalogPublishStatus.value = CatalogPublishStatus.Sent(System.currentTimeMillis())
                return
            }
            _catalogPublishStatus.value = CatalogPublishStatus.Failed
            delay(CATALOG_RETRY_MS)
        }
    }

    init {
        if (testServer != null) viewModelScope.launch { keepCatalogOnServer() }
        // A crash is written to a private file of the phone (screen, version, error), never to a foreign service.
        ErrorReports.install(getApplication(), BuildConfig.VERSION_NAME) { _currentScreen.value.name }
        // Errors of earlier sessions go to the BEAUTIZY server (in Algeria), when one is set.
        testServer?.let { server ->
            viewModelScope.launch(Dispatchers.IO) {
                if (!server.state.value.isActive) return@launch
                ErrorReports.flush(getApplication()) { report -> server.sendErrorReport(report).isSuccess }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    private suspend fun keepCatalogOnServer() {
        val changes = catalogTarget.flatMapLatest { target ->
            if (target == null) {
                flowOf<Pair<CatalogTarget, LocalCatalog>?>(null)
            } else {
                localCatalogFlow(target).map { local -> local?.let { target to it } }
            }
        }.distinctUntilChanged()
        combine(changes, _publishNudge) { pair, _ -> pair }
            .debounce(CATALOG_DEBOUNCE_MS)
            .collectLatest { pair ->
                if (pair == null) {
                    _catalogPublishStatus.value = null
                } else {
                    syncCatalog(pair.first, pair.second)
                }
            }
    }

    // ---------- Salons of the test server, for customers ----------

    data class ServerSalonsUiState(
        val loading: Boolean = false,
        val salons: List<ServerSalon> = emptyList(),
        val failed: Boolean = false,
        val page: Int = 0,
        val hasMore: Boolean = false,
        val loadingMore: Boolean = false
    )

    data class ServerSalonDetailUiState(
        val salon: ServerSalon,
        val loading: Boolean = true,
        val catalog: ServerCatalog? = null,
        val failed: Boolean = false
    )

    private val _serverSalons = MutableStateFlow(ServerSalonsUiState())
    val serverSalons: StateFlow<ServerSalonsUiState> = _serverSalons.asStateFlow()

    private val _serverSalonDetail = MutableStateFlow<ServerSalonDetailUiState?>(null)
    val serverSalonDetail: StateFlow<ServerSalonDetailUiState?> = _serverSalonDetail.asStateFlow()

    /** True when the salons of a test server can be shown (test build with a server set). */
    val serverSalonsAvailable: Boolean get() = testServerActive

    fun openServerSalons() {
        navigateTo(BeautizyScreen.TEST_SERVER_SALONS)
        refreshServerSalons()
    }

    fun refreshServerSalons() {
        val server = testServer ?: return
        if (server.state.value.user == null) {
            _serverSalons.value = ServerSalonsUiState()
            return
        }
        viewModelScope.launch {
            _serverSalons.value = _serverSalons.value.copy(loading = true, failed = false)
            val result = server.listSalonsPage(1)
            val page = result.getOrNull()
            _serverSalons.value = if (page != null) {
                ServerSalonsUiState(salons = page.salons, page = 1, hasMore = page.hasMore)
            } else {
                _serverSalons.value.copy(loading = false, failed = true)
            }
        }
    }

    /** The next 20 salons, added under those already shown. */
    fun loadMoreServerSalons() {
        val server = testServer ?: return
        val current = _serverSalons.value
        if (!current.hasMore || current.loadingMore || current.loading) return
        viewModelScope.launch {
            _serverSalons.value = current.copy(loadingMore = true)
            val page = server.listSalonsPage(current.page + 1).getOrNull()
            val now = _serverSalons.value
            _serverSalons.value = if (page != null) {
                val known = now.salons.map { it.id }.toSet()
                now.copy(
                    salons = now.salons + page.salons.filter { it.id !in known },
                    page = page.page,
                    hasMore = page.hasMore,
                    loadingMore = false
                )
            } else {
                now.copy(loadingMore = false)
            }
        }
    }

    fun openServerSalon(salon: ServerSalon) {
        val server = testServer ?: return
        _serverSalonDetail.value = ServerSalonDetailUiState(salon = salon)
        navigateTo(BeautizyScreen.TEST_SERVER_SALON_DETAIL)
        viewModelScope.launch {
            val result = server.fetchCatalog(salon.ownerId)
            if (_serverSalonDetail.value?.salon?.id != salon.id) return@launch
            _serverSalonDetail.value = ServerSalonDetailUiState(
                salon = result.getOrNull()?.salon ?: salon,
                loading = false,
                catalog = result.getOrNull(),
                failed = result.isFailure
            )
        }
    }

    fun serverPhotoUrl(photo: RemotePhoto, thumb: Boolean): String? =
        testServer?.photoUrl(photo.id, photo.fileName, thumb, photo.previewName)

    private val serverPictures = object : android.util.LruCache<String, android.graphics.Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: android.graphics.Bitmap): Int = value.byteCount
    }

    /** A picture of the test server, decoded for the screen (kept in memory while the app runs). */
    suspend fun loadServerPicture(url: String): android.graphics.Bitmap? {
        synchronized(serverPictures) { serverPictures.get(url) }?.let { return it }
        val server = testServer ?: return null
        val bytes = server.downloadPicture(url).getOrNull() ?: return null
        val bitmap = withContext(Dispatchers.Default) {
            try {
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: OutOfMemoryError) {
                null
            }
        } ?: return null
        synchronized(serverPictures) { serverPictures.put(url, bitmap) }
        return bitmap
    }

    // ---------- Map of beauty establishments ----------

    /** Where the places on the map come from. */
    enum class MapSource { DEMO, SERVER }

    data class BeautyMapUiState(
        val loading: Boolean = false,
        val places: List<MapPlace> = DemoMapPlaces.all(),
        val source: MapSource = MapSource.DEMO,
        /** The server sent addresses and phones (signed in to the test server). */
        val serverContacts: Boolean = false,
        /** The test server could not be reached: the demo salons are shown instead. */
        val serverFailed: Boolean = false,
        /** The test server answered but has no establishment yet. */
        val serverEmpty: Boolean = false,
        /** The list was too long and was cut. */
        val truncated: Boolean = false,
        val filter: MapFilter = MapFilter(),
        val satellite: Boolean = false,
        val showList: Boolean = false,
        val selectedId: String? = null,
        /** Last known position of the phone (kept only in memory, never sent). */
        val userLatitude: Double? = null,
        val userLongitude: Double? = null,
        val nearMe: Boolean = false,
        val locating: Boolean = false,
        /** Style of the street map installed on the test server, or null to use OpenFreeMap. */
        val planStyleJson: String? = null,
        /** The test server is on but its street map of Algeria is not installed yet. */
        val planMissingOnServer: Boolean = false
    )

    private val _beautyMap = MutableStateFlow(BeautyMapUiState())
    val beautyMap: StateFlow<BeautyMapUiState> = _beautyMap.asStateFlow()

    fun openBeautyMap() {
        navigateTo(BeautizyScreen.BEAUTY_MAP)
        refreshBeautyMap()
    }

    fun refreshBeautyMap() {
        val server = testServer
        if (server == null || !testServerActive) {
            _beautyMap.value = _beautyMap.value.copy(
                loading = false, places = DemoMapPlaces.all(), source = MapSource.DEMO,
                serverContacts = false, serverFailed = false, serverEmpty = false, truncated = false,
                planStyleJson = null, planMissingOnServer = false
            )
            return
        }
        viewModelScope.launch {
            _beautyMap.value = _beautyMap.value.copy(loading = true)
            val plan = server.mapPlan().getOrNull()
            _beautyMap.value = _beautyMap.value.copy(
                planStyleJson = plan?.styleJson,
                planMissingOnServer = plan != null && plan.styleJson == null
            )
            val result = server.listEstablishments()
            val list = result.getOrNull()
            // Validated professionals who set the position of their salon (an older server has none).
            val salonPlaces = server.listSalonPlaces().getOrNull().orEmpty()
            val places = list?.places.orEmpty() + salonPlaces
            _beautyMap.value = if (places.isNotEmpty()) {
                _beautyMap.value.copy(
                    loading = false, places = places, source = MapSource.SERVER,
                    serverContacts = list?.withContacts ?: (server.state.value.user != null),
                    serverFailed = false, serverEmpty = false,
                    truncated = list?.complete == false
                )
            } else {
                _beautyMap.value.copy(
                    loading = false, places = DemoMapPlaces.all(), source = MapSource.DEMO,
                    serverContacts = false, serverFailed = result.isFailure, serverEmpty = list != null,
                    truncated = false
                )
            }.let { st -> if (st.places.none { it.id == st.selectedId }) st.copy(selectedId = null) else st }
        }
    }

    fun setMapFilter(filter: MapFilter) {
        _beautyMap.value = _beautyMap.value.copy(filter = filter, selectedId = null)
    }

    fun setMapSatellite(satellite: Boolean) {
        _beautyMap.value = _beautyMap.value.copy(satellite = satellite)
    }

    fun setMapShowList(show: Boolean) {
        _beautyMap.value = _beautyMap.value.copy(showList = show)
    }

    fun selectMapPlace(id: String?) {
        _beautyMap.value = _beautyMap.value.copy(selectedId = id)
        loadMapSalonOffer(_beautyMap.value.places.firstOrNull { it.id == id })
    }

    fun setMapLocating(locating: Boolean) {
        _beautyMap.value = _beautyMap.value.copy(locating = locating)
    }

    /** "Près de chez moi": the phone's position, used here only to sort by distance. */
    fun setMapUserPosition(latitude: Double, longitude: Double) {
        _beautyMap.value = _beautyMap.value.copy(
            userLatitude = latitude, userLongitude = longitude, nearMe = true, locating = false, showList = true
        )
    }

    fun clearMapNearMe() {
        _beautyMap.value = _beautyMap.value.copy(nearMe = false)
    }

    // ---------- Services, products, bookings and orders of the server's salons ----------

    private val _mapSalonOffer = MutableStateFlow<SalonOfferUiState?>(null)
    /** Services and products of the salon selected on the map, for signed-in customers. */
    val mapSalonOffer: StateFlow<SalonOfferUiState?> = _mapSalonOffer.asStateFlow()

    private val _requestSending = MutableStateFlow(false)
    val requestSending: StateFlow<Boolean> = _requestSending.asStateFlow()

    /**
     * Why the last booking or order could not be sent, shown inside the form that is still open
     * (a snackbar would sit behind the form and stay unseen). Cleared on the next try or on close.
     */
    private val _requestError = MutableStateFlow<String?>(null)
    val requestError: StateFlow<String?> = _requestError.asStateFlow()

    fun clearRequestError() {
        _requestError.value = null
    }

    private val _myRequests = MutableStateFlow(SalonRequestsUiState())
    val myRequests: StateFlow<SalonRequestsUiState> = _myRequests.asStateFlow()

    private val _receivedRequests = MutableStateFlow(SalonRequestsUiState())
    val receivedRequests: StateFlow<SalonRequestsUiState> = _receivedRequests.asStateFlow()

    private val _myLoyaltyCards = MutableStateFlow(LoyaltyCardsUiState())
    val myLoyaltyCards: StateFlow<LoyaltyCardsUiState> = _myLoyaltyCards.asStateFlow()

    private val _salonLoyalty = MutableStateFlow(SalonLoyaltyUiState())
    val salonLoyalty: StateFlow<SalonLoyaltyUiState> = _salonLoyalty.asStateFlow()

    /** Server id of the professional's own salon, read with its loyalty settings. */
    private var ownSalonServerId: String? = null

    private val serverSignedIn: Boolean get() = testServer?.state?.value?.user != null

    /** Name, phone and wilaya of the account, to fill in a booking or an order. */
    fun customerContact(): CustomerContact {
        val prefs = latestPersistedPrefs
        val guestName = prefs.userFullName.startsWith("Invité")
        return CustomerContact(
            name = if (guestName) "" else prefs.userFullName,
            phone = prefs.userPhone.trim().takeIf { SalonRequests.digits(it) >= 9 }.orEmpty(),
            wilayaCode = prefs.selectedWilayaCode
        )
    }

    /** Asks a visitor without an account to create one (or sign in) before booking or buying. */
    private fun requireAccount(): Boolean {
        if (CustomerAccessPolicy.canBookAndOrder(latestPersistedPrefs)) return true
        showFeedback(
            pickLang(
                "Créez votre compte gratuit pour réserver et acheter.",
                "أنشئي حسابك المجاني للحجز والشراء.",
                "Create your free account to book and buy."
            )
        )
        navigateTo(BeautizyScreen.AUTH_ACCOUNT)
        return false
    }

    private fun loadMapSalonOffer(place: MapPlace?) {
        val salon = place?.serverSalon
        val server = testServer
        if (salon == null || server == null || !serverSignedIn ||
            !CustomerAccessPolicy.canSeeEstablishmentDetails(latestPersistedPrefs)
        ) {
            _mapSalonOffer.value = null
            return
        }
        if (_mapSalonOffer.value?.salonId == salon.id && _mapSalonOffer.value?.failed == false) return
        _mapSalonOffer.value = SalonOfferUiState(salonId = salon.id)
        viewModelScope.launch {
            val result = server.fetchCatalog(salon.ownerId)
            if (_mapSalonOffer.value?.salonId != salon.id) return@launch
            _mapSalonOffer.value = SalonOfferUiState(
                salonId = salon.id,
                loading = false,
                failed = result.isFailure,
                catalog = result.getOrNull()
            )
        }
    }

    fun retryMapSalonOffer() {
        val place = _beautyMap.value.places.firstOrNull { it.id == _beautyMap.value.selectedId }
        _mapSalonOffer.value = null
        loadMapSalonOffer(place)
    }

    private fun requestErrorMessage(error: Throwable?): String =
        (error as? TestServerException)?.serverMessage?.takeIf { error.httpStatus == 400 }
            ?: if (error is TestServerException && error.httpStatus == 401) pickLang(
                "Votre session a expiré. Reconnectez-vous, puis réessayez.",
                "انتهت جلستك. سجّلي الدخول من جديد ثم أعيدي المحاولة.",
                "Your session expired. Sign in again, then try again."
            ) else pickLang(
                "Le serveur ne répond pas. Rien n'a été envoyé : réessayez dans un instant.",
                "الخادم لا يستجيب. لم يُرسل شيء: أعيدي المحاولة بعد قليل.",
                "The server is not answering. Nothing was sent: try again in a moment."
            )

    /** Free times of a salon for one service and one day; read by the booking form. */
    suspend fun loadFreeSlots(salonId: String, day: String, serviceKey: String): Result<FreeSlots> =
        testServer?.freeSlots(salonId, day, serviceKey) ?: Result.failure(IllegalStateException("no test server"))

    private val _bookingSettings = MutableStateFlow(BookingSettingsUiState())
    val bookingSettings: StateFlow<BookingSettingsUiState> = _bookingSettings.asStateFlow()

    /** Reads the professional's online booking settings (automatic confirmation, places). */
    fun refreshBookingSettings() {
        val server = testServer
        if (server == null || !serverSignedIn) {
            _bookingSettings.value = BookingSettingsUiState()
            return
        }
        viewModelScope.launch {
            _bookingSettings.value = _bookingSettings.value.copy(loading = true, failed = false)
            server.loadOwnBookingSettings()
                .onSuccess { _bookingSettings.value = it }
                .onFailure { _bookingSettings.value = _bookingSettings.value.copy(loading = false, failed = true) }
        }
    }

    /** Saves the professional's online booking settings; the server checks them. */
    fun saveBookingSettings(settings: BookingSettings) {
        val server = testServer ?: return
        val salonId = _bookingSettings.value.salonId
        if (salonId == null) {
            showFeedback(
                pickLang(
                    "Publiez d'abord votre salon sur le serveur, puis réessayez.",
                    "انشري صالونك أولًا على الخادم ثم أعيدي المحاولة.",
                    "Publish your salon to the server first, then try again."
                )
            )
            return
        }
        if (_bookingSettings.value.saving) return
        viewModelScope.launch {
            _bookingSettings.value = _bookingSettings.value.copy(saving = true)
            server.saveBookingSettings(salonId, settings)
                .onSuccess { saved ->
                    _bookingSettings.value = _bookingSettings.value.copy(saving = false, settings = saved)
                    showFeedback(
                        if (saved.autoConfirm) pickLang(
                            "Réglage enregistré : les réservations sur un créneau libre sont confirmées tout de suite.",
                            "تم الحفظ: الحجوزات في وقت متاح تُؤكَّد فورًا.",
                            "Saved: bookings on a free time are confirmed right away."
                        ) else pickLang(
                            "Réglage enregistré : vous confirmez vous-même chaque réservation.",
                            "تم الحفظ: تؤكدين بنفسك كل حجز.",
                            "Saved: you confirm each booking yourself."
                        )
                    )
                }
                .onFailure {
                    _bookingSettings.value = _bookingSettings.value.copy(saving = false)
                    showFeedback(requestErrorMessage(it))
                }
        }
    }

    /** Sends a booking to the salon; [onSent] closes the form once the salon has it. */
    fun sendServerBooking(request: BookingRequest, onSent: () -> Unit) {
        val server = testServer ?: run { _requestError.value = requestErrorMessage(null); return }
        if (!requireAccount() || _requestSending.value) return
        viewModelScope.launch {
            _requestSending.value = true
            _requestError.value = null
            val result = server.sendBooking(request)
            _requestSending.value = false
            result.onSuccess { booking ->
                onSent()
                showFeedback(
                    if (booking.status == RequestStatus.CONFIRMED) pickLang(
                        "Rendez-vous confirmé chez ${booking.salonName} le ${BookingDates.isoDisplay(booking.day, "fr")} à ${booking.time}. Un rappel arrivera la veille et 2 h avant.",
                        "تم تأكيد موعدك في ${booking.salonName} يوم ${BookingDates.isoDisplay(booking.day, "ar")} على الساعة ${booking.time}. سيصلك تذكير قبله بيوم وقبله بساعتين.",
                        "Appointment confirmed at ${booking.salonName} on ${BookingDates.isoDisplay(booking.day, "en")} at ${booking.time}. A reminder will come the evening before and 2 hours before."
                    ) else pickLang(
                        "Demande envoyée à ${booking.salonName} pour le ${BookingDates.isoDisplay(booking.day, "fr")} à ${booking.time}. Le salon va la confirmer.",
                        "أُرسل طلبك إلى ${booking.salonName} ليوم ${BookingDates.isoDisplay(booking.day, "ar")} على الساعة ${booking.time}. سيؤكده الصالون.",
                        "Request sent to ${booking.salonName} for ${BookingDates.isoDisplay(booking.day, "en")} at ${booking.time}. The salon will confirm it."
                    )
                )
                refreshMyRequests()
            }.onFailure { _requestError.value = requestErrorMessage(it) }
        }
    }

    /** Sends an order (cash on pick-up or delivery); [onSent] closes the form once the shop has it. */
    fun sendServerOrder(request: OrderRequest, onSent: () -> Unit) {
        val server = testServer ?: run { _requestError.value = requestErrorMessage(null); return }
        if (!requireAccount() || _requestSending.value) return
        viewModelScope.launch {
            _requestSending.value = true
            _requestError.value = null
            val result = server.sendOrder(request)
            _requestSending.value = false
            result.onSuccess { order ->
                onSent()
                showFeedback(
                    pickLang(
                        "Commande envoyée à ${order.salonName} : ${order.totalDzd} DA, à payer en espèces. La boutique va la confirmer.",
                        "أُرسل طلبك إلى ${order.salonName}: ${order.totalDzd} دج، يُدفع نقدًا. سيؤكده المحل.",
                        "Order sent to ${order.salonName}: ${order.totalDzd} DA, paid in cash. The shop will confirm it."
                    )
                )
                refreshMyRequests()
            }.onFailure { _requestError.value = requestErrorMessage(it) }
        }
    }

    fun openMyRequests() {
        navigateTo(BeautizyScreen.MY_SALON_REQUESTS)
        refreshMyRequests()
    }

    fun openReceivedRequests() {
        navigateTo(BeautizyScreen.RECEIVED_SALON_REQUESTS)
        refreshReceivedRequests()
    }

    private fun refreshRequests(asOwner: Boolean, target: MutableStateFlow<SalonRequestsUiState>) {
        val server = testServer
        if (server == null || !serverSignedIn) {
            target.value = SalonRequestsUiState(signedIn = false)
            return
        }
        viewModelScope.launch {
            target.value = target.value.copy(loading = true, failed = false, signedIn = true)
            val result = server.listRequests(asOwner)
            target.value = result.getOrNull()?.let { SalonRequestsUiState(list = it) }
                ?: target.value.copy(loading = false, failed = true, signedIn = serverSignedIn)
            // Reminders of the customer's confirmed appointments, set on the phone (evening before, 2 h before).
            val customerId = server.state.value.user?.id
            val list = result.getOrNull()
            if (!asOwner && list != null && customerId != null) {
                BookingReminders.sync(getApplication(), list.bookings, customerId, latestPersistedPrefs.languageCode)
            }
        }
    }

    fun refreshMyRequests() = refreshRequests(asOwner = false, target = _myRequests)

    /** The requests the salon received, with its online booking settings shown above them. */
    fun refreshReceivedRequests() {
        refreshRequests(asOwner = true, target = _receivedRequests)
        refreshBookingSettings()
    }

    /** Changes a booking's status; the server checks that this account may make the change. */
    fun setBookingStatus(booking: ServerBooking, status: RequestStatus, asOwner: Boolean) {
        val server = testServer ?: return
        viewModelScope.launch {
            server.setBookingStatus(booking.id, status)
                .onSuccess {
                    if (status == RequestStatus.DONE) {
                        showFeedback(
                            pickLang(
                                "Venue de ${booking.customerName} enregistrée. Si votre carte de fidélité est activée, elle a reçu un tampon.",
                                "تم تسجيل زيارة ${booking.customerName}. إذا كانت بطاقة الوفاء مفعّلة، فقد حصلت على ختم.",
                                "${booking.customerName}'s visit is recorded. If your loyalty card is on, she got a stamp."
                            )
                        )
                    }
                    if (asOwner) refreshReceivedRequests() else refreshMyRequests()
                }
                .onFailure { showFeedback(requestErrorMessage(it)) }
        }
    }

    // ---------- Loyalty card ----------

    fun openMyLoyaltyCards() {
        navigateTo(BeautizyScreen.MY_LOYALTY_CARDS)
        refreshMyLoyaltyCards()
    }

    fun refreshMyLoyaltyCards() {
        val server = testServer
        if (server == null || !serverSignedIn) {
            _myLoyaltyCards.value = LoyaltyCardsUiState(signedIn = false)
            return
        }
        viewModelScope.launch {
            _myLoyaltyCards.value = _myLoyaltyCards.value.copy(loading = true, failed = false, signedIn = true)
            val result = server.listMyLoyaltyCards()
            _myLoyaltyCards.value = result.getOrNull()?.let { LoyaltyCardsUiState(cards = it) }
                ?: _myLoyaltyCards.value.copy(loading = false, failed = true)
        }
    }

    fun openSalonLoyalty() {
        navigateTo(BeautizyScreen.SALON_LOYALTY)
        refreshSalonLoyalty()
    }

    fun refreshSalonLoyalty() {
        val server = testServer
        if (server == null || !serverSignedIn) {
            _salonLoyalty.value = SalonLoyaltyUiState(signedIn = false)
            return
        }
        viewModelScope.launch {
            _salonLoyalty.value = _salonLoyalty.value.copy(loading = true, failed = false, signedIn = true)
            server.loadOwnLoyalty()
                .onSuccess { own ->
                    ownSalonServerId = own.salonId
                    _salonLoyalty.value = SalonLoyaltyUiState(hasSalon = own.salonId != null, kind = own.kind, settings = own.settings, cards = own.cards)
                }
                .onFailure { _salonLoyalty.value = _salonLoyalty.value.copy(loading = false, failed = true) }
        }
    }

    /** Saves the loyalty card settings of the professional's salon. */
    fun saveLoyaltySettings(settings: LoyaltySettings) {
        val server = testServer ?: return
        val salonId = ownSalonServerId
        if (salonId == null) {
            showFeedback(
                pickLang(
                    "Publiez d'abord votre salon sur le serveur, puis réessayez.",
                    "انشري صالونك أولًا على الخادم ثم أعيدي المحاولة.",
                    "Publish your salon to the server first, then try again."
                )
            )
            return
        }
        if (_salonLoyalty.value.saving) return
        viewModelScope.launch {
            _salonLoyalty.value = _salonLoyalty.value.copy(saving = true)
            server.saveLoyalty(salonId, settings)
                .onSuccess { saved ->
                    _salonLoyalty.value = _salonLoyalty.value.copy(saving = false, settings = saved)
                    showFeedback(
                        if (saved.on) pickLang(
                            "Carte de fidélité activée : vos clientes la voient sur la fiche de votre salon.",
                            "تم تفعيل بطاقة الوفاء: تراها زبوناتك في صفحة صالونك.",
                            "Loyalty card on: your customers see it on your salon's page."
                        ) else pickLang(
                            "Carte de fidélité désactivée. Les cartes déjà commencées sont gardées.",
                            "تم إيقاف بطاقة الوفاء. البطاقات الحالية محفوظة.",
                            "Loyalty card off. Cards already started are kept."
                        )
                    )
                }
                .onFailure {
                    _salonLoyalty.value = _salonLoyalty.value.copy(saving = false)
                    showFeedback(requestErrorMessage(it))
                }
        }
    }

    /** Marks one reward of a customer's card as given (the server checks it). */
    fun redeemLoyaltyReward(card: LoyaltyCard) {
        val server = testServer ?: return
        viewModelScope.launch {
            server.redeemReward(card)
                .onSuccess {
                    showFeedback(
                        pickLang(
                            "Récompense de ${card.customerName} notée comme donnée.",
                            "تم تسجيل مكافأة ${card.customerName} كممنوحة.",
                            "${card.customerName}'s reward is marked as given."
                        )
                    )
                }
                .onFailure { showFeedback(requestErrorMessage(it)) }
            refreshSalonLoyalty()
        }
    }

    fun setOrderStatus(order: ServerOrder, status: RequestStatus, asOwner: Boolean) {
        val server = testServer ?: return
        viewModelScope.launch {
            server.setOrderStatus(order.id, status)
                .onSuccess { if (asOwner) refreshReceivedRequests() else refreshMyRequests() }
                .onFailure { showFeedback(requestErrorMessage(it)) }
        }
    }

    /** Opens the full page of a demo salon from its pin. */
    fun openMapPlaceDetail(place: MapPlace) {
        place.serverSalon?.let { salon ->
            // A salon's page needs an account: without one, the list explains how to sign in.
            if (testServer?.state?.value?.user == null) openServerSalons() else openServerSalon(salon)
            return
        }
        val id = place.catalogEstablishmentId ?: return
        openEstablishmentDetail(id)
    }

    private companion object {
        const val CATALOG_DEBOUNCE_MS = 1_500L
        /** Time the app may spend off the screen before the request stops being read on the server. */
        const val APP_OFF_SCREEN_GRACE_MS = 5_000L
        const val CATALOG_RETRY_MS = 30_000L
    }

    fun openProApplication() {
        navigateTo(BeautizyScreen.PRO_APPLICATION)
    }

    fun submitProApplication(draft: ProApplicationDraft) {
        val clean = ProApplicationPolicy.normalized(draft)
        val errors = ProApplicationPolicy.validate(clean)
        if (errors.isNotEmpty()) {
            showFeedback(ProApplicationPolicy.errorMessage(errors.first(), ::pickLang))
            return
        }
        if (!ProApplicationPolicy.canSubmit(proApplicationState.value)) {
            showFeedback(
                pickLang(
                    "Une demande est déjà en cours ou validée.",
                    "يوجد طلب قيد المراجعة أو مقبول.",
                    "A request is already pending or approved."
                )
            )
            return
        }
        viewModelScope.launch {
            proApplicationLocalStore.save(clean)
            val repo = proApplicationsRepo
            if (repo == null || _currentFirebaseUid.value.isNullOrBlank()) {
                showFeedback(
                    if (testServerActive || !googleSignInAvailable) {
                        pickLang(
                            "Demande enregistrée sur ce téléphone. Connectez-vous à votre compte BEAUTIZY pour l'envoyer.",
                            "تم حفظ الطلب على هذا الهاتف. سجلي الدخول إلى حسابك في BEAUTIZY لإرساله.",
                            "Request saved on this phone. Sign in to your BEAUTIZY account to send it."
                        )
                    } else {
                        pickLang(
                            "Demande enregistrée sur ce téléphone. Connectez-vous avec Google pour l'envoyer.",
                            "تم حفظ الطلب على هذا الهاتف. سجلي الدخول بحساب Google لإرساله.",
                            "Request saved on this phone. Sign in with Google to send it."
                        )
                    }
                )
                return@launch
            }
            _proApplicationSending.value = true
            val result = repo.submit(clean)
            _proApplicationSending.value = false
            if (result.isSuccess) {
                proApplicationLocalStore.clear()
                showFeedback(
                    pickLang(
                        "Demande envoyée. Elle attend la validation de l'administrateur.",
                        "تم إرسال الطلب. ينتظر موافقة المشرف.",
                        "Request sent. It is waiting for the administrator."
                    )
                )
            } else {
                showFeedback(
                    pickLang(
                        "Envoi impossible pour le moment. La demande reste enregistrée sur ce téléphone.",
                        "تعذر الإرسال حالياً. يبقى الطلب محفوظاً على هذا الهاتف.",
                        "Could not send for now. The request stays saved on this phone."
                    )
                )
            }
        }
    }

    fun discardProApplicationSavedOnPhone() {
        viewModelScope.launch { proApplicationLocalStore.clear() }
    }

    /** Administrator decision; the server refuses it for anyone not listed in `admins`. */
    fun decideProApplication(applicantUid: String, approve: Boolean, reason: String) {
        if (!ProApplicationPolicy.isValidDecisionReason(reason)) {
            showFeedback(
                pickLang(
                    "Indiquez un motif (au moins 4 caractères).",
                    "أدخلي سبباً (4 أحرف على الأقل).",
                    "Enter a reason (at least 4 characters)."
                )
            )
            return
        }
        val repo = proApplicationsRepo
        if (repo == null || !isServerAdmin.value) {
            showFeedback(
                pickLang(
                    "Seul un administrateur reconnu par le serveur peut décider.",
                    "فقط المشرف المعتمد من الخادم يمكنه اتخاذ القرار.",
                    "Only an administrator known to the server can decide."
                )
            )
            return
        }
        viewModelScope.launch {
            val result = repo.decide(applicantUid, approve, reason)
            showFeedback(
                when {
                    result.isFailure -> pickLang(
                        "Le serveur a refusé la décision.",
                        "رفض الخادم القرار.",
                        "The server refused the decision."
                    )
                    approve -> pickLang("Demande validée.", "تم قبول الطلب.", "Request approved.")
                    else -> pickLang("Demande refusée.", "تم رفض الطلب.", "Request rejected.")
                }
            )
        }
    }

    /**
     * Before V5 nothing on the phone was tied to an account. The first account signed in after
     * the update keeps those bookings, favorites, cart, orders and shop data, once; later accounts
     * start empty and never see them.
     */
    internal suspend fun claimRowsWrittenBeforeAccounts(uid: String) {
        if (uid.isBlank() || !prefsRepo.claimLegacyRowsOnce()) return
        database.withTransaction {
            dao.claimUnownedAppointments(uid)
            dao.claimUnownedFavorites(uid)
            dao.claimUnownedCartItems(uid)
            dao.claimUnownedOrders(uid)
            dao.claimUnownedProducts(uid)
            dao.claimUnownedSuppliers(uid)
            dao.claimUnownedTransactions(uid)
        }
    }

    override fun onCleared() {
        firebaseAuth?.removeAuthStateListener(authStateListener)
        super.onCleared()
    }

    private fun seedInitialDemoRecordsIfNeeded() {
        if (!DemoDataPolicy.seedingAllowed) return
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
                        type = "BOOKING",
                        ownerUid = currentOwnerUid()
                    )
                )
                dao.insertNotification(
                    NotificationEntity(
                        titleFr = "BEAUTIZY DZ — Oran & 58 Wilayas",
                        titleAr = "BEAUTIZY DZ — وهران و58 ولاية",
                        messageFr = "Bienvenue ! Trouvez un salon près de chez vous et réservez en quelques secondes.",
                        messageAr = "مرحباً! ابحثي عن صالون قريب منك واحجزي في ثوانٍ.",
                        timeLabelFr = "Aujourd'hui",
                        timeLabelAr = "اليوم",
                        isRead = false,
                        type = "PROMO",
                        ownerUid = currentOwnerUid()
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

            if (dao.getProProfileByIdNow(ProWorkspaceBinding.DEMO_ESTABLISHMENT_ID) == null) {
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

    /**
     * Shows the 3-step presentation on the very first launch only. Reads the saved
     * preferences first, so a returning user never sees it flash at start-up.
     */
    fun openOnboardingIfFirstLaunch() {
        viewModelScope.launch {
            val saved = prefsRepo.preferencesFlow.first()
            if (!saved.hasCompletedOnboarding) navigateTo(BeautizyScreen.ONBOARDING)
        }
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
        // The salon's own first service, or none: never another salon's.
        val firstService = SalonOffer.services(establishmentId, customProServices.value).firstOrNull()
        _selectedServiceIdForBooking.value = firstService?.id.orEmpty()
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
        if (!requireAccount()) return
        _selectedEstablishmentId.value = establishmentId
        _selectedServiceIdForBooking.value = serviceId
        if (proId != null) {
            _selectedProfessionalId.value = proId
        } else {
            // No listed team: the booking goes to the salon's team as a whole.
            val matchingPro = SalonOffer.professionals(establishmentId).firstOrNull()
            _selectedProfessionalId.value = matchingPro?.id ?: "team_$establishmentId"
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
                dao.deleteFavoriteForOwner(currentOwnerUid(), itemId)
            } else {
                dao.insertFavorite(FavoriteEntity(itemId = itemId, itemType = itemType, ownerUid = currentOwnerUid()))
            }
        }
    }

    fun toggleEstablishmentFavorite(establishment: Establishment) {
        viewModelScope.launch {
            val isCurrentlyFavorite = favoriteSalonIds.value.contains(establishment.id)
            if (isCurrentlyFavorite) {
                dao.deleteFavoriteForOwner(currentOwnerUid(), establishment.id)
            } else {
                dao.insertFavorite(
                    FavoriteEntity(itemId = establishment.id, itemType = "ESTABLISHMENT", ownerUid = currentOwnerUid())
                )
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
                                "ar" -> "تمت إزالة الصالون من المفضلة"
                                "en" -> "Salon removed from your favourites"
                                else -> "Salon retiré de vos favoris"
                            }
                        } else {
                            when (lang) {
                                "ar" -> "تم حفظ الصالون في حسابك"
                                "en" -> "Salon saved to your account"
                                else -> "Salon enregistré dans votre compte"
                            }
                        }
                    )
                } else {
                    showFeedback(
                        result.exceptionOrNull()?.localizedMessage
                            ?: "Le salon n'a pas pu être enregistré. Réessayez plus tard."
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
                    } else if (!googleSignInAvailable) {
                        when (lang) {
                            "ar" -> "تم الحفظ على هذا الهاتف"
                            "en" -> "Saved on this phone"
                            else -> "Enregistré sur ce téléphone"
                        }
                    } else {
                        when (lang) {
                            "ar" -> "تم الحفظ على هذا الهاتف • سجّلي الدخول بجوجل لتجديه على كل هواتفك"
                            "en" -> "Saved on this phone • Sign in with Google in Profile to keep it on every phone"
                            else -> "Enregistré sur ce téléphone • Connectez-vous avec Google dans Profil pour le retrouver partout"
                        }
                    }
                )
            }
        }
    }

    fun removeFirestoreFavorite(establishmentId: String) {
        viewModelScope.launch {
            dao.deleteFavoriteForOwner(currentOwnerUid(), establishmentId)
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
                showFeedback(res.exceptionOrNull()?.localizedMessage ?: "Le salon n'a pas pu être retiré. Réessayez plus tard.")
            }
        }
    }

    fun confirmBooking(
        service: ServiceOffering,
        establishment: Establishment,
        stylist: ProfessionalProfile,
        dateLabel: String,
        timeSlot: String,
        notes: String,
        finalPriceDzd: Int? = null,
        promoCode: String = ""
    ) {
        viewModelScope.launch {
            val effectivePrice = (finalPriceDzd ?: service.priceDzd).coerceAtLeast(0)
            val resolvedNotes = buildString {
                append(notes.trim())
                if (promoCode.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append("Promo: ${promoCode.trim().uppercase()}")
                }
            }
            val ticketNum = (1000..9999).random()
            val ticketCode = "VRO-$ticketNum"
            dao.insertAppointment(
                AppointmentEntity(
                    ticketCode = ticketCode,
                    establishmentId = establishment.id,
                    establishmentNameFr = establishment.nameFr,
                    establishmentNameAr = establishment.nameAr,
                    serviceId = service.id,
                    serviceNameFr = service.nameFr,
                    serviceNameAr = service.nameAr,
                    stylistNameFr = stylist.nameFr,
                    stylistNameAr = stylist.nameAr,
                    dateLabel = dateLabel,
                    timeSlot = timeSlot,
                    priceDzd = effectivePrice,
                    status = "UPCOMING",
                    customerPhone = userPrefs.value.userPhone,
                    notes = resolvedNotes,
                    ownerUid = currentOwnerUid()
                )
            )
            prefsRepo.addLoyaltyPoints(bookingLoyaltyPoints(effectivePrice))
            dao.insertNotification(
                NotificationEntity(
                    titleFr = "Nouveau RDV Confirmé #$ticketCode",
                    titleAr = "تم تأكيد موعد جديد #$ticketCode",
                    messageFr = "${service.nameFr} chez ${establishment.nameFr} le $dateLabel à $timeSlot ($effectivePrice DA).",
                    messageAr = "${service.nameAr} في ${establishment.nameAr} يوم $dateLabel على الساعة $timeSlot ($effectivePrice د.ج).",
                    timeLabelFr = "À l'instant",
                    timeLabelAr = "الآن",
                    isRead = false,
                    type = "BOOKING",
                    ownerUid = currentOwnerUid()
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                ownerUid = currentOwnerUid(),
                entityTable = "appointments",
                recordUuid = ticketCode,
                operationType = "CREATE_APPOINTMENT",
                actorRole = "CUSTOMER",
                payloadSummary = "$ticketCode (${service.nameFr} - $effectivePrice DA)"
            )
            if (firebaseAuth?.currentUser != null) {
                firestoreApptRepo?.createAppointment(
                    ticketCode = ticketCode,
                    establishmentId = establishment.id,
                    establishmentNameFr = establishment.nameFr,
                    establishmentNameAr = establishment.nameAr,
                    establishmentNameEn = establishment.nameEn,
                    serviceId = service.id,
                    serviceNameFr = service.nameFr,
                    serviceNameAr = service.nameAr,
                    serviceNameEn = service.nameEn,
                    stylistNameFr = stylist.nameFr,
                    stylistNameAr = stylist.nameAr,
                    dateLabel = dateLabel,
                    timeSlot = timeSlot,
                    priceDzd = effectivePrice.toLong(),
                    status = "UPCOMING",
                    notes = resolvedNotes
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
                        "ar" -> "تم إلغاء الموعد"
                        "en" -> "Appointment cancelled"
                        else -> "Rendez-vous annulé"
                    }
                )
            } else {
                showFeedback(res?.exceptionOrNull()?.localizedMessage ?: "Le rendez-vous n'a pas pu être annulé. Réessayez plus tard.")
            }
        }
    }

    fun rebookFromFirestoreAppointment(appt: FirestoreAppointment) {
        if (appt.establishmentId.isBlank()) {
            showFeedback("Ce rendez-vous ne précise pas le salon : choisissez-le dans la recherche.")
            return
        }
        startBookingForService(appt.establishmentId, appt.serviceId)
    }

    fun rescheduleAppointment(appointmentId: Int, newDateLabel: String, newTimeSlot: String, newNotes: String) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            val targetAppt = dao.getAppointmentById(appointmentId)
            if (!mayManageAppointment(latestPrefs, targetAppt)) return@launch
            dao.updateAppointmentSchedule(appointmentId, newDateLabel, newTimeSlot, newNotes)
            dao.insertNotification(
                NotificationEntity(
                    titleFr = "Rendez-vous modifié",
                    titleAr = "تم تعديل الموعد",
                    messageFr = "Votre créneau a été déplacé au $newDateLabel à $newTimeSlot.",
                    messageAr = "تم نقل موعدك إلى $newDateLabel على الساعة $newTimeSlot.",
                    timeLabelFr = "À l'instant",
                    timeLabelAr = "الآن",
                    isRead = false,
                    type = "BOOKING",
                    ownerUid = currentOwnerUid()
                )
            )
        }
    }

    fun completeAppointment(appointmentId: Int) {
        viewModelScope.launch {
            verifyPrivilegedAction(permission = ProtectedPermission.PRO_MANAGE_OWN_APPOINTMENTS) ?: return@launch
            val latestPrefs = prefsRepo.preferencesFlow.first()
            val targetAppt = dao.getAppointmentById(appointmentId)
            if (targetAppt == null || targetAppt.establishmentId != latestPrefs.ownedEstablishmentId) {
                showFeedback(appointmentNotYoursMessage(latestPrefs.languageCode))
                return@launch
            }
            dao.updateAppointmentStatus(appointmentId, "COMPLETED")
        }
    }

    /**
     * A professional manages the bookings of the salon they own; a customer manages only the
     * bookings made from their own account (and with their phone number, as before).
     */
    private fun mayManageAppointment(prefs: UserPreferencesState, appt: AppointmentEntity?): Boolean {
        val isPro = BusinessRole.fromCode(prefs.activeRole) == BusinessRole.PROFESSIONAL
        val check = if (isPro) {
            RoleSecurityManager.checkPermission(prefs, ProtectedPermission.PRO_MANAGE_OWN_APPOINTMENTS)
        } else {
            RoleSecurityManager.checkCustomerAppointmentOwnership(
                prefs = prefs,
                appointmentCustomerPhone = appt?.customerPhone.orEmpty()
            )
        }
        if (check is SecurityCheckResult.Denied) {
            showFeedback(check.messageForLang(prefs.languageCode))
            return false
        }
        val owned = when {
            appt == null -> false
            isPro -> appt.establishmentId == prefs.ownedEstablishmentId
            else -> appt.ownerUid == currentOwnerUid()
        }
        if (!owned) showFeedback(appointmentNotYoursMessage(prefs.languageCode))
        return owned
    }

    private fun invalidAmountMessage(): String = pickLang(
        "Montant invalide : il doit être supérieur à 0 DA.",
        "مبلغ غير صالح: يجب أن يكون أكبر من 0 دج.",
        "Invalid amount: it must be more than 0 DA."
    )

    /** The points a booking earns, taken back if the customer cancels it. */
    private fun bookingLoyaltyPoints(priceDzd: Int): Int = (priceDzd / 100).coerceAtLeast(10)

    private fun appointmentNotYoursMessage(lang: String): String = when (lang) {
        "ar" -> "هذا الموعد لا يخص حسابك أو صالونك"
        "en" -> "This booking does not belong to your account or salon"
        else -> "Ce rendez-vous n'appartient pas à votre compte ou à votre salon"
    }

    fun cancelAppointment(appointmentId: Int) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            val targetAppt = dao.getAppointmentById(appointmentId)
            if (!mayManageAppointment(latestPrefs, targetAppt)) return@launch
            dao.updateAppointmentStatus(appointmentId, "CANCELLED")
            // The points this booking earned on this phone are taken back when the customer cancels
            // a booking still to come (book and cancel in a loop no longer earns points).
            val byCustomer = BusinessRole.fromCode(latestPrefs.activeRole) != BusinessRole.PROFESSIONAL
            if (byCustomer && targetAppt != null && targetAppt.status == "UPCOMING") {
                prefsRepo.addLoyaltyPoints(-bookingLoyaltyPoints(targetAppt.priceDzd))
            }
        }
    }

    fun addToCart(productId: String) {
        viewModelScope.launch {
            val stockItem = merchantProducts.value.find { it.productId == productId }
            val currentQty = cartItems.value.find { it.productId == productId }?.quantity ?: 0
            if (stockItem != null && currentQty >= stockItem.stockQuantity) {
                showFeedback("Stock max atteint (${stockItem.stockQuantity})")
                return@launch
            }
            dao.upsertCartItem(
                CartItemEntity(productId = productId, quantity = currentQty + 1, ownerUid = currentOwnerUid())
            )
        }
    }

    fun updateCartQuantity(productId: String, newQty: Int) {
        viewModelScope.launch {
            if (newQty <= 0) {
                dao.deleteCartItemForOwner(currentOwnerUid(), productId)
            } else {
                // The cart never asks for more than the stock; the shopper is told when it is capped.
                val stockItem = merchantProducts.value.find { it.productId == productId }
                val capped = if (stockItem != null) newQty.coerceAtMost(stockItem.stockQuantity) else newQty
                if (capped < newQty) showFeedback("Stock max atteint (${stockItem?.stockQuantity})")
                dao.upsertCartItem(CartItemEntity(productId = productId, quantity = capped, ownerUid = currentOwnerUid()))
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
        // subtotalDzd and totalDzd from the screen are ignored: the order is priced from the
        // database, inside one transaction that also checks the stock (see CommerceOperations).
        if (!requireAccount()) return
        viewModelScope.launch {
            val result = commerce.placeMarketplaceOrder(
                CommerceOperations.MarketplaceOrderRequest(
                    customerName = userPrefs.value.userFullName,
                    customerPhone = userPrefs.value.userPhone,
                    wilayaCode = wilayaCode,
                    wilayaNameFr = wilayaNameFr,
                    wilayaNameAr = wilayaNameAr,
                    communeName = communeName,
                    deliveryFeeDzd = deliveryFeeDzd,
                    discountDzd = discountDzd,
                    deliveryMode = deliveryMode,
                    ownerUid = currentOwnerUid()
                )
            )
            result.onSuccess { outcome -> prefsRepo.addLoyaltyPoints(outcome.loyaltyPoints) }
                .onFailure { error -> showCommerceError(error) }
        }
    }

    private fun showCommerceError(error: Throwable) {
        val text = when (error) {
            is CommerceOperations.CommerceError.InsufficientStock ->
                "Stock insuffisant pour ${error.productName} : ${error.requested} demandé(s), ${error.available} disponible(s). Rien n'a été enregistré."
            is CommerceOperations.CommerceError.ProductUnavailable ->
                "Un produit n'est plus disponible dans cette boutique. Rien n'a été enregistré."
            is CommerceOperations.CommerceError.EmptyCart -> "Panier vide."
            is CommerceOperations.CommerceError.NothingDue -> "Aucun montant dû à ce fournisseur."
            is CommerceOperations.CommerceError.InvalidAmount -> "Montant invalide."
            is CommerceOperations.CommerceError.SupplierNotFound -> "Fournisseur introuvable."
            is CommerceOperations.CommerceError.MixedShops ->
                "Votre panier contient des produits de plusieurs boutiques : passez une commande par boutique."
            is CommerceOperations.CommerceError.OrderNotFound -> "Commande introuvable pour votre boutique."
            is CommerceOperations.CommerceError.OrderAlreadyCancelled -> "Cette commande est annulée : elle ne peut plus changer de statut."
            else -> "Opération annulée : rien n'a été enregistré."
        }
        _snackbarMessage.value = text
    }

    // --- Account & Auth ---
    fun saveUserAccount(fullName: String, phone: String, email: String) {
        viewModelScope.launch {
            // Security: typing an e-mail no longer signs the user in. Only Google
            // (Firebase Auth) sign-in sets isLoggedIn.
            prefsRepo.updateProfile(
                fullName = fullName.trim(),
                phone = phone.trim(),
                email = email.trim()
            )
        }
    }

    fun logoutUser(context: android.content.Context? = null) {
        viewModelScope.launch {
            testServer?.signOut()
            if (context != null) {
                AuthManager(context).signOut()
            } else {
                firebaseAuth?.signOut()
            }
            prefsRepo.updateAccount(
                isLoggedIn = false,
                fullName = "Invité BEAUTIZY DZ",
                phone = "+213 ",
                email = ""
            )
        }
    }

    // --- Test server (test builds only): address, e-mail + password accounts ---

    /** Checks that a test server answers at this address, then uses it. */
    fun saveTestServerAddress(raw: String) {
        val server = testServer ?: return
        val url = TestServerAddress.normalize(raw)
        if (url == null) {
            showFeedback(
                pickLang(
                    "Adresse non valable. Tapez l'adresse affichée sur l'ordinateur, par exemple 192.168.1.15:8090.",
                    "العنوان غير صالح. اكتبي العنوان الظاهر على الحاسوب، مثلاً 192.168.1.15:8090.",
                    "Invalid address. Type the address shown on the computer, for example 192.168.1.15:8090."
                )
            )
            return
        }
        viewModelScope.launch {
            if (server.isReachable(url)) {
                server.setServer(url)
                showFeedback(
                    pickLang(
                        "Serveur de test trouvé. Créez votre compte ou connectez-vous.",
                        "تم العثور على خادم التجربة. أنشئي حسابك أو سجلي الدخول.",
                        "Test server found. Create your account or sign in."
                    )
                )
            } else {
                showFeedback(
                    pickLang(
                        "Le serveur ne répond pas. Vérifiez que la fenêtre du serveur est ouverte sur l'ordinateur et que le téléphone est sur le même Wi-Fi.",
                        "الخادم لا يستجيب. تأكدي أن نافذة الخادم مفتوحة على الحاسوب وأن الهاتف على نفس شبكة Wi-Fi.",
                        "The server does not answer. Check that the server window is open on the computer and that the phone is on the same Wi-Fi."
                    )
                )
            }
        }
    }

    /** Stops using the test server: the app goes back to working on this phone only. */
    fun clearTestServer() {
        val server = testServer ?: return
        server.clearServer()
        viewModelScope.launch {
            prefsRepo.updateAccount(isLoggedIn = false, fullName = "Invité BEAUTIZY DZ", phone = "+213 ", email = "")
        }
    }

    private fun testServerErrorMessage(error: Throwable?): String = when {
        error is TestServerException && error.field == "email" && error.code == "validation_not_unique" -> pickLang(
            "Cette adresse e-mail a déjà un compte. Choisissez « J'ai déjà un compte ».",
            "هذا البريد الإلكتروني لديه حساب. اختاري « لدي حساب ».",
            "This e-mail address already has an account. Choose “I already have an account”."
        )
        error is TestServerException && error.field == "password" -> pickLang(
            "Le serveur refuse ce mot de passe (au moins 8 caractères).",
            "يرفض الخادم كلمة المرور هذه (8 أحرف على الأقل).",
            "The server refuses this password (at least 8 characters)."
        )
        error is TestServerException && error.httpStatus == 400 -> pickLang(
            "E-mail ou mot de passe incorrect.",
            "البريد الإلكتروني أو كلمة المرور غير صحيحة.",
            "Wrong e-mail or password."
        )
        else -> pickLang(
            "Le serveur ne répond pas. Vérifiez que la fenêtre du serveur est ouverte sur l'ordinateur et que le téléphone est sur le même Wi-Fi.",
            "الخادم لا يستجيب. تأكدي أن نافذة الخادم مفتوحة على الحاسوب وأن الهاتف على نفس شبكة Wi-Fi.",
            "The server does not answer. Check that the server window is open on the computer and that the phone is on the same Wi-Fi."
        )
    }

    /** Creates an account on the test server. The password goes to the server only, never into storage. */
    fun registerOnTestServer(fullName: String, phone: String, email: String, password: String, onSuccess: () -> Unit) {
        val server = testServer ?: return
        viewModelScope.launch {
            val result = server.signUp(fullName, email, password)
            val user = result.getOrNull()
            if (user == null) {
                showFeedback(testServerErrorMessage(result.exceptionOrNull()))
                return@launch
            }
            prefsRepo.updateAccount(isLoggedIn = true, fullName = fullName.trim(), phone = phone.trim(), email = user.email)
            showFeedback(pickLang("Compte créé. Vous êtes connectée.", "تم إنشاء الحساب. تم تسجيل دخولك.", "Account created. You are signed in."))
            withContext(Dispatchers.Main) { onSuccess() }
        }
    }

    /** Signs in to an existing account of the test server. */
    fun signInOnTestServer(email: String, password: String, onSuccess: () -> Unit) {
        val server = testServer ?: return
        viewModelScope.launch {
            val result = server.signIn(email, password)
            val user = result.getOrNull()
            if (user == null) {
                showFeedback(testServerErrorMessage(result.exceptionOrNull()))
                return@launch
            }
            val prefs = prefsRepo.preferencesFlow.first()
            prefsRepo.updateAccount(
                isLoggedIn = true,
                fullName = user.name.ifBlank { user.email.substringBefore('@') },
                phone = prefs.userPhone,
                email = user.email
            )
            showFeedback(pickLang("Vous êtes connectée.", "تم تسجيل دخولك.", "You are signed in."))
            withContext(Dispatchers.Main) { onSuccess() }
        }
    }

    fun signInWithGoogle(context: android.content.Context, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val authManager = AuthManager(context)
            val result = authManager.signInWithGoogle()
            if (result.isSuccess) {
                val email = authManager.getCurrentUserEmail() ?: "user@beautizy.dz"
                val name = authManager.getCurrentUserName() ?: "Membre VIP BEAUTIZY"
                prefsRepo.updateAccount(
                    isLoggedIn = true,
                    fullName = name,
                    phone = "+213 555 00 00 00",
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
                ownerUid = currentOwnerUid(),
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
                ownerUid = currentOwnerUid(),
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
                    isAvailable = true,
                    ownerUid = currentOwnerUid(),
                    establishmentId = latestPrefs.ownedEstablishmentId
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
            dao.updateOwnProTeamAvailability(
                member.id, !member.isAvailable, currentOwnerUid(), latestPrefs.ownedEstablishmentId
            )
        }
    }

    fun deleteProTeamMember(id: Int) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.PRO_MANAGE_OWN_CLIENTS_AND_TEAM,
                targetEstablishmentId = latestPrefs.ownedEstablishmentId
            ) ?: return@launch
            dao.deleteOwnProTeamMember(id, currentOwnerUid(), latestPrefs.ownedEstablishmentId)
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
                    drawableKey = drawableKey,
                    ownerUid = currentOwnerUid(),
                    establishmentId = latestPrefs.ownedEstablishmentId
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
            val photoKey = proGallery.value.find { it.id == id }?.let { SalonCatalog.photoKeyOf(it.drawableKey) }
            val removed = dao.deleteOwnProGalleryPhoto(id, currentOwnerUid(), latestPrefs.ownedEstablishmentId)
            if (removed > 0 && photoKey != null) withContext(Dispatchers.IO) { photoStore.delete(photoKey) }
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
                    lastVisitLabel = "Aujourd'hui",
                    ownerUid = currentOwnerUid(),
                    establishmentId = latestPrefs.ownedEstablishmentId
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
            if (amountDzd <= 0) {
                showFeedback(invalidAmountMessage())
                return@launch
            }
            // The amount is recorded as typed: a 300 DA visit is not turned into 500 DA.
            dao.logOwnClientVisit(
                id = clientId,
                amountDzd = amountDzd,
                points = (amountDzd / 100).coerceAtLeast(10),
                visitLabel = "Aujourd'hui",
                ownerUid = currentOwnerUid(),
                establishmentId = latestPrefs.ownedEstablishmentId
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
            commerce.recordPosSale(
                basket = posBasket,
                customerName = customerName,
                customerPhone = customerPhone,
                discountDzd = discountDzd,
                wilayaCode = latestPrefs.selectedWilayaCode,
                communeName = AlgeriaGeoData.getWilayaByCode(latestPrefs.selectedWilayaCode).nameFr,
                ownerUid = currentOwnerUid(),
                shopId = latestPrefs.ownedMerchantShopId
            ).onSuccess { outcome -> prefsRepo.addLoyaltyPoints(outcome.loyaltyPoints) }
                .onFailure { error -> showCommerceError(error) }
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
            val id = "prod_custom_${System.currentTimeMillis()}"
            val sku = "DZ-PRD-${(100..999).random()}"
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
                    isDemoRecord = false,
                    ownerUid = currentOwnerUid(),
                    shopId = latestPrefs.ownedMerchantShopId
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                ownerUid = currentOwnerUid(),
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
            val current = ownShopProduct(product.productId, latestPrefs) ?: return@launch
            val updated = (current.stockQuantity + delta).coerceAtLeast(0)
            dao.updateProductStock(current.productId, updated)
        }
    }

    fun updateMerchantProductPrice(productId: String, newPrice: Int) {
        viewModelScope.launch {
            val latestPrefs = prefsRepo.preferencesFlow.first()
            verifyPrivilegedAction(
                permission = ProtectedPermission.MERCHANT_MANAGE_OWN_STOCK_AND_PRICES,
                targetShopId = latestPrefs.ownedMerchantShopId
            ) ?: return@launch
            ownShopProduct(productId, latestPrefs) ?: return@launch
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
            commerce.updateOrderStatus(
                orderId = orderId,
                newStatus = newStatus,
                ownerUid = currentOwnerUid(),
                shopId = latestPrefs.ownedMerchantShopId
            ).onFailure { error -> showCommerceError(error) }
        }
    }

    /** The product, if it belongs to this account's shop; otherwise the merchant is told and null is returned. */
    private suspend fun ownShopProduct(productId: String, prefs: UserPreferencesState): MerchantProductEntity? {
        val product = dao.getMerchantProductById(productId)?.takeIf {
            it.ownerUid == currentOwnerUid() && (it.shopId == prefs.ownedMerchantShopId || it.shopId.isEmpty())
        }
        if (product == null) showFeedback("Ce produit n'appartient pas à votre boutique.")
        return product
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
                    isDemoRecord = false,
                    ownerUid = currentOwnerUid(),
                    shopId = latestPrefs.ownedMerchantShopId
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
            // The amount typed is recorded as is (no 500 DA minimum) and never more than what is owed.
            commerce.paySupplier(supplier.id, paymentDzd, currentOwnerUid(), latestPrefs.ownedMerchantShopId)
                .onFailure { error -> showCommerceError(error) }
        }
    }

    fun addMerchantFinancialTransaction(type: String, category: String, description: String, amountDzd: Int) {
        viewModelScope.launch {
            // Recorded as typed: a 50 DA expense stays 50 DA in the cash book.
            if (amountDzd <= 0) {
                showFeedback(invalidAmountMessage())
                return@launch
            }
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
                    amountDzd = amountDzd,
                    referenceCode = "${if (type == "REVENUE") "REC" else "DEP"}-${(1000..9999).random()}",
                    ownerUid = currentOwnerUid(),
                    shopId = latestPrefs.ownedMerchantShopId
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
                        products = shopProducts.value,
                        orders = shopOrders.value
                    )
                    "Z_REPORT" -> ReportExportManager.exportDailyZReport(
                        context = appContext,
                        transactions = merchantTransactions.value,
                        products = shopProducts.value,
                        orders = shopOrders.value
                    )
                    else -> ReportExportManager.exportTxt(
                        context = appContext,
                        transactions = merchantTransactions.value,
                        products = shopProducts.value,
                        orders = shopOrders.value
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
                ownerUid = currentOwnerUid(),
                entityTable = "moderation_establishments",
                recordUuid = establishmentId,
                operationType = "MODERATION_$newStatus",
                actorRole = "ADMIN",
                payloadSummary = "$targetName -> $newStatus (${decisionNote.trim()})"
            )
        }
    }

    fun adminToggleUserStatus(user: AdminUserEntity) {
        viewModelScope.launch {
            verifyPrivilegedAction(
                permission = ProtectedPermission.ADMIN_MODERATE_USER_ACCOUNT
            ) ?: return@launch
            val nextStatus = if (user.status == "ACTIVE") "SUSPENDED" else "ACTIVE"
            dao.updateAdminUserStatus(user.id, nextStatus, user.isVerified)
            dao.insertAdminAuditLog(
                AdminAuditLogEntity(
                    actionType = "USER_STATUS",
                    targetLabel = "${user.fullName} (${user.role})",
                    wilayaCode = user.wilayaCode,
                    actorRole = "ADMIN_NATIONAL",
                    notes = "Statut compte passé à $nextStatus"
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                ownerUid = currentOwnerUid(),
                entityTable = "admin_users",
                recordUuid = "user_${user.id}",
                operationType = "USER_STATUS_$nextStatus",
                actorRole = "ADMIN",
                payloadSummary = "${user.fullName} -> $nextStatus"
            )
        }
    }

    fun adminToggleUserVerified(user: AdminUserEntity) {
        viewModelScope.launch {
            verifyPrivilegedAction(
                permission = ProtectedPermission.ADMIN_MODERATE_USER_ACCOUNT
            ) ?: return@launch
            val nextVerified = !user.isVerified
            dao.updateAdminUserStatus(user.id, user.status, nextVerified)
            dao.insertAdminAuditLog(
                AdminAuditLogEntity(
                    actionType = "USER_VERIFY",
                    targetLabel = "${user.fullName} (${user.role})",
                    wilayaCode = user.wilayaCode,
                    actorRole = "ADMIN_NATIONAL",
                    notes = if (nextVerified) "Compte vérifié par Admin National" else "Vérification révoquée"
                )
            )
            SyncArchitectureManager.enqueueLocalOperation(
                dao = dao,
                ownerUid = currentOwnerUid(),
                entityTable = "admin_users",
                recordUuid = "user_${user.id}",
                operationType = "USER_VERIFY_$nextVerified",
                actorRole = "ADMIN",
                payloadSummary = "${user.fullName} verified=$nextVerified"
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
                ownerUid = currentOwnerUid(),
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
                ownerUid = currentOwnerUid(),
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
            dao.markNotificationsReadForOwner(currentOwnerUid())
        }
    }

    // --- Phase O3 & O4: Local Backup, Confirmed Restore & Sync Outbox Inspection ---
    fun createLocalJsonBackup(isPreMigration: Boolean = false) {
        viewModelScope.launch {
            verifyPrivilegedAction(ProtectedPermission.ADMIN_MANAGE_DEVICE_BACKUPS) ?: return@launch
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
            verifyPrivilegedAction(ProtectedPermission.ADMIN_MANAGE_DEVICE_BACKUPS) ?: return@launch
            val result = withContext(Dispatchers.IO) {
                BackupRestoreManager.restoreFromBackup(
                    dao = dao,
                    rawJson = rawJson,
                    strategy = strategy,
                    userConfirmedDestructiveReplace = userConfirmedDestructiveReplace,
                    // One transaction: an interrupted restore leaves the data exactly as it was.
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
            verifyPrivilegedAction(ProtectedPermission.ADMIN_VIEW_DEVICE_DIAGNOSTICS) ?: return@launch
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
