package com.example.ui.screens

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import com.example.data.PasswordPolicy
import com.example.data.BookingDates
import com.example.data.PasswordCheck
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlgeriaGeoData
import com.example.data.AlgerianValidation
import com.example.data.BackupPreviewSummary
import com.example.data.BusinessRole
import com.example.data.BeautizyCatalog
import com.example.data.DzUiPreferencesState
import com.example.data.Establishment
import com.example.data.FavoriteEntity
import com.example.data.FirestoreAppointment
import com.example.data.FirestoreAppointmentsUiState
import com.example.data.FirestoreFavoriteSalon
import com.example.data.FirestoreFavoritesUiState
import com.example.data.NotificationEntity
import com.example.data.OfflineLocalSyncGateway
import com.example.data.RestoreStrategy
import com.example.data.RoleSecurityManager
import com.example.data.UserPreferencesState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ConfirmTexts
import com.example.ui.components.DemoRecordBadge
import com.example.ui.components.RoleSwitcherBar
import com.example.ui.components.formatDzd
import com.example.ui.factory.DzPremiumSettingsSection
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumAvatar
import com.example.ui.factory.PremiumBadge
import com.example.ui.factory.PremiumBadgeTone
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.factory.PremiumCard
import com.example.ui.factory.PremiumEmptyState
import com.example.ui.factory.PremiumFilterChip
import com.example.data.TestServerState
import com.example.ui.factory.PremiumSectionHeader
import com.example.ui.factory.PremiumTextField
import com.example.ui.strings.BilingualStrings

/**
 * User, Profile & Account Screens (Phase 3 ULTRA PREMIUM Visual Refactor):
 * 13. [FavoritesScreen]
 * 14. [NotificationsScreen]
 * 15. [ProfileSettingsScreen]
 * 16. [AuthAccountScreen]
 */

@Composable
fun FavoritesScreen(
    favorites: List<FavoriteEntity>,
    strings: BilingualStrings,
    onOpenEstablishment: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
    onRemoveFavorite: (String, String) -> Unit,
    establishments: List<Establishment> = BeautizyCatalog.establishments,
    // Guests see the commune only; the street address is for registered customers.
    showContactDetails: Boolean = true
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    if (favorites.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvasBackground)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            PremiumEmptyState(
                icon = Icons.Default.Favorite,
                title = strings.emptyFavoritesTitle,
                subtitle = strings.emptyFavoritesDesc
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            PremiumSectionHeader(
                eyebrow = strings.pick("MES FAVORIS", "مفضلتي", "MY FAVORITES"),
                title = "${strings.favoritesTitle} (${favorites.size})",
                subtitle = strings.pick(
                    "Sélection privée d'instituts et de soins haute beauté",
                    "قائمتك الخاصة من الصالونات ومنتجات التجميل الفاخرة",
                    "Private curation of salons and luxury beauty creations"
                )
            )
        }
        items(favorites, key = { it.itemId }) { fav ->
            val est = establishments.find { it.id == fav.itemId }
                ?: BeautizyCatalog.establishments.find { it.id == fav.itemId }
            val prod = BeautizyCatalog.marketplaceProducts.find { it.id == fav.itemId }
            val previewRes = est?.heroImageRes ?: prod?.imageRes

            PremiumCard(
                onClick = {
                    if (est != null) onOpenEstablishment(est.id)
                    else if (prod != null) onOpenProduct(prod.id)
                },
                elevated = true,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("favorite_item_${fav.itemId}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (previewRes != null) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceBeige)
                        ) {
                            Image(
                                painter = painterResource(id = previewRes),
                                contentDescription = when {
                                    est != null -> strings.pick(est.nameFr, est.nameAr, est.nameEn)
                                    prod != null -> strings.pick(prod.nameFr, prod.nameAr, prod.nameEn)
                                    else -> fav.itemId
                                },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DemoRecordBadge(label = strings.demoBadge)
                            PremiumBadge(
                                text = when {
                                    est != null -> strings.pick("SALON", "صالون", "SALON")
                                    prod != null -> strings.pick("BOUTIQUE", "متجر", "BOUTIQUE")
                                    else -> fav.itemType
                                },
                                tone = PremiumBadgeTone.ROSE
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when {
                                est != null -> strings.pick(est.nameFr, est.nameAr, est.nameEn)
                                prod != null -> strings.pick(prod.nameFr, prod.nameAr, prod.nameEn)
                                else -> fav.itemId
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when {
                                est != null && showContactDetails -> strings.pick(est.addressFr, est.addressAr, est.addressEn)
                                est != null -> strings.pick(est.communeNameFr, est.communeNameAr, est.communeNameEn)
                                prod != null -> "${strings.pick(prod.brandFr, prod.brandAr, prod.brandEn)} • ${formatDzd(prod.priceDzd, strings.currencySuffix)}"
                                else -> ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(tokens.radius.input),
                        color = colors.accentRoseContainer.copy(alpha = 0.72f),
                        border = if (colors.isDark) BorderStroke(0.75.dp, colors.statusError.copy(alpha = 0.45f)) else null
                    ) {
                        IconButton(
                            onClick = { onRemoveFavorite(fav.itemId, fav.itemType) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("remove_fav_${fav.itemId}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = strings.pick("Retirer", "إزالة", "Remove"),
                                tint = colors.statusError
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<NotificationEntity>,
    strings: BilingualStrings,
    onMarkAllRead: () -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.pick("NOTIFICATIONS", "الإشعارات", "NOTIFICATIONS"),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.notificationsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            PremiumButton(
                text = strings.markAllReadBtn,
                onClick = onMarkAllRead,
                style = PremiumButtonStyle.OUTLINED,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("mark_all_notifications_read_btn")
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                PremiumEmptyState(
                    icon = Icons.Default.NotificationsNone,
                    title = strings.notificationsTitle,
                    subtitle = strings.pick(
                        "Toutes vos notifications sont à jour.",
                        "جميع إشعاراتك محدثة.",
                        "All your notifications are up to date."
                    )
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("notifications_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                items(notifications, key = { it.id }) { item ->
                    val notifIcon = when (item.type.uppercase()) {
                        "BOOKING", "APPOINTMENT" -> Icons.Default.CalendarMonth
                        "ORDER", "MARKETPLACE", "PROMO" -> Icons.Default.ShoppingBag
                        else -> Icons.Default.NotificationsNone
                    }
                    PremiumCard(
                        highlighted = !item.isRead,
                        elevated = !item.isRead,
                        contentPadding = PaddingValues(15.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notification_card_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (!item.isRead) colors.accentLightGold.copy(alpha = 0.22f)
                                        else colors.surfaceBeige
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = notifIcon,
                                    contentDescription = null,
                                    tint = if (!item.isRead) colors.accentGoldInk else colors.inkSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (!item.isRead) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accentGoldInk)
                                            )
                                        }
                                        Text(
                                            text = if (strings.isArabic) item.titleAr else item.titleFr,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (!item.isRead) colors.accentGoldInk else colors.inkPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (strings.isArabic) item.timeLabelAr else item.timeLabelFr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = if (strings.isArabic) item.messageAr else item.messageFr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    userPrefs: UserPreferencesState,
    strings: BilingualStrings,
    favoritesCount: Int,
    syncOutboxCount: Int = 0,
    lastBackupPreview: BackupPreviewSummary? = null,
    onLanguageChange: (String) -> Unit,
    onThemeChange: (Boolean) -> Unit,
    onOfflineModeChange: (Boolean) -> Unit,
    onRoleChange: (String) -> Unit,
    onOpenAuthAccount: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenWilayaPicker: () -> Unit,
    onOpenProDashboard: () -> Unit,
    onOpenMerchantDashboard: () -> Unit,
    onOpenAdminModeration: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onCreateBackup: (Boolean) -> Unit = {},
    onRestoreBackup: (String, RestoreStrategy, Boolean) -> Unit = { _, _, _ -> },
    onDismissBackupPreview: () -> Unit = {},
    onTriggerSyncCheck: () -> Unit = {},
    dzUiPrefs: DzUiPreferencesState = DzUiPreferencesState(),
    detectedAutoRenderTier: DzRenderTier = DzRenderTier.BALANCED,
    onDzThemePresetChange: (DzThemePreset) -> Unit = {},
    onDzRenderTierChange: (DzRenderTier) -> Unit = {},
    onResetDzRenderTierAuto: () -> Unit = {},
    appointmentsCount: Int = 0,
    ordersCount: Int = 0,
    cartCount: Int = 0,
    onOpenAppointments: () -> Unit = {},
    onOpenCart: () -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    onOpenFirestoreSalons: () -> Unit = {},
    firestoreAppointmentsState: FirestoreAppointmentsUiState = FirestoreAppointmentsUiState.Unauthenticated,
    firebaseUserEmail: String? = null,
    onFirebaseGoogleSignIn: () -> Unit = {},
    onCancelFirestoreAppointment: (String) -> Unit = {},
    onRebookFirestoreAppointment: (FirestoreAppointment) -> Unit = {},
    firestoreFavoritesState: FirestoreFavoritesUiState = FirestoreFavoritesUiState.Unauthenticated,
    onRemoveFirestoreFavorite: (String) -> Unit = {},
    onOpenFirestoreFavoriteSalon: (String) -> Unit = {},
    onOpenProApplication: (() -> Unit)? = null,
    // Test builds only (null in the published app): the test server on a computer of the same Wi-Fi.
    testServerState: TestServerState? = null,
    onSaveTestServer: (String) -> Unit = {},
    onClearTestServer: () -> Unit = {},
    onOpenTestServerAccount: () -> Unit = {}
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val wilaya = AlgeriaGeoData.getWilayaByCode(userPrefs.selectedWilayaCode)
    val context = LocalContext.current
    var confirmDestructiveReplace by remember(lastBackupPreview) { mutableStateOf(false) }
    // Backup and sync diagnostics are technical tools: customers, professionals and merchants never see them.
    val showDeviceTechnicalTools = RoleSecurityManager.canSeeDeviceTechnicalTools(userPrefs)
    // Without Firebase (signed release of 27 Dec), the Google sections only sent customers to a
    // sign-in that cannot work: they are left out.
    val googleSignInAvailable = com.example.ui.components.LocalGoogleSignInAvailable.current

    if (lastBackupPreview != null && showDeviceTechnicalTools) {
        AlertDialog(
            onDismissRequest = onDismissBackupPreview,
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.inkPrimary,
            textContentColor = colors.inkPrimary,
            title = {
                Text(
                    text = strings.pick(
                        "Sauvegarde & Restauration JSON",
                        "النسخ الاحتياطي والاسترجاع JSON",
                        "JSON Backup & Restore"
                    ),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${lastBackupPreview.fileName} (${lastBackupPreview.formatVersion} • Room v${lastBackupPreview.schemaVersion})",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "SHA-256 : ${lastBackupPreview.checksumSha256.take(24)}...",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = strings.pick(
                            "Résumé avant restauration : ${lastBackupPreview.totalRecordsCount} enregistrements (RDV: ${lastBackupPreview.appointmentsCount}, Commandes: ${lastBackupPreview.ordersCount}, Produits: ${lastBackupPreview.productsCount}, Clients Pro: ${lastBackupPreview.proClientsCount}, Audit: ${lastBackupPreview.auditLogsCount}). Aucun mot de passe en clair stocké.",
                            "ملخص قبل الاسترجاع: ${lastBackupPreview.totalRecordsCount} سجل (مواعيد: ${lastBackupPreview.appointmentsCount}، طلبات: ${lastBackupPreview.ordersCount}، منتجات: ${lastBackupPreview.productsCount}). لا توجد كلمات مرور نصية.",
                            "Pre-restore summary: ${lastBackupPreview.totalRecordsCount} records (Appts: ${lastBackupPreview.appointmentsCount}, Orders: ${lastBackupPreview.ordersCount}, Products: ${lastBackupPreview.productsCount}). Zero cleartext passwords."
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = confirmDestructiveReplace,
                            onCheckedChange = { confirmDestructiveReplace = it },
                            modifier = Modifier.testTag("confirm_destructive_replace_checkbox")
                        )
                        Text(
                            text = strings.pick(
                                "Je confirme le remplacement complet (requis uniquement pour Écraser)",
                                "أؤكد الاستبدال الكامل للبيانات الحالية",
                                "I confirm full replacement (required only for Replace All)"
                            ),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PremiumButton(
                            text = strings.pick("Restaurer (Fusion sûre)", "استرجاع (دمج آمن)", "Restore (Safe Merge)"),
                            onClick = {
                                onRestoreBackup(
                                    lastBackupPreview.rawJsonContent,
                                    RestoreStrategy.MERGE_PRESERVE_EXISTING,
                                    false
                                )
                            },
                            style = PremiumButtonStyle.PRIMARY,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("restore_merge_btn")
                        )
                        PremiumButton(
                            text = strings.pick("JSON", "JSON", "JSON"),
                            leadingIcon = Icons.Default.Share,
                            style = PremiumButtonStyle.OUTLINED,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, lastBackupPreview.fileName)
                                    putExtra(Intent.EXTRA_TEXT, lastBackupPreview.rawJsonContent)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, lastBackupPreview.fileName))
                            },
                            modifier = Modifier.testTag("share_backup_json_btn")
                        )
                    }
                    PremiumButton(
                        text = strings.pick(
                            "Remplacer toute la base (Confirmation requise)",
                            "استبدال القاعدة بالكامل (يتطلب تأكيد)",
                            "Replace entire DB (Confirmation required)"
                        ),
                        onClick = {
                            onRestoreBackup(
                                lastBackupPreview.rawJsonContent,
                                RestoreStrategy.REPLACE_ALL_CONFIRMED,
                                confirmDestructiveReplace
                            )
                        },
                        style = PremiumButtonStyle.DESTRUCTIVE,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_replace_btn")
                    )
                }
            },
            dismissButton = {
                PremiumButton(
                    text = strings.pick("Fermer", "إغلاق", "Close"),
                    onClick = onDismissBackupPreview,
                    style = PremiumButtonStyle.SECONDARY,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // User Profile Summary Card — Phase 6.1 Ultra-Premium spacious editorial hierarchy
        item {
            PremiumCard(
                onClick = onOpenAuthAccount,
                elevated = true,
                highlighted = true,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_account_card")
            ) {
                // Top identity header: Avatar + Full Name + Edit action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PremiumAvatar(
                        contentDescription = userPrefs.userFullName,
                        initials = userPrefs.userFullName
                            .split(" ")
                            .mapNotNull { it.firstOrNull()?.toString() }
                            .joinToString("")
                            .ifBlank { "DZ" },
                        size = 56.dp,
                        highlighted = true
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = userPrefs.userFullName,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.pick(
                                "Compte local • ${roleLabel(userPrefs.activeRole, strings)}",
                                "حساب محلي • ${roleLabel(userPrefs.activeRole, strings)}",
                                "Local account • ${roleLabel(userPrefs.activeRole, strings)}"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(tokens.radius.input),
                        color = colors.accentLightGold,
                        border = if (colors.isDark) BorderStroke(0.75.dp, colors.accentGoldInk.copy(alpha = 0.45f)) else null
                    ) {
                        IconButton(
                            onClick = onOpenAuthAccount,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_account_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = strings.accountTitle,
                                tint = colors.onGoldCta,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(
                    thickness = 0.55.dp,
                    color = colors.borderSubtle.copy(alpha = 0.55f)
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Full-width contact lines so phone and email are never cut off
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = colors.accentGoldInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = userPrefs.userPhone,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = colors.accentGoldInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = userPrefs.userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Wrapping badges row so loyalty points and demo status never clip
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DemoRecordBadge(label = strings.demoBadge)
                    PremiumBadge(
                        text = "${userPrefs.loyaltyPoints} ${strings.loyaltyPointsLabel}",
                        tone = PremiumBadgeTone.GOLD,
                        leadingIcon = Icons.Default.WorkspacePremium
                    )
                }
            }
        }

        // Trilingual Language Switcher (FR LTR / AR RTL / EN LTR)
        item {
            PremiumCard(
                highlighted = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        tint = colors.accentGoldInk,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.selectLanguageLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val langOptions = listOf(
                        "fr" to "Français",
                        "ar" to "العربية",
                        "en" to "English"
                    )
                    langOptions.forEach { (code, label) ->
                        val selected = userPrefs.languageCode == code
                        PremiumFilterChip(
                            label = label,
                            selected = selected,
                            onClick = { onLanguageChange(code) },
                            modifier = Modifier.testTag("settings_lang_${code}_btn")
                        )
                    }
                }
            }
        }

        // AI Beauty Assistant Card
        item {
            PremiumCard(
                onClick = onOpenAiAssistant,
                elevated = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_ai_assistant_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceBeige),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.pick("Conseillère beauté IA", "مستشار الجمال الذكي", "Beauty AI Concierge"),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.pick(
                                "Des conseils beauté sur mesure",
                                "استشارات مخصصة مدعومة بالذكاء الاصطناعي",
                                "Personalized beauty advice"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }
        }

        // Firestore Salons LazyColumn Card
        item {
            PremiumCard(
                onClick = onOpenFirestoreSalons,
                elevated = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_firestore_salons_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceBeige),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = null,
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.pick("Tous les salons", "كل الصالونات", "All salons"),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.pick(
                                "Parcourez les instituts partenaires en Algérie",
                                "تصفحي الصالونات الشريكة في الجزائر",
                                "Browse partner beauty salons across Algeria"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }
        }

        // Carte de Fidélité Maison VIP — Priority Lot 1
        item {
            val tierInfo = BeautizyCatalog.resolveLoyaltyTier(userPrefs.loyaltyPoints)
            val span = (tierInfo.nextTierPoints - tierInfo.minPoints).coerceAtLeast(1)
            val progress = ((userPrefs.loyaltyPoints - tierInfo.minPoints).toFloat() / span.toFloat()).coerceIn(0.05f, 1f)
            // Art direction (Dec 2026): the loyalty card is the one place where gold leads.
            // Plum card, one gold hairline, tier name in the display face, gold progress.
            val loyaltyCardColor = colors.accentPlumLuxury
            val loyaltyInk = Color(0xFFFDFBF8)
            val loyaltyInkSoft = Color(0xFFE6D6CF)
            val loyaltyGold = colors.accentGoldTrim
            Surface(
                shape = RoundedCornerShape(tokens.radius.card),
                color = loyaltyCardColor,
                border = BorderStroke(1.dp, loyaltyGold.copy(alpha = 0.60f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_loyalty_vip_card")
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    // Eyebrow and points share the first line, so the tier name has the full width.
                    // Arabic says « 240 من 250 نقطة »: a word between the numbers keeps their order in RTL.
                    val points = userPrefs.loyaltyPoints
                    val nextPoints = tierInfo.nextTierPoints
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.pick("CARTE FIDÉLITÉ BEAUTIZY", "بطاقة الوفاء BEAUTIZY", "BEAUTIZY LOYALTY CARD"),
                            style = MaterialTheme.typography.labelSmall,
                            color = loyaltyGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = strings.pick("$points / $nextPoints pts", "$points من $nextPoints نقطة", "$points / $nextPoints pts"),
                            style = MaterialTheme.typography.labelLarge,
                            color = loyaltyGold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.pick(tierInfo.titleFr, tierInfo.titleAr, tierInfo.titleEn),
                        style = MaterialTheme.typography.titleLarge,
                        color = loyaltyInk,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(tokens.radius.pill)),
                        color = loyaltyGold,
                        trackColor = loyaltyInk.copy(alpha = 0.18f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.pick(tierInfo.privilegeFr, tierInfo.privilegeAr, tierInfo.privilegeEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = loyaltyInkSoft,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Activity & History Maison Heritage Summary
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PremiumSectionHeader(
                    eyebrow = strings.pick("MON ACTIVITÉ", "نشاطي", "MY ACTIVITY"),
                    title = strings.pick(
                        "Activité & Historique",
                        "النشاط والسجل",
                        "Activity & History"
                    ),
                    subtitle = strings.pick(
                        "Accès direct à vos rendez-vous, commandes, favoris et panier",
                        "وصول مباشر لمواعيدك، طلباتك، المفضلة والسلة",
                        "Direct access to bookings, orders, favorites and cart"
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProfileActivityTile(
                        icon = Icons.Default.CalendarMonth,
                        label = strings.pick("Rendez-vous", "المواعيد", "Bookings"),
                        count = appointmentsCount,
                        onClick = onOpenAppointments,
                        testTag = "profile_activity_appointments_card",
                        modifier = Modifier.weight(1f)
                    )
                    ProfileActivityTile(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        label = strings.pick("Commandes", "الطلبات", "Orders"),
                        count = ordersCount,
                        onClick = onOpenCart,
                        testTag = "profile_activity_orders_card",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProfileActivityTile(
                        icon = Icons.Default.Favorite,
                        label = strings.favoritesTitle,
                        count = favoritesCount,
                        onClick = onOpenFavorites,
                        testTag = "profile_activity_favorites_card",
                        modifier = Modifier.weight(1f)
                    )
                    ProfileActivityTile(
                        icon = Icons.Default.ShoppingBag,
                        label = strings.pick("Panier", "السلة", "Cart"),
                        count = cartCount,
                        onClick = onOpenCart,
                        testTag = "profile_activity_cart_card",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Firebase Past & Upcoming Appointments Section
        if (googleSignInAvailable) item(key = "profile_firebase_appointments_section") {
            ProfileFirebaseAppointmentsSection(
                state = firestoreAppointmentsState,
                firebaseUserEmail = firebaseUserEmail,
                strings = strings,
                onGoogleSignIn = onFirebaseGoogleSignIn,
                onCancelAppointment = onCancelFirestoreAppointment,
                onRebookAppointment = onRebookFirestoreAppointment,
                onOpenFullAppointments = onOpenAppointments
            )
        }

        // Firebase Saved Salons (Favorites) Section
        if (googleSignInAvailable) item(key = "profile_firebase_favorites_section") {
            ProfileFirebaseFavoritesSection(
                state = firestoreFavoritesState,
                firebaseUserEmail = firebaseUserEmail,
                strings = strings,
                onGoogleSignIn = onFirebaseGoogleSignIn,
                onOpenSalon = onOpenFirestoreFavoriteSalon,
                onRemoveFavorite = onRemoveFirestoreFavorite,
                onBrowseSalons = onOpenFirestoreSalons
            )
        }

        // Theme Mode (Dark / Light) & Connectivity
        item {
            PremiumCard(
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.themeModeLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (userPrefs.isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            tint = colors.accentGoldInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (userPrefs.isDarkTheme) strings.themeWarmDark else strings.themeWarmLight,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Switch(
                        checked = userPrefs.isDarkTheme,
                        onCheckedChange = onThemeChange,
                        modifier = Modifier.testTag("theme_dark_light_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onGoldCta,
                            checkedTrackColor = colors.accentLightGold
                        )
                    )
                }
                // The offline switch only changes a demo banner: a test tool for the administrator.
                if (showDeviceTechnicalTools) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = colors.borderSubtle.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = null,
                            tint = colors.accentGoldInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.offlineSimulationLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Switch(
                        checked = userPrefs.isOfflineDemoMode,
                        onCheckedChange = onOfflineModeChange,
                        modifier = Modifier.testTag("offline_mode_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onGoldCta,
                            checkedTrackColor = colors.accentLightGold
                        )
                    )
                }
                }
            }
        }

        // Phase 2C: DZ PREMIUM UI FACTORY — Theme Preset & Adaptive Render Tier Controls
        item(key = "dz_premium_settings_section") {
            DzPremiumSettingsSection(
                dzUiPrefs = dzUiPrefs,
                detectedAutoTier = detectedAutoRenderTier,
                isDarkTheme = userPrefs.isDarkTheme,
                strings = strings,
                onSelectThemePreset = onDzThemePresetChange,
                onSelectRenderTier = onDzRenderTierChange,
                onResetRenderTierAuto = onResetDzRenderTierAuto
            )
        }

        // 4-Role Switcher + Direct Access to All Spaces
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Pro, Merchant and Admin entries appear only for a profile granted that workspace;
                // a customer sees none of them.
                if (RoleSecurityManager.showsWorkspaceSwitcher(userPrefs)) {
                    PremiumSectionHeader(title = strings.switchRoleTitle)
                    RoleSwitcherBar(
                        activeRole = userPrefs.activeRole,
                        strings = strings,
                        onRoleSelected = onRoleChange,
                        visibleRoleCodes = RoleSecurityManager.switchableRoles(userPrefs).map { it.code }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                PremiumButton(
                    text = "${strings.favoritesTitle} ($favoritesCount)",
                    onClick = onOpenFavorites,
                    style = PremiumButtonStyle.OUTLINED,
                    leadingIcon = Icons.Default.Favorite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_open_favorites_btn")
                )
                PremiumButton(
                    text = "${strings.locationSelectorTitle} : ${wilaya.codeStr} - ${strings.pick(wilaya.nameFr, wilaya.nameAr, wilaya.nameEn)}",
                    onClick = onOpenWilayaPicker,
                    style = PremiumButtonStyle.OUTLINED,
                    leadingIcon = Icons.Default.LocationOn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_open_wilaya_btn")
                )
                if (onOpenProApplication != null &&
                    !RoleSecurityManager.canOpenWorkspace(userPrefs, BusinessRole.PROFESSIONAL) &&
                    !RoleSecurityManager.canOpenWorkspace(userPrefs, BusinessRole.MERCHANT)
                ) {
                    PremiumButton(
                        text = strings.pick(
                            "Je suis un professionnel ou un commerçant",
                            "أنا مهني أو تاجر",
                            "I am a professional or a merchant"
                        ),
                        onClick = onOpenProApplication,
                        style = PremiumButtonStyle.OUTLINED,
                        leadingIcon = Icons.Default.Storefront,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_open_pro_application_btn")
                    )
                }
                if (RoleSecurityManager.canOpenWorkspace(userPrefs, BusinessRole.PROFESSIONAL)) {
                    PremiumButton(
                        text = strings.proDashboardTitle,
                        onClick = onOpenProDashboard,
                        style = PremiumButtonStyle.OUTLINED,
                        leadingIcon = Icons.Default.Storefront,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_open_pro_dashboard_btn")
                    )
                }
                if (RoleSecurityManager.canOpenWorkspace(userPrefs, BusinessRole.MERCHANT)) {
                    PremiumButton(
                        text = strings.merchantSpaceTitle,
                        onClick = onOpenMerchantDashboard,
                        style = PremiumButtonStyle.OUTLINED,
                        leadingIcon = Icons.Default.PointOfSale,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_open_merchant_btn")
                    )
                }
                if (RoleSecurityManager.canOpenWorkspace(userPrefs, BusinessRole.ADMIN)) {
                    PremiumButton(
                        text = strings.adminModerationTitle,
                        onClick = onOpenAdminModeration,
                        style = PremiumButtonStyle.OUTLINED,
                        leadingIcon = Icons.Default.AdminPanelSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_open_admin_btn")
                    )
                }
                PremiumButton(
                    text = strings.reopenOnboardingLabel,
                    onClick = onOpenOnboarding,
                    style = PremiumButtonStyle.SECONDARY,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_reopen_onboarding_btn")
                )
            }
        }

        if (testServerState != null) item(key = "test_server_card") {
            TestServerCard(
                strings = strings,
                state = testServerState,
                onSave = onSaveTestServer,
                onClear = onClearTestServer,
                onOpenAccount = onOpenTestServerAccount
            )
        }

        // Phase O3: Sauvegarde & Restauration Locale (JSON + SHA-256) — administrator only
        if (showDeviceTechnicalTools) item(key = "admin_device_backup_card") {
            PremiumCard(
                highlighted = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Backup, contentDescription = null, tint = colors.accentGoldInk)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.pick(
                            "Sauvegarde & Restauration Locale (JSON / SHA-256)",
                            "النسخ الاحتياطي والاسترجاع المحلي (JSON / SHA-256)",
                            "Local Backup & Restore (JSON / SHA-256)"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.pick(
                        "Dernière sauvegarde : ${userPrefs.lastBackupLabel.ifBlank { "Aucune sauvegarde enregistrée" }}",
                        "آخر نسخة احتياطية: ${userPrefs.lastBackupLabel.ifBlank { "لا توجد نسخة مسجلة" }}",
                        "Last backup: ${userPrefs.lastBackupLabel.ifBlank { "No backup recorded yet" }}"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PremiumButton(
                        text = strings.pick("Sauvegarder JSON", "نسخة JSON", "Backup JSON"),
                        onClick = { onCreateBackup(false) },
                        style = PremiumButtonStyle.PRIMARY,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("create_json_backup_btn")
                    )
                    PremiumButton(
                        text = strings.pick("Snapshot Migration", "نسخة قبل الترقية", "Pre-Migration"),
                        onClick = { onCreateBackup(true) },
                        style = PremiumButtonStyle.OUTLINED,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("create_premigration_backup_btn")
                    )
                }
            }
        }

        // Phase O2 & O4: Sécurité des Rôles & Architecture de Synchronisation — administrator only
        if (showDeviceTechnicalTools) item(key = "admin_sync_diagnostics_card") {
            PremiumCard(
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CloudSync, contentDescription = null, tint = colors.accentGoldInk)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.pick(
                            "Architecture Sync & Sécurité Locale (Room v3)",
                            "بنية المزامنة والأمان المحلي (Room v3)",
                            "Sync Architecture & Local Security (Room v3)"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.pick(
                        "Passerelle : ${OfflineLocalSyncGateway.gatewayName} • File sync_outbox : $syncOutboxCount opérations locales (UUID + horodatage).",
                        "البوابة: ${OfflineLocalSyncGateway.gatewayName} • طابور المزامنة: $syncOutboxCount عملية محلية.",
                        "Gateway: ${OfflineLocalSyncGateway.gatewayName} • sync_outbox queue: $syncOutboxCount local ops (UUID + timestamps)."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.pick(
                        "Rôle actif : ${userPrefs.activeRole} • Établissement Pro : ${userPrefs.ownedEstablishmentId} • Boutique : ${userPrefs.ownedMerchantShopId}",
                        "الدور النشط: ${userPrefs.activeRole} • الصالون: ${userPrefs.ownedEstablishmentId} • المتجر: ${userPrefs.ownedMerchantShopId}",
                        "Active Role: ${userPrefs.activeRole} • Pro Salon: ${userPrefs.ownedEstablishmentId} • Shop: ${userPrefs.ownedMerchantShopId}"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(10.dp))
                PremiumButton(
                    text = strings.pick(
                        "Vérifier l'état de la file de synchronisation",
                        "فحص حالة طابور المزامنة",
                        "Check Sync Outbox Status"
                    ),
                    onClick = onTriggerSyncCheck,
                    style = PremiumButtonStyle.OUTLINED,
                    leadingIcon = Icons.Default.Security,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_status_check_btn")
                )
            }
        }
    }
}

@Composable
fun AuthAccountScreen(
    userPrefs: UserPreferencesState,
    strings: BilingualStrings,
    onSaveAccount: (String, String, String) -> Unit,
    onLogout: () -> Unit,
    onGoogleSignIn: () -> Unit = {},
    // Test builds with a test server set: real e-mail + password accounts on that server.
    testServerActive: Boolean = false,
    onRegisterOnServer: (fullName: String, phone: String, email: String, password: String) -> Unit = { _, _, _, _ -> },
    onSignInOnServer: (email: String, password: String) -> Unit = { _, _ -> },
    // Called after a new account form is saved, to show the victory screen.
    onRegistered: (fullName: String) -> Unit = {},
    // True when the customer tapped "Se connecter" (not "Créer un compte") to get here.
    startInSignInMode: Boolean = false
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    // "J'ai déjà un compte": e-mail + password only (test server).
    var signInMode by remember(startInSignInMode) { mutableStateOf(startInSignInMode) }
    val showSignIn = testServerActive && !userPrefs.isLoggedIn && signInMode
    var fullName by remember { mutableStateOf(userPrefs.userFullName) }
    var phone by remember { mutableStateOf(userPrefs.userPhone) }
    var email by remember { mutableStateOf(userPrefs.userEmail) }
    // The password is never stored. Without a test server it is not used at all (sign-in is
    // Google only for now, see docs/INSCRIPTION_PRO.md); with one, it is sent to that server only.
    var password by remember { mutableStateOf("") }
    var passwordConfirmation by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val askPassword = !userPrefs.isLoggedIn
    val passwordCheck = PasswordPolicy.check(password, passwordConfirmation)
    var validationMessage by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DemoRecordBadge(label = strings.demoBannerNotice)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.pick("ESPACE PRIVÉ BEAUTIZY", "الفضاء الشخصي", "PRIVATE ACCOUNT"),
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentGoldInk,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (userPrefs.isLoggedIn) strings.accountTitle else strings.registerTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.inkPrimary,
                fontWeight = FontWeight.Bold
            )
            // Storage details (DataStore/Room, no server session) are for the administrator only.
            if (RoleSecurityManager.canSeeDeviceTechnicalTools(userPrefs)) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceBeige,
                    border = if (colors.isDark) BorderStroke(0.75.dp, colors.accentLightGold.copy(alpha = 0.45f)) else null,
                    modifier = Modifier.testTag("auth_local_storage_notice")
                ) {
                    Text(
                        text = strings.pick(
                            RoleSecurityManager.LOCAL_AUTH_LIMITATION_NOTICE_FR,
                            RoleSecurityManager.LOCAL_AUTH_LIMITATION_NOTICE_AR,
                            RoleSecurityManager.LOCAL_AUTH_LIMITATION_NOTICE_EN
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        if (testServerActive && !userPrefs.isLoggedIn) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PremiumFilterChip(
                        selected = !signInMode,
                        onClick = {
                            signInMode = false
                            validationMessage = null
                        },
                        label = strings.pick("Créer un compte", "إنشاء حساب", "Create an account"),
                        modifier = Modifier.testTag("auth_mode_register_chip")
                    )
                    PremiumFilterChip(
                        selected = signInMode,
                        onClick = {
                            signInMode = true
                            validationMessage = null
                        },
                        label = strings.pick("J'ai déjà un compte", "لدي حساب", "I already have an account"),
                        modifier = Modifier.testTag("auth_mode_sign_in_chip")
                    )
                }
            }
        }

        item {
            PremiumCard(
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!showSignIn) {
                        PremiumTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = strings.fullNameLabel,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.testTag("auth_fullname_input")
                        )
                        PremiumTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = strings.phoneLabel,
                            placeholder = "0555 12 34 56",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                            modifier = Modifier.testTag("auth_phone_input")
                        )
                    }
                    PremiumTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = strings.emailLabel,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                        modifier = Modifier.testTag("auth_email_input")
                    )
                    if (askPassword) {
                        val eyeToggle: @Composable () -> Unit = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.testTag("auth_password_visibility_toggle")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (passwordVisible) {
                                        strings.pick("Masquer le mot de passe", "إخفاء كلمة المرور", "Hide password")
                                    } else {
                                        strings.pick("Afficher le mot de passe", "إظهار كلمة المرور", "Show password")
                                    }
                                )
                            }
                        }
                        val transformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        }
                        PremiumTextField(
                            value = password,
                            onValueChange = { password = it.take(128) },
                            label = strings.passwordLabel,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            visualTransformation = transformation,
                            trailingIcon = eyeToggle,
                            isError = password.isNotEmpty() &&
                                (passwordCheck == PasswordCheck.TOO_SHORT || passwordCheck == PasswordCheck.NEEDS_LETTER_AND_DIGIT),
                            supportingText = strings.pick(
                                "Au moins ${PasswordPolicy.MIN_LENGTH} caractères, avec une lettre et un chiffre.",
                                "${PasswordPolicy.MIN_LENGTH} أحرف على الأقل، مع حرف ورقم.",
                                "At least ${PasswordPolicy.MIN_LENGTH} characters, with a letter and a digit."
                            ),
                            modifier = Modifier.testTag("auth_password_input")
                        )
                        val mismatch = !showSignIn && passwordConfirmation.isNotEmpty() && passwordConfirmation != password
                        if (!showSignIn) PremiumTextField(
                            value = passwordConfirmation,
                            onValueChange = { passwordConfirmation = it.take(128) },
                            label = strings.pick("Confirmer le mot de passe", "تأكيد كلمة المرور", "Confirm the password"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            visualTransformation = transformation,
                            isError = mismatch,
                            supportingText = if (mismatch) {
                                PasswordPolicy.message(PasswordCheck.MISMATCH) { fr, ar, en -> strings.pick(fr, ar, en) }
                            } else {
                                null
                            },
                            modifier = Modifier.testTag("auth_password_confirm_input")
                        )
                    }
                }
            }
        }

        if (validationMessage != null) {
            item {
                val feedbackColor = if (isSuccess) colors.statusSuccess else colors.statusError
                Surface(
                    shape = RoundedCornerShape(tokens.radius.input),
                    color = feedbackColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, feedbackColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = validationMessage ?: "",
                        color = feedbackColor,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            if (showSignIn) {
                PremiumButton(
                    text = strings.pick("Se connecter", "تسجيل الدخول", "Sign in"),
                    onClick = {
                        if (!AlgerianValidation.isValidEmail(email) || password.isEmpty()) {
                            isSuccess = false
                            validationMessage = strings.pick(
                                "Tapez votre e-mail et votre mot de passe.",
                                "اكتبي بريدك الإلكتروني وكلمة المرور.",
                                "Type your e-mail and your password."
                            )
                        } else {
                            validationMessage = null
                            onSignInOnServer(email.trim(), password)
                            password = ""
                        }
                    },
                    style = PremiumButtonStyle.PRIMARY,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("auth_sign_in_submit_btn")
                )
                return@item
            }
            PremiumButton(
                text = if (userPrefs.isLoggedIn) strings.saveProfileBtn else strings.registerBtn,
                onClick = {
                    val formattedPhone = AlgerianValidation.formatAlgerianPhone(phone)
                    when {
                        fullName.isBlank() || email.isBlank() -> {
                            isSuccess = false
                            validationMessage = strings.authErrorRequiredFields
                        }
                        !AlgerianValidation.isValidAlgerianPhone(formattedPhone) -> {
                            isSuccess = false
                            validationMessage = strings.authErrorInvalidPhone
                        }
                        !AlgerianValidation.isValidEmail(email) -> {
                            isSuccess = false
                            validationMessage = strings.authErrorInvalidEmail
                        }
                        askPassword && passwordCheck != PasswordCheck.OK -> {
                            isSuccess = false
                            validationMessage = PasswordPolicy.message(passwordCheck) { fr, ar, en -> strings.pick(fr, ar, en) }
                        }
                        askPassword && testServerActive -> {
                            // Sent to the test server to create the account, never saved on the phone.
                            val typedPassword = password
                            password = ""
                            passwordConfirmation = ""
                            phone = formattedPhone
                            validationMessage = null
                            onRegisterOnServer(fullName.trim(), formattedPhone, email.trim(), typedPassword)
                        }
                        else -> {
                            // The password is checked but never saved or sent.
                            password = ""
                            passwordConfirmation = ""
                            phone = formattedPhone
                            val isNewAccount = askPassword
                            onSaveAccount(fullName, formattedPhone, email)
                            isSuccess = true
                            validationMessage = strings.authSuccessSaved
                            if (isNewAccount) onRegistered(fullName.trim())
                        }
                    }
                },
                style = PremiumButtonStyle.PRIMARY,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("auth_save_submit_btn")
            )
            if (!testServerActive && com.example.ui.components.LocalGoogleSignInAvailable.current) {
                Spacer(modifier = Modifier.height(10.dp))
                PremiumButton(
                    text = strings.pick("Se connecter avec Google", "تسجيل الدخول بواسطة جوجل", "Sign in with Google"),
                    leadingIcon = Icons.Default.Star,
                    onClick = onGoogleSignIn,
                    style = PremiumButtonStyle.OUTLINED,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_btn")
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (userPrefs.isLoggedIn) {
                PremiumButton(
                    text = strings.logoutBtn,
                    onClick = onLogout,
                    style = PremiumButtonStyle.DESTRUCTIVE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("auth_logout_btn")
                )
            }
        }
    }
}

@Composable
private fun ProfileActivityTile(
    icon: ImageVector,
    label: String,
    count: Int,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    // Art direction (Dec 2026): icon on top, then the number, then the label on the full width
    // of the tile, so a word such as « Commandes » is never broken in the middle.
    PremiumCard(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.surfaceBeige),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = colors.inkPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = count.toString(),
            // Numbers in the text font: Playfair's « 0 » read as the letter « O ».
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MaterialTheme.typography.bodyLarge.fontFamily),
            color = colors.inkPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.inkSecondary,
            maxLines = 2
        )
    }
}

@Composable
private fun ProfileFirebaseAppointmentsSection(
    state: FirestoreAppointmentsUiState,
    firebaseUserEmail: String?,
    strings: BilingualStrings,
    onGoogleSignIn: () -> Unit,
    onCancelAppointment: (String) -> Unit,
    onRebookAppointment: (FirestoreAppointment) -> Unit,
    onOpenFullAppointments: () -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Upcoming, 1 = Past
    var appointmentToCancel by remember { mutableStateOf<FirestoreAppointment?>(null) }

    appointmentToCancel?.let { appt ->
        ConfirmActionDialog(
            strings = strings,
            title = ConfirmTexts.cancelBookingTitle(strings),
            message = ConfirmTexts.cancelBookingMessage(
                strings,
                salon = strings.pick(
                    appt.establishmentNameFr,
                    appt.establishmentNameAr.ifBlank { appt.establishmentNameFr },
                    appt.establishmentNameEn.ifBlank { appt.establishmentNameFr }
                ),
                date = BookingDates.display(appt.dateLabel, strings.langCode),
                time = appt.timeSlot
            ),
            confirmLabel = ConfirmTexts.cancelBookingConfirm(strings),
            onConfirm = { onCancelAppointment(appt.id) },
            onDismiss = { appointmentToCancel = null },
            testTagPrefix = "profile_cancel_appt_${appt.id}"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_firebase_appointments_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PremiumSectionHeader(
            eyebrow = strings.pick("HISTORIQUE", "السجل", "HISTORY"),
            title = strings.pick("Mes Rendez-vous (À venir & Passés)", "مواعيدي (القادمة والسابقة)", "My Appointments (Upcoming & Past)"),
            subtitle = if (!firebaseUserEmail.isNullOrBlank()) {
                strings.pick("Compte $firebaseUserEmail", "الحساب $firebaseUserEmail", "Account $firebaseUserEmail")
            } else {
                strings.pick(
                    "Connectez-vous avec Google pour retrouver vos réservations passées et à venir",
                    "سجّلي الدخول بجوجل لتجدي مواعيدك القادمة والسابقة",
                    "Sign in with Google to find your past and upcoming salon bookings"
                )
            }
        )

        when (state) {
            is FirestoreAppointmentsUiState.Unauthenticated -> {
                PremiumCard(
                    highlighted = true,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_firebase_signin_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.pick(
                                "Retrouvez vos rendez-vous depuis n'importe quel téléphone.",
                                "اعثري على مواعيدك من أي هاتف.",
                                "Find your appointments from any phone."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                        PremiumButton(
                            text = strings.pick("Se connecter avec Google", "تسجيل الدخول بواسطة جوجل", "Sign in with Google"),
                            leadingIcon = Icons.Default.Star,
                            onClick = onGoogleSignIn,
                            style = PremiumButtonStyle.PRIMARY,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_firebase_signin_btn")
                        )
                    }
                }
            }

            is FirestoreAppointmentsUiState.Loading -> {
                PremiumCard(
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = colors.accentGoldInk,
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = strings.pick(
                                "Chargement de vos rendez-vous...",
                                "جاري تحميل مواعيدك...",
                                "Loading your appointments..."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            is FirestoreAppointmentsUiState.Error -> {
                PremiumCard(
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_firebase_error_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            // Raw service errors stay out of the customer's view.
                            text = strings.pick(
                                "Impossible de charger vos rendez-vous pour le moment.",
                                "تعذر تحميل مواعيدك حالياً.",
                                "Your appointments could not be loaded right now."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.statusError
                        )
                        PremiumButton(
                            text = strings.pick("Voir mes rendez-vous sur ce téléphone", "عرض مواعيدي على هذا الهاتف", "Open bookings on this phone"),
                            onClick = onOpenFullAppointments,
                            style = PremiumButtonStyle.OUTLINED,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            is FirestoreAppointmentsUiState.Success -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PremiumFilterChip(
                        selected = selectedTab == 0,
                        label = strings.pick(
                            "À venir (${state.upcoming.size})",
                            "القادمة (${state.upcoming.size})",
                            "Upcoming (${state.upcoming.size})"
                        ),
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("profile_appts_tab_upcoming")
                    )
                    PremiumFilterChip(
                        selected = selectedTab == 1,
                        label = strings.pick(
                            "Passés (${state.past.size})",
                            "السابقة (${state.past.size})",
                            "Past (${state.past.size})"
                        ),
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("profile_appts_tab_past")
                    )
                }

                val visibleList = if (selectedTab == 0) state.upcoming else state.past
                if (visibleList.isEmpty()) {
                    PremiumCard(
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_appts_empty_state")
                    ) {
                        Text(
                            text = if (selectedTab == 0) {
                                strings.pick(
                                    "Aucun rendez-vous à venir pour le moment.",
                                    "لا توجد مواعيد قادمة حالياً.",
                                    "No upcoming appointments scheduled yet."
                                )
                            } else {
                                strings.pick(
                                    "Aucun rendez-vous passé pour le moment.",
                                    "لا توجد مواعيد سابقة بعد.",
                                    "No past appointments yet."
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        visibleList.forEach { appt ->
                            val statusTone = when (appt.status) {
                                "UPCOMING" -> PremiumBadgeTone.GOLD
                                "COMPLETED" -> PremiumBadgeTone.SUCCESS
                                else -> PremiumBadgeTone.ROSE
                            }
                            val statusLabel = when (appt.status) {
                                "UPCOMING" -> strings.statusUpcoming
                                "COMPLETED" -> strings.statusCompleted
                                else -> strings.statusCancelled
                            }
                            PremiumCard(
                                elevated = true,
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_firebase_appt_card_${appt.id}")
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "\u2066#${appt.ticketCode}\u2069",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.accentGoldInk,
                                            fontWeight = FontWeight.Bold
                                        )
                                        PremiumBadge(
                                            text = statusLabel,
                                            tone = statusTone
                                        )
                                    }
                                    Text(
                                        text = strings.pick(
                                            appt.establishmentNameFr,
                                            appt.establishmentNameAr.ifBlank { appt.establishmentNameFr },
                                            appt.establishmentNameEn.ifBlank { appt.establishmentNameFr }
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.inkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.pick(
                                            appt.serviceNameFr,
                                            appt.serviceNameAr.ifBlank { appt.serviceNameFr },
                                            appt.serviceNameEn.ifBlank { appt.serviceNameFr }
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.inkSecondary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${BookingDates.display(appt.dateLabel, strings.langCode)} • ${appt.timeSlot}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.inkPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = formatDzd(appt.priceDzd.toInt(), strings.currencySuffix),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.accentGoldInk,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    if (appt.status == "UPCOMING") {
                                        PremiumButton(
                                            text = strings.cancelAppointmentBtn,
                                            onClick = { appointmentToCancel = appt },
                                            style = PremiumButtonStyle.DESTRUCTIVE,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("profile_cancel_appt_${appt.id}")
                                        )
                                    } else {
                                        PremiumButton(
                                            text = strings.rebookBtn,
                                            onClick = { onRebookAppointment(appt) },
                                            style = PremiumButtonStyle.OUTLINED,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("profile_rebook_appt_${appt.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileFirebaseFavoritesSection(
    state: FirestoreFavoritesUiState,
    firebaseUserEmail: String?,
    strings: BilingualStrings,
    onGoogleSignIn: () -> Unit,
    onOpenSalon: (String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onBrowseSalons: () -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_firebase_favorites_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PremiumSectionHeader(
            eyebrow = strings.pick("FAVORIS", "المفضلة", "SAVED"),
            title = strings.pick("Mes Salons Favoris", "صالوناتي المفضلة", "My Favorite Salons"),
            subtitle = if (!firebaseUserEmail.isNullOrBlank()) {
                strings.pick(
                    "Enregistrés dans votre compte ($firebaseUserEmail)",
                    "محفوظة في حسابك ($firebaseUserEmail)",
                    "Saved in your account ($firebaseUserEmail)"
                )
            } else {
                strings.pick(
                    "Connectez-vous avec Google pour garder vos instituts préférés",
                    "سجّلي الدخول بجوجل لحفظ صالوناتك المفضلة",
                    "Sign in with Google to keep your favourite salons"
                )
            }
        )

        when (state) {
            is FirestoreFavoritesUiState.Unauthenticated -> {
                PremiumCard(
                    highlighted = true,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_favorites_signin_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.pick(
                                "Connectez-vous avec Google pour retrouver vos salons favoris sur tous vos appareils.",
                                "سجّل الدخول بجوجل للوصول إلى صالوناتك المفضلة من أي جهاز.",
                                "Sign in with Google to sync your favorite beauty salons across devices."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                        PremiumButton(
                            text = strings.pick("Se connecter avec Google", "تسجيل الدخول بواسطة جوجل", "Sign in with Google"),
                            leadingIcon = Icons.Default.Favorite,
                            onClick = onGoogleSignIn,
                            style = PremiumButtonStyle.PRIMARY,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_favorites_signin_btn")
                        )
                    }
                }
            }

            is FirestoreFavoritesUiState.Loading -> {
                PremiumCard(
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = colors.accentGoldInk,
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = strings.pick(
                                "Chargement de vos salons favoris...",
                                "جاري تحميل صالوناتك المفضلة...",
                                "Loading your saved salons..."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            is FirestoreFavoritesUiState.Error -> {
                PremiumCard(
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_favorites_error_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.pick(
                                "Impossible de charger vos favoris pour le moment.",
                                "تعذر تحميل المفضلة حالياً.",
                                "Your favourites could not be loaded right now."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.statusError
                        )
                        PremiumButton(
                            text = strings.pick("Parcourir les salons", "تصفح الصالونات", "Browse Salons"),
                            onClick = onBrowseSalons,
                            style = PremiumButtonStyle.OUTLINED,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            is FirestoreFavoritesUiState.Success -> {
                if (state.favorites.isEmpty()) {
                    PremiumCard(
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_favorites_empty_state")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = strings.pick(
                                    "Aucun salon favori pour le moment. Touchez le cœur sur une fiche salon pour l'ajouter.",
                                    "لا توجد صالونات مفضلة بعد. اضغطي على القلب في بطاقة أي صالون لحفظه.",
                                    "No favourite salons yet. Tap the heart on any salon card to save it here."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkSecondary
                            )
                            PremiumButton(
                                text = strings.pick("Découvrir les salons", "استكشاف الصالونات", "Explore Salons"),
                                leadingIcon = Icons.Default.Favorite,
                                onClick = onBrowseSalons,
                                style = PremiumButtonStyle.OUTLINED,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_favorites_browse_btn")
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.favorites.forEach { fav: FirestoreFavoriteSalon ->
                            val wilaya = AlgeriaGeoData.getWilayaByCode(fav.wilayaCode.toInt())
                            val localizedName = strings.pick(
                                fav.establishmentNameFr,
                                fav.establishmentNameAr.ifBlank { fav.establishmentNameFr },
                                fav.establishmentNameEn.ifBlank { fav.establishmentNameFr }
                            )
                            val localizedCommune = strings.pick(
                                fav.communeNameFr,
                                fav.communeNameAr.ifBlank { fav.communeNameFr },
                                fav.communeNameEn.ifBlank { fav.communeNameFr }
                            )
                            PremiumCard(
                                onClick = { onOpenSalon(fav.establishmentId) },
                                elevated = true,
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_firebase_fav_card_${fav.establishmentId}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(colors.surfaceBeige)
                                    ) {
                                        Image(
                                            painter = painterResource(id = BeautizyCatalog.resolveDrawable(fav.heroDrawableKey)),
                                            contentDescription = localizedName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = localizedName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.inkPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${localizedCommune.ifBlank { wilaya.nameFr }} • ${wilaya.codeStr}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Star,
                                                    contentDescription = null,
                                                    tint = colors.accentGoldInk,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = String.format("%.1f", fav.rating),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.inkPrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Text(
                                                text = formatDzd(fav.startingPriceDzd.toInt(), strings.currencySuffix),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.accentGoldInk,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.accentRoseContainer.copy(alpha = 0.72f),
                                        border = if (colors.isDark) {
                                            BorderStroke(0.75.dp, colors.statusError.copy(alpha = 0.45f))
                                        } else null
                                    ) {
                                        IconButton(
                                            onClick = { onRemoveFavorite(fav.establishmentId) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("profile_remove_fav_${fav.establishmentId}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Favorite,
                                                contentDescription = strings.pick(
                                                    "Retirer des favoris",
                                                    "إزالة من المفضلة",
                                                    "Remove from favorites"
                                                ),
                                                tint = colors.accentGoldInk,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}



/** The account's role in words of the language on screen ("CUSTOMER" was shown as is). */
internal fun roleLabel(role: String, strings: com.example.ui.strings.BilingualStrings): String = when (role) {
    "CUSTOMER" -> strings.roleCustomer
    "PROFESSIONAL" -> strings.rolePro
    "MERCHANT" -> strings.roleMerchant
    "ADMIN" -> strings.roleAdmin
    else -> role
}
