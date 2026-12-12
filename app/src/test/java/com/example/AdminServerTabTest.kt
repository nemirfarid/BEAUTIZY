package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasTestTag
import com.example.data.DzManagedUser
import com.example.data.DzSalonInput
import com.example.data.DzServerSalon
import com.example.data.ServerAdminUiState
import com.example.ui.screens.AdminModerationScreen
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
class AdminServerTabTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun render(
        state: ServerAdminUiState,
        refreshes: () -> Unit = {},
        decisions: MutableList<Pair<String, Boolean>> = mutableListOf(),
        added: MutableList<DzSalonInput> = mutableListOf(),
        deleted: MutableList<String> = mutableListOf()
    ) {
        composeTestRule.setContent {
            BeautizyTheme {
                AdminModerationScreen(
                    establishments = emptyList(),
                    adminUsers = emptyList(),
                    adminCategories = emptyList(),
                    adminAuditLogs = emptyList(),
                    orders = emptyList(),
                    strings = AppStrings.forLang("fr"),
                    onUpdateEstablishmentStatus = { _, _, _, _, _ -> },
                    onToggleUserStatus = {},
                    onToggleUserVerified = {},
                    onAddCategory = { _, _, _ -> },
                    onToggleCategory = {},
                    serverAdmin = state,
                    onRefreshServerAdmin = refreshes,
                    onDecideAccountRequest = { u, ok -> decisions += u.id to ok },
                    onAddServerSalon = { added += it },
                    onDeleteServerSalon = { deleted += it.recordId }
                )
            }
        }
        composeTestRule.onNodeWithTag("admin_tab_5").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun localMode_showsTheMessage_andNoServerControls() {
        render(ServerAdminUiState(isServerMode = false, message = "Mode local", isError = true))
        composeTestRule.onNodeWithTag("admin_server_message").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodes(hasTestTag("admin_salon_add_btn")).fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun serverMode_approvesRefusesAndDeletesWithConfirmation() {
        var refreshCount = 0
        val decisions = mutableListOf<Pair<String, Boolean>>()
        val deleted = mutableListOf<String>()
        render(
            ServerAdminUiState(
                isServerMode = true,
                requests = listOf(
                    DzManagedUser("u1", "Samia", "MERCHANT", emptyList(), "2026-12-12"),
                    DzManagedUser("u2", "Karim", "PROFESSIONAL", emptyList(), "2026-12-12")
                ),
                salons = listOf(
                    DzServerSalon("s1", "salon-a", "Salon A", 31, "Oran", "Rue 1", "")
                )
            ),
            refreshes = { refreshCount++ },
            decisions = decisions,
            deleted = deleted
        )
        assertTrue("l'onglet charge les données en s'ouvrant", refreshCount >= 1)

        composeTestRule.onNodeWithTag("admin_request_approve_u1").performClick()
        composeTestRule.onNodeWithTag("admin_request_refuse_u2").performClick()
        assertEquals(listOf("u1" to true, "u2" to false), decisions)

        composeTestRule.onNodeWithTag("admin_server_tab")
            .performScrollToNode(hasTestTag("admin_server_salon_delete_s1"))
        composeTestRule.onNodeWithTag("admin_server_salon_delete_s1").performClick()
        assertTrue("le premier appui demande confirmation", deleted.isEmpty())
        composeTestRule.onNodeWithTag("admin_server_salon_delete_s1").performClick()
        assertEquals(listOf("s1"), deleted)
    }

    @Test
    @Config(qualifiers = "w411dp-h2400dp")
    fun addSalonForm_refusesInvalidInput_thenSendsValidSalon() {
        val added = mutableListOf<DzSalonInput>()
        render(ServerAdminUiState(isServerMode = true), added = added)

        composeTestRule.onNodeWithTag("admin_salon_add_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue("formulaire vide refusé", added.isEmpty())

        fun type(tag: String, text: String) {
            composeTestRule.onNodeWithTag(tag).performClick()
            composeTestRule.onNodeWithTag(tag).performTextInput(text)
            composeTestRule.waitForIdle()
        }
        type("admin_salon_name_input", "Salon Élégance")
        type("admin_salon_wilaya_input", "31")
        type("admin_salon_commune_input", "Oran")
        type("admin_salon_address_input", "12 rue Larbi Ben M'hidi")
        composeTestRule.onNodeWithTag("admin_salon_name_input").assertTextContains("Salon Élégance")
        composeTestRule.onNodeWithTag("admin_salon_wilaya_input").assertTextContains("31")

        composeTestRule.onNodeWithTag("admin_salon_add_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, added.size)
        assertEquals(31, added.single().wilayaCode)
        assertEquals("Salon Élégance", added.single().nameFr)
    }
}
