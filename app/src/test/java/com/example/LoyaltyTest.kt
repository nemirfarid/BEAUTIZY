package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.example.data.InMemoryTestServerStore
import com.example.data.LoyaltyCard
import com.example.data.LoyaltyCards
import com.example.data.LoyaltyCardsUiState
import com.example.data.LoyaltyProblem
import com.example.data.LoyaltySettings
import com.example.data.PocketBaseTestServer
import com.example.data.RequestStatus
import com.example.data.SalonKind
import com.example.data.SalonLoyaltyUiState
import com.example.data.SalonRequests
import com.example.data.TestServerResponse
import com.example.data.TestServerTransport
import com.example.ui.screens.MyLoyaltyCardsScreen
import com.example.ui.screens.SalonLoyaltyScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Loyalty card offered to registered salons. The server's own rules (who stamps, who redeems)
 * are tested by server/pocketbase/tests/fidelite_contract.mjs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LoyaltyTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun card(stamps: Int = 2, ready: Int = 0, used: Int = 0, id: String = "c1") = LoyaltyCard(
        id = id, salonId = "s1", salonName = "Salon Yasmine", customerId = "u1", ownerId = "p1",
        customerName = "Amina", stamps = stamps, goal = 6, reward = "Brushing offert",
        rewardsReady = ready, rewardsUsed = used, totalStamps = stamps, lastStampMillis = 0L
    )

    @Test
    fun settings_areCheckedOnlyWhenTheCardIsOn() {
        assertTrue(LoyaltyCards.problems(LoyaltySettings(on = false, stampsNeeded = 0, reward = "")).isEmpty())
        assertEquals(listOf(LoyaltyProblem.REWARD), LoyaltyCards.problems(LoyaltySettings(on = true, stampsNeeded = 6, reward = " ")))
        assertEquals(listOf(LoyaltyProblem.STAMPS), LoyaltyCards.problems(LoyaltySettings(on = true, stampsNeeded = 2, reward = "Brushing offert")))
        assertTrue(LoyaltyCards.problems(LoyaltySettings(on = true, stampsNeeded = 20, reward = "Brushing offert")).isEmpty())
    }

    @Test
    fun payload_sendsOnlyTheThreeSettings() {
        val json = LoyaltyCards.settingsPayload(LoyaltySettings(on = true, stampsNeeded = 6, reward = "  Brushing offert "))
        assertEquals(setOf("loyaltyOn", "loyaltyStamps", "loyaltyReward"), json.keys().asSequence().toSet())
        assertEquals("Brushing offert", json.getString("loyaltyReward"))
        assertEquals(6, json.getInt("loyaltyStamps"))
    }

    @Test
    fun salonsWithoutAProgram_showNone() {
        assertNull(LoyaltyCards.offered(JSONObject().put("loyaltyOn", false).put("loyaltyStamps", 6).put("loyaltyReward", "Brushing")))
        assertNull(LoyaltyCards.offered(JSONObject().put("loyaltyOn", true).put("loyaltyStamps", 0).put("loyaltyReward", "Brushing")))
        assertNull(LoyaltyCards.offered(JSONObject()))
        val salon = PocketBaseTestServer.parseSalon(
            JSONObject().put("id", "s1").put("owner", "p1").put("kind", "PROFESSIONAL").put("name", "Salon Yasmine")
                .put("loyaltyOn", true).put("loyaltyStamps", 6).put("loyaltyReward", "Brushing offert")
        )
        assertEquals(LoyaltySettings(true, 6, "Brushing offert"), salon.loyalty)
    }

    @Test
    fun stamps_followTheServersRule() {
        assertEquals(3 to 0, LoyaltyCards.afterOneStamp(2, 6))
        assertEquals(0 to 1, LoyaltyCards.afterOneStamp(5, 6))
        // The salon lowered its goal: the next visit earns the reward.
        assertEquals(0 to 1, LoyaltyCards.afterOneStamp(7, 3))
        assertEquals(4, card(stamps = 2).remaining)
    }

    @Test
    fun redeem_sendsOnlyTheNextUsedCount_andRewardsComeFirst() {
        assertEquals(setOf("rewardsUsed"), LoyaltyCards.redeemPayload(card(used = 2)).keys().asSequence().toSet())
        assertEquals(3, LoyaltyCards.redeemPayload(card(used = 2)).getInt("rewardsUsed"))
        assertFalse(LoyaltyCards.canRedeem(card(ready = 0)))
        val sorted = LoyaltyCards.sorted(listOf(card(id = "a"), card(ready = 1, id = "b")))
        assertEquals("b", sorted.first().id)
    }

    @Test
    fun visitDone_isOfferedOnTheDayOfTheAppointmentOrAfter() {
        fun booking(day: String) = SalonRequests.parseBooking(JSONObject().put("id", "b1").put("status", "CONFIRMED").put("day", day))
        assertEquals(listOf(RequestStatus.DONE, RequestStatus.CANCELLED), SalonRequests.ownerMoves(booking("2026-12-24"), today = "2026-12-24"))
        assertEquals(listOf(RequestStatus.CANCELLED), SalonRequests.ownerMoves(booking("2026-12-27"), today = "2026-12-24"))
        val done = SalonRequests.parseBooking(JSONObject().put("id", "b1").put("status", "DONE"))
        assertEquals(RequestStatus.DONE, done.status)
        assertTrue(SalonRequests.ownerMoves(done).isEmpty())
        assertTrue(SalonRequests.customerMoves(done).isEmpty())
    }

    // ---------- Talking to the server ----------

    private class Call(val method: String, val url: String, val body: String?)

    private class FakeTransport(private val answer: (Call) -> TestServerResponse) : TestServerTransport {
        val calls = mutableListOf<Call>()
        override fun execute(method: String, url: String, headers: Map<String, String>, body: String?, timeoutMs: Int): TestServerResponse {
            val call = Call(method, url, body)
            calls += call
            return answer(call)
        }
    }

    private val authOk = TestServerResponse(200, """{"token":"tok-1","record":{"id":"p1","email":"lina@example.dz","name":"Lina"}}""")

    @Test
    fun ownLoyalty_readsTheSalonAndItsCustomersCards_thenSavesAndRedeems() = runBlocking {
        val transport = FakeTransport { c ->
            when {
                c.url.endsWith("/auth-with-password") -> authOk
                c.method == "GET" && c.url.contains("/salons/records") -> TestServerResponse(
                    200, """{"items":[{"id":"s1","kind":"MERCHANT","loyaltyOn":true,"loyaltyStamps":5,"loyaltyReward":"Un savon offert"}]}"""
                )
                c.method == "GET" && c.url.contains("/loyaltyCards/records") -> TestServerResponse(
                    200, """{"items":[{"id":"c1","customerName":"Amina","stamps":1,"goal":5,"reward":"Un savon offert","rewardsReady":0},
                        {"id":"c2","customerName":"Sara","stamps":0,"goal":5,"reward":"Un savon offert","rewardsReady":1}]}"""
                )
                c.method == "PATCH" && c.url.contains("/salons/records/s1") ->
                    TestServerResponse(200, """{"id":"s1","loyaltyOn":false,"loyaltyStamps":5,"loyaltyReward":"Un savon offert"}""")
                c.method == "PATCH" && c.url.contains("/loyaltyCards/records/c2") ->
                    TestServerResponse(200, """{"id":"c2","customerName":"Sara","goal":5,"rewardsReady":0,"rewardsUsed":1}""")
                else -> TestServerResponse(404, "{}")
            }
        }
        val server = PocketBaseTestServer(InMemoryTestServerStore(), transport, io = Dispatchers.Unconfined, retryDelaysMs = emptyList()).apply {
            setServer("192.168.1.15")
            assertTrue(signIn("lina@example.dz", "motdepasse-test").isSuccess)
        }
        val own = server.loadOwnLoyalty().getOrThrow()
        assertEquals("s1", own.salonId)
        assertEquals(SalonKind.MERCHANT, own.kind)
        assertEquals(LoyaltySettings(true, 5, "Un savon offert"), own.settings)
        assertEquals(listOf("c2", "c1"), own.cards.map { it.id })
        assertTrue(transport.calls.filter { it.method == "GET" }.all { java.net.URLDecoder.decode(it.url, "UTF-8").contains("owner=\"p1\"") })

        val saved = server.saveLoyalty("s1", LoyaltySettings(false, 5, "Un savon offert")).getOrThrow()
        assertFalse(saved.on)
        val redeemed = server.redeemReward(own.cards.first()).getOrThrow()
        assertEquals(1, redeemed.rewardsUsed)
        assertEquals("""{"rewardsUsed":1}""", transport.calls.last().body)
    }

    // ---------- On screen ----------

    @Test
    fun professional_turnsTheCardOn_withAReward() {
        var saved: LoyaltySettings? = null
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                SalonLoyaltyScreen(
                    strings = AppStrings.forLang("fr"),
                    kind = SalonKind.PROFESSIONAL,
                    state = SalonLoyaltyUiState(),
                    onRefresh = {},
                    onOpenAccount = {},
                    onSave = { saved = it },
                    onRedeem = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("loyalty_switch").performClick()
        composeTestRule.onNodeWithTag("loyalty_save_btn").performScrollTo().performClick()
        assertNull(saved)
        composeTestRule.onNodeWithTag("loyalty_stamps_minus").performClick()
        composeTestRule.onNodeWithTag("loyalty_reward").performTextReplacement("Brushing offert")
        composeTestRule.onNodeWithTag("loyalty_save_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(LoyaltySettings(true, LoyaltyCards.DEFAULT_STAMPS - 1, "Brushing offert"), saved)
    }

    @Test
    fun professional_marksARewardAsGiven_afterConfirming() {
        var redeemed: LoyaltyCard? = null
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                SalonLoyaltyScreen(
                    strings = AppStrings.forLang("fr"),
                    kind = SalonKind.PROFESSIONAL,
                    state = SalonLoyaltyUiState(settings = LoyaltySettings(true, 6, "Brushing offert"), cards = listOf(card(stamps = 0, ready = 1))),
                    onRefresh = {},
                    onOpenAccount = {},
                    onSave = {},
                    onRedeem = { redeemed = it }
                )
            }
        }
        // The customers' cards are below the settings, further down the lazy list.
        composeTestRule.onNodeWithTag("salon_loyalty_screen").performScrollToNode(hasTestTag("loyalty_redeem_c1"))
        composeTestRule.onNodeWithTag("loyalty_redeem_c1").performClick()
        assertNull(redeemed)
        composeTestRule.onNodeWithTag("loyalty_redeem_confirm_confirm_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("c1", redeemed?.id)
    }

    @Test
    fun customer_seesHerStampsAndReward() {
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                MyLoyaltyCardsScreen(
                    strings = AppStrings.forLang("fr"),
                    state = LoyaltyCardsUiState(cards = listOf(card(stamps = 2, ready = 1))),
                    onRefresh = {},
                    onOpenAccount = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("loyalty_card_c1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Salon Yasmine").assertIsDisplayed()
        composeTestRule.onNodeWithText("Montrez cette carte au salon pour profiter de : Brushing offert").assertIsDisplayed()
    }
}
