package com.example

import com.example.data.AccountTypeRequest
import com.example.data.UserPreferencesState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Le choix du type de compte reste une demande : aucun rôle n'est accordé par l'utilisateur. */
class AccountTypeRequestTest {

    @Test
    fun onlyMerchantAndProfessionalCanBeRequested() {
        assertEquals("PROFESSIONAL", AccountTypeRequest.sanitize("professional"))
        assertEquals("MERCHANT", AccountTypeRequest.sanitize(" MERCHANT "))
        assertEquals("", AccountTypeRequest.sanitize("ADMIN"))
        assertEquals("", AccountTypeRequest.sanitize("CUSTOMER"))
        assertEquals("", AccountTypeRequest.sanitize(null))
        assertEquals("", AccountTypeRequest.sanitize("n'importe quoi"))
    }

    @Test
    fun usableRolesComeOnlyFromAdministratorApproval() {
        assertEquals("CUSTOMER", AccountTypeRequest.authorizedRolesCsv(emptyList()))
        assertEquals("CUSTOMER,MERCHANT", AccountTypeRequest.authorizedRolesCsv(listOf("merchant")))
        assertEquals(
            "CUSTOMER,PROFESSIONAL,ADMIN",
            AccountTypeRequest.authorizedRolesCsv(listOf("PROFESSIONAL", "ADMIN", "PROFESSIONAL", "SUPERUSER"))
        )
    }

    @Test
    fun freshInstallHasNoDemoProfile() {
        val fresh = UserPreferencesState()
        assertFalse(fresh.isLoggedIn)
        assertEquals("", fresh.userFullName)
        assertEquals("", fresh.userPhone)
        assertEquals("", fresh.userEmail)
        assertEquals(0, fresh.loyaltyPoints)
        assertEquals("", fresh.requestedRole)
    }
}
