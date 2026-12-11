package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlgeriaGeoData
import com.example.data.AppointmentEntity
import com.example.data.B2BookingEngine
import com.example.data.B2BookingOutcome
import com.example.data.B2BookingSelection
import com.example.data.B2Catalogue
import com.example.data.B2Cells
import com.example.data.B2ConfirmedBooking
import com.example.data.B2Date
import com.example.data.BeautizyCatalog
import com.example.data.BeautyProduct
import com.example.data.CartItemEntity
import com.example.data.CustomServiceEntity
import com.example.data.Establishment
import com.example.data.FavoriteEntity
import com.example.data.MerchantProductEntity
import com.example.data.OrderEntity
import com.example.data.ProGalleryEntity
import com.example.data.ProfessionalProfile
import com.example.data.RitualPack
import com.example.data.ServiceOffering
import com.example.ui.components.DemoRecordBadge
import com.example.ui.components.RatingPill
import com.example.ui.components.ReceiptAppointmentCard
import com.example.ui.components.formatDzd
import com.example.ui.factory.CoutureDashedDivider
import com.example.ui.factory.CoutureOrderTrackingRibbon
import com.example.ui.factory.CoutureStepIndicator
import com.example.ui.factory.DzPaletteRegistry
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumAvatar
import com.example.ui.factory.PremiumBadge
import com.example.ui.factory.PremiumBadgeTone
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.factory.PremiumCard
import com.example.ui.factory.PremiumEmptyState
import com.example.ui.factory.PremiumFilterChip
import com.example.ui.factory.PremiumIconButton
import com.example.ui.factory.PremiumProductCard
import com.example.ui.factory.PremiumSearchField
import com.example.ui.factory.PremiumSectionHeader
import com.example.ui.factory.PremiumTabBar
import com.example.ui.factory.PremiumTextField
import com.example.ui.strings.BilingualStrings

/**
 * Booking & Marketplace Screens (Phase 3 ULTRA PREMIUM Visual Refactor):
 * 5. [EstablishmentDetailScreen]
 * 6. [ProfessionalProfileScreen]
 * 7. [PhotoGalleryScreen]
 * 8. [BookingWizardScreen]
 * 9. [AppointmentsHistoryScreen]
 * 10. [MarketplaceScreen]
 * 11. [ProductDetailScreen]
 * 12. [CartCheckoutScreen]
 */

@Composable
fun EstablishmentDetailScreen(
    establishment: Establishment,
    customProServices: List<CustomServiceEntity>,
    proGallery: List<ProGalleryEntity>,
    strings: BilingualStrings,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onSelectServiceForBooking: (String) -> Unit,
    onOpenProfessional: (String) -> Unit,
    onOpenFullGallery: () -> Unit,
    onDirectBook: (() -> Unit)? = null
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val darkOverlay = DzPaletteRegistry.BeautyLuxuryDark.canvasBackground
    val lightInk = DzPaletteRegistry.BeautyLuxuryDark.inkPrimary

    var activeTab by remember { mutableIntStateOf(0) }
    val catalogServices = remember(establishment.id) {
        BeautizyCatalog.services.filter { it.establishmentId == establishment.id }
            .ifEmpty { BeautizyCatalog.services.take(3) }
    }
    val extraServices = remember(customProServices) {
        customProServices.filter { it.isAvailable }.map {
            ServiceOffering(
                id = "custom_${it.id}",
                establishmentId = establishment.id,
                categoryId = it.categoryId,
                nameFr = it.nameFr,
                nameAr = it.nameAr,
                nameEn = it.nameFr,
                descriptionFr = "Prestation publiée par le salon",
                descriptionAr = "خدمة منشورة من طرف الصالون",
                descriptionEn = "Service published by salon",
                durationMinutes = it.durationMinutes,
                priceDzd = it.priceDzd,
                isPopular = true
            )
        }
    }
    val allServices = remember(extraServices, catalogServices) { extraServices + catalogServices }
    // LOT 2d B2: only the professionals of THIS establishment, never those of another one.
    val stylists = remember(establishment.id) {
        BeautizyCatalog.professionals.filter { it.establishmentId == establishment.id }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .testTag("est_detail_lazy_column"),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
            ) {
                Image(
                    painter = painterResource(id = establishment.heroImageRes),
                    contentDescription = strings.pick(establishment.nameFr, establishment.nameAr, establishment.nameEn),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0x661B0F1A),
                                    0.45f to Color.Transparent,
                                    1.0f to Color(0xCC1B0F1A)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    DemoRecordBadge(label = strings.demoBadge)
                    PremiumIconButton(
                        icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = strings.pick("Favori", "مفضل", "Favorite"),
                        onClick = onToggleFavorite,
                        tint = if (isFavorite) colors.accentLightGold else lightInk,
                        containerColor = darkOverlay.copy(alpha = 0.72f),
                        borderColor = colors.accentLightGold.copy(alpha = 0.55f)
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 28.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = strings.pick("MAISON PARTENAIRE DZ", "دار شريكة موثقة", "PARTNER MAISON DZ"),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentLightGold,
                        fontWeight = FontWeight.SemiBold
                    )
                    RatingPill(
                        rating = establishment.rating,
                        reviewCount = establishment.reviewCount,
                        demoLabel = strings.demoBadge
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
                color = colors.surfaceElevated,
                tonalElevation = if (colors.isDark) 2.dp else 0.dp,
                shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = strings.pick(establishment.nameFr, establishment.nameAr, establishment.nameEn),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.pick(establishment.addressFr, establishment.addressAr, establishment.addressEn),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(
                        thickness = 0.55.dp,
                        color = colors.borderSubtle.copy(alpha = 0.45f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceBeige,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = colors.accentGoldInk, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = establishment.phone,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accentGoldInk,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceBeige,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = colors.accentGoldInk, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.pick(establishment.openingHoursFr, establishment.openingHoursAr, establishment.openingHoursEn),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    // Detailed Working Hours Schedule Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceBeige,
                        border = BorderStroke(0.75.dp, colors.accentGoldInk.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("est_working_hours_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = strings.proOpeningHoursLabel,
                                        tint = colors.accentGoldInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.pick("Horaires d'ouverture", "ساعات العمل", "Working Hours"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.inkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                PremiumBadge(
                                    text = strings.pick("OUVERT", "مفتوح الآن", "OPEN"),
                                    tone = PremiumBadgeTone.SUCCESS
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.pick("Sam – Jeu", "السبت – الخميس", "Sat – Thu"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                                Text(
                                    text = strings.pick(establishment.openingHoursFr, establishment.openingHoursAr, establishment.openingHoursEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.pick("Vendredi", "الجمعة", "Friday"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                                Text(
                                    text = "14:00 - 20:00",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.accentGoldInk,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    // Direct Booking CTA Button
                    PremiumButton(
                        text = "${strings.bookNowBtn} • ${strings.startingFromLabel} ${formatDzd(establishment.startingPriceDzd, strings.currencySuffix)}",
                        onClick = {
                            if (onDirectBook != null) {
                                onDirectBook()
                            } else {
                                onSelectServiceForBooking(allServices.first().id)
                            }
                        },
                        style = PremiumButtonStyle.PRIMARY,
                        leadingIcon = Icons.Default.CalendarMonth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("est_direct_book_btn")
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        item {
            val tabs = listOf(strings.tabServices, strings.tabTeam, strings.tabGallery, strings.tabAbout)
            PremiumTabBar(
                tabs = tabs,
                selectedIndex = activeTab,
                onSelect = { activeTab = it },
                scrollable = false,
                tabTestTagPrefix = "est_detail_tab",
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        when (activeTab) {
            0 -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 10.dp)
                            .testTag("est_services_gallery")
                    ) {
                        PremiumSectionHeader(
                            eyebrow = strings.pick("GALERIE DES SOINS", "معرض الخدمات", "SERVICES GALLERY"),
                            title = strings.pick("Prestations Signature", "الخدمات المميزة", "Signature Service Gallery"),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(allServices, key = { "sgal_${it.id}" }) { service ->
                                val thumbRes = when (service.categoryId) {
                                    "cat_hammam" -> BeautizyCatalog.resolveDrawable("hammam")
                                    "cat_visage" -> BeautizyCatalog.resolveDrawable("studio_serum")
                                    "cat_onglerie" -> BeautizyCatalog.resolveDrawable("nails")
                                    "cat_mariage" -> BeautizyCatalog.resolveDrawable("makeup")
                                    "cat_coiffure" -> BeautizyCatalog.resolveDrawable("coiffure")
                                    else -> establishment.heroImageRes
                                }
                                PremiumCard(
                                    onClick = { onSelectServiceForBooking(service.id) },
                                    elevated = true,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .width(218.dp)
                                        .testTag("service_gallery_card_${service.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(118.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = thumbRes),
                                            contentDescription = strings.pick(service.nameFr, service.nameAr, service.nameEn),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                        ) {
                                            PremiumBadge(
                                                text = "${service.durationMinutes} ${strings.durationMinSuffix}",
                                                tone = PremiumBadgeTone.GOLD
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = strings.pick(service.nameFr, service.nameAr, service.nameEn),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.inkPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatDzd(service.priceDzd, strings.currencySuffix),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.accentGoldInk,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                items(allServices, key = { it.id }) { service ->
                    PremiumCard(
                        onClick = { onSelectServiceForBooking(service.id) },
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("service_item_${service.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.pick(service.nameFr, service.nameAr, service.nameEn),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.inkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.pick(service.descriptionFr, service.descriptionAr, service.descriptionEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${service.durationMinutes} ${strings.durationMinSuffix} • ${formatDzd(service.priceDzd, strings.currencySuffix)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accentGoldInk,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            PremiumButton(
                                text = strings.selectServiceBtn,
                                onClick = { onSelectServiceForBooking(service.id) },
                                style = PremiumButtonStyle.PRIMARY,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("book_service_btn_${service.id}")
                            )
                        }
                    }
                }
            }
            1 -> {
                if (stylists.isEmpty()) {
                    item {
                        Text(
                            text = strings.pick(
                                "Aucun professionnel disponible dans cet établissement.",
                                "لا يوجد مختص متاح في هذا الصالون.",
                                "No professional available in this establishment."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary,
                            modifier = Modifier
                                .padding(16.dp)
                                .testTag("establishment_no_professional")
                        )
                    }
                }
                items(stylists, key = { it.id }) { pro ->
                    PremiumCard(
                        onClick = { onOpenProfessional(pro.id) },
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("team_pro_card_${pro.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PremiumAvatar(
                                painter = painterResource(id = pro.imageRes),
                                contentDescription = strings.pick(pro.nameFr, pro.nameAr, pro.nameEn),
                                size = 64.dp,
                                highlighted = true
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.pick(pro.nameFr, pro.nameAr, pro.nameEn),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.inkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.pick(pro.titleFr, pro.titleAr, pro.titleEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.accentGoldInk,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.pick(pro.bioFr, pro.bioAr, pro.bioEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
            2 -> {
                item {
                    Column(modifier = Modifier.padding(16.dp)) {
                        PremiumButton(
                            text = strings.photoGalleryTitle,
                            onClick = onOpenFullGallery,
                            style = PremiumButtonStyle.PRIMARY,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                items(proGallery, key = { "progal_${it.id}" }) { photo ->
                    PremiumCard(
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = BeautizyCatalog.resolveDrawable(photo.drawableKey)),
                            contentDescription = strings.pick(photo.captionFr, photo.captionAr, photo.captionEn),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                        )
                        Text(
                            text = strings.pick(photo.captionFr, photo.captionAr, photo.captionEn),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkPrimary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
            3 -> {
                item {
                    PremiumCard(
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DemoRecordBadge(label = strings.demoBannerNotice)
                            Text(
                                text = strings.pick(establishment.addressFr, establishment.addressAr, establishment.addressEn),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${strings.phoneLabel} : ${establishment.phone}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.accentGoldInk,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = strings.pick(establishment.openingHoursFr, establishment.openingHoursAr, establishment.openingHoursEn),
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

@Composable
fun ProfessionalProfileScreen(
    professional: ProfessionalProfile,
    strings: BilingualStrings,
    onBookWithPro: (String) -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val establishment = BeautizyCatalog.establishments.find { it.id == professional.establishmentId }
        ?: BeautizyCatalog.establishments.first()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PremiumCard(
                elevated = true,
                highlighted = true,
                contentPadding = PaddingValues(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PremiumAvatar(
                        painter = painterResource(id = professional.imageRes),
                        contentDescription = strings.pick(professional.nameFr, professional.nameAr, professional.nameEn),
                        size = 112.dp,
                        highlighted = true
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    DemoRecordBadge(label = strings.demoBadge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.pick(professional.nameFr, professional.nameAr, professional.nameEn),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.pick(professional.titleFr, professional.titleAr, professional.titleEn),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    RatingPill(
                        rating = professional.rating,
                        reviewCount = professional.reviewCount,
                        demoLabel = strings.demoBadge
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceBeige
                    ) {
                        Text(
                            text = strings.pick(professional.bioFr, professional.bioAr, professional.bioEn),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }

        item {
            PremiumSectionHeader(
                eyebrow = strings.pick("AGENDA OUVERT", "المواعيد المتاحة", "OPEN SCHEDULE"),
                title = strings.proAvailableSlotsLabel
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(professional.availableSlots) { slot ->
                    Surface(
                        shape = RoundedCornerShape(tokens.radius.input),
                        color = colors.surfaceBeige,
                        border = BorderStroke(0.85.dp, colors.accentGoldInk.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = slot,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        item {
            PremiumButton(
                text = strings.bookWithProBtn,
                onClick = { onBookWithPro(establishment.id) },
                style = PremiumButtonStyle.PRIMARY,
                leadingIcon = Icons.Default.CalendarMonth,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("book_with_pro_cta")
            )
        }
    }
}

@Composable
fun PhotoGalleryScreen(strings: BilingualStrings, proGallery: List<ProGalleryEntity>) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
    ) {
        val useTwoColumns = maxWidth >= 600.dp
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                PremiumSectionHeader(
                    eyebrow = strings.pick("LOOKBOOK MAISON", "إطلالات الدار", "MAISON LOOKBOOK"),
                    title = strings.photoGalleryTitle,
                    subtitle = strings.pick(
                        "Réalisations & ambiance institut",
                        "إنجازات وأجواء الصالون",
                        "Salon craft & curated beauty gallery"
                    )
                )
            }
            if (useTwoColumns) {
                items(proGallery.chunked(2), key = { row -> "pgrow_" + row.joinToString("_") { it.id.toString() } }) { rowPhotos ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        rowPhotos.forEach { photo ->
                            PremiumCard(
                                elevated = true,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Image(
                                    painter = painterResource(id = BeautizyCatalog.resolveDrawable(photo.drawableKey)),
                                    contentDescription = strings.pick(photo.captionFr, photo.captionAr, photo.captionEn),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                )
                                Column(modifier = Modifier.padding(16.dp)) {
                                    DemoRecordBadge(label = photo.tag)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = strings.pick(photo.captionFr, photo.captionAr, photo.captionEn),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.inkPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        if (rowPhotos.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                items(BeautizyCatalog.galleryPhotos.chunked(2), key = { row -> "catrow_" + row.joinToString("_") { it.id } }) { rowPhotos ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        rowPhotos.forEach { photo ->
                            PremiumCard(
                                elevated = true,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Image(
                                    painter = painterResource(id = photo.imageRes),
                                    contentDescription = strings.pick(photo.captionFr, photo.captionAr, photo.captionEn),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                )
                                Column(modifier = Modifier.padding(16.dp)) {
                                    DemoRecordBadge(label = strings.pick(photo.tagFr, photo.tagAr, photo.tagEn))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = strings.pick(photo.captionFr, photo.captionAr, photo.captionEn),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.inkPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        if (rowPhotos.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(proGallery, key = { "pg_${it.id}" }) { photo ->
                    PremiumCard(
                        elevated = true,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            painter = painterResource(id = BeautizyCatalog.resolveDrawable(photo.drawableKey)),
                            contentDescription = strings.pick(photo.captionFr, photo.captionAr, photo.captionEn),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        )
                        Column(modifier = Modifier.padding(16.dp)) {
                            DemoRecordBadge(label = photo.tag)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.pick(photo.captionFr, photo.captionAr, photo.captionEn),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                items(BeautizyCatalog.galleryPhotos, key = { it.id }) { photo ->
                    PremiumCard(
                        elevated = true,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            painter = painterResource(id = photo.imageRes),
                            contentDescription = strings.pick(photo.captionFr, photo.captionAr, photo.captionEn),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        )
                        Column(modifier = Modifier.padding(16.dp)) {
                            DemoRecordBadge(label = strings.pick(photo.tagFr, photo.tagAr, photo.tagEn))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.pick(photo.captionFr, photo.captionAr, photo.captionEn),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class B2Mode { MANUAL, FIRST_AVAILABLE }

private sealed interface B2CatalogueUiState {
    data object Loading : B2CatalogueUiState
    data class Loaded(val catalogue: B2Catalogue) : B2CatalogueUiState
    data class Error(val message: String) : B2CatalogueUiState
}

@Composable
private fun B2InfoCard(tag: String, title: String, body: String, action: (@Composable () -> Unit)? = null) {
    val colors = LocalDzDesignTokens.current.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        PremiumCard(
            elevated = true,
            contentPadding = PaddingValues(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.accentGoldInk,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = body, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
            if (action != null) {
                Spacer(modifier = Modifier.height(16.dp))
                action()
            }
        }
    }
}

private fun b2DateLabel(date: B2Date, strings: BilingualStrings): String {
    val i = date.isoDayOfWeek - 1
    val day = when (strings.langCode) {
        "ar" -> listOf("الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")[i]
        "en" -> listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")[i]
        else -> listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")[i]
    }
    return "%s %02d/%02d".format(java.util.Locale.ROOT, day, date.day, date.month)
}

/**
 * LOT 2d B2 — Booking wizard wired to the Firestore professional catalogue and agendas.
 *
 * Mode A (MANUAL): service -> optional ritual -> professional of THIS establishment -> real date
 * and free time of that professional -> confirm. Mode B (FIRST_AVAILABLE): service -> ritual ->
 * date -> time -> the first professional whose booking Firestore accepts. Nothing is shown as
 * confirmed before the Firestore transaction succeeded. A Google sign-in is required.
 * The hard-coded local catalogue is never used as a fallback.
 */
@Composable
fun BookingWizardScreen(
    establishment: Establishment,
    initialServiceId: String,
    initialProId: String,
    strings: BilingualStrings,
    isSignedIn: Boolean,
    bookingEngine: B2BookingEngine?,
    onRequestSignIn: () -> Unit,
    onBookingConfirmed: (B2ConfirmedBooking) -> Unit,
    onNavigateToAppointments: () -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    if (bookingEngine == null) {
        B2InfoCard(
            tag = "b2_unavailable",
            title = strings.pick("Réservation indisponible", "الحجز غير متاح", "Booking unavailable"),
            body = strings.pick(
                "Le service de réservation en ligne n'est pas disponible sur cet appareil.",
                "خدمة الحجز عبر الإنترنت غير متاحة على هذا الجهاز.",
                "Online booking is not available on this device."
            )
        )
        return
    }
    if (!isSignedIn) {
        B2InfoCard(
            tag = "b2_sign_in_required",
            title = strings.pick("Connexion Google requise", "يلزم تسجيل الدخول بجوجل", "Google sign-in required"),
            body = strings.pick(
                "Connectez-vous avec Google pour consulter les disponibilités réelles et réserver.",
                "سجّل الدخول بحساب جوجل لعرض المواعيد المتاحة فعلياً والحجز.",
                "Sign in with Google to see real availability and book."
            )
        ) {
            PremiumButton(
                text = strings.pick("Se connecter avec Google", "تسجيل الدخول بجوجل", "Sign in with Google"),
                onClick = onRequestSignIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("b2_sign_in_btn")
            )
        }
        return
    }

    val scope = rememberCoroutineScope()
    var catalogueReload by remember { mutableIntStateOf(0) }
    var catalogueState by remember(establishment.id) { mutableStateOf<B2CatalogueUiState>(B2CatalogueUiState.Loading) }
    LaunchedEffect(establishment.id, catalogueReload) {
        catalogueState = B2CatalogueUiState.Loading
        catalogueState = try {
            B2CatalogueUiState.Loaded(bookingEngine.loadCatalogue(establishment.id))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            B2CatalogueUiState.Error(e.localizedMessage ?: e.javaClass.simpleName)
        }
    }

    val retryButton: @Composable () -> Unit = {
        PremiumButton(
            text = strings.pick("Réessayer", "إعادة المحاولة", "Retry"),
            onClick = { catalogueReload++ },
            style = PremiumButtonStyle.SECONDARY,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("b2_retry_btn")
        )
    }

    val catalogue = when (val st = catalogueState) {
        B2CatalogueUiState.Loading -> {
            B2InfoCard(
                tag = "b2_loading",
                title = strings.pick("Chargement…", "جارٍ التحميل…", "Loading…"),
                body = strings.pick(
                    "Lecture des professionnels et des prestations de cet établissement.",
                    "جارٍ قراءة المختصين وخدمات هذا الصالون.",
                    "Reading this establishment's professionals and services."
                )
            )
            return
        }
        is B2CatalogueUiState.Error -> {
            B2InfoCard(
                tag = "b2_load_error",
                title = strings.pick("Connexion impossible", "تعذّر الاتصال", "Cannot connect"),
                body = strings.pick(
                    "Impossible de lire le catalogue de l'établissement. Vérifiez votre connexion réseau.",
                    "تعذّرت قراءة كتالوج الصالون. تحقّق من اتصالك بالشبكة.",
                    "The establishment's catalogue could not be read. Check your network connection."
                ),
                action = retryButton
            )
            return
        }
        is B2CatalogueUiState.Loaded -> st.catalogue
    }

    if (catalogue.activeProfessionals.isEmpty()) {
        B2InfoCard(
            tag = "b2_no_professional",
            title = strings.pick(
                "Aucun professionnel disponible dans cet établissement",
                "لا يوجد مختص متاح في هذا الصالون",
                "No professional available in this establishment"
            ),
            body = strings.pick(
                "Cet établissement n'a encore aucun professionnel affecté : la réservation en ligne n'est pas possible.",
                "لم يتم تعيين أي مختص لهذا الصالون بعد: الحجز عبر الإنترنت غير ممكن.",
                "No professional is assigned to this establishment yet: online booking is not possible."
            )
        )
        return
    }
    val services = catalogue.bookableServices
    if (services.isEmpty()) {
        B2InfoCard(
            tag = "b2_no_service",
            title = strings.pick("Aucune prestation réservable", "لا توجد خدمة قابلة للحجز", "No bookable service"),
            body = strings.pick(
                "Aucune prestation de cet établissement n'est assurée par un professionnel actif.",
                "لا توجد خدمة في هذا الصالون يقدّمها مختص نشط.",
                "No service of this establishment is performed by an active professional."
            )
        )
        return
    }

    val dates = remember(catalogue) { bookingEngine.bookableDates() }
    var serviceId by remember(catalogue) {
        mutableStateOf(services.firstOrNull { it.id == initialServiceId }?.id ?: services.first().id)
    }
    val service = services.first { it.id == serviceId }
    var ritualId by remember(catalogue, serviceId) { mutableStateOf<String?>(null) }
    val ritual = service.ritual(ritualId)
    val eligible = catalogue.eligibleProfessionals(service.id)
    var mode by remember(catalogue) { mutableStateOf(B2Mode.MANUAL) }
    var proId by remember(catalogue, serviceId) {
        mutableStateOf(eligible.firstOrNull { it.id == initialProId }?.id ?: eligible.first().id)
    }
    var date by remember(catalogue) { mutableStateOf(dates.first()) }
    var startMinutes by remember(catalogue, serviceId, ritualId, date, mode, proId) { mutableStateOf<Int?>(null) }
    var notes by remember { mutableStateOf("") }
    var availabilityReload by remember { mutableIntStateOf(0) }
    var availability by remember { mutableStateOf<Map<String, List<Int>>?>(null) }
    var availabilityError by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmed by remember { mutableStateOf<B2ConfirmedBooking?>(null) }
    val duration = service.totalDuration(ritual)

    // Real availability of every eligible professional of THIS establishment for the chosen day.
    LaunchedEffect(catalogue, serviceId, ritualId, date, availabilityReload) {
        availability = null
        availabilityError = false
        try {
            availability = bookingEngine.availability(establishment.id, eligible, date, duration)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            availabilityError = true
        }
    }

    confirmed?.let { booking ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvasBackground)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            PremiumCard(
                elevated = true,
                highlighted = true,
                contentPadding = PaddingValues(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("b2_confirmed_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = colors.statusSuccess,
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = strings.bookingConfirmedTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${strings.pick(booking.professional.nameFr, booking.professional.nameAr, booking.professional.nameEn)} • " +
                            "${b2DateLabel(booking.date, strings)} • ${booking.startTime} • ${booking.durationMinutes} ${strings.durationMinSuffix}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("b2_confirmed_summary")
                    )
                    Text(
                        text = "#${booking.ticketCode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    PremiumButton(
                        text = strings.viewMyBookingsBtn,
                        onClick = onNavigateToAppointments,
                        style = PremiumButtonStyle.PRIMARY,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("view_my_bookings_after_confirm_btn")
                    )
                }
            }
        }
        return
    }

    val shownStarts: List<Int>? = availability?.let { av ->
        when (mode) {
            B2Mode.MANUAL -> av[proId].orEmpty()
            B2Mode.FIRST_AVAILABLE -> av.values.flatten().distinct().sorted()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .imePadding()
            .padding(16.dp)
            .testTag("booking_wizard_list"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Text(
                text = strings.pick(establishment.nameFr, establishment.nameAr, establishment.nameEn),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.accentGoldInk,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            CoutureStepIndicator(
                steps = listOf(
                    strings.pick("Soin", "الخدمة", "Service"),
                    strings.pick("Créneau", "الموعد", "Slot"),
                    strings.pick("Validation", "التأكيد", "Confirm")
                ),
                activeStepIndex = if (startMinutes == null) 1 else 2,
                modifier = Modifier.testTag("booking_wizard_stepper")
            )
        }

        item {
            Text(
                text = strings.step1ServiceLabel,
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                services.forEach { srv ->
                    val chosen = srv.id == service.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { serviceId = srv.id }
                            .testTag("b2_service_${srv.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (chosen) colors.accentRoseContainer.copy(alpha = 0.72f) else colors.surfaceCard,
                        border = when {
                            chosen -> BorderStroke(1.5.dp, colors.accentGoldInk)
                            colors.isDark -> BorderStroke(0.75.dp, colors.borderSubtle)
                            else -> null
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.pick(srv.nameFr, srv.nameAr, srv.nameEn),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.inkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${srv.durationMinutes} ${strings.durationMinSuffix}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Text(
                                text = formatDzd(srv.priceDzd, strings.currencySuffix),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.accentGoldInk,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            if (service.rituals.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.pick("Rituel (optionnel)", "طقس إضافي (اختياري)", "Ritual (optional)"),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(service.rituals, key = { it.id }) { r ->
                        val chosen = ritualId == r.id
                        PremiumFilterChip(
                            selected = chosen,
                            label = "${strings.pick(r.nameFr, r.nameAr, r.nameEn)} (+${r.bonusMinutes} ${strings.durationMinSuffix}, +${r.netAddDzd} DA)",
                            onClick = { ritualId = if (chosen) null else r.id },
                            modifier = Modifier.testTag("b2_ritual_${r.id}")
                        )
                    }
                }
            }
        }

        item {
            PremiumCard(contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.step2StylistDateLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PremiumFilterChip(
                        selected = mode == B2Mode.MANUAL,
                        label = strings.pick("Je choisis mon professionnel", "أختار المختص", "I choose my professional"),
                        onClick = { mode = B2Mode.MANUAL },
                        modifier = Modifier.testTag("b2_mode_manual")
                    )
                    PremiumFilterChip(
                        selected = mode == B2Mode.FIRST_AVAILABLE,
                        label = strings.pick("Premier professionnel disponible", "أول مختص متاح", "First available professional"),
                        onClick = { mode = B2Mode.FIRST_AVAILABLE },
                        modifier = Modifier.testTag("b2_mode_auto")
                    )
                }
                if (mode == B2Mode.MANUAL) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(eligible, key = { it.id }) { pro ->
                            val free = availability?.get(pro.id)?.size
                            val suffix = if (free == null) "" else " ($free)"
                            PremiumFilterChip(
                                selected = pro.id == proId,
                                label = strings.pick(pro.nameFr, pro.nameAr, pro.nameEn) + suffix,
                                onClick = { proId = pro.id },
                                modifier = Modifier.testTag("b2_pro_${pro.id}")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(text = strings.selectDateTitle, style = MaterialTheme.typography.labelLarge, color = colors.inkPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("b2_dates_row")) {
                    items(dates, key = { it.iso }) { d ->
                        PremiumFilterChip(
                            selected = date == d,
                            label = b2DateLabel(d, strings),
                            onClick = { date = d },
                            modifier = Modifier.testTag("b2_date_${d.iso}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(text = strings.selectTimeTitle, style = MaterialTheme.typography.labelLarge, color = colors.inkPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                when {
                    availabilityError -> Column {
                        Text(
                            text = strings.pick(
                                "Disponibilités illisibles : vérifiez votre connexion réseau.",
                                "تعذّرت قراءة المواعيد المتاحة: تحقّق من اتصالك بالشبكة.",
                                "Availability could not be read: check your network connection."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                            modifier = Modifier.testTag("b2_availability_error")
                        )
                        PremiumButton(
                            text = strings.pick("Réessayer", "إعادة المحاولة", "Retry"),
                            onClick = { availabilityReload++ },
                            style = PremiumButtonStyle.SECONDARY,
                            modifier = Modifier.testTag("b2_availability_retry_btn")
                        )
                    }
                    shownStarts == null -> Text(
                        text = strings.pick("Lecture des agendas…", "جارٍ قراءة المواعيد…", "Reading agendas…"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        modifier = Modifier.testTag("b2_availability_loading")
                    )
                    shownStarts.isEmpty() -> Text(
                        text = if (mode == B2Mode.MANUAL) strings.pick(
                            "Aucun créneau libre pour ce professionnel ce jour-là.",
                            "لا يوجد موعد متاح لهذا المختص في هذا اليوم.",
                            "No free slot for this professional on that day."
                        ) else strings.pick(
                            "Aucun professionnel disponible ce jour-là pour cette prestation.",
                            "لا يوجد مختص متاح في هذا اليوم لهذه الخدمة.",
                            "No professional is available that day for this service."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        modifier = Modifier.testTag("b2_no_times")
                    )
                    else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("b2_times_row")) {
                        items(shownStarts, key = { it }) { start ->
                            val label = B2Cells.minutesToTime(start)
                            PremiumFilterChip(
                                selected = startMinutes == start,
                                label = label,
                                onClick = { startMinutes = start },
                                modifier = Modifier.testTag("b2_time_${label.replace(':', '-')}")
                            )
                        }
                    }
                }
            }
        }

        item {
            PremiumCard(contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.step3ConfirmLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                PremiumTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = strings.bookingNotesLabel,
                    modifier = Modifier.testTag("booking_notes_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.pick(
                        "Paiement au salon. Le prix est celui du catalogue de l'établissement, vérifié par le serveur : les codes promo ne s'appliquent pas à la réservation en ligne.",
                        "الدفع في الصالون. السعر هو سعر كتالوج الصالون ويتحقق منه الخادم: رموز التخفيض لا تنطبق على الحجز عبر الإنترنت.",
                        "Pay at the salon. The price is the establishment's catalogue price, checked by the server: promo codes do not apply to online booking."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary,
                    modifier = Modifier.testTag("b2_price_note")
                )
            }
        }

        item {
            val chosenPro = eligible.firstOrNull { it.id == proId }
            PremiumCard(
                elevated = true,
                highlighted = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("booking_wizard_recap_card")
            ) {
                Text(
                    text = strings.pick("RÉCAPITULATIF", "ملخص الحجز", "SUMMARY"),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.pick(service.nameFr, service.nameAr, service.nameEn) +
                        (ritual?.let { " + " + strings.pick(it.nameFr, it.nameAr, it.nameEn) } ?: ""),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                val who = if (mode == B2Mode.MANUAL && chosenPro != null) {
                    strings.pick(chosenPro.nameFr, chosenPro.nameAr, chosenPro.nameEn)
                } else {
                    strings.pick("Premier professionnel disponible", "أول مختص متاح", "First available professional")
                }
                Text(
                    text = "$who • ${b2DateLabel(date, strings)} • ${startMinutes?.let { B2Cells.minutesToTime(it) } ?: "--:--"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                CoutureDashedDivider(color = colors.accentGoldTrim.copy(alpha = 0.45f))
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$duration ${strings.durationMinSuffix}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkSecondary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("b2_total_duration")
                    )
                    Text(
                        text = formatDzd(service.totalPrice(ritual), strings.currencySuffix),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("booking_final_total_value")
                    )
                }
            }
            message?.let {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("b2_message")
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            PremiumButton(
                text = if (submitting) {
                    strings.pick("Vérification par le serveur…", "جارٍ التحقق من الخادم…", "Checking with the server…")
                } else {
                    "${strings.confirmBookingBtn} (${formatDzd(service.totalPrice(ritual), strings.currencySuffix)})"
                },
                enabled = !submitting && startMinutes != null,
                onClick = {
                    val start = startMinutes ?: return@PremiumButton
                    val selection = B2BookingSelection(
                        catalogue = catalogue,
                        serviceId = service.id,
                        ritualId = ritual?.id,
                        date = date,
                        startMinutes = start,
                        notes = notes
                    )
                    val manualPro = proId
                    val chosenMode = mode
                    submitting = true
                    message = null
                    scope.launch {
                        val outcome = try {
                            if (chosenMode == B2Mode.MANUAL) {
                                bookingEngine.bookWithProfessional(selection, manualPro)
                            } else {
                                bookingEngine.bookFirstAvailable(selection)
                            }
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            B2BookingOutcome.Failure(e.localizedMessage ?: e.javaClass.simpleName)
                        }
                        submitting = false
                        when (outcome) {
                            is B2BookingOutcome.Confirmed -> {
                                onBookingConfirmed(outcome.booking)
                                confirmed = outcome.booking
                            }
                            B2BookingOutcome.SlotTaken -> {
                                message = strings.pick(
                                    "Ce créneau vient d'être réservé par quelqu'un d'autre. Choisissez un autre horaire.",
                                    "تم حجز هذا الموعد للتو من طرف شخص آخر. اختر وقتاً آخر.",
                                    "This slot has just been booked by someone else. Choose another time."
                                )
                                availabilityReload++
                            }
                            B2BookingOutcome.NoProfessionalAvailable -> {
                                message = strings.pick(
                                    "Aucun professionnel n'est disponible à cet horaire. Choisissez un autre horaire ou une autre date.",
                                    "لا يوجد مختص متاح في هذا الوقت. اختر وقتاً أو تاريخاً آخر.",
                                    "No professional is available at that time. Choose another time or date."
                                )
                                availabilityReload++
                            }
                            B2BookingOutcome.Network -> message = strings.pick(
                                "Connexion réseau impossible : la réservation n'a pas été enregistrée. Réessayez.",
                                "تعذّر الاتصال بالشبكة: لم يتم تسجيل الحجز. أعد المحاولة.",
                                "No network connection: the booking was not saved. Please try again."
                            )
                            B2BookingOutcome.Denied -> {
                                message = strings.pick(
                                    "Réservation refusée par le serveur (créneau ou catalogue modifié). Rien n'a été réservé.",
                                    "رفض الخادم الحجز (تغيّر الموعد أو الكتالوج). لم يتم حجز أي شيء.",
                                    "The server refused the booking (slot or catalogue changed). Nothing was booked."
                                )
                                availabilityReload++
                            }
                            B2BookingOutcome.NotSignedIn -> message = strings.pick(
                                "Connectez-vous avec Google pour réserver.",
                                "سجّل الدخول بجوجل للحجز.",
                                "Sign in with Google to book."
                            )
                            is B2BookingOutcome.Invalid -> {
                                message = strings.pick(
                                    "Cet horaire n'est plus réservable. Choisissez un autre créneau.",
                                    "هذا الموعد لم يعد قابلاً للحجز. اختر موعداً آخر.",
                                    "This time can no longer be booked. Choose another slot."
                                )
                                availabilityReload++
                            }
                            is B2BookingOutcome.Failure -> message = strings.pick(
                                "La réservation n'a pas pu être enregistrée. Réessayez.",
                                "تعذّر تسجيل الحجز. أعد المحاولة.",
                                "The booking could not be saved. Please try again."
                            )
                        }
                    }
                },
                style = PremiumButtonStyle.PRIMARY,
                leadingIcon = Icons.Default.CalendarMonth,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_booking_submit_btn")
            )
        }
    }
}

@Composable
fun AppointmentsHistoryScreen(
    appointments: List<AppointmentEntity>,
    strings: BilingualStrings,
    onCancelAppointment: (Int) -> Unit,
    onRescheduleAppointment: (Int, String, String, String) -> Unit,
    onRebookAppointment: (AppointmentEntity) -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    var statusFilter by remember { mutableStateOf("ALL") }
    var editingAppointment by remember { mutableStateOf<AppointmentEntity?>(null) }

    val filtered = remember(appointments, statusFilter) {
        appointments.filter {
            statusFilter == "ALL" || it.status == statusFilter
        }
    }

    if (editingAppointment != null) {
        val target = editingAppointment!!
        val dateChoices = when (strings.langCode) {
            "ar" -> listOf("الأحد 01 ديسمبر", "الإثنين 02 ديسمبر", "الثلاثاء 03 ديسمبر", "الخميس 05 ديسمبر")
            "en" -> listOf("Sun 01 Dec", "Mon 02 Dec", "Tue 03 Dec", "Thu 05 Dec")
            else -> listOf("Dim 01 Déc", "Lun 02 Déc", "Mar 03 Déc", "Jeu 05 Déc")
        }
        val timeChoices = listOf("10:00", "11:30", "14:00", "15:30", "17:00")
        var newDate by remember(target.id) { mutableStateOf(dateChoices.first()) }
        var newTime by remember(target.id) { mutableStateOf(target.timeSlot) }
        var newNotes by remember(target.id) { mutableStateOf(target.notes) }

        AlertDialog(
            onDismissRequest = { editingAppointment = null },
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.inkPrimary,
            textContentColor = colors.inkPrimary,
            title = {
                Text(
                    text = "${strings.modifyAppointmentBtn} #${target.ticketCode}",
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.selectDateTitle, style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(dateChoices) { d ->
                            PremiumFilterChip(
                                selected = newDate == d,
                                label = d,
                                onClick = { newDate = d }
                            )
                        }
                    }
                    Text(strings.selectTimeTitle, style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(timeChoices) { t ->
                            PremiumFilterChip(
                                selected = newTime == t,
                                label = t,
                                onClick = { newTime = t }
                            )
                        }
                    }
                    PremiumTextField(
                        value = newNotes,
                        onValueChange = { newNotes = it },
                        label = strings.bookingNotesLabel
                    )
                }
            },
            confirmButton = {
                PremiumButton(
                    text = strings.saveScheduleBtn,
                    onClick = {
                        onRescheduleAppointment(target.id, newDate, newTime, newNotes)
                        editingAppointment = null
                    },
                    style = PremiumButtonStyle.PRIMARY,
                    modifier = Modifier.testTag("save_reschedule_dialog_btn")
                )
            },
            dismissButton = {
                PremiumButton(
                    text = strings.closeBtn,
                    onClick = { editingAppointment = null },
                    style = PremiumButtonStyle.SECONDARY
                )
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val filters = listOf(
                "ALL" to strings.filterAll,
                "UPCOMING" to strings.statusUpcoming,
                "COMPLETED" to strings.statusCompleted,
                "CANCELLED" to strings.statusCancelled
            )
            items(filters) { (key, label) ->
                PremiumFilterChip(
                    selected = statusFilter == key,
                    label = label,
                    onClick = { statusFilter = key },
                    modifier = Modifier.testTag("appointments_filter_$key")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                PremiumEmptyState(
                    icon = Icons.Default.CalendarMonth,
                    title = strings.emptyAppointmentsTitle,
                    subtitle = strings.emptyAppointmentsDesc
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { appointment ->
                    ReceiptAppointmentCard(
                        appointment = appointment,
                        strings = strings,
                        onCancelClick = onCancelAppointment,
                        onRebookClick = onRebookAppointment,
                        onModifyClick = { editingAppointment = it }
                    )
                }
            }
        }
    }
}

private enum class ProductPriceFilter(val tagSuffix: String) {
    ALL("all"),
    UNDER_2500("under_2500"),
    MID_2500_4500("mid"),
    OVER_4500("over_4500")
}

private enum class ProductSortMode(val tagSuffix: String) {
    POPULAR("popular"),
    NEWEST("newest"),
    PRICE_ASC("price_asc"),
    PRICE_DESC("price_desc")
}

@Composable
fun MarketplaceScreen(
    strings: BilingualStrings,
    selectedCategoryId: String,
    merchantProducts: List<MerchantProductEntity>,
    cartItems: List<CartItemEntity>,
    favorites: List<FavoriteEntity>,
    onSelectCategory: (String) -> Unit,
    onOpenProductDetail: (String) -> Unit,
    onAddToCart: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenCart: () -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedPriceFilter by rememberSaveable { mutableStateOf(ProductPriceFilter.ALL) }
    var selectedSortMode by rememberSaveable { mutableStateOf(ProductSortMode.POPULAR) }

    val stockById = remember(merchantProducts) { merchantProducts.associateBy { it.productId } }
    val catalogIds = remember { BeautizyCatalog.marketplaceProducts.map { it.id }.toSet() }
    val customMerchantItems = remember(merchantProducts, catalogIds) {
        merchantProducts.filter { !catalogIds.contains(it.productId) && it.isActive }.map { mp ->
            BeautyProduct(
                id = mp.productId,
                categoryId = mp.categoryId,
                brandFr = mp.brand,
                brandAr = mp.brand,
                brandEn = mp.brand,
                nameFr = mp.nameFr,
                nameAr = mp.nameAr,
                nameEn = mp.nameEn,
                descriptionFr = "${mp.brand} • SKU ${mp.sku}",
                descriptionAr = "${mp.brand} • SKU ${mp.sku}",
                descriptionEn = "${mp.brand} • SKU ${mp.sku}",
                originFr = mp.supplierName,
                originAr = mp.supplierName,
                originEn = mp.supplierName,
                volumeLabel = mp.sku,
                priceDzd = mp.salePriceDzd,
                rating = 4.9,
                stockCount = mp.stockQuantity,
                imageRes = BeautizyCatalog.resolveDrawable(mp.drawableKey),
                isDemoRecord = mp.isDemoRecord,
                isNewArrival = true,
                createdOrder = 100
            )
        }
    }

    val allCatalog = remember(customMerchantItems, merchantProducts) {
        (customMerchantItems + BeautizyCatalog.marketplaceProducts).map { prod ->
            val liveMerchant = stockById[prod.id]
            prod.copy(
                stockCount = liveMerchant?.stockQuantity ?: prod.stockCount,
                priceDzd = liveMerchant?.salePriceDzd ?: prod.priceDzd
            )
        }
    }

    val filteredProducts = remember(allCatalog, selectedCategoryId, searchQuery, selectedPriceFilter, selectedSortMode) {
        val q = searchQuery.trim().lowercase()
        val matched = allCatalog.filter { prod ->
            val catOk = selectedCategoryId == "pcat_all" || prod.categoryId == selectedCategoryId
            val queryOk = q.isBlank() ||
                prod.nameFr.lowercase().contains(q) ||
                prod.nameAr.lowercase().contains(q) ||
                prod.nameEn.lowercase().contains(q) ||
                prod.brandFr.lowercase().contains(q) ||
                prod.brandAr.lowercase().contains(q) ||
                prod.brandEn.lowercase().contains(q) ||
                prod.descriptionFr.lowercase().contains(q) ||
                prod.descriptionAr.lowercase().contains(q) ||
                prod.descriptionEn.lowercase().contains(q)
            val priceOk = when (selectedPriceFilter) {
                ProductPriceFilter.ALL -> true
                ProductPriceFilter.UNDER_2500 -> prod.priceDzd < 2500
                ProductPriceFilter.MID_2500_4500 -> prod.priceDzd in 2500..4500
                ProductPriceFilter.OVER_4500 -> prod.priceDzd > 4500
            }
            catOk && queryOk && priceOk
        }
        when (selectedSortMode) {
            ProductSortMode.POPULAR -> matched.sortedWith(compareByDescending<BeautyProduct> { it.isPopular }.thenByDescending { it.rating })
            ProductSortMode.NEWEST -> matched.sortedWith(compareByDescending<BeautyProduct> { it.isNewArrival }.thenByDescending { it.createdOrder })
            ProductSortMode.PRICE_ASC -> matched.sortedBy { it.priceDzd }
            ProductSortMode.PRICE_DESC -> matched.sortedByDescending { it.priceDzd }
        }
    }

    val totalCartCount = cartItems.sumOf { it.quantity }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .imePadding()
            .padding(top = 10.dp)
    ) {
        // Boutique Editorial Header + Couture Cart Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = strings.pick("MAISON BEAUTÉ DZ", "دار الجمال الجزائر", "MAISON BEAUTY DZ"),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.boutiqueTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.boutiqueSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PremiumButton(
                text = "($totalCartCount)",
                onClick = onOpenCart,
                style = PremiumButtonStyle.PRIMARY,
                leadingIcon = Icons.Default.ShoppingCart,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("open_cart_header_btn")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Functional Product Search
        PremiumSearchField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = strings.pick(
                "Rechercher sérum, parfum, maquillage...",
                "ابحث عن سيروم، عطر، مكياج...",
                "Search serum, perfume, makeup..."
            ),
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .testTag("marketplace_search_input")
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Edge-to-Edge 7 Beauty Luxury Categories (+ All)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(BeautizyCatalog.productCategories, key = { it.id }) { cat ->
                PremiumFilterChip(
                    selected = selectedCategoryId == cat.id,
                    label = strings.pick(cat.nameFr, cat.nameAr, cat.nameEn),
                    onClick = { onSelectCategory(cat.id) },
                    modifier = Modifier.testTag("market_cat_${cat.id}")
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Edge-to-Edge Price Filter Strip
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ProductPriceFilter.entries, key = { it.name }) { pf ->
                val label = when (pf) {
                    ProductPriceFilter.ALL -> strings.pick("Tous les prix", "كل الأسعار", "All Prices")
                    ProductPriceFilter.UNDER_2500 -> strings.pick("< 2 500 DA", "أقل من 2500 د.ج", "< 2,500 DZD")
                    ProductPriceFilter.MID_2500_4500 -> strings.pick("2 500 – 4 500 DA", "2500 - 4500 د.ج", "2,500 – 4,500 DZD")
                    ProductPriceFilter.OVER_4500 -> strings.pick("> 4 500 DA", "أكثر من 4500 د.ج", "> 4,500 DZD")
                }
                PremiumFilterChip(
                    selected = selectedPriceFilter == pf,
                    label = label,
                    onClick = { selectedPriceFilter = pf },
                    modifier = Modifier.testTag("price_filter_${pf.tagSuffix}")
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Edge-to-Edge Sort Strip
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ProductSortMode.entries, key = { it.name }) { mode ->
                val label = when (mode) {
                    ProductSortMode.POPULAR -> strings.pick("Popularité", "الأكثر طلباً", "Popular")
                    ProductSortMode.NEWEST -> strings.pick("Nouveautés", "الأحدث", "Newest")
                    ProductSortMode.PRICE_ASC -> strings.pick("Prix croissant ↑", "السعر: الأقل ↑", "Price ↑")
                    ProductSortMode.PRICE_DESC -> strings.pick("Prix décroissant ↓", "السعر: الأعلى ↓", "Price ↓")
                }
                PremiumFilterChip(
                    selected = selectedSortMode == mode,
                    label = label,
                    onClick = { selectedSortMode = mode },
                    modifier = Modifier.testTag("sort_mode_${mode.tagSuffix}")
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Whisper hairline divider + Live Results Count & Inline Reset
        HorizontalDivider(
            thickness = 0.55.dp,
            color = colors.borderSubtle.copy(alpha = 0.45f),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.pick(
                    "${filteredProducts.size} produit(s) trouvé(s)",
                    "${filteredProducts.size} منتج متاح",
                    "${filteredProducts.size} product(s) found"
                ),
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("marketplace_results_count")
            )
            if (searchQuery.isNotBlank() || selectedCategoryId != "pcat_all" || selectedPriceFilter != ProductPriceFilter.ALL) {
                PremiumButton(
                    text = strings.pick("Réinitialiser", "إعادة ضبط", "Reset"),
                    onClick = {
                        searchQuery = ""
                        selectedPriceFilter = ProductPriceFilter.ALL
                        selectedSortMode = ProductSortMode.POPULAR
                        onSelectCategory("pcat_all")
                    },
                    style = PremiumButtonStyle.SECONDARY,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("marketplace_reset_filters_inline_btn")
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (filteredProducts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                PremiumEmptyState(
                    icon = Icons.Default.SearchOff,
                    title = strings.pick(
                        "Aucun produit ne correspond à vos critères",
                        "لا توجد منتجات مطابقة لبحثك",
                        "No products match your filters"
                    ),
                    subtitle = strings.pick(
                        "Essayez un autre mot-clé, élargissez la tranche de prix ou affichez les 7 catégories Beauty Luxury.",
                        "جرّب كلمة بحث أخرى أو قم بإعادة ضبط الفلاتر لعرض جميع الفئات السبع.",
                        "Try another keyword, widen the price range, or reset filters to browse all 7 categories."
                    ),
                    actionLabel = strings.pick("Réinitialiser les filtres", "إعادة ضبط الفلاتر", "Reset Filters"),
                    onActionClick = {
                        searchQuery = ""
                        selectedPriceFilter = ProductPriceFilter.ALL
                        selectedSortMode = ProductSortMode.POPULAR
                        onSelectCategory("pcat_all")
                    },
                    modifier = Modifier.testTag("marketplace_empty_state")
                )
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val useTwoColumns = maxWidth >= 600.dp
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("marketplace_product_list"),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp)
                ) {
                    if (useTwoColumns) {
                        val rows = filteredProducts.chunked(2)
                        items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowProducts ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                rowProducts.forEach { product ->
                                    val isFav = favorites.any { it.itemId == product.id }
                                    Box(modifier = Modifier.weight(1f)) {
                                        PremiumProductCard(
                                            product = product,
                                            strings = strings,
                                            isFavorite = isFav,
                                            onOpenProduct = { onOpenProductDetail(product.id) },
                                            onToggleFavorite = { onToggleFavorite(product.id) },
                                            onAddToCart = { onAddToCart(product.id) }
                                        )
                                    }
                                }
                                if (rowProducts.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(filteredProducts, key = { it.id }) { product ->
                            val isFav = favorites.any { it.itemId == product.id }

                            PremiumProductCard(
                                product = product,
                                strings = strings,
                                isFavorite = isFav,
                                onOpenProduct = { onOpenProductDetail(product.id) },
                                onToggleFavorite = { onToggleFavorite(product.id) },
                                onAddToCart = { onAddToCart(product.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductDetailScreen(
    product: BeautyProduct,
    liveStock: Int,
    livePrice: Int,
    strings: BilingualStrings,
    onAddToCart: () -> Unit,
    onOpenCart: () -> Unit,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onAddToCartWithQuantity: ((Int) -> Unit)? = null,
    onOpenRelatedProduct: (String) -> Unit = {}
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val darkOverlay = DzPaletteRegistry.BeautyLuxuryDark.canvasBackground
    val lightInk = DzPaletteRegistry.BeautyLuxuryDark.inkPrimary

    val gallery = remember(product.id) {
        if (product.galleryRes.isNotEmpty()) product.galleryRes else listOf(product.imageRes)
    }
    var selectedImageIdx by remember(product.id) { mutableIntStateOf(0) }
    var selectedQty by remember(product.id) { mutableIntStateOf(1) }
    val maxQty = liveStock.coerceAtLeast(1)
    val clampedQty = selectedQty.coerceIn(1, maxQty)

    val relatedProducts = remember(product.id) {
        val sameCat = BeautizyCatalog.marketplaceProducts.filter {
            it.categoryId == product.categoryId && it.id != product.id
        }
        val otherPopular = BeautizyCatalog.marketplaceProducts.filter {
            it.categoryId != product.categoryId && it.id != product.id && it.isPopular
        }
        (sameCat + otherPopular).take(4)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("product_detail_list"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Chiaroscuro Studio Showcase Hero + Nude Satin Gallery Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceBeige,
                    shadowElevation = if (colors.isDark) 0.dp else 4.dp,
                    border = if (colors.isDark) BorderStroke(1.dp, colors.borderSubtle.copy(alpha = 0.7f)) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(254.dp)
                    ) {
                        Image(
                            painter = painterResource(id = gallery[selectedImageIdx.coerceIn(0, gallery.lastIndex)]),
                            contentDescription = strings.pick(product.nameFr, product.nameAr, product.nameEn),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Subtle top & bottom velvet chiaroscuro scrim for high-contrast overlay controls
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color(0x881B0F1A),
                                            0.32f to Color.Transparent,
                                            0.72f to Color.Transparent,
                                            1.0f to Color(0x551B0F1A)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (product.isDemoRecord) DemoRecordBadge(label = strings.demoBadge)
                                if (product.isNewArrival) {
                                    PremiumBadge(
                                        text = strings.pick("NOUVEAU", "جديد", "NEW"),
                                        tone = PremiumBadgeTone.GOLD
                                    )
                                }
                            }
                            PremiumIconButton(
                                icon = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = strings.favoritesTitle,
                                onClick = onToggleFavorite,
                                tint = if (isFavorite) colors.accentLightGold else lightInk,
                                containerColor = darkOverlay.copy(alpha = 0.72f),
                                borderColor = colors.accentLightGold.copy(alpha = 0.55f),
                                modifier = Modifier.testTag("detail_favorite_btn")
                            )
                        }
                    }
                }

                if (gallery.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(gallery.indices.toList(), key = { "thumb_${product.id}_$it" }) { idx ->
                            val isSelected = idx == selectedImageIdx
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceBeige,
                                border = if (isSelected) {
                                    BorderStroke(1.75.dp, colors.accentGoldInk)
                                } else if (colors.isDark) {
                                    BorderStroke(0.75.dp, colors.borderSubtle.copy(alpha = 0.6f))
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .testTag("product_gallery_thumb_$idx")
                                    .clickable { selectedImageIdx = idx }
                            ) {
                                Image(
                                    painter = painterResource(id = gallery[idx]),
                                    contentDescription = "${strings.pick(product.nameFr, product.nameAr, product.nameEn)} ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }

        // Couture Product Editorial Sheet
        item {
            PremiumCard(
                elevated = true,
                contentPadding = PaddingValues(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RatingPill(
                        rating = product.rating,
                        reviewCount = 0,
                        demoLabel = if (product.isDemoRecord) strings.demoBadge else null
                    )
                    PremiumBadge(
                        text = if (liveStock > 0) "${strings.inStockLabel}: $liveStock" else strings.outOfStockLabel,
                        tone = if (liveStock > 0) PremiumBadgeTone.SUCCESS else PremiumBadgeTone.ERROR
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.pick(product.brandFr, product.brandAr, product.brandEn).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentRoseInk,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.pick(product.nameFr, product.nameAr, product.nameEn),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${product.volumeLabel} • ${strings.pick(product.originFr, product.originAr, product.originEn)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = formatDzd(livePrice, strings.currencySuffix),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(
                    thickness = 0.55.dp,
                    color = colors.borderSubtle.copy(alpha = 0.55f)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.pick(product.descriptionFr, product.descriptionAr, product.descriptionEn),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.inkPrimary
                )

                val tip = strings.pick(product.usageTipsFr, product.usageTipsAr, product.usageTipsEn)
                if (tip.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceBeige,
                        border = if (colors.isDark) BorderStroke(0.75.dp, colors.borderSubtle) else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Spa,
                                contentDescription = null,
                                tint = colors.accentGoldInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = strings.pick("Rituel d'application", "طريقة الاستعمال", "Application Ritual"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accentGoldInk,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sleek Tonal Quantity Selector & Couture Add to Cart Bar
        item {
            PremiumCard(
                highlighted = true,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.pick("Quantité", "الكمية", "Quantity"),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${strings.pick("Sous-total", "المجموع الفرعي", "Subtotal")}: ${formatDzd(livePrice * clampedQty, strings.currencySuffix)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(tokens.radius.input),
                            color = colors.surfaceBeige,
                            border = if (colors.isDark) BorderStroke(0.75.dp, colors.borderSubtle) else null
                        ) {
                            IconButton(
                                onClick = { if (clampedQty > 1) selectedQty = clampedQty - 1 },
                                enabled = clampedQty > 1,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("detail_qty_minus")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = strings.pick("Diminuer la quantité", "تقليل الكمية", "Decrease quantity"),
                                    tint = colors.inkPrimary
                                )
                            }
                        }
                        Text(
                            text = "$clampedQty",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .testTag("detail_qty_value")
                        )
                        Surface(
                            shape = RoundedCornerShape(tokens.radius.input),
                            color = colors.accentRoseContainer,
                            border = if (colors.isDark) BorderStroke(0.75.dp, colors.accentGoldInk.copy(alpha = 0.65f)) else null
                        ) {
                            IconButton(
                                onClick = { if (clampedQty < maxQty) selectedQty = clampedQty + 1 },
                                enabled = clampedQty < maxQty && liveStock > 0,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("detail_qty_plus")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = strings.pick("Augmenter la quantité", "زيادة الكمية", "Increase quantity"),
                                    tint = colors.accentGoldInk
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PremiumButton(
                        text = "${strings.addToCartBtn} ($clampedQty)",
                        onClick = {
                            if (onAddToCartWithQuantity != null) {
                                onAddToCartWithQuantity(clampedQty)
                            } else {
                                onAddToCart()
                            }
                        },
                        enabled = liveStock > 0,
                        style = PremiumButtonStyle.PRIMARY,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("detail_add_to_cart_btn")
                    )
                    Surface(
                        shape = RoundedCornerShape(tokens.radius.button),
                        color = colors.surfaceBeige,
                        border = BorderStroke(1.dp, colors.accentGoldInk.copy(alpha = 0.45f))
                    ) {
                        IconButton(
                            onClick = onOpenCart,
                            modifier = Modifier
                                .height(54.dp)
                                .width(54.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("detail_go_to_cart_btn")
                        ) {
                            Icon(Icons.Default.ShoppingBag, contentDescription = strings.cartTitle, tint = colors.accentGoldInk)
                        }
                    }
                }
            }
        }

        // Related Products on Nude Satin Pedestals
        if (relatedProducts.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PremiumSectionHeader(
                        eyebrow = strings.pick("CURATION MAISON", "تنسيق الدار", "MAISON CURATION"),
                        title = strings.pick("Produits Associés", "منتجات مشابهة ومكملة", "Related Products"),
                        subtitle = strings.pick(
                            "Complétez votre rituel Beauty Luxury",
                            "أكملي روتين الجمال الفاخر الخاص بك",
                            "Complete your Beauty Luxury ritual"
                        )
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(relatedProducts, key = { "rel_${it.id}" }) { rel ->
                            PremiumCard(
                                onClick = { onOpenRelatedProduct(rel.id) },
                                contentPadding = PaddingValues(10.dp),
                                modifier = Modifier
                                    .width(172.dp)
                                    .testTag("related_product_${rel.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(98.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.surfaceBeige)
                                ) {
                                    Image(
                                        painter = painterResource(id = rel.imageRes),
                                        contentDescription = strings.pick(rel.nameFr, rel.nameAr, rel.nameEn),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Column(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = strings.pick(rel.nameFr, rel.nameAr, rel.nameEn),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.inkPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatDzd(rel.priceDzd, strings.currencySuffix),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accentGoldInk,
                                        fontWeight = FontWeight.Bold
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

@Composable
fun CartCheckoutScreen(
    cartItems: List<CartItemEntity>,
    merchantProducts: List<MerchantProductEntity>,
    orders: List<OrderEntity>,
    selectedWilayaCode: Int,
    selectedCommuneName: String,
    strings: BilingualStrings,
    onUpdateQuantity: (String, Int) -> Unit,
    onPlaceOrder: (Int, String, String, String, Int, Int, Int) -> Unit,
    onPlaceOrderWithPromo: ((Int, String, String, String, Int, Int, Int, Int, String) -> Unit)? = null
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    var orderPlaced by remember { mutableStateOf(false) }
    var deliveryMode by remember { mutableStateOf("DOMICILE") }
    var promoCodeInput by remember { mutableStateOf("") }
    var appliedPromoCode by remember { mutableStateOf("") }
    val wilaya = AlgeriaGeoData.getWilayaByCode(selectedWilayaCode)
    val baseDeliveryFee = if (selectedWilayaCode == 31) 400 else 650
    val deliveryFeeDzd = if (deliveryMode == "STOP_DESK") (baseDeliveryFee - 200).coerceAtLeast(150) else baseDeliveryFee
    val stockMap = remember(merchantProducts) { merchantProducts.associateBy { it.productId } }

    val resolvedLines = remember(cartItems, merchantProducts, strings) {
        cartItems.mapNotNull { item ->
        val mp = stockMap[item.productId]
        val cat = BeautizyCatalog.marketplaceProducts.find { it.id == item.productId }
        when {
            mp != null -> {
                val resId = BeautizyCatalog.resolveDrawable(mp.drawableKey)
                CartResolvedLine(mp.productId, strings.pick(mp.nameFr, mp.nameAr, mp.nameEn), mp.salePriceDzd, resId, item.quantity)
            }
            cat != null -> {
                CartResolvedLine(cat.id, strings.pick(cat.nameFr, cat.nameAr, cat.nameEn), cat.priceDzd, cat.imageRes, item.quantity)
            }
            else -> null
        }
        }
    }
    val subtotalDzd = remember(resolvedLines) { resolvedLines.sumOf { it.unitPriceDzd * it.quantity } }
    val promoDiscountDzd = BeautizyCatalog.evaluatePromoDiscount(appliedPromoCode, subtotalDzd)
    val grandTotalDzd = if (subtotalDzd > 0) (subtotalDzd - promoDiscountDzd + deliveryFeeDzd).coerceAtLeast(0) else 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .padding(16.dp)
            .testTag("cart_checkout_list"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        if (orderPlaced) {
            item {
                PremiumCard(
                    highlighted = true,
                    elevated = true,
                    contentPadding = PaddingValues(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = colors.statusSuccess,
                            modifier = Modifier.size(56.dp)
                        )
                        DemoRecordBadge(label = strings.demoBadge)
                        Text(
                            text = strings.orderSuccessTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.orderSuccessDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.pick(
                                "Mode Démonstration : aucune transaction bancaire ni paiement réel n'a été débité.",
                                "وضع تجريبي: لم يتم إجراء أي دفع حقيقي أو خصم بنكي.",
                                "Demo Mode: no real payment or bank charge has been processed."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.statusWarning,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        if (resolvedLines.isEmpty() && !orderPlaced) {
            item {
                PremiumEmptyState(
                    icon = Icons.Default.ShoppingBag,
                    title = strings.emptyCartTitle,
                    subtitle = strings.emptyCartDesc
                )
            }
        } else if (resolvedLines.isNotEmpty()) {
            items(resolvedLines, key = { it.productId }) { line ->
                val prodId = line.productId
                val prodName = line.name
                val unitPrice = line.unitPriceDzd
                val qty = line.quantity
                PremiumCard(
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cart_line_$prodId")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceBeige)
                        ) {
                            Image(
                                painter = painterResource(id = line.imageRes),
                                contentDescription = prodName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = prodName,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatDzd(unitPrice, strings.currencySuffix)} × $qty",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                            Text(
                                text = formatDzd(unitPrice * qty, strings.currencySuffix),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.accentGoldInk,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(tokens.radius.input),
                                color = colors.surfaceBeige,
                                border = if (colors.isDark) BorderStroke(0.75.dp, colors.borderSubtle) else null
                            ) {
                                IconButton(
                                    onClick = { onUpdateQuantity(prodId, qty - 1) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("cart_minus_$prodId")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = strings.pick("Diminuer la quantité", "تقليل الكمية", "Decrease quantity"),
                                        tint = colors.inkPrimary
                                    )
                                }
                            }
                            Text(
                                text = qty.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(tokens.radius.input),
                                color = colors.accentRoseContainer,
                                border = if (colors.isDark) BorderStroke(0.75.dp, colors.accentGoldInk.copy(alpha = 0.65f)) else null
                            ) {
                                IconButton(
                                    onClick = { onUpdateQuantity(prodId, qty + 1) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("cart_plus_$prodId")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = strings.pick("Augmenter la quantité", "زيادة الكمية", "Increase quantity"),
                                        tint = colors.accentGoldInk
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                PremiumCard(
                    highlighted = true,
                    elevated = true,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.pick("RÉCAPITULATIF MAISON", "ملخص الطلب", "MAISON SUMMARY"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.pick("Sous-total articles", "المجموع الفرعي للمنتجات", "Items Subtotal"),
                                color = colors.inkSecondary
                            )
                            Text(
                                text = formatDzd(subtotalDzd, strings.currencySuffix),
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("cart_subtotal_value")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PremiumFilterChip(
                                selected = deliveryMode == "DOMICILE",
                                label = strings.pick("Domicile", "للمنزل", "Home"),
                                onClick = { deliveryMode = "DOMICILE" },
                                modifier = Modifier.testTag("delivery_mode_domicile")
                            )
                            PremiumFilterChip(
                                selected = deliveryMode == "STOP_DESK",
                                label = strings.pick("Stop-Desk (-200 DA)", "مكتب الاستلام", "Stop-Desk"),
                                onClick = { deliveryMode = "STOP_DESK" },
                                modifier = Modifier.testTag("delivery_mode_stopdesk")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PremiumTextField(
                                value = promoCodeInput,
                                onValueChange = { promoCodeInput = it },
                                label = strings.pick("Code Promo (BEAUTIZY10)", "رمز التخفيض", "Promo Code"),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cart_promo_input")
                            )
                            PremiumButton(
                                text = strings.pick("OK", "تطبيق", "Apply"),
                                style = PremiumButtonStyle.SECONDARY,
                                onClick = { appliedPromoCode = promoCodeInput.trim().uppercase() },
                                modifier = Modifier.testTag("cart_apply_promo_btn")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.deliveryWilayaLabel, color = colors.inkSecondary)
                            Text(
                                text = "${wilaya.codeStr} - ${strings.pick(wilaya.nameFr, wilaya.nameAr, wilaya.nameEn)}",
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.deliveryFeeLabel, color = colors.inkSecondary)
                            Text(
                                formatDzd(deliveryFeeDzd, strings.currencySuffix),
                                color = colors.accentGoldInk,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("cart_delivery_fee_value")
                            )
                        }
                        if (promoDiscountDzd > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${strings.pick("Remise", "تخفيض", "Discount")} ($appliedPromoCode)",
                                    color = colors.statusSuccess
                                )
                                Text(
                                    text = "-${formatDzd(promoDiscountDzd, strings.currencySuffix)}",
                                    color = colors.statusSuccess,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("cart_promo_discount_value")
                                )
                            }
                        }
                        Text(
                            text = strings.pick(
                                "Estimation indicative [DÉMO] — tarif non confirmé",
                                "تقدير استرشادي [تجريبي] — تعريفة غير مؤكدة",
                                "Indicative estimate [DEMO] — unconfirmed rate"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            modifier = Modifier.testTag("cart_delivery_estimate_notice")
                        )
                        HorizontalDivider(
                            thickness = 0.55.dp,
                            color = colors.borderSubtle.copy(alpha = 0.55f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                strings.totalAmountLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatDzd(grandTotalDzd, strings.currencySuffix),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.accentGoldInk,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("cart_grand_total_value")
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceBeige,
                            border = if (colors.isDark) BorderStroke(0.75.dp, colors.borderSubtle) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = colors.accentGoldInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.pick(
                                        "Commande locale de démonstration (DZD) — aucun paiement réel en ligne activé.",
                                        "طلب تجريبي محلي بالدينار الجزائري — لا يوجد دفع إلكتروني فعلي مفعّل.",
                                        "Local demo order (DZD) — no real online payment is charged."
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            }
                        }
                    }
                }
            }

            item {
                PremiumButton(
                    text = strings.placeOrderCodBtn,
                    onClick = {
                        if (onPlaceOrderWithPromo != null) {
                            onPlaceOrderWithPromo(
                                wilaya.code,
                                wilaya.nameFr,
                                wilaya.nameAr,
                                selectedCommuneName,
                                subtotalDzd,
                                deliveryFeeDzd,
                                grandTotalDzd,
                                promoDiscountDzd,
                                deliveryMode
                            )
                        } else {
                            onPlaceOrder(
                                wilaya.code,
                                wilaya.nameFr,
                                wilaya.nameAr,
                                selectedCommuneName,
                                subtotalDzd,
                                deliveryFeeDzd,
                                grandTotalDzd
                            )
                        }
                        orderPlaced = true
                    },
                    style = PremiumButtonStyle.PRIMARY,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("place_cod_order_btn")
                )
            }
        }

        // Couture Customer Order History
        if (orders.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                PremiumSectionHeader(
                    eyebrow = strings.pick("ARCHIVES PRIVÉES", "السجل الخاص", "PRIVATE ARCHIVES"),
                    title = "${strings.myOrdersHistoryTitle} (${orders.size})"
                )
            }
            items(orders, key = { "cust_ord_${it.id}" }) { ord ->
                val statusTone = when (ord.status) {
                    "DELIVERED" -> PremiumBadgeTone.SUCCESS
                    "CANCELLED" -> PremiumBadgeTone.ERROR
                    else -> PremiumBadgeTone.GOLD
                }
                val trackingSteps = listOf(
                    strings.orderPending,
                    strings.orderConfirmed,
                    strings.orderShipped,
                    strings.orderDelivered
                )
                PremiumCard(
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${ord.orderCode} (${ord.source})",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Bold
                        )
                        PremiumBadge(text = ord.status, tone = statusTone)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = ord.itemsSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkPrimary
                    )
                    if (ord.status != "CANCELLED") {
                        Spacer(modifier = Modifier.height(8.dp))
                        CoutureOrderTrackingRibbon(
                            status = ord.status,
                            stepLabels = trackingSteps,
                            modifier = Modifier.testTag("order_tracking_ribbon_${ord.id}")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(
                        thickness = 0.55.dp,
                        color = colors.borderSubtle.copy(alpha = 0.45f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (ord.discountDzd > 0) {
                                "+${ord.loyaltyPointsEarned} pts • -${ord.discountDzd} DA"
                            } else {
                                "+${ord.loyaltyPointsEarned} ${strings.loyaltyPointsLabel}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.statusSuccess,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = formatDzd(ord.totalDzd, strings.currencySuffix),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private data class CartResolvedLine(
    val productId: String,
    val name: String,
    val unitPriceDzd: Int,
    val imageRes: Int,
    val quantity: Int
)
