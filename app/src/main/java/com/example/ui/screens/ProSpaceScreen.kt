package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AlgeriaGeoData
import com.example.data.AlgerianValidation
import com.example.data.AppointmentEntity
import com.example.data.BookingDates
import com.example.data.BeautizyCatalog
import com.example.data.CustomServiceEntity
import com.example.data.ProClientEntity
import com.example.data.ProGalleryEntity
import com.example.data.ProProfileEntity
import com.example.data.ProTeamMemberEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ConfirmTexts
import com.example.ui.components.DemoRecordBadge
import com.example.ui.components.ReceiptAppointmentCard
import com.example.ui.components.formatDzd
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.factory.PremiumCard
import com.example.ui.factory.PremiumEmptyState
import com.example.ui.factory.PremiumFilterChip
import com.example.ui.factory.PremiumSectionHeader
import com.example.ui.factory.PremiumTabBar
import com.example.ui.factory.PremiumTextField
import com.example.ui.strings.BilingualStrings

/**
 * Screen 17: [ProDashboardScreen] — Phase 3 ULTRA PREMIUM Visual Refactor.
 * 100% token-driven via [LocalDzDesignTokens] & [LocalDzRenderTier].
 */
@Composable
fun ProDashboardScreen(
    strings: BilingualStrings,
    appointments: List<AppointmentEntity>,
    customServices: List<CustomServiceEntity>,
    proProfile: ProProfileEntity?,
    proTeam: List<ProTeamMemberEntity>,
    proGallery: List<ProGalleryEntity>,
    proClients: List<ProClientEntity>,
    selectedWilayaCode: Int,
    onSaveProProfile: (ProProfileEntity) -> Unit,
    onAddService: (String, String, Int, Int) -> Unit,
    onToggleServiceAvailability: (CustomServiceEntity) -> Unit,
    onUpdateServicePrice: (CustomServiceEntity, Int) -> Unit,
    onDeleteService: (Int) -> Unit,
    onCompleteAppointment: (Int) -> Unit,
    onCancelAppointment: (Int) -> Unit,
    onRescheduleAppointment: (Int, String, String, String) -> Unit,
    onRebookAppointment: (AppointmentEntity) -> Unit,
    onAddClient: (String, String, String) -> Unit,
    onLogClientVisit: (Int, Int) -> Unit,
    onAddTeamMember: (String, String, String, String) -> Unit,
    onToggleTeamAvailability: (ProTeamMemberEntity) -> Unit,
    onDeleteTeamMember: (Int) -> Unit,
    onAddGalleryPhoto: (String, String, String, String) -> Unit,
    onDeleteGalleryPhoto: (Int) -> Unit,
    onRegisterEstablishment: (String, String, String, String) -> Unit,
    onOpenMerchantSpace: (() -> Unit)? = null,
    onAddRealGalleryPhoto: ((Uri, String, String, String) -> Unit)? = null,
    newCameraUri: () -> Uri? = { null },
    serverStatusBanner: (@Composable () -> Unit)? = null
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    var selectedTab by remember { mutableIntStateOf(0) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var reschedulingAppt by remember { mutableStateOf<AppointmentEntity?>(null) }

    val tabs = listOf(
        strings.proTabOverview,
        strings.proTabBookings,
        strings.proTabCatalog,
        strings.proTabClients,
        strings.proTabTeamGallery
    )

    // The validated professional's own salon decides the wilaya shown; the selected one otherwise.
    val wilaya = AlgeriaGeoData.getWilayaByCode(
        proProfile?.wilayaCode?.takeIf { it in 1..58 } ?: selectedWilayaCode
    )
    val totalRevenue = appointments.filter { it.status != "CANCELLED" }.sumOf { it.priceDzd }
    val activeBookingsCount = appointments.count { it.status == "UPCOMING" }
    val completedCount = appointments.count { it.status == "COMPLETED" }
    val completionRate = if (appointments.isEmpty()) 0 else ((completedCount * 100) / appointments.size)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .imePadding()
    ) {
        if (proProfile != null) {
            Text(
                text = listOf(proProfile.nameFr, proProfile.communeName).filter { it.isNotBlank() }.joinToString(" • "),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.inkPrimary,
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("pro_space_salon_name")
            )
        }
        serverStatusBanner?.invoke()
        PremiumTabBar(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = { idx ->
                selectedTab = idx
                feedbackMsg = null
            },
            scrollable = true,
            tabTestTagPrefix = "pro_tab"
        )

        AnimatedVisibility(visible = feedbackMsg != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(tokens.radius.input),
                color = colors.statusSuccess.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, colors.statusSuccess)
            ) {
                Text(
                    text = feedbackMsg.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.statusSuccess,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        when (selectedTab) {
            0 -> ProOverviewTab(
                strings = strings,
                wilayaLabel = "${wilaya.codeStr} - ${strings.pick(wilaya.nameFr, wilaya.nameAr, wilaya.nameEn)}",
                totalRevenue = totalRevenue,
                activeBookingsCount = activeBookingsCount,
                completionRate = completionRate,
                clientsCount = proClients.size,
                teamCount = proTeam.size,
                onRegisterEstablishment = { nFr, nAr, owner, phone ->
                    onRegisterEstablishment(nFr, nAr, owner, phone)
                    feedbackMsg = strings.pick(
                        "Établissement soumis à l'Administration Nationale (Statut En attente).",
                        "تم إرسال طلب تسجيل الصالون للإدارة الوطنية بنجاح.",
                        "Establishment submitted to National Admin (Pending verification)."
                    )
                },
                onOpenMerchantSpace = onOpenMerchantSpace
            )

            1 -> ProBookingsTab(
                strings = strings,
                appointments = appointments,
                onCompleteAppointment = { id ->
                    onCompleteAppointment(id)
                    feedbackMsg = strings.pick(
                        "Rendez-vous marqué comme terminé.",
                        "تم تحديث حالة الموعد إلى مكتمل.",
                        "Appointment marked as completed."
                    )
                },
                onCancelAppointment = onCancelAppointment,
                onModifyAppointment = { reschedulingAppt = it },
                onRebookAppointment = onRebookAppointment
            )

            2 -> ProCatalogAndProfileTab(
                strings = strings,
                proProfile = proProfile,
                customServices = customServices,
                onSaveProProfile = { updated ->
                    onSaveProProfile(updated)
                    feedbackMsg = strings.authSuccessSaved
                },
                onAddService = { nFr, nAr, price, dur ->
                    onAddService(nFr, nAr, price, dur)
                    feedbackMsg = strings.pick(
                        "Prestation ajoutée.",
                        "تمت إضافة الخدمة.",
                        "Service added."
                    )
                },
                onToggleServiceAvailability = onToggleServiceAvailability,
                onUpdateServicePrice = onUpdateServicePrice,
                onDeleteService = onDeleteService
            )

            3 -> ProClientsTab(
                strings = strings,
                clients = proClients,
                onAddClient = { name, phone, notes ->
                    onAddClient(name, phone, notes)
                    feedbackMsg = strings.pick(
                        "Fiche cliente enregistrée dans le CRM local.",
                        "تم حفظ بطاقة الزبونة في سجل CRM المحلي.",
                        "Client card saved to local CRM."
                    )
                },
                onLogClientVisit = { clientId, amount ->
                    onLogClientVisit(clientId, amount)
                    feedbackMsg = strings.pick(
                        "Visite (+3 500 DA & points fidélité) enregistrée.",
                        "تم تسجيل زيارة جديدة وتحديث نقاط الوفاء.",
                        "Visit (+3,500 DZD & loyalty points) logged."
                    )
                }
            )

            4 -> ProTeamAndGalleryTab(
                strings = strings,
                team = proTeam,
                gallery = proGallery,
                onAddTeamMember = { name, role, phone, spec ->
                    onAddTeamMember(name, role, phone, spec)
                    feedbackMsg = strings.pick(
                        "Membre d'équipe ajouté.",
                        "تمت إضافة عضو جديد للفريق.",
                        "Team member added."
                    )
                },
                onToggleTeamAvailability = onToggleTeamAvailability,
                onDeleteTeamMember = onDeleteTeamMember,
                onAddGalleryPhoto = { capFr, capAr, tag, key ->
                    onAddGalleryPhoto(capFr, capAr, tag, key)
                    feedbackMsg = strings.pick(
                        "Photo publiée dans la galerie du salon.",
                        "تمت إضافة الصورة إلى معرض الصالون.",
                        "Photo published to salon gallery."
                    )
                },
                onDeleteGalleryPhoto = onDeleteGalleryPhoto,
                onAddRealGalleryPhoto = onAddRealGalleryPhoto,
                newCameraUri = newCameraUri,
                onProblem = { feedbackMsg = it }
            )
        }
    }

    val editing = reschedulingAppt
    if (editing != null) {
        ProRescheduleDialog(
            appointment = editing,
            strings = strings,
            onDismiss = { reschedulingAppt = null },
            onSave = { newDate, newTime, newNotes ->
                onRescheduleAppointment(editing.id, newDate, newTime, newNotes)
                reschedulingAppt = null
                feedbackMsg = strings.pick(
                    "Créneau reprogrammé : $newDate à $newTime.",
                    "تم تعديل الموعد إلى $newDate على الساعة $newTime.",
                    "Appointment rescheduled to $newDate at $newTime."
                )
            }
        )
    }
}

@Composable
private fun ProOverviewTab(
    strings: BilingualStrings,
    wilayaLabel: String,
    totalRevenue: Int,
    activeBookingsCount: Int,
    completionRate: Int,
    clientsCount: Int,
    teamCount: Int,
    onRegisterEstablishment: (String, String, String, String) -> Unit,
    onOpenMerchantSpace: (() -> Unit)? = null
) {
    val colors = LocalDzDesignTokens.current.colors

    var showRegisterForm by remember { mutableStateOf(false) }
    var regNameFr by remember { mutableStateOf("") }
    var regNameAr by remember { mutableStateOf("") }
    var regOwner by remember { mutableStateOf("") }
    var regPhone by remember { mutableStateOf("+213 5") }
    var regError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("pro_overview_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = strings.pick("ATELIER PRO MAISON", "استوديو المحترفين", "MAISON PRO STUDIO"),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${strings.proDashboardTitle} • $wilayaLabel",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                DemoRecordBadge(strings.demoBadge)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProKpiCard(
                    title = strings.proRevenueLabel,
                    value = formatDzd(totalRevenue, strings.currencySuffix),
                    modifier = Modifier.weight(1f)
                )
                ProKpiCard(
                    title = strings.proActiveBookingsLabel,
                    value = activeBookingsCount.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProKpiCard(
                    title = strings.proCompletedRateLabel,
                    value = "$completionRate%",
                    modifier = Modifier.weight(1f)
                )
                ProKpiCard(
                    title = "${strings.proTabClients} / ${strings.proTabTeamGallery}",
                    value = "$clientsCount / $teamCount",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Phase 4: Professional Space Capabilities & Commercial Bridge
        item {
            PremiumCard(
                elevated = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pro_capabilities_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.pick(
                            "Capacités de votre Espace Professionnel",
                            "قدرات فضائك المهني",
                            "Your Professional Space Capabilities"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.pick(
                            "• Agenda & RDV : confirmation, reprogrammation et suivi complet en DZD.\n• Catalogue Prestations : tarifs, durées et disponibilités en temps réel.\n• Fichier Clients & Équipe : CRM local, fidélité, collaborateurs et galerie.",
                            "• جدول المواعيد: تأكيد وإعادة جدولة ومتابعة كاملة بالدينار الجزائري.\n• دليل الخدمات: الأسعار والمدد والتوفر الفوري.\n• ملف الزبونات والفريق: سجل CRM محلي، نقاط الوفاء، الفريق والمعرض.",
                            "• Agenda & Bookings: confirmation, rescheduling and full DZD tracking.\n• Service Catalog: live pricing, durations and availability controls.\n• Client CRM & Team: local client file, loyalty, specialists and gallery."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                    if (onOpenMerchantSpace != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        PremiumButton(
                            text = strings.pick(
                                "Ouvrir l'Espace Boutique & Produits",
                                "فتح فضاء المتجر والمنتجات",
                                "Open Commercial & Products Space"
                            ),
                            onClick = onOpenMerchantSpace,
                            style = PremiumButtonStyle.SECONDARY,
                            leadingIcon = Icons.Default.Storefront,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pro_open_merchant_space_btn")
                        )
                    }
                }
            }
        }

        item {
            PremiumCard(
                highlighted = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Storefront, contentDescription = null, tint = colors.accentGoldInk)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.proRegisterEstablishmentBtn,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        PremiumButton(
                            text = if (showRegisterForm) strings.closeBtn else strings.proRegisterEstablishmentBtn,
                            onClick = { showRegisterForm = !showRegisterForm },
                            style = PremiumButtonStyle.OUTLINED,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("pro_toggle_register_form_btn")
                        )
                    }

                    AnimatedVisibility(visible = showRegisterForm) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PremiumTextField(
                                value = regNameFr,
                                onValueChange = { regNameFr = it; regError = null },
                                label = strings.pick("Nom du salon (FR)", "اسم الصالون (فرنسي)", "Salon Name (FR)"),
                                modifier = Modifier.testTag("pro_reg_name_fr_input")
                            )
                            PremiumTextField(
                                value = regNameAr,
                                onValueChange = { regNameAr = it },
                                label = strings.pick("Nom du salon (AR)", "اسم الصالون (عربي)", "Salon Name (AR)")
                            )
                            PremiumTextField(
                                value = regOwner,
                                onValueChange = { regOwner = it; regError = null },
                                label = strings.fullNameLabel
                            )
                            PremiumTextField(
                                value = regPhone,
                                onValueChange = { regPhone = it; regError = null },
                                label = strings.phoneLabel,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                            )
                            if (regError != null) {
                                Text(
                                    text = regError.orEmpty(),
                                    color = colors.statusError,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            PremiumButton(
                                text = strings.proRegisterEstablishmentBtn,
                                onClick = {
                                    when {
                                        regNameFr.isBlank() || regOwner.isBlank() -> regError = strings.authErrorRequiredFields
                                        !AlgerianValidation.isValidAlgerianPhone(regPhone) -> regError = strings.authErrorInvalidPhone
                                        else -> {
                                            onRegisterEstablishment(
                                                regNameFr.trim(),
                                                regNameAr.ifBlank { regNameFr.trim() },
                                                regOwner.trim(),
                                                AlgerianValidation.formatAlgerianPhone(regPhone)
                                            )
                                            regNameFr = ""
                                            regNameAr = ""
                                            regOwner = ""
                                            showRegisterForm = false
                                        }
                                    }
                                },
                                style = PremiumButtonStyle.PRIMARY,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pro_submit_establishment_btn")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProBookingsTab(
    strings: BilingualStrings,
    appointments: List<AppointmentEntity>,
    onCompleteAppointment: (Int) -> Unit,
    onCancelAppointment: (Int) -> Unit,
    onModifyAppointment: (AppointmentEntity) -> Unit,
    onRebookAppointment: (AppointmentEntity) -> Unit
) {
    val colors = LocalDzDesignTokens.current.colors
    var statusFilter by remember { mutableStateOf("ALL") }
    var stylistFilter by remember { mutableStateOf("ALL") }

    val stylistNames = remember(appointments, strings.isArabic) {
        appointments
            .map { if (strings.isArabic) it.stylistNameAr else it.stylistNameFr }
            .filter { it.isNotBlank() }
            .distinct()
    }
    val filteredAppointments = remember(appointments, statusFilter, stylistFilter, strings.isArabic) {
        appointments.filter { appt ->
            val statusMatches = statusFilter == "ALL" || appt.status == statusFilter
            val sName = if (strings.isArabic) appt.stylistNameAr else appt.stylistNameFr
            val stylistMatches = stylistFilter == "ALL" || sName == stylistFilter
            statusMatches && stylistMatches
        }
    }
    val matchingRevenue = filteredAppointments.filter { it.status != "CANCELLED" }.sumOf { it.priceDzd }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("pro_bookings_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PremiumCard(
                highlighted = true,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pro_bookings_summary_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.pick("AGENDA CONCIERGERIE PRO", "جدول المواعيد المهني", "PRO CONCIERGE SCHEDULE"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${filteredAppointments.size} ${strings.pick("rendez-vous", "مواعيد", "appointments")}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = formatDzd(matchingRevenue, strings.currencySuffix),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val statusChips = listOf(
                    "ALL" to strings.filterAll,
                    "UPCOMING" to strings.statusUpcoming,
                    "COMPLETED" to strings.statusCompleted
                )
                items(statusChips) { (code, label) ->
                    PremiumFilterChip(
                        selected = statusFilter == code,
                        label = label,
                        onClick = { statusFilter = code },
                        modifier = Modifier.testTag("pro_bookings_status_filter_$code")
                    )
                }
            }
        }

        if (stylistNames.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        PremiumFilterChip(
                            selected = stylistFilter == "ALL",
                            label = strings.pick("Toute l'équipe", "كل الفريق", "All Team"),
                            onClick = { stylistFilter = "ALL" },
                            modifier = Modifier.testTag("pro_bookings_stylist_filter_ALL")
                        )
                    }
                    items(stylistNames.size) { idx ->
                        val sName = stylistNames[idx]
                        PremiumFilterChip(
                            selected = stylistFilter == sName,
                            label = sName,
                            onClick = { stylistFilter = sName },
                            modifier = Modifier.testTag("pro_bookings_stylist_filter_$idx")
                        )
                    }
                }
            }
        }

        if (filteredAppointments.isEmpty()) {
            item {
                PremiumEmptyState(
                    icon = Icons.Default.CalendarMonth,
                    title = strings.emptyAppointmentsTitle,
                    subtitle = strings.emptyAppointmentsDesc
                )
            }
        } else {
            items(filteredAppointments, key = { it.id }) { appt ->
                ReceiptAppointmentCard(
                    appointment = appt,
                    strings = strings,
                    onCancelClick = onCancelAppointment,
                    onRebookClick = onRebookAppointment,
                    onModifyClick = onModifyAppointment,
                    onMarkCompletedClick = onCompleteAppointment
                )
            }
        }
    }
}

@Composable
private fun ProCatalogAndProfileTab(
    strings: BilingualStrings,
    proProfile: ProProfileEntity?,
    customServices: List<CustomServiceEntity>,
    onSaveProProfile: (ProProfileEntity) -> Unit,
    onAddService: (String, String, Int, Int) -> Unit,
    onToggleServiceAvailability: (CustomServiceEntity) -> Unit,
    onUpdateServicePrice: (CustomServiceEntity, Int) -> Unit,
    onDeleteService: (Int) -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    var serviceToDelete by remember { mutableStateOf<CustomServiceEntity?>(null) }
    serviceToDelete?.let { srv ->
        ConfirmActionDialog(
            strings = strings,
            title = ConfirmTexts.deleteTitle(strings, strings.pick(srv.nameFr, srv.nameAr.ifBlank { srv.nameFr }, srv.nameFr)),
            message = ConfirmTexts.deleteMessage(strings),
            confirmLabel = ConfirmTexts.deleteConfirm(strings),
            onConfirm = { onDeleteService(srv.id) },
            onDismiss = { serviceToDelete = null },
            testTagPrefix = "pro_delete_srv_${srv.id}"
        )
    }

    var salonName by remember(proProfile) { mutableStateOf(proProfile?.nameFr ?: "Maison Vero Luxe — Oran") }
    var salonPhone by remember(proProfile) { mutableStateOf(proProfile?.phone ?: "+213 41 72 40 15") }
    var salonAddress by remember(proProfile) { mutableStateOf(proProfile?.address ?: "Boulevard Akid Lotfi, Bir El Djir, Oran") }
    var openingHours by remember(proProfile) { mutableStateOf(proProfile?.openingHours ?: "09:00 - 20:00") }
    var workingDays by remember(proProfile) { mutableStateOf(proProfile?.workingDaysCsv ?: "Sam,Dim,Lun,Mar,Mer,Jeu") }
    var isBookingOpen by remember(proProfile) { mutableStateOf(proProfile?.isBookingOpen ?: true) }

    var srvFr by remember { mutableStateOf("") }
    var srvAr by remember { mutableStateOf("") }
    var srvPrice by remember { mutableStateOf("4500") }
    var srvDur by remember { mutableStateOf("60") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PremiumCard(
                highlighted = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.proProfileEditorTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentGoldInk
                    )
                    PremiumTextField(
                        value = salonName,
                        onValueChange = { salonName = it },
                        label = strings.pick("Nom de l'établissement", "اسم الصالون", "Salon Name")
                    )
                    PremiumTextField(
                        value = salonPhone,
                        onValueChange = { salonPhone = it },
                        label = strings.phoneLabel,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    PremiumTextField(
                        value = salonAddress,
                        onValueChange = { salonAddress = it },
                        label = strings.pick("Adresse complète", "العنوان الكامل", "Full Address")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PremiumTextField(
                            value = openingHours,
                            onValueChange = { openingHours = it },
                            label = strings.proOpeningHoursLabel,
                            modifier = Modifier.weight(1f)
                        )
                        PremiumTextField(
                            value = workingDays,
                            onValueChange = { workingDays = it },
                            label = strings.pick("Jours", "الأيام", "Days"),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.pick("Réservations en ligne ouvertes", "الحجز المباشر مفتوح", "Online Booking Open"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkPrimary
                        )
                        Switch(
                            checked = isBookingOpen,
                            onCheckedChange = { isBookingOpen = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onGoldCta, checkedTrackColor = colors.accentLightGold)
                        )
                    }
                    PremiumButton(
                        text = strings.saveProfileBtn,
                        onClick = {
                            val base = proProfile ?: ProProfileEntity(
                                id = "est_oran_vero_akid",
                                nameFr = salonName,
                                nameAr = salonName,
                                nameEn = salonName,
                                ownerName = "Yasmine Khelifi",
                                phone = salonPhone,
                                address = salonAddress,
                                wilayaCode = 31,
                                communeName = "Bir El Djir",
                                openingHours = openingHours,
                                workingDaysCsv = workingDays,
                                isBookingOpen = isBookingOpen
                            )
                            onSaveProProfile(
                                base.copy(
                                    nameFr = salonName.trim(),
                                    phone = salonPhone.trim(),
                                    address = salonAddress.trim(),
                                    openingHours = openingHours.trim(),
                                    workingDaysCsv = workingDays.trim(),
                                    isBookingOpen = isBookingOpen
                                )
                            )
                        },
                        style = PremiumButtonStyle.PRIMARY,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_save_profile_btn")
                    )
                }
            }
        }

        item {
            PremiumCard(
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.addServiceTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    PremiumTextField(
                        value = srvFr,
                        onValueChange = { srvFr = it },
                        label = strings.serviceNameFrHint,
                        modifier = Modifier.testTag("pro_service_fr_input")
                    )
                    PremiumTextField(
                        value = srvAr,
                        onValueChange = { srvAr = it },
                        label = strings.serviceNameArHint
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PremiumTextField(
                            value = srvPrice,
                            onValueChange = { srvPrice = it.filter { c -> c.isDigit() } },
                            label = strings.servicePriceDzdHint,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        PremiumTextField(
                            value = srvDur,
                            onValueChange = { srvDur = it.filter { c -> c.isDigit() } },
                            label = strings.serviceDurationHint,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PremiumButton(
                        text = strings.addServiceSubmitBtn,
                        onClick = {
                            onAddService(
                                srvFr.trim(),
                                srvAr.ifBlank { srvFr.trim() },
                                srvPrice.toIntOrNull() ?: 4500,
                                srvDur.toIntOrNull() ?: 60
                            )
                            srvFr = ""
                            srvAr = ""
                        },
                        leadingIcon = Icons.Default.Add,
                        style = PremiumButtonStyle.PRIMARY,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_add_service_btn")
                    )
                }
            }
        }

        item {
            PremiumSectionHeader(
                eyebrow = strings.pick("CARTE DES SOINS", "قائمة الخدمات", "SERVICE MENU"),
                title = strings.proManageServicesTitle
            )
        }

        items(customServices, key = { it.id }) { srv ->
            PremiumCard(
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isArabic) srv.nameAr else srv.nameFr,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${formatDzd(srv.priceDzd, strings.currencySuffix)} • ${srv.durationMinutes} ${strings.durationMinSuffix}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    PremiumButton(
                        text = "+500",
                        onClick = { onUpdateServicePrice(srv, srv.priceDzd + 500) },
                        style = PremiumButtonStyle.OUTLINED,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Switch(
                        checked = srv.isAvailable,
                        onCheckedChange = { onToggleServiceAvailability(srv) },
                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onGoldCta, checkedTrackColor = colors.accentLightGold)
                    )
                    IconButton(
                        onClick = { serviceToDelete = srv },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pro_delete_srv_${srv.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = strings.pick("Supprimer la prestation", "حذف الخدمة", "Delete service"),
                            tint = colors.statusError
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProClientsTab(
    strings: BilingualStrings,
    clients: List<ProClientEntity>,
    onAddClient: (String, String, String) -> Unit,
    onLogClientVisit: (Int, Int) -> Unit
) {
    val colors = LocalDzDesignTokens.current.colors

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+213 5") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PremiumCard(
                highlighted = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, tint = colors.accentGoldInk)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.proAddClientTitle, color = colors.inkPrimary, fontWeight = FontWeight.Bold)
                    }
                    PremiumTextField(
                        value = name,
                        onValueChange = { name = it; errorMsg = null },
                        label = strings.fullNameLabel,
                        modifier = Modifier.testTag("pro_client_name_input")
                    )
                    PremiumTextField(
                        value = phone,
                        onValueChange = { phone = it; errorMsg = null },
                        label = strings.phoneLabel,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    PremiumTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = strings.pick("Préférences / Notes", "ملاحظات وتفضيلات", "Preferences / Notes")
                    )
                    if (errorMsg != null) {
                        Text(errorMsg.orEmpty(), color = colors.statusError, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    PremiumButton(
                        text = strings.proAddClientTitle,
                        onClick = {
                            when {
                                name.isBlank() -> errorMsg = strings.authErrorRequiredFields
                                !AlgerianValidation.isValidAlgerianPhone(phone) -> errorMsg = strings.authErrorInvalidPhone
                                else -> {
                                    onAddClient(name.trim(), AlgerianValidation.formatAlgerianPhone(phone), notes.trim())
                                    name = ""
                                    notes = ""
                                }
                            }
                        },
                        style = PremiumButtonStyle.PRIMARY,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_add_client_btn")
                    )
                }
            }
        }

        items(clients, key = { it.id }) { client ->
            PremiumCard(
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(client.fullName, style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary, fontWeight = FontWeight.Bold)
                        Text(client.phone, style = MaterialTheme.typography.bodySmall, color = colors.accentGoldInk)
                        if (client.notes.isNotBlank()) {
                            Text(client.notes, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${client.visitsCount}x • ${formatDzd(client.totalSpentDzd, strings.currencySuffix)} • ${client.loyaltyPoints} pts",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.statusSuccess,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    PremiumButton(
                        text = strings.proLogVisitBtn,
                        onClick = { onLogClientVisit(client.id, 3500) },
                        style = PremiumButtonStyle.PRIMARY,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("pro_log_visit_${client.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ProTeamAndGalleryTab(
    strings: BilingualStrings,
    team: List<ProTeamMemberEntity>,
    gallery: List<ProGalleryEntity>,
    onAddTeamMember: (String, String, String, String) -> Unit,
    onToggleTeamAvailability: (ProTeamMemberEntity) -> Unit,
    onDeleteTeamMember: (Int) -> Unit,
    onAddGalleryPhoto: (String, String, String, String) -> Unit,
    onDeleteGalleryPhoto: (Int) -> Unit,
    onAddRealGalleryPhoto: ((Uri, String, String, String) -> Unit)? = null,
    newCameraUri: () -> Uri? = { null },
    onProblem: (String) -> Unit = {}
) {
    val colors = LocalDzDesignTokens.current.colors
    var memberToDelete by remember { mutableStateOf<ProTeamMemberEntity?>(null) }
    var photoToDelete by remember { mutableStateOf<ProGalleryEntity?>(null) }
    memberToDelete?.let { member ->
        ConfirmActionDialog(
            strings = strings,
            title = ConfirmTexts.deleteTitle(strings, member.name),
            message = ConfirmTexts.deleteMessage(strings),
            confirmLabel = ConfirmTexts.deleteConfirm(strings),
            onConfirm = { onDeleteTeamMember(member.id) },
            onDismiss = { memberToDelete = null },
            testTagPrefix = "pro_delete_member_${member.id}"
        )
    }
    photoToDelete?.let { photo ->
        ConfirmActionDialog(
            strings = strings,
            title = ConfirmTexts.deleteTitle(strings, strings.pick(photo.captionFr, photo.captionAr, photo.captionEn)),
            message = ConfirmTexts.deleteMessage(strings),
            confirmLabel = ConfirmTexts.deleteConfirm(strings),
            onConfirm = { onDeleteGalleryPhoto(photo.id) },
            onDismiss = { photoToDelete = null },
            testTagPrefix = "pro_delete_photo_${photo.id}"
        )
    }

    var memberName by remember { mutableStateOf("") }
    var memberRole by remember { mutableStateOf("") }
    var memberPhone by remember { mutableStateOf("+213 550 00 00 00") }
    var memberSpec by remember { mutableStateOf("") }

    var photoCaptionFr by remember { mutableStateOf("") }
    var photoCaptionAr by remember { mutableStateOf("") }
    var photoTag by remember { mutableStateOf("Coiffure") }
    var selectedDrawableKey by remember { mutableStateOf("coiffure") }
    val drawableOptions = listOf("hero_oran", "coiffure", "hammam", "elixir")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PremiumCard(
                highlighted = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Group, contentDescription = null, tint = colors.accentGoldInk)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.proAddTeamMemberTitle, color = colors.inkPrimary, fontWeight = FontWeight.Bold)
                    }
                    PremiumTextField(value = memberName, onValueChange = { memberName = it }, label = strings.fullNameLabel)
                    PremiumTextField(
                        value = memberRole,
                        onValueChange = { memberRole = it },
                        label = strings.pick("Poste (ex: Coloriste)", "المنصب المهني", "Role Title")
                    )
                    PremiumTextField(
                        value = memberSpec,
                        onValueChange = { memberSpec = it },
                        label = strings.pick("Spécialités", "التخصصات", "Specialties")
                    )
                    PremiumButton(
                        text = strings.proAddTeamMemberTitle,
                        onClick = {
                            if (memberName.isNotBlank()) {
                                onAddTeamMember(
                                    memberName.trim(),
                                    memberRole.ifBlank { "Styliste" },
                                    memberPhone.trim(),
                                    memberSpec.ifBlank { "Beauté & Soin" }
                                )
                                memberName = ""
                                memberRole = ""
                                memberSpec = ""
                            }
                        },
                        style = PremiumButtonStyle.PRIMARY,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_add_team_btn")
                    )
                }
            }
        }

        items(team, key = { it.id }) { member ->
            PremiumCard(
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.name, color = colors.inkPrimary, fontWeight = FontWeight.Bold)
                        Text(member.roleTitle, style = MaterialTheme.typography.bodySmall, color = colors.accentGoldInk)
                        Text(member.specialties, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                    }
                    Switch(
                        checked = member.isAvailable,
                        onCheckedChange = { onToggleTeamAvailability(member) },
                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onGoldCta, checkedTrackColor = colors.accentLightGold)
                    )
                    IconButton(
                        onClick = { memberToDelete = member },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = strings.pick("Supprimer le membre", "حذف العضو", "Delete team member"),
                            tint = colors.statusError
                        )
                    }
                }
            }
        }

        item {
            PremiumCard(
                highlighted = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = colors.accentGoldInk)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.proAddGalleryPhotoTitle, color = colors.inkPrimary, fontWeight = FontWeight.Bold)
                    }
                    if (onAddRealGalleryPhoto == null) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(drawableOptions) { key ->
                                PremiumFilterChip(
                                    label = key,
                                    selected = selectedDrawableKey == key,
                                    onClick = { selectedDrawableKey = key }
                                )
                            }
                        }
                    }
                    PremiumTextField(
                        value = photoCaptionFr,
                        onValueChange = { photoCaptionFr = it },
                        label = strings.pick("Légende photo (FR)", "وصف الصورة (فرنسي)", "Photo Caption (FR)")
                    )
                    PremiumTextField(
                        value = photoCaptionAr,
                        onValueChange = { photoCaptionAr = it },
                        label = strings.pick("Légende photo (AR)", "وصف الصورة (عربي)", "Photo Caption (AR)")
                    )
                    PremiumTextField(
                        value = photoTag,
                        onValueChange = { photoTag = it },
                        label = strings.pick("Catégorie / Tag", "الوسم", "Tag")
                    )
                    if (onAddRealGalleryPhoto != null) {
                        RealPhotoButtons(
                            strings = strings,
                            newCameraUri = newCameraUri,
                            onPhoto = { uri ->
                                onAddRealGalleryPhoto(
                                    uri,
                                    photoCaptionFr.trim(),
                                    photoCaptionAr.ifBlank { photoCaptionFr.trim() },
                                    photoTag.trim()
                                )
                                photoCaptionFr = ""
                                photoCaptionAr = ""
                            },
                            onProblem = onProblem,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        PremiumButton(
                            text = strings.proAddGalleryPhotoTitle,
                            onClick = {
                                onAddGalleryPhoto(
                                    photoCaptionFr.trim(),
                                    photoCaptionAr.ifBlank { photoCaptionFr.trim() },
                                    photoTag.trim(),
                                    selectedDrawableKey
                                )
                                photoCaptionFr = ""
                                photoCaptionAr = ""
                            },
                            style = PremiumButtonStyle.PRIMARY,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pro_add_gallery_btn")
                        )
                    }
                }
            }
        }

        items(gallery, key = { it.id }) { photo ->
            PremiumCard(
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GalleryPhoto(
                        drawableKey = photo.drawableKey,
                        contentDescription = strings.pick(photo.captionFr, photo.captionAr, photo.captionEn),
                        previewSide = 240,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.pick(photo.captionFr, photo.captionAr, photo.captionEn),
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(photo.tag, style = MaterialTheme.typography.labelSmall, color = colors.accentGoldInk)
                    }
                    IconButton(
                        onClick = { photoToDelete = photo },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = strings.pick("Supprimer la photo", "حذف الصورة", "Delete photo"),
                            tint = colors.statusError
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProKpiCard(title: String, value: String, modifier: Modifier = Modifier) {
    val colors = LocalDzDesignTokens.current.colors
    PremiumCard(
        highlighted = true,
        elevated = true,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.accentLightGold)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = colors.inkSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = colors.accentGoldInk,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ProRescheduleDialog(
    appointment: AppointmentEntity,
    strings: BilingualStrings,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    val colors = LocalDzDesignTokens.current.colors
    // Real days from the phone's date (the list used to be fixed days that had passed).
    val dateChoices = remember(appointment.id, strings.langCode) {
        BookingDates.rescheduleChoices(appointment.dateLabel, BookingDates.upcoming(strings.langCode))
    }
    val timeChoices = listOf("09:30", "11:00", "14:00", "15:30", "17:00", "18:30")
    var chosenDate by remember { mutableStateOf(appointment.dateLabel) }
    var chosenTime by remember { mutableStateOf(appointment.timeSlot) }
    var notes by remember { mutableStateOf(appointment.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        titleContentColor = colors.inkPrimary,
        textContentColor = colors.inkPrimary,
        title = {
            Text(
                "${strings.modifyAppointmentBtn} \u2066#${appointment.ticketCode}\u2069",
                color = colors.accentGoldInk,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.selectDateTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(dateChoices) { d ->
                        PremiumFilterChip(
                            label = d,
                            selected = chosenDate == d,
                            onClick = { chosenDate = d }
                        )
                    }
                }
                Text(strings.selectTimeTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(timeChoices) { t ->
                        PremiumFilterChip(
                            label = t,
                            selected = chosenTime == t,
                            onClick = { chosenTime = t }
                        )
                    }
                }
                PremiumTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = strings.bookingNotesLabel
                )
            }
        },
        confirmButton = {
            PremiumButton(
                text = strings.saveScheduleBtn,
                onClick = { onSave(chosenDate, chosenTime, notes) },
                style = PremiumButtonStyle.PRIMARY,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            )
        },
        dismissButton = {
            PremiumButton(
                text = strings.closeBtn,
                onClick = onDismiss,
                style = PremiumButtonStyle.SECONDARY,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    )
}
