package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.Intent
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppointmentEntity
import com.example.data.BookingDates
import com.example.ui.factory.CoutureDashedDivider
import com.example.ui.factory.CoutureQrPassCanvas
import com.example.ui.factory.DzPaletteRegistry
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.LocalDzRenderTier
import com.example.ui.factory.PremiumBadge
import com.example.ui.factory.PremiumBadgeTone
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.strings.BilingualStrings
import java.text.NumberFormat
import java.util.Locale

/** A count written like the prices: « 1 541 » (not « 1541 »). */
fun formatCount(value: Int): String = NumberFormat.getIntegerInstance(Locale.FRANCE).format(value)

fun formatDzd(amount: Int, suffix: String): String {
    val formatted = NumberFormat.getIntegerInstance(Locale.FRANCE).format(amount)
    return "$formatted $suffix"
}

/**
 * Adaptive PressableScaleCard — 100% token-driven via [LocalDzDesignTokens] & [LocalDzRenderTier].
 * Provides 0.97x spring press scale on BALANCED/REALISTIC and flat immediate response on LITE.
 */
@Composable
fun PressableScaleCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "pressable_scale_card",
    containerColor: Color = LocalDzDesignTokens.current.colors.surfaceCard,
    borderColor: Color = LocalDzDesignTokens.current.colors.borderSubtle,
    content: @Composable () -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors
    val shape = RoundedCornerShape(tokens.radius.card)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && tier != DzRenderTier.LITE) tokens.motion.pressScaleFactor else 1f,
        animationSpec = spring(
            dampingRatio = tokens.motion.pressDampingRatio,
            stiffness = tokens.motion.pressStiffness
        ),
        label = "dz_pressable_scale"
    )

    val cardBorder = when {
        tier == DzRenderTier.LITE -> BorderStroke(0.65.dp, borderColor.copy(alpha = 0.65f))
        colors.isDark -> BorderStroke(0.55.dp, borderColor.copy(alpha = 0.35f))
        else -> null
    }

    val elevation = when (tier) {
        DzRenderTier.LITE -> tokens.elevation.flat
        DzRenderTier.BALANCED -> tokens.elevation.subtle
        DzRenderTier.REALISTIC -> tokens.elevation.softCard
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .testTag(testTagName)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = shape,
        color = containerColor,
        border = cardBorder,
        tonalElevation = elevation,
        shadowElevation = if (tier == DzRenderTier.LITE) 0.dp else elevation
    ) {
        content()
    }
}

@Composable
fun DemoRecordBadge(label: String, modifier: Modifier = Modifier) {
    PremiumBadge(
        text = label,
        tone = PremiumBadgeTone.GOLD,
        modifier = modifier
    )
}

@Composable
fun VerifiedDzBadge(label: String, modifier: Modifier = Modifier) {
    PremiumBadge(
        text = label,
        tone = PremiumBadgeTone.SUCCESS,
        leadingIcon = Icons.Default.Verified,
        modifier = modifier
    )
}

@Composable
fun LanguageTogglePill(
    languageCode: String,
    onToggleLanguage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors
    val nextLang = when (languageCode) {
        "fr" -> "ar"
        "ar" -> "en"
        else -> "fr"
    }
    val pillText = when (languageCode) {
        "fr" -> "FR ▸ AR"
        "ar" -> "عربي ▸ EN"
        else -> "EN ▸ FR"
    }
    Box(
        modifier = modifier.minimumInteractiveComponentSize(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .clip(RoundedCornerShape(tokens.radius.pill))
                .testTag("language_switcher_pill")
                .clickable { onToggleLanguage(nextLang) },
            shape = RoundedCornerShape(tokens.radius.pill),
            color = if (tier == DzRenderTier.LITE) colors.surfaceBeige else colors.surfaceBeige.copy(alpha = 0.72f),
            border = if (tier == DzRenderTier.REALISTIC) BorderStroke(0.75.dp, colors.accentGoldTrim.copy(alpha = 0.55f)) else null
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = "Switch Language",
                    tint = colors.accentGoldInk,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = pillText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun RoleSwitcherBar(
    activeRole: String,
    strings: BilingualStrings,
    onRoleSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    // Only the workspaces this profile is granted; callers hide the bar when there is just one.
    visibleRoleCodes: List<String> = listOf("CUSTOMER", "PROFESSIONAL", "MERCHANT", "ADMIN")
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors
    val roles = listOf(
        "CUSTOMER" to strings.roleCustomer,
        "PROFESSIONAL" to strings.rolePro,
        "MERCHANT" to strings.roleMerchant,
        "ADMIN" to strings.roleAdmin
    ).filter { (code, _) -> code in visibleRoleCodes }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.radius.button),
        color = colors.surfaceBeige.copy(alpha = if (tier == DzRenderTier.LITE) 1f else 0.72f),
        border = null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            roles.forEach { (roleKey, roleTitle) ->
                val selected = activeRole == roleKey
                val tabBg by animateColorAsState(
                    targetValue = if (selected) colors.accentLightGold else Color.Transparent,
                    animationSpec = tween(durationMillis = if (tier == DzRenderTier.LITE) 0 else tokens.motion.transitionDurationMs),
                    label = "dz_role_tab_bg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tabBg)
                        .testTag("role_tab_$roleKey")
                        .clickable { onRoleSelected(roleKey) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = roleTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) colors.onGoldCta else colors.inkSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Receipt-style appointment card modernized with [LocalDzDesignTokens] & [LocalDzRenderTier].
 * Preserves all existing action callbacks and testTags (`receipt_appointment_*`,
 * `modify_booking_btn_*`, `complete_booking_btn_*`, `cancel_booking_btn_*`, `rebook_btn_*`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReceiptAppointmentCard(
    appointment: AppointmentEntity,
    strings: BilingualStrings,
    onCancelClick: (Int) -> Unit,
    onRebookClick: (AppointmentEntity) -> Unit,
    onModifyClick: ((AppointmentEntity) -> Unit)? = null,
    onMarkCompletedClick: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors
    val context = LocalContext.current
    var showQrPassDialog by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }

    // Art direction (Dec 2026): the left strip is the only status colour on the ticket.
    // Upcoming = the action colour (plum in light, gold in dark), done = green, cancelled = red.
    val stripColor = when (appointment.status) {
        "UPCOMING" -> colors.accentLightGold
        "COMPLETED" -> colors.statusSuccess
        else -> colors.statusError
    }
    val statusText = when (appointment.status) {
        "UPCOMING" -> strings.statusUpcoming
        "COMPLETED" -> strings.statusCompleted
        else -> strings.statusCancelled
    }

    val cardBrush = if (tier == DzRenderTier.LITE) {
        Brush.verticalGradient(listOf(colors.surfaceCard, colors.surfaceCard))
    } else {
        Brush.verticalGradient(listOf(colors.satinGradientStart, colors.satinGradientEnd))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("receipt_appointment_${appointment.id}"),
        shape = RoundedCornerShape(tokens.radius.card),
        color = colors.surfaceCard,
        border = if (tier == DzRenderTier.LITE) BorderStroke(0.65.dp, colors.borderSubtle) else null,
        tonalElevation = if (tier == DzRenderTier.LITE) 0.dp else tokens.elevation.softCard,
        shadowElevation = if (tier == DzRenderTier.LITE) 0.dp else tokens.elevation.subtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.5.dp)
                    .fillMaxHeight()
                    .background(stripColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            ) {
                // Status: a small dot in the strip colour and a plain word that never gets cut.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("receipt_status_${appointment.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(stripColor)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (strings.isArabic) appointment.serviceNameAr else appointment.serviceNameFr,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (strings.isArabic) appointment.establishmentNameAr else appointment.establishmentNameFr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
                val stylistName = if (strings.isArabic) appointment.stylistNameAr else appointment.stylistNameFr
                if (stylistName.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = colors.accentGoldInk,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stylistName,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (appointment.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = appointment.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    // The code is isolated (LRI … PDI) so "#" stays in front of it in Arabic.
                    text = "${strings.ticketReferenceLabel} \u2066#${appointment.ticketCode}\u2069",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )

                Spacer(modifier = Modifier.height(12.dp))
                CoutureDashedDivider(color = colors.borderSubtle)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${BookingDates.display(appointment.dateLabel, strings.langCode)} • ${appointment.timeSlot}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = formatDzd(appointment.priceDzd, strings.currencySuffix),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Art direction (Dec 2026): one filled plum button per ticket, the others as plain
                // text. Second visual check (27 Dec): the three buttons in one FlowRow filled the
                // English line to the pixel and "QR Pass" was laid out but never drawn. Now the
                // text buttons (Annuler, Modifier) have their own line and the filled button always
                // starts the last line, in every language and font size.
                val proView = onMarkCompletedClick != null
                val qrIsPrimary = appointment.status == "UPCOMING" && !proView
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (appointment.status == "UPCOMING") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PremiumButton(
                                text = strings.cancelAppointmentBtn,
                                onClick = { showCancelConfirm = true },
                                style = PremiumButtonStyle.TEXT_DESTRUCTIVE,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("cancel_booking_btn_${appointment.id}")
                            )
                            if (onModifyClick != null) {
                                PremiumButton(
                                    text = strings.modifyAppointmentBtn,
                                    onClick = { onModifyClick(appointment) },
                                    style = PremiumButtonStyle.TEXT,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("modify_booking_btn_${appointment.id}")
                                )
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (appointment.status != "CANCELLED") {
                            PremiumButton(
                                text = strings.pick("Pass QR", "تذكرة QR", "QR Pass"),
                                onClick = { showQrPassDialog = true },
                                style = if (qrIsPrimary) PremiumButtonStyle.PRIMARY else PremiumButtonStyle.TEXT,
                                leadingIcon = Icons.Default.QrCode2,
                                contentPadding = PaddingValues(horizontal = if (qrIsPrimary) 16.dp else 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("qr_pass_btn_${appointment.id}")
                            )
                        }
                        if (appointment.status == "UPCOMING") {
                            if (onMarkCompletedClick != null) {
                                PremiumButton(
                                    text = strings.proMarkCompletedBtn,
                                    onClick = { onMarkCompletedClick(appointment.id) },
                                    style = PremiumButtonStyle.PRIMARY,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("complete_booking_btn_${appointment.id}")
                                )
                            }
                        } else {
                            PremiumButton(
                                text = strings.rebookBtn,
                                onClick = { onRebookClick(appointment) },
                                style = PremiumButtonStyle.PRIMARY,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("rebook_btn_${appointment.id}")
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCancelConfirm) {
        ConfirmActionDialog(
            strings = strings,
            title = ConfirmTexts.cancelBookingTitle(strings),
            message = ConfirmTexts.cancelBookingMessage(
                strings,
                salon = if (strings.isArabic) appointment.establishmentNameAr else appointment.establishmentNameFr,
                date = BookingDates.display(appointment.dateLabel, strings.langCode),
                time = appointment.timeSlot
            ),
            confirmLabel = ConfirmTexts.cancelBookingConfirm(strings),
            onConfirm = { onCancelClick(appointment.id) },
            onDismiss = { showCancelConfirm = false },
            testTagPrefix = "cancel_booking_${appointment.id}"
        )
    }

    if (showQrPassDialog) {
        val serviceName = if (strings.isArabic) appointment.serviceNameAr else appointment.serviceNameFr
        val estName = if (strings.isArabic) appointment.establishmentNameAr else appointment.establishmentNameFr
        val qrPayload = "BEAUTIZY-DZ|${appointment.ticketCode}|${appointment.establishmentId}|${appointment.dateLabel}|${appointment.timeSlot}|${appointment.priceDzd}DA"
        AlertDialog(
            onDismissRequest = { showQrPassDialog = false },
            containerColor = colors.surfaceElevated,
            modifier = Modifier.testTag("qr_pass_dialog"),
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.pick("PASS VIP BEAUTIZY DZ", "بطاقة العبور VIP", "BEAUTIZY DZ VIP PASS"),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "\u2066#${appointment.ticketCode}\u2069",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CoutureQrPassCanvas(
                        payload = qrPayload,
                        modifier = Modifier
                            .size(180.dp)
                            .testTag("qr_pass_canvas")
                    )
                    Text(
                        text = serviceName,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "$estName • ${BookingDates.display(appointment.dateLabel, strings.langCode)} • ${appointment.timeSlot}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center
                    )
                    PremiumBadge(
                        text = formatDzd(appointment.priceDzd, strings.currencySuffix),
                        tone = PremiumBadgeTone.GOLD
                    )
                }
            },
            confirmButton = {
                PremiumButton(
                    text = strings.closeBtn,
                    style = PremiumButtonStyle.PRIMARY,
                    onClick = { showQrPassDialog = false },
                    modifier = Modifier.testTag("qr_pass_close_btn")
                )
            },
            dismissButton = {
                PremiumButton(
                    text = strings.pick("Partager", "مشاركة", "Share"),
                    style = PremiumButtonStyle.OUTLINED,
                    leadingIcon = Icons.Default.Share,
                    onClick = {
                        val shareText = "BEAUTIZY DZ — Pass #${appointment.ticketCode}\n$serviceName\n$estName\n${BookingDates.display(appointment.dateLabel, strings.langCode)} • ${appointment.timeSlot}\n${formatDzd(appointment.priceDzd, strings.currencySuffix)}"
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Pass #${appointment.ticketCode}")
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(shareIntent, "BEAUTIZY DZ"))
                        }
                    },
                    modifier = Modifier.testTag("qr_pass_share_btn")
                )
            }
        )
    }
}

@Composable
fun VeroTopBar(
    title: String,
    subtitle: String? = null,
    languageCode: String,
    unreadNotificationsCount: Int,
    onBackClick: (() -> Unit)? = null,
    onLanguageToggle: (String) -> Unit,
    onLocationClick: (() -> Unit)? = null,
    onNotificationsClick: (() -> Unit)? = null
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors

    val topBarBackground = if (tier == DzRenderTier.LITE) {
        colors.canvasBackground
    } else {
        colors.surfaceCard.copy(alpha = 0.94f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(topBarBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (onBackClick != null) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("top_bar_back_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceBeige),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.accentGoldInk,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                } else if (subtitle != null) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceBeige,
                        border = BorderStroke(0.9.dp, colors.accentGoldTrim.copy(alpha = 0.68f)),
                        modifier = Modifier
                            .padding(start = 2.dp, end = 6.dp)
                            .size(36.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_app_logo_icon_1795913050078),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(1.5.dp)
                                .clip(CircleShape)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = if (onBackClick == null && subtitle == null) 4.dp else 2.dp)
                        .then(
                            if (onLocationClick != null) {
                                Modifier
                                    .testTag("top_bar_location_selector")
                                    .clickable { onLocationClick() }
                            } else Modifier
                        ),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = if (onBackClick == null && subtitle != null) {
                            MaterialTheme.typography.titleLarge
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = colors.accentGoldInk,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentGoldInk,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                LanguageTogglePill(
                    languageCode = languageCode,
                    onToggleLanguage = onLanguageToggle
                )
                if (onNotificationsClick != null) {
                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("top_bar_notifications_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationsCount > 0) {
                                    Badge(
                                        containerColor = colors.accentLightGold,
                                        contentColor = colors.onGoldCta
                                    ) {
                                        Text(
                                            text = unreadNotificationsCount.toString(),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = colors.inkPrimary
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(
            thickness = 0.55.dp,
            color = if (tier == DzRenderTier.REALISTIC) colors.accentGoldTrim.copy(alpha = 0.35f) else colors.borderSubtle.copy(alpha = 0.55f)
        )
    }
}

@Composable
fun RatingPill(
    rating: Double,
    reviewCount: Int,
    modifier: Modifier = Modifier,
    demoLabel: String? = null
) {
    val darkBackdrop = DzPaletteRegistry.VelvetNightDark.canvasBackground
    val lightInk = DzPaletteRegistry.VelvetNightDark.inkPrimary
    val goldStar = DzPaletteRegistry.VelvetNightDark.accentGoldTrim
    val labelText = if (!demoLabel.isNullOrBlank()) {
        "$rating · $demoLabel"
    } else {
        "$rating ($reviewCount)"
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = darkBackdrop.copy(alpha = 0.84f),
        border = BorderStroke(0.6.dp, goldStar.copy(alpha = 0.55f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = goldStar,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelMedium,
                color = lightInk,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
