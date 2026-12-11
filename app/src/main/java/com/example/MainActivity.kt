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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AlgeriaGeoData
import com.example.data.BeautizyCatalog
import com.example.data.BeautyProduct
import com.example.ui.components.VeroTopBar
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumBottomNavigation
import com.example.ui.factory.PremiumNavItem
import com.example.ui.factory.PremiumNavigationRail
import com.example.ui.screens.AdminModerationScreen
import com.example.ui.screens.AiBeautyAssistantScreen
import com.example.ui.screens.AppointmentsHistoryScreen
import com.example.ui.screens.AuthAccountScreen
import com.example.ui.screens.BeautizyGoldenIntroScreen
import com.example.ui.screens.BookingWizardScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.EstablishmentDetailScreen
import com.example.ui.screens.ExploreScreen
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

private fun isRunningUnderRobolectric(): Boolean {
    return Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
}

@Composable
fun BeautizyAppRoot(
    viewModel: BeautizyViewModel = viewModel(),
    showIntroOnLaunch: Boolean = !isRunningUnderRobolectric()
) {
    var showGoldenIntro by rememberSaveable { mutableStateOf(showIntroOnLaunch) }
    val context = LocalContext.current
    val userPrefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val dzUiPrefs by viewModel.dzUiPrefs.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val appointments by viewModel.appointments.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val customProServices by viewModel.customProServices.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    // V2 Persistent Flows
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    // Customer order history must never receive the global local-order stream.
    val customerOrders = remember(orders, userPrefs.userPhone) {
        val activePhone = userPrefs.userPhone.filter { it.isDigit() }
        if (activePhone.isEmpty()) emptyList()
        else orders.filter { order ->
            val orderPhone = order.customerPhone.filter { it.isDigit() }
            orderPhone.isNotEmpty() && orderPhone == activePhone
        }
    }
    val merchantProducts by viewModel.merchantProducts.collectAsStateWithLifecycle()
    val proGallery by viewModel.proGallery.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val selectedEstablishmentId by viewModel.selectedEstablishmentId.collectAsStateWithLifecycle()
    val selectedProfessionalId by viewModel.selectedProfessionalId.collectAsStateWithLifecycle()
    val firestoreEstablishments by viewModel.filteredFirestoreEstablishments.collectAsStateWithLifecycle()
    val favoriteSalonIds by viewModel.favoriteSalonIds.collectAsStateWithLifecycle()
    val effectiveFavorites by viewModel.effectiveFavorites.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val isArabic = userPrefs.languageCode == "ar"
    val strings = remember(userPrefs.languageCode) {
        AppStrings.forLang(userPrefs.languageCode)
    }
    val currentWilaya = remember(userPrefs.selectedWilayaCode) {
        AlgeriaGeoData.getWilayaByCode(userPrefs.selectedWilayaCode)
    }
    val communes = remember(userPrefs.selectedWilayaCode) {
        AlgeriaGeoData.getCommunesForWilaya(userPrefs.selectedWilayaCode)
    }
    val currentCommune = remember(communes, userPrefs.selectedCommuneCode) {
        communes.find { it.code == userPrefs.selectedCommuneCode } ?: communes.first()
    }
    val unreadNotifs = remember(notifications) { notifications.count { !it.isRead } }
    val cartCount = remember(cartItems) { cartItems.sumOf { it.quantity } }

    val topLevelTabs = remember {
        setOf(
            BeautizyScreen.HOME,
            BeautizyScreen.EXPLORE,
            BeautizyScreen.APPOINTMENTS,
            BeautizyScreen.MARKETPLACE,
            BeautizyScreen.PROFILE_SETTINGS
        )
    }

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
                durationMillis = when (dzUiPrefs.renderTier) {
                    DzRenderTier.LITE -> 120
                    DzRenderTier.BALANCED -> 220
                    DzRenderTier.REALISTIC -> 260
                }
            ),
            label = "beautizy_golden_intro_crossfade"
        ) { isShowingIntro ->
            if (isShowingIntro) {
                BeautizyGoldenIntroScreen(
                    renderTier = dzUiPrefs.renderTier,
                    onIntroComplete = { showGoldenIntro = false }
                )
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
                            onFinishOnboarding = { viewModel.completeOnboarding() }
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
            BeautizyScreen.AI_BEAUTY_ASSISTANT -> strings.pick("Concierge Beauty AI", "مستشار الجمال الذكي", "Beauty AI Concierge")
            BeautizyScreen.FIRESTORE_SALONS -> strings.pick("Salons Cloud (Firestore)", "الصالونات السحابية", "Cloud Salons (Firestore)")
            BeautizyScreen.ONBOARDING -> strings.appName
        }

        val topBarSubtitle = if (currentScreen == BeautizyScreen.HOME || currentScreen == BeautizyScreen.EXPLORE) {
            val wilayaTitle = strings.pick(currentWilaya.nameFr, currentWilaya.nameAr, currentWilaya.nameEn)
            val communeTitle = strings.pick(currentCommune.nameFr, currentCommune.nameAr, currentCommune.nameEn)
            "${currentWilaya.codeStr} - $wilayaTitle • $communeTitle"
        } else null

        // Fast adaptive navigation: keep screen changes responsive on mid-range devices
        // while retaining a slightly richer transition on capable hardware.
        val transitionDurationMs = when (dzUiPrefs.renderTier) {
            DzRenderTier.LITE -> 0
            DzRenderTier.BALANCED -> 120
            DzRenderTier.REALISTIC -> 180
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
                        onQuickAddProductToCart = { prodId -> viewModel.addToCart(prodId) }
                    )

                    BeautizyScreen.EXPLORE -> {
                        val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
                        val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
                        ExploreScreen(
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
                    }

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
                        val defaultServiceId = BeautizyCatalog.services.firstOrNull { it.establishmentId == est.id }?.id
                            ?: BeautizyCatalog.services.first().id
                        EstablishmentDetailScreen(
                            establishment = est,
                            customProServices = customProServices,
                            proGallery = proGallery,
                            strings = strings,
                            isFavorite = favoriteSalonIds.contains(est.id),
                            onToggleFavorite = { viewModel.toggleFavorite(est.id, "ESTABLISHMENT") },
                            onSelectServiceForBooking = { srvId ->
                                viewModel.startBookingForService(est.id, srvId)
                            },
                            onOpenProfessional = { viewModel.openProfessionalDetail(it) },
                            onOpenFullGallery = { viewModel.openPhotoGallery(est.id) },
                            onDirectBook = { viewModel.startBookingForService(est.id, defaultServiceId) }
                        )
                    }

                    BeautizyScreen.PRO_PROFILE_DETAIL -> {
                        val pro = remember(selectedProfessionalId) {
                            BeautizyCatalog.professionals.find { it.id == selectedProfessionalId }
                                ?: BeautizyCatalog.professionals.first()
                        }
                        ProfessionalProfileScreen(
                            professional = pro,
                            strings = strings,
                            onBookWithPro = { estId ->
                                val srv = BeautizyCatalog.services.firstOrNull { it.establishmentId == estId }
                                    ?: BeautizyCatalog.services.first()
                                viewModel.startBookingForService(estId, srv.id, pro.id)
                            }
                        )
                    }

                    BeautizyScreen.PHOTO_GALLERY -> PhotoGalleryScreen(
                        strings = strings,
                        proGallery = proGallery
                    )

                    BeautizyScreen.BOOKING_WIZARD -> {
                        val selectedServiceIdForBooking by viewModel.selectedServiceIdForBooking.collectAsStateWithLifecycle()
                        val currentFirebaseUid by viewModel.currentFirebaseUid.collectAsStateWithLifecycle()
                        val est = viewModel.resolveEstablishment(selectedEstablishmentId)
                        BookingWizardScreen(
                            establishment = est,
                            initialServiceId = selectedServiceIdForBooking,
                            initialProId = selectedProfessionalId,
                            strings = strings,
                            isSignedIn = currentFirebaseUid != null,
                            bookingEngine = viewModel.b2BookingEngine,
                            onRequestSignIn = {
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
                            onBookingConfirmed = { booking -> viewModel.recordConfirmedB2Booking(booking) },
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
                        }
                    )

                    BeautizyScreen.MARKETPLACE -> {
                        val selectedProductCategoryId by viewModel.selectedProductCategoryId.collectAsStateWithLifecycle()
                        MarketplaceScreen(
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
                    }

                    BeautizyScreen.PRODUCT_DETAIL -> {
                        val selectedProductId by viewModel.selectedProductId.collectAsStateWithLifecycle()
                        val (merchantProd, resolvedProduct) = remember(selectedProductId, merchantProducts) {
                            val matchedMerchantProduct = merchantProducts.find { it.productId == selectedProductId }
                            val matchedCatalogProduct = BeautizyCatalog.marketplaceProducts.find { it.id == selectedProductId }
                            val product = matchedCatalogProduct ?: if (matchedMerchantProduct != null) {
                                BeautyProduct(
                                    id = matchedMerchantProduct.productId,
                                    categoryId = matchedMerchantProduct.categoryId,
                                    brandFr = matchedMerchantProduct.brand,
                                    brandAr = matchedMerchantProduct.brand,
                                    brandEn = matchedMerchantProduct.brand,
                                    nameFr = matchedMerchantProduct.nameFr,
                                    nameAr = matchedMerchantProduct.nameAr,
                                    nameEn = matchedMerchantProduct.nameEn,
                                    descriptionFr = "Produit géré par l'Espace Commerçant (${matchedMerchantProduct.sku}) — Fournisseur : ${matchedMerchantProduct.supplierName}.",
                                    descriptionAr = "منتج مسير عبر فضاء التاجر (${matchedMerchantProduct.sku}) — المورد: ${matchedMerchantProduct.supplierName}.",
                                    descriptionEn = "Merchant-managed product (${matchedMerchantProduct.sku}) — Supplier: ${matchedMerchantProduct.supplierName}.",
                                    originFr = "Algérie • Stock local",
                                    originAr = "الجزائر • مخزون محلي",
                                    originEn = "Algeria • Local Stock",
                                    volumeLabel = matchedMerchantProduct.sku,
                                    priceDzd = matchedMerchantProduct.salePriceDzd,
                                    rating = 4.9,
                                    stockCount = matchedMerchantProduct.stockQuantity,
                                    imageRes = BeautizyCatalog.resolveDrawable(matchedMerchantProduct.drawableKey),
                                    isDemoRecord = matchedMerchantProduct.isDemoRecord
                                )
                            } else {
                                BeautizyCatalog.marketplaceProducts.first()
                            }
                            matchedMerchantProduct to product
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
                        establishments = firestoreEstablishments
                    )

                    BeautizyScreen.NOTIFICATIONS -> NotificationsScreen(
                        notifications = notifications,
                        strings = strings,
                        onMarkAllRead = { viewModel.markAllNotificationsRead() }
                    )

                    BeautizyScreen.PROFILE_SETTINGS -> {
                        val syncOutboxItems by viewModel.syncOutboxItems.collectAsStateWithLifecycle()
                        val latestBackupPreview by viewModel.latestBackupPreview.collectAsStateWithLifecycle()
                        val firestoreAppointmentsState by viewModel.firestoreAppointmentsState.collectAsStateWithLifecycle()
                        val firestoreFavoritesState by viewModel.firestoreFavoritesState.collectAsStateWithLifecycle()
                        val currentFirebaseEmail by viewModel.currentFirebaseEmail.collectAsStateWithLifecycle()
                        ProfileSettingsScreen(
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
                        ordersCount = orders.size,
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
                        }
                        )
                    }

                    BeautizyScreen.AUTH_ACCOUNT -> AuthAccountScreen(
                        userPrefs = userPrefs,
                        strings = strings,
                        onSaveAccount = { name, phone, email -> viewModel.saveUserAccount(name, phone, email) },
                        onLogout = { viewModel.logoutUser(context) },
                        onGoogleSignIn = {
                            viewModel.signInWithGoogle(
                                context = context,
                                onSuccess = { viewModel.switchBottomTab(BeautizyScreen.PROFILE_SETTINGS) },
                                onError = { err -> viewModel.showFeedback(err) }
                            )
                        }
                    )

                    BeautizyScreen.PRO_DASHBOARD -> {
                        val proProfile by viewModel.proProfile.collectAsStateWithLifecycle()
                        val proTeamMembers by viewModel.proTeamMembers.collectAsStateWithLifecycle()
                        val proClients by viewModel.proClients.collectAsStateWithLifecycle()
                        ProDashboardScreen(
                        strings = strings,
                        appointments = appointments,
                        customServices = customProServices,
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
                        } else null
                        )
                    }

                    BeautizyScreen.MERCHANT_DASHBOARD -> {
                        val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
                        val merchantTransactions by viewModel.merchantTransactions.collectAsStateWithLifecycle()
                        val lastExportedReport by viewModel.lastExportedReport.collectAsStateWithLifecycle()
                        MerchantSpaceScreen(
                        strings = strings,
                        products = merchantProducts,
                        orders = orders,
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
                        onDismissExportPreview = { viewModel.dismissExportPreview() }
                        )
                    }

                    BeautizyScreen.ADMIN_MODERATION -> {
                        val moderationList by viewModel.moderationEstablishments.collectAsStateWithLifecycle()
                        val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
                        val adminCategories by viewModel.adminCategories.collectAsStateWithLifecycle()
                        val adminAuditLogs by viewModel.adminAuditLogs.collectAsStateWithLifecycle()
                        AdminModerationScreen(
                        establishments = moderationList,
                        adminUsers = adminUsers,
                        adminCategories = adminCategories,
                        adminAuditLogs = adminAuditLogs,
                        orders = orders,
                        strings = strings,
                        onUpdateEstablishmentStatus = { id, name, wCode, status, note ->
                            viewModel.updateEstablishmentModeration(id, name, wCode, status, note)
                        },
                        onToggleUserStatus = { user, reason -> viewModel.adminToggleUserStatus(user, reason) },
                        onToggleUserVerified = { user, reason -> viewModel.adminToggleUserVerified(user, reason) },
                        onAddCategory = { fr, ar, en -> viewModel.adminAddCategory(fr, ar, en) },
                        onToggleCategory = { viewModel.adminToggleCategory(it) }
                        )
                    }

                    BeautizyScreen.AI_BEAUTY_ASSISTANT -> AiBeautyAssistantScreen(
                        strings = strings
                    )

                    BeautizyScreen.FIRESTORE_SALONS -> {
                        val firestoreSearchQuery by viewModel.firestoreSearchQuery.collectAsStateWithLifecycle()
                        val selectedFirestoreWilayaCode by viewModel.selectedFirestoreWilayaCode.collectAsStateWithLifecycle()
                        val selectedFirestoreCategoryId by viewModel.selectedFirestoreCategoryId.collectAsStateWithLifecycle()
                        FirestoreSalonsScreen(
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
                    }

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
