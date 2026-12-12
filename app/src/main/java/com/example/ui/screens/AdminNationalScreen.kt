package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.AccountTypeRequest
import com.example.data.DzManagedUser
import com.example.data.DzSalonInput
import com.example.data.DzServerSalon
import com.example.data.ServerAdminUiState
import com.example.data.AdminAuditLogEntity
import com.example.data.AdminCategoryEntity
import com.example.data.AdminUserEntity
import com.example.data.AlgeriaGeoData
import com.example.data.EstablishmentModerationEntity
import com.example.data.OrderEntity
import com.example.data.OranLaunchManager
import com.example.data.TerritorialRegistryImporter
import com.example.ui.components.DemoRecordBadge
import com.example.ui.components.VerifiedDzBadge
import com.example.ui.components.formatDzd
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumBadge
import com.example.ui.factory.PremiumBadgeTone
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
 * Screen 19: [AdminModerationScreen] — Phase 3 ULTRA PREMIUM Visual Refactor.
 * 100% token-driven via [LocalDzDesignTokens] & [LocalDzRenderTier].
 */
@Composable
fun AdminModerationScreen(
    establishments: List<EstablishmentModerationEntity>,
    adminUsers: List<AdminUserEntity>,
    adminCategories: List<AdminCategoryEntity>,
    adminAuditLogs: List<AdminAuditLogEntity>,
    orders: List<OrderEntity>,
    strings: BilingualStrings,
    onUpdateEstablishmentStatus: (String, String, Int, String, String) -> Unit,
    onToggleUserStatus: (AdminUserEntity) -> Unit,
    onToggleUserVerified: (AdminUserEntity) -> Unit,
    onAddCategory: (String, String, String) -> Unit,
    onToggleCategory: (AdminCategoryEntity) -> Unit,
    serverAdmin: ServerAdminUiState = ServerAdminUiState(),
    onRefreshServerAdmin: () -> Unit = {},
    onDecideAccountRequest: (DzManagedUser, Boolean) -> Unit = { _, _ -> },
    onAddServerSalon: (DzSalonInput) -> Unit = {},
    onDeleteServerSalon: (DzServerSalon) -> Unit = {}
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    var selectedTab by remember { mutableIntStateOf(0) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }

    val tabs = listOf(
        strings.adminTabStats,
        strings.adminTabEstablishments,
        strings.adminTabUsers,
        strings.adminTabCategories,
        strings.adminTabAudit,
        strings.pick("Serveur", "الخادم", "Server")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .imePadding()
    ) {
        PremiumTabBar(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = { idx ->
                selectedTab = idx
                feedbackMsg = null
            },
            scrollable = true,
            tabTestTagPrefix = "admin_tab"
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
            0 -> AdminNationalStatsTab(
                strings = strings,
                establishments = establishments,
                adminUsers = adminUsers,
                orders = orders
            )

            1 -> AdminEstablishmentsTab(
                strings = strings,
                establishments = establishments,
                onUpdateStatus = { id, name, wCode, status, note ->
                    onUpdateEstablishmentStatus(id, name, wCode, status, note)
                    feedbackMsg = strings.pick(
                        "Décision enregistrée dans le journal d'audit : $status ($name)",
                        "تم توثيق القرار في سجل التدقيق الإداري: $status",
                        "Decision logged to Audit Trail: $status ($name)"
                    )
                }
            )

            2 -> AdminUsersTab(
                strings = strings,
                users = adminUsers,
                onToggleUserStatus = { u ->
                    onToggleUserStatus(u)
                    feedbackMsg = strings.pick(
                        "Statut du compte mis à jour et journalisé.",
                        "تم تحديث حالة الحساب وتسجيلها.",
                        "Account status updated and audited."
                    )
                },
                onToggleUserVerified = { u ->
                    onToggleUserVerified(u)
                    feedbackMsg = strings.pick(
                        "Badge de vérification mis à jour.",
                        "تم تحديث شارة التوثيق.",
                        "Verification status updated."
                    )
                }
            )

            3 -> AdminCategoriesTab(
                strings = strings,
                categories = adminCategories,
                onAddCategory = { fr, ar, en ->
                    onAddCategory(fr, ar, en)
                    feedbackMsg = strings.pick(
                        "Catégorie nationale créée et journalisée.",
                        "تمت إضافة الفئة الوطنية بنجاح.",
                        "National category added and audited."
                    )
                },
                onToggleCategory = onToggleCategory
            )

            4 -> AdminAuditLogTab(
                strings = strings,
                logs = adminAuditLogs
            )

            5 -> AdminServerTab(
                strings = strings,
                state = serverAdmin,
                onRefresh = onRefreshServerAdmin,
                onDecide = onDecideAccountRequest,
                onAddSalon = onAddServerSalon,
                onDeleteSalon = onDeleteServerSalon
            )
        }
    }
}

/**
 * Onglet « Serveur » : les vraies données du serveur BEAUTIZY hébergé en Algérie.
 * Valider les demandes Marchand / Professionnel et gérer les salons.
 * Le serveur vérifie le rôle ADMIN à chaque action ; cet écran ne fait qu'afficher.
 */
@Composable
private fun AdminServerTab(
    strings: BilingualStrings,
    state: ServerAdminUiState,
    onRefresh: () -> Unit,
    onDecide: (DzManagedUser, Boolean) -> Unit,
    onAddSalon: (DzSalonInput) -> Unit,
    onDeleteSalon: (DzServerSalon) -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    LaunchedEffect(Unit) { onRefresh() }

    var salonName by remember { mutableStateOf("") }
    var salonNameAr by remember { mutableStateOf("") }
    var salonWilaya by remember { mutableStateOf("") }
    var salonCommune by remember { mutableStateOf("") }
    var salonAddress by remember { mutableStateOf("") }
    var salonPhone by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var salonToDelete by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_server_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val message = state.message
        if (message != null) {
            item {
                val tone = if (state.isError) colors.statusError else colors.statusSuccess
                Surface(
                    shape = RoundedCornerShape(tokens.radius.input),
                    color = tone.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, tone.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_server_message")
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tone,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (state.isServerMode) {
            item {
                PremiumSectionHeader(
                    title = strings.pick("Demandes d'espace", "طلبات الفضاءات", "Space requests"),
                    actionLabel = if (state.loading) strings.pick("Chargement…", "جارٍ التحميل…", "Loading…")
                    else strings.pick("Actualiser", "تحديث", "Refresh"),
                    actionTestTag = "admin_server_refresh_btn",
                    onActionClick = onRefresh
                )
            }

            if (state.requests.isEmpty() && !state.loading) {
                item {
                    Text(
                        text = strings.pick("Aucune demande en attente.", "لا توجد طلبات معلقة.", "No pending request."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary,
                        modifier = Modifier.testTag("admin_server_no_requests")
                    )
                }
            }

            items(state.requests, key = { "req_" + it.id }) { user ->
                val space = if (user.requestedRole == AccountTypeRequest.MERCHANT) {
                    strings.pick("Marchand", "تاجر", "Merchant")
                } else {
                    strings.pick("Professionnel", "محترف", "Professional")
                }
                PremiumCard(
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_request_${user.id}")
                ) {
                    Text(
                        user.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.pick("Demande : espace $space", "الطلب: فضاء $space", "Request: $space space") +
                            if (user.createdLabel.isNotBlank()) " • ${user.createdLabel}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.accentGoldInk
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PremiumButton(
                            text = strings.pick("Valider", "قبول", "Approve"),
                            onClick = { onDecide(user, true) },
                            style = PremiumButtonStyle.PRIMARY,
                            enabled = !state.loading,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_request_approve_${user.id}")
                        )
                        PremiumButton(
                            text = strings.pick("Refuser", "رفض", "Refuse"),
                            onClick = { onDecide(user, false) },
                            style = PremiumButtonStyle.OUTLINED,
                            enabled = !state.loading,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_request_refuse_${user.id}")
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                PremiumSectionHeader(
                    title = strings.pick("Salons sur le serveur", "الصالونات على الخادم", "Salons on the server")
                )
            }

            item {
                PremiumCard(
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_server_salon_form")
                ) {
                    Text(
                        strings.pick("Ajouter un salon", "إضافة صالون", "Add a salon"),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PremiumTextField(
                        value = salonName,
                        onValueChange = { salonName = it },
                        label = strings.pick("Nom du salon", "اسم الصالون", "Salon name"),
                        modifier = Modifier.testTag("admin_salon_name_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PremiumTextField(
                        value = salonNameAr,
                        onValueChange = { salonNameAr = it },
                        label = strings.pick("Nom en arabe (facultatif)", "الاسم بالعربية (اختياري)", "Arabic name (optional)")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PremiumTextField(
                        value = salonWilaya,
                        onValueChange = { v -> salonWilaya = v.filter { it.isDigit() }.take(2) },
                        label = strings.pick("Wilaya (numéro de 1 à 58)", "الولاية (من 1 إلى 58)", "Wilaya (1 to 58)"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.testTag("admin_salon_wilaya_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PremiumTextField(
                        value = salonCommune,
                        onValueChange = { salonCommune = it },
                        label = strings.pick("Commune", "البلدية", "Commune"),
                        modifier = Modifier.testTag("admin_salon_commune_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PremiumTextField(
                        value = salonAddress,
                        onValueChange = { salonAddress = it },
                        label = strings.pick("Adresse", "العنوان", "Address"),
                        modifier = Modifier.testTag("admin_salon_address_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PremiumTextField(
                        value = salonPhone,
                        onValueChange = { salonPhone = it },
                        label = strings.pick("Téléphone (facultatif)", "الهاتف (اختياري)", "Phone (optional)"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    formError?.let {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(it, color = colors.statusError, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    PremiumButton(
                        text = strings.pick("Ajouter sur le serveur", "إضافة إلى الخادم", "Add to the server"),
                        leadingIcon = Icons.Default.Add,
                        enabled = !state.loading,
                        onClick = {
                            val input = DzSalonInput(
                                nameFr = salonName,
                                nameAr = salonNameAr,
                                wilayaCode = salonWilaya.toIntOrNull() ?: 0,
                                communeNameFr = salonCommune,
                                addressFr = salonAddress,
                                phone = salonPhone,
                                categoryId = "cat_coiffure"
                            )
                            formError = input.validationError()
                            if (formError == null) {
                                onAddSalon(input)
                                salonName = ""
                                salonNameAr = ""
                                salonWilaya = ""
                                salonCommune = ""
                                salonAddress = ""
                                salonPhone = ""
                            }
                        },
                        style = PremiumButtonStyle.PRIMARY,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_salon_add_btn")
                    )
                }
            }

            if (state.salons.isEmpty() && !state.loading) {
                item {
                    Text(
                        text = strings.pick(
                            "Aucun salon enregistré sur le serveur pour l'instant.",
                            "لا يوجد صالون مسجل على الخادم حالياً.",
                            "No salon on the server yet."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                }
            }

            items(state.salons, key = { "salon_" + it.recordId }) { salon ->
                val wilayaName = AlgeriaGeoData.allWilayas.firstOrNull { it.code == salon.wilayaCode }?.nameFr
                    ?: "Wilaya ${salon.wilayaCode}"
                val confirming = salonToDelete == salon.recordId
                PremiumCard(
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_server_salon_${salon.recordId}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                salon.nameFr,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                listOf(salon.communeNameFr, wilayaName).filter { it.isNotBlank() }.joinToString(", "),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                        PremiumButton(
                            text = if (confirming) strings.pick("Confirmer", "تأكيد", "Confirm")
                            else strings.pick("Supprimer", "حذف", "Delete"),
                            style = PremiumButtonStyle.DESTRUCTIVE,
                            enabled = !state.loading,
                            onClick = {
                                if (confirming) {
                                    onDeleteSalon(salon)
                                    salonToDelete = null
                                } else {
                                    salonToDelete = salon.recordId
                                }
                            },
                            modifier = Modifier.testTag("admin_server_salon_delete_${salon.recordId}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminNationalStatsTab(
    strings: BilingualStrings,
    establishments: List<EstablishmentModerationEntity>,
    adminUsers: List<AdminUserEntity>,
    orders: List<OrderEntity>
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    val verifiedCount = establishments.count { it.status == "VERIFIED" }
    val gmv = orders.filter { it.status != "CANCELLED" }.sumOf { it.totalDzd }
    var territorialRefreshTick by remember { mutableIntStateOf(0) }
    val territorialAudit = remember(territorialRefreshTick) { AlgeriaGeoData.auditTerritorialIntegrity() }
    val oranMetrics = remember(establishments, adminUsers, orders, territorialRefreshTick) {
        OranLaunchManager.computeMetrics(
            establishments = establishments,
            adminUsers = adminUsers,
            merchantProducts = emptyList(),
            appointments = emptyList(),
            orders = orders
        )
    }
    var csvImportInput by remember {
        mutableStateOf("0203,02,Beni Haoua,بني حواء,02220,Beni Haoua")
    }
    var importPreviewMessage by remember { mutableStateOf<String?>(null) }

    val activeWilayaCodes = (establishments.map { it.wilayaCode } + adminUsers.map { it.wilayaCode } + listOf(31, 16, 25, 23, 19, 13))
        .distinct()
        .sortedWith(compareByDescending<Int> { it == 31 }.thenBy { it })

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PremiumCard(
                highlighted = true,
                elevated = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = colors.accentGoldInk, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.pick("GOUVERNANCE NATIONALE DZ", "الإدارة الوطنية", "NATIONAL GOVERNANCE"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(strings.adminModerationTitle, style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary, fontWeight = FontWeight.Bold)
                        Text(strings.adminSubtitle, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiCard(strings.nationalKpiUsers, adminUsers.size.toString(), Modifier.weight(1f))
                AdminKpiCard(strings.nationalKpiVerifiedSalons, "$verifiedCount / ${establishments.size}", Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiCard(strings.nationalKpiOrders, orders.size.toString(), Modifier.weight(1f))
                AdminKpiCard(strings.nationalKpiGmv, formatDzd(gmv, strings.currencySuffix), Modifier.weight(1f))
            }
        }

        // Oran (31) Launch Dashboard & National Registry
        item {
            PremiumCard(
                elevated = true,
                highlighted = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.pick(
                            "Lancement Oran (31) & Référentiel National (Room & J.O.R.A.DP)",
                            "لوحة إطلاق وهران (31) والتغطية الوطنية الرسمية",
                            "Oran (31) Launch Dashboard & National Registry"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.pick(
                            "Wilayas : ${territorialAudit.verifiedWilayas}/58 • Complètes : ${territorialAudit.completeWilayasCount}/58 • Communes vérifiées : ${territorialAudit.verifiedOfficialCommunesCount}/${territorialAudit.totalOfficialApcSlots} (${territorialAudit.missingOfficialNamesCount} emplacements APC sans nom inventé)",
                            "الولايات: ${territorialAudit.verifiedWilayas}/58 • المكتملة: ${territorialAudit.completeWilayasCount}/58 • البلديات الموثقة: ${territorialAudit.verifiedOfficialCommunesCount}/${territorialAudit.totalOfficialApcSlots}",
                            "Wilayas: ${territorialAudit.verifiedWilayas}/58 • Complete: ${territorialAudit.completeWilayasCount}/58 • Verified Communes: ${territorialAudit.verifiedOfficialCommunesCount}/${territorialAudit.totalOfficialApcSlots}"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkPrimary
                    )
                    Text(
                        text = strings.pick(
                            "Oran (31) : ${oranMetrics.oranOfficialCommunesVerifiedCount}/${oranMetrics.oranOfficialCommunesTotalCount} communes officielles • Établissements Oran : ${oranMetrics.oranVerifiedEstablishmentsCount} vérifiés / ${oranMetrics.oranPendingEstablishmentsCount} en attente • Pros actifs : ${oranMetrics.activeProfessionalsCount} • Boutiques : ${oranMetrics.activeMerchantShopsCount}",
                            "وهران (31): ${oranMetrics.oranOfficialCommunesVerifiedCount}/${oranMetrics.oranOfficialCommunesTotalCount} بلدية رسمية • الصالونات الموثقة: ${oranMetrics.oranVerifiedEstablishmentsCount}",
                            "Oran (31): ${oranMetrics.oranOfficialCommunesVerifiedCount}/${oranMetrics.oranOfficialCommunesTotalCount} official communes • Verified salons: ${oranMetrics.oranVerifiedEstablishmentsCount}"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.statusSuccess,
                        fontWeight = FontWeight.SemiBold
                    )
                    PremiumTextField(
                        value = csvImportInput,
                        onValueChange = { csvImportInput = it },
                        label = strings.pick(
                            "Import territorial contrôlé CSV (code,wilaya,nomFr,nomAr,cp)",
                            "استيراد البلديات الرسمي عبر CSV",
                            "Controlled CSV Commune Import (code,wilaya,nameFr,nameAr,zip)"
                        ),
                        modifier = Modifier.testTag("admin_territorial_csv_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PremiumButton(
                            text = strings.pick("Prévisualiser", "معاينة", "Preview"),
                            onClick = {
                                val preview = TerritorialRegistryImporter.previewCsvImport(csvImportInput)
                                importPreviewMessage = "Prévisualisation : ${preview.validNewCommunes.size} valide(s), ${preview.preservedExistingCount} préservée(s), ${preview.fatalErrorsCount} erreur(s)."
                            },
                            style = PremiumButtonStyle.OUTLINED,
                            modifier = Modifier.testTag("admin_territorial_preview_btn")
                        )
                        PremiumButton(
                            text = strings.pick("Importer", "استيراد", "Commit Import"),
                            onClick = {
                                val preview = TerritorialRegistryImporter.previewCsvImport(csvImportInput)
                                val commit = TerritorialRegistryImporter.commitApprovedImport(preview)
                                importPreviewMessage = commit.message
                                territorialRefreshTick++
                            },
                            style = PremiumButtonStyle.PRIMARY,
                            modifier = Modifier.testTag("admin_territorial_commit_btn")
                        )
                    }
                    if (importPreviewMessage != null) {
                        Text(
                            text = importPreviewMessage.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        item {
            PremiumSectionHeader(
                eyebrow = strings.pick("COUVERTURE 58 WILAYAS", "تغطية 58 ولاية", "58 WILAYAS COVERAGE"),
                title = strings.wilayaIndicatorsTitle
            )
        }

        items(activeWilayaCodes, key = { it }) { code ->
            val wilaya = AlgeriaGeoData.getWilayaByCode(code)
            val salonsInW = establishments.count { it.wilayaCode == code }
            val verifiedInW = establishments.count { it.wilayaCode == code && it.status == "VERIFIED" }
            val usersInW = adminUsers.count { it.wilayaCode == code }
            val ordersInW = orders.count { it.wilayaCode == code }
            PremiumCard(
                highlighted = wilaya.isLaunchPriority,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.LocationCity, contentDescription = null, tint = colors.accentGoldInk)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${wilaya.codeStr} - ${strings.pick(wilaya.nameFr, wilaya.nameAr, wilaya.nameEn)}",
                                    color = colors.inkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (wilaya.isLaunchPriority) {
                                    DemoRecordBadge("PRIORITÉ 31")
                                }
                            }
                            Text(
                                text = "${wilaya.totalOfficialCommunes} ${strings.officialCommunesCountLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Salons: $verifiedInW/$salonsInW", style = MaterialTheme.typography.labelMedium, color = colors.accentGoldInk, fontWeight = FontWeight.Bold)
                        Text("Users: $usersInW • Ord: $ordersInW", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminEstablishmentsTab(
    strings: BilingualStrings,
    establishments: List<EstablishmentModerationEntity>,
    onUpdateStatus: (String, String, Int, String, String) -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    var decisionNote by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    val statusFilters = listOf("ALL", "PENDING", "VERIFIED", "SUSPENDED")
    val filteredEstablishments = remember(establishments, statusFilter) {
        if (statusFilter == "ALL") establishments else establishments.filter { it.status == statusFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceBeige,
                border = if (colors.isDark) BorderStroke(0.75.dp, colors.accentLightGold.copy(alpha = 0.45f)) else null
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = colors.accentGoldInk)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.adminRealValidationNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkPrimary
                    )
                }
            }
        }

        item {
            PremiumTextField(
                value = decisionNote,
                onValueChange = { decisionNote = it },
                label = strings.adminDecisionNoteLabel,
                modifier = Modifier.testTag("admin_decision_note_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(statusFilters) { st ->
                    val label = when (st) {
                        "ALL" -> strings.filterAll
                        "PENDING" -> strings.statusPending
                        "VERIFIED" -> strings.verifiedBadge
                        "SUSPENDED" -> strings.statusSuspended
                        else -> st
                    }
                    PremiumFilterChip(
                        label = label,
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        modifier = Modifier.testTag("admin_est_filter_$st")
                    )
                }
            }
        }

        if (filteredEstablishments.isEmpty()) {
            item {
                PremiumEmptyState(
                    icon = Icons.Default.VerifiedUser,
                    title = strings.adminTabEstablishments,
                    subtitle = strings.pick(
                        "Aucun établissement pour ce statut.",
                        "لا توجد صالونات لهذه الحالة.",
                        "No establishments in this moderation status."
                    )
                )
            }
        }

        items(filteredEstablishments, key = { it.establishmentId }) { est ->
            val wilaya = AlgeriaGeoData.getWilayaByCode(est.wilayaCode)
            val statusTone = when (est.status) {
                "VERIFIED" -> PremiumBadgeTone.SUCCESS
                "SUSPENDED" -> PremiumBadgeTone.ERROR
                else -> PremiumBadgeTone.GOLD
            }
            val statusLabel = when (est.status) {
                "VERIFIED" -> strings.verifiedBadge
                "SUSPENDED" -> strings.statusSuspended
                else -> strings.statusPending
            }

            PremiumCard(
                highlighted = est.status == "PENDING",
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (strings.isArabic) est.nameAr else est.nameFr,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        PremiumBadge(text = statusLabel, tone = statusTone)
                    }
                    Text(
                        text = "${est.ownerName} • ${est.phone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${wilaya.codeStr} ${strings.pick(wilaya.nameFr, wilaya.nameAr, wilaya.nameEn)} • ${if (strings.isArabic) est.communeNameAr else est.communeNameFr} • ${est.submittedAt}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        if (est.status != "SUSPENDED") {
                            PremiumButton(
                                text = strings.suspendBtn,
                                onClick = {
                                    onUpdateStatus(
                                        est.establishmentId,
                                        est.nameFr,
                                        est.wilayaCode,
                                        "SUSPENDED",
                                        decisionNote.ifBlank { "Contrôle administratif : suspension" }
                                    )
                                },
                                style = PremiumButtonStyle.DESTRUCTIVE,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("admin_suspend_${est.establishmentId}")
                            )
                        }
                        if (est.status != "VERIFIED") {
                            PremiumButton(
                                text = strings.approveVerifyBtn,
                                leadingIcon = Icons.Default.CheckCircle,
                                onClick = {
                                    onUpdateStatus(
                                        est.establishmentId,
                                        est.nameFr,
                                        est.wilayaCode,
                                        "VERIFIED",
                                        decisionNote.ifBlank { "Dossier RC vérifié et approuvé" }
                                    )
                                },
                                style = PremiumButtonStyle.PRIMARY,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("admin_approve_${est.establishmentId}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminUsersTab(
    strings: BilingualStrings,
    users: List<AdminUserEntity>,
    onToggleUserStatus: (AdminUserEntity) -> Unit,
    onToggleUserVerified: (AdminUserEntity) -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    var roleFilter by remember { mutableStateOf("ALL") }
    val roles = listOf("ALL", "CUSTOMER", "PROFESSIONAL", "MERCHANT")
    val filtered = if (roleFilter == "ALL") users else users.filter { it.role == roleFilter }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(roles) { r ->
                    PremiumFilterChip(
                        label = r,
                        selected = roleFilter == r,
                        onClick = { roleFilter = r }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { user ->
            val wilaya = AlgeriaGeoData.getWilayaByCode(user.wilayaCode)
            val isActive = user.status == "ACTIVE"
            PremiumCard(
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.fullName, color = colors.inkPrimary, fontWeight = FontWeight.Bold)
                            Text(
                                "${user.role} • W.${wilaya.codeStr} ${strings.pick(wilaya.nameFr, wilaya.nameAr, wilaya.nameEn)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.accentGoldInk
                            )
                            Text("${user.phone} • ${user.email}", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        }
                        if (user.isVerified) {
                            VerifiedDzBadge(strings.verifiedBadge)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        PremiumButton(
                            text = if (user.isVerified) "Unverify" else strings.verifiedBadge,
                            onClick = { onToggleUserVerified(user) },
                            style = PremiumButtonStyle.OUTLINED,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("admin_verify_user_${user.id}")
                        )
                        PremiumButton(
                            text = if (isActive) strings.suspendBtn else strings.activateBtn,
                            onClick = { onToggleUserStatus(user) },
                            style = if (isActive) PremiumButtonStyle.DESTRUCTIVE else PremiumButtonStyle.PRIMARY,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("admin_toggle_user_${user.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCategoriesTab(
    strings: BilingualStrings,
    categories: List<AdminCategoryEntity>,
    onAddCategory: (String, String, String) -> Unit,
    onToggleCategory: (AdminCategoryEntity) -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    var nameFr by remember { mutableStateOf("") }
    var nameAr by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }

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
                    Text(strings.addCategoryTitle, color = colors.inkPrimary, fontWeight = FontWeight.Bold)
                    PremiumTextField(value = nameFr, onValueChange = { nameFr = it }, label = strings.serviceNameFrHint)
                    PremiumTextField(value = nameAr, onValueChange = { nameAr = it }, label = strings.serviceNameArHint)
                    PremiumTextField(value = nameEn, onValueChange = { nameEn = it }, label = "Name (English)")
                    PremiumButton(
                        text = strings.addCategoryTitle,
                        onClick = {
                            if (nameFr.isNotBlank()) {
                                onAddCategory(nameFr.trim(), nameAr.trim(), nameEn.trim())
                                nameFr = ""
                                nameAr = ""
                                nameEn = ""
                            }
                        },
                        leadingIcon = Icons.Default.Add,
                        style = PremiumButtonStyle.PRIMARY,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_add_category_btn")
                    )
                }
            }
        }

        items(categories, key = { it.id }) { cat ->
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
                        Text(strings.pick(cat.nameFr, cat.nameAr, cat.nameEn), color = colors.inkPrimary, fontWeight = FontWeight.Bold)
                        Text("${cat.nameFr} / ${cat.nameAr} / ${cat.nameEn}", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                    }
                    Switch(
                        checked = cat.isActive,
                        onCheckedChange = { onToggleCategory(cat) },
                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onGoldCta, checkedTrackColor = colors.accentLightGold)
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminAuditLogTab(
    strings: BilingualStrings,
    logs: List<AdminAuditLogEntity>
) {
    val colors = LocalDzDesignTokens.current.colors

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (logs.isEmpty()) {
            item {
                PremiumEmptyState(
                    icon = Icons.Default.History,
                    title = strings.adminTabAudit,
                    subtitle = strings.adminRealValidationNotice
                )
            }
        } else {
            items(logs, key = { it.id }) { log ->
                PremiumCard(
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(log.actionType, color = colors.accentGoldInk, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text("W.${log.wilayaCode.toString().padStart(2, '0')} • ${log.actorRole}", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        }
                        Text(log.targetLabel, color = colors.inkPrimary, fontWeight = FontWeight.Bold)
                        Text(log.notes, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(title: String, value: String, modifier: Modifier = Modifier) {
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
                .background(colors.accentLightGold, RoundedCornerShape(999.dp))
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
        Spacer(modifier = Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = colors.accentGoldInk, fontWeight = FontWeight.Bold)
    }
}
