package com.example.ui.factory

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DzUiPreferencesState
import com.example.ui.strings.BilingualStrings

/**
 * DZ PREMIUM UI FACTORY V1 — Phase 2C (Interactive PREMIUM Settings Section).
 *
 * Provides live theme preset switching (WARM_LUXE / BEAUTY_LUXURY),
 * adaptive render tier selection (LITE / BALANCED / REALISTIC),
 * explicit display of the automatically detected device tier (never REALISTIC),
 * and one-tap reset to automatic detection.
 *
 * 100% token-driven via [LocalDzDesignTokens] (zero hardcoded hex strings),
 * full French / Arabic (RTL) / English (LTR) support, >= 48.dp touch targets.
 */
@Composable
fun DzPremiumSettingsSection(
    dzUiPrefs: DzUiPreferencesState,
    detectedAutoTier: DzRenderTier,
    isDarkTheme: Boolean,
    strings: BilingualStrings,
    onSelectThemePreset: (DzThemePreset) -> Unit,
    onSelectRenderTier: (DzRenderTier) -> Unit,
    onResetRenderTierAuto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val radius = tokens.radius
    val durationMs = tokens.motion.transitionDurationMs

    val tier = LocalDzRenderTier.current
    val studioBrush = rememberTierSurfaceBrush(elevated = true)
    val studioElevation = tierCardElevation(elevated = true)
    val cardBorder by animateColorAsState(
        targetValue = colors.accentGoldTrim.copy(alpha = if (tier == DzRenderTier.REALISTIC) 0.55f else 0.25f),
        animationSpec = tween(durationMillis = durationMs),
        label = "dz_settings_card_border"
    )

    val safeAutoTier = if (detectedAutoTier == DzRenderTier.REALISTIC) {
        DzRenderTier.BALANCED
    } else {
        detectedAutoTier
    }
    // Customer-facing names for the display levels (technical keys stay internal).
    val tierLabel: (DzRenderTier) -> String = { option ->
        when (option) {
            DzRenderTier.LITE -> strings.pick("Léger", "خفيف", "Light")
            DzRenderTier.BALANCED -> strings.pick("Équilibré", "متوازن", "Balanced")
            DzRenderTier.REALISTIC -> strings.pick("Haute qualité", "جودة عالية", "High quality")
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dz_premium_settings_section"),
        shape = RoundedCornerShape(radius.card),
        color = colors.surfaceCard,
        tonalElevation = studioElevation,
        shadowElevation = if (tier == DzRenderTier.LITE) 0.dp else studioElevation,
        border = if (tier == DzRenderTier.LITE) BorderStroke(0.75.dp, colors.borderSubtle) else BorderStroke(0.6.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(studioBrush)
                .padding(tokens.spacing.md),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.md)
        ) {
            // Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(radius.input))
                            .background(
                                Brush.linearGradient(
                                    listOf(colors.accentRoseContainer, colors.surfaceBeige)
                                )
                            )
                            .border(0.75.dp, colors.accentGoldTrim.copy(alpha = 0.55f), RoundedCornerShape(radius.input)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = strings.pick(
                                "Apparence de l'application",
                                "مظهر التطبيق",
                                "App appearance"
                            ),
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.pick(
                                "Apparence de l'application",
                                "مظهر التطبيق",
                                "App appearance"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.pick(
                                "Choisissez vos couleurs et la fluidité de l'affichage",
                                "اختاري الألوان وسلاسة العرض",
                                "Choose your colours and how smooth the display is"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            // 1. Theme Preset Selection (BEAUTY_LUXURY / WARM_LUXE / VELVET_NIGHT)
            Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.xs)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = null,
                        tint = colors.accentGoldInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.pick(
                            "Identité visuelle (3 Univers)",
                            "الهوية البصرية (3 عوالم)",
                            "Visual Identity (3 Universes)"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                val beautyLuxuryPreview = DzPaletteRegistry.resolve(DzThemePreset.BEAUTY_LUXURY, isDarkTheme).colors
                val warmLuxePreview = DzPaletteRegistry.resolve(DzThemePreset.WARM_LUXE, isDarkTheme).colors
                val velvetNightPreview = DzPaletteRegistry.resolve(DzThemePreset.VELVET_NIGHT, true).colors

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
                ) {
                    DzThemePresetOptionCard(
                        title = strings.pick(
                            "Beauty Luxury — Maison Éditoriale",
                            "بيوتي لوكسري — دار التحرير",
                            "Beauty Luxury — Editorial House"
                        ),
                        subtitle = strings.pick(
                            "Ivoire Perlé, Satin Nude, Prune & Or Champagne",
                            "عاجي لؤلؤي، ساتان نود، برقوقي وذهب شمبانيا",
                            "Ivory Pearl, Nude Satin, Deep Plum & Champagne Gold"
                        ),
                        swatchColors = listOf(
                            beautyLuxuryPreview.canvasBackground,
                            beautyLuxuryPreview.surfaceBeige,
                            beautyLuxuryPreview.accentLightGold,
                            beautyLuxuryPreview.accentGoldTrim
                        ),
                        selected = dzUiPrefs.themePreset == DzThemePreset.BEAUTY_LUXURY,
                        tokens = tokens,
                        testTagName = "dz_theme_preset_beauty_luxury",
                        onClick = { onSelectThemePreset(DzThemePreset.BEAUTY_LUXURY) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    DzThemePresetOptionCard(
                        title = strings.pick(
                            "Warm Luxe — Atelier Spa Couture",
                            "وارم لوكس — أتيليه سبا",
                            "Warm Luxe — Spa Couture Atelier"
                        ),
                        subtitle = strings.pick(
                            "Albâtre, Taupe chaud, Pêche douce & Espresso",
                            "مرمر دافئ، تاوب، خوخي ناعم وإسبريسو",
                            "Alabaster, Warm Taupe, Soft Peach & Espresso"
                        ),
                        swatchColors = listOf(
                            warmLuxePreview.canvasBackground,
                            warmLuxePreview.accentPeachSilk,
                            warmLuxePreview.accentTaupe,
                            warmLuxePreview.accentLightGold
                        ),
                        selected = dzUiPrefs.themePreset == DzThemePreset.WARM_LUXE,
                        tokens = tokens,
                        testTagName = "dz_theme_preset_warm_luxe",
                        onClick = { onSelectThemePreset(DzThemePreset.WARM_LUXE) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    DzThemePresetOptionCard(
                        title = strings.pick(
                            "Velvet Night — Nuit de Velours",
                            "فيلفيت نايت — ليلة مخملية",
                            "Velvet Night — Noir & Burgundy"
                        ),
                        subtitle = strings.pick(
                            "Prune profonde, Bordeaux velouté & Or lumineux",
                            "برقوقي داكن، عنابي مخملي وذهب لامع",
                            "Deep Plum, Velvet Burgundy & Luminous Gold"
                        ),
                        swatchColors = listOf(
                            velvetNightPreview.canvasBackground,
                            velvetNightPreview.surfaceElevated,
                            velvetNightPreview.accentGoldTrim,
                            velvetNightPreview.accentRoseInk
                        ),
                        selected = dzUiPrefs.themePreset == DzThemePreset.VELVET_NIGHT,
                        tokens = tokens,
                        testTagName = "dz_theme_preset_velvet_night",
                        onClick = { onSelectThemePreset(DzThemePreset.VELVET_NIGHT) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 2. Render Tier Selection & Auto-Detection Banner
            Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.xs)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.pick(
                            "Fluidité de l'affichage",
                            "سلاسة العرض",
                            "Display smoothness"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(radius.pill),
                        color = if (dzUiPrefs.isAutoDetectedTier) {
                            colors.accentRoseContainer
                        } else {
                            colors.accentLightGold
                        },
                        modifier = Modifier.testTag("dz_render_tier_mode_badge")
                    ) {
                        Text(
                            text = if (dzUiPrefs.isAutoDetectedTier) {
                                strings.pick("AUTO", "تلقائي", "AUTO")
                            } else {
                                strings.pick("MANUEL", "يدوي", "MANUAL")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dzUiPrefs.isAutoDetectedTier) {
                                colors.inkPrimary
                            } else {
                                colors.onGoldCta
                            },
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Auto-detected status panel
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dz_auto_tier_info_banner"),
                    shape = RoundedCornerShape(radius.input),
                    color = colors.surfaceBeige.copy(alpha = 0.72f),
                    border = null
                ) {
                    Column(
                        modifier = Modifier.padding(tokens.spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.pick(
                                "Conseillé pour votre téléphone : ${tierLabel(safeAutoTier)}",
                                "المناسب لهاتفك: ${tierLabel(safeAutoTier)}",
                                "Recommended for your phone: ${tierLabel(safeAutoTier)}"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (dzUiPrefs.isAutoDetectedTier) {
                                strings.pick(
                                    "Réglage automatique : ${tierLabel(dzUiPrefs.renderTier)}.",
                                    "ضبط تلقائي: ${tierLabel(dzUiPrefs.renderTier)}.",
                                    "Automatic setting: ${tierLabel(dzUiPrefs.renderTier)}."
                                )
                            } else {
                                strings.pick(
                                    "Votre choix : ${tierLabel(dzUiPrefs.renderTier)}. Vous pouvez revenir au réglage automatique à tout moment.",
                                    "اختيارك: ${tierLabel(dzUiPrefs.renderTier)}. يمكنك العودة إلى الضبط التلقائي في أي وقت.",
                                    "Your choice: ${tierLabel(dzUiPrefs.renderTier)}. You can return to the automatic setting anytime."
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }

                // LITE / BALANCED / REALISTIC tier choices
                DzRenderTierOptionRow(
                    tier = DzRenderTier.LITE,
                    icon = Icons.Filled.BatterySaver,
                    title = strings.pick(
                        tierLabel(DzRenderTier.LITE)
                    ),
                    description = strings.pick(
                        "Plus rapide, idéal pour les téléphones simples et pour économiser la batterie",
                        "أسرع، مثالي للهواتف البسيطة ولتوفير البطارية",
                        "Faster, ideal for basic phones and to save battery"
                    ),
                    selected = dzUiPrefs.renderTier == DzRenderTier.LITE,
                    isAutoRecommended = safeAutoTier == DzRenderTier.LITE,
                    autoBadgeText = strings.pick("Auto", "تلقائي", "Auto"),
                    tokens = tokens,
                    testTagName = "dz_render_tier_lite",
                    onClick = { onSelectRenderTier(DzRenderTier.LITE) }
                )

                DzRenderTierOptionRow(
                    tier = DzRenderTier.BALANCED,
                    icon = Icons.Filled.Tune,
                    title = strings.pick(
                        tierLabel(DzRenderTier.BALANCED)
                    ),
                    description = strings.pick(
                        "Beaux effets et bonne fluidité, idéal au quotidien",
                        "تأثيرات جميلة وسلاسة جيدة، مثالي للاستخدام اليومي",
                        "Nice effects and smooth, ideal for everyday use"
                    ),
                    selected = dzUiPrefs.renderTier == DzRenderTier.BALANCED,
                    isAutoRecommended = safeAutoTier == DzRenderTier.BALANCED,
                    autoBadgeText = strings.pick("Auto", "تلقائي", "Auto"),
                    tokens = tokens,
                    testTagName = "dz_render_tier_balanced",
                    onClick = { onSelectRenderTier(DzRenderTier.BALANCED) }
                )

                DzRenderTierOptionRow(
                    tier = DzRenderTier.REALISTIC,
                    icon = Icons.Filled.Diamond,
                    title = strings.pick(
                        tierLabel(DzRenderTier.REALISTIC)
                    ),
                    description = strings.pick(
                        "Effets les plus riches, pour les téléphones puissants",
                        "أغنى التأثيرات، للهواتف القوية",
                        "Richest effects, for powerful phones"
                    ),
                    selected = dzUiPrefs.renderTier == DzRenderTier.REALISTIC,
                    isAutoRecommended = false,
                    autoBadgeText = "",
                    tokens = tokens,
                    testTagName = "dz_render_tier_realistic",
                    onClick = { onSelectRenderTier(DzRenderTier.REALISTIC) }
                )

                // Return to automatic detection action
                AnimatedVisibility(visible = !dzUiPrefs.isAutoDetectedTier) {
                    PremiumButton(
                        text = strings.pick(
                            "Revenir au réglage automatique (${tierLabel(safeAutoTier)})",
                            "العودة إلى الضبط التلقائي (${tierLabel(safeAutoTier)})",
                            "Return to the automatic setting (${tierLabel(safeAutoTier)})"
                        ),
                        onClick = onResetRenderTierAuto,
                        style = PremiumButtonStyle.OUTLINED,
                        leadingIcon = Icons.Filled.RestartAlt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = tokens.spacing.xxs)
                            .testTag("dz_reset_render_tier_auto_btn")
                    )
                }
            }
        }
    }
}

@Composable
private fun DzThemePresetOptionCard(
    title: String,
    subtitle: String,
    swatchColors: List<Color>,
    selected: Boolean,
    tokens: DzDesignTokens,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = tokens.colors
    val durationMs = tokens.motion.transitionDurationMs

    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.surfaceElevated else colors.surfaceBeige.copy(alpha = 0.68f),
        animationSpec = tween(durationMillis = durationMs),
        label = "dz_preset_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.accentGoldTrim else Color.Transparent,
        animationSpec = tween(durationMillis = durationMs),
        label = "dz_preset_border"
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(tokens.radius.button))
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTagName),
        shape = RoundedCornerShape(tokens.radius.button),
        color = bgColor,
        border = if (selected) BorderStroke(1.35.dp, borderColor) else null,
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.spacing.sm, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                swatchColors.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(0.75.dp, colors.borderSubtle, CircleShape)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 1
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = colors.accentGoldInk,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun DzRenderTierOptionRow(
    tier: DzRenderTier,
    icon: ImageVector,
    title: String,
    description: String,
    selected: Boolean,
    isAutoRecommended: Boolean,
    autoBadgeText: String,
    tokens: DzDesignTokens,
    testTagName: String,
    onClick: () -> Unit
) {
    val colors = tokens.colors
    val durationMs = tokens.motion.transitionDurationMs

    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.surfaceElevated else colors.surfaceBeige.copy(alpha = 0.55f),
        animationSpec = tween(durationMillis = durationMs),
        label = "dz_tier_bg_${tier.key}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.accentGoldTrim else Color.Transparent,
        animationSpec = tween(durationMillis = durationMs),
        label = "dz_tier_border_${tier.key}"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(tokens.radius.input))
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTagName),
        shape = RoundedCornerShape(tokens.radius.input),
        color = bgColor,
        border = if (selected) BorderStroke(1.25.dp, borderColor) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.spacing.sm, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) colors.accentLightGold else colors.surfaceBeige),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.onGoldCta else colors.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isAutoRecommended && autoBadgeText.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(tokens.radius.badge),
                            color = colors.accentRoseContainer
                        ) {
                            Text(
                                text = autoBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = colors.accentGoldInk,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
