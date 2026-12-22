package com.example

import android.content.Context
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.BeautizyCatalog
import com.example.data.BeautizyPreferencesRepository
import com.example.data.BusinessRole
import com.example.data.CustomerAccessPolicy
import com.example.data.RoleSecurityManager
import com.example.data.UserPreferencesState
import com.example.ui.screens.EstablishmentDetailScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.WelcomeAuthGateScreen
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

/**
 * Customers must not see staff workspaces or technical wording, and visitors without an
 * account browse freely but cannot see salon phone numbers and street addresses.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CustomerAccessAndTechnicalDetailsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val guest = UserPreferencesState(languageCode = "fr", isLoggedIn = false, hasRegisteredProfile = false)
    private val registered = guest.copy(hasRegisteredProfile = true)
    private val staff = UserPreferencesState(
        languageCode = "fr",
        authorizedRolesCsv = "CUSTOMER,PROFESSIONAL,MERCHANT,ADMIN"
    )

    @Test
    fun guestAndRegisteredCustomersAreToldApart() {
        assertTrue(CustomerAccessPolicy.isGuest(guest))
        assertFalse(CustomerAccessPolicy.canSeeEstablishmentContacts(guest))
        assertTrue(CustomerAccessPolicy.canSeeEstablishmentContacts(registered))
        assertTrue(CustomerAccessPolicy.canSeeEstablishmentContacts(guest.copy(isLoggedIn = true)))
    }

    @Test
    fun onlyGrantedWorkspacesAreOffered() {
        assertEquals(listOf(BusinessRole.CUSTOMER), RoleSecurityManager.switchableRoles(guest))
        assertFalse(RoleSecurityManager.showsWorkspaceSwitcher(guest))
        assertFalse(RoleSecurityManager.canOpenWorkspace(guest, BusinessRole.PROFESSIONAL))
        assertFalse(RoleSecurityManager.canOpenWorkspace(guest, BusinessRole.ADMIN))

        assertTrue(RoleSecurityManager.showsWorkspaceSwitcher(staff))
        assertTrue(RoleSecurityManager.canOpenWorkspace(staff, BusinessRole.PROFESSIONAL))
        assertTrue(RoleSecurityManager.canOpenWorkspace(staff, BusinessRole.MERCHANT))
        assertTrue(RoleSecurityManager.canOpenWorkspace(staff, BusinessRole.ADMIN))
    }

    private fun showSettings(prefs: UserPreferencesState) {
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                ProfileSettingsScreen(
                    userPrefs = prefs,
                    strings = AppStrings.forLang("fr"),
                    favoritesCount = 0,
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
        composeTestRule.waitForIdle()
    }

    private fun settingsListReaches(tag: String): Boolean = runCatching {
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
    }.isSuccess

    @Test
    fun customerSettingsShowNoStaffWorkspaceButtons() {
        showSettings(guest)
        assertTrue(settingsListReaches("profile_reopen_onboarding_btn"))
        assertFalse(settingsListReaches("profile_open_pro_dashboard_btn"))
        assertFalse(settingsListReaches("profile_open_merchant_btn"))
        assertFalse(settingsListReaches("profile_open_admin_btn"))
        assertFalse(settingsListReaches("role_tab_PROFESSIONAL"))
    }

    @Test
    fun grantedStaffStillReachTheirWorkspaces() {
        showSettings(staff)
        assertTrue(settingsListReaches("profile_open_pro_dashboard_btn"))
        assertTrue(settingsListReaches("profile_open_merchant_btn"))
        assertTrue(settingsListReaches("profile_open_admin_btn"))
    }

    private fun showSalon(showContacts: Boolean, onRequestAccount: () -> Unit = {}) {
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                EstablishmentDetailScreen(
                    establishment = BeautizyCatalog.establishments.first(),
                    customProServices = emptyList(),
                    proGallery = emptyList(),
                    strings = AppStrings.forLang("fr"),
                    isFavorite = false,
                    onToggleFavorite = {},
                    onSelectServiceForBooking = {},
                    onOpenProfessional = {},
                    onOpenFullGallery = {},
                    showContactDetails = showContacts,
                    onRequestAccount = onRequestAccount
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun guestDoesNotSeeTheSalonPhoneNumber() {
        var askedForAccount = false
        val salon = BeautizyCatalog.establishments.first()
        showSalon(showContacts = false, onRequestAccount = { askedForAccount = true })

        composeTestRule.onNodeWithText(salon.phone).assertDoesNotExist()
        composeTestRule.onNodeWithText(salon.addressFr).assertDoesNotExist()
        // Services, booking, team and hours are for customers with an account too.
        composeTestRule.onNodeWithTag("est_direct_book_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("est_working_hours_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("est_detail_tab_0").assertDoesNotExist()
        composeTestRule.onNodeWithTag("est_detail_lazy_column")
            .performScrollToNode(hasTestTag("members_only_register_btn"))
        composeTestRule.onNodeWithTag("members_only_register_btn").performClick()
        assertTrue(askedForAccount)
    }

    @Test
    fun registeredCustomerSeesTheSalonPhoneNumber() {
        val salon = BeautizyCatalog.establishments.first()
        showSalon(showContacts = true)

        composeTestRule.onNodeWithText(salon.phone).assertExists()
        composeTestRule.onNodeWithTag("est_contact_signin_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("members_only_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("est_direct_book_btn").assertExists()
    }

    @Test
    fun welcomeScreenOffersSignInRegisterAndGuestBrowsing() {
        var signIn = false
        var register = false
        var guestBrowse = false
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                WelcomeAuthGateScreen(
                    strings = AppStrings.forLang("fr"),
                    onSignIn = { signIn = true },
                    onRegister = { register = true },
                    onBrowseAsGuest = { guestBrowse = true }
                )
            }
        }
        composeTestRule.onNodeWithTag("welcome_sign_in_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("welcome_register_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("welcome_guest_btn").performScrollTo().performClick()
        assertTrue(signIn)
        assertTrue(register)
        assertTrue(guestBrowse)
    }

    @Test
    fun savingAProfileRegistersAndSigningOutReturnsToVisitor() {
        val context: Context = ApplicationProvider.getApplicationContext()
        runBlocking {
            val repo = BeautizyPreferencesRepository(context)
            repo.updateProfile("Test Client", "+213 555 12 34 56", "client@example.dz")
            assertTrue(repo.preferencesFlow.first().hasRegisteredProfile)

            repo.updateAccount(false, "Invité BEAUTIZY DZ", "+213 ", "")
            assertFalse(repo.preferencesFlow.first().hasRegisteredProfile)
        }
    }
}
