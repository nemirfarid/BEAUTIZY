package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.data.BookingSettings
import com.example.data.BookingSettingsUiState
import com.example.data.FreeSlots
import androidx.compose.material3.Switch
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlgeriaGeoData
import com.example.data.BookingDates
import com.example.data.BookingRequest
import com.example.data.CatalogProduct
import com.example.data.CatalogService
import com.example.data.CustomerContact
import com.example.data.DeliveryMode
import com.example.data.OrderRequest
import com.example.data.RequestProblem
import com.example.data.RequestStatus
import com.example.data.SalonKind
import com.example.data.SalonRequests
import com.example.data.SalonRequestsUiState
import com.example.data.ServerBooking
import com.example.data.ServerCatalog
import com.example.data.ServerOrder
import com.example.data.ServerSalon
import com.example.ui.components.FormProblemText
import com.example.ui.components.RefreshOrLoading
import com.example.ui.components.ServerProblemNotice
import com.example.ui.components.formatDzd
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumBadge
import com.example.ui.factory.PremiumBadgeTone
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.factory.PremiumCard
import com.example.ui.factory.PremiumFilterChip
import com.example.ui.factory.PremiumTextField
import com.example.ui.strings.BilingualStrings

// ---------- Visitors without an account ----------

/**
 * Shown to visitors without an account in place of a salon's details: what an account unlocks,
 * and the two ways to get one.
 */
@Composable
fun MembersOnlyCard(
    strings: BilingualStrings,
    onRegister: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDzDesignTokens.current.colors
    PremiumCard(highlighted = true, contentPadding = PaddingValues(16.dp), modifier = modifier.fillMaxWidth().testTag("members_only_card")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.accentGoldInk, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                strings.pick("Réservé aux membres", "مخصص للأعضاء", "Members only"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.inkPrimary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            strings.pick(
                "Créez votre compte gratuit pour voir les prestations et les prix, les produits, les photos, les horaires, l'adresse et le téléphone, et pour réserver ou acheter directement.",
                "أنشئي حسابك المجاني لرؤية الخدمات والأسعار والمنتجات والصور وأوقات العمل والعنوان والهاتف، وللحجز أو الشراء مباشرة.",
                "Create your free account to see services and prices, products, photos, hours, address and phone, and to book or buy directly."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        PremiumButton(
            text = strings.pick("Créer mon compte", "إنشاء حسابي", "Create my account"),
            onClick = onRegister,
            modifier = Modifier.fillMaxWidth().testTag("members_only_register_btn")
        )
        Spacer(modifier = Modifier.height(6.dp))
        PremiumButton(
            text = strings.pick("J'ai déjà un compte", "لدي حساب", "I already have an account"),
            onClick = onSignIn,
            style = PremiumButtonStyle.OUTLINED,
            modifier = Modifier.fillMaxWidth().testTag("members_only_signin_btn")
        )
    }
}

// ---------- Services and products of a salon of the server ----------

private fun serviceName(s: CatalogService, strings: BilingualStrings) =
    strings.pick(s.nameFr, s.nameAr.ifBlank { s.nameFr }, s.nameFr)

private fun productName(p: CatalogProduct, strings: BilingualStrings) =
    strings.pick(p.nameFr, p.nameAr.ifBlank { p.nameFr }, p.nameFr)

/**
 * A salon's services (each with "Réserver") and products (with quantities and "Commander"),
 * with the booking and order forms. Used on the map card and on the salon's page.
 */
@Composable
fun ServerSalonOffer(
    strings: BilingualStrings,
    salon: ServerSalon,
    catalog: ServerCatalog,
    contact: CustomerContact,
    sending: Boolean,
    onSendBooking: (BookingRequest, onSent: () -> Unit) -> Unit,
    onSendOrder: (OrderRequest, onSent: () -> Unit) -> Unit,
    onOpenMyRequests: () -> Unit,
    sendError: String? = null,
    onClearSendError: () -> Unit = {},
    /** Free times of a salon for one service and one day (null: the customer picks a preferred time). */
    loadSlots: (suspend (salonId: String, day: String, serviceKey: String) -> Result<FreeSlots>)? = null
) {
    val colors = LocalDzDesignTokens.current.colors
    val info = catalog.salon?.info ?: salon.info
    val services = catalog.services.map { it.value }.filter { it.available }
    val products = catalog.products.map { it.value }
    val quantities = remember(salon.id) { mutableStateMapOf<String, Int>() }
    var bookingFor by remember(salon.id) { mutableStateOf<CatalogService?>(null) }
    var orderOpen by remember(salon.id) { mutableStateOf(false) }
    val canBook = info.kind == SalonKind.PROFESSIONAL && info.bookingOpen

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().testTag("server_salon_offer")) {
        if (services.isNotEmpty()) {
            OfferTitle(strings.pick("Prestations", "الخدمات", "Services"))
            if (!canBook && info.kind == SalonKind.PROFESSIONAL) {
                Text(
                    strings.pick(
                        "Ce salon ne prend pas de réservations en ce moment.",
                        "هذا الصالون لا يستقبل الحجوزات حاليًا.",
                        "This salon is not taking bookings right now."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.statusWarning
                )
            }
            services.forEach { service ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(serviceName(service, strings), color = colors.inkPrimary, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${service.durationMinutes} ${strings.durationMinSuffix} · " + formatDzd(service.priceDzd, strings.currencySuffix),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accentGoldInk
                        )
                    }
                    if (canBook) {
                        PremiumButton(
                            text = strings.pick("Réserver", "احجزي", "Book"),
                            onClick = { bookingFor = service },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("offer_book_${service.localKey}")
                        )
                    }
                }
            }
        }
        if (products.isNotEmpty()) {
            OfferTitle(strings.pick("Produits", "المنتجات", "Products"))
            products.forEach { product ->
                val qty = quantities[product.localKey] ?: 0
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(productName(product, strings), color = colors.inkPrimary, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOf(
                                formatDzd(product.salePriceDzd, strings.currencySuffix),
                                product.brand,
                                if (product.inStock) "" else strings.pick("en rupture", "غير متوفر", "out of stock")
                            ).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (product.inStock) colors.accentGoldInk else colors.statusWarning
                        )
                    }
                    if (product.inStock) {
                        IconButton(
                            onClick = { quantities[product.localKey] = (qty - 1).coerceAtLeast(0) },
                            enabled = qty > 0,
                            modifier = Modifier.size(48.dp).testTag("offer_less_${product.localKey}")
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = strings.pick("Moins", "أقل", "Less") + " : " + productName(product, strings), tint = colors.inkPrimary)
                        }
                        Text("$qty", color = colors.inkPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("offer_qty_${product.localKey}"))
                        IconButton(
                            onClick = { quantities[product.localKey] = (qty + 1).coerceAtMost(SalonRequests.MAX_QTY) },
                            modifier = Modifier.size(48.dp).testTag("offer_more_${product.localKey}")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = strings.pick("Plus", "أكثر", "More") + " : " + productName(product, strings), tint = colors.inkPrimary)
                        }
                    }
                }
            }
            val count = quantities.values.sum()
            val total = SalonRequests.estimatedTotal(quantities, products)
            PremiumButton(
                text = if (count == 0) strings.pick("Choisissez des produits", "اختاري منتجات", "Choose products")
                else strings.pick("Commander", "اطلبي", "Order") + " ($count) · " + formatDzd(total, strings.currencySuffix),
                onClick = { orderOpen = true },
                enabled = count > 0,
                leadingIcon = Icons.Filled.ShoppingBag,
                modifier = Modifier.fillMaxWidth().testTag("offer_order_btn")
            )
        }
        if (services.isEmpty() && products.isEmpty()) {
            Text(
                strings.pick(
                    "Ce salon n'a pas encore publié de prestations ni de produits.",
                    "لم ينشر هذا الصالون خدمات أو منتجات بعد.",
                    "This salon has not published services or products yet."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
        } else {
            Text(
                strings.pick(
                    "Paiement en espèces : au salon, au retrait ou à la livraison. Rien n'est payé dans l'appli.",
                    "الدفع نقدًا: في الصالون أو عند الاستلام أو عند التوصيل. لا يُدفع شيء في التطبيق.",
                    "Cash payment: at the salon, on pick-up or on delivery. Nothing is paid in the app."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
        }
        PremiumButton(
            text = strings.pick("Mes réservations et commandes", "حجوزاتي وطلباتي", "My bookings and orders"),
            onClick = onOpenMyRequests,
            style = PremiumButtonStyle.OUTLINED,
            modifier = Modifier.fillMaxWidth().testTag("offer_my_requests_btn")
        )
    }

    bookingFor?.let { service ->
        val slotsForService: (suspend (String) -> Result<FreeSlots>)? = if (loadSlots == null) {
            null
        } else {
            val forService: suspend (String) -> Result<FreeSlots> = { day -> loadSlots(salon.id, day, service.localKey) }
            forService
        }
        ServerBookingDialog(
            strings = strings,
            salonName = info.name,
            service = service,
            contact = contact,
            sending = sending,
            onSend = { day, time, name, phone, notes ->
                onSendBooking(
                    BookingRequest(salon.id, service.localKey, day, time, name, phone, notes)
                ) { bookingFor = null }
            },
            onDismiss = { bookingFor = null; onClearSendError() },
            sendError = sendError,
            loadSlots = slotsForService
        )
    }
    if (orderOpen) {
        ServerOrderDialog(
            strings = strings,
            salonName = info.name,
            lines = products.mapNotNull { p -> (quantities[p.localKey] ?: 0).takeIf { it > 0 }?.let { p to it } },
            contact = contact,
            sending = sending,
            onSend = { mode, wilaya, commune, address, name, phone, notes ->
                onSendOrder(
                    OrderRequest(
                        salonId = salon.id,
                        lines = SalonRequests.linesFrom(quantities.toMap()),
                        deliveryMode = mode,
                        wilayaCode = wilaya,
                        commune = commune,
                        address = address,
                        customerName = name,
                        customerPhone = phone,
                        notes = notes
                    )
                ) {
                    orderOpen = false
                    quantities.clear()
                }
            },
            onDismiss = { orderOpen = false; onClearSendError() },
            sendError = sendError
        )
    }
}

@Composable
private fun OfferTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = LocalDzDesignTokens.current.colors.inkPrimary,
        modifier = Modifier.padding(top = 4.dp)
    )
}

private fun problemText(problem: RequestProblem, strings: BilingualStrings): String = when (problem) {
    RequestProblem.NAME -> strings.pick("Indiquez votre nom.", "اكتبي اسمك.", "Enter your name.")
    RequestProblem.PHONE -> strings.pick("Indiquez un numéro de téléphone valable.", "اكتبي رقم هاتف صحيح.", "Enter a valid phone number.")
    RequestProblem.DAY -> strings.pick("Choisissez un jour.", "اختاري يومًا.", "Choose a day.")
    RequestProblem.TIME -> strings.pick("Choisissez une heure.", "اختاري وقتًا.", "Choose a time.")
    RequestProblem.EMPTY_CART -> strings.pick("Choisissez au moins un produit.", "اختاري منتجًا واحدًا على الأقل.", "Choose at least one product.")
    RequestProblem.QUANTITY -> strings.pick("Quantité entre 1 et 20.", "الكمية بين 1 و20.", "Quantity between 1 and 20.")
    RequestProblem.ADDRESS -> strings.pick("Indiquez l'adresse de livraison.", "اكتبي عنوان التوصيل.", "Enter the delivery address.")
    RequestProblem.WILAYA -> strings.pick("Choisissez la wilaya de livraison.", "اختاري ولاية التوصيل.", "Choose the delivery wilaya.")
}

/** What the booking form knows of the salon's free times for the chosen day. */
private sealed interface SlotsState {
    /** No server to ask (tests, demo): the customer picks a preferred time, the salon confirms. */
    data object Unavailable : SlotsState
    data object Loading : SlotsState
    data class Loaded(val free: FreeSlots) : SlotsState
    /** The server did not answer: the preferred-time list is offered, the server still checks. */
    data object Failed : SlotsState
}

/**
 * Booking form: day, a free time, name, phone and a note. With [loadSlots], only the times the
 * salon still has free are offered (the server checks again when the booking arrives); without
 * it, or when the server does not answer, the customer picks a preferred time and the salon
 * confirms or declines.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServerBookingDialog(
    strings: BilingualStrings,
    salonName: String,
    service: CatalogService,
    contact: CustomerContact,
    sending: Boolean,
    onSend: (day: String, time: String, name: String, phone: String, notes: String) -> Unit,
    onDismiss: () -> Unit,
    sendError: String? = null,
    loadSlots: (suspend (day: String) -> Result<FreeSlots>)? = null
) {
    val colors = LocalDzDesignTokens.current.colors
    val context = LocalContext.current
    val days = remember(strings.langCode) { SalonRequests.bookingDays(strings.langCode) }
    var day by remember { mutableStateOf(days.first().first) }
    var time by remember { mutableStateOf("") }
    var name by remember { mutableStateOf(contact.name) }
    var phone by remember { mutableStateOf(contact.phone) }
    var notes by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf<RequestProblem?>(null) }
    var slotsState by remember { mutableStateOf<SlotsState>(if (loadSlots == null) SlotsState.Unavailable else SlotsState.Loading) }
    var reload by remember { mutableIntStateOf(0) }
    // The booking to send once the customer has answered the notifications question.
    var sendAfterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        // Allowed or not, the booking is sent: reminders are a bonus, never a condition.
        sendAfterPermission?.invoke()
        sendAfterPermission = null
    }

    LaunchedEffect(day, reload) {
        val loader = loadSlots ?: return@LaunchedEffect
        time = ""
        slotsState = SlotsState.Loading
        slotsState = loader(day).fold(onSuccess = { SlotsState.Loaded(it) }, onFailure = { SlotsState.Failed })
    }
    val state = slotsState
    val shownTimes = when (state) {
        is SlotsState.Loaded -> state.free.slots
        SlotsState.Loading -> emptyList()
        SlotsState.Failed, SlotsState.Unavailable -> SalonRequests.timeSlots
    }
    val autoConfirm = state is SlotsState.Loaded && state.free.autoConfirm

    AlertDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        containerColor = colors.surfaceElevated,
        modifier = Modifier.testTag("server_booking_dialog"),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    strings.pick("Réserver chez ", "الحجز في ", "Book at ") + salonName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkPrimary
                )
                // Under the title, which never scrolls away: seen wherever the customer is in the form.
                if (sendError != null && !sending) {
                    FormProblemText(sendError, modifier = Modifier.testTag("booking_send_error"))
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())
            ) {
                Text(
                    serviceName(service, strings) + " · ${service.durationMinutes} ${strings.durationMinSuffix} · " + formatDzd(service.priceDzd, strings.currencySuffix),
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.SemiBold
                )
                Text(strings.pick("Jour", "اليوم", "Day"), style = MaterialTheme.typography.labelLarge, color = colors.inkPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    days.forEach { (iso, label) ->
                        PremiumFilterChip(
                            selected = day == iso,
                            onClick = { day = iso },
                            label = label,
                            modifier = Modifier.testTag("booking_day_$iso")
                        )
                    }
                }
                Text(
                    if (state is SlotsState.Loaded) strings.pick("Créneaux libres", "الأوقات المتاحة", "Free times")
                    else strings.pick("Heure souhaitée", "الوقت المرغوب", "Preferred time"),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.inkPrimary
                )
                when (state) {
                    SlotsState.Loading -> Text(
                        strings.pick("Recherche des créneaux libres…", "جارٍ البحث عن الأوقات المتاحة…", "Looking for free times…"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        modifier = Modifier.testTag("booking_slots_loading")
                    )
                    SlotsState.Failed -> {
                        Text(
                            strings.pick(
                                "Les créneaux libres n'ont pas pu être lus. Choisissez une heure souhaitée : le salon confirmera.",
                                "تعذّرت قراءة الأوقات المتاحة. اختاري وقتًا مرغوبًا وسيؤكده الصالون.",
                                "Free times could not be read. Pick a preferred time: the salon will confirm."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.statusWarning,
                            modifier = Modifier.testTag("booking_slots_failed")
                        )
                        PremiumButton(
                            text = strings.pick("Réessayer", "إعادة المحاولة", "Try again"),
                            onClick = { reload++ },
                            style = PremiumButtonStyle.OUTLINED,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("booking_slots_retry")
                        )
                    }
                    is SlotsState.Loaded -> if (state.free.slots.isEmpty()) {
                        Text(
                            strings.pick(
                                "Aucun créneau libre ce jour-là. Choisissez un autre jour.",
                                "لا يوجد وقت متاح في هذا اليوم. اختاري يومًا آخر.",
                                "No free time that day. Choose another day."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                            modifier = Modifier.testTag("booking_slots_empty")
                        )
                    }
                    SlotsState.Unavailable -> Unit
                }
                if (shownTimes.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        shownTimes.forEach { slot ->
                            PremiumFilterChip(
                                selected = time == slot,
                                onClick = { time = slot },
                                label = slot,
                                modifier = Modifier.testTag("booking_time_${slot.replace(":", "")}")
                            )
                        }
                    }
                }
                PremiumTextField(value = name, onValueChange = { name = it.take(80) }, label = strings.pick("Votre nom", "اسمك", "Your name"), modifier = Modifier.fillMaxWidth().testTag("booking_name"))
                PremiumTextField(
                    value = phone,
                    onValueChange = { phone = it.take(40) },
                    label = strings.pick("Votre téléphone", "هاتفك", "Your phone"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("booking_phone")
                )
                PremiumTextField(
                    value = notes,
                    onValueChange = { notes = it.take(SalonRequests.NOTES_MAX) },
                    label = strings.pick("Message au salon (facultatif)", "رسالة للصالون (اختياري)", "Message to the salon (optional)"),
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth().testTag("booking_notes")
                )
                Text(
                    when {
                        autoConfirm -> strings.pick(
                            "Votre rendez-vous est confirmé tout de suite. Vous payez sur place, en espèces.",
                            "يُؤكَّد موعدك فورًا. تدفعين في الصالون نقدًا.",
                            "Your appointment is confirmed right away. You pay at the salon, in cash."
                        )
                        state is SlotsState.Loaded -> strings.pick(
                            "Le salon confirme votre demande. Vous payez sur place, en espèces.",
                            "يؤكد الصالون طلبك. تدفعين في الصالون نقدًا.",
                            "The salon confirms your request. You pay at the salon, in cash."
                        )
                        else -> strings.pick(
                            "Le salon confirme ou propose une autre heure. Vous payez sur place, en espèces.",
                            "يؤكد الصالون أو يقترح وقتًا آخر. تدفعين في الصالون نقدًا.",
                            "The salon confirms or suggests another time. You pay at the salon, in cash."
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    modifier = Modifier.testTag("booking_confirm_note")
                )
                problem?.let {
                    FormProblemText(problemText(it, strings), modifier = Modifier.testTag("booking_problem"))
                }
            }
        },
        confirmButton = {
            PremiumButton(
                text = when {
                    sending -> strings.pick("Envoi…", "جارٍ الإرسال…", "Sending…")
                    autoConfirm -> strings.pick("Réserver ce créneau", "احجزي هذا الوقت", "Book this time")
                    else -> strings.pick("Envoyer la demande", "إرسال الطلب", "Send the request")
                },
                onClick = {
                    val p = SalonRequests.problems(BookingRequest("x", service.localKey, day, time, name, phone, notes)).firstOrNull()
                    problem = p
                    if (p == null) {
                        val send = { onSend(day, time, name.trim(), phone.trim(), notes.trim()) }
                        // With the real server, ask once for notifications: the reminders need them.
                        if (loadSlots != null && needsNotificationPermission(context)) {
                            sendAfterPermission = send
                            notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            send()
                        }
                    }
                },
                enabled = !sending && slotsState != SlotsState.Loading,
                leadingIcon = Icons.Filled.CalendarMonth,
                modifier = Modifier.testTag("booking_send_btn")
            )
        },
        dismissButton = {
            PremiumButton(
                text = strings.pick("Fermer", "إغلاق", "Close"),
                onClick = onDismiss,
                enabled = !sending,
                style = PremiumButtonStyle.OUTLINED,
                modifier = Modifier.testTag("booking_close_btn")
            )
        }
    )
}

/** Android 13 and later ask the customer before an app shows notifications. */
private fun needsNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

/** Order form: pick-up or delivery, address, name and phone. Paid in cash. */
@Composable
fun ServerOrderDialog(
    strings: BilingualStrings,
    salonName: String,
    lines: List<Pair<CatalogProduct, Int>>,
    contact: CustomerContact,
    sending: Boolean,
    onSend: (DeliveryMode, wilaya: Int, commune: String, address: String, name: String, phone: String, notes: String) -> Unit,
    onDismiss: () -> Unit,
    sendError: String? = null
) {
    val colors = LocalDzDesignTokens.current.colors
    var mode by remember { mutableStateOf(DeliveryMode.RETRAIT) }
    var wilaya by remember { mutableStateOf(contact.wilayaCode) }
    var wilayaOpen by remember { mutableStateOf(false) }
    var commune by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var name by remember { mutableStateOf(contact.name) }
    var phone by remember { mutableStateOf(contact.phone) }
    var notes by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf<RequestProblem?>(null) }
    val total = lines.sumOf { (p, q) -> p.salePriceDzd * q }

    AlertDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        containerColor = colors.surfaceElevated,
        modifier = Modifier.testTag("server_order_dialog"),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    strings.pick("Commander chez ", "الطلب من ", "Order from ") + salonName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkPrimary
                )
                // Under the title, which never scrolls away: seen wherever the customer is in the form.
                if (sendError != null && !sending) {
                    FormProblemText(sendError, modifier = Modifier.testTag("order_send_error"))
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())
            ) {
                lines.forEach { (product, qty) ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("$qty × " + productName(product, strings), color = colors.inkPrimary, modifier = Modifier.weight(1f))
                        Text(formatDzd(product.salePriceDzd * qty, strings.currencySuffix), color = colors.inkPrimary)
                    }
                }
                HorizontalDivider(color = colors.borderSubtle)
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(strings.pick("Total des produits", "مجموع المنتجات", "Products total"), fontWeight = FontWeight.Bold, color = colors.inkPrimary, modifier = Modifier.weight(1f))
                    Text(formatDzd(total, strings.currencySuffix), fontWeight = FontWeight.Bold, color = colors.accentGoldInk, modifier = Modifier.testTag("order_total"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PremiumFilterChip(
                        selected = mode == DeliveryMode.RETRAIT,
                        onClick = { mode = DeliveryMode.RETRAIT },
                        label = strings.pick("Retrait en boutique", "الاستلام من المحل", "Pick up in store"),
                        modifier = Modifier.testTag("order_mode_retrait")
                    )
                    PremiumFilterChip(
                        selected = mode == DeliveryMode.LIVRAISON,
                        onClick = { mode = DeliveryMode.LIVRAISON },
                        label = strings.pick("Livraison", "التوصيل", "Delivery"),
                        modifier = Modifier.testTag("order_mode_livraison")
                    )
                }
                if (mode == DeliveryMode.LIVRAISON) {
                    val w = AlgeriaGeoData.allWilayas.find { it.code == wilaya }
                    Box {
                        OutlinedButton(onClick = { wilayaOpen = true }, modifier = Modifier.fillMaxWidth().testTag("order_wilaya_btn")) {
                            Text(
                                w?.let { "${it.codeStr} - ${strings.pick(it.nameFr, it.nameAr, it.nameEn)}" }
                                    ?: strings.pick("Choisir la wilaya", "اختيار الولاية", "Choose the wilaya")
                            )
                        }
                        DropdownMenu(expanded = wilayaOpen, onDismissRequest = { wilayaOpen = false }, modifier = Modifier.heightIn(max = 320.dp)) {
                            AlgeriaGeoData.allWilayas.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text("${item.codeStr} - ${strings.pick(item.nameFr, item.nameAr, item.nameEn)}") },
                                    onClick = {
                                        wilaya = item.code
                                        wilayaOpen = false
                                    }
                                )
                            }
                        }
                    }
                    PremiumTextField(value = commune, onValueChange = { commune = it.take(80) }, label = strings.pick("Commune", "البلدية", "Commune"), modifier = Modifier.fillMaxWidth().testTag("order_commune"))
                    PremiumTextField(value = address, onValueChange = { address = it.take(240) }, label = strings.pick("Adresse de livraison", "عنوان التوصيل", "Delivery address"), singleLine = false, modifier = Modifier.fillMaxWidth().testTag("order_address"))
                }
                PremiumTextField(value = name, onValueChange = { name = it.take(80) }, label = strings.pick("Votre nom", "اسمك", "Your name"), modifier = Modifier.fillMaxWidth().testTag("order_name"))
                PremiumTextField(
                    value = phone,
                    onValueChange = { phone = it.take(40) },
                    label = strings.pick("Votre téléphone", "هاتفك", "Your phone"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("order_phone")
                )
                PremiumTextField(
                    value = notes,
                    onValueChange = { notes = it.take(SalonRequests.NOTES_MAX) },
                    label = strings.pick("Message à la boutique (facultatif)", "رسالة للمحل (اختياري)", "Message to the shop (optional)"),
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    if (mode == DeliveryMode.LIVRAISON) strings.pick(
                        "Paiement en espèces à la livraison. La boutique vous appelle pour confirmer et vous dire les frais de livraison.",
                        "الدفع نقدًا عند التوصيل. يتصل بك المحل للتأكيد وإخبارك بسعر التوصيل.",
                        "Cash on delivery. The shop calls you to confirm and tell you the delivery fee."
                    ) else strings.pick(
                        "Paiement en espèces au retrait. La boutique vous appelle quand la commande est prête.",
                        "الدفع نقدًا عند الاستلام. يتصل بك المحل عندما يكون الطلب جاهزًا.",
                        "Cash on pick-up. The shop calls you when the order is ready."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                problem?.let {
                    FormProblemText(problemText(it, strings), modifier = Modifier.testTag("order_problem"))
                }
            }
        },
        confirmButton = {
            PremiumButton(
                text = if (sending) strings.pick("Envoi…", "جارٍ الإرسال…", "Sending…")
                else strings.pick("Envoyer la commande", "إرسال الطلب", "Send the order"),
                onClick = {
                    val check = OrderRequest(
                        salonId = "x",
                        lines = lines.map { (p, q) -> com.example.data.OrderLine(p.localKey, q) },
                        deliveryMode = mode,
                        wilayaCode = wilaya,
                        commune = commune,
                        address = address,
                        customerName = name,
                        customerPhone = phone
                    )
                    val p = SalonRequests.problems(check).firstOrNull()
                    problem = p
                    if (p == null) onSend(mode, wilaya, commune.trim(), address.trim(), name.trim(), phone.trim(), notes.trim())
                },
                enabled = !sending,
                leadingIcon = Icons.Filled.ShoppingBag,
                modifier = Modifier.testTag("order_send_btn")
            )
        },
        dismissButton = {
            PremiumButton(
                text = strings.pick("Fermer", "إغلاق", "Close"),
                onClick = onDismiss,
                enabled = !sending,
                style = PremiumButtonStyle.OUTLINED
            )
        }
    )
}

// ---------- Lists of bookings and orders ----------

fun requestStatusLabel(status: RequestStatus, strings: BilingualStrings): String = when (status) {
    RequestStatus.PENDING -> strings.pick("En attente", "في الانتظار", "Waiting")
    RequestStatus.CONFIRMED -> strings.pick("Confirmé", "مؤكد", "Confirmed")
    RequestStatus.DECLINED -> strings.pick("Refusé", "مرفوض", "Declined")
    RequestStatus.CANCELLED -> strings.pick("Annulé", "ملغى", "Cancelled")
    RequestStatus.DELIVERED -> strings.pick("Remis", "تم التسليم", "Handed over")
    RequestStatus.DONE -> strings.pick("Venue effectuée", "تمت الزيارة", "Visit done")
}

private fun statusTone(status: RequestStatus): PremiumBadgeTone = when (status) {
    RequestStatus.PENDING -> PremiumBadgeTone.WARNING
    RequestStatus.CONFIRMED, RequestStatus.DELIVERED, RequestStatus.DONE -> PremiumBadgeTone.SUCCESS
    RequestStatus.DECLINED, RequestStatus.CANCELLED -> PremiumBadgeTone.NEUTRAL
}

private fun moveLabel(status: RequestStatus, isOrder: Boolean, strings: BilingualStrings): String = when (status) {
    RequestStatus.CONFIRMED -> strings.pick("Confirmer", "تأكيد", "Confirm")
    RequestStatus.DECLINED -> strings.pick("Refuser", "رفض", "Decline")
    RequestStatus.CANCELLED -> if (isOrder) strings.pick("Annuler la commande", "إلغاء الطلب", "Cancel order")
    else strings.pick("Annuler le rendez-vous", "إلغاء الموعد", "Cancel appointment")
    RequestStatus.DELIVERED -> strings.pick("Marquer comme remise", "تم التسليم", "Mark as handed over")
    RequestStatus.DONE -> strings.pick("Venue effectuée", "تمت الزيارة", "Visit done")
    RequestStatus.PENDING -> ""
}

/**
 * The bookings and orders of one account. [asOwner] true: those the salon received, with the
 * customer's name and phone, and the buttons to confirm or decline. False: those the customer sent.
 */
@Composable
fun SalonRequestsScreen(
    strings: BilingualStrings,
    asOwner: Boolean,
    state: SalonRequestsUiState,
    onRefresh: () -> Unit,
    onOpenAccount: () -> Unit,
    onBookingStatus: (ServerBooking, RequestStatus) -> Unit,
    onOrderStatus: (ServerOrder, RequestStatus) -> Unit,
    /** Customer side: opens her loyalty cards (null: no button). */
    onOpenLoyalty: (() -> Unit)? = null,
    /** Customer side: opens the salons map from the empty list (null: no button). */
    onOpenMap: (() -> Unit)? = null,
    /** Salon side: its online booking settings (null: the card is not shown). */
    bookingSettings: BookingSettingsUiState? = null,
    onSaveBookingSettings: (BookingSettings) -> Unit = {}
) {
    val colors = LocalDzDesignTokens.current.colors
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .testTag(if (asOwner) "received_requests_screen" else "my_requests_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                if (asOwner) strings.pick("Demandes des clientes", "طلبات الزبونات", "Customer requests")
                else strings.pick("Mes réservations et commandes", "حجوزاتي وطلباتي", "My bookings and orders"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.inkPrimary
            )
        }
        if (!state.signedIn) {
            item {
                PremiumCard(contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        strings.pick("Connectez-vous à votre compte pour voir vos demandes.", "سجّلي الدخول لرؤية طلباتك.", "Sign in to see your requests."),
                        color = colors.inkPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PremiumButton(text = strings.pick("Se connecter", "تسجيل الدخول", "Sign in"), onClick = onOpenAccount, modifier = Modifier.fillMaxWidth())
                }
            }
            return@LazyColumn
        }
        if (asOwner && bookingSettings != null && bookingSettings.kind == SalonKind.PROFESSIONAL) {
            item { BookingSettingsCard(strings, bookingSettings, onSaveBookingSettings) }
        }
        if (!asOwner && onOpenLoyalty != null) {
            item {
                PremiumButton(
                    text = strings.pick("Mes cartes de fidélité", "بطاقات الوفاء", "My loyalty cards"),
                    onClick = onOpenLoyalty,
                    leadingIcon = Icons.Filled.CardGiftcard,
                    modifier = Modifier.fillMaxWidth().testTag("open_loyalty_btn")
                )
            }
        }
        val bookings = state.list.bookings
        val orders = state.list.orders
        val empty = !state.loading && !state.failed && bookings.isEmpty() && orders.isEmpty()
        // Empty list: the message first, then the way out (the map), then "Actualiser".
        if (empty) {
            item {
                Text(
                    if (asOwner) strings.pick("Aucune demande pour l'instant.", "لا توجد طلبات حاليًا.", "No request yet.")
                    else strings.pick(
                        "Aucune réservation ni commande. Ouvrez un salon sur la carte pour réserver ou acheter.",
                        "لا توجد حجوزات أو طلبات. افتحي صالونًا على الخريطة للحجز أو الشراء.",
                        "No booking or order yet. Open a salon on the map to book or buy."
                    ),
                    color = colors.inkSecondary
                )
            }
            if (!asOwner && onOpenMap != null) item {
                PremiumButton(
                    text = strings.pick("Voir la carte des salons", "عرض خريطة الصالونات", "See the salons map"),
                    onClick = onOpenMap,
                    leadingIcon = Icons.Filled.Map,
                    modifier = Modifier.fillMaxWidth().testTag("requests_open_map_btn")
                )
            }
        }
        // While the server is silent, "Réessayer" in the notice replaces this button.
        if (!state.failed) item {
            RefreshOrLoading(strings, state.loading, onRefresh, "requests_refresh_btn")
        }
        if (state.failed) {
            item { ServerProblemNotice(strings, retrying = state.loading, onRetry = onRefresh) }
        }
        if (bookings.isNotEmpty()) {
            item { OfferTitle(strings.pick("Rendez-vous", "المواعيد", "Appointments")) }
            items(bookings, key = { "b_" + it.id }) { b ->
                val moves = if (asOwner) SalonRequests.ownerMoves(b) else SalonRequests.customerMoves(b)
                RequestCard(
                    strings = strings,
                    title = b.serviceName,
                    status = b.status,
                    lines = listOfNotNull(
                        if (asOwner) "${b.customerName} · ${b.customerPhone}" else b.salonName,
                        "${BookingDates.isoDisplay(b.day, strings.langCode)} · ${b.time} · ${b.durationMinutes} ${strings.durationMinSuffix}",
                        formatDzd(b.priceDzd, strings.currencySuffix) + " · " + strings.pick("à payer au salon", "يُدفع في الصالون", "paid at the salon"),
                        b.notes.ifBlank { null }
                    ),
                    moves = moves,
                    isOrder = false,
                    tagPrefix = "booking_${b.id}",
                    onMove = { onBookingStatus(b, it) }
                )
            }
        }
        if (orders.isNotEmpty()) {
            item { OfferTitle(strings.pick("Commandes", "الطلبات", "Orders")) }
            items(orders, key = { "o_" + it.id }) { o ->
                val moves = if (asOwner) SalonRequests.ownerMoves(o) else SalonRequests.customerMoves(o)
                val place = if (o.deliveryMode == DeliveryMode.LIVRAISON) {
                    val w = AlgeriaGeoData.allWilayas.find { it.code == o.wilayaCode }?.let { strings.pick(it.nameFr, it.nameAr, it.nameEn) }
                    strings.pick("Livraison : ", "التوصيل: ", "Delivery: ") + listOfNotNull(o.address.ifBlank { null }, o.commune.ifBlank { null }, w).joinToString(", ")
                } else strings.pick("Retrait en boutique", "الاستلام من المحل", "Pick up in store")
                RequestCard(
                    strings = strings,
                    title = formatDzd(o.totalDzd, strings.currencySuffix) + " · " + strings.pick("espèces", "نقدًا", "cash"),
                    status = o.status,
                    lines = listOfNotNull(
                        if (asOwner) "${o.customerName} · ${o.customerPhone}" else o.salonName,
                        o.lines.joinToString(", ") { "${it.qty} × " + strings.pick(it.name, it.nameAr.ifBlank { it.name }, it.name) },
                        place,
                        o.notes.ifBlank { null }
                    ),
                    moves = moves,
                    isOrder = true,
                    tagPrefix = "order_${o.id}",
                    onMove = { onOrderStatus(o, it) }
                )
            }
        }
    }
}

@Composable
private fun RequestCard(
    strings: BilingualStrings,
    title: String,
    status: RequestStatus,
    lines: List<String>,
    moves: List<RequestStatus>,
    isOrder: Boolean,
    tagPrefix: String,
    onMove: (RequestStatus) -> Unit
) {
    val colors = LocalDzDesignTokens.current.colors
    var confirmMove by remember { mutableStateOf<RequestStatus?>(null) }
    PremiumCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth().testTag(tagPrefix)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontWeight = FontWeight.Bold, color = colors.inkPrimary, modifier = Modifier.weight(1f))
            PremiumBadge(text = requestStatusLabel(status, strings), tone = statusTone(status))
        }
        lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary) }
        if (moves.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                moves.forEach { move ->
                    PremiumButton(
                        text = moveLabel(move, isOrder, strings),
                        onClick = {
                            // Cancelling or declining cannot be undone: ask once.
                            if (move == RequestStatus.CANCELLED || move == RequestStatus.DECLINED) confirmMove = move else onMove(move)
                        },
                        // Same rule as the tickets: one filled plum button, cancelling or declining in red text.
                        style = when (move) {
                            RequestStatus.CONFIRMED, RequestStatus.DELIVERED, RequestStatus.DONE -> PremiumButtonStyle.PRIMARY
                            RequestStatus.CANCELLED, RequestStatus.DECLINED -> PremiumButtonStyle.TEXT_DESTRUCTIVE
                            else -> PremiumButtonStyle.OUTLINED
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("${tagPrefix}_${move.code.lowercase()}")
                    )
                }
            }
        }
    }
    confirmMove?.let { move ->
        com.example.ui.components.ConfirmActionDialog(
            strings = strings,
            title = moveLabel(move, isOrder, strings) + " ?",
            message = strings.pick(
                "Ce choix est définitif. L'autre personne le verra dans ses demandes.",
                "هذا الاختيار نهائي، وسيظهر للطرف الآخر في طلباته.",
                "This cannot be undone. The other person will see it in their requests."
            ),
            confirmLabel = moveLabel(move, isOrder, strings),
            onConfirm = { onMove(move) },
            onDismiss = { confirmMove = null },
            testTagPrefix = "${tagPrefix}_confirm"
        )
    }
}

/** Card in the professional's space that opens the requests received, with how many are waiting. */
@Composable
fun ReceivedRequestsEntryCard(strings: BilingualStrings, pendingCount: Int, onOpen: () -> Unit) {
    val colors = LocalDzDesignTokens.current.colors
    PremiumCard(onClick = onOpen, highlighted = pendingCount > 0, contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth().testTag("received_requests_card")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = colors.accentGoldInk, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.pick("Demandes des clientes", "طلبات الزبونات", "Customer requests"), fontWeight = FontWeight.Bold, color = colors.inkPrimary)
                Text(
                    strings.pick("Réservations et commandes envoyées depuis l'appli", "الحجوزات والطلبات المرسلة من التطبيق", "Bookings and orders sent from the app"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            }
            if (pendingCount > 0) {
                PremiumBadge(text = strings.pick("$pendingCount en attente", "$pendingCount في الانتظار", "$pendingCount waiting"), tone = PremiumBadgeTone.WARNING)
            }
        }
    }
}

/**
 * The salon's online booking settings: confirm by itself a booking on a free time, and how many
 * customers it receives at the same time. Free times are computed from its hours and working days.
 */
@Composable
private fun BookingSettingsCard(
    strings: BilingualStrings,
    state: BookingSettingsUiState,
    onSave: (BookingSettings) -> Unit
) {
    val colors = LocalDzDesignTokens.current.colors
    var autoConfirm by remember(state.settings) { mutableStateOf(state.settings.autoConfirm) }
    var seats by remember(state.settings) { mutableIntStateOf(state.settings.seats) }
    val changed = autoConfirm != state.settings.autoConfirm || seats != state.settings.seats
    PremiumCard(contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth().testTag("booking_settings_card")) {
        Text(
            strings.pick("Réservation en ligne", "الحجز عبر الإنترنت", "Online booking"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.inkPrimary
        )
        Text(
            strings.pick(
                "Vos clientes ne voient que les créneaux libres, calculés avec vos horaires et vos jours de travail.",
                "لا ترى زبوناتك إلا الأوقات المتاحة، حسب أوقات وأيام عملك.",
                "Your customers only see free times, based on your hours and working days."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )
        if (state.failed) {
            Text(
                strings.pick("Réglages non lus : le serveur ne répond pas.", "تعذّرت قراءة الإعدادات: الخادم لا يستجيب.", "Settings not read: the server is not answering."),
                style = MaterialTheme.typography.bodySmall,
                color = colors.statusWarning
            )
        } else if (!state.loading && state.salonId == null) {
            Text(
                strings.pick(
                    "Publiez d'abord votre salon sur le serveur, puis revenez ici.",
                    "انشري صالونك أولًا على الخادم ثم عودي هنا.",
                    "Publish your salon to the server first, then come back here."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.statusWarning
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                strings.pick("Confirmer automatiquement", "التأكيد التلقائي", "Confirm automatically"),
                fontWeight = FontWeight.SemiBold,
                color = colors.inkPrimary,
                modifier = Modifier.weight(1f)
            )
            Switch(checked = autoConfirm, onCheckedChange = { autoConfirm = it }, modifier = Modifier.testTag("booking_auto_confirm_switch"))
        }
        Text(
            if (autoConfirm) strings.pick(
                "Une réservation sur un créneau libre est confirmée tout de suite.",
                "الحجز في وقت متاح يُؤكَّد فورًا.",
                "A booking on a free time is confirmed right away."
            ) else strings.pick(
                "Vous confirmez ou refusez chaque demande.",
                "تؤكدين أو ترفضين كل طلب.",
                "You confirm or decline each request."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(strings.pick("Clientes reçues en même temps", "زبونات في نفس الوقت", "Customers at the same time"), color = colors.inkSecondary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { seats = (seats - 1).coerceAtLeast(1) },
                enabled = seats > 1,
                modifier = Modifier.testTag("booking_seats_minus")
            ) { Icon(Icons.Filled.Remove, contentDescription = strings.pick("Moins", "أقل", "Fewer")) }
            Text("$seats", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.inkPrimary, modifier = Modifier.testTag("booking_seats_value"))
            IconButton(
                onClick = { seats = (seats + 1).coerceAtMost(SalonRequests.MAX_SEATS) },
                enabled = seats < SalonRequests.MAX_SEATS,
                modifier = Modifier.testTag("booking_seats_plus")
            ) { Icon(Icons.Filled.Add, contentDescription = strings.pick("Plus", "أكثر", "More")) }
        }
        Spacer(modifier = Modifier.height(8.dp))
        PremiumButton(
            text = if (state.saving) strings.pick("Enregistrement…", "جارٍ الحفظ…", "Saving…") else strings.pick("Enregistrer", "حفظ", "Save"),
            onClick = { onSave(BookingSettings(autoConfirm = autoConfirm, seats = seats)) },
            enabled = changed && !state.saving && !state.loading && state.salonId != null,
            modifier = Modifier.fillMaxWidth().testTag("booking_settings_save_btn")
        )
    }
}
