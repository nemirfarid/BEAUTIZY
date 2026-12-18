package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AlgeriaGeoData
import com.example.data.BusinessRole
import com.example.data.ProActivityType
import com.example.data.ProApplicationDraft
import com.example.data.ProApplicationPolicy
import com.example.data.ProApplicationRecord
import com.example.data.ProApplicationStatus
import com.example.data.ProApplicationUiState
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumBadge
import com.example.ui.factory.PremiumBadgeTone
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.factory.PremiumCard
import com.example.ui.factory.PremiumEmptyState
import com.example.ui.factory.PremiumFilterChip
import com.example.ui.factory.PremiumSectionHeader
import com.example.ui.factory.PremiumTextField
import com.example.ui.strings.BilingualStrings

/**
 * "Je suis un professionnel": a salon, a beauty provider or a shop asks for its workspace.
 * The request waits for an administrator. Nothing on this screen grants a role by itself.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProApplicationScreen(
    strings: BilingualStrings,
    state: ProApplicationUiState,
    isSignedInWithGoogle: Boolean,
    serverAvailable: Boolean,
    sending: Boolean,
    serverError: String?,
    defaultWilayaCode: Int,
    defaultContactName: String,
    onSubmit: (ProApplicationDraft) -> Unit,
    onSignInWithGoogle: () -> Unit,
    onDiscardSavedOnPhone: () -> Unit,
    modifier: Modifier = Modifier,
    // Test server (test builds): accounts are BEAUTIZY e-mail + password accounts, not Google.
    usesAccountSignIn: Boolean = false,
    onOpenAccount: () -> Unit = {}
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val initial: ProApplicationDraft = when (state) {
        is ProApplicationUiState.SavedOnPhone -> state.draft
        is ProApplicationUiState.OnServer -> state.record.draft
        ProApplicationUiState.None -> ProApplicationDraft(
            wilayaCode = defaultWilayaCode,
            contactName = defaultContactName
        )
    }
    var editing by rememberSaveable(state is ProApplicationUiState.OnServer) {
        mutableStateOf(state !is ProApplicationUiState.OnServer)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("pro_application_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PremiumSectionHeader(
            title = strings.pick("Je suis un professionnel", "أنا مهني", "I am a professional"),
            subtitle = strings.pick(
                "Salon, institut, esthéticienne ou boutique : demandez votre espace. Un administrateur vérifie chaque demande avant de l'ouvrir.",
                "صالون أو معهد أو خبيرة تجميل أو متجر: اطلبي فضاءك. يتحقق المشرف من كل طلب قبل فتحه.",
                "Salon, institute, beautician or shop: ask for your workspace. An administrator checks every request before opening it."
            )
        )

        ProApplicationStatusCard(strings = strings, state = state, serverError = serverError)

        if (state is ProApplicationUiState.SavedOnPhone) {
            PremiumCard(modifier = Modifier.testTag("pro_application_send_hint")) {
                Text(
                    text = if (serverAvailable && usesAccountSignIn) {
                        strings.pick(
                            "Connectez-vous à votre compte BEAUTIZY pour envoyer cette demande. Elle partira toute seule après la connexion.",
                            "سجلي الدخول إلى حسابك في BEAUTIZY لإرسال هذا الطلب. سيُرسل تلقائياً بعد تسجيل الدخول.",
                            "Sign in to your BEAUTIZY account to send this request. It is sent automatically after signing in."
                        )
                    } else if (serverAvailable) {
                        strings.pick(
                            "Connectez-vous avec Google pour envoyer cette demande. Elle partira toute seule après la connexion.",
                            "سجلي الدخول بحساب Google لإرسال هذا الطلب. سيُرسل تلقائياً بعد تسجيل الدخول.",
                            "Sign in with Google to send this request. It is sent automatically after signing in."
                        )
                    } else {
                        strings.pick(
                            "Cette version de test n'est pas reliée au serveur : la demande reste sur ce téléphone.",
                            "هذه النسخة التجريبية غير مرتبطة بالخادم: يبقى الطلب على هذا الهاتف.",
                            "This test build is not connected to the server: the request stays on this phone."
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
                if (serverAvailable && !isSignedInWithGoogle) {
                    PremiumButton(
                        text = if (usesAccountSignIn) {
                            strings.pick("Créer mon compte ou me connecter", "إنشاء حساب أو تسجيل الدخول", "Create my account or sign in")
                        } else {
                            strings.pick("Se connecter avec Google", "الدخول بحساب Google", "Sign in with Google")
                        },
                        onClick = if (usesAccountSignIn) onOpenAccount else onSignInWithGoogle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .testTag("pro_application_google_btn")
                    )
                }
                PremiumButton(
                    text = strings.pick("Supprimer cette demande du téléphone", "حذف الطلب من الهاتف", "Delete this request from the phone"),
                    onClick = onDiscardSavedOnPhone,
                    style = PremiumButtonStyle.OUTLINED,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("pro_application_discard_btn")
                )
            }
        }

        val canEdit = ProApplicationPolicy.canSubmit(state)
        if (canEdit && !editing) {
            PremiumButton(
                text = strings.pick("Envoyer une nouvelle demande", "إرسال طلب جديد", "Send a new request"),
                onClick = { editing = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pro_application_resubmit_btn")
            )
        }
        if (canEdit && editing) {
            ProApplicationForm(
                strings = strings,
                initial = initial,
                sending = sending,
                onSubmit = onSubmit
            )
        }
    }
}

@Composable
private fun ProApplicationStatusCard(
    strings: BilingualStrings,
    state: ProApplicationUiState,
    serverError: String?
) {
    val colors = LocalDzDesignTokens.current.colors
    when (state) {
        ProApplicationUiState.None -> if (serverError != null) {
            Text(
                text = strings.pick(
                    "Le serveur ne répond pas pour le moment.",
                    "الخادم لا يستجيب حالياً.",
                    "The server is not answering right now."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.statusWarning,
                modifier = Modifier.testTag("pro_application_server_error")
            )
        }
        is ProApplicationUiState.SavedOnPhone -> PremiumBadge(
            text = strings.pick(
                "Enregistrée sur ce téléphone, pas encore envoyée",
                "محفوظ على هذا الهاتف، لم يُرسل بعد",
                "Saved on this phone, not sent yet"
            ),
            tone = PremiumBadgeTone.WARNING,
            leadingIcon = Icons.Filled.PhoneAndroid,
            modifier = Modifier.testTag("pro_application_status_saved_on_phone")
        )
        is ProApplicationUiState.OnServer -> {
            val record = state.record
            PremiumCard(modifier = Modifier.testTag("pro_application_status_card")) {
                when (record.status) {
                    ProApplicationStatus.PENDING -> PremiumBadge(
                        text = strings.pick("En attente de validation", "في انتظار الموافقة", "Waiting for approval"),
                        tone = PremiumBadgeTone.WARNING,
                        leadingIcon = Icons.Filled.HourglassTop,
                        modifier = Modifier.testTag("pro_application_status_pending")
                    )
                    ProApplicationStatus.APPROVED -> PremiumBadge(
                        text = strings.pick("Demande validée", "تم قبول الطلب", "Request approved"),
                        tone = PremiumBadgeTone.SUCCESS,
                        leadingIcon = Icons.Filled.CheckCircle,
                        modifier = Modifier.testTag("pro_application_status_approved")
                    )
                    ProApplicationStatus.REJECTED -> PremiumBadge(
                        text = strings.pick("Demande refusée", "تم رفض الطلب", "Request rejected"),
                        tone = PremiumBadgeTone.ERROR,
                        leadingIcon = Icons.Filled.Cancel,
                        modifier = Modifier.testTag("pro_application_status_rejected")
                    )
                }
                Text(
                    text = "${record.draft.businessName} · ${activityLabel(strings, record.draft.activityType)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp)
                )
                val explanation = when (record.status) {
                    ProApplicationStatus.PENDING -> strings.pick(
                        "Un administrateur va vérifier votre demande. Votre espace s'ouvrira dans « Profil » dès qu'elle sera validée.",
                        "سيتحقق المشرف من طلبك. سيفتح فضاؤك في « الملف الشخصي » بمجرد قبوله.",
                        "An administrator will check your request. Your workspace opens in “Profile” as soon as it is approved."
                    )
                    ProApplicationStatus.APPROVED -> if (record.draft.requestedRole == BusinessRole.MERCHANT) {
                        strings.pick(
                            "Votre espace commerçant est ouvert dans « Profil ».",
                            "فضاء التاجر مفتوح في « الملف الشخصي ».",
                            "Your merchant workspace is open in “Profile”."
                        )
                    } else {
                        strings.pick(
                            "Votre espace professionnel est ouvert dans « Profil ».",
                            "الفضاء المهني مفتوح في « الملف الشخصي ».",
                            "Your professional workspace is open in “Profile”."
                        )
                    }
                    ProApplicationStatus.REJECTED -> strings.pick(
                        "Vous pouvez corriger votre demande et l'envoyer de nouveau.",
                        "يمكنك تصحيح طلبك وإرساله من جديد.",
                        "You can correct your request and send it again."
                    )
                }
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                if (record.decisionReason.isNotBlank()) {
                    Text(
                        text = strings.pick("Motif : ", "السبب: ", "Reason: ") + record.decisionReason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkPrimary,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("pro_application_decision_reason")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProApplicationForm(
    strings: BilingualStrings,
    initial: ProApplicationDraft,
    sending: Boolean,
    onSubmit: (ProApplicationDraft) -> Unit
) {
    val colors = LocalDzDesignTokens.current.colors
    var role by rememberSaveable { mutableStateOf(initial.requestedRole.code) }
    var activityCode by rememberSaveable { mutableStateOf(initial.activityType?.code ?: "") }
    var businessName by rememberSaveable { mutableStateOf(initial.businessName) }
    var contactName by rememberSaveable { mutableStateOf(initial.contactName) }
    var phone by rememberSaveable { mutableStateOf(initial.phone) }
    var wilayaCode by rememberSaveable { mutableIntStateOf(initial.wilayaCode) }
    var communeCode by rememberSaveable { mutableStateOf(initial.communeCode) }
    var address by rememberSaveable { mutableStateOf(initial.address) }
    var tradeRegister by rememberSaveable { mutableStateOf(initial.tradeRegisterNumber) }
    var message by rememberSaveable { mutableStateOf(initial.message) }
    var showErrors by rememberSaveable { mutableStateOf(false) }

    val selectedRole = BusinessRole.fromCode(role).takeIf { it in ProApplicationPolicy.requestableRoles }
        ?: BusinessRole.PROFESSIONAL
    val draft = ProApplicationDraft(
        requestedRole = selectedRole,
        activityType = ProActivityType.fromCode(activityCode),
        businessName = businessName,
        contactName = contactName,
        phone = phone,
        wilayaCode = wilayaCode,
        communeCode = communeCode,
        address = address,
        tradeRegisterNumber = tradeRegister,
        message = message
    )
    val errors = ProApplicationPolicy.validate(draft)
    val doneItems = ProApplicationPolicy.completedRequiredItems(draft)
    val totalItems = ProApplicationPolicy.REQUIRED_ITEMS

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Progress (goal gradient): the bar fills as the required items are completed.
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.testTag("pro_application_progress")
        ) {
            Text(
                text = if (doneItems >= totalItems) {
                    strings.pick(
                        "Tout est rempli, vous pouvez envoyer",
                        "كل شيء جاهز، يمكنكِ الإرسال",
                        "Everything is filled in, you can send it"
                    )
                } else {
                    strings.pick(
                        "$doneItems informations sur $totalItems remplies",
                        "$doneItems من $totalItems معلومات مكتملة",
                        "$doneItems of $totalItems details filled in"
                    )
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (doneItems >= totalItems) colors.statusSuccess else colors.inkSecondary,
                fontWeight = FontWeight.SemiBold
            )
            LinearProgressIndicator(
                progress = { doneItems.toFloat() / totalItems },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (doneItems >= totalItems) colors.statusSuccess else colors.accentGoldInk,
                trackColor = colors.accentGoldTrim.copy(alpha = 0.22f)
            )
        }
        Text(
            text = strings.pick("Vous êtes :", "أنتِ:", "You are:"),
            style = MaterialTheme.typography.titleSmall,
            color = colors.inkPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PremiumFilterChip(
                selected = selectedRole == BusinessRole.PROFESSIONAL,
                onClick = {
                    role = BusinessRole.PROFESSIONAL.code
                    if (ProActivityType.fromCode(activityCode)?.role != BusinessRole.PROFESSIONAL) activityCode = ""
                },
                label = strings.pick("Professionnel de la beauté", "مهني تجميل", "Beauty professional"),
                modifier = Modifier.testTag("pro_application_role_professional")
            )
            PremiumFilterChip(
                selected = selectedRole == BusinessRole.MERCHANT,
                onClick = {
                    role = BusinessRole.MERCHANT.code
                    if (ProActivityType.fromCode(activityCode)?.role != BusinessRole.MERCHANT) activityCode = ""
                },
                label = strings.pick("Commerçant", "تاجر", "Merchant"),
                modifier = Modifier.testTag("pro_application_role_merchant")
            )
        }

        Text(
            text = strings.pick("Type d'activité", "نوع النشاط", "Type of business"),
            style = MaterialTheme.typography.titleSmall,
            color = colors.inkPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProActivityType.forRole(selectedRole).forEach { type ->
                PremiumFilterChip(
                    selected = activityCode == type.code,
                    onClick = { activityCode = type.code },
                    label = activityLabel(strings, type),
                    modifier = Modifier.testTag("pro_application_activity_${type.code}")
                )
            }
        }

        PremiumTextField(
            value = businessName,
            onValueChange = { businessName = it.take(ProApplicationPolicy.BUSINESS_NAME_MAX) },
            label = strings.pick("Nom du salon ou de la boutique", "اسم الصالون أو المتجر", "Salon or shop name"),
            leadingIcon = Icons.Filled.Storefront,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pro_application_business_name")
        )
        PremiumTextField(
            value = contactName,
            onValueChange = { contactName = it.take(ProApplicationPolicy.CONTACT_NAME_MAX) },
            label = strings.pick("Nom de la personne responsable", "اسم الشخص المسؤول", "Name of the person in charge"),
            leadingIcon = Icons.Filled.Badge,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pro_application_contact_name")
        )
        PremiumTextField(
            value = phone,
            onValueChange = { phone = it.take(20) },
            label = strings.pick("Téléphone (ex. 0555 12 34 56)", "الهاتف (مثال 0555123456)", "Phone (e.g. 0555 12 34 56)"),
            leadingIcon = Icons.Filled.Phone,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pro_application_phone")
        )

        WilayaCommunePicker(
            strings = strings,
            wilayaCode = wilayaCode,
            communeCode = communeCode,
            onWilayaChange = {
                wilayaCode = it
                communeCode = ""
            },
            onCommuneChange = { communeCode = it }
        )

        PremiumTextField(
            value = address,
            onValueChange = { address = it.take(ProApplicationPolicy.ADDRESS_MAX) },
            label = strings.pick("Adresse", "العنوان", "Address"),
            leadingIcon = Icons.Filled.Place,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pro_application_address")
        )
        PremiumTextField(
            value = tradeRegister,
            onValueChange = { tradeRegister = it.take(ProApplicationPolicy.TRADE_REGISTER_MAX) },
            label = strings.pick(
                "N° de registre de commerce (facultatif)",
                "رقم السجل التجاري (اختياري)",
                "Trade register number (optional)"
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pro_application_trade_register")
        )
        PremiumTextField(
            value = message,
            onValueChange = { message = it.take(ProApplicationPolicy.MESSAGE_MAX) },
            label = strings.pick("Message pour l'administrateur (facultatif)", "رسالة للمشرف (اختياري)", "Message for the administrator (optional)"),
            singleLine = false,
            minLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pro_application_message")
        )

        if (showErrors && errors.isNotEmpty()) {
            Column(modifier = Modifier.testTag("pro_application_errors")) {
                errors.distinct().forEach { error ->
                    Text(
                        text = "• " + ProApplicationPolicy.errorMessage(error) { fr, ar, en -> strings.pick(fr, ar, en) },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.statusError
                    )
                }
            }
        }

        PremiumButton(
            text = if (sending) {
                strings.pick("Envoi…", "جارٍ الإرسال…", "Sending…")
            } else {
                strings.pick("Envoyer ma demande", "إرسال طلبي", "Send my request")
            },
            enabled = !sending,
            onClick = {
                if (errors.isEmpty()) onSubmit(draft) else showErrors = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pro_application_submit_btn")
        )
        Text(
            text = strings.pick(
                "Votre espace s'ouvre seulement après la validation par un administrateur.",
                "يفتح فضاؤك فقط بعد موافقة المشرف.",
                "Your workspace opens only after an administrator approves it."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )
    }
}

@Composable
private fun WilayaCommunePicker(
    strings: BilingualStrings,
    wilayaCode: Int,
    communeCode: String,
    onWilayaChange: (Int) -> Unit,
    onCommuneChange: (String) -> Unit
) {
    var wilayaOpen by remember { mutableStateOf(false) }
    var communeOpen by remember { mutableStateOf(false) }
    val wilaya = AlgeriaGeoData.allWilayas.find { it.code == wilayaCode }
    val communes = remember(wilayaCode) {
        if (wilaya == null) emptyList() else AlgeriaGeoData.getCommunesForWilaya(wilayaCode)
    }
    val commune = communes.find { it.code == communeCode }

    Box {
        OutlinedButton(
            onClick = { wilayaOpen = true },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pro_application_wilaya_btn")
        ) {
            Text(
                text = wilaya?.let { "${it.codeStr} - ${strings.pick(it.nameFr, it.nameAr, it.nameEn)}" }
                    ?: strings.pick("Choisir la wilaya", "اختيار الولاية", "Choose the wilaya")
            )
        }
        DropdownMenu(
            expanded = wilayaOpen,
            onDismissRequest = { wilayaOpen = false },
            modifier = Modifier.heightIn(max = 360.dp)
        ) {
            AlgeriaGeoData.allWilayas.forEach { w ->
                DropdownMenuItem(
                    text = { Text("${w.codeStr} - ${strings.pick(w.nameFr, w.nameAr, w.nameEn)}") },
                    onClick = {
                        onWilayaChange(w.code)
                        wilayaOpen = false
                    },
                    modifier = Modifier.testTag("pro_application_wilaya_${w.code}")
                )
            }
        }
    }
    Box {
        OutlinedButton(
            onClick = { if (communes.isNotEmpty()) communeOpen = true },
            enabled = communes.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pro_application_commune_btn")
        ) {
            Text(
                text = commune?.let { strings.pick(it.nameFr, it.nameAr, it.nameEn) }
                    ?: strings.pick("Choisir la commune", "اختيار البلدية", "Choose the commune")
            )
        }
        DropdownMenu(
            expanded = communeOpen,
            onDismissRequest = { communeOpen = false },
            modifier = Modifier.heightIn(max = 360.dp)
        ) {
            communes.forEach { c ->
                DropdownMenuItem(
                    text = { Text(strings.pick(c.nameFr, c.nameAr, c.nameEn)) },
                    onClick = {
                        onCommuneChange(c.code)
                        communeOpen = false
                    },
                    modifier = Modifier.testTag("pro_application_commune_${c.code}")
                )
            }
        }
    }
}

private fun activityLabel(strings: BilingualStrings, type: ProActivityType?): String =
    if (type == null) "" else strings.pick(type.labelFr, type.labelAr, type.labelEn)

/**
 * Administrator list of professional requests. Each decision needs a reason and is checked
 * again by the server, which refuses it for anyone not listed as an administrator.
 */
@Composable
fun AdminProApplicationsPanel(
    strings: BilingualStrings,
    applications: List<ProApplicationRecord>,
    onDecide: (applicantUid: String, approve: Boolean, reason: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDzDesignTokens.current.colors
    val reasons = remember { mutableStateMapOf<String, String>() }
    var filter by rememberSaveable { mutableStateOf(ProApplicationStatus.PENDING.code) }
    val shown = applications.filter { it.status.code == filter }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("admin_pro_applications"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                ProApplicationStatus.PENDING to strings.pick("En attente", "قيد الانتظار", "Pending"),
                ProApplicationStatus.APPROVED to strings.pick("Validées", "مقبولة", "Approved"),
                ProApplicationStatus.REJECTED to strings.pick("Refusées", "مرفوضة", "Rejected")
            ).forEach { (status, label) ->
                PremiumFilterChip(
                    selected = filter == status.code,
                    onClick = { filter = status.code },
                    label = "$label (${applications.count { it.status == status }})",
                    modifier = Modifier.testTag("admin_pro_filter_${status.code}")
                )
            }
        }
        if (shown.isEmpty()) {
            PremiumEmptyState(
                icon = Icons.Filled.Inbox,
                title = strings.pick("Aucune demande", "لا توجد طلبات", "No requests"),
                subtitle = strings.pick(
                    "Les demandes des professionnels apparaîtront ici.",
                    "ستظهر طلبات المهنيين هنا.",
                    "Professional requests will appear here."
                )
            )
        }
        shown.forEach { record ->
            val d = record.draft
            val wilaya = AlgeriaGeoData.allWilayas.find { it.code == d.wilayaCode }
            val commune = AlgeriaGeoData.getCommunesForWilaya(d.wilayaCode).find { it.code == d.communeCode }
            PremiumCard(modifier = Modifier.testTag("admin_pro_application_${record.applicantUid}")) {
                Text(
                    text = d.businessName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                val roleLabel = if (d.requestedRole == BusinessRole.MERCHANT) {
                    strings.pick("Commerçant", "تاجر", "Merchant")
                } else {
                    strings.pick("Professionnel", "مهني", "Professional")
                }
                Text(
                    text = "$roleLabel · ${activityLabel(strings, d.activityType)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
                Text(
                    text = listOfNotNull(
                        d.contactName,
                        d.phone,
                        record.applicantEmail.ifBlank { null }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkPrimary
                )
                Text(
                    text = listOfNotNull(
                        d.address,
                        commune?.let { strings.pick(it.nameFr, it.nameAr, it.nameEn) },
                        wilaya?.let { "${it.codeStr} - ${strings.pick(it.nameFr, it.nameAr, it.nameEn)}" }
                    ).joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                if (d.tradeRegisterNumber.isNotBlank()) {
                    Text(
                        text = strings.pick("RC : ", "س.ت: ", "Trade register: ") + d.tradeRegisterNumber,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
                if (d.message.isNotBlank()) {
                    Text(
                        text = "« ${d.message} »",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
                if (record.decisionReason.isNotBlank()) {
                    Text(
                        text = strings.pick("Motif : ", "السبب: ", "Reason: ") + record.decisionReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkPrimary
                    )
                }
                if (record.status == ProApplicationStatus.PENDING) {
                    val reason = reasons[record.applicantUid].orEmpty()
                    PremiumTextField(
                        value = reason,
                        onValueChange = { reasons[record.applicantUid] = it.take(ProApplicationPolicy.DECISION_REASON_MAX) },
                        label = strings.pick("Motif de la décision", "سبب القرار", "Reason for the decision"),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .testTag("admin_pro_reason_${record.applicantUid}")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        val reasonOk = ProApplicationPolicy.isValidDecisionReason(reason)
                        PremiumButton(
                            text = strings.pick("Valider", "قبول", "Approve"),
                            onClick = { onDecide(record.applicantUid, true, reason) },
                            enabled = reasonOk,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_pro_approve_${record.applicantUid}")
                        )
                        PremiumButton(
                            text = strings.pick("Refuser", "رفض", "Reject"),
                            onClick = { onDecide(record.applicantUid, false, reason) },
                            enabled = reasonOk,
                            style = PremiumButtonStyle.DESTRUCTIVE,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_pro_reject_${record.applicantUid}")
                        )
                    }
                }
            }
        }
    }
}
