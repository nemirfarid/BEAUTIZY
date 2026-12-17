package com.example

import com.example.data.BusinessRole
import com.example.data.ProActivityType
import com.example.data.ProApplicationDraft
import com.example.data.ProApplicationRecord
import com.example.data.ProApplicationStatus
import com.example.data.ProWorkspaceBinding
import com.example.data.ProWorkspaceBinding.Owned
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A validated professional or merchant sees their own salon or shop, never someone else's. */
class ProWorkspaceBindingTest {

    private val demo = Owned(ProWorkspaceBinding.DEMO_ESTABLISHMENT_ID, ProWorkspaceBinding.DEMO_SHOP_ID)

    private fun record(
        uid: String = "u1",
        status: ProApplicationStatus = ProApplicationStatus.APPROVED,
        role: BusinessRole = BusinessRole.PROFESSIONAL
    ) = ProApplicationRecord(
        applicantUid = uid,
        draft = ProApplicationDraft(
            requestedRole = role,
            activityType = ProActivityType.HAIR_SALON,
            businessName = "  Salon Yasmine ",
            contactName = "Yasmine B.",
            phone = "0555123456",
            wilayaCode = 31,
            communeCode = "3101",
            address = "12 rue Larbi Ben M'hidi"
        ),
        status = status
    )

    @Test
    fun approvedProfessional_getsTheirOwnSalon() {
        val owned = ProWorkspaceBinding.ownedFor("u1", record(), demo)
        assertEquals(ProWorkspaceBinding.establishmentIdFor("u1"), owned.establishmentId)
        assertEquals(ProWorkspaceBinding.DEMO_SHOP_ID, owned.shopId)
    }

    @Test
    fun approvedMerchant_getsTheirOwnShop() {
        val owned = ProWorkspaceBinding.ownedFor("u1", record(role = BusinessRole.MERCHANT), demo)
        assertEquals(ProWorkspaceBinding.DEMO_ESTABLISHMENT_ID, owned.establishmentId)
        assertEquals(ProWorkspaceBinding.shopIdFor("u1"), owned.shopId)
    }

    @Test
    fun pendingOrRejected_keepsTheDemonstration() {
        assertEquals(demo, ProWorkspaceBinding.ownedFor("u1", record(status = ProApplicationStatus.PENDING), demo))
        assertEquals(demo, ProWorkspaceBinding.ownedFor("u1", record(status = ProApplicationStatus.REJECTED), demo))
        assertEquals(demo, ProWorkspaceBinding.ownedFor(null, record(), demo))
    }

    @Test
    fun someoneElsesApproval_isNeverUsed() {
        assertNull(ProWorkspaceBinding.approvedRecordFor("u2", record(uid = "u1")))
        assertEquals(demo, ProWorkspaceBinding.ownedFor("u2", record(uid = "u1"), demo))
    }

    @Test
    fun anotherAccountOrSignOut_goesBackToTheDemonstration() {
        val linked = Owned(ProWorkspaceBinding.establishmentIdFor("u1"), ProWorkspaceBinding.shopIdFor("u1"))
        assertEquals(demo, ProWorkspaceBinding.ownedFor(null, null, linked))
        val other = ProWorkspaceBinding.ownedFor("u2", record(uid = "u2"), linked)
        assertEquals(ProWorkspaceBinding.establishmentIdFor("u2"), other.establishmentId)
        assertEquals(ProWorkspaceBinding.DEMO_SHOP_ID, other.shopId)
    }

    @Test
    fun ids_keepOnlySafeCharacters() {
        val id = ProWorkspaceBinding.establishmentIdFor("ab'; DROP/../x")
        assertEquals("est_acc_abDROPx", id)
        assertTrue(ProWorkspaceBinding.isAccountWorkspace(id))
    }

    @Test
    fun newSalon_isFilledFromTheValidatedRequest() {
        val profile = ProWorkspaceBinding.newSalonProfile("u1", record(), "Oran")
        assertEquals(ProWorkspaceBinding.establishmentIdFor("u1"), profile.id)
        assertEquals("Salon Yasmine", profile.nameFr)
        assertEquals("Yasmine B.", profile.ownerName)
        assertEquals("0555123456", profile.phone)
        assertEquals("12 rue Larbi Ben M'hidi", profile.address)
        assertEquals(31, profile.wilayaCode)
        assertEquals("Oran", profile.communeName)
        assertTrue(profile.isBookingOpen)
    }
}
