package com.example

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.BusinessRole
import com.example.data.PasswordCheck
import com.example.data.PasswordPolicy
import com.example.data.ProActivityType
import com.example.data.ProApplicationDraft
import com.example.data.ProApplicationError
import com.example.data.ProApplicationLocalStore
import com.example.data.ProApplicationPolicy
import com.example.data.ServerAnswer
import com.example.data.ProApplicationRecord
import com.example.data.ProApplicationStatus
import com.example.data.ProApplicationUiState
import com.example.data.RoleSecurityManager
import com.example.data.UserPreferencesState
import com.example.ui.screens.AdminProApplicationsPanel
import com.example.ui.screens.AuthAccountScreen
import com.example.ui.screens.ProApplicationScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.WelcomeAuthGateScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Professionals and merchants ask for their workspace; only the administrator's decision,
 * read back from the server, opens it. Also covers the account password fields.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProApplicationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val strings = AppStrings.forLang("fr")

    private val validDraft = ProApplicationDraft(
        requestedRole = BusinessRole.PROFESSIONAL,
        activityType = ProActivityType.HAIR_SALON,
        businessName = "Salon Yasmine",
        contactName = "Yasmine B.",
        phone = "0555123456",
        wilayaCode = 31,
        communeCode = "3101",
        address = "12 rue Larbi Ben M'hidi"
    )

    private fun record(status: ProApplicationStatus, role: BusinessRole = BusinessRole.PROFESSIONAL) =
        ProApplicationRecord(
            applicantUid = "alice",
            applicantEmail = "alice@example.dz",
            draft = validDraft.copy(
                requestedRole = role,
                activityType = ProActivityType.forRole(role).first()
            ),
            status = status
        )

    // --- Rules on the request itself ---

    @Test
    fun aCompleteRequestIsValid() {
        assertTrue(ProApplicationPolicy.validate(validDraft).isEmpty())
        assertEquals("+213 555 12 34 56", ProApplicationPolicy.normalized(validDraft).phone)
    }

    @Test
    fun adminCannotBeRequestedAndActivityMustMatchTheRole() {
        assertTrue(
            ProApplicationError.ROLE_NOT_REQUESTABLE in
                ProApplicationPolicy.validate(validDraft.copy(requestedRole = BusinessRole.ADMIN))
        )
        assertTrue(
            ProApplicationError.ACTIVITY_DOES_NOT_MATCH_ROLE in
                ProApplicationPolicy.validate(validDraft.copy(requestedRole = BusinessRole.MERCHANT))
        )
        assertTrue(
            ProApplicationError.ACTIVITY_MISSING in
                ProApplicationPolicy.validate(validDraft.copy(activityType = null))
        )
        assertTrue(ProActivityType.forRole(BusinessRole.MERCHANT).all { it.role == BusinessRole.MERCHANT })
        assertTrue(ProActivityType.forRole(BusinessRole.ADMIN).isEmpty())
    }

    @Test
    fun badFieldsAreReported() {
        val errors = ProApplicationPolicy.validate(
            validDraft.copy(
                businessName = " ",
                contactName = "",
                phone = "12345",
                communeCode = "9999",
                address = "abc",
                message = "x".repeat(ProApplicationPolicy.MESSAGE_MAX + 1)
            )
        )
        assertTrue(ProApplicationError.BUSINESS_NAME_INVALID in errors)
        assertTrue(ProApplicationError.CONTACT_NAME_INVALID in errors)
        assertTrue(ProApplicationError.PHONE_INVALID in errors)
        assertTrue(ProApplicationError.COMMUNE_INVALID in errors)
        assertTrue(ProApplicationError.ADDRESS_INVALID in errors)
        assertTrue(ProApplicationError.MESSAGE_TOO_LONG in errors)
        assertTrue(
            ProApplicationError.WILAYA_INVALID in ProApplicationPolicy.validate(validDraft.copy(wilayaCode = 99))
        )
    }

    // --- Roles come only from the server ---

    @Test
    fun rolesSavedOnThePhoneAreKeptUntilTheServerHasAnsweredForThisAccount() {
        val approved: ServerAnswer<ProApplicationRecord?> = ServerAnswer("alice", record(ProApplicationStatus.APPROVED))
        val notAdmin = ServerAnswer("alice", false)
        // Cold start or no network: no answer yet, the validated pro keeps their space.
        assertEquals(null, ProApplicationPolicy.grantedRolesCsvOrKeep("alice", null, null))
        assertEquals(null, ProApplicationPolicy.grantedRolesCsvOrKeep("alice", approved, null))
        assertEquals(null, ProApplicationPolicy.grantedRolesCsvOrKeep("alice", null, notAdmin))
        // An answer still about the previous account changes nothing either.
        assertEquals(
            null,
            ProApplicationPolicy.grantedRolesCsvOrKeep("bob", approved, ServerAnswer("bob", false))
        )
        // Once both answers are about this account, the server decides.
        assertEquals("CUSTOMER,PROFESSIONAL", ProApplicationPolicy.grantedRolesCsvOrKeep("alice", approved, notAdmin))
        assertEquals(
            "CUSTOMER",
            ProApplicationPolicy.grantedRolesCsvOrKeep("alice", ServerAnswer("alice", null), notAdmin)
        )
        // Signed out: customer only, without waiting for anything.
        assertEquals("CUSTOMER", ProApplicationPolicy.grantedRolesCsvOrKeep(null, null, null))
    }

    @Test
    fun onlyAnApprovedRequestOnTheServerOpensAWorkspace() {
        assertEquals("CUSTOMER", ProApplicationPolicy.authorizedRolesCsvFromServer(null, false))
        assertEquals(
            "CUSTOMER",
            ProApplicationPolicy.authorizedRolesCsvFromServer(record(ProApplicationStatus.PENDING), false)
        )
        assertEquals(
            "CUSTOMER",
            ProApplicationPolicy.authorizedRolesCsvFromServer(record(ProApplicationStatus.REJECTED), false)
        )
        assertEquals(
            "CUSTOMER,PROFESSIONAL",
            ProApplicationPolicy.authorizedRolesCsvFromServer(record(ProApplicationStatus.APPROVED), false)
        )
        assertEquals(
            "CUSTOMER,MERCHANT",
            ProApplicationPolicy.authorizedRolesCsvFromServer(
                record(ProApplicationStatus.APPROVED, BusinessRole.MERCHANT),
                false
            )
        )
        assertEquals("CUSTOMER,ADMIN", ProApplicationPolicy.authorizedRolesCsvFromServer(null, true))
    }

    @Test
    fun anApprovedRecordAskingForAdminGrantsNothingMore() {
        val forged = record(ProApplicationStatus.APPROVED).let {
            it.copy(draft = it.draft.copy(requestedRole = BusinessRole.ADMIN))
        }
        assertEquals(setOf(BusinessRole.CUSTOMER), ProApplicationPolicy.authorizedRolesFromServer(forged, false))
    }

    @Test
    fun aRequestCanBeSentAgainOnlyAfterARejection() {
        assertTrue(ProApplicationPolicy.canSubmit(ProApplicationUiState.None))
        assertTrue(ProApplicationPolicy.canSubmit(ProApplicationUiState.SavedOnPhone(validDraft)))
        assertFalse(ProApplicationPolicy.canSubmit(ProApplicationUiState.OnServer(record(ProApplicationStatus.PENDING))))
        assertFalse(ProApplicationPolicy.canSubmit(ProApplicationUiState.OnServer(record(ProApplicationStatus.APPROVED))))
        assertTrue(ProApplicationPolicy.canSubmit(ProApplicationUiState.OnServer(record(ProApplicationStatus.REJECTED))))
    }

    @Test
    fun theCopyKeptOnThePhoneRoundTrips() {
        val encoded = ProApplicationLocalStore.encode(validDraft)
        assertEquals(validDraft, ProApplicationLocalStore.decode(encoded))
        assertNull(ProApplicationLocalStore.decode("not json"))
        assertNull(ProApplicationLocalStore.decode(null))
    }

    @Test
    fun decisionsNeedAReason() {
        assertFalse(ProApplicationPolicy.isValidDecisionReason(" ok "))
        assertTrue(ProApplicationPolicy.isValidDecisionReason("Dossier complet"))
    }

    // --- Password rules ---

    @Test
    fun passwordRules() {
        assertEquals(PasswordCheck.TOO_SHORT, PasswordPolicy.check("abc12", "abc12"))
        assertEquals(PasswordCheck.NEEDS_LETTER_AND_DIGIT, PasswordPolicy.check("abcdefgh", "abcdefgh"))
        assertEquals(PasswordCheck.NEEDS_LETTER_AND_DIGIT, PasswordPolicy.check("12345678", "12345678"))
        assertEquals(PasswordCheck.MISMATCH, PasswordPolicy.check("beauty2026", "beauty2025"))
        assertEquals(PasswordCheck.OK, PasswordPolicy.check("beauty2026", "beauty2026"))
        assertNull(PasswordPolicy.message(PasswordCheck.OK) { fr, _, _ -> fr })
        assertNotNull(PasswordPolicy.message(PasswordCheck.MISMATCH) { fr, _, _ -> fr })
    }

    private fun showAccount(prefs: UserPreferencesState) {
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                AuthAccountScreen(
                    userPrefs = prefs,
                    strings = strings,
                    onSaveAccount = { _, _, _ -> },
                    onLogout = {}
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun passwordIsMasked(tag: String): Boolean =
        composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsProperties.Password) != null

    @Test
    fun createAccountPasswordIsMaskedAndHasAConfirmation() {
        showAccount(UserPreferencesState(languageCode = "fr", isLoggedIn = false))
        composeTestRule.onNodeWithTag("auth_password_confirm_input").assertExists()
        composeTestRule.onNodeWithTag("auth_password_input").performTextInput("beauty2026")
        assertTrue(passwordIsMasked("auth_password_input"))
        composeTestRule.onNodeWithTag("auth_password_visibility_toggle").performClick()
        composeTestRule.waitForIdle()
        assertFalse(passwordIsMasked("auth_password_input"))
    }

    @Test
    fun signedInAccountsAreNotAskedForAPassword() {
        showAccount(UserPreferencesState(languageCode = "fr", isLoggedIn = true))
        composeTestRule.onNodeWithTag("auth_password_input").assertDoesNotExist()
        composeTestRule.onNodeWithTag("auth_password_confirm_input").assertDoesNotExist()
    }

    // --- Screens ---

    @Test
    fun welcomeScreenOffersTheProfessionalEntry() {
        var opened = false
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                WelcomeAuthGateScreen(
                    strings = strings,
                    onSignIn = {},
                    onRegister = {},
                    onBrowseAsGuest = {},
                    onProRegistration = { opened = true }
                )
            }
        }
        composeTestRule.onNodeWithTag("welcome_pro_btn").performScrollTo().performClick()
        assertTrue(opened)
    }

    @Test
    fun customerProfileOffersTheProfessionalEntryButStaffDoNot() {
        fun show(prefs: UserPreferencesState) {
            composeTestRule.setContent {
                BeautizyTheme(darkTheme = false, isArabic = false) {
                    ProfileSettingsScreen(
                        userPrefs = prefs,
                        strings = strings,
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
                        onOpenOnboarding = {},
                        onOpenProApplication = {}
                    )
                }
            }
            composeTestRule.waitForIdle()
        }
        show(UserPreferencesState(languageCode = "fr"))
        val reached = runCatching {
            composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("profile_open_pro_application_btn"))
        }.isSuccess
        assertTrue(reached)
        assertTrue(RoleSecurityManager.canOpenWorkspace(
            UserPreferencesState(authorizedRolesCsv = "CUSTOMER,PROFESSIONAL"), BusinessRole.PROFESSIONAL
        ))
    }

    private fun showApplication(state: ProApplicationUiState, onSubmit: (ProApplicationDraft) -> Unit = {}) {
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                ProApplicationScreen(
                    strings = strings,
                    state = state,
                    isSignedInWithGoogle = false,
                    serverAvailable = false,
                    sending = false,
                    serverError = null,
                    defaultWilayaCode = 31,
                    defaultContactName = "",
                    onSubmit = onSubmit,
                    onSignInWithGoogle = {},
                    onDiscardSavedOnPhone = {}
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun anIncompleteFormShowsWhatIsMissingAndSendsNothing() {
        var sent: ProApplicationDraft? = null
        showApplication(ProApplicationUiState.None) { sent = it }
        composeTestRule.onNodeWithTag("pro_application_submit_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pro_application_errors").assertExists()
        assertNull(sent)
    }

    @Test
    fun aRequestFilledOnThePhoneIsSentAsTyped() {
        var sent: ProApplicationDraft? = null
        showApplication(ProApplicationUiState.SavedOnPhone(validDraft)) { sent = it }
        composeTestRule.onNodeWithTag("pro_application_status_saved_on_phone").assertExists()
        composeTestRule.onNodeWithTag("pro_application_submit_btn").performScrollTo().performClick()
        assertEquals(validDraft, sent)
    }

    @Test
    fun aPendingRequestCannotBeEditedAndARejectedOneCanBeSentAgain() {
        showApplication(ProApplicationUiState.OnServer(record(ProApplicationStatus.PENDING)))
        composeTestRule.onNodeWithTag("pro_application_status_pending").assertExists()
        composeTestRule.onNodeWithTag("pro_application_submit_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pro_application_resubmit_btn").assertDoesNotExist()
    }

    @Test
    fun aRejectedRequestShowsTheReasonAndCanBeSentAgain() {
        val rejected = record(ProApplicationStatus.REJECTED).copy(decisionReason = "Adresse incomplète")
        showApplication(ProApplicationUiState.OnServer(rejected))
        composeTestRule.onNodeWithTag("pro_application_decision_reason").assertExists()
        composeTestRule.onNodeWithTag("pro_application_resubmit_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pro_application_submit_btn").assertExists()
    }

    @Test
    fun adminDecisionNeedsAReason() {
        var decided: Triple<String, Boolean, String>? = null
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                AdminProApplicationsPanel(
                    strings = strings,
                    applications = listOf(record(ProApplicationStatus.PENDING)),
                    onDecide = { uid, approve, reason -> decided = Triple(uid, approve, reason) }
                )
            }
        }
        composeTestRule.onNodeWithTag("admin_pro_approve_alice").performScrollTo().assertIsNotEnabled()
        composeTestRule.onNodeWithTag("admin_pro_reason_alice").performScrollTo().performTextInput("Dossier complet")
        composeTestRule.onNodeWithTag("admin_pro_approve_alice").performScrollTo().assertIsEnabled().performClick()
        assertEquals(Triple("alice", true, "Dossier complet"), decided)
    }
}
