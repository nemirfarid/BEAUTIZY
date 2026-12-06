package com.example.ui.factory

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BeautyCategory
import com.example.data.BeautyProduct
import com.example.data.Establishment
import com.example.data.ProfessionalProfile
import com.example.ui.components.DemoRecordBadge
import com.example.ui.components.RatingPill
import com.example.ui.components.formatDzd
import com.example.ui.strings.BilingualStrings

/**
 * DZ PREMIUM UI FACTORY V1 — Phase 6 Ultra-Premium Domain Cards & Navigation.
 *
 * Replaces generic Material 3 navigation & card patterns with editorial cosmetic luxury craft:
 * - [PremiumBottomNavigation] (custom satin bar with champagne top accent, animated pill indicator, strict WindowInsets.navigationBars)
 * - [PremiumCategoryTile] (editorial portrait card with Plum Velvet scrim & champagne trim)
 * - [PremiumEstablishmentCard] (flagship maison showcase card)
 * - [PremiumProfessionalCard] (couture beauty specialist card)
 * - [PremiumProductCard] (high-end cosmetic boutique card with framed packshot & direct add-to-cart)
 */

data class PremiumNavItem<T>(
    val key: T,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val badgeCount: Int = 0
)

/**
 * 14. PremiumBottomNavigation — Phase 7 Floating Luxury Satin Dock (respects WindowInsets.navigationBars).
 */
@Composable
fun <T> PremiumBottomNavigation(
    items: List<PremiumNavItem<T>>,
    selectedKey: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors

    val dockContainerColor = when (tier) {
        DzRenderTier.LITE -> colors.surfaceCard
        DzRenderTier.BALANCED -> colors.surfaceElevated
        DzRenderTier.REALISTIC -> colors.surfaceElevated.copy(alpha = 0.96f)
    }
    val dockShape = RoundedCornerShape(26.dp)
    val dockBorder = if (colors.isDark || tier == DzRenderTier.REALISTIC) {
        BorderStroke(
            width = 0.65.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    colors.borderSubtle.copy(alpha = 0.45f),
                    colors.accentGoldTrim.copy(alpha = 0.55f),
                    colors.borderSubtle.copy(alpha = 0.45f)
                )
            )
        )
    } else null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .windowInsetsPadding(
                WindowInsets.navigationBars.union(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                )
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = dockShape,
            color = dockContainerColor,
            border = dockBorder,
            shadowElevation = when (tier) {
                DzRenderTier.LITE -> 1.dp
                DzRenderTier.BALANCED -> 8.dp
                DzRenderTier.REALISTIC -> 14.dp
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .dzRealisticSpecularSheen(colors = colors, tier = tier)
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = item.key == selectedKey
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) colors.accentLightGold else Color.Transparent,
                        animationSpec = tween(if (tier == DzRenderTier.LITE) 0 else tokens.motion.transitionDurationMs),
                        label = "dz_nav_pill"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) colors.onGoldCta else colors.inkSecondary,
                        animationSpec = tween(if (tier == DzRenderTier.LITE) 0 else tokens.motion.transitionDurationMs),
                        label = "dz_nav_icon"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) colors.accentGoldInk else colors.inkSecondary,
                        animationSpec = tween(if (tier == DzRenderTier.LITE) 0 else tokens.motion.transitionDurationMs),
                        label = "dz_nav_label"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .testTag(item.testTag)
                            .clickable { onSelect(item.key) }
                            .padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(50.dp)
                                .height(29.dp)
                                .clip(RoundedCornerShape(tokens.radius.pill))
                                .background(pillBg),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.badgeCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge(
                                            containerColor = colors.accentRoseInk,
                                            contentColor = colors.surfaceElevated
                                        ) {
                                            Text(
                                                text = item.badgeCount.toString(),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                        tint = iconTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = iconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = labelColor,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * 14B. PremiumNavigationRail — Canonical adaptive side navigation rail for Medium / Expanded (>= 600.dp) screens.
 * Shares [PremiumNavItem] & exact [testTag] conventions with [PremiumBottomNavigation].
 */
@Composable
fun <T> PremiumNavigationRail(
    items: List<PremiumNavItem<T>>,
    selectedKey: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors

    val railContainerColor = when (tier) {
        DzRenderTier.LITE -> colors.surfaceCard
        DzRenderTier.BALANCED -> colors.surfaceElevated
        DzRenderTier.REALISTIC -> colors.surfaceElevated.copy(alpha = 0.96f)
    }

    Surface(
        modifier = modifier
            .width(92.dp)
            .fillMaxHeight()
            .testTag("premium_navigation_rail"),
        color = railContainerColor,
        border = BorderStroke(0.65.dp, colors.borderSubtle.copy(alpha = 0.55f)),
        shadowElevation = if (tier == DzRenderTier.LITE) 0.dp else 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.statusBars.union(WindowInsets.navigationBars)
                        .only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colors.surfaceBeige,
                border = BorderStroke(1.dp, colors.accentGoldTrim.copy(alpha = 0.70f)),
                modifier = Modifier.size(46.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_logo_icon_1795913050078),
                    contentDescription = "BEAUTIZY DZ",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                        .clip(CircleShape)
                )
            }
            Text(
                text = "DZ",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentGoldInk,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider(
                thickness = 0.55.dp,
                color = colors.borderSubtle.copy(alpha = 0.45f),
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            items.forEach { item ->
                val selected = item.key == selectedKey
                val pillBg by animateColorAsState(
                    targetValue = if (selected) colors.accentLightGold else Color.Transparent,
                    animationSpec = tween(if (tier == DzRenderTier.LITE) 0 else tokens.motion.transitionDurationMs),
                    label = "dz_rail_pill"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) colors.onGoldCta else colors.inkSecondary,
                    animationSpec = tween(if (tier == DzRenderTier.LITE) 0 else tokens.motion.transitionDurationMs),
                    label = "dz_rail_icon"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (selected) colors.accentGoldInk else colors.inkSecondary,
                    animationSpec = tween(if (tier == DzRenderTier.LITE) 0 else tokens.motion.transitionDurationMs),
                    label = "dz_rail_label"
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(18.dp))
                        .testTag(item.testTag)
                        .clickable { onSelect(item.key) }
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(tokens.radius.pill))
                            .background(pillBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (item.badgeCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = colors.accentRoseInk,
                                        contentColor = colors.surfaceElevated
                                    ) {
                                        Text(
                                            text = item.badgeCount.toString(),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = iconTint,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = iconTint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * 15. PremiumCategoryTile — Phase 7 borderless editorial category portrait with Velvet Night scrim.
 */
@Composable
fun PremiumCategoryTile(
    category: BeautyCategory,
    strings: BilingualStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors
    val scrimPlum = DzPaletteRegistry.VelvetNightDark.canvasBackground
    val overlayInk = DzPaletteRegistry.VelvetNightDark.inkPrimary

    PremiumCard(
        onClick = onClick,
        elevated = selected,
        highlighted = selected,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .width(158.dp)
            .testTag("category_card_${category.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
        ) {
            Image(
                painter = painterResource(id = category.imageRes),
                contentDescription = strings.pick(category.nameFr, category.nameAr, category.nameEn),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.45f to scrimPlum.copy(alpha = 0.22f),
                                1.0f to scrimPlum.copy(alpha = if (tier == DzRenderTier.LITE) 0.72f else 0.90f)
                            )
                        )
                    )
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colors.accentGoldTrim)
                        .border(1.5.dp, overlayInk, CircleShape)
                )
            }
            Text(
                text = strings.pick(category.nameFr, category.nameAr, category.nameEn),
                style = MaterialTheme.typography.titleSmall,
                color = overlayInk,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (selected) colors.accentRoseContainer.copy(alpha = 0.45f) else colors.surfaceCard)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.pick(category.subtitleFr, category.subtitleAr, category.subtitleEn),
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.accentRoseInk else colors.accentGoldTrim)
            )
        }
    }
}

/**
 * 16. PremiumEstablishmentCard — Flagship beauty maison showcase card with Velvet editorial chiaroscuro.
 */
@Composable
fun PremiumEstablishmentCard(
    establishment: Establishment,
    strings: BilingualStrings,
    isFavorite: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val scrimPlum = DzPaletteRegistry.VelvetNightDark.canvasBackground
    val overlayInk = DzPaletteRegistry.VelvetNightDark.inkPrimary
    val goldTrim = DzPaletteRegistry.BeautyLuxuryLight.accentGoldTrim

    PremiumCard(
        onClick = onOpen,
        elevated = true,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("establishment_card_${establishment.id}")
    ) {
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
                                0.0f to scrimPlum.copy(alpha = 0.22f),
                                0.42f to Color.Transparent,
                                0.72f to scrimPlum.copy(alpha = 0.62f),
                                1.0f to scrimPlum.copy(alpha = 0.92f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                DemoRecordBadge(label = strings.demoBadge)
                PremiumIconButton(
                    icon = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (isFavorite) {
                        strings.pick("Retirer des favoris", "إزالة من المفضلة", "Remove favorite")
                    } else {
                        strings.pick("Ajouter aux favoris", "إضافة إلى المفضلة", "Add favorite")
                    },
                    onClick = onToggleFavorite,
                    tint = if (isFavorite) goldTrim else overlayInk,
                    containerColor = scrimPlum.copy(alpha = 0.66f),
                    borderColor = goldTrim.copy(alpha = 0.45f),
                    modifier = Modifier.testTag("fav_btn_${establishment.id}")
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.pick(establishment.nameFr, establishment.nameAr, establishment.nameEn),
                        style = MaterialTheme.typography.titleLarge,
                        color = overlayInk,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = strings.pick(establishment.taglineFr, establishment.taglineAr, establishment.taglineEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = overlayInk.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                RatingPill(
                    rating = establishment.rating,
                    reviewCount = establishment.reviewCount,
                    demoLabel = strings.demoBadge
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceCard)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = colors.accentRoseInk,
                    modifier = Modifier.size(16.dp)
                )
                val approxDistance = strings.pick(
                    "env. ${establishment.distanceKm} km",
                    "≈ ${establishment.distanceKm} كم",
                    "~${establishment.distanceKm} km"
                )
                Text(
                    text = "${strings.pick(establishment.communeNameFr, establishment.communeNameAr, establishment.communeNameEn)} • $approxDistance",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(tokens.radius.pill),
                color = colors.surfaceBeige
            ) {
                Text(
                    text = "${strings.startingFromLabel} ${formatDzd(establishment.startingPriceDzd, strings.currencySuffix)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * 17. PremiumProfessionalCard — Luxury beauty specialist portrait card.
 */
@Composable
fun PremiumProfessionalCard(
    professional: ProfessionalProfile,
    strings: BilingualStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "pro_card_${professional.id}"
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    PremiumCard(
        onClick = onClick,
        elevated = true,
        contentPadding = PaddingValues(15.dp),
        modifier = modifier
            .width(236.dp)
            .testTag(testTagName)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PremiumAvatar(
                painter = painterResource(id = professional.imageRes),
                contentDescription = strings.pick(professional.nameFr, professional.nameAr, professional.nameEn),
                size = 56.dp,
                highlighted = true
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.pick(professional.nameFr, professional.nameAr, professional.nameEn),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.pick(professional.titleFr, professional.titleAr, professional.titleEn),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accentRoseInk,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(
            thickness = 0.55.dp,
            color = colors.borderSubtle.copy(alpha = 0.45f)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PremiumBadge(
                text = "${professional.experienceYears} ${strings.proExperienceLabel}",
                tone = PremiumBadgeTone.ROSE
            )
            Surface(
                shape = RoundedCornerShape(tokens.radius.pill),
                color = colors.surfaceBeige
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = colors.accentGoldInk,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${professional.rating} · ${strings.demoBadge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * 18. PremiumProductCard — Phase 7 luxury cosmetic boutique card with borderless Nude Satin pedestal.
 */
@Composable
fun PremiumProductCard(
    product: BeautyProduct,
    strings: BilingualStrings,
    isFavorite: Boolean,
    onOpenProduct: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val scrimPlum = DzPaletteRegistry.VelvetNightDark.canvasBackground
    val overlayInk = DzPaletteRegistry.VelvetNightDark.inkPrimary

    PremiumCard(
        onClick = onOpenProduct,
        elevated = true,
        contentPadding = PaddingValues(15.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Borderless Nude Satin Studio Pedestal
            Box(
                modifier = Modifier
                    .size(102.dp)
                    .clip(RoundedCornerShape(18.dp))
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
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(32.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, scrimPlum.copy(alpha = 0.68f))
                            )
                        )
                )
                Text(
                    text = product.volumeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = overlayInk,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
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
                        Text(
                            text = strings.pick(product.brandFr, product.brandAr, product.brandEn).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentRoseInk,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (product.isDemoRecord) {
                            DemoRecordBadge(label = strings.demoBadge)
                        }
                    }
                    PremiumIconButton(
                        icon = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) {
                            strings.pick("Retirer des favoris", "إزالة من المفضلة", "Remove favorite")
                        } else {
                            strings.pick("Ajouter aux favoris", "إضافة إلى المفضلة", "Add favorite")
                        },
                        onClick = onToggleFavorite,
                        tint = if (isFavorite) colors.accentGoldInk else colors.inkSecondary,
                        containerColor = colors.surfaceBeige,
                        borderColor = Color.Transparent,
                        iconSize = 17.dp
                    )
                }

                Text(
                    text = strings.pick(product.nameFr, product.nameAr, product.nameEn),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = strings.pick(product.originFr, product.originAr, product.originEn),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(
            thickness = 0.55.dp,
            color = colors.borderSubtle.copy(alpha = 0.45f)
        )
        Spacer(modifier = Modifier.height(11.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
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
                    text = formatDzd(product.priceDzd, strings.currencySuffix),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = if (product.stockCount > 0) {
                        "${strings.inStockLabel}: ${product.stockCount}"
                    } else {
                        strings.outOfStockLabel
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (product.stockCount > 0) colors.statusSuccess else colors.statusError,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PremiumButton(
                text = strings.addToCartBtn,
                onClick = onAddToCart,
                enabled = product.stockCount > 0,
                leadingIcon = Icons.Filled.AddShoppingCart,
                contentPadding = PaddingValues(horizontal = 15.dp, vertical = 10.dp),
                modifier = Modifier.testTag("add_to_cart_btn_${product.id}")
            )
        }
    }
}
