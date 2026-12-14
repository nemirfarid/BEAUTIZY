package com.example

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import com.example.data.RoleSecurityManager
import com.example.data.UserPreferencesState
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The JSON backup card and the sync diagnostics card are technical tools.
 * Customers, professionals and merchants must never see them; an authorized administrator does.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminDeviceToolsVisibilityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val customer = UserPreferencesState(languageCode = "ar")
    private val admin = UserPreferencesState(
        languageCode = "ar",
        activeRole = "ADMIN",
        authorizedRolesCsv = "CUSTOMER,ADMIN"
    )

    @Test
    fun onlyAnAuthorizedAdministratorSeesTheDeviceTechnicalTools() {
        assertFalse(RoleSecurityManager.canSeeDeviceTechnicalTools(customer))
        assertFalse(
            RoleSecurityManager.canSeeDeviceTechnicalTools(
                UserPreferencesState(activeRole = "PROFESSIONAL", authorizedRolesCsv = "CUSTOMER,PROFESSIONAL")
            )
        )
        assertFalse(
            RoleSecurityManager.canSeeDeviceTechnicalTools(
                UserPreferencesState(activeRole = "MERCHANT", authorizedRolesCsv = "CUSTOMER,MERCHANT")
            )
        )
        // An active ADMIN role that the account was never granted does not count.
        assertFalse(
            RoleSecurityManager.canSeeDeviceTechnicalTools(
                UserPreferencesState(activeRole = "ADMIN", authorizedRolesCsv = "CUSTOMER")
            )
        )
        assertTrue(RoleSecurityManager.canSeeDeviceTechnicalTools(admin))
    }

    private fun showSettings(prefs: UserPreferencesState) {
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = true) {
                ProfileSettingsScreen(
                    userPrefs = prefs,
                    strings = AppStrings.forLang("ar"),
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
        // Scroll to the end of the settings list, where the two cards used to be.
        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("profile_reopen_onboarding_btn"))
        composeTestRule.waitForIdle()
    }

    @Test
    fun customerSettingsHideBackupAndSyncCards() {
        showSettings(customer)
        composeTestRule.onNodeWithTag("profile_reopen_onboarding_btn").assertExists()
        composeTestRule.onNodeWithTag("create_json_backup_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("create_premigration_backup_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("sync_status_check_btn").assertDoesNotExist()
    }

    @Test
    fun administratorSettingsShowBackupAndSyncCards() {
        showSettings(admin)
        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("sync_status_check_btn"))
        composeTestRule.onNodeWithTag("create_json_backup_btn").assertExists()
        composeTestRule.onNodeWithTag("sync_status_check_btn").assertExists()
    }
}
