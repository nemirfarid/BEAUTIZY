package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.BeautizyCatalog
import com.example.data.BusinessRole
import com.example.data.ProActivityType
import com.example.data.ProApplicationDraft
import com.example.data.ProApplicationPolicy
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.screens.BookingWizardScreen
import com.example.ui.screens.VictoryCelebration
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * UX laws: victory screen at the end of a journey (peak-end rule), visible progress
 * (goal gradient) and a confirm button that is always reachable (Fitts).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UxLawsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val strings = AppStrings.forLang("fr")

    @Test
    fun proRequestProgressCountsOnlyFilledRequiredItems() {
        val empty = ProApplicationDraft(requestedRole = BusinessRole.PROFESSIONAL)
        assertEquals(0, ProApplicationPolicy.completedRequiredItems(empty))

        val full = ProApplicationDraft(
            requestedRole = BusinessRole.PROFESSIONAL,
            activityType = ProActivityType.HAIR_SALON,
            businessName = "Salon Yasmine",
            contactName = "Yasmine B.",
            phone = "0555123456",
            wilayaCode = 31,
            communeCode = "3101",
            address = "12 rue Larbi Ben M'hidi"
        )
        assertEquals(
            ProApplicationPolicy.REQUIRED_ITEMS,
            ProApplicationPolicy.completedRequiredItems(full)
        )

        val noPhone = full.copy(phone = "12")
        assertEquals(
            ProApplicationPolicy.REQUIRED_ITEMS - 1,
            ProApplicationPolicy.completedRequiredItems(noPhone)
        )
    }

    @Test
    fun firstNameIsTakenFromTheFullName() {
        assertEquals("Amira", firstNameOf("  Amira   Benali "))
        assertEquals("", firstNameOf("   "))
    }

    @Test
    fun victoryScreenShowsCheckRecapAndNextStep() {
        var clicked = false
        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.WARM_LUXE,
                renderTier = DzRenderTier.BALANCED
            ) {
                VictoryCelebration(
                    title = "Bienvenue, Amira !",
                    subtitle = "Ton compte est prêt.",
                    recap = listOf("Salon" to "Salon Yasmine"),
                    primaryLabel = "Trouver un salon",
                    onPrimary = { clicked = true }
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(2_500)
        composeTestRule.onNodeWithTag("victory_check").assertIsDisplayed()
        composeTestRule.onNodeWithTag("victory_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("victory_recap").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("victory_primary_btn").performClick()
        assertTrue(clicked)
    }

    @Test
    fun bookingConfirmButtonIsVisibleWithoutScrollingAndEndsOnVictory() {
        val est = BeautizyCatalog.establishments.first()
        val initialService = BeautizyCatalog.services.first { it.establishmentId == est.id }
        val initialPro = BeautizyCatalog.professionals.first { it.establishmentId == est.id }

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.WARM_LUXE,
                renderTier = DzRenderTier.LITE
            ) {
                BookingWizardScreen(
                    establishment = est,
                    initialServiceId = initialService.id,
                    initialProId = initialPro.id,
                    strings = strings,
                    onBookingConfirmed = { _, _, _, _, _, _ -> },
                    onNavigateToAppointments = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("booking_wizard_stepper").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_booking_submit_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("victory_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("victory_recap").performScrollTo().assertIsDisplayed()
        // The next step is pinned below the recap, visible without scrolling.
        composeTestRule.onNodeWithTag("view_my_bookings_after_confirm_btn").assertIsDisplayed()
    }
}
