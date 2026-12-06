package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AlgeriaGeoData
import com.example.data.BeautizyCatalog
import com.example.data.BeautizyDatabase
import com.example.data.CartItemEntity
import com.example.data.DzUiPreferencesRepository
import com.example.data.FavoriteEntity
import com.example.data.UserPreferencesState
import com.example.ui.components.formatDzd
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.LocalDzRenderTier
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.ProDashboardScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DzPhase4BeautyLuxuryTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun test01_sevenLuxuryCategoriesFourteenDemoProductsAndHomeScreenNavigation() {
        // Verify exact 7 Beauty Luxury categories & 14 demo DZD products
        val sevenCats = BeautizyCatalog.sevenBeautyLuxuryCategories
        assertEquals(7, sevenCats.size)
        val expectedCatNamesFr = setOf(
            "Soins du visage",
            "Maquillage",
            "Cheveux",
            "Parfums",
            "Onglerie",
            "Bien-être",
            "Accessoires"
        )
        assertEquals(expectedCatNamesFr, sevenCats.map { it.nameFr }.toSet())

        val products = BeautizyCatalog.marketplaceProducts
        assertEquals(14, products.size)
        assertTrue(products.all { it.isDemoRecord })
        assertTrue(products.all { it.priceDzd > 0 })
        assertTrue(products.all { it.galleryRes.size >= 2 })
        // Each of the 7 categories has exactly 2 coherent products
        sevenCats.forEach { cat ->
            val catProducts = products.filter { it.categoryId == cat.id }
            assertEquals("Category ${cat.id} should have 2 products", 2, catProducts.size)
        }
        assertTrue(BeautizyCatalog.luxuryPromoBanners.size >= 3)
        val popularProducts = products.filter { it.isPopular }
        val newArrivalProducts = products.filter { it.isNewArrival }
        assertTrue(popularProducts.isNotEmpty())
        assertTrue(newArrivalProducts.isNotEmpty())

        // Verify HomeScreen Beauty Luxury interactive shortcuts, banners & categories in FR/AR/EN
        var activeLang by mutableStateOf("fr")
        var observedLayoutDir: LayoutDirection? = null
        var searchOpened = false
        var favoritesOpened = false
        var cartOpened = false
        var openedCategoryId: String? = null
        var openedProductId: String? = null

        composeTestRule.setContent {
            val isArabic = activeLang == "ar"
            BeautizyTheme(
                darkTheme = false,
                isArabic = isArabic,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                observedLayoutDir = LocalLayoutDirection.current
                HomeScreen(
                    strings = AppStrings.forLang(activeLang),
                    userPrefs = UserPreferencesState(languageCode = activeLang),
                    favorites = listOf(FavoriteEntity(itemId = "prod_serum", itemType = "PRODUCT")),
                    onOpenWilayaPicker = {},
                    onSearchTriggered = { searchOpened = true },
                    onSelectCategory = {},
                    onOpenEstablishment = {},
                    onOpenProfessional = {},
                    onOpenGallery = {},
                    onToggleFavorite = { _, _ -> },
                    onSwitchRole = {},
                    onOpenOnboarding = {},
                    cartCount = 3,
                    onOpenFavorites = { favoritesOpened = true },
                    onOpenCart = { cartOpened = true },
                    onOpenProductCategory = { openedCategoryId = it },
                    onOpenProductDetail = { openedProductId = it },
                    onQuickAddProductToCart = {}
                )
            }
        }

        // Quick-access luxury strip
        composeTestRule.onNodeWithTag("home_quick_search_btn").assertIsDisplayed().performClick()
        assertEquals("pcat_all", openedCategoryId)
        composeTestRule.onNodeWithTag("home_quick_favorites_btn").assertIsDisplayed().performClick()
        assertTrue(favoritesOpened)
        composeTestRule.onNodeWithTag("home_quick_cart_btn").assertIsDisplayed().performClick()
        assertTrue(cartOpened)

        // Scroll to functional promo banner and click
        val firstBanner = BeautizyCatalog.luxuryPromoBanners.first()
        composeTestRule.onNodeWithTag("home_screen_list")
            .performScrollToNode(hasTestTag("promo_banner_${firstBanner.id}"))
        composeTestRule.onNodeWithTag("promo_banner_${firstBanner.id}").performClick()
        assertEquals(firstBanner.targetCategoryId, openedCategoryId)

        // Scroll to 7 Luxury Categories and click first category
        val firstCat = sevenCats.first()
        composeTestRule.onNodeWithTag("home_screen_list")
            .performScrollToNode(hasTestTag("home_luxury_cat_${firstCat.id}"))
        composeTestRule.onNodeWithTag("home_luxury_cat_${firstCat.id}").performClick()
        assertEquals(firstCat.id, openedCategoryId)

        // Scroll to Popular Products and click
        val firstPopular = popularProducts.first()
        composeTestRule.onNodeWithTag("home_screen_list")
            .performScrollToNode(hasTestTag("home_popular_prod_${firstPopular.id}"))
        composeTestRule.onNodeWithTag("home_popular_prod_${firstPopular.id}").performClick()
        assertEquals(firstPopular.id, openedProductId)

        // Switch to AR (RTL) and EN (LTR)
        assertEquals(LayoutDirection.Ltr, observedLayoutDir)
        activeLang = "ar"
        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, observedLayoutDir)

        activeLang = "en"
        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Ltr, observedLayoutDir)
    }

    @Test
    fun test02_marketplaceSearchCategoryPriceFiltersSortAndEmptyState() {
        var selectedCategory by mutableStateOf("pcat_all")
        var openedProduct: String? = null

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                MarketplaceScreen(
                    strings = AppStrings.forLang("fr"),
                    selectedCategoryId = selectedCategory,
                    merchantProducts = emptyList(),
                    cartItems = emptyList(),
                    favorites = emptyList(),
                    onSelectCategory = { selectedCategory = it },
                    onOpenProductDetail = { openedProduct = it },
                    onAddToCart = {},
                    onToggleFavorite = {},
                    onOpenCart = {}
                )
            }
        }

        // Initial count = 14 products
        composeTestRule.onNodeWithTag("marketplace_results_count").assertTextContains("14", substring = true)

        // Filter by category (Parfums -> 2 products)
        composeTestRule.onNodeWithTag("market_cat_pcat_parfums").performClick()
        composeTestRule.waitForIdle()
        assertEquals("pcat_parfums", selectedCategory)
        composeTestRule.onNodeWithTag("marketplace_results_count").assertTextContains("2", substring = true)

        // Reset back to All
        composeTestRule.onNodeWithTag("market_cat_pcat_all").performClick()
        composeTestRule.waitForIdle()

        // Filter by Price (< 2500 DA)
        composeTestRule.onNodeWithTag("price_filter_under_2500").performClick()
        composeTestRule.waitForIdle()
        val expectedUnder2500 = BeautizyCatalog.marketplaceProducts.count { it.priceDzd < 2500 }
        composeTestRule.onNodeWithTag("marketplace_results_count")
            .assertTextContains(expectedUnder2500.toString(), substring = true)

        // Reset price filter via inline button & switch sort to PRICE_ASC
        composeTestRule.onNodeWithTag("marketplace_reset_filters_inline_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sort_mode_price_asc").performClick()
        composeTestRule.waitForIdle()

        // Search for nonexistent term -> explicit empty state
        composeTestRule.onNodeWithTag("marketplace_search_input").performTextInput("zzzz_inexistant_dz")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("marketplace_empty_state").assertIsDisplayed()

        // Reset filters from inline button -> restores all 14 products
        composeTestRule.onNodeWithTag("marketplace_reset_filters_inline_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("marketplace_results_count").assertTextContains("14", substring = true)

        // Sort ascending & open cheapest product
        composeTestRule.onNodeWithTag("sort_mode_price_asc").performClick()
        composeTestRule.waitForIdle()
        val cheapest = BeautizyCatalog.marketplaceProducts.minBy { it.priceDzd }
        composeTestRule.onNodeWithTag("marketplace_product_list")
            .performScrollToNode(hasTestTag("product_card_${cheapest.id}"))
        composeTestRule.onNodeWithTag("product_card_${cheapest.id}").performClick()
        assertEquals(cheapest.id, openedProduct)
    }

    @Test
    fun test03_productDetailGalleryFavoriteQuantitySelectorAndRelatedProducts() {
        val sampleProduct = BeautizyCatalog.marketplaceProducts.first { it.id == "prod_elixir_barbarie" }
        var isFav by mutableStateOf(false)
        var addedQty = 0
        var openedRelatedId: String? = null

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.REALISTIC
            ) {
                ProductDetailScreen(
                    product = sampleProduct,
                    liveStock = 12,
                    livePrice = sampleProduct.priceDzd,
                    strings = AppStrings.forLang("fr"),
                    onAddToCart = { addedQty += 1 },
                    onOpenCart = {},
                    isFavorite = isFav,
                    onToggleFavorite = { isFav = !isFav },
                    onAddToCartWithQuantity = { qty -> addedQty += qty },
                    onOpenRelatedProduct = { openedRelatedId = it }
                )
            }
        }

        // Toggle favorite
        composeTestRule.onNodeWithTag("detail_favorite_btn").assertIsDisplayed().performClick()
        assertTrue(isFav)

        // Switch multi-photo gallery thumbnail
        composeTestRule.onNodeWithTag("product_gallery_thumb_1").assertIsDisplayed().performClick()

        // Scroll to quantity selector, increment to 3, decrement to 2, then add to cart
        composeTestRule.onNodeWithTag("product_detail_list")
            .performScrollToNode(hasTestTag("detail_qty_plus"))
        composeTestRule.onNodeWithTag("detail_qty_value").assertTextContains("1")
        composeTestRule.onNodeWithTag("detail_qty_plus").performClick()
        composeTestRule.onNodeWithTag("detail_qty_plus").performClick()
        composeTestRule.onNodeWithTag("detail_qty_value").assertTextContains("3")
        composeTestRule.onNodeWithTag("detail_qty_minus").performClick()
        composeTestRule.onNodeWithTag("detail_qty_value").assertTextContains("2")

        composeTestRule.onNodeWithTag("product_detail_list")
            .performScrollToNode(hasTestTag("detail_add_to_cart_btn"))
        composeTestRule.onNodeWithTag("detail_add_to_cart_btn").performClick()
        assertEquals(2, addedQty)

        // Navigate to a related product
        val related = BeautizyCatalog.marketplaceProducts
            .filter { it.id != sampleProduct.id }
            .sortedByDescending { it.categoryId == sampleProduct.categoryId }
            .first()
        composeTestRule.onNodeWithTag("product_detail_list")
            .performScrollToNode(hasTestTag("related_product_${related.id}"))
        composeTestRule.onNodeWithTag("related_product_${related.id}").performClick()
        assertEquals(related.id, openedRelatedId)
    }

    @Test
    fun test04_cartDzdTotalsRoomV3FavoritesCartPersistenceAndPreferencesAcrossRestart() {
        val context: Context = ApplicationProvider.getApplicationContext()

        // 1. Verify CartCheckoutScreen DZD subtotal & grand total calculation + quantity editing
        val prodA = BeautizyCatalog.marketplaceProducts.first { it.id == "prod_elixir_barbarie" }
        val prodB = BeautizyCatalog.marketplaceProducts.first { it.id == "prod_rouge_velours_nude" }
        val deliveryFee = 400 // Oran (wilaya 31) delivery fee in CartCheckoutScreen
        var cartState by mutableStateOf(
            listOf(
                CartItemEntity(productId = prodA.id, quantity = 2),
                CartItemEntity(productId = prodB.id, quantity = 1)
            )
        )

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                CartCheckoutScreen(
                    cartItems = cartState,
                    merchantProducts = emptyList(),
                    orders = emptyList(),
                    selectedWilayaCode = 31, // Oran
                    selectedCommuneName = "Oran",
                    strings = AppStrings.forLang("fr"),
                    onUpdateQuantity = { pId, newQty ->
                        cartState = if (newQty <= 0) {
                            cartState.filterNot { it.productId == pId }
                        } else {
                            cartState.map { if (it.productId == pId) it.copy(quantity = newQty) else it }
                        }
                    },
                    onPlaceOrder = { _, _, _, _, _, _, _ -> }
                )
            }
        }

        val initialSubtotal = (prodA.priceDzd * 2) + prodB.priceDzd
        val initialTotal = initialSubtotal + deliveryFee
        val initialSubtotalStr = formatDzd(initialSubtotal, "DA")
        val initialTotalStr = formatDzd(initialTotal, "DA")

        composeTestRule.onNodeWithTag("cart_checkout_list")
            .performScrollToNode(hasTestTag("cart_subtotal_value"))
        composeTestRule.onNodeWithTag("cart_subtotal_value").assertTextContains(initialSubtotalStr, substring = true)
        composeTestRule.onNodeWithTag("cart_grand_total_value").assertTextContains(initialTotalStr, substring = true)

        // Increment prodB qty from 1 -> 2
        composeTestRule.onNodeWithTag("cart_checkout_list")
            .performScrollToNode(hasTestTag("cart_plus_${prodB.id}"))
        composeTestRule.onNodeWithTag("cart_plus_${prodB.id}").performClick()
        composeTestRule.waitForIdle()

        val updatedSubtotal = (prodA.priceDzd * 2) + (prodB.priceDzd * 2)
        val updatedTotal = updatedSubtotal + deliveryFee
        val updatedSubtotalStr = formatDzd(updatedSubtotal, "DA")
        val updatedTotalStr = formatDzd(updatedTotal, "DA")

        composeTestRule.onNodeWithTag("cart_checkout_list")
            .performScrollToNode(hasTestTag("cart_grand_total_value"))
        composeTestRule.onNodeWithTag("cart_subtotal_value").assertTextContains(updatedSubtotalStr, substring = true)
        composeTestRule.onNodeWithTag("cart_grand_total_value").assertTextContains(updatedTotalStr, substring = true)

        // 2. Verify real Room v3 persistence across simulated restart (close + reopen DB)
        val dbName = "beautizy_phase4_persistence_test.db"
        context.deleteDatabase(dbName)
        runBlocking {
            val db1 = Room.databaseBuilder(context, BeautizyDatabase::class.java, dbName)
                .allowMainThreadQueries()
                .build()
            db1.dao().insertFavorite(FavoriteEntity(itemId = "prod_parfum_jasmin", itemType = "PRODUCT"))
            db1.dao().upsertCartItem(CartItemEntity(productId = "prod_parfum_jasmin", quantity = 3))
            db1.close()

            // Reopen database (simulates app kill & restart)
            val db2 = Room.databaseBuilder(context, BeautizyDatabase::class.java, dbName)
                .allowMainThreadQueries()
                .build()
            val persistedFavs = db2.dao().getAllFavorites().first()
            val persistedCart = db2.dao().getAllCartItems().first()
            assertTrue(persistedFavs.any { it.itemId == "prod_parfum_jasmin" && it.itemType == "PRODUCT" })
            assertEquals(3, persistedCart.firstOrNull { it.productId == "prod_parfum_jasmin" }?.quantity)

            // Verify all 18 Room tables remain intact
            val cursor = db2.openHelper.readableDatabase.query(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%' AND name NOT LIKE 'room_%'"
            )
            val tables = mutableSetOf<String>()
            while (cursor.moveToNext()) {
                tables.add(cursor.getString(0))
            }
            cursor.close()
            assertEquals(18, tables.size)
            db2.close()
        }
        context.deleteDatabase(dbName)

        // 3. Verify DzUiPreferencesRepository theme & render tier persistence across new instance
        runBlocking {
            val repo1 = DzUiPreferencesRepository(context)
            repo1.setThemePreset(DzThemePreset.WARM_LUXE)
            repo1.setRenderTier(DzRenderTier.REALISTIC)

            val repo2 = DzUiPreferencesRepository(context)
            val reloaded = repo2.uiPreferencesFlow.first()
            assertEquals(DzThemePreset.WARM_LUXE, reloaded.themePreset)
            assertEquals(DzRenderTier.REALISTIC, reloaded.renderTier)
            assertFalse(reloaded.isAutoDetectedTier)

            // Restore defaults cleanly
            repo2.setThemePreset(DzThemePreset.BEAUTY_LUXURY)
            repo2.resetRenderTierToAuto()
        }
    }

    @Test
    fun test05_profileActivitySummaryProCapabilitiesAndThemesRenderTiers() {
        var activePreset by mutableStateOf(DzThemePreset.BEAUTY_LUXURY)
        var activeDark by mutableStateOf(false)
        var activeTier by mutableStateOf(DzRenderTier.LITE)
        var showPro by mutableStateOf(false)
        var apptsClicked = false
        var cartClicked = false
        var merchantBridgeClicked = false
        var observedPreset: DzThemePreset? = null
        var observedTier: DzRenderTier? = null

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = activeDark,
                isArabic = false,
                themePreset = activePreset,
                renderTier = activeTier
            ) {
                observedPreset = LocalDzDesignTokens.current.preset
                observedTier = LocalDzRenderTier.current
                if (!showPro) {
                    ProfileSettingsScreen(
                        userPrefs = UserPreferencesState(),
                        strings = AppStrings.forLang("fr"),
                        favoritesCount = 4,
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
                        onOpenOnboarding = {},
                        appointmentsCount = 2,
                        ordersCount = 1,
                        cartCount = 3,
                        onOpenAppointments = { apptsClicked = true },
                        onOpenCart = { cartClicked = true }
                    )
                } else {
                    ProDashboardScreen(
                        strings = AppStrings.forLang("fr"),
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
                        onRegisterEstablishment = { _, _, _, _ -> },
                        onOpenMerchantSpace = { merchantBridgeClicked = true }
                    )
                }
            }
        }

        // Verify Profile Activity & History cards
        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("profile_activity_appointments_card"))
        composeTestRule.onNodeWithTag("profile_activity_appointments_card").assertIsDisplayed().performClick()
        assertTrue(apptsClicked)
        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("profile_activity_cart_card"))
        composeTestRule.onNodeWithTag("profile_activity_cart_card").assertIsDisplayed().performClick()
        assertTrue(cartClicked)
        assertEquals(DzThemePreset.BEAUTY_LUXURY, observedPreset)
        assertEquals(DzRenderTier.LITE, observedTier)

        // Switch to ProDashboard + WARM_LUXE + Dark + REALISTIC
        activePreset = DzThemePreset.WARM_LUXE
        activeDark = true
        activeTier = DzRenderTier.REALISTIC
        showPro = true
        composeTestRule.waitForIdle()

        assertEquals(DzThemePreset.WARM_LUXE, observedPreset)
        assertEquals(DzRenderTier.REALISTIC, observedTier)
        composeTestRule.onNodeWithTag("pro_overview_list")
            .performScrollToNode(hasTestTag("pro_open_merchant_space_btn"))
        composeTestRule.onNodeWithTag("pro_capabilities_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pro_open_merchant_space_btn").assertIsDisplayed().performClick()
        assertTrue(merchantBridgeClicked)
    }
}
