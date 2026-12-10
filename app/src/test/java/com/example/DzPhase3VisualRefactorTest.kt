package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.BeautizyCatalog
import com.example.data.BeautizyDatabase
import com.example.data.MerchantProductEntity
import com.example.data.UserPreferencesState
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.LocalDzRenderTier
import com.example.ui.factory.PremiumAvatar
import com.example.ui.factory.PremiumBadge
import com.example.ui.factory.PremiumBadgeTone
import com.example.ui.factory.PremiumBottomNavigation
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.factory.PremiumCard
import com.example.ui.factory.PremiumCategoryTile
import com.example.ui.factory.PremiumEmptyState
import com.example.ui.factory.PremiumEstablishmentCard
import com.example.ui.factory.PremiumGlassSurface
import com.example.ui.factory.PremiumIconButton
import com.example.ui.factory.PremiumLoading
import com.example.ui.factory.PremiumNavItem
import com.example.ui.factory.PremiumProductCard
import com.example.ui.factory.PremiumProfessionalCard
import com.example.ui.factory.PremiumSearchField
import com.example.ui.factory.PremiumSectionHeader
import com.example.ui.factory.PremiumTextField
import com.example.ui.screens.AdminModerationScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MerchantSpaceScreen
import com.example.ui.screens.ProDashboardScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DzPhase3VisualRefactorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun test01_all16PremiumComponentsRenderAndRespondAcrossThemesAndRenderTiers() {
        var primaryClicks = 0
        var iconClicks = 0
        var cardClicks = 0
        var selectedNav by mutableStateOf("home")
        var addToCartClicks = 0
        var activePreset by mutableStateOf(DzThemePreset.BEAUTY_LUXURY)
        var activeDark by mutableStateOf(false)
        var activeTier by mutableStateOf(DzRenderTier.BALANCED)

        val strings = AppStrings.forLang("fr")
        val sampleCategory = BeautizyCatalog.beautyCategories.first()
        val sampleEst = BeautizyCatalog.establishments.first()
        val samplePro = BeautizyCatalog.professionals.first()
        val sampleProduct = BeautizyCatalog.marketplaceProducts.first()

        var observedPreset: DzThemePreset? = null
        var observedDark: Boolean? = null
        var observedTier: DzRenderTier? = null

        composeTestRule.setContent {
            var searchText by remember { mutableStateOf("") }
            var fieldText by remember { mutableStateOf("Oran") }

            BeautizyTheme(
                darkTheme = activeDark,
                isArabic = false,
                themePreset = activePreset,
                renderTier = activeTier
            ) {
                observedPreset = LocalDzDesignTokens.current.preset
                observedDark = LocalDzDesignTokens.current.colors.isDark
                observedTier = LocalDzRenderTier.current

                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    // 1. PremiumButton (all 4 styles)
                    PremiumButton(
                        text = "Réserver",
                        onClick = { primaryClicks++ },
                        style = PremiumButtonStyle.PRIMARY,
                        modifier = Modifier.testTag("p3_btn_primary")
                    )
                    PremiumButton(
                        text = "Secondaire",
                        onClick = {},
                        style = PremiumButtonStyle.SECONDARY
                    )
                    PremiumButton(
                        text = "Contour",
                        onClick = {},
                        style = PremiumButtonStyle.OUTLINED
                    )
                    PremiumButton(
                        text = "Annuler",
                        onClick = {},
                        style = PremiumButtonStyle.DESTRUCTIVE
                    )

                    // 2. PremiumIconButton
                    PremiumIconButton(
                        icon = Icons.Filled.Favorite,
                        contentDescription = "Favori",
                        onClick = { iconClicks++ },
                        modifier = Modifier.testTag("p3_icon_btn")
                    )

                    // 3. PremiumCard
                    PremiumCard(
                        onClick = { cardClicks++ },
                        elevated = true,
                        highlighted = true,
                        modifier = Modifier.testTag("p3_card")
                    ) {
                        Text("Carte Satinée")
                    }

                    // 4. PremiumGlassSurface
                    PremiumGlassSurface(modifier = Modifier.testTag("p3_glass")) {
                        Text("Surface Verre Satin")
                    }

                    // 5. PremiumBadge
                    PremiumBadge(
                        text = "Vérifié DZ",
                        tone = PremiumBadgeTone.GOLD,
                        leadingIcon = Icons.Filled.Star,
                        modifier = Modifier.testTag("p3_badge")
                    )

                    // 6. PremiumSectionHeader
                    PremiumSectionHeader(
                        title = "Sélection Oran",
                        subtitle = "Instituts vérifiés",
                        actionLabel = "Voir tout",
                        actionTestTag = "p3_section_action",
                        onActionClick = {}
                    )

                    // 7. PremiumSearchField
                    PremiumSearchField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        placeholder = "Rechercher...",
                        modifier = Modifier.testTag("p3_search")
                    )

                    // 8. PremiumTextField
                    PremiumTextField(
                        value = fieldText,
                        onValueChange = { fieldText = it },
                        label = "Wilaya",
                        modifier = Modifier.testTag("p3_text_field")
                    )

                    // 9. PremiumAvatar
                    PremiumAvatar(
                        contentDescription = "Portrait Pro",
                        initials = "YB",
                        modifier = Modifier.testTag("p3_avatar")
                    )

                    // 10. PremiumLoading
                    PremiumLoading(
                        label = "Chargement...",
                        modifier = Modifier.testTag("p3_loading")
                    )

                    // 11. PremiumEmptyState
                    PremiumEmptyState(
                        icon = Icons.Filled.Spa,
                        title = "Aucun rendez-vous",
                        subtitle = "Commencez votre rituel beauté",
                        actionLabel = "Explorer",
                        onActionClick = {},
                        modifier = Modifier.testTag("p3_empty")
                    )

                    // 12. PremiumBottomNavigation
                    PremiumBottomNavigation(
                        items = listOf(
                            PremiumNavItem("home", "Accueil", Icons.Filled.Home, Icons.Filled.Home, "p3_nav_home"),
                            PremiumNavItem("explore", "Explorer", Icons.Filled.Explore, Icons.Filled.Explore, "p3_nav_explore"),
                            PremiumNavItem("shop", "Boutique", Icons.Filled.ShoppingBag, Icons.Filled.ShoppingBag, "p3_nav_shop", badgeCount = 2),
                            PremiumNavItem("rdv", "RDV", Icons.Filled.CalendarMonth, Icons.Filled.CalendarMonth, "p3_nav_rdv")
                        ),
                        selectedKey = selectedNav,
                        onSelect = { selectedNav = it }
                    )

                    // 13. PremiumCategoryTile
                    PremiumCategoryTile(
                        category = sampleCategory,
                        strings = strings,
                        onClick = {}
                    )

                    // 14. PremiumEstablishmentCard
                    PremiumEstablishmentCard(
                        establishment = sampleEst,
                        strings = strings,
                        isFavorite = true,
                        onOpen = {},
                        onToggleFavorite = {}
                    )

                    // 15. PremiumProfessionalCard
                    PremiumProfessionalCard(
                        professional = samplePro,
                        strings = strings,
                        onClick = {}
                    )

                    // 16. PremiumProductCard
                    PremiumProductCard(
                        product = sampleProduct,
                        strings = strings,
                        isFavorite = false,
                        onOpenProduct = {},
                        onToggleFavorite = {},
                        onAddToCart = { addToCartClicks++ }
                    )
                }
            }
        }

        // Verify interactions on BEAUTY_LUXURY Light + BALANCED
        composeTestRule.waitForIdle()
        assertEquals(DzThemePreset.BEAUTY_LUXURY, observedPreset)
        assertEquals(false, observedDark)
        assertEquals(DzRenderTier.BALANCED, observedTier)

        composeTestRule.onNodeWithTag("p3_btn_primary").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("p3_icon_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("p3_card").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("p3_nav_shop").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("add_to_cart_btn_${sampleProduct.id}").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, primaryClicks)
        assertEquals(1, iconClicks)
        assertEquals(1, cardClicks)
        assertEquals("shop", selectedNav)
        assertEquals(1, addToCartClicks)

        // Switch live across BEAUTY_LUXURY Dark + REALISTIC
        composeTestRule.runOnUiThread {
            activePreset = DzThemePreset.BEAUTY_LUXURY
            activeDark = true
            activeTier = DzRenderTier.REALISTIC
        }
        composeTestRule.waitForIdle()
        assertEquals(DzThemePreset.BEAUTY_LUXURY, observedPreset)
        assertEquals(true, observedDark)
        assertEquals(DzRenderTier.REALISTIC, observedTier)

        // Switch live across WARM_LUXE Light + LITE
        composeTestRule.runOnUiThread {
            activePreset = DzThemePreset.WARM_LUXE
            activeDark = false
            activeTier = DzRenderTier.LITE
        }
        composeTestRule.waitForIdle()
        assertEquals(DzThemePreset.WARM_LUXE, observedPreset)
        assertEquals(false, observedDark)
        assertEquals(DzRenderTier.LITE, observedTier)

        // Switch live across WARM_LUXE Dark + BALANCED
        composeTestRule.runOnUiThread {
            activePreset = DzThemePreset.WARM_LUXE
            activeDark = true
            activeTier = DzRenderTier.BALANCED
        }
        composeTestRule.waitForIdle()
        assertEquals(DzThemePreset.WARM_LUXE, observedPreset)
        assertEquals(true, observedDark)
        assertEquals(DzRenderTier.BALANCED, observedTier)
    }

    @Test
    fun test02_homeScreenSupportsArabicRtlFrenchLtrAndEnglishLtrWithInteractiveCards() {
        var wilayaPickerClicks = 0
        var openedEstablishmentId: String? = null
        var observedDirection: LayoutDirection? = null
        var langCode by mutableStateOf("ar")

        composeTestRule.setContent {
            val isArabic = langCode == "ar"
            BeautizyTheme(
                darkTheme = false,
                isArabic = isArabic,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                observedDirection = LocalLayoutDirection.current
                HomeScreen(
                    strings = AppStrings.forLang(langCode),
                    userPrefs = UserPreferencesState(
                        languageCode = langCode,
                        selectedWilayaCode = 31,
                        selectedCommuneCode = "3101"
                    ),
                    favorites = emptyList(),
                    onOpenWilayaPicker = { wilayaPickerClicks++ },
                    onSearchTriggered = {},
                    onSelectCategory = {},
                    onOpenEstablishment = { openedEstablishmentId = it },
                    onOpenProfessional = {},
                    onOpenGallery = {},
                    onToggleFavorite = { _, _ -> },
                    onSwitchRole = {},
                    onOpenOnboarding = {}
                )
            }
        }

        // Arabic RTL
        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, observedDirection)
        composeTestRule.onNodeWithTag("home_screen_list")
            .performScrollToNode(hasTestTag("open_wilaya_commune_picker_card"))
        composeTestRule.onNodeWithTag("open_wilaya_commune_picker_card").assertIsDisplayed().performClick()
        assertEquals(1, wilayaPickerClicks)

        val firstEst = BeautizyCatalog.establishments.first { it.wilayaCode == 31 }
        composeTestRule.onNodeWithTag("home_screen_list")
            .performScrollToNode(hasTestTag("establishment_card_${firstEst.id}"))
        composeTestRule.onNodeWithTag("establishment_card_${firstEst.id}").performClick()
        assertEquals(firstEst.id, openedEstablishmentId)

        // French LTR
        composeTestRule.runOnUiThread { langCode = "fr" }
        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Ltr, observedDirection)

        // English LTR
        composeTestRule.runOnUiThread { langCode = "en" }
        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Ltr, observedDirection)
    }

    @Test
    fun test03_proMerchantAndAdminSpacesRenderCleanlyWithPreservedTabsAndActions() {
        var exportedFormat: String? = null
        var activeSpace by mutableStateOf("PRO")

        val sampleMerchantProduct = MerchantProductEntity(
            productId = "p3_prod_1",
            sku = "SKU-DZ-01",
            nameFr = "Huile d'Argan Bio",
            nameAr = "زيت الأركان الطبيعي",
            nameEn = "Organic Argan Oil",
            brand = "Atelier Oran",
            categoryId = "skincare",
            supplierName = "Distrib DZ",
            costPriceDzd = 1500,
            salePriceDzd = 2900,
            stockQuantity = 10,
            minStockAlert = 3,
            drawableKey = "product_argan",
            isDemoRecord = true
        )

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = true,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.REALISTIC
            ) {
                val strings = AppStrings.forLang("fr")
                when (activeSpace) {
                    "PRO" -> ProDashboardScreen(
                        strings = strings,
                        appointments = emptyList(),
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

                    "MERCHANT" -> MerchantSpaceScreen(
                        strings = strings,
                        products = listOf(sampleMerchantProduct),
                        orders = emptyList(),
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
                        onExportReport = { exportedFormat = it },
                        onDismissExportPreview = {}
                    )

                    "ADMIN" -> AdminModerationScreen(
                        establishments = emptyList(),
                        adminUsers = emptyList(),
                        adminCategories = emptyList(),
                        adminAuditLogs = emptyList(),
                        orders = emptyList(),
                        strings = strings,
                        onUpdateEstablishmentStatus = { _, _, _, _, _ -> },
                        onToggleUserStatus = { _, _ -> },
                        onToggleUserVerified = { _, _ -> },
                        onAddCategory = { _, _, _ -> },
                        onToggleCategory = {}
                    )
                }
            }
        }

        // Pro space tabs
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pro_tab_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_tab_2").performClick()
        composeTestRule.waitForIdle()

        // Merchant space tabs + CSV export callback
        composeTestRule.runOnUiThread { activeSpace = "MERCHANT" }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("merchant_tab_0").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollAction())[1]
            .performScrollToNode(hasTestTag("pos_product_card_p3_prod_1"))
        composeTestRule.onNodeWithTag("pos_product_card_p3_prod_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("merchant_tab_4").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_csv_btn").performClick()
        assertEquals("CSV", exportedFormat)

        // Admin space tabs
        composeTestRule.runOnUiThread { activeSpace = "ADMIN" }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_tab_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_tab_1").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun test04_roomDatabaseVersion3AndAll18TablesRemainIntactAfterPhase3() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = BeautizyDatabase.getInstance(context)
        val sqlite = db.openHelper.readableDatabase
        assertEquals(4, sqlite.version) // LOT 2: v4 = v3 + indexes only

        val tableNames = mutableSetOf<String>()
        sqlite.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) {
                val name = cursor.getString(0)
                if (!name.startsWith("sqlite_") && name != "android_metadata" && name != "room_master_table") {
                    tableNames.add(name)
                }
            }
        }
        assertTrue(
            "Expected 18 Room user tables intact, found ${tableNames.size}: $tableNames",
            tableNames.size == 18
        )
    }
}
