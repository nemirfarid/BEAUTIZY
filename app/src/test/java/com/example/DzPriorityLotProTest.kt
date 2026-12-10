package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppointmentEntity
import com.example.data.BeautizyCatalog
import com.example.data.CartItemEntity
import com.example.data.MerchantProductEntity
import com.example.data.MerchantTransactionEntity
import com.example.data.OrderEntity
import com.example.data.ReportExportManager
import com.example.data.UserPreferencesState
import com.example.ui.components.ReceiptAppointmentCard
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.screens.BookingWizardScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.MerchantSpaceScreen
import com.example.ui.screens.ProDashboardScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DzPriorityLotProTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun test01_qrPassDialogRendersMatrixAndClosesCleanly() {
        val sampleAppt = AppointmentEntity(
            id = 42,
            ticketCode = "VRO-7788",
            establishmentId = "est_atelier_oran",
            establishmentNameFr = "Maison Vero Luxe Oran",
            establishmentNameAr = "دار فيرو لوكس وهران",
            serviceId = "srv_1",
            serviceNameFr = "Rituel Keratine & Or",
            serviceNameAr = "طقوس الكيراتين والذهب",
            stylistNameFr = "Kenza M.",
            stylistNameAr = "كنزة م.",
            dateLabel = "Sam 30 Nov",
            timeSlot = "14:00",
            priceDzd = 6500,
            status = "UPCOMING",
            customerPhone = "+213 551 00 11 22",
            notes = ""
        )

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.REALISTIC
            ) {
                ReceiptAppointmentCard(
                    appointment = sampleAppt,
                    strings = AppStrings.forLang("fr"),
                    onCancelClick = {},
                    onRebookClick = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("qr_pass_btn_42").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qr_pass_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qr_pass_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qr_pass_close_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("qr_pass_dialog").fetchSemanticsNodes().size)
    }

    @Test
    fun test02_loyaltyCardTierPromoEngineAndDailyZReport() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferencesState(
            userFullName = "Nadia Mansouri",
            loyaltyPoints = 320
        )

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = true,
                isArabic = false,
                themePreset = DzThemePreset.WARM_LUXE,
                renderTier = DzRenderTier.BALANCED
            ) {
                ProfileSettingsScreen(
                    userPrefs = prefs,
                    strings = AppStrings.forLang("fr"),
                    favoritesCount = 3,
                    onLanguageChange = {},
                    onThemeChange = {},
                    onOfflineModeChange = {},
                    onRoleChange = {},
                    onOpenAuthAccount = {},
                    onOpenFavorites = {},
                    onOpenWilayaPicker = {},
                    onOpenProDashboard = {},
                    onOpenMerchantDashboard = {},
                    onOpenAdminModeration = {},
                    onOpenOnboarding = {}
                )
            }
        }

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("profile_loyalty_vip_card"))
        composeTestRule.onNodeWithTag("profile_loyalty_vip_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Membre Champagne Or", substring = true).assertIsDisplayed()

        // Promo engine math checks
        assertEquals(450, BeautizyCatalog.evaluatePromoDiscount("BEAUTIZY10", 4500))
        assertEquals(500, BeautizyCatalog.evaluatePromoDiscount("ORAN500", 2000))
        assertEquals(750, BeautizyCatalog.evaluatePromoDiscount("LUXE15", 5000))
        assertEquals(0, BeautizyCatalog.evaluatePromoDiscount("INVALID_CODE", 5000))

        // Z-Report real file export verification
        val zReport = ReportExportManager.exportDailyZReport(
            context = context,
            transactions = listOf(
                MerchantTransactionEntity(
                    id = 1,
                    type = "REVENUE",
                    category = "Vente POS",
                    description = "Ticket caisse",
                    amountDzd = 8500,
                    referenceCode = "POS-1001"
                ),
                MerchantTransactionEntity(
                    id = 2,
                    type = "EXPENSE",
                    category = "Fournisseur",
                    description = "Achat stock",
                    amountDzd = 2000,
                    referenceCode = "EXP-1001"
                )
            ),
            products = listOf(
                MerchantProductEntity(
                    productId = "p1",
                    sku = "DZ-01",
                    categoryId = "pcat_soins",
                    nameFr = "Huile Argan",
                    nameAr = "زيت الأركان",
                    nameEn = "Argan Oil",
                    brand = "Atelier Oran",
                    supplierName = "Atlas",
                    costPriceDzd = 1000,
                    salePriceDzd = 2200,
                    stockQuantity = 2,
                    minStockAlert = 5,
                    drawableKey = "elixir"
                )
            ),
            orders = listOf(
                OrderEntity(
                    id = 1,
                    orderCode = "POS-1001",
                    source = "POS",
                    customerName = "Client",
                    customerPhone = "+213 555 00 00 00",
                    wilayaCode = 31,
                    communeName = "Oran",
                    itemsSummary = "1x Huile Argan",
                    subtotalDzd = 2200,
                    discountDzd = 200,
                    deliveryFeeDzd = 0,
                    totalDzd = 2000,
                    paymentMethod = "CASH",
                    status = "DELIVERED",
                    loyaltyPointsEarned = 20
                )
            )
        )
        assertEquals("CLÔTURE Z", zReport.format)
        assertTrue(File(zReport.filePath).exists())
        assertTrue(zReport.contentPreview.contains("CLÔTURE Z DE CAISSE DU JOUR"))
        assertTrue(zReport.contentPreview.contains("Fond de Caisse Net: 6500 DA"))
        assertTrue(zReport.contentPreview.contains("DZ-01"))
    }

    @Test
    fun test03_bookingWizardRitualUsesCatalogueDurationAndPrice() {
        // LOT 2d B2: rituals come from the establishment's Firestore service; the booked price is
        // the catalogue price checked by the server rules (promo codes no longer apply online).
        val est = BeautizyCatalog.establishments.first { it.id == B2FakeServer.EST_A }
        val server = B2FakeServer.standard()
        var captured: com.example.data.B2ConfirmedBooking? = null

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                BookingWizardScreen(
                    establishment = est,
                    initialServiceId = "srv_color",
                    initialProId = "pro_a1",
                    strings = AppStrings.forLang("fr"),
                    isSignedIn = true,
                    bookingEngine = server.engine(),
                    onRequestSignIn = {},
                    onBookingConfirmed = { captured = it },
                    onNavigateToAppointments = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("booking_wizard_list")
            .performScrollToNode(hasTestTag("b2_ritual_rit_gold"))
        composeTestRule.onNodeWithTag("b2_ritual_rit_gold").performClick()

        composeTestRule.onNodeWithTag("booking_wizard_list")
            .performScrollToNode(hasTestTag("b2_dates_row"))
        composeTestRule.onNodeWithTag("b2_dates_row")
            .performScrollToNode(hasTestTag("b2_date_${B2FakeServer.TOMORROW.iso}"))
        composeTestRule.onNodeWithTag("b2_date_${B2FakeServer.TOMORROW.iso}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("booking_wizard_list")
            .performScrollToNode(hasTestTag("b2_times_row"))
        composeTestRule.onNodeWithTag("b2_times_row").performScrollToNode(hasTestTag("b2_time_09-00"))
        composeTestRule.onNodeWithTag("b2_time_09-00").performClick()

        composeTestRule.onNodeWithTag("booking_wizard_list")
            .performScrollToNode(hasTestTag("b2_price_note"))
        composeTestRule.onNodeWithTag("b2_price_note").assertIsDisplayed()

        composeTestRule.onNodeWithTag("booking_wizard_list")
            .performScrollToNode(hasTestTag("confirm_booking_submit_btn"))
        composeTestRule.onNodeWithTag("confirm_booking_submit_btn").performClick()
        composeTestRule.waitForIdle()

        val booking = captured!!
        assertEquals("rit_gold", booking.ritual?.id)
        assertEquals(B2FakeServer.COLOR.durationMinutes + 25, booking.durationMinutes)
        assertEquals(B2FakeServer.COLOR.priceDzd + 1200, booking.priceDzd)
    }

    @Test
    fun test04_cartStopDeskPromoTrackingProFiltersAndMerchantZReport() {
        val sampleProd = MerchantProductEntity(
            productId = BeautizyCatalog.marketplaceProducts.first().id,
            sku = "SKU-01",
            categoryId = "pcat_soins",
            nameFr = "Sérum Rose Oran",
            nameAr = "سيروم الورد",
            nameEn = "Oran Rose Serum",
            brand = "Atelier Oran",
            supplierName = "Atlas",
            costPriceDzd = 1500,
            salePriceDzd = 3000,
            stockQuantity = 10,
            minStockAlert = 3,
            drawableKey = "elixir"
        )
        val sampleOrder = OrderEntity(
            id = 11,
            orderCode = "ORD-3111",
            source = "MARKETPLACE",
            customerName = "Amel Z.",
            customerPhone = "+213 550 11 22 33",
            wilayaCode = 31,
            communeName = "Oran",
            itemsSummary = "1x Sérum Rose Oran",
            subtotalDzd = 3000,
            discountDzd = 500,
            deliveryFeeDzd = 200,
            totalDzd = 2700,
            paymentMethod = "COD",
            status = "SHIPPED",
            loyaltyPointsEarned = 27
        )
        val sampleAppt = AppointmentEntity(
            id = 7,
            ticketCode = "VRO-7007",
            establishmentId = "est_atelier_oran",
            establishmentNameFr = "Maison Vero Luxe Oran",
            establishmentNameAr = "دار فيرو لوكس",
            serviceId = "srv_1",
            serviceNameFr = "Soin Visage Éclat",
            serviceNameAr = "عناية بالوجه",
            stylistNameFr = "Yasmine B.",
            stylistNameAr = "ياسمين ب.",
            dateLabel = "Dim 01 Déc",
            timeSlot = "11:00",
            priceDzd = 4500,
            status = "UPCOMING",
            customerPhone = "+213 551 00 11 22",
            notes = ""
        )

        var placedTotal = -1
        var placedDiscount = -1
        var placedMode = ""
        var exportedFormat = ""
        var mode = androidx.compose.runtime.mutableStateOf("CART")

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                val strings = AppStrings.forLang("fr")
                when (mode.value) {
                    "CART" -> CartCheckoutScreen(
                        cartItems = listOf(CartItemEntity(productId = sampleProd.productId, quantity = 1)),
                        merchantProducts = listOf(sampleProd),
                        orders = listOf(sampleOrder),
                        selectedWilayaCode = 31,
                        selectedCommuneName = "Oran",
                        strings = strings,
                        onUpdateQuantity = { _, _ -> },
                        onPlaceOrder = { _, _, _, _, _, _, _ -> },
                        onPlaceOrderWithPromo = { _, _, _, _, _, _, total, discount, dMode ->
                            placedTotal = total
                            placedDiscount = discount
                            placedMode = dMode
                        }
                    )
                    "PRO" -> ProDashboardScreen(
                        strings = strings,
                        appointments = listOf(sampleAppt),
                        customServices = emptyList(),
                        proProfile = null,
                        proTeam = emptyList(),
                        proGallery = emptyList(),
                        proClients = emptyList(),
                        selectedWilayaCode = 31,
                        onSaveProProfile = {},
                        onAddService = { _, _, _, _ -> },
                        onToggleServiceAvailability = {},
                        onUpdateServicePrice = { _, _ -> },
                        onDeleteService = {},
                        onCompleteAppointment = {},
                        onCancelAppointment = {},
                        onRescheduleAppointment = { _, _, _, _ -> },
                        onRebookAppointment = {},
                        onAddClient = { _, _, _ -> },
                        onLogClientVisit = { _, _ -> },
                        onAddTeamMember = { _, _, _, _ -> },
                        onToggleTeamAvailability = {},
                        onDeleteTeamMember = {},
                        onAddGalleryPhoto = { _, _, _, _ -> },
                        onDeleteGalleryPhoto = {},
                        onRegisterEstablishment = { _, _, _, _ -> }
                    )
                    else -> MerchantSpaceScreen(
                        strings = strings,
                        products = listOf(sampleProd),
                        orders = listOf(sampleOrder),
                        suppliers = emptyList(),
                        transactions = listOf(
                            MerchantTransactionEntity(
                                id = 1,
                                type = "REVENUE",
                                category = "Vente",
                                description = "Boutique",
                                amountDzd = 7000,
                                referenceCode = "REC-10"
                            )
                        ),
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
                        onExportReport = { fmt -> exportedFormat = fmt },
                        onDismissExportPreview = {}
                    )
                }
            }
        }

        // 1. Cart Stop-Desk + ORAN500 promo + 4-step tracking ribbon
        composeTestRule.onNodeWithTag("cart_checkout_list")
            .performScrollToNode(hasTestTag("delivery_mode_stopdesk"))
        composeTestRule.onNodeWithTag("delivery_mode_stopdesk").performClick()

        composeTestRule.onNodeWithTag("cart_checkout_list")
            .performScrollToNode(hasTestTag("cart_promo_input"))
        composeTestRule.onNodeWithTag("cart_promo_input").performTextInput("ORAN500")
        composeTestRule.onNodeWithTag("cart_apply_promo_btn").performClick()

        composeTestRule.onNodeWithTag("cart_checkout_list")
            .performScrollToNode(hasTestTag("cart_delivery_fee_value"))
        composeTestRule.onNodeWithTag("cart_delivery_fee_value").assertTextContains("200", substring = true)

        composeTestRule.onNodeWithTag("cart_checkout_list")
            .performScrollToNode(hasTestTag("place_cod_order_btn"))
        composeTestRule.onNodeWithTag("place_cod_order_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2700, placedTotal)
        assertEquals(500, placedDiscount)
        assertEquals("STOP_DESK", placedMode)

        composeTestRule.onNodeWithTag("cart_checkout_list")
            .performScrollToNode(hasTestTag("order_tracking_ribbon_11"))
        composeTestRule.onNodeWithTag("order_tracking_ribbon_11").assertIsDisplayed()

        // 2. Pro agenda schedule summary & stylist filter
        mode.value = "PRO"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pro_tab_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pro_bookings_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_bookings_stylist_filter_0").assertIsDisplayed().performClick()

        // 3. Merchant finances chart + Clôture Z button
        mode.value = "MERCHANT"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("merchant_tab_4").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollAction())[1]
            .performScrollToNode(hasTestTag("merchant_close_z_btn"))
        composeTestRule.onNodeWithTag("merchant_close_z_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Z_REPORT", exportedFormat)
        composeTestRule.onAllNodes(hasScrollAction())[1]
            .performScrollToNode(hasTestTag("merchant_cashflow_chart"))
        composeTestRule.onNodeWithTag("merchant_cashflow_chart").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollAction())[1]
            .performScrollToNode(hasTestTag("merchant_avg_basket_card"))
        composeTestRule.onNodeWithTag("merchant_avg_basket_card").assertIsDisplayed()
    }
}
