package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AlgeriaGeoData
import com.example.data.BeautizyCatalog
import com.example.data.BeautyProduct
import com.example.data.CustomerAccessPolicy
import com.example.data.SalonOffer
import com.example.data.SalonRequests
import com.example.ui.components.VeroTopBar
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumBottomNavigation
import com.example.ui.factory.PremiumNavItem
import com.example.ui.factory.PremiumNavigationRail
import com.example.ui.screens.AdminModerationScreen
import com.example.ui.screens.CatalogPublishBanner
import com.example.ui.screens.SalonPositionCard
import com.example.ui.screens.ServerSalonDetailScreen
import com.example.ui.screens.ServerSalonsScreen
import com.example.ui.screens.BeautyMapScreen
import com.example.ui.screens.PlaceCardOffer
import com.example.ui.screens.ReceivedRequestsEntryCard
import com.example.ui.screens.SalonRequestsScreen
import com.example.ui.screens.MyLoyaltyCardsScreen
import com.example.ui.screens.SalonLoyaltyEntryCard
import com.example.ui.screens.SalonLoyaltyScreen
import com.example.ui.screens.AiBeautyAssistantScreen
import com.example.ui.screens.AppointmentsHistoryScreen
import com.example.ui.screens.AuthAccountScreen
import com.example.ui.screens.BeautizyGoldenIntroScreen
import com.example.ui.screens.BookingWizardScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.EstablishmentDetailScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.VictoryCelebration
import com.example.ui.screens.WelcomeAuthGateScreen
import com.example.ui.screens.ProApplicationScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.FirestoreSalonsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.MerchantSpaceScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PhotoGalleryScreen
import com.example.ui.screens.ProDashboardScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfessionalProfileScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.WilayaCommunePickerScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import com.example.ui.viewmodel.BeautizyScreen
import com.example.ui.viewmodel.BeautizyViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)
        setContent {
            BeautizyAppRoot()
        }
    }
}

/** First word of a full name, for a friendly greeting ("Amira Benali" -> "Amira"). */
internal fun firstNameOf(fullName: String): String =
    fullName.trim().split(Regex("\\s+")).firstOrNull().orEmpty()

private fun isRunningUnderRobolectric(): Boolean {
    return Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
}

@Composable
fun BeautizyAppRoot(
    viewModel: BeautizyViewModel = viewModel(),
    showIntroOnLaunch: Boolean = !isRunningUnderRobolectric(),
    showWelcomeOnLaunch: Boolean = !isRunningUnderRobolectric(),
    showOnboardingOnLaunch: Boolean = !isRunningUnderRobolectric()
) {
    var showGoldenIntro by rememberSaveable { mutableStateOf(showIntroOnLaunch) }
    // End-of-journey victory screen: "signup" or "onboarding" (peak-end rule).
    var celebration by rememberSaveable { mutableStateOf<String?>(null) }
    var celebrationName by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(showOnboardingOnLaunch) {
        if (showOnboardingOnLaunch) viewModel.openOnboardingIfFirstLaunch()
    }
    // Tells the app when it is on the screen: the pro request is not read on the server while
    // the phone is in a pocket (see BeautizyViewModel.setAppOnScreen).
    LifecycleStartEffect(viewModel) {
        viewModel.setAppOnScreen(true)
        onStopOrDispose { viewModel.setAppOnScreen(false) }
    }
    // Welcome screen (sign in / create account / continue without account), once per launch.
    var welcomeGateOpen by rememberSaveable { mutableStateOf(showWelcomeOnLaunch) }
    // "Se connecter" on the welcome screen opens the account screen on the sign-in form.
    var authStartsInSignIn by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val userPrefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val testServerState = viewModel.testServerState?.collectAsStateWithLifecycle()?.value
    val ownShopName by viewModel.ownShopName.collectAsStateWithLifecycle()
    val catalogPublishStatus by viewModel.catalogPublishStatus.collectAsStateWithLifecycle()
    val ownSalonPosition by viewModel.ownSalonPosition.collectAsStateWithLifecycle()
    val serverSalons by viewModel.serverSalons.collectAsStateWithLifecycle()
    val serverSalonDetail by viewModel.serverSalonDetail.collectAsStateWithLifecycle()
    val beautyMap by viewModel.beautyMap.collectAsStateWithLifecycle()
    val mapSalonOffer by viewModel.mapSalonOffer.collectAsStateWithLifecycle()
    val requestSending by viewModel.requestSending.collectAsStateWithLifecycle()
    val requestError by viewModel.requestError.collectAsStateWithLifecycle()
    val myRequests by viewModel.myRequests.collectAsStateWithLifecycle()
    val receivedRequests by viewModel.receivedRequests.collectAsStateWithLifecycle()
    val myLoyaltyCards by viewModel.myLoyaltyCards.collectAsStateWithLifecycle()
    val salonLoyalty by viewModel.salonLoyalty.collectAsStateWithLifecycle()
    val bookingSettings by viewModel.bookingSettings.collectAsStateWithLifecycle()
    val dzUiPrefs by viewModel.dzUiPrefs.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val appointments by viewModel.appointments.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val customProServices by viewModel.customProServices.collectAsStateWithLifecycle()
    val moderationList by viewModel.moderationEstablishments.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    // V2 Persistent Flows
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val customerOrders by viewModel.customerOrders.collectAsStateWithLifecycle()
    val shopOrders by viewModel.shopOrders.collectAsStateWithLifecycle()
    val shopProducts by viewModel.shopProducts.collectAsStateWithLifecycle()
    val salonAppointments by viewModel.salonAppointments.collectAsStateWithLifecycle()
    val merchantProducts by viewModel.merchantProducts.collectAsStateWithLifecycle()
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    val merchantTransactions by viewModel.merchantTransactions.collectAsStateWithLifecycle()
    val proProfile by viewModel.proProfile.collectAsStateWithLifecycle()
    val proTeamMembers by viewModel.proTeamMembers.collectAsStateWithLifecycle()
    val proGallery by viewModel.proGallery.collectAsStateWithLifecycle()
    val proClients by viewModel.proClients.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminCategories by viewModel.adminCategories.collectAsStateWithLifecycle()
    val adminAuditLogs by viewModel.adminAuditLogs.collectAsStateWithLifecycle()
    val syncOutboxItems by viewModel.syncOutboxItems.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val lastExportedReport by viewModel.lastExportedReport.collectAsStateWithLifecycle()
    val latestBackupPreview by viewModel.latestBackupPreview.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val selectedProductCategoryId by viewModel.selectedProductCategoryId.collectAsStateWithLifecycle()
    val selectedEstablishmentId by viewModel.selectedEstablishmentId.collectAsStateWithLifecycle()
    val selectedProfessionalId by viewModel.selectedProfessionalId.collectAsStateWithLifecycle()
    val selectedServiceIdForBooking by viewModel.selectedServiceIdForBooking.collectAsStateWithLifecycle()
    val selectedProductId by viewModel.selectedProductId.collectAsStateWithLifecycle()
    val firestoreEstablishments by viewModel.filteredFirestoreEstablishments.collectAsStateWithLifecycle()
    val firestoreSearchQuery by viewModel.firestoreSearchQuery.collectAsStateWithLifecycle()
    val selectedFirestoreWilayaCode by viewModel.selectedFirestoreWilayaCode.collectAsStateWithLifecycle()
    val selectedFirestoreCategoryId by viewModel.selectedFirestoreCategoryId.collectAsStateWithLifecycle()
    val proApplicationState by viewModel.proApplicationState.collectAsStateWithLifecycle()
    val proApplicationSending by viewModel.proApplicationSending.collectAsStateWithLifecycle()
    val proApplicationServerError by viewModel.proApplicationServerError.collectAsStateWithLifecycle()
    val adminProApplications by viewModel.adminProApplications.collectAsStateWithLifecycle()
    val isServerAdmin by viewModel.isServerAdmin.collectAsStateWithLifecycle()
    val currentFirebaseUidForPro by viewModel.currentFirebaseUid.collectAsStateWithLifecycle()
    val firestoreAppointmentsState by viewModel.firestoreAppointmentsState.collectAsStateWithLifecycle()
    val firestoreFavoritesState by viewModel.firestoreFavoritesState.collectAsStateWithLifecycle()
    val favoriteSalonIds by viewModel.favoriteSalonIds.collectAsStateWithLifecycle()
    val effectiveFavorites by viewModel.effectiveFavorites.collectAsStateWithLifecycle()
    val currentFirebaseEmail by viewModel.currentFirebaseEmail.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val isArabic = userPrefs.languageCode == "ar"
    val strings = AppStrings.forLang(userPrefs.languageCode)
    val publishStatus = catalogPublishStatus
    // Account screen on the sign-up form, or on the sign-in form.
    val openRegister: () -> Unit = {
        authStartsInSignIn = false
        viewModel.navigateTo(BeautizyScreen.AUTH_ACCOUNT)
    }
    val openSignIn: () -> Unit = {
        authStartsInSignIn = true
        viewModel.navigateTo(BeautizyScreen.AUTH_ACCOUNT)
    }
    val publishBanner: (@Composable () -> Unit)? = if (publishStatus == null) {
        null
    } else {
        {
            // Bookings and orders that customers sent to this salon or shop.
            LaunchedEffect(Unit) { viewModel.refreshReceivedRequests() }
            ReceivedRequestsEntryCard(
                strings = strings,
                pendingCount = SalonRequests.pendingCount(receivedRequests.list),
                onOpen = { viewModel.openReceivedRequests() }
            )
            // Loyalty card offered by BEAUTIZY to registered salons and shops.
            SalonLoyaltyEntryCard(strings = strings, onOpen = { viewModel.openSalonLoyalty() })
            CatalogPublishBanner(
                strings = strings,
                sending = publishStatus is BeautizyViewModel.CatalogPublishStatus.Sending,
                sentAtMillis = (publishStatus as? BeautizyViewModel.CatalogPublishStatus.Sent)?.atMillis,
                failed = publishStatus is BeautizyViewModel.CatalogPublishStatus.Failed,
                onRetry = { viewModel.retryCatalogPublish() }
            )
            // Without a position, the salon is not on the customers' map.
            SalonPositionCard(
                strings = strings,
                position = ownSalonPosition,
                onSave = { lat, lon -> viewModel.setSalonPosition(lat, lon) },
                onClear = { viewModel.clearSalonPosition() },
                onProblem = { viewModel.showFeedback(it) }
            )
        }
    }
    val currentWilaya = AlgeriaGeoData.getWilayaByCode(userPrefs.selectedWilayaCode)
    val communes = AlgeriaGeoData.getCommunesForWilaya(userPrefs.selectedWilayaCode)
    val currentCommune = communes.find { it.code == userPrefs.selectedCommuneCode } ?: communes.first()
    val unreadNotifs = notifications.count { !it.isRead }
    val cartCount = cartItems.sumOf { it.quantity }

    val topLevelTabs = setOf(
        BeautizyScreen.HOME,
        BeautizyScreen.EXPLORE,
        BeautizyScreen.APPOINTMENTS,
        BeautizyScreen.MARKETPLACE,
        BeautizyScreen.PROFILE_SETTINGS
    )

    BackHandler(enabled = currentScreen !in topLevelTabs || currentScreen != BeautizyScreen.HOME) {
        if (!viewModel.navigateBack()) {
            viewModel.switchBottomTab(BeautizyScreen.HOME)
        }
    }

    BeautizyTheme(
        darkTheme = dzUiPrefs.effectiveDarkTheme,
        isArabic = isArabic,
        themePreset = dzUiPrefs.themePreset,
        renderTier = dzUiPrefs.renderTier
    ) {
      androidx.compose.runtime.CompositionLocalProvider(
        com.example.ui.components.LocalGoogleSignInAvailable provides viewModel.googleSignInAvailable
      ) {
        val view = LocalView.current
        val isDark = dzUiPrefs.effectiveDarkTheme
        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context as? ComponentActivity)?.window
                if (window != null) {
                    val controller = WindowCompat.getInsetsController(window, view)
                    val useLightSystemBars = !isDark && !showGoldenIntro
                    controller.isAppearanceLightStatusBars = useLightSystemBars
                    controller.isAppearanceLightNavigationBars = useLightSystemBars
                }
            }
        }

        val tokens = LocalDzDesignTokens.current
        val colors = tokens.colors

        BackHandler(enabled = showGoldenIntro) {
            showGoldenIntro = false
        }

        Crossfade(
            targetState = showGoldenIntro,
            animationSpec = tween(
                durationMillis = if (dzUiPrefs.renderTier == DzRenderTier.LITE) 180 else 360
            ),
            label = "beautizy_golden_intro_crossfade"
        ) { isShowingIntro ->
            if (isShowingIntro) {
                BeautizyGoldenIntroScreen(
                    renderTier = dzUiPrefs.renderTier,
                    onIntroComplete = { showGoldenIntro = false }
                )
            } else if (celebration != null) {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = colors.canvasBackground
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        if (celebration == "signup") {
                            VictoryCelebration(
                                title = if (celebrationName.isNotBlank()) {
                                    strings.pick(
                                        "Bienvenue, $celebrationName !",
                                        "مرحباً بكِ، $celebrationName!",
                                        "Welcome, $celebrationName!"
                                    )
                                } else {
                                    strings.pick("Bienvenue !", "مرحباً بكِ!", "Welcome!")
                                },
                                subtitle = strings.pick(
                                    "Ton compte est prêt. Il ne reste qu'à choisir ton salon.",
                                    "حسابكِ جاهز. لم يبقَ إلا اختيار صالونكِ.",
                                    "Your account is ready. All that's left is to pick your salon."
                                ),
                                primaryLabel = strings.pick("Trouver un salon", "ابحثي عن صالون", "Find a salon"),
                                onPrimary = {
                                    celebration = null
                                    viewModel.switchBottomTab(BeautizyScreen.EXPLORE)
                                },
                                primaryTestTag = "signup_victory_find_salon_btn",
                                secondaryLabel = strings.pick("Voir mon profil", "عرض ملفي", "See my profile"),
                                onSecondary = {
                                    celebration = null
                                    viewModel.switchBottomTab(BeautizyScreen.PROFILE_SETTINGS)
                                },
                                secondaryTestTag = "signup_victory_profile_btn"
                            )
                        } else {
                            VictoryCelebration(
                                title = strings.pick("Tout est prêt !", "كل شيء جاهز!", "You're all set!"),
                                subtitle = strings.pick(
                                    "BEAUTIZY est réglée pour toi. Trouve ton salon et réserve en quelques gestes.",
                                    "BEAUTIZY جاهزة لكِ. ابحثي عن صالونكِ واحجزي ببضع لمسات.",
                                    "BEAUTIZY is set up for you. Find your salon and book in a few taps."
                                ),
                                primaryLabel = strings.pick("C'est parti", "لنبدأ", "Let's go"),
                                onPrimary = { celebration = null },
                                primaryTestTag = "onboarding_victory_start_btn"
                            )
                        }
                    }
                }
            } else if (
                welcomeGateOpen &&
                CustomerAccessPolicy.isGuest(userPrefs) &&
                currentScreen != BeautizyScreen.ONBOARDING
            ) {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = colors.canvasBackground
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        WelcomeAuthGateScreen(
                            strings = strings,
                            onSignIn = {
                                welcomeGateOpen = false
                                authStartsInSignIn = true
                                viewModel.navigateTo(BeautizyScreen.AUTH_ACCOUNT)
                            },
                            onRegister = {
                                welcomeGateOpen = false
                                authStartsInSignIn = false
                                viewModel.navigateTo(BeautizyScreen.AUTH_ACCOUNT)
                            },
                            onBrowseAsGuest = { welcomeGateOpen = false },
                            onProRegistration = {
                                welcomeGateOpen = false
                                viewModel.openProApplication()
                            }
                        )
                    }
                }
            } else if (currentScreen == BeautizyScreen.ONBOARDING) {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = colors.canvasBackground
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        OnboardingScreen(
                            strings = strings,
                            userPrefs = userPrefs,
                            onLanguageChange = { viewModel.setLanguage(it) },
                            onSelectWilaya = { wCode, cCode -> viewModel.setWilayaAndCommune(wCode, cCode) },
                            onFinishOnboarding = {
                                val firstTime = !userPrefs.hasCompletedOnboarding
                                viewModel.completeOnboarding()
                                if (firstTime) celebration = "onboarding"
                            }
                        )
                    }
                }
            } else {

        val topBarTitle = when (currentScreen) {
            BeautizyScreen.HOME -> strings.appName
            BeautizyScreen.EXPLORE -> strings.navExplore
            BeautizyScreen.WILAYA_COMMUNE_PICKER -> strings.locationSelectorTitle
            BeautizyScreen.ESTABLISHMENT_DETAIL -> {
                val est = viewModel.resolveEstablishment(selectedEstablishmentId)
                strings.pick(est.nameFr, est.nameAr, est.nameEn)
            }
            BeautizyScreen.PRO_PROFILE_DETAIL -> strings.featuredStylistsTitle
            BeautizyScreen.PHOTO_GALLERY -> strings.photoGalleryTitle
            BeautizyScreen.BOOKING_WIZARD -> strings.bookingWizardTitle
            BeautizyScreen.APPOINTMENTS -> strings.appointmentsTitle
            BeautizyScreen.MARKETPLACE -> strings.boutiqueTitle
            BeautizyScreen.PRODUCT_DETAIL -> strings.boutiqueTitle
            BeautizyScreen.CART_CHECKOUT -> strings.cartTitle
            BeautizyScreen.FAVORITES -> strings.favoritesTitle
            BeautizyScreen.NOTIFICATIONS -> strings.notificationsTitle
            BeautizyScreen.PROFILE_SETTINGS -> strings.settingsTitle
            BeautizyScreen.AUTH_ACCOUNT -> strings.accountTitle
            BeautizyScreen.PRO_DASHBOARD -> strings.proDashboardTitle
            BeautizyScreen.MERCHANT_DASHBOARD -> strings.merchantSpaceTitle
            BeautizyScreen.ADMIN_MODERATION -> strings.adminModerationTitle
            BeautizyScreen.AI_BEAUTY_ASSISTANT -> strings.pick("Conseillère beauté IA", "مستشار الجمال الذكي", "Beauty AI Concierge")
            BeautizyScreen.FIRESTORE_SALONS -> strings.pick("Tous les salons", "كل الصالونات", "All salons")
            BeautizyScreen.PRO_APPLICATION -> strings.pick("Espace professionnel", "الفضاء المهني", "Professional space")
            BeautizyScreen.TEST_SERVER_SALONS -> strings.pick("Salons inscrits", "الصالونات المسجلة", "Registered salons")
            BeautizyScreen.TEST_SERVER_SALON_DETAIL -> serverSalonDetail?.salon?.info?.name
                ?: strings.pick("Salon", "صالون", "Salon")
            BeautizyScreen.ONBOARDING -> strings.appName
            BeautizyScreen.BEAUTY_MAP -> strings.pick("Carte des salons", "خريطة الصالونات", "Salon map")
            BeautizyScreen.MY_SALON_REQUESTS -> strings.pick("Mes demandes", "طلباتي", "My requests")
            BeautizyScreen.RECEIVED_SALON_REQUESTS -> strings.pick("Demandes des clientes", "طلبات الزبونات", "Customer requests")
            BeautizyScreen.MY_LOYALTY_CARDS -> strings.pick("Mes cartes de fidélité", "بطاقات الوفاء", "My loyalty cards")
            BeautizyScreen.SALON_LOYALTY -> strings.pick("Carte de fidélité", "بطاقة الوفاء", "Loyalty card")
        }

        val topBarSubtitle = if (currentScreen == BeautizyScreen.HOME || currentScreen == BeautizyScreen.EXPLORE) {
            val wilayaTitle = strings.pick(currentWilaya.nameFr, currentWilaya.nameAr, currentWilaya.nameEn)
            val communeTitle = strings.pick(currentCommune.nameFr, currentCommune.nameAr, currentCommune.nameEn)
            "${currentWilaya.codeStr} - $wilayaTitle • $communeTitle"
        } else null

        val transitionDurationMs = when (dzUiPrefs.renderTier) {
            DzRenderTier.LITE -> 0
            DzRenderTier.BALANCED -> tokens.motion.transitionDurationMs
            DzRenderTier.REALISTIC -> 280
        }

        val topSafeInsets = WindowInsets.statusBars
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

        val navItems = remember(
            strings.navHome,
            strings.navExplore,
            strings.navBookings,
            strings.navBoutique,
            strings.navProfile,
            cartCount
        ) {
            listOf(
                PremiumNavItem(
                    key = BeautizyScreen.HOME,
                    label = strings.navHome,
                    selectedIcon = Icons.Filled.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    testTag = "bottom_nav_${BeautizyScreen.HOME.name}"
                ),
                PremiumNavItem(
                    key = BeautizyScreen.EXPLORE,
                    label = strings.navExplore,
                    selectedIcon = Icons.Filled.Explore,
                    unselectedIcon = Icons.Outlined.Explore,
                    testTag = "bottom_nav_${BeautizyScreen.EXPLORE.name}"
                ),
                PremiumNavItem(
                    key = BeautizyScreen.APPOINTMENTS,
                    label = strings.navBookings,
                    selectedIcon = Icons.Filled.CalendarMonth,
                    unselectedIcon = Icons.Outlined.CalendarMonth,
                    testTag = "bottom_nav_${BeautizyScreen.APPOINTMENTS.name}"
                ),
                PremiumNavItem(
                    key = BeautizyScreen.MARKETPLACE,
                    label = strings.navBoutique,
                    selectedIcon = Icons.Filled.ShoppingBag,
                    unselectedIcon = Icons.Outlined.ShoppingBag,
                    testTag = "bottom_nav_${BeautizyScreen.MARKETPLACE.name}",
                    badgeCount = cartCount
                ),
                PremiumNavItem(
                    key = BeautizyScreen.PROFILE_SETTINGS,
                    label = strings.navProfile,
                    selectedIcon = Icons.Filled.Person,
                    unselectedIcon = Icons.Outlined.Person,
                    testTag = "bottom_nav_${BeautizyScreen.PROFILE_SETTINGS.name}"
                )
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvasBackground)
        ) {
            val useNavigationRail = maxWidth >= 600.dp
            val scaffoldInsets = if (useNavigationRail) {
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom
                )
            } else {
                WindowInsets.safeDrawing
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail) {
                    PremiumNavigationRail(
                        items = navItems,
                        selectedKey = currentScreen,
                        onSelect = { viewModel.switchBottomTab(it) }
                    )
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    contentWindowInsets = scaffoldInsets,
                    containerColor = colors.canvasBackground,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.canvasBackground)
                                    .windowInsetsPadding(topSafeInsets)
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (userPrefs.isOfflineDemoMode) strings.offlineModeActive else strings.demoBannerNotice,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = colors.borderSubtle.copy(alpha = 0.45f)
                            )
                            VeroTopBar(
                                title = topBarTitle,
                                subtitle = topBarSubtitle,
                                languageCode = userPrefs.languageCode,
                                unreadNotificationsCount = unreadNotifs,
                                onBackClick = if (currentScreen !in topLevelTabs) {
                                    { viewModel.navigateBack() }
                                } else null,
                                onLanguageToggle = { viewModel.setLanguage(it) },
                                onLocationClick = { viewModel.navigateTo(BeautizyScreen.WILAYA_COMMUNE_PICKER) },
                                onNotificationsClick = { viewModel.navigateTo(BeautizyScreen.NOTIFICATIONS) }
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavigationRail) {
                            PremiumBottomNavigation(
                                items = navItems,
                                selectedKey = currentScreen,
                                onSelect = { viewModel.switchBottomTab(it) }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = if (useNavigationRail) 1080.dp else 840.dp)
                        ) {
                        Crossfade(
                            targetState = currentScreen,
                            animationSpec = tween(durationMillis = transitionDurationMs),
                            label = "dz_screen_crossfade"
                        ) { activeScreen ->
                    when (activeScreen) {
                    BeautizyScreen.HOME -> HomeScreen(
                        strings = strings,
                        userPrefs = userPrefs,
                        favorites = effectiveFavorites,
                        onOpenWilayaPicker = { viewModel.navigateTo(BeautizyScreen.WILAYA_COMMUNE_PICKER) },
                        onSearchTriggered = {
                            viewModel.updateSearchQuery(it)
                            viewModel.switchBottomTab(BeautizyScreen.EXPLORE)
                        },
                        onSelectCategory = { viewModel.selectCategory(it) },
                        onOpenEstablishment = { viewModel.openEstablishmentDetail(it) },
                        onOpenProfessional = { viewModel.openProfessionalDetail(it) },
                        onOpenGallery = { viewModel.openPhotoGallery(it) },
                        onToggleFavorite = { id, type -> viewModel.toggleFavorite(id, type) },
                        onSwitchRole = { viewModel.setActiveRole(it) },
                        onOpenOnboarding = { viewModel.openOnboarding() },
                        cartCount = cartCount,
                        onOpenFavorites = { viewModel.navigateTo(BeautizyScreen.FAVORITES) },
                        onOpenCart = { viewModel.navigateTo(BeautizyScreen.CART_CHECKOUT) },
                        onOpenProductCategory = { catId ->
                            viewModel.selectProductCategory(catId)
                            viewModel.switchBottomTab(BeautizyScreen.MARKETPLACE)
                        },
                        onOpenProductDetail = { prodId -> viewModel.openProductDetail(prodId) },
                        onQuickAddProductToCart = { prodId -> viewModel.addToCart(prodId) },
                        onOpenServerSalons = if (testServerState?.isActive == true) {
                            { viewModel.openServerSalons() }
                        } else null,
                        onOpenBeautyMap = { viewModel.openBeautyMap() }
                    )

                    BeautizyScreen.EXPLORE -> ExploreScreen(
                        strings = strings,
                        searchQuery = searchQuery,
                        selectedCategoryId = selectedCategoryId,
                        selectedWilayaCode = userPrefs.selectedWilayaCode,
                        favorites = effectiveFavorites,
                        onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                        onSelectCategory = { viewModel.selectCategory(it) },
                        onOpenEstablishment = { viewModel.openEstablishmentDetail(it) },
                        onToggleFavorite = { id, type -> viewModel.toggleFavorite(id, type) },
                        onOpenWilayaPicker = { viewModel.navigateTo(BeautizyScreen.WILAYA_COMMUNE_PICKER) }
                    )

                    BeautizyScreen.WILAYA_COMMUNE_PICKER -> WilayaCommunePickerScreen(
                        strings = strings,
                        currentWilayaCode = userPrefs.selectedWilayaCode,
                        currentCommuneCode = userPrefs.selectedCommuneCode,
                        onConfirmSelection = { wCode, cCode ->
                            viewModel.setWilayaAndCommune(wCode, cCode)
                            viewModel.navigateBack()
                        }
                    )

                    BeautizyScreen.ESTABLISHMENT_DETAIL -> {
                        val est = viewModel.resolveEstablishment(selectedEstablishmentId)
                        // The salon's own first service; none means there is nothing to book directly.
                        val defaultServiceId = SalonOffer.services(est.id, customProServices).firstOrNull()?.id
                        EstablishmentDetailScreen(
                            establishment = est,
                            customProServices = customProServices,
                            // The local photo gallery belongs to the salon this professional owns only.
                            proGallery = if (est.id == userPrefs.ownedEstablishmentId) proGallery else emptyList(),
                            strings = strings,
                            isFavorite = favoriteSalonIds.contains(est.id),
                            onToggleFavorite = { viewModel.toggleFavorite(est.id, "ESTABLISHMENT") },
                            onSelectServiceForBooking = { srvId ->
                                viewModel.startBookingForService(est.id, srvId)
                            },
                            onOpenProfessional = { viewModel.openProfessionalDetail(it) },
                            onOpenFullGallery = { viewModel.openPhotoGallery(est.id) },
                            onDirectBook = defaultServiceId?.let { srvId ->
                                { viewModel.startBookingForService(est.id, srvId) }
                            },
                            showContactDetails = CustomerAccessPolicy.canSeeEstablishmentDetails(userPrefs),
                            onRequestAccount = openRegister,
                            onSignIn = openSignIn
                        )
                    }

                    BeautizyScreen.PRO_PROFILE_DETAIL -> {
                        val pro = BeautizyCatalog.professionals.find { it.id == selectedProfessionalId }
                        if (pro == null) {
                            // Unknown professional: go back rather than show someone else's profile.
                            LaunchedEffect(selectedProfessionalId) { viewModel.navigateBack() }
                        } else {
                            ProfessionalProfileScreen(
                                professional = pro,
                                strings = strings,
                                onBookWithPro = { estId ->
                                    val srv = SalonOffer.services(estId, customProServices).firstOrNull()
                                    if (srv != null) {
                                        viewModel.startBookingForService(estId, srv.id, pro.id)
                                    } else {
                                        viewModel.openEstablishmentDetail(estId)
                                    }
                                }
                            )
                        }
                    }

                    BeautizyScreen.PHOTO_GALLERY -> PhotoGalleryScreen(
                        strings = strings,
                        proGallery = if (selectedEstablishmentId == userPrefs.ownedEstablishmentId) proGallery else emptyList()
                    )

                    BeautizyScreen.BOOKING_WIZARD -> {
                        val est = viewModel.resolveEstablishment(selectedEstablishmentId)
                        BookingWizardScreen(
                            establishment = est,
                            initialServiceId = selectedServiceIdForBooking,
                            initialProId = selectedProfessionalId,
                            strings = strings,
                            customProServices = customProServices,
                            onBookingConfirmed = { srv, establishment, pro, date, time, notes ->
                                viewModel.confirmBooking(srv, establishment, pro, date, time, notes)
                            },
                            onBookingConfirmedWithPromo = { srv, establishment, pro, date, time, notes, finalPrice, promo ->
                                viewModel.confirmBooking(srv, establishment, pro, date, time, notes, finalPrice, promo)
                            },
                            onNavigateToAppointments = {
                                viewModel.switchBottomTab(BeautizyScreen.APPOINTMENTS)
                            }
                        )
                    }

                    BeautizyScreen.APPOINTMENTS -> AppointmentsHistoryScreen(
                        appointments = appointments,
                        strings = strings,
                        onCancelAppointment = { viewModel.cancelAppointment(it) },
                        onRescheduleAppointment = { id, newDate, newTime, newNotes ->
                            viewModel.rescheduleAppointment(id, newDate, newTime, newNotes)
                        },
                        onRebookAppointment = { appt ->
                            viewModel.startBookingForService(appt.establishmentId, appt.serviceId)
                        },
                        onOpenServerRequests = if (testServerState?.isActive == true) {
                            { viewModel.openMyRequests() }
                        } else null
                    )

                    BeautizyScreen.MARKETPLACE -> MarketplaceScreen(
                        strings = strings,
                        selectedCategoryId = selectedProductCategoryId,
                        merchantProducts = merchantProducts,
                        cartItems = cartItems,
                        favorites = favorites,
                        onSelectCategory = { viewModel.selectProductCategory(it) },
                        onOpenProductDetail = { viewModel.openProductDetail(it) },
                        onAddToCart = { viewModel.addToCart(it) },
                        onToggleFavorite = { viewModel.toggleFavorite(it, "PRODUCT") },
                        onOpenCart = { viewModel.navigateTo(BeautizyScreen.CART_CHECKOUT) }
                    )

                    BeautizyScreen.PRODUCT_DETAIL -> {
                        val merchantProd = merchantProducts.find { it.productId == selectedProductId }
                        val catalogProd = BeautizyCatalog.marketplaceProducts.find { it.id == selectedProductId }
                        val resolvedProduct = catalogProd ?: if (merchantProd != null) {
                            BeautyProduct(
                                id = merchantProd.productId,
                                categoryId = merchantProd.categoryId,
                                brandFr = merchantProd.brand,
                                brandAr = merchantProd.brand,
                                brandEn = merchantProd.brand,
                                nameFr = merchantProd.nameFr,
                                nameAr = merchantProd.nameAr,
                                nameEn = merchantProd.nameEn,
                                descriptionFr = "Produit vendu par une boutique partenaire en Algérie.",
                                descriptionAr = "منتج يبيعه متجر شريك في الجزائر.",
                                descriptionEn = "Sold by a partner shop in Algeria.",
                                originFr = "Algérie • Stock local",
                                originAr = "الجزائر • مخزون محلي",
                                originEn = "Algeria • Local Stock",
                                volumeLabel = merchantProd.sku,
                                priceDzd = merchantProd.salePriceDzd,
                                rating = 4.9,
                                stockCount = merchantProd.stockQuantity,
                                imageRes = BeautizyCatalog.resolveDrawable(merchantProd.drawableKey),
                                isDemoRecord = merchantProd.isDemoRecord
                            )
                        } else {
                            BeautizyCatalog.marketplaceProducts.first()
                        }
                        ProductDetailScreen(
                            product = resolvedProduct,
                            liveStock = merchantProd?.stockQuantity ?: resolvedProduct.stockCount,
                            livePrice = merchantProd?.salePriceDzd ?: resolvedProduct.priceDzd,
                            strings = strings,
                            onAddToCart = { viewModel.addToCart(resolvedProduct.id) },
                            onOpenCart = { viewModel.navigateTo(BeautizyScreen.CART_CHECKOUT) },
                            isFavorite = favorites.any { it.itemId == resolvedProduct.id },
                            onToggleFavorite = { viewModel.toggleFavorite(resolvedProduct.id, "PRODUCT") },
                            onAddToCartWithQuantity = { qty ->
                                val currentQty = cartItems.find { it.productId == resolvedProduct.id }?.quantity ?: 0
                                viewModel.updateCartQuantity(resolvedProduct.id, currentQty + qty)
                            },
                            onOpenRelatedProduct = { relId -> viewModel.openProductDetail(relId) }
                        )
                    }

                    BeautizyScreen.CART_CHECKOUT -> CartCheckoutScreen(
                        cartItems = cartItems,
                        merchantProducts = merchantProducts,
                        orders = customerOrders,
                        selectedWilayaCode = userPrefs.selectedWilayaCode,
                        selectedCommuneName = strings.pick(currentCommune.nameFr, currentCommune.nameAr, currentCommune.nameEn),
                        strings = strings,
                        onUpdateQuantity = { prodId, qty -> viewModel.updateCartQuantity(prodId, qty) },
                        onPlaceOrder = { wCode, wFr, wAr, communeName, subtotal, fee, total ->
                            viewModel.checkoutCartOrder(wCode, wFr, wAr, communeName, subtotal, fee, total)
                        },
                        onPlaceOrderWithPromo = { wCode, wFr, wAr, communeName, subtotal, fee, total, discount, deliveryMode ->
                            viewModel.checkoutCartOrder(wCode, wFr, wAr, communeName, subtotal, fee, total, discount, deliveryMode)
                        }
                    )

                    BeautizyScreen.FAVORITES -> FavoritesScreen(
                        favorites = effectiveFavorites,
                        strings = strings,
                        onOpenEstablishment = { viewModel.openEstablishmentDetail(it) },
                        onOpenProduct = { viewModel.openProductDetail(it) },
                        onRemoveFavorite = { id, type -> viewModel.toggleFavorite(id, type) },
                        establishments = firestoreEstablishments,
                        showContactDetails = CustomerAccessPolicy.canSeeEstablishmentContacts(userPrefs)
                    )

                    BeautizyScreen.NOTIFICATIONS -> NotificationsScreen(
                        notifications = notifications,
                        strings = strings,
                        onMarkAllRead = { viewModel.markAllNotificationsRead() }
                    )

                    BeautizyScreen.PROFILE_SETTINGS -> ProfileSettingsScreen(
                        userPrefs = userPrefs.copy(isDarkTheme = dzUiPrefs.effectiveDarkTheme),
                        strings = strings,
                        favoritesCount = effectiveFavorites.size,
                        syncOutboxCount = syncOutboxItems.size,
                        lastBackupPreview = latestBackupPreview,
                        onLanguageChange = { viewModel.setLanguage(it) },
                        onThemeChange = { viewModel.setDarkTheme(it) },
                        onOfflineModeChange = { viewModel.setOfflineDemoMode(it) },
                        onRoleChange = { viewModel.setActiveRole(it) },
                        onOpenAuthAccount = { viewModel.navigateTo(BeautizyScreen.AUTH_ACCOUNT) },
                        onOpenFavorites = { viewModel.navigateTo(BeautizyScreen.FAVORITES) },
                        onOpenWilayaPicker = { viewModel.navigateTo(BeautizyScreen.WILAYA_COMMUNE_PICKER) },
                        onOpenProDashboard = { viewModel.setActiveRole("PROFESSIONAL") },
                        onOpenMerchantDashboard = { viewModel.setActiveRole("MERCHANT") },
                        onOpenAdminModeration = { viewModel.setActiveRole("ADMIN") },
                        onOpenOnboarding = { viewModel.openOnboarding() },
                        onCreateBackup = { isPreMigration -> viewModel.createLocalJsonBackup(isPreMigration) },
                        onRestoreBackup = { rawJson, strategy, confirmed ->
                            viewModel.restoreFromBackupJson(rawJson, strategy, confirmed)
                        },
                        onDismissBackupPreview = { viewModel.dismissBackupPreview() },
                        onTriggerSyncCheck = { viewModel.triggerSyncStatusCheck() },
                        dzUiPrefs = dzUiPrefs,
                        detectedAutoRenderTier = viewModel.detectedAutoRenderTier,
                        onDzThemePresetChange = { viewModel.setDzThemePreset(it) },
                        onDzRenderTierChange = { viewModel.setDzRenderTier(it) },
                        onResetDzRenderTierAuto = { viewModel.resetDzRenderTierToAuto() },
                        appointmentsCount = appointments.size,
                        ordersCount = customerOrders.size,
                        cartCount = cartCount,
                        onOpenAppointments = { viewModel.switchBottomTab(BeautizyScreen.APPOINTMENTS) },
                        onOpenCart = { viewModel.navigateTo(BeautizyScreen.CART_CHECKOUT) },
                        onOpenAiAssistant = { viewModel.openAiAssistant() },
                        onOpenFirestoreSalons = { viewModel.openFirestoreSalons() },
                        firestoreAppointmentsState = firestoreAppointmentsState,
                        firebaseUserEmail = currentFirebaseEmail,
                        onFirebaseGoogleSignIn = {
                            viewModel.signInWithGoogle(
                                context = context,
                                onSuccess = {
                                    viewModel.showFeedback(
                                        strings.pick("Connecté avec Google", "تم تسجيل الدخول بجوجل", "Signed in with Google")
                                    )
                                },
                                onError = { err -> viewModel.showFeedback(err) }
                            )
                        },
                        onCancelFirestoreAppointment = { apptId ->
                            viewModel.cancelFirestoreAppointment(apptId)
                        },
                        onRebookFirestoreAppointment = { appt ->
                            viewModel.rebookFromFirestoreAppointment(appt)
                        },
                        firestoreFavoritesState = firestoreFavoritesState,
                        onRemoveFirestoreFavorite = { estId ->
                            viewModel.removeFirestoreFavorite(estId)
                        },
                        onOpenFirestoreFavoriteSalon = { estId ->
                            viewModel.openEstablishmentDetail(estId)
                        },
                        onOpenProApplication = { viewModel.openProApplication() },
                        testServerState = testServerState,
                        onSaveTestServer = { viewModel.saveTestServerAddress(it) },
                        onClearTestServer = { viewModel.clearTestServer() },
                        onOpenTestServerAccount = { viewModel.navigateTo(BeautizyScreen.AUTH_ACCOUNT) }
                    )

                    BeautizyScreen.AUTH_ACCOUNT -> AuthAccountScreen(
                        userPrefs = userPrefs,
                        strings = strings,
                        startInSignInMode = authStartsInSignIn,
                        onSaveAccount = { name, phone, email -> viewModel.saveUserAccount(name, phone, email) },
                        onLogout = { viewModel.logoutUser(context) },
                        onGoogleSignIn = {
                            viewModel.signInWithGoogle(
                                context = context,
                                onSuccess = { viewModel.switchBottomTab(BeautizyScreen.PROFILE_SETTINGS) },
                                onError = { err -> viewModel.showFeedback(err) }
                            )
                        },
                        testServerActive = testServerState?.isActive == true,
                        onRegisterOnServer = { name, phone, email, password ->
                            viewModel.registerOnTestServer(name, phone, email, password) {
                                viewModel.switchBottomTab(BeautizyScreen.PROFILE_SETTINGS)
                                celebrationName = firstNameOf(name)
                                celebration = "signup"
                            }
                        },
                        onRegistered = { name ->
                            celebrationName = firstNameOf(name)
                            celebration = "signup"
                        },
                        onSignInOnServer = { email, password ->
                            viewModel.signInOnTestServer(email, password) {
                                viewModel.switchBottomTab(BeautizyScreen.PROFILE_SETTINGS)
                            }
                        }
                    )

                    BeautizyScreen.PRO_DASHBOARD -> ProDashboardScreen(
                        strings = strings,
                        appointments = salonAppointments,
                        customServices = customProServices.filter { it.establishmentId == userPrefs.ownedEstablishmentId },
                        proProfile = proProfile,
                        proTeam = proTeamMembers,
                        proGallery = proGallery,
                        proClients = proClients,
                        selectedWilayaCode = userPrefs.selectedWilayaCode,
                        onSaveProProfile = { viewModel.saveProProfile(it) },
                        onAddService = { nFr, nAr, price, dur ->
                            viewModel.addCustomProService(nFr, nAr, price, dur)
                        },
                        onToggleServiceAvailability = { viewModel.toggleCustomProServiceAvailability(it) },
                        onUpdateServicePrice = { srv, newPrice -> viewModel.updateCustomProServicePrice(srv, newPrice) },
                        onDeleteService = { viewModel.deleteCustomProService(it) },
                        onCompleteAppointment = { viewModel.completeAppointment(it) },
                        onCancelAppointment = { viewModel.cancelAppointment(it) },
                        onRescheduleAppointment = { id, d, t, n -> viewModel.rescheduleAppointment(id, d, t, n) },
                        onRebookAppointment = { appt ->
                            viewModel.startBookingForService(appt.establishmentId, appt.serviceId)
                        },
                        onAddClient = { name, phone, notes -> viewModel.addProClient(name, phone, notes) },
                        onLogClientVisit = { id, amt -> viewModel.logProClientVisit(id, amt) },
                        onAddTeamMember = { name, role, phone, spec ->
                            viewModel.addProTeamMember(name, role, phone, spec)
                        },
                        onToggleTeamAvailability = { viewModel.toggleProTeamAvailability(it) },
                        onDeleteTeamMember = { viewModel.deleteProTeamMember(it) },
                        onAddGalleryPhoto = { cFr, cAr, tag, key ->
                            viewModel.addProGalleryPhoto(cFr, cAr, tag, key)
                        },
                        onDeleteGalleryPhoto = { viewModel.deleteProGalleryPhoto(it) },
                        onRegisterEstablishment = { nFr, nAr, owner, phone ->
                            viewModel.registerNewProEstablishment(
                                nameFr = nFr,
                                nameAr = nAr,
                                ownerName = owner,
                                phone = phone,
                                wilaya = currentWilaya,
                                commune = currentCommune
                            )
                        },
                        onOpenMerchantSpace = if (
                            userPrefs.authorizedRolesCsv
                                .split(",")
                                .any { it.trim().equals("MERCHANT", ignoreCase = true) }
                        ) {
                            {
                                viewModel.setActiveRole("MERCHANT")
                            }
                        } else null,
                        onAddRealGalleryPhoto = { uri, cFr, cAr, tag ->
                            viewModel.addProGalleryPhotoFromUri(uri, cFr, cAr, tag)
                        },
                        newCameraUri = { viewModel.newCameraPhotoUri() },
                        serverStatusBanner = publishBanner
                    )

                    BeautizyScreen.MERCHANT_DASHBOARD -> MerchantSpaceScreen(
                        strings = strings,
                        products = shopProducts,
                        orders = shopOrders,
                        suppliers = suppliers,
                        transactions = merchantTransactions,
                        selectedWilayaCode = userPrefs.selectedWilayaCode,
                        lastExportedReport = lastExportedReport,
                        onRecordPosSale = { basket, name, phone, discount ->
                            viewModel.recordPosSale(basket, name, phone, discount)
                        },
                        onAddProduct = { nFr, nAr, brand, sup, cost, sale, qty ->
                            viewModel.addMerchantProduct(nFr, nAr, brand, sup, cost, sale, qty)
                        },
                        onAdjustStock = { prod, delta -> viewModel.adjustProductStock(prod, delta) },
                        onUpdateProductPrice = { id, price -> viewModel.updateMerchantProductPrice(id, price) },
                        onUpdateOrderStatus = { id, status -> viewModel.updateOrderStatus(id, status) },
                        onAddSupplier = { name, phone, wCode, spec, bal ->
                            viewModel.addSupplier(name, phone, wCode, spec, bal)
                        },
                        onPaySupplier = { sup, amt -> viewModel.paySupplier(sup, amt) },
                        onAddTransaction = { type, cat, desc, amt ->
                            viewModel.addMerchantFinancialTransaction(type, cat, desc, amt)
                        },
                        onExportReport = { fmt -> viewModel.exportMerchantReport(fmt) },
                        onDismissExportPreview = { viewModel.dismissExportPreview() },
                        shopName = ownShopName,
                        serverStatusBanner = publishBanner
                    )

                    BeautizyScreen.ADMIN_MODERATION -> AdminModerationScreen(
                        establishments = moderationList,
                        adminUsers = adminUsers,
                        adminCategories = adminCategories,
                        adminAuditLogs = adminAuditLogs,
                        orders = orders,
                        strings = strings,
                        onUpdateEstablishmentStatus = { id, name, wCode, status, note ->
                            viewModel.updateEstablishmentModeration(id, name, wCode, status, note)
                        },
                        onToggleUserStatus = { viewModel.adminToggleUserStatus(it) },
                        onToggleUserVerified = { viewModel.adminToggleUserVerified(it) },
                        onAddCategory = { fr, ar, en -> viewModel.adminAddCategory(fr, ar, en) },
                        onToggleCategory = { viewModel.adminToggleCategory(it) },
                        proApplications = adminProApplications,
                        onDecideProApplication = if (isServerAdmin) {
                            { uid, approve, reason -> viewModel.decideProApplication(uid, approve, reason) }
                        } else {
                            null
                        }
                    )

                    BeautizyScreen.AI_BEAUTY_ASSISTANT -> AiBeautyAssistantScreen(
                        strings = strings
                    )

                    BeautizyScreen.FIRESTORE_SALONS -> FirestoreSalonsScreen(
                        strings = strings,
                        onOpenEstablishment = { viewModel.openEstablishmentDetail(it) },
                        establishmentsOverride = firestoreEstablishments,
                        searchQuery = firestoreSearchQuery,
                        onSearchQueryChange = { viewModel.updateFirestoreSearchQuery(it) },
                        selectedWilayaCode = selectedFirestoreWilayaCode,
                        onWilayaSelected = { viewModel.selectFirestoreWilaya(it) },
                        selectedCategoryId = selectedFirestoreCategoryId,
                        onCategorySelected = { viewModel.selectFirestoreCategory(it) },
                        onResetFilters = { viewModel.resetFirestoreFilters() },
                        favoriteSalonIds = favoriteSalonIds,
                        onToggleFavorite = { est -> viewModel.toggleEstablishmentFavorite(est) }
                    )

                    BeautizyScreen.PRO_APPLICATION -> ProApplicationScreen(
                        strings = strings,
                        state = proApplicationState,
                        isSignedInWithGoogle = !currentFirebaseUidForPro.isNullOrBlank(),
                        serverAvailable = viewModel.proApplicationServerAvailable,
                        sending = proApplicationSending,
                        serverError = proApplicationServerError,
                        defaultWilayaCode = userPrefs.selectedWilayaCode,
                        defaultContactName = if (CustomerAccessPolicy.isGuest(userPrefs)) "" else userPrefs.userFullName,
                        onSubmit = { viewModel.submitProApplication(it) },
                        onSignInWithGoogle = {
                            viewModel.signInWithGoogle(
                                context = context,
                                onSuccess = {
                                    viewModel.showFeedback(
                                        strings.pick("Connecté avec Google", "تم تسجيل الدخول بجوجل", "Signed in with Google")
                                    )
                                },
                                onError = { err -> viewModel.showFeedback(err) }
                            )
                        },
                        onDiscardSavedOnPhone = { viewModel.discardProApplicationSavedOnPhone() },
                        usesAccountSignIn = testServerState?.isActive == true,
                        onOpenAccount = { viewModel.navigateTo(BeautizyScreen.AUTH_ACCOUNT) }
                    )

                    BeautizyScreen.TEST_SERVER_SALONS -> ServerSalonsScreen(
                        strings = strings,
                        signedIn = testServerState?.user != null,
                        loading = serverSalons.loading,
                        failed = serverSalons.failed,
                        salons = serverSalons.salons,
                        onRefresh = { viewModel.refreshServerSalons() },
                        onOpenSalon = { viewModel.openServerSalon(it) },
                        onOpenAccount = { viewModel.navigateTo(BeautizyScreen.AUTH_ACCOUNT) },
                        hasMore = serverSalons.hasMore,
                        loadingMore = serverSalons.loadingMore,
                        onLoadMore = { viewModel.loadMoreServerSalons() }
                    )

                    BeautizyScreen.BEAUTY_MAP -> BeautyMapScreen(
                        state = beautyMap,
                        strings = strings,
                        canSeeContacts = CustomerAccessPolicy.canSeeEstablishmentContacts(userPrefs),
                        onFilterChange = { viewModel.setMapFilter(it) },
                        onSatelliteChange = { viewModel.setMapSatellite(it) },
                        onShowListChange = { viewModel.setMapShowList(it) },
                        onSelect = { viewModel.selectMapPlace(it) },
                        onLocating = { viewModel.setMapLocating(it) },
                        onPosition = { lat, lon -> viewModel.setMapUserPosition(lat, lon) },
                        onClearNearMe = { viewModel.clearMapNearMe() },
                        onRefresh = { viewModel.refreshBeautyMap() },
                        onOpenDetail = { viewModel.openMapPlaceDetail(it) },
                        onFeedback = { viewModel.showFeedback(it) },
                        offerFor = { place ->
                            PlaceCardOffer(
                                canSeeDetails = CustomerAccessPolicy.canSeeEstablishmentDetails(userPrefs),
                                serverSignedIn = testServerState?.user != null,
                                demoServices = place.catalogEstablishmentId
                                    ?.let { SalonOffer.services(it, customProServices) }
                                    .orEmpty(),
                                salonOffer = mapSalonOffer,
                                contact = viewModel.customerContact(),
                                sending = requestSending,
                                onRegister = openRegister,
                                onSignIn = openSignIn,
                                onBookDemoService = { estId, srvId -> viewModel.startBookingForService(estId, srvId) },
                                onSendBooking = { request, onSent -> viewModel.sendServerBooking(request, onSent) },
                                onSendOrder = { request, onSent -> viewModel.sendServerOrder(request, onSent) },
                                onOpenMyRequests = { viewModel.openMyRequests() },
                                onRetryOffer = { viewModel.retryMapSalonOffer() },
                                sendError = requestError,
                                onClearSendError = { viewModel.clearRequestError() },
                                loadSlots = { salonId, day, serviceKey -> viewModel.loadFreeSlots(salonId, day, serviceKey) }
                            )
                        }
                    )

                    BeautizyScreen.TEST_SERVER_SALON_DETAIL -> {
                        val detail = serverSalonDetail
                        if (detail == null) {
                            Unit
                        } else {
                            ServerSalonDetailScreen(
                                strings = strings,
                                salon = detail.salon,
                                loading = detail.loading,
                                failed = detail.failed,
                                catalog = detail.catalog,
                                photoUrl = { photo, thumb -> viewModel.serverPhotoUrl(photo, thumb) },
                                loadPicture = { url -> viewModel.loadServerPicture(url) },
                                onRetry = { viewModel.openServerSalon(detail.salon) },
                                contact = viewModel.customerContact(),
                                sending = requestSending,
                                onSendBooking = { request, onSent -> viewModel.sendServerBooking(request, onSent) },
                                onSendOrder = { request, onSent -> viewModel.sendServerOrder(request, onSent) },
                                onOpenMyRequests = { viewModel.openMyRequests() },
                                sendError = requestError,
                                onClearSendError = { viewModel.clearRequestError() },
                                loadSlots = { salonId, day, serviceKey -> viewModel.loadFreeSlots(salonId, day, serviceKey) }
                            )
                        }
                    }

                    BeautizyScreen.MY_SALON_REQUESTS -> SalonRequestsScreen(
                        strings = strings,
                        asOwner = false,
                        state = myRequests,
                        onRefresh = { viewModel.refreshMyRequests() },
                        onOpenAccount = openSignIn,
                        onBookingStatus = { b, st -> viewModel.setBookingStatus(b, st, asOwner = false) },
                        onOrderStatus = { o, st -> viewModel.setOrderStatus(o, st, asOwner = false) },
                        onOpenLoyalty = { viewModel.openMyLoyaltyCards() },
                        onOpenMap = { viewModel.openBeautyMap() }
                    )

                    BeautizyScreen.RECEIVED_SALON_REQUESTS -> SalonRequestsScreen(
                        strings = strings,
                        asOwner = true,
                        state = receivedRequests,
                        onRefresh = { viewModel.refreshReceivedRequests() },
                        onOpenAccount = openSignIn,
                        onBookingStatus = { b, st -> viewModel.setBookingStatus(b, st, asOwner = true) },
                        onOrderStatus = { o, st -> viewModel.setOrderStatus(o, st, asOwner = true) },
                        bookingSettings = bookingSettings,
                        onSaveBookingSettings = { viewModel.saveBookingSettings(it) }
                    )

                    BeautizyScreen.MY_LOYALTY_CARDS -> MyLoyaltyCardsScreen(
                        strings = strings,
                        state = myLoyaltyCards,
                        onRefresh = { viewModel.refreshMyLoyaltyCards() },
                        onOpenAccount = openSignIn
                    )

                    BeautizyScreen.SALON_LOYALTY -> SalonLoyaltyScreen(
                        strings = strings,
                        kind = salonLoyalty.kind,
                        state = salonLoyalty,
                        onRefresh = { viewModel.refreshSalonLoyalty() },
                        onOpenAccount = openSignIn,
                        onSave = { viewModel.saveLoyaltySettings(it) },
                        onRedeem = { viewModel.redeemLoyaltyReward(it) }
                    )

                    BeautizyScreen.ONBOARDING -> Unit
                }
                }
                }
                    }
                }
            }
        }
            }
        }
      }
    }
}
