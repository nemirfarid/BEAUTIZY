package com.example

import com.example.data.DEFAULT_AUTHORIZED_ROLES_CSV
import com.example.data.RoleSecurityManager
import com.example.data.SecurityCheckResult
import com.example.data.UserPreferencesState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A new or unconfigured account must be a customer only. */
class DefaultRolesSecurityTest {

    @Test
    fun defaultAccountIsCustomerOnly() {
        assertEquals("CUSTOMER", DEFAULT_AUTHORIZED_ROLES_CSV)
        val prefs = UserPreferencesState()
        assertEquals("CUSTOMER", prefs.authorizedRolesCsv)
        assertTrue(RoleSecurityManager.canTransitionToRole(prefs, "CUSTOMER") is SecurityCheckResult.Allowed)
        assertTrue(RoleSecurityManager.canTransitionToRole(prefs, "PROFESSIONAL") is SecurityCheckResult.Denied)
        assertTrue(RoleSecurityManager.canTransitionToRole(prefs, "MERCHANT") is SecurityCheckResult.Denied)
        assertTrue(RoleSecurityManager.canTransitionToRole(prefs, "ADMIN") is SecurityCheckResult.Denied)
    }
}
