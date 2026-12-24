package com.example.data

import org.json.JSONObject

/**
 * Loyalty card that a registered salon or shop offers to its customers
 * (server/pocketbase/pb_migrations/1766700000_beautizy_fidelite.js).
 *
 * The professional turns it on and chooses how many visits earn the reward. The server adds a
 * stamp each time the professional marks an appointment as done ([RequestStatus.DONE]) or an order
 * as handed over ([RequestStatus.DELIVERED]). Nobody can add stamps from the app. Everything stays
 * on the BEAUTIZY server, in Algeria.
 */
data class LoyaltySettings(
    val on: Boolean = false,
    /** Visits needed for the reward, [LoyaltyCards.MIN_STAMPS]..[LoyaltyCards.MAX_STAMPS]. */
    val stampsNeeded: Int = LoyaltyCards.DEFAULT_STAMPS,
    /** "Brushing offert"… */
    val reward: String = ""
)

/** One customer's card at one salon, as the server keeps it. */
data class LoyaltyCard(
    val id: String,
    val salonId: String,
    val salonName: String,
    val customerId: String,
    val ownerId: String,
    val customerName: String,
    /** Stamps since the last reward. */
    val stamps: Int,
    /** Visits needed for the reward. */
    val goal: Int,
    val reward: String,
    /** Rewards earned and not used yet. */
    val rewardsReady: Int,
    val rewardsUsed: Int,
    val totalStamps: Int,
    val lastStampMillis: Long
) {
    /** Visits still needed for the next reward. */
    val remaining: Int get() = (goal - stamps).coerceAtLeast(0)
}

/** What the server keeps of the professional's own loyalty card. */
data class OwnLoyalty(
    val salonId: String?,
    val kind: SalonKind,
    val settings: LoyaltySettings,
    val cards: List<LoyaltyCard>
)

/** Why the professional's settings cannot be saved yet (checked on the phone, then by the server). */
enum class LoyaltyProblem { STAMPS, REWARD }

/** The professional's own loyalty card: its settings and the cards of its customers. */
data class SalonLoyaltyUiState(
    val loading: Boolean = false,
    val failed: Boolean = false,
    val signedIn: Boolean = true,
    /** False while the salon has never been sent to the server. */
    val hasSalon: Boolean = true,
    val saving: Boolean = false,
    /** Salon (visits) or shop (orders handed over). */
    val kind: SalonKind = SalonKind.PROFESSIONAL,
    val settings: LoyaltySettings = LoyaltySettings(),
    val cards: List<LoyaltyCard> = emptyList()
)

/** The customer's loyalty cards. */
data class LoyaltyCardsUiState(
    val loading: Boolean = false,
    val failed: Boolean = false,
    val signedIn: Boolean = true,
    val cards: List<LoyaltyCard> = emptyList()
)

object LoyaltyCards {
    const val MIN_STAMPS = 3
    const val MAX_STAMPS = 20
    const val DEFAULT_STAMPS = 6
    const val REWARD_MAX = 120

    fun problems(settings: LoyaltySettings): List<LoyaltyProblem> = buildList {
        if (!settings.on) return@buildList
        if (settings.stampsNeeded !in MIN_STAMPS..MAX_STAMPS) add(LoyaltyProblem.STAMPS)
        if (settings.reward.trim().length < 2) add(LoyaltyProblem.REWARD)
    }

    /** Only the three settings: the server keeps everything else of the salon as it is. */
    fun settingsPayload(settings: LoyaltySettings): JSONObject = JSONObject()
        .put("loyaltyOn", settings.on)
        .put("loyaltyStamps", settings.stampsNeeded.coerceIn(MIN_STAMPS, MAX_STAMPS))
        .put("loyaltyReward", settings.reward.trim().take(REWARD_MAX))

    /** The settings of a salon record; a salon that never set them gets the defaults, turned off. */
    fun parseSettings(o: JSONObject): LoyaltySettings = LoyaltySettings(
        on = o.optBoolean("loyaltyOn"),
        stampsNeeded = o.optInt("loyaltyStamps").takeIf { it in MIN_STAMPS..MAX_STAMPS } ?: DEFAULT_STAMPS,
        reward = o.optString("loyaltyReward")
    )

    /** The program shown to customers on the salon's page, or null when the salon has none. */
    fun offered(o: JSONObject): LoyaltySettings? =
        parseSettings(o).takeIf { it.on && o.optInt("loyaltyStamps") in MIN_STAMPS..MAX_STAMPS && it.reward.isNotBlank() }

    fun parseCard(o: JSONObject): LoyaltyCard = LoyaltyCard(
        id = o.optString("id"),
        salonId = o.optString("salon"),
        salonName = o.optString("salonName"),
        customerId = o.optString("customer"),
        ownerId = o.optString("owner"),
        customerName = o.optString("customerName"),
        stamps = o.optInt("stamps").coerceAtLeast(0),
        goal = o.optInt("goal").coerceAtLeast(0),
        reward = o.optString("reward"),
        rewardsReady = o.optInt("rewardsReady").coerceAtLeast(0),
        rewardsUsed = o.optInt("rewardsUsed").coerceAtLeast(0),
        totalStamps = o.optInt("totalStamps").coerceAtLeast(0),
        lastStampMillis = PocketBaseTestServer.parseDate(o.optString("lastStampAt"))
    )

    /** What the professional sends to mark one reward as used: the server checks and does the rest. */
    fun redeemPayload(card: LoyaltyCard): JSONObject = JSONObject().put("rewardsUsed", card.rewardsUsed + 1)

    fun canRedeem(card: LoyaltyCard): Boolean = card.rewardsReady > 0

    /** Cards with a reward waiting first, then the most recent visits. */
    fun sorted(cards: List<LoyaltyCard>): List<LoyaltyCard> =
        cards.sortedWith(compareByDescending<LoyaltyCard> { it.rewardsReady > 0 }.thenByDescending { it.lastStampMillis })

    /** Same rule as the server: stamps after one more visit, and rewards earned by it. */
    fun afterOneStamp(stamps: Int, goal: Int): Pair<Int, Int> {
        val total = stamps.coerceAtMost(goal - 1) + 1
        return (total % goal) to (total / goal)
    }
}
