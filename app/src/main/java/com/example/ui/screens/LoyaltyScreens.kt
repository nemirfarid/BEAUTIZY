package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LoyaltyCard
import com.example.data.LoyaltyCards
import com.example.data.LoyaltyCardsUiState
import com.example.data.LoyaltyProblem
import com.example.data.LoyaltySettings
import com.example.data.SalonKind
import com.example.data.SalonLoyaltyUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumBadge
import com.example.ui.factory.PremiumBadgeTone
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.factory.PremiumCard
import com.example.ui.factory.PremiumTextField
import com.example.ui.strings.BilingualStrings

// ---------- Shared pieces ----------

/** "6 visites = Brushing offert" (or "6 commandes" for a shop). */
fun loyaltyRuleText(settings: LoyaltySettings, kind: SalonKind, strings: BilingualStrings): String {
    val n = settings.stampsNeeded
    val unit = if (kind == SalonKind.MERCHANT) strings.pick("commandes", "طلبيات", "orders")
    else strings.pick("visites", "زيارات", "visits")
    return "$n $unit = ${settings.reward.trim()}"
}

/** One circle per visit of the card: filled in gold for each stamp. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoyaltyStamps(stamps: Int, goal: Int, strings: BilingualStrings, modifier: Modifier = Modifier) {
    val colors = LocalDzDesignTokens.current.colors
    val label = strings.pick("$stamps tampons sur $goal", "$stamps أختام من $goal", "$stamps stamps out of $goal")
    FlowRow(
        modifier = modifier.semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(goal.coerceIn(0, LoyaltyCards.MAX_STAMPS)) { i ->
            val filled = i < stamps
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .border(1.5.dp, colors.accentGoldTrim, CircleShape)
                    .background(if (filled) colors.accentGoldTrim else colors.surfaceCard, CircleShape)
            )
        }
    }
}

/** On a salon's page: what its loyalty card gives. */
@Composable
fun LoyaltyProgramCard(settings: LoyaltySettings, kind: SalonKind, strings: BilingualStrings, modifier: Modifier = Modifier) {
    val colors = LocalDzDesignTokens.current.colors
    PremiumCard(highlighted = true, contentPadding = PaddingValues(14.dp), modifier = modifier.fillMaxWidth().testTag("salon_loyalty_program")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = colors.accentGoldInk, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(strings.pick("Carte de fidélité", "بطاقة الوفاء", "Loyalty card"), fontWeight = FontWeight.Bold, color = colors.inkPrimary)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(loyaltyRuleText(settings, kind, strings), color = colors.accentGoldInk, fontWeight = FontWeight.SemiBold)
        Text(
            if (kind == SalonKind.MERCHANT) strings.pick(
                "Un tampon pour chaque commande remise. Gratuit, sans rien à installer.",
                "ختم مع كل طلبية تستلمينها. مجانًا.",
                "One stamp for each order handed over. Free."
            ) else strings.pick(
                "Un tampon pour chaque rendez-vous réservé dans l'appli, quand le salon note votre venue.",
                "ختم مع كل موعد محجوز في التطبيق، عندما يسجّل الصالون حضورك.",
                "One stamp for each appointment booked in the app, once the salon records your visit."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )
    }
}

@Composable
private fun LoyaltyCardTile(card: LoyaltyCard, asOwner: Boolean, strings: BilingualStrings, onRedeem: ((LoyaltyCard) -> Unit)?) {
    val colors = LocalDzDesignTokens.current.colors
    var confirm by remember { mutableStateOf(false) }
    PremiumCard(highlighted = card.rewardsReady > 0, contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth().testTag("loyalty_card_${card.id}")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (asOwner) card.customerName.ifBlank { strings.pick("Cliente", "زبونة", "Customer") } else card.salonName,
                fontWeight = FontWeight.Bold,
                color = colors.inkPrimary,
                modifier = Modifier.weight(1f)
            )
            if (card.rewardsReady > 0) {
                PremiumBadge(
                    text = strings.pick("Récompense prête", "مكافأة جاهزة", "Reward ready") + if (card.rewardsReady > 1) " ×${card.rewardsReady}" else "",
                    tone = PremiumBadgeTone.SUCCESS
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LoyaltyStamps(card.stamps, card.goal, strings)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            strings.pick(
                "${card.stamps}/${card.goal} · encore ${card.remaining} pour : ${card.reward}",
                "${card.stamps}/${card.goal} · بقي ${card.remaining} للحصول على: ${card.reward}",
                "${card.stamps}/${card.goal} · ${card.remaining} more for: ${card.reward}"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )
        if (card.rewardsReady > 0 && !asOwner) {
            Text(
                strings.pick(
                    "Montrez cette carte au salon pour profiter de : ${card.reward}",
                    "أظهري هذه البطاقة في الصالون للاستفادة من: ${card.reward}",
                    "Show this card at the salon to get: ${card.reward}"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.statusSuccess,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (card.rewardsUsed > 0) {
            Text(
                strings.pick("Récompenses déjà utilisées : ${card.rewardsUsed}", "مكافآت مستعملة: ${card.rewardsUsed}", "Rewards used: ${card.rewardsUsed}"),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
        }
        if (asOwner && onRedeem != null && LoyaltyCards.canRedeem(card)) {
            Spacer(modifier = Modifier.height(8.dp))
            PremiumButton(
                text = strings.pick("Récompense donnée", "تم منح المكافأة", "Reward given"),
                onClick = { confirm = true },
                leadingIcon = Icons.Filled.CardGiftcard,
                modifier = Modifier.fillMaxWidth().testTag("loyalty_redeem_${card.id}")
            )
        }
    }
    if (confirm && onRedeem != null) {
        ConfirmActionDialog(
            strings = strings,
            title = strings.pick("Récompense donnée ?", "تم منح المكافأة؟", "Reward given?"),
            message = strings.pick(
                "${card.customerName} a reçu : ${card.reward}. La récompense sera retirée de sa carte.",
                "استلمت ${card.customerName}: ${card.reward}. ستُحذف المكافأة من بطاقتها.",
                "${card.customerName} received: ${card.reward}. The reward will be taken off her card."
            ),
            confirmLabel = strings.pick("Oui, donnée", "نعم", "Yes, given"),
            onConfirm = { confirm = false; onRedeem(card) },
            onDismiss = { confirm = false },
            testTagPrefix = "loyalty_redeem_confirm"
        )
    }
}

@Composable
private fun SignInCard(strings: BilingualStrings, onOpenAccount: () -> Unit) {
    val colors = LocalDzDesignTokens.current.colors
    PremiumCard(contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            strings.pick("Connectez-vous à votre compte pour voir vos cartes de fidélité.", "سجّلي الدخول لرؤية بطاقات الوفاء.", "Sign in to see your loyalty cards."),
            color = colors.inkPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))
        PremiumButton(text = strings.pick("Se connecter", "تسجيل الدخول", "Sign in"), onClick = onOpenAccount, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ServerSilentText(strings: BilingualStrings) {
    Text(
        strings.pick(
            "Le serveur ne répond pas. Vérifiez la connexion, puis actualisez.",
            "الخادم لا يستجيب. تحققي من الاتصال ثم حدّثي.",
            "The server is not answering. Check the connection, then refresh."
        ),
        color = LocalDzDesignTokens.current.colors.statusWarning
    )
}

// ---------- Customer ----------

/** The customer's loyalty cards, one per salon where she earned a stamp. */
@Composable
fun MyLoyaltyCardsScreen(
    strings: BilingualStrings,
    state: LoyaltyCardsUiState,
    onRefresh: () -> Unit,
    onOpenAccount: () -> Unit
) {
    val colors = LocalDzDesignTokens.current.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBackground).testTag("my_loyalty_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.pick("Mes cartes de fidélité", "بطاقات الوفاء", "My loyalty cards"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
        }
        if (!state.signedIn) {
            item { SignInCard(strings, onOpenAccount) }
            return@LazyColumn
        }
        item {
            PremiumButton(
                text = if (state.loading) strings.pick("Chargement…", "جارٍ التحميل…", "Loading…") else strings.pick("Actualiser", "تحديث", "Refresh"),
                onClick = onRefresh,
                enabled = !state.loading,
                style = PremiumButtonStyle.OUTLINED,
                modifier = Modifier.fillMaxWidth().testTag("loyalty_refresh_btn")
            )
        }
        if (state.failed) item { ServerSilentText(strings) }
        if (!state.loading && !state.failed && state.cards.isEmpty()) {
            item {
                Text(
                    strings.pick(
                        "Pas encore de carte. Réservez dans un salon qui propose une carte de fidélité : un tampon s'ajoute à chaque venue.",
                        "لا توجد بطاقة بعد. احجزي في صالون يقدّم بطاقة الوفاء: يُضاف ختم مع كل زيارة.",
                        "No card yet. Book at a salon with a loyalty card: a stamp is added at each visit."
                    ),
                    color = colors.inkSecondary
                )
            }
        }
        items(state.cards, key = { "lc_" + it.id }) { card -> LoyaltyCardTile(card, asOwner = false, strings = strings, onRedeem = null) }
    }
}

// ---------- Professional ----------

/** Card in the professional's space that opens the loyalty card settings. */
@Composable
fun SalonLoyaltyEntryCard(strings: BilingualStrings, onOpen: () -> Unit) {
    val colors = LocalDzDesignTokens.current.colors
    PremiumCard(onClick = onOpen, contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth().testTag("salon_loyalty_card")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = colors.accentGoldInk, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.pick("Carte de fidélité", "بطاقة الوفاء", "Loyalty card"), fontWeight = FontWeight.Bold, color = colors.inkPrimary)
                Text(
                    strings.pick(
                        "Offerte par BEAUTIZY : faites revenir vos clientes",
                        "مجانية من BEAUTIZY: اجعلي زبوناتك يعدن",
                        "Free with BEAUTIZY: bring your customers back"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            }
        }
    }
}

/**
 * The professional's loyalty card: turn it on, choose the visits and the reward, then see the
 * cards of the customers and mark a reward as given.
 */
@Composable
fun SalonLoyaltyScreen(
    strings: BilingualStrings,
    kind: SalonKind,
    state: SalonLoyaltyUiState,
    onRefresh: () -> Unit,
    onOpenAccount: () -> Unit,
    onSave: (LoyaltySettings) -> Unit,
    onRedeem: (LoyaltyCard) -> Unit
) {
    val colors = LocalDzDesignTokens.current.colors
    var on by remember { mutableStateOf(state.settings.on) }
    var stamps by remember { mutableIntStateOf(state.settings.stampsNeeded) }
    var reward by remember { mutableStateOf(state.settings.reward) }
    var tried by remember { mutableStateOf(false) }
    // The settings read from the server replace what is on screen.
    LaunchedEffect(state.settings) {
        on = state.settings.on
        stamps = state.settings.stampsNeeded
        reward = state.settings.reward
    }
    val draft = LoyaltySettings(on, stamps, reward)
    val problems = LoyaltyCards.problems(draft)

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBackground).testTag("salon_loyalty_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.pick("Carte de fidélité", "بطاقة الوفاء", "Loyalty card"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
            Text(
                if (kind == SalonKind.MERCHANT) strings.pick(
                    "Chaque commande que vous marquez comme remise ajoute un tampon sur la carte de la cliente.",
                    "كل طلبية تسجّلينها كمستلمة تضيف ختمًا لبطاقة الزبونة.",
                    "Each order you mark as handed over adds a stamp to the customer's card."
                ) else strings.pick(
                    "Chaque rendez-vous que vous marquez « Venue effectuée » ajoute un tampon sur la carte de la cliente.",
                    "كل موعد تسجّلينه «تمت الزيارة» يضيف ختمًا لبطاقة الزبونة.",
                    "Each appointment you mark as \"Visit done\" adds a stamp to the customer's card."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
        }
        if (!state.signedIn) {
            item { SignInCard(strings, onOpenAccount) }
            return@LazyColumn
        }
        if (state.failed) item { ServerSilentText(strings) }
        if (!state.loading && !state.failed && !state.hasSalon) {
            item {
                Text(
                    strings.pick(
                        "Publiez d'abord votre salon sur le serveur (carte « Visible par les clientes »), puis revenez ici.",
                        "انشري صالونك أولًا على الخادم ثم عودي هنا.",
                        "Publish your salon to the server first, then come back here."
                    ),
                    color = colors.statusWarning
                )
            }
        }
        item {
            PremiumCard(contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        strings.pick("Proposer la carte à mes clientes", "تقديم البطاقة لزبوناتي", "Offer the card to my customers"),
                        fontWeight = FontWeight.Bold,
                        color = colors.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = on, onCheckedChange = { on = it }, modifier = Modifier.testTag("loyalty_switch"))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    if (kind == SalonKind.MERCHANT) strings.pick("Commandes pour la récompense", "طلبيات للمكافأة", "Orders for the reward")
                    else strings.pick("Visites pour la récompense", "زيارات للمكافأة", "Visits for the reward"),
                    color = colors.inkSecondary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { stamps = (stamps - 1).coerceAtLeast(LoyaltyCards.MIN_STAMPS) },
                        enabled = on && stamps > LoyaltyCards.MIN_STAMPS,
                        modifier = Modifier.testTag("loyalty_stamps_minus")
                    ) { Icon(Icons.Filled.Remove, contentDescription = strings.pick("Moins", "أقل", "Fewer")) }
                    Text("$stamps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.inkPrimary, modifier = Modifier.testTag("loyalty_stamps_value"))
                    IconButton(
                        onClick = { stamps = (stamps + 1).coerceAtMost(LoyaltyCards.MAX_STAMPS) },
                        enabled = on && stamps < LoyaltyCards.MAX_STAMPS,
                        modifier = Modifier.testTag("loyalty_stamps_plus")
                    ) { Icon(Icons.Filled.Add, contentDescription = strings.pick("Plus", "أكثر", "More")) }
                }
                PremiumTextField(
                    value = reward,
                    onValueChange = { reward = it.take(LoyaltyCards.REWARD_MAX) },
                    label = strings.pick("Récompense", "المكافأة", "Reward"),
                    placeholder = strings.pick("Ex. : brushing offert, -20 % sur un soin", "مثال: تسريح مجاني", "E.g. free blow-dry"),
                    enabled = on,
                    isError = tried && LoyaltyProblem.REWARD in problems,
                    supportingText = if (tried && LoyaltyProblem.REWARD in problems) strings.pick("Indiquez la récompense.", "اكتبي المكافأة.", "Enter the reward.") else null,
                    modifier = Modifier.fillMaxWidth().testTag("loyalty_reward")
                )
                if (on && reward.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(loyaltyRuleText(draft, kind, strings), color = colors.accentGoldInk, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                PremiumButton(
                    text = if (state.saving) strings.pick("Enregistrement…", "جارٍ الحفظ…", "Saving…") else strings.pick("Enregistrer", "حفظ", "Save"),
                    onClick = {
                        tried = true
                        if (problems.isEmpty()) onSave(draft)
                    },
                    enabled = !state.saving && !state.loading && state.hasSalon,
                    modifier = Modifier.fillMaxWidth().testTag("loyalty_save_btn")
                )
            }
        }
        item {
            Text(strings.pick("Cartes de mes clientes", "بطاقات زبوناتي", "My customers' cards"), fontWeight = FontWeight.Bold, color = colors.inkPrimary)
        }
        item {
            PremiumButton(
                text = if (state.loading) strings.pick("Chargement…", "جارٍ التحميل…", "Loading…") else strings.pick("Actualiser", "تحديث", "Refresh"),
                onClick = onRefresh,
                enabled = !state.loading,
                style = PremiumButtonStyle.OUTLINED,
                modifier = Modifier.fillMaxWidth().testTag("salon_loyalty_refresh_btn")
            )
        }
        if (!state.loading && !state.failed && state.cards.isEmpty()) {
            item {
                Text(
                    strings.pick("Aucune carte pour l'instant.", "لا توجد بطاقات حاليًا.", "No card yet."),
                    color = colors.inkSecondary
                )
            }
        }
        items(state.cards, key = { "slc_" + it.id }) { card -> LoyaltyCardTile(card, asOwner = true, strings = strings, onRedeem = onRedeem) }
    }
}
