package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.BeautizyPreferencesRepository
import com.example.data.BusinessRole
import com.example.data.RemoteRoleGrant
import com.example.data.ProtectedPermission
import com.example.data.RoleSecurityManager
import com.example.data.SecurityCheckResult
import com.example.data.UserPreferencesState
import com.example.data.beautizyDataStore
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** LOT 1 — roles come only from roles/{uid}; CUSTOMER by default; never ADMIN by default. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Lot1RoleSecurityTest {

    @Test
    fun freshInstallDefaults_areSignedOutCustomerWithoutFakeProfile() {
        val defaults = UserPreferencesState()
        assertFalse(defaults.isLoggedIn)
        assertEquals("", defaults.userFullName)
        assertEquals("", defaults.userPhone)
        assertEquals("", defaults.userEmail)
        assertEquals("CUSTOMER", defaults.authorizedRolesCsv)
        assertTrue(RoleSecurityManager.canTransitionToRole(defaults, "ADMIN") is SecurityCheckResult.Denied)
        assertTrue(RoleSecurityManager.canTransitionToRole(defaults, "PROFESSIONAL") is SecurityCheckResult.Denied)
        assertTrue(RoleSecurityManager.canTransitionToRole(defaults, "MERCHANT") is SecurityCheckResult.Denied)
    }

    @Test
    fun emptyDataStore_neverGrantsAdmin() = runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.beautizyDataStore.edit { it.clear() }
        val prefs = BeautizyPreferencesRepository(context).preferencesFlow.first()
        assertEquals("CUSTOMER", prefs.authorizedRolesCsv)
        assertFalse(prefs.isLoggedIn)
    }

    @Test
    fun roleDocumentMapping_handlesMissingInactiveUnknownAndValidDocuments() {
        assertEquals(RemoteRoleGrant.CUSTOMER_ONLY, RemoteRoleGrant.fromDocument(null))
        assertEquals(
            RemoteRoleGrant.CUSTOMER_ONLY,
            RemoteRoleGrant.fromDocument(mapOf("roles" to listOf("ADMIN"), "active" to false))
        )
        assertEquals(
            RemoteRoleGrant.CUSTOMER_ONLY,
            RemoteRoleGrant.fromDocument(mapOf("roles" to listOf("ADMIN")))
        )
        assertEquals(
            setOf(BusinessRole.CUSTOMER),
            RemoteRoleGrant.fromDocument(mapOf("roles" to listOf("ROOT", 42), "active" to true)).roles
        )
        val pro = RemoteRoleGrant.fromDocument(
            mapOf(
                "roles" to listOf(" professional "),
                "active" to true,
                "establishmentIds" to listOf("est_a", "", 7)
            )
        )
        assertEquals(setOf(BusinessRole.CUSTOMER, BusinessRole.PROFESSIONAL), pro.roles)
        assertEquals("CUSTOMER,PROFESSIONAL", pro.authorizedRolesCsv)
        assertEquals(listOf("est_a"), pro.establishmentIds)
    }

    @Test
    fun applyRoleGrant_setsServerRoles_andRevocationFallsBackToCustomer() = runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.beautizyDataStore.edit { it.clear() }
        val repo = BeautizyPreferencesRepository(context)

        repo.applyRoleGrant(
            RemoteRoleGrant.fromDocument(
                mapOf("roles" to listOf("PROFESSIONAL"), "active" to true, "establishmentIds" to listOf("est_x"))
            )
        )
        repo.setActiveRole("PROFESSIONAL")
        var prefs = repo.preferencesFlow.first()
        assertEquals("CUSTOMER,PROFESSIONAL", prefs.authorizedRolesCsv)
        assertEquals("est_x", prefs.ownedEstablishmentId)
        assertTrue(RoleSecurityManager.canTransitionToRole(prefs, "PROFESSIONAL") is SecurityCheckResult.Allowed)
        assertTrue(RoleSecurityManager.canTransitionToRole(prefs, "ADMIN") is SecurityCheckResult.Denied)

        // Revocation (document deleted / active=false / sign-out)
        repo.applyRoleGrant(RemoteRoleGrant.CUSTOMER_ONLY)
        prefs = repo.preferencesFlow.first()
        assertEquals("CUSTOMER", prefs.authorizedRolesCsv)
        assertEquals("CUSTOMER", prefs.activeRole)
    }
    @Test
    fun adminModeration_requiresAuthorizedAdminAndNonBlankDecisionReason() {
        val admin = UserPreferencesState(
            activeRole = "ADMIN",
            authorizedRolesCsv = "CUSTOMER,ADMIN"
        )
        assertTrue(
            RoleSecurityManager.checkAdminModerationAction(
                admin,
                ProtectedPermission.ADMIN_MODERATE_USER_ACCOUNT,
                ""
            ) is SecurityCheckResult.Denied
        )
        assertTrue(
            RoleSecurityManager.checkAdminModerationAction(
                admin,
                ProtectedPermission.ADMIN_MODERATE_USER_ACCOUNT,
                "abc"
            ) is SecurityCheckResult.Denied
        )
        assertTrue(
            RoleSecurityManager.checkAdminModerationAction(
                admin,
                ProtectedPermission.ADMIN_MODERATE_USER_ACCOUNT,
                "Décision officielle"
            ) is SecurityCheckResult.Allowed
        )

        val customer = UserPreferencesState(
            activeRole = "CUSTOMER",
            authorizedRolesCsv = "CUSTOMER"
        )
        assertTrue(
            RoleSecurityManager.checkAdminModerationAction(
                customer,
                ProtectedPermission.ADMIN_MODERATE_USER_ACCOUNT,
                "Motif valable"
            ) is SecurityCheckResult.Denied
        )
    }

    @Test
    fun adminModerationRejectsUnauthorizedActiveRoleEvenWhenAdminIsListed() {
        val tampered = UserPreferencesState(
            activeRole = "ADMIN",
            authorizedRolesCsv = "CUSTOMER"
        )
        assertTrue(
            RoleSecurityManager.checkAdminModerationAction(
                tampered,
                ProtectedPermission.ADMIN_MODERATE_ESTABLISHMENT,
                "Motif valable"
            ) is SecurityCheckResult.Denied
        )
    }

    @Test
    fun customerOwnership_checksFailClosedWhenEitherPhoneIsMissing() {
        val customer = UserPreferencesState(
            activeRole = "CUSTOMER",
            authorizedRolesCsv = "CUSTOMER",
            userPhone = "0550 12 34 56"
        )
        val missingTarget = ""
        assertTrue(
            RoleSecurityManager.checkCustomerAppointmentOwnership(customer, missingTarget)
                is SecurityCheckResult.Denied
        )
        assertTrue(
            RoleSecurityManager.checkCustomerOrderOwnership(customer, missingTarget)
                is SecurityCheckResult.Denied
        )

        val missingActivePhone = customer.copy(userPhone = "")
        assertTrue(
            RoleSecurityManager.checkCustomerAppointmentOwnership(missingActivePhone, "0550123456")
                is SecurityCheckResult.Denied
        )
        assertTrue(
            RoleSecurityManager.checkCustomerOrderOwnership(missingActivePhone, "0550123456")
                is SecurityCheckResult.Denied
        )
    }

    @Test
    fun customerOwnership_allowsOnlyMatchingNormalizedPhones() {
        val customer = UserPreferencesState(
            activeRole = "CUSTOMER",
            authorizedRolesCsv = "CUSTOMER",
            userPhone = "+213 550 12 34 56"
        )
        assertTrue(
            RoleSecurityManager.checkCustomerAppointmentOwnership(customer, "0550-12-34-56")
                is SecurityCheckResult.Allowed
        )
        assertTrue(
            RoleSecurityManager.checkCustomerOrderOwnership(customer, "0550-12-34-56")
                is SecurityCheckResult.Allowed
        )
        assertTrue(
            RoleSecurityManager.checkCustomerAppointmentOwnership(customer, "0660 00 00 00")
                is SecurityCheckResult.Denied
        )
        assertTrue(
            RoleSecurityManager.checkCustomerOrderOwnership(customer, "0660 00 00 00")
                is SecurityCheckResult.Denied
        )
    }

}
