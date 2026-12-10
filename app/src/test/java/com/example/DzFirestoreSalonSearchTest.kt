package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.AlgeriaGeoData
import com.example.data.BeautizyCatalog
import com.example.data.FirestoreEstablishmentDoc
import com.example.data.FirestoreEstablishmentRepository
import com.example.data.filterEstablishments
import com.example.data.filterEstablishmentsByQueryAndWilaya
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.screens.FirestoreSalonsScreen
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
class DzFirestoreSalonSearchTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun test01_filterEstablishmentsByNameLocationAndAll58Wilayas() {
        assertEquals(58, AlgeriaGeoData.allWilayas.size)

        // Generate one test salon per Algerian wilaya (01..58)
        val all58Salons = AlgeriaGeoData.allWilayas.map { wilaya ->
            FirestoreEstablishmentDoc(
                id = "est_w_${wilaya.codeStr}",
                nameFr = "Salon ${wilaya.nameFr}",
                nameAr = "صالون ${wilaya.nameAr}",
                nameEn = "Salon ${wilaya.nameEn}",
                wilayaCode = wilaya.code.toLong(),
                communeNameFr = wilaya.featuredCommunes.firstOrNull()?.nameFr ?: wilaya.nameFr,
                communeNameAr = wilaya.featuredCommunes.firstOrNull()?.nameAr ?: wilaya.nameAr,
                communeNameEn = wilaya.featuredCommunes.firstOrNull()?.nameEn ?: wilaya.nameEn,
                addressFr = "Centre ${wilaya.nameFr}",
                rating = 4.9,
                reviewCount = 42L,
                phone = "+213 550 00 00 ${wilaya.codeStr}",
                startingPriceDzd = 2500L
            ).toEstablishment()
        }

        // Verify filtering by wilaya code works for every single one of the 58 wilayas
        for (wilaya in AlgeriaGeoData.allWilayas) {
            val filtered = filterEstablishmentsByQueryAndWilaya(
                establishments = all58Salons,
                query = "",
                wilayaCode = wilaya.code
            )
            assertEquals(1, filtered.size)
            assertEquals(wilaya.code, filtered.first().wilayaCode)
        }

        // Verify filtering by wilaya name/code string in search query (including 58 - El Meniaa)
        val meniaaByName = filterEstablishmentsByQueryAndWilaya(
            establishments = all58Salons,
            query = "El Meniaa",
            wilayaCode = null
        )
        assertEquals(1, meniaaByName.size)
        assertEquals(58, meniaaByName.first().wilayaCode)

        val algerByCode = filterEstablishmentsByQueryAndWilaya(
            establishments = all58Salons,
            query = "16",
            wilayaCode = null
        )
        assertTrue(algerByCode.any { it.wilayaCode == 16 })

        // Verify location commune filtering against catalog fallback
        val hydraResults = filterEstablishmentsByQueryAndWilaya(
            establishments = BeautizyCatalog.establishments,
            query = "Hydra",
            wilayaCode = null
        )
        assertEquals(1, hydraResults.size)
        assertEquals("est_alger_hydra_luxe", hydraResults.first().id)

        // Verify fallback helper filters cleanly
        assertEquals(
            BeautizyCatalog.establishments.size,
            FirestoreEstablishmentRepository.fallbackEstablishmentsForWilaya(null).size
        )
        assertTrue(
            FirestoreEstablishmentRepository.fallbackEstablishmentsForWilaya(25)
                .all { it.wilayaCode == 25 }
        )
        assertTrue(
            FirestoreEstablishmentRepository.fallbackEstablishmentsForWilaya(58).isEmpty()
        )
    }

    @Test
    fun test02_searchBarFiltersByNameAndLocation_andOpensFilteredSalonDetail() {
        var openedSalonId: String? = null
        val salons = BeautizyCatalog.establishments

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                FirestoreSalonsScreen(
                    strings = AppStrings.forLang("fr"),
                    onOpenEstablishment = { openedSalonId = it },
                    establishmentsOverride = salons
                )
            }
        }

        composeTestRule.onNodeWithTag("firestore_salon_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("firestore_salon_card_est_oran_vero_akid").assertIsDisplayed()

        // Filter by location ("Constantine")
        composeTestRule.onNodeWithTag("firestore_salon_search_input")
            .performTextInput("Constantine")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("firestore_salon_card_est_constantine_cirta")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("est_constantine_cirta", openedSalonId)
    }

    @Test
    fun test03_wilaya58PickerSheetFiltersAnyWilaya_andResetRestoresAllSalons() {
        val salons = BeautizyCatalog.establishments

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                FirestoreSalonsScreen(
                    strings = AppStrings.forLang("fr"),
                    onOpenEstablishment = {},
                    establishmentsOverride = salons
                )
            }
        }

        // Open 58-wilaya picker modal sheet
        composeTestRule.onNodeWithTag("firestore_wilaya_picker_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("firestore_wilaya_sheet").assertIsDisplayed()

        // Search for wilaya 58 (El Meniaa) in sheet
        composeTestRule.onNodeWithTag("firestore_wilaya_sheet_search").performTextInput("58")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("firestore_wilaya_option_58")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        // No seeded salon in wilaya 58 -> empty state displayed
        composeTestRule.onNodeWithTag("firestore_salons_empty_state").assertIsDisplayed()

        // Reset via clear filters button
        composeTestRule.onNodeWithTag("firestore_clear_filters_btn").performClick()
        composeTestRule.waitForIdle()

        // Salons restored
        composeTestRule.onNodeWithTag("firestore_salon_card_est_oran_vero_akid").assertIsDisplayed()

        // Filter via quick chip for Alger (16)
        composeTestRule.onNodeWithTag("firestore_wilaya_chip_16").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("firestore_salon_card_est_alger_hydra_luxe").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("firestore_salon_card_est_oran_vero_akid")
            .assertCountEquals(0)
    }

    @Test
    fun test04_arabicRtlSearchByArabicLocationWorksCleanly() {
        val salons = BeautizyCatalog.establishments

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = true,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.LITE
            ) {
                FirestoreSalonsScreen(
                    strings = AppStrings.forLang("ar"),
                    onOpenEstablishment = {},
                    establishmentsOverride = salons
                )
            }
        }

        composeTestRule.onNodeWithTag("firestore_salon_search_input")
            .performTextInput("حيدرة")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("firestore_salon_card_est_alger_hydra_luxe")
            .assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("firestore_salon_card_est_constantine_cirta")
            .assertCountEquals(0)
    }

    @Test
    fun test05_filterEstablishmentsByBeautyCategoriesAndFirestoreDocMapping() {
        val customDoc = FirestoreEstablishmentDoc(
            id = "est_firestore_skincare",
            nameFr = "Atelier Derma Oran",
            wilayaCode = 31L,
            communeNameFr = "Oran",
            addressFr = "Centre Ville",
            categoryIds = listOf("cat_visage", "cat_onglerie"),
            rating = 4.9,
            reviewCount = 30L,
            phone = "+213 41 10 20 30",
            startingPriceDzd = 3000L
        ).toEstablishment()

        assertEquals(listOf("cat_visage", "cat_onglerie"), customDoc.categoryIds)

        val hairResults = filterEstablishments(
            establishments = BeautizyCatalog.establishments,
            query = "",
            wilayaCode = null,
            categoryId = "cat_coiffure"
        )
        assertTrue(hairResults.isNotEmpty())
        assertTrue(hairResults.all { it.categoryIds.contains("cat_coiffure") })

        val nailsFallback = FirestoreEstablishmentRepository.fallbackEstablishmentsForFilters(
            wilayaCode = null,
            categoryId = "cat_onglerie"
        )
        assertEquals(2, nailsFallback.size)
        assertTrue(nailsFallback.all { it.categoryIds.contains("cat_onglerie") })

        val combined = filterEstablishments(
            establishments = BeautizyCatalog.establishments,
            query = "Hydra",
            wilayaCode = 16,
            categoryId = "cat_hammam"
        )
        assertEquals(1, combined.size)
        assertEquals("est_alger_hydra_luxe", combined.first().id)
    }

    @Test
    fun test06_horizontalBeautyCategoryFilterList_filtersHairSkinCareNailsAndSpa() {
        val salons = BeautizyCatalog.establishments

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                FirestoreSalonsScreen(
                    strings = AppStrings.forLang("en"),
                    onOpenEstablishment = {},
                    establishmentsOverride = salons
                )
            }
        }

        // Verify horizontal filter list and primary category labels exist
        composeTestRule.onNodeWithTag("firestore_category_filter_list").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hair").assertIsDisplayed()
        composeTestRule.onNodeWithText("Skin Care").assertIsDisplayed()

        // Scroll to & select Nails
        composeTestRule.onNodeWithTag("firestore_category_filter_list")
            .performScrollToNode(hasTestTag("firestore_category_chip_cat_onglerie"))
        composeTestRule.onNodeWithTag("firestore_category_chip_cat_onglerie")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("firestore_salon_card_est_oran_vero_akid").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("firestore_salon_card_est_oran_dar_elhanna")
            .assertCountEquals(0)

        // Select Spa
        composeTestRule.onNodeWithTag("firestore_category_filter_list")
            .performScrollToNode(hasTestTag("firestore_category_chip_cat_hammam"))
        composeTestRule.onNodeWithTag("firestore_category_chip_cat_hammam")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("firestore_salon_card_est_oran_dar_elhanna").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("firestore_salon_card_est_oran_senia_barber")
            .assertCountEquals(0)

        // Reset via "All" chip
        composeTestRule.onNodeWithTag("firestore_category_filter_list")
            .performScrollToNode(hasTestTag("firestore_category_chip_all"))
        composeTestRule.onNodeWithTag("firestore_category_chip_all").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("firestore_salon_card_est_oran_vero_akid").assertIsDisplayed()
        composeTestRule.onNodeWithTag("firestore_salons_lazy_column")
            .performScrollToNode(hasTestTag("firestore_salon_card_est_oran_senia_barber"))
        composeTestRule.onNodeWithTag("firestore_salon_card_est_oran_senia_barber").assertIsDisplayed()
    }
}
