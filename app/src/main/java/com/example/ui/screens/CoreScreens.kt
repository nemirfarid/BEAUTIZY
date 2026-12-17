package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AlgeriaGeoData
import com.example.data.BeautizyCatalog
import com.example.data.BeautyProduct
import com.example.data.Establishment
import com.example.data.FavoriteEntity
import com.example.data.RoleSecurityManager
import com.example.data.UserPreferencesState
import com.example.ui.components.DemoRecordBadge
import com.example.ui.components.RoleSwitcherBar
import com.example.ui.components.formatDzd
import com.example.ui.factory.DzPaletteRegistry
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.LocalDzRenderTier
import com.example.ui.factory.PremiumBadge
import com.example.ui.factory.PremiumBadgeTone
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.factory.PremiumCard
import com.example.ui.factory.PremiumCategoryTile
import com.example.ui.factory.PremiumEmptyState
import com.example.ui.factory.PremiumEstablishmentCard
import com.example.ui.factory.PremiumFilterChip
import com.example.ui.factory.PremiumGlassSurface
import com.example.ui.factory.PremiumIconButton
import com.example.ui.factory.PremiumProfessionalCard
import com.example.ui.factory.PremiumSearchField
import com.example.ui.factory.PremiumSectionHeader
import com.example.ui.strings.BilingualStrings

/**
 * Core Discovery Screens (Phase 6 ULTRA PREMIUM Visual Transformation):
 * 1. [OnboardingScreen]
 * 2. [HomeScreen]
 * 3. [ExploreScreen]
 * 4. [WilayaCommunePickerScreen]
 *
 * 100% token-driven via [LocalDzDesignTokens] & [LocalDzRenderTier].
 */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    strings: BilingualStrings,
    userPrefs: UserPreferencesState,
    onLanguageChange: (String) -> Unit,
    onSelectWilaya: (Int, String) -> Unit,
    onFinishOnboarding: () -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors
    val velvetDark = DzPaletteRegistry.VelvetNightDark.canvasBackground
    val plumOverlay = DzPaletteRegistry.BeautyLuxuryDark.canvasBackground
    val lightInk = DzPaletteRegistry.VelvetNightDark.inkPrimary
    val goldAccent = DzPaletteRegistry.BeautyLuxuryLight.accentGoldTrim

    var step by remember { mutableIntStateOf(0) }
    val titles = listOf(strings.onboardTitle1, strings.onboardTitle2, strings.onboardTitle3)
    val descriptions = listOf(strings.onboardDesc1, strings.onboardDesc2, strings.onboardDesc3)
    val images = listOf(
        R.drawable.img_hero_salon_oran_1795913052267,
        R.drawable.img_studio_hair_editorial_1796508671115,
        R.drawable.img_studio_spa_ritual_1796508670299
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceBeige,
                        border = BorderStroke(1.dp, colors.accentGoldTrim.copy(alpha = 0.70f))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_app_logo_icon_1795913050078),
                            contentDescription = strings.appName,
                            modifier = Modifier
                                .size(46.dp)
                                .padding(2.dp)
                                .clip(CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "MAISON DE BEAUTÉ • ALGERIA • ORAN 31",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                PremiumBadge(
                    text = tokens.preset.name.replace('_', ' '),
                    tone = PremiumBadgeTone.ROSE
                )
            }

            // Explicit 3-Language Selector (FR / AR / EN) via non-clipping FlowRow
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val langs = listOf("fr" to "Français", "ar" to "العربية", "en" to "English")
                langs.forEach { (code, label) ->
                    val selected = userPrefs.languageCode == code
                    PremiumFilterChip(
                        selected = selected,
                        label = label,
                        onClick = { onLanguageChange(code) },
                        modifier = Modifier.testTag("onboard_lang_$code")
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 14.dp),
            shape = RoundedCornerShape(tokens.radius.sheet),
            color = colors.surfaceCard,
            tonalElevation = if (tier == DzRenderTier.LITE) 0.dp else tokens.elevation.softCard,
            shadowElevation = if (tier == DzRenderTier.LITE) 0.dp else 8.dp,
            border = if (colors.isDark || tier == DzRenderTier.REALISTIC) {
                BorderStroke(0.75.dp, colors.accentGoldTrim.copy(alpha = 0.55f))
            } else null
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = images[step]),
                    contentDescription = titles[step],
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to velvetDark.copy(alpha = 0.14f),
                                    0.46f to plumOverlay.copy(alpha = 0.66f),
                                    1.0f to velvetDark.copy(alpha = 0.95f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(22.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DemoRecordBadge(label = "BEAUTIZY DZ • HAUTE BEAUTÉ")
                        PremiumBadge(
                            text = "${step + 1} / 3",
                            tone = PremiumBadgeTone.GOLD
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = titles[step],
                        style = MaterialTheme.typography.headlineMedium,
                        color = lightInk,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = descriptions[step],
                        style = MaterialTheme.typography.bodyMedium,
                        color = lightInk.copy(alpha = 0.90f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.selectLaunchWilaya,
                        style = MaterialTheme.typography.labelMedium,
                        color = goldAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val quickWilayas = listOf(31, 16, 13, 25, 23, 19, 6)
                        items(quickWilayas) { wCode ->
                            val w = AlgeriaGeoData.getWilayaByCode(wCode)
                            val selected = userPrefs.selectedWilayaCode == wCode
                            PremiumFilterChip(
                                selected = selected,
                                label = "${w.codeStr} - ${strings.pick(w.nameFr, w.nameAr, w.nameEn)}",
                                onClick = {
                                    onSelectWilaya(w.code, w.featuredCommunes.first().code)
                                }
                            )
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(3) { idx ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(6.dp)
                            .width(if (idx == step) 32.dp else 10.dp)
                            .clip(RoundedCornerShape(tokens.radius.pill))
                            .background(
                                if (idx == step) colors.accentLightGold
                                else colors.accentRoseGold.copy(alpha = 0.45f)
                            )
                    )
                }
            }

            if (step < 2) {
                PremiumButton(
                    text = strings.nextBtn,
                    onClick = { step++ },
                    style = PremiumButtonStyle.PRIMARY,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_next_btn")
                )
            } else {
                PremiumButton(
                    text = strings.startExperienceBtn,
                    onClick = onFinishOnboarding,
                    style = PremiumButtonStyle.PRIMARY,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_start_btn")
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    strings: BilingualStrings,
    userPrefs: UserPreferencesState,
    favorites: List<FavoriteEntity>,
    onOpenWilayaPicker: () -> Unit,
    onSearchTriggered: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenEstablishment: (String) -> Unit,
    onOpenProfessional: (String) -> Unit,
    onOpenGallery: (String) -> Unit,
    onToggleFavorite: (String, String) -> Unit,
    onSwitchRole: (String) -> Unit,
    onOpenOnboarding: () -> Unit,
    cartCount: Int = 0,
    onOpenFavorites: () -> Unit = {},
    onOpenCart: () -> Unit = {},
    onOpenProductCategory: (String) -> Unit = {},
    onOpenProductDetail: (String) -> Unit = {},
    onQuickAddProductToCart: (String) -> Unit = {},
    /** Test version with a test server: opens the salons registered there. */
    onOpenServerSalons: (() -> Unit)? = null,
    /** Opens the map of beauty establishments. */
    onOpenBeautyMap: (() -> Unit)? = null
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors
    val velvetDark = DzPaletteRegistry.VelvetNightDark.canvasBackground
    val plumOverlay = DzPaletteRegistry.BeautyLuxuryDark.canvasBackground
    val lightInk = DzPaletteRegistry.VelvetNightDark.inkPrimary
    val goldAccent = DzPaletteRegistry.BeautyLuxuryLight.accentGoldTrim

    val currentWilaya = AlgeriaGeoData.getWilayaByCode(userPrefs.selectedWilayaCode)
    val communes = AlgeriaGeoData.getCommunesForWilaya(userPrefs.selectedWilayaCode, verifiedOnly = false)
    val currentCommune = communes.find { it.code == userPrefs.selectedCommuneCode } ?: communes.first()

    val wilayaEstablishments = BeautizyCatalog.establishments.filter {
        it.wilayaCode == userPrefs.selectedWilayaCode
    }
    val otherEstablishments = BeautizyCatalog.establishments.filter {
        it.wilayaCode != userPrefs.selectedWilayaCode
    }
    val popularProducts = remember { BeautizyCatalog.marketplaceProducts.filter { it.isPopular } }
    val newArrivalProducts = remember {
        BeautizyCatalog.marketplaceProducts.filter { it.isNewArrival }.sortedByDescending { it.createdOrder }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // 1. 4-Space Role Switcher Bar + Compact Haute Couture Utility Bar (Search, Favorites, Cart)
        // Kept compact above the Editorial Cover so both role tabs and utility triggers are immediately reachable.
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Customers only have one space: the workspace switcher shows only to a profile granted several.
                if (RoleSecurityManager.showsWorkspaceSwitcher(userPrefs)) {
                    RoleSwitcherBar(
                        activeRole = userPrefs.activeRole,
                        strings = strings,
                        onRoleSelected = onSwitchRole,
                        visibleRoleCodes = RoleSecurityManager.switchableRoles(userPrefs).map { it.code }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(tokens.radius.pill),
                        color = colors.surfaceBeige,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(tokens.radius.pill))
                            .testTag("home_quick_search_btn")
                            .clickable { onOpenProductCategory("pcat_all") }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = colors.accentGoldInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.pick(
                                    "Rechercher un produit...",
                                    "ابحث عن منتج فاخر...",
                                    "Search luxury beauty..."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(tokens.radius.pill),
                        color = colors.accentRoseContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(tokens.radius.pill))
                            .testTag("home_quick_favorites_btn")
                            .clickable { onOpenFavorites() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = strings.favoritesTitle,
                                tint = colors.accentRoseInk,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "${favorites.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.accentRoseInk,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(tokens.radius.pill),
                        color = colors.accentLightGold,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(tokens.radius.pill))
                            .testTag("home_quick_cart_btn")
                            .clickable { onOpenCart() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingBag,
                                contentDescription = strings.cartTitle,
                                tint = colors.onGoldCta,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "$cartCount",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onGoldCta,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (onOpenBeautyMap != null) {
            item {
                BeautyMapEntryCard(
                    strings = strings,
                    onOpen = onOpenBeautyMap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
        }

        if (onOpenServerSalons != null) {
            item {
                ServerSalonsEntryCard(
                    strings = strings,
                    onOpen = onOpenServerSalons,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
        }

        // 2. Proposition A — Monumental Maison Éditoriale Cover Hero
        item {
            PremiumCard(
                onClick = { onOpenEstablishment("est_oran_vero_akid") },
                elevated = true,
                highlighted = colors.isDark || tier == DzRenderTier.REALISTIC,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_hero_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(304.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_salon_oran_1795913052267),
                        contentDescription = strings.appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to velvetDark.copy(alpha = 0.24f),
                                        0.38f to plumOverlay.copy(alpha = 0.50f),
                                        0.72f to velvetDark.copy(alpha = 0.82f),
                                        1.0f to velvetDark.copy(alpha = 0.96f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopStart)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DemoRecordBadge(label = strings.demoBadge)
                        Surface(
                            shape = RoundedCornerShape(tokens.radius.pill),
                            color = velvetDark.copy(alpha = 0.72f),
                            border = BorderStroke(0.8.dp, goldAccent.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = strings.pick("MAISON ÉDITORIALE • DZ", "الدار التحريرية • الجزائر", "EDITORIAL HOUSE • DZ"),
                                style = MaterialTheme.typography.labelSmall,
                                color = goldAccent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        Text(
                            text = "${strings.greetingPrefix} ${userPrefs.userFullName} • ${userPrefs.loyaltyPoints} pts",
                            style = MaterialTheme.typography.labelLarge,
                            color = goldAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.brandTagline,
                            style = MaterialTheme.typography.headlineMedium,
                            color = lightInk,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PremiumButton(
                                text = strings.bookNowBtn,
                                onClick = { onOpenEstablishment("est_oran_vero_akid") },
                                style = PremiumButtonStyle.PRIMARY,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("hero_book_now_btn")
                            )
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(tokens.radius.pill))
                                    .testTag("hero_gallery_btn")
                                    .clickable { onOpenGallery("est_oran_vero_akid") },
                                shape = RoundedCornerShape(tokens.radius.pill),
                                color = velvetDark.copy(alpha = 0.72f),
                                border = BorderStroke(0.9.dp, goldAccent.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = null,
                                        tint = goldAccent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.tabGallery,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = lightInk,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Sleek Tonal Wilaya & Commune Selector + Search Salons Pill
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PremiumCard(
                    onClick = onOpenWilayaPicker,
                    highlighted = false,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_wilaya_commune_picker_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                modifier = Modifier.size(42.dp),
                                shape = CircleShape,
                                color = colors.accentRoseContainer
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = colors.accentRoseInk,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "${currentWilaya.codeStr} - ${strings.pick(currentWilaya.nameFr, currentWilaya.nameAr, currentWilaya.nameEn)} • ${strings.pick(currentCommune.nameFr, currentCommune.nameAr, currentCommune.nameEn)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.inkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${strings.wilayas58Subtitle} (${AlgeriaGeoData.totalOfficialCommunesCount} APC)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.accentGoldInk,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = strings.locationSelectorTitle,
                            tint = colors.accentGoldInk
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(tokens.radius.pill),
                    color = colors.surfaceBeige,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(tokens.radius.pill))
                        .testTag("home_search_trigger")
                        .clickable { onSearchTriggered("") }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = colors.accentGoldInk
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4. Functional Beauty Luxury Lookbook Banners
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PremiumSectionHeader(
                    eyebrow = strings.pick("ÉDITION STUDIO", "إصدار الاستوديو", "STUDIO EDITION"),
                    title = strings.pick(
                        "Sélections Beauty Luxury",
                        "مختارات الجمال الفاخر",
                        "Beauty Luxury Highlights"
                    ),
                    subtitle = strings.pick(
                        "Offres & éditions de démonstration en DZD",
                        "عروض وإصدارات تجريبية بالدينار الجزائري",
                        "Curated demo editions priced in DZD"
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(BeautizyCatalog.luxuryPromoBanners, key = { it.id }) { banner ->
                        PremiumCard(
                            onClick = {
                                if (banner.targetProductId != null) {
                                    onOpenProductDetail(banner.targetProductId)
                                } else {
                                    onOpenProductCategory(banner.targetCategoryId)
                                }
                            },
                            elevated = true,
                            highlighted = false,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .width(304.dp)
                                .testTag("promo_banner_${banner.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(186.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = banner.imageRes),
                                    contentDescription = strings.pick(banner.titleFr, banner.titleAr, banner.titleEn),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colorStops = arrayOf(
                                                    0.0f to velvetDark.copy(alpha = 0.16f),
                                                    0.45f to plumOverlay.copy(alpha = 0.58f),
                                                    1.0f to velvetDark.copy(alpha = 0.94f)
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(tokens.radius.pill),
                                        color = velvetDark.copy(alpha = 0.74f),
                                        border = BorderStroke(0.8.dp, goldAccent.copy(alpha = 0.70f))
                                    ) {
                                        Text(
                                            text = strings.pick(banner.badgeFr, banner.badgeAr, banner.badgeEn),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = goldAccent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = strings.pick(banner.titleFr, banner.titleAr, banner.titleEn),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = lightInk,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.pick(banner.subtitleFr, banner.subtitleAr, banner.subtitleEn),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = lightInk.copy(alpha = 0.88f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = strings.pick(banner.ctaFr, banner.ctaAr, banner.ctaEn),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = goldAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                tint = goldAccent,
                                                modifier = Modifier.size(14.dp)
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

        // 5. 7 Beauty Luxury Boutique Categories — Sculpted Circular Medallions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PremiumSectionHeader(
                    eyebrow = strings.pick("BOUTIQUE COUTURE", "المتجر الفاخر", "COUTURE BOUTIQUE"),
                    title = strings.pick(
                        "7 Univers Boutique Beauté",
                        "7 فئات الجمال الفاخر",
                        "7 Beauty Luxury Categories"
                    ),
                    actionLabel = strings.seeAllBtn,
                    actionTestTag = "see_all_boutique_categories_btn",
                    onActionClick = { onOpenProductCategory("pcat_all") },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(BeautizyCatalog.sevenBeautyLuxuryCategories, key = { it.id }) { cat ->
                        PremiumCard(
                            onClick = { onOpenProductCategory(cat.id) },
                            elevated = true,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                            modifier = Modifier
                                .width(136.dp)
                                .testTag("home_luxury_cat_${cat.id}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(86.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceBeige)
                                        .padding(3.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = cat.imageRes),
                                        contentDescription = strings.pick(cat.nameFr, cat.nameAr, cat.nameEn),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                Text(
                                    text = strings.pick(cat.nameFr, cat.nameAr, cat.nameEn),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.inkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "◆  ${strings.pick(cat.subtitleFr, cat.subtitleAr, cat.subtitleEn)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentGoldInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Popular Luxury Products Carousel (Nude Satin Pedestal)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PremiumSectionHeader(
                    eyebrow = strings.pick("ICÔNES BEAUTÉ", "الأكثر شهرة", "BEAUTY ICONS"),
                    title = strings.pick("Produits Populaires", "المنتجات الأكثر طلباً", "Popular Products"),
                    actionLabel = strings.seeAllBtn,
                    onActionClick = { onOpenProductCategory("pcat_all") },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(popularProducts, key = { "pop_${it.id}" }) { prod ->
                        HomeCompactLuxuryProductCard(
                            product = prod,
                            strings = strings,
                            isFavorite = favorites.any { it.itemId == prod.id },
                            testTagName = "home_popular_prod_${prod.id}",
                            onOpenProduct = { onOpenProductDetail(prod.id) },
                            onToggleFavorite = { onToggleFavorite(prod.id, "PRODUCT") },
                            onAddToCart = { onQuickAddProductToCart(prod.id) }
                        )
                    }
                }
            }
        }

        // 7. New Arrivals Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PremiumSectionHeader(
                    eyebrow = strings.pick("NOUVELLES ARRIVÉES", "إصدارات جديدة", "NEW EDITION"),
                    title = strings.pick("Nouveautés Boutique", "أحدث الإصدارات", "New Arrivals"),
                    subtitle = strings.pick(
                        "Dernières créations de démonstration ajoutées",
                        "أحدث المنتجات التجريبية المضافة",
                        "Latest demo creations added to the boutique"
                    ),
                    actionLabel = strings.seeAllBtn,
                    onActionClick = { onOpenProductCategory("pcat_all") },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(newArrivalProducts, key = { "new_${it.id}" }) { prod ->
                        HomeCompactLuxuryProductCard(
                            product = prod,
                            strings = strings,
                            isFavorite = favorites.any { it.itemId == prod.id },
                            badgeOverride = strings.pick("NOUVEAU", "جديد", "NEW"),
                            testTagName = "home_new_prod_${prod.id}",
                            onOpenProduct = { onOpenProductDetail(prod.id) },
                            onToggleFavorite = { onToggleFavorite(prod.id, "PRODUCT") },
                            onAddToCart = { onQuickAddProductToCart(prod.id) }
                        )
                    }
                }
            }
        }

        // 8. Beauty Categories (Salons & Services)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PremiumSectionHeader(
                    eyebrow = strings.pick("RITUELS & SOINS", "طقوس العناية", "SALON RITUALS"),
                    title = strings.categoriesTitle,
                    actionLabel = strings.seeAllBtn,
                    actionTestTag = "see_all_categories_btn",
                    onActionClick = { onSearchTriggered("") },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(BeautizyCatalog.beautyCategories, key = { it.id }) { category ->
                        PremiumCategoryTile(
                            category = category,
                            strings = strings,
                            onClick = { onSelectCategory(category.id) }
                        )
                    }
                }
            }
        }

        // 9. Establishments in Selected Wilaya
        item {
            PremiumSectionHeader(
                eyebrow = strings.pick("ADRESSES VÉRIFIÉES", "عناوين مختارة", "CURATED MAISONS"),
                title = "${strings.nearbyEstablishmentsTitle} (${strings.pick(currentWilaya.nameFr, currentWilaya.nameAr, currentWilaya.nameEn)})",
                subtitle = strings.pick(
                    "Sélection d'établissements de démonstration",
                    "صالونات تجريبية مختارة",
                    "Curated demonstration salons"
                ),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        val displayedNearby = if (wilayaEstablishments.isNotEmpty()) wilayaEstablishments else BeautizyCatalog.establishments.take(3)
        items(displayedNearby, key = { it.id }) { est ->
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                EstablishmentWarmLuxeCard(
                    establishment = est,
                    strings = strings,
                    isFavorite = favorites.any { it.itemId == est.id },
                    onCardClick = { onOpenEstablishment(est.id) },
                    onFavoriteToggle = { onToggleFavorite(est.id, "ESTABLISHMENT") }
                )
            }
        }

        // 10. Featured Stylists & Professionals
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PremiumSectionHeader(
                    eyebrow = strings.pick("TALENTS SIGNATURE", "نخبة الخبراء", "MASTER ARTISTS"),
                    title = strings.featuredStylistsTitle,
                    subtitle = strings.pick(
                        "Profils experts de démonstration",
                        "ملفات خبراء تجريبية",
                        "Demonstration beauty specialist profiles"
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(BeautizyCatalog.professionals, key = { it.id }) { pro ->
                        PremiumProfessionalCard(
                            professional = pro,
                            strings = strings,
                            onClick = { onOpenProfessional(pro.id) }
                        )
                    }
                }
            }
        }

        // 11. National Algeria Expansion Establishments
        if (otherEstablishments.isNotEmpty()) {
            item {
                PremiumSectionHeader(
                    eyebrow = strings.pick("ALGÉRIE 58 WILAYAS", "58 ولاية", "NATIONAL SELECTION"),
                    title = strings.nationalEstablishmentsTitle,
                    actionLabel = strings.reopenOnboardingLabel,
                    actionTestTag = "reopen_onboarding_link",
                    onActionClick = onOpenOnboarding,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(otherEstablishments, key = { "nat_${it.id}" }) { est ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EstablishmentWarmLuxeCard(
                        establishment = est,
                        strings = strings,
                        isFavorite = favorites.any { it.itemId == est.id },
                        onCardClick = { onOpenEstablishment(est.id) },
                        onFavoriteToggle = { onToggleFavorite(est.id, "ESTABLISHMENT") }
                    )
                }
            }
        }
    }
}

/**
 * Compact editorial product card for HomeScreen Popular & New Arrivals carousels (Nude Satin pedestal).
 */
@Composable
private fun HomeCompactLuxuryProductCard(
    product: BeautyProduct,
    strings: BilingualStrings,
    isFavorite: Boolean,
    testTagName: String,
    badgeOverride: String? = null,
    onOpenProduct: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val velvetDark = DzPaletteRegistry.VelvetNightDark.canvasBackground
    val lightInk = DzPaletteRegistry.VelvetNightDark.inkPrimary
    val goldTrim = DzPaletteRegistry.BeautyLuxuryLight.accentGoldTrim

    PremiumCard(
        onClick = onOpenProduct,
        elevated = true,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .width(206.dp)
            .testTag(testTagName)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .background(colors.surfaceBeige)
        ) {
            Image(
                painter = painterResource(id = product.imageRes),
                contentDescription = strings.pick(product.nameFr, product.nameAr, product.nameEn),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(velvetDark.copy(alpha = 0.18f), Color.Transparent, velvetDark.copy(alpha = 0.62f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                if (badgeOverride != null) {
                    PremiumBadge(text = badgeOverride, tone = PremiumBadgeTone.GOLD)
                } else {
                    DemoRecordBadge(label = strings.demoBadge)
                }
                PremiumIconButton(
                    icon = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = strings.favoritesTitle,
                    onClick = onToggleFavorite,
                    tint = if (isFavorite) goldTrim else lightInk,
                    containerColor = velvetDark.copy(alpha = 0.68f),
                    borderColor = goldTrim.copy(alpha = 0.45f),
                    iconSize = 16.dp
                )
            }
            Text(
                text = product.volumeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = lightInk,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = strings.pick(product.brandFr, product.brandAr, product.brandEn).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentRoseInk,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = strings.pick(product.nameFr, product.nameAr, product.nameEn),
                style = MaterialTheme.typography.titleSmall,
                color = colors.inkPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(
                thickness = 0.55.dp,
                color = colors.borderSubtle.copy(alpha = 0.45f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatDzd(product.priceDzd, strings.currencySuffix),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Surface(
                    shape = CircleShape,
                    color = colors.accentLightGold
                ) {
                    IconButton(
                        onClick = onAddToCart,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddShoppingCart,
                            contentDescription = strings.addToCartBtn,
                            tint = colors.onGoldCta,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Preserved wrapper delegating directly to [PremiumEstablishmentCard] so every caller
 * automatically inherits the Phase 3 luxury design system & render tier adaptation.
 */
@Composable
fun EstablishmentWarmLuxeCard(
    establishment: Establishment,
    strings: BilingualStrings,
    isFavorite: Boolean,
    onCardClick: () -> Unit,
    onFavoriteToggle: () -> Unit
) {
    PremiumEstablishmentCard(
        establishment = establishment,
        strings = strings,
        isFavorite = isFavorite,
        onOpen = onCardClick,
        onToggleFavorite = onFavoriteToggle
    )
}

@Composable
fun ExploreScreen(
    strings: BilingualStrings,
    searchQuery: String,
    selectedCategoryId: String?,
    favorites: List<FavoriteEntity>,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onOpenEstablishment: (String) -> Unit,
    onToggleFavorite: (String, String) -> Unit,
    onOpenWilayaPicker: () -> Unit,
    selectedWilayaCode: Int = 31
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    var filterByWilayaCode by remember { mutableStateOf<Int?>(null) }

    val filteredEstablishments = BeautizyCatalog.establishments.filter { est ->
        val matchesCategory = selectedCategoryId == null || est.categoryIds.contains(selectedCategoryId)
        val matchesWilaya = filterByWilayaCode == null || est.wilayaCode == filterByWilayaCode
        val q = searchQuery.trim().lowercase()
        val wilayaObj = AlgeriaGeoData.getWilayaByCode(est.wilayaCode)
        val matchesQuery = q.isEmpty() ||
            est.nameFr.lowercase().contains(q) ||
            est.nameAr.contains(q) ||
            est.nameEn.lowercase().contains(q) ||
            est.taglineFr.lowercase().contains(q) ||
            est.taglineAr.contains(q) ||
            est.taglineEn.lowercase().contains(q) ||
            est.communeNameFr.lowercase().contains(q) ||
            est.communeNameAr.contains(q) ||
            wilayaObj.nameFr.lowercase().contains(q) ||
            wilayaObj.nameAr.contains(q) ||
            wilayaObj.codeStr.contains(q)
        matchesCategory && matchesWilaya && matchesQuery
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .imePadding()
            .padding(top = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PremiumSearchField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = strings.searchPlaceholder,
                modifier = Modifier
                    .weight(1f)
                    .testTag("explore_search_input")
            )
            Surface(
                shape = CircleShape,
                color = colors.surfaceBeige
            ) {
                IconButton(
                    onClick = onOpenWilayaPicker,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = strings.locationSelectorTitle,
                        tint = colors.accentGoldInk
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Territorial Wilaya Filter Row (58 Wilayas / Oran 31 Priority) — edge-to-edge scroll
        val featuredWilayaFilters = listOf(null, 31, 16, 25, 23, selectedWilayaCode).distinct()
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(featuredWilayaFilters) { wCode ->
                val isSelected = filterByWilayaCode == wCode
                val label = if (wCode == null) {
                    strings.pick("58 Wilayas", "58 ولاية", "All 58 Wilayas")
                } else {
                    val w = AlgeriaGeoData.getWilayaByCode(wCode)
                    "${w.codeStr} - ${strings.pick(w.nameFr, w.nameAr, w.nameEn)}"
                }
                PremiumFilterChip(
                    selected = isSelected,
                    label = label,
                    onClick = { filterByWilayaCode = if (filterByWilayaCode == wCode) null else wCode }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                PremiumFilterChip(
                    selected = selectedCategoryId == null,
                    label = strings.filterAll,
                    onClick = { onSelectCategory(null) }
                )
            }
            items(BeautizyCatalog.beautyCategories, key = { it.id }) { cat ->
                PremiumFilterChip(
                    selected = selectedCategoryId == cat.id,
                    label = strings.pick(cat.nameFr, cat.nameAr, cat.nameEn),
                    onClick = {
                        onSelectCategory(if (selectedCategoryId == cat.id) null else cat.id)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val useTwoColumns = maxWidth >= 600.dp
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("explore_results_list"),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp)
            ) {
                if (filteredEstablishments.isEmpty()) {
                    item {
                        PremiumEmptyState(
                            icon = Icons.Default.Search,
                            title = strings.pick(
                                "Aucun établissement trouvé pour ce filtre territorial.",
                                "لم يتم العثور على صالون مطابق لهذا البحث.",
                                "No establishment matches this territorial filter."
                            ),
                            subtitle = strings.pick(
                                "Essayez une autre wilaya ou réinitialisez la catégorie.",
                                "جرب ولاية أخرى أو أعد ضبط الفئة.",
                                "Try another wilaya or reset the category filter."
                            ),
                            actionLabel = strings.filterAll,
                            onActionClick = {
                                filterByWilayaCode = null
                                onSelectCategory(null)
                                onSearchQueryChange("")
                            }
                        )
                    }
                } else if (useTwoColumns) {
                    val rows = filteredEstablishments.chunked(2)
                    items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowEsts ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            rowEsts.forEach { est ->
                                Box(modifier = Modifier.weight(1f)) {
                                    EstablishmentWarmLuxeCard(
                                        establishment = est,
                                        strings = strings,
                                        isFavorite = favorites.any { it.itemId == est.id },
                                        onCardClick = { onOpenEstablishment(est.id) },
                                        onFavoriteToggle = { onToggleFavorite(est.id, "ESTABLISHMENT") }
                                    )
                                }
                            }
                            if (rowEsts.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(filteredEstablishments, key = { it.id }) { est ->
                        EstablishmentWarmLuxeCard(
                            establishment = est,
                            strings = strings,
                            isFavorite = favorites.any { it.itemId == est.id },
                            onCardClick = { onOpenEstablishment(est.id) },
                            onFavoriteToggle = { onToggleFavorite(est.id, "ESTABLISHMENT") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WilayaCommunePickerScreen(
    strings: BilingualStrings,
    currentWilayaCode: Int,
    currentCommuneCode: String,
    onConfirmSelection: (Int, String) -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    var selectedWilaya by remember { mutableIntStateOf(currentWilayaCode) }
    var selectedCommune by remember { mutableStateOf(currentCommuneCode) }
    var wilayaQuery by remember { mutableStateOf("") }
    var communeQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("VERIFIED") }

    val filteredWilayas = AlgeriaGeoData.allWilayas.filter { w ->
        val q = wilayaQuery.trim().lowercase()
        q.isEmpty() || w.codeStr.contains(q) || w.nameFr.lowercase().contains(q) || w.nameAr.contains(q) || w.nameEn.lowercase().contains(q)
    }
    val allCommunesForWilaya = AlgeriaGeoData.getCommunesForWilaya(
        wilayaCode = selectedWilaya,
        verifiedOnly = filterMode == "VERIFIED"
    )
    val stateFilteredCommunes = when (filterMode) {
        "VERIFIED" -> allCommunesForWilaya.filter { it.isVerifiedOfficial }
        "UNVERIFIED" -> allCommunesForWilaya.filter { !it.isVerifiedOfficial }
        else -> allCommunesForWilaya
    }
    val filteredCommunes = stateFilteredCommunes.filter { c ->
        val q = communeQuery.trim().lowercase()
        q.isEmpty() || c.code.contains(q) || c.nameFr.lowercase().contains(q) || c.nameAr.contains(q) || c.nameEn.lowercase().contains(q)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .imePadding()
            .padding(16.dp)
    ) {
        PremiumCard(
            highlighted = true,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.wilayas58Subtitle} (${AlgeriaGeoData.totalVerifiedEmbeddedCommunes} ${strings.verifiedOfficialTag})",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.Bold
                    )
                    val activeW = AlgeriaGeoData.getWilayaByCode(selectedWilaya)
                    Text(
                        text = "${activeW.codeStr} - ${strings.pick(activeW.nameFr, activeW.nameAr, activeW.nameEn)} (${activeW.verifiedCommunesCount}/${activeW.totalOfficialCommunes} ${strings.officialCommunesCountLabel})",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkPrimary
                    )
                    Text(
                        text = "${AlgeriaGeoData.OFFICIAL_SOURCE_REF} • ${AlgeriaGeoData.VERIFICATION_DATE}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                PremiumButton(
                    text = strings.confirmLocationBtn,
                    onClick = { onConfirmSelection(selectedWilaya, selectedCommune) },
                    style = PremiumButtonStyle.PRIMARY,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("confirm_wilaya_commune_btn")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Verified vs Unverified/Missing vs Full 1,541 APC Registry Transparency Filter
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                PremiumFilterChip(
                    selected = filterMode == "VERIFIED",
                    label = strings.filterVerifiedCommunesOnly,
                    onClick = { filterMode = "VERIFIED" },
                    modifier = Modifier.testTag("communes_verified_only_chip")
                )
            }
            item {
                PremiumFilterChip(
                    selected = filterMode == "ALL",
                    label = strings.filterAllRegistryCommunes,
                    onClick = { filterMode = "ALL" },
                    modifier = Modifier.testTag("communes_all_registry_chip")
                )
            }
            item {
                PremiumFilterChip(
                    selected = filterMode == "UNVERIFIED",
                    label = strings.pick("Non vérifiées / Manquantes", "غير موثقة / ناقصة", "Unverified / Missing"),
                    onClick = { filterMode = "UNVERIFIED" },
                    modifier = Modifier.testTag("communes_unverified_only_chip")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left Pane: 58 Wilayas
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.chooseWilayaTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                PremiumSearchField(
                    value = wilayaQuery,
                    onValueChange = { wilayaQuery = it },
                    placeholder = strings.searchWilayaHint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wilaya_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredWilayas, key = { it.code }) { wilaya ->
                        val isSelected = wilaya.code == selectedWilaya
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .testTag("wilaya_item_${wilaya.code}")
                                .clickable {
                                    selectedWilaya = wilaya.code
                                    selectedCommune = AlgeriaGeoData
                                        .getCommunesForWilaya(wilaya.code, verifiedOnly = true)
                                        .first()
                                        .code
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) colors.accentLightGold else colors.surfaceBeige,
                            border = if (isSelected) BorderStroke(1.dp, colors.accentGoldTrim) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${wilaya.codeStr} • ${strings.pick(wilaya.nameFr, wilaya.nameAr, wilaya.nameEn)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) colors.onGoldCta else colors.inkPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${wilaya.verifiedCommunesCount}/${wilaya.totalOfficialCommunes}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) colors.onGoldCta else colors.accentGoldInk,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Right Pane: Communes of the Selected Wilaya
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.chooseCommuneTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                PremiumSearchField(
                    value = communeQuery,
                    onValueChange = { communeQuery = it },
                    placeholder = strings.searchCommuneHint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("commune_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredCommunes, key = { it.code }) { commune ->
                        val isSelected = commune.code == selectedCommune
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .testTag("commune_item_${commune.code}")
                                .clickable { selectedCommune = commune.code },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) colors.accentRoseContainer.copy(alpha = 0.65f) else colors.surfaceBeige,
                            border = if (isSelected) BorderStroke(1.dp, colors.accentGoldTrim) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.pick(commune.nameFr, commune.nameAr, commune.nameEn),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkPrimary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Text(
                                        text = if (commune.isVerifiedOfficial) {
                                            listOfNotNull(
                                                strings.verifiedOfficialTag,
                                                commune.postalCode.takeIf { it.isNotBlank() }?.let { "CP $it" },
                                                commune.verifiedDate
                                            ).joinToString(" • ")
                                        } else {
                                            "${strings.pendingRegistryTag} • ${commune.verificationState.name}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (commune.isVerifiedOfficial) colors.statusSuccess else colors.statusWarning
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = colors.accentGoldInk,
                                        modifier = Modifier.size(18.dp)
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
