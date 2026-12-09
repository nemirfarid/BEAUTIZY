package com.example

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.BeautizyCatalog
import com.example.data.EstablishmentModerationEntity
import com.example.data.MerchantProductEntity
import com.example.data.NotificationEntity
import com.example.data.OrderEntity
import com.example.ui.components.formatDzd
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.factory.PremiumBottomNavigation
import com.example.ui.factory.PremiumNavItem
import com.example.ui.factory.PremiumNavigationRail
import com.example.ui.screens.AdminModerationScreen
import com.example.ui.screens.BookingWizardScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.MerchantSpaceScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import com.example.ui.viewmodel.BeautizyScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DzUltraPremiumProTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    @Config(qualifiers = "w840dp-h900dp")
    fun test01_adaptiveNavigationRailAppearsOnTabletAndNavigates() {
        var selectedScreen by mutableStateOf(BeautizyScreen.HOME)
        val strings = AppStrings.forLang("fr")

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = true,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.REALISTIC
            ) {
                val navItems = listOf(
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
                        badgeCount = 2
                    ),
                    PremiumNavItem(
                        key = BeautizyScreen.PROFILE_SETTINGS,
                        label = strings.navProfile,
                        selectedIcon = Icons.Filled.Person,
                        unselectedIcon = Icons.Outlined.Person,
                        testTag = "bottom_nav_${BeautizyScreen.PROFILE_SETTINGS.name}"
                    )
                )

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            PremiumNavigationRail(
                                items = navItems,
                                selectedKey = selectedScreen,
                                onSelect = { selectedScreen = it }
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                PremiumBottomNavigation(
                                    items = navItems,
                                    selectedKey = selectedScreen,
                                    onSelect = { selectedScreen = it }
                                )
                            }
                        }
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("premium_navigation_rail").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_nav_MARKETPLACE").assertIsDisplayed().performClick()
        assertEquals(BeautizyScreen.MARKETPLACE, selectedScreen)
        composeTestRule.onNodeWithTag("bottom_nav_EXPLORE").performClick()
        assertEquals(BeautizyScreen.EXPLORE, selectedScreen)
    }

    @Test
    fun test02_bookingWizardStepperAndConciergeRecapConfirmFlow() {
        // LOT 2d B2: the wizard books on the professional agenda (in-memory server, fictitious data).
        val est = BeautizyCatalog.establishments.first { it.id == B2FakeServer.EST_A }
        val server = B2FakeServer.standard()
        var confirmedNotes: String? = null
        var navigatedToAppointments = false

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.WARM_LUXE,
                renderTier = DzRenderTier.BALANCED
            ) {
                BookingWizardScreen(
                    establishment = est,
                    initialServiceId = "srv_cut",
                    initialProId = "pro_a1",
                    strings = AppStrings.forLang("fr"),
                    isSignedIn = true,
                    bookingEngine = server.engine(),
                    onRequestSignIn = {},
                    onBookingConfirmed = { confirmedNotes = it.notes },
                    onNavigateToAppointments = { navigatedToAppointments = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("booking_wizard_stepper").assertIsDisplayed()

        composeTestRule.onNodeWithTag("booking_wizard_list")
            .performScrollToNode(hasTestTag("b2_dates_row"))
        composeTestRule.onNodeWithTag("b2_dates_row")
            .performScrollToNode(hasTestTag("b2_date_${B2FakeServer.TOMORROW.iso}"))
        composeTestRule.onNodeWithTag("b2_date_${B2FakeServer.TOMORROW.iso}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("booking_wizard_list")
            .performScrollToNode(hasTestTag("b2_times_row"))
        composeTestRule.onNodeWithTag("b2_times_row").performScrollToNode(hasTestTag("b2_time_09-30"))
        composeTestRule.onNodeWithTag("b2_time_09-30").performClick()

        composeTestRule.onNodeWithTag("booking_wizard_list")
            .performScrollToNode(hasTestTag("booking_notes_input"))
        composeTestRule.onNodeWithTag("booking_notes_input")
            .performTextInput("Soin Oran VIP")

        composeTestRule.onNodeWithTag("booking_wizard_list")
            .performScrollToNode(hasTestTag("booking_wizard_recap_card"))
        composeTestRule.onNodeWithTag("booking_wizard_recap_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("booking_wizard_list")
            .performScrollToNode(hasTestTag("confirm_booking_submit_btn"))
        composeTestRule.onNodeWithTag("confirm_booking_submit_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Soin Oran VIP", confirmedNotes)
        composeTestRule.onNodeWithTag("view_my_bookings_after_confirm_btn")
            .assertIsDisplayed()
            .performClick()
        assertTrue(navigatedToAppointments)
    }

    @Test
    fun test03_merchantStockOrdersAdminFiltersAndNotificationsRtlSupport() {
        val sampleProducts = listOf(
            MerchantProductEntity(
                productId = "u_prod_1",
                sku = "SKU-ELX-01",
                categoryId = "pcat_soins",
                nameFr = "Élixir Barbarie Oran",
                nameAr = "إكسير التين الشوكي",
                nameEn = "Prickly Pear Elixir",
                brand = "Aurès Botanique",
                supplierName = "Atlas Cosmétique",
                costPriceDzd = 1800,
                salePriceDzd = 3200,
                stockQuantity = 2,
                minStockAlert = 5,
                drawableKey = "elixir"
            ),
            MerchantProductEntity(
                productId = "u_prod_2",
                sku = "SKU-BRM-02",
                categoryId = "pcat_parfums",
                nameFr = "Brume Jasmin Alger",
                nameAr = "عطر ياسمين الجزائر",
                nameEn = "Algiers Jasmine Mist",
                brand = "Maison Jasmin",
                supplierName = "Casbah Parfums",
                costPriceDzd = 1500,
                salePriceDzd = 2800,
                stockQuantity = 18,
                minStockAlert = 5,
                drawableKey = "parfum"
            )
        )
        val sampleOrders = listOf(
            OrderEntity(
                id = 11,
                orderCode = "ORD-3101",
                source = "MARKETPLACE",
                customerName = "Amira Benali",
                customerPhone = "+213 551 22 33 44",
                wilayaCode = 31,
                communeName = "Oran",
                itemsSummary = "1x Élixir Barbarie",
                subtotalDzd = 3200,
                discountDzd = 0,
                deliveryFeeDzd = 400,
                totalDzd = 3600,
                paymentMethod = "COD",
                status = "PENDING",
                loyaltyPointsEarned = 36
            )
        )

        var showScreen by mutableStateOf("MERCHANT")
        var lang by mutableStateOf("fr")
        var markedAllRead = false
        var observedDir: LayoutDirection? = null

        val sampleEsts = listOf(
            EstablishmentModerationEntity(
                establishmentId = "est_pending_1",
                nameFr = "Institut Sahara Or",
                nameAr = "معهد صحارى جولد",
                ownerName = "Meriem K.",
                phone = "+213 550 11 22 33",
                wilayaCode = 31,
                communeNameFr = "Bir El Djir",
                communeNameAr = "بئر الجير",
                status = "PENDING",
                submittedAt = "2025-11-30"
            )
        )

        val sampleNotifs = listOf(
            NotificationEntity(
                id = 1,
                titleFr = "Rendez-vous confirmé",
                titleAr = "تم تأكيد الموعد",
                messageFr = "Votre rituel spa à Oran est prêt.",
                messageAr = "موعد السبا في وهران جاهز.",
                timeLabelFr = "Il y a 5 min",
                timeLabelAr = "منذ 5 دقائق",
                isRead = false,
                type = "BOOKING"
            )
        )

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = lang == "ar",
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                observedDir = LocalLayoutDirection.current
                val strings = AppStrings.forLang(lang)
                when (showScreen) {
                    "MERCHANT" -> MerchantSpaceScreen(
                        strings = strings,
                        products = sampleProducts,
                        orders = sampleOrders,
                        suppliers = emptyList(),
                        transactions = emptyList(),
                        selectedWilayaCode = 31,
                        lastExportedReport = null,
                        onRecordPosSale = { _, _, _, _ -> },
                        onAddProduct = { _, _, _, _, _, _, _ -> },
                        onAdjustStock = { _, _ -> },
                        onUpdateProductPrice = { _, _ -> },
                        onUpdateOrderStatus = { _, _ -> },
                        onAddSupplier = { _, _, _, _, _ -> },
                        onPaySupplier = { _, _ -> },
                        onAddTransaction = { _, _, _, _ -> },
                        onExportReport = {},
                        onDismissExportPreview = {}
                    )

                    "ADMIN" -> AdminModerationScreen(
                        establishments = sampleEsts,
                        adminUsers = emptyList(),
                        adminCategories = emptyList(),
                        adminAuditLogs = emptyList(),
                        orders = sampleOrders,
                        strings = strings,
                        onUpdateEstablishmentStatus = { _, _, _, _, _ -> },
                        onToggleUserStatus = { _, _ -> },
                        onToggleUserVerified = { _, _ -> },
                        onAddCategory = { _, _, _ -> },
                        onToggleCategory = {}
                    )

                    else -> NotificationsScreen(
                        notifications = sampleNotifs,
                        strings = strings,
                        onMarkAllRead = { markedAllRead = true }
                    )
                }
            }
        }

        // 1. Merchant stock SKU filter + low stock filter + orders status chips
        composeTestRule.onNodeWithTag("merchant_tab_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollAction())[1]
            .performScrollToNode(hasTestTag("merchant_stock_search_input"))
        composeTestRule.onNodeWithTag("merchant_stock_search_input").assertIsDisplayed().performTextInput("SKU-ELX")
        composeTestRule.onAllNodes(hasScrollAction())[1]
            .performScrollToNode(hasTestTag("merchant_stock_low_only_chip"))
        composeTestRule.onNodeWithTag("merchant_stock_low_only_chip").assertIsDisplayed().performClick()

        composeTestRule.onNodeWithTag("merchant_tab_2").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("merchant_orders_filter_PENDING").assertIsDisplayed().performClick()

        // 2. Admin Establishments moderation status filter chips
        showScreen = "ADMIN"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_tab_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_est_filter_PENDING").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("admin_est_filter_VERIFIED").assertIsDisplayed().performClick()

        // 3. NotificationsScreen FR -> AR (RTL) & mark all read
        showScreen = "NOTIFS"
        lang = "ar"
        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, observedDir)
        composeTestRule.onNodeWithTag("notifications_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("notification_card_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mark_all_notifications_read_btn").assertIsDisplayed().performClick()
        assertTrue(markedAllRead)
        assertTrue(formatDzd(3200, "DA").contains("3"))
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp")
    fun test04_responsiveTwoColumnMarketplaceAndExploreOnTablet() {
        var showExplore by mutableStateOf(false)

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                val strings = AppStrings.forLang("fr")
                if (!showExplore) {
                    MarketplaceScreen(
                        strings = strings,
                        selectedCategoryId = "pcat_all",
                        merchantProducts = emptyList(),
                        cartItems = emptyList(),
                        favorites = emptyList(),
                        onSelectCategory = {},
                        onOpenProductDetail = {},
                        onAddToCart = {},
                        onToggleFavorite = {},
                        onOpenCart = {}
                    )
                } else {
                    ExploreScreen(
                        strings = strings,
                        searchQuery = "",
                        selectedCategoryId = null,
                        favorites = emptyList(),
                        onSearchQueryChange = {},
                        onSelectCategory = {},
                        onOpenEstablishment = {},
                        onToggleFavorite = { _, _ -> },
                        onOpenWilayaPicker = {}
                    )
                }
            }
        }

        // Verify 2 products appear in the same horizontal row on >= 600dp tablet width (POPULAR default sort)
        val sortedByPopular = BeautizyCatalog.marketplaceProducts
            .sortedWith(compareByDescending<com.example.data.BeautyProduct> { it.isPopular }.thenByDescending { it.rating })
        val p1 = sortedByPopular[0]
        val p2 = sortedByPopular[1]
        val bounds1 = composeTestRule.onNodeWithTag("product_card_${p1.id}").getUnclippedBoundsInRoot()
        val bounds2 = composeTestRule.onNodeWithTag("product_card_${p2.id}").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected second product card to be to the right of first product card on 840dp tablet",
            bounds2.left > bounds1.left
        )

        // Verify ExploreScreen also switches to 2 columns on 840dp tablet
        showExplore = true
        composeTestRule.waitForIdle()
        val e1 = BeautizyCatalog.establishments[0]
        val e2 = BeautizyCatalog.establishments[1]
        val estBounds1 = composeTestRule.onNodeWithTag("establishment_card_${e1.id}").getUnclippedBoundsInRoot()
        val estBounds2 = composeTestRule.onNodeWithTag("establishment_card_${e2.id}").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected second establishment card to be to the right of first establishment card on 840dp tablet",
            estBounds2.left > estBounds1.left
        )
    }
}
