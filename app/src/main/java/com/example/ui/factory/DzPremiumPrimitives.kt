package com.example.ui.factory

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * DZ PREMIUM UI FACTORY V1 — Phase 6 Ultra-Premium Core Primitives (13 reusable components).
 *
 * Strictly token-driven via [LocalDzDesignTokens] & [LocalDzRenderTier]:
 * - [DzRenderTier.LITE]: crisp low-overhead flat surfaces, zero shimmer/gradients, instant press.
 * - [DzRenderTier.BALANCED]: warm 2.5D satin gradients, smooth 220ms transitions, 0.97x spring press.
 * - [DzRenderTier.REALISTIC]: REAL drawn specular champagne/peach highlights, luminous gradient rims,
 *   and warm plum-tinted ambient depth.
 */

enum class PremiumButtonStyle {
    PRIMARY,
    SECONDARY,
    OUTLINED,
    DESTRUCTIVE
}

enum class PremiumBadgeTone {
    GOLD,
    ROSE,
    SUCCESS,
    WARNING,
    ERROR,
    NEUTRAL
}

/**
 * Resolves the satin surface brush according to the active [DzRenderTier].
 * Phase 6 fix: REALISTIC mode genuinely blends the specular Champagne/Peach highlight into the brush.
 */
@Composable
internal fun rememberTierSurfaceBrush(
    elevated: Boolean = false
): Brush {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors
    return when (tier) {
        DzRenderTier.LITE -> {
            val solid = if (elevated) colors.surfaceElevated else colors.surfaceCard
            Brush.verticalGradient(listOf(solid, solid))
        }
        DzRenderTier.BALANCED -> {
            if (elevated) {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to colors.surfaceElevated,
                        0.65f to colors.satinGradientStart,
                        1.0f to colors.satinGradientEnd
                    )
                )
            } else {
                Brush.verticalGradient(listOf(colors.satinGradientStart, colors.satinGradientEnd))
            }
        }
        DzRenderTier.REALISTIC -> {
            val specularTop = if (colors.isDark) {
                lerp(colors.surfaceElevated, colors.accentLightGold, 0.14f)
            } else {
                lerp(colors.surfaceElevated, colors.accentPeachSilk, 0.22f)
            }
            val midSheen = if (colors.isDark) {
                lerp(colors.satinGradientStart, colors.accentRoseGold, 0.08f)
            } else {
                lerp(colors.satinGradientStart, colors.accentChampagne, 0.12f)
            }
            val tail = if (elevated) colors.surfaceBeige else colors.satinGradientEnd
            Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to specularTop,
                    0.34f to midSheen,
                    0.74f to colors.satinGradientEnd,
                    1.0f to tail
                )
            )
        }
    }
}

@Composable
internal fun tierCardElevation(elevated: Boolean = false): Dp {
    val tokens = LocalDzDesignTokens.current
    return when (LocalDzRenderTier.current) {
        DzRenderTier.LITE -> tokens.elevation.flat
        DzRenderTier.BALANCED -> if (elevated) tokens.elevation.softCard else tokens.elevation.subtle
        DzRenderTier.REALISTIC -> if (elevated) tokens.elevation.floatingBar else tokens.elevation.softCard
    }
}

@Composable
internal fun tierCardBorder(highlighted: Boolean = false): BorderStroke? {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    return when (LocalDzRenderTier.current) {
        DzRenderTier.LITE -> if (highlighted) {
            BorderStroke(1.25.dp, colors.accentGoldTrim.copy(alpha = 0.85f))
        } else {
            BorderStroke(0.65.dp, colors.borderSubtle.copy(alpha = 0.65f))
        }
        DzRenderTier.BALANCED -> if (highlighted) {
            BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(colors.accentGoldTrim, colors.accentRoseGold.copy(alpha = 0.78f))
                )
            )
        } else if (colors.isDark) {
            BorderStroke(0.55.dp, colors.borderSubtle.copy(alpha = 0.32f))
        } else {
            null
        }
        DzRenderTier.REALISTIC -> if (highlighted) {
            BorderStroke(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        colors.accentGoldTrim,
                        colors.accentPeachSilk,
                        colors.accentRoseGold
                    )
                )
            )
        } else if (colors.isDark) {
            BorderStroke(0.6.dp, colors.glassBorder.copy(alpha = 0.35f))
        } else {
            null
        }
    }
}

/**
 * Draws a genuine top-edge Champagne Gold specular sheen + subtle radial glow in REALISTIC tier.
 */
internal fun Modifier.dzRealisticSpecularSheen(
    colors: DzColorTokens,
    tier: DzRenderTier,
    highlighted: Boolean = false
): Modifier {
    if (tier != DzRenderTier.REALISTIC) return this
    return this.drawBehind {
        val highlightColor = if (colors.isDark) {
            colors.accentGoldTrim.copy(alpha = if (highlighted) 0.16f else 0.08f)
        } else {
            colors.surfaceElevated.copy(alpha = if (highlighted) 0.65f else 0.45f)
        }
        val roseBloom = colors.accentRoseGold.copy(alpha = if (colors.isDark) 0.06f else 0.07f)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(highlightColor, roseBloom, Color.Transparent),
                center = Offset(size.width * 0.18f, 0f),
                radius = size.maxDimension * 0.75f
            )
        )
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    colors.accentGoldTrim.copy(alpha = if (colors.isDark) 0.48f else 0.55f),
                    colors.accentPeachSilk.copy(alpha = 0.40f),
                    Color.Transparent
                )
            ),
            start = Offset(size.width * 0.08f, 1.5f),
            end = Offset(size.width * 0.92f, 1.5f),
            strokeWidth = 2.0f
        )
    }
}

/**
 * 1. PremiumButton — Bespoke luxury cosmetic CTA button (>= 48.dp touch target, WCAG AA contrast).
 * Uses silk champagne/plum gradient fill on BALANCED/REALISTIC and refined border craft.
 */
@Composable
fun PremiumButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PremiumButtonStyle = PremiumButtonStyle.PRIMARY,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors
    val shape = RoundedCornerShape(tokens.radius.button)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && tier != DzRenderTier.LITE) tokens.motion.pressScaleFactor else 1f,
        animationSpec = spring(
            dampingRatio = tokens.motion.pressDampingRatio,
            stiffness = tokens.motion.pressStiffness
        ),
        label = "dz_premium_btn_scale"
    )

    val (backgroundBrush, contentColor, borderStroke, shadowElev) = when (style) {
        PremiumButtonStyle.PRIMARY -> {
            if (!enabled) {
                Quadruple(
                    Brush.horizontalGradient(listOf(colors.surfaceBeige, colors.surfaceBeige)),
                    colors.inkSecondary,
                    null,
                    0.dp
                )
            } else {
                val baseFill = colors.accentLightGold
                val sheenTarget = if (colors.isDark) colors.accentPeachSilk else colors.accentBurgundy
                val roseTarget = if (colors.isDark) colors.accentRoseGold else colors.accentPlumLuxury
                val brush = when (tier) {
                    DzRenderTier.LITE -> Brush.horizontalGradient(listOf(baseFill, baseFill))
                    DzRenderTier.BALANCED -> Brush.horizontalGradient(
                        listOf(
                            lerp(baseFill, sheenTarget, 0.10f),
                            baseFill,
                            lerp(baseFill, roseTarget, 0.10f)
                        )
                    )
                    DzRenderTier.REALISTIC -> Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to lerp(baseFill, sheenTarget, 0.16f),
                            0.50f to baseFill,
                            1.0f to lerp(baseFill, roseTarget, 0.16f)
                        )
                    )
                }
                val rim = if (tier == DzRenderTier.REALISTIC) {
                    BorderStroke(
                        width = 0.85.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                colors.accentGoldTrim.copy(alpha = 0.75f),
                                colors.accentRoseGold.copy(alpha = 0.45f)
                            )
                        )
                    )
                } else {
                    null
                }
                val elev = when (tier) {
                    DzRenderTier.LITE -> 0.dp
                    DzRenderTier.BALANCED -> 2.dp
                    DzRenderTier.REALISTIC -> 5.dp
                }
                Quadruple(brush, colors.onGoldCta, rim, elev)
            }
        }

        PremiumButtonStyle.SECONDARY -> {
            val fill = if (enabled) colors.accentRoseContainer else colors.surfaceBeige
            val brush = if (tier == DzRenderTier.LITE || !enabled) {
                Brush.horizontalGradient(listOf(fill, fill))
            } else {
                Brush.horizontalGradient(
                    listOf(
                        fill,
                        lerp(fill, colors.accentPeachSilk, if (colors.isDark) 0.08f else 0.20f)
                    )
                )
            }
            Quadruple(
                brush,
                if (enabled) colors.inkPrimary else colors.inkSecondary,
                null,
                if (tier == DzRenderTier.REALISTIC && enabled) 1.dp else 0.dp
            )
        }

        PremiumButtonStyle.OUTLINED -> {
            val container = when {
                !enabled -> Color.Transparent
                tier == DzRenderTier.LITE -> colors.surfaceCard
                else -> colors.surfaceCard.copy(alpha = 0.90f)
            }
            Quadruple(
                Brush.horizontalGradient(listOf(container, container)),
                if (enabled) colors.inkPrimary else colors.inkSecondary,
                BorderStroke(
                    width = 0.85.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            colors.accentGoldTrim.copy(alpha = if (enabled) 0.75f else 0.30f),
                            colors.accentRoseGold.copy(alpha = if (enabled) 0.55f else 0.25f)
                        )
                    )
                ),
                0.dp
            )
        }

        PremiumButtonStyle.DESTRUCTIVE -> {
            val tintBg = colors.statusError.copy(alpha = 0.10f)
            Quadruple(
                Brush.horizontalGradient(listOf(tintBg, tintBg)),
                colors.statusError,
                BorderStroke(0.85.dp, colors.statusError.copy(alpha = 0.55f)),
                0.dp
            )
        }
    }

    Surface(
        modifier = modifier
            .heightIn(min = tokens.spacing.minTouchTarget)
            .scale(scale)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            ),
        shape = shape,
        color = Color.Transparent,
        border = borderStroke,
        shadowElevation = if (isPressed) 0.dp else shadowElev
    ) {
        Row(
            modifier = Modifier
                .background(backgroundBrush)
                .then(
                    if (style == PremiumButtonStyle.PRIMARY && enabled && tier == DzRenderTier.REALISTIC) {
                        Modifier.dzRealisticSpecularSheen(colors = colors, tier = tier, highlighted = true)
                    } else {
                        Modifier
                    }
                )
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * 2. PremiumIconButton — Accessible circular icon button (>= 48.dp touch target) with frosted satin backing.
 */
@Composable
fun PremiumIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalDzDesignTokens.current.colors.inkPrimary,
    containerColor: Color = LocalDzDesignTokens.current.colors.glassFill,
    borderColor: Color = LocalDzDesignTokens.current.colors.glassBorder,
    iconSize: Dp = 20.dp
) {
    val tier = LocalDzRenderTier.current
    val tokens = LocalDzDesignTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && tier != DzRenderTier.LITE) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = tokens.motion.pressDampingRatio,
            stiffness = tokens.motion.pressStiffness
        ),
        label = "dz_icon_btn_scale"
    )
    val resolvedContainer = if (tier == DzRenderTier.LITE) {
        tokens.colors.surfaceBeige
    } else {
        containerColor
    }

    IconButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .scale(scale)
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = resolvedContainer,
            border = if (tier == DzRenderTier.LITE) {
                BorderStroke(0.65.dp, borderColor.copy(alpha = 0.55f))
            } else {
                BorderStroke(0.6.dp, borderColor.copy(alpha = 0.42f))
            },
            shadowElevation = when (tier) {
                DzRenderTier.LITE -> 0.dp
                DzRenderTier.BALANCED -> 1.dp
                DzRenderTier.REALISTIC -> 4.dp
            }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * 3. PremiumCard — Satin luxury surface card adapting seamlessly to LITE / BALANCED / REALISTIC.
 */
@Composable
fun PremiumCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    elevated: Boolean = false,
    highlighted: Boolean = false,
    shape: Shape = RoundedCornerShape(LocalDzDesignTokens.current.radius.card),
    contentPadding: PaddingValues = PaddingValues(LocalDzDesignTokens.current.spacing.md),
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed && tier != DzRenderTier.LITE) {
            tokens.motion.pressScaleFactor
        } else 1f,
        animationSpec = spring(
            dampingRatio = tokens.motion.pressDampingRatio,
            stiffness = tokens.motion.pressStiffness
        ),
        label = "dz_premium_card_scale"
    )

    val surfaceBrush = rememberTierSurfaceBrush(elevated = elevated)
    val cardBorder = tierCardBorder(highlighted = highlighted)
    val cardElevation = tierCardElevation(elevated = elevated)

    val clickMod = if (onClick != null) {
        Modifier
            .scale(scale)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
    } else {
        Modifier
    }

    Surface(
        modifier = modifier.then(clickMod),
        shape = shape,
        color = if (elevated) colors.surfaceElevated else colors.surfaceCard,
        tonalElevation = cardElevation,
        shadowElevation = when (tier) {
            DzRenderTier.LITE -> 0.dp
            DzRenderTier.BALANCED -> if (elevated) 2.dp else 1.dp
            DzRenderTier.REALISTIC -> cardElevation
        },
        border = cardBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(surfaceBrush)
                .dzRealisticSpecularSheen(colors = colors, tier = tier, highlighted = highlighted)
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * 4. PremiumGlassSurface — Translucent frosted satin surface (gracefully flat on LITE).
 */
@Composable
fun PremiumGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(LocalDzDesignTokens.current.radius.card),
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable () -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors

    val fill = when (tier) {
        DzRenderTier.LITE -> colors.surfaceBeige
        DzRenderTier.BALANCED -> colors.glassFill
        DzRenderTier.REALISTIC -> colors.glassFill
    }
    val border = when (tier) {
        DzRenderTier.LITE -> BorderStroke(0.65.dp, colors.borderSubtle.copy(alpha = 0.65f))
        DzRenderTier.BALANCED -> BorderStroke(0.55.dp, colors.glassBorder.copy(alpha = 0.55f))
        DzRenderTier.REALISTIC -> BorderStroke(
            width = 0.85.dp,
            brush = Brush.linearGradient(
                listOf(
                    colors.accentGoldTrim.copy(alpha = 0.68f),
                    colors.accentRoseGold.copy(alpha = 0.42f)
                )
            )
        )
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = fill,
        border = border,
        shadowElevation = when (tier) {
            DzRenderTier.LITE -> 0.dp
            DzRenderTier.BALANCED -> 2.dp
            DzRenderTier.REALISTIC -> 6.dp
        }
    ) {
        Box(
            modifier = Modifier
                .dzRealisticSpecularSheen(colors = colors, tier = tier)
                .padding(contentPadding)
        ) {
            content()
        }
    }
}

/**
 * 5. PremiumBadge — Semantic high-contrast luxury pill strictly mapped to palette tokens.
 */
@Composable
fun PremiumBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: PremiumBadgeTone = PremiumBadgeTone.GOLD,
    leadingIcon: ImageVector? = null
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    val (bg, fg, stroke) = when (tone) {
        PremiumBadgeTone.GOLD -> Triple(
            colors.accentGoldTrim.copy(alpha = if (colors.isDark) 0.22f else 0.24f),
            colors.accentGoldInk,
            colors.accentGoldTrim.copy(alpha = 0.45f)
        )
        PremiumBadgeTone.ROSE -> Triple(
            colors.accentRoseContainer.copy(alpha = 0.90f),
            colors.inkPrimary,
            colors.accentRoseGold.copy(alpha = 0.35f)
        )
        PremiumBadgeTone.SUCCESS -> Triple(
            colors.statusSuccess.copy(alpha = 0.13f),
            colors.statusSuccess,
            colors.statusSuccess.copy(alpha = 0.30f)
        )
        PremiumBadgeTone.WARNING -> Triple(
            colors.statusWarning.copy(alpha = 0.13f),
            colors.statusWarning,
            colors.statusWarning.copy(alpha = 0.30f)
        )
        PremiumBadgeTone.ERROR -> Triple(
            colors.statusError.copy(alpha = 0.13f),
            colors.statusError,
            colors.statusError.copy(alpha = 0.30f)
        )
        PremiumBadgeTone.NEUTRAL -> Triple(
            colors.surfaceBeige,
            colors.inkSecondary,
            colors.borderSubtle.copy(alpha = 0.55f)
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(tokens.radius.pill),
        color = bg,
        border = BorderStroke(0.6.dp, stroke)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 6. PremiumSectionHeader — Editorial luxury section heading with delicate champagne jewelry rule.
 */
@Composable
fun PremiumSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    actionTestTag: String? = null,
    onActionClick: (() -> Unit)? = null,
    eyebrow: String? = null
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!eyebrow.isNullOrBlank()) {
                Text(
                    text = eyebrow.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(20.dp)
                        .clip(RoundedCornerShape(tokens.radius.pill))
                        .background(
                            Brush.verticalGradient(
                                listOf(colors.accentGoldTrim, colors.accentRoseGold)
                            )
                        )
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 10.5.dp)
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .then(if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentGoldInk,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * 7. PremiumSearchField — Refined luxury satin search bar with champagne focus border & clear icon.
 */
@Composable
fun PremiumSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    clearContentDescription: String = "Clear"
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val shape = RoundedCornerShape(tokens.radius.pill)

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = shape,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = colors.accentGoldInk
            )
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = clearContentDescription,
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else null,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accentLightGold,
            unfocusedBorderColor = colors.borderSubtle,
            focusedContainerColor = colors.surfaceElevated,
            unfocusedContainerColor = colors.surfaceCard,
            focusedTextColor = colors.inkPrimary,
            unfocusedTextColor = colors.inkPrimary,
            cursorColor = colors.accentGoldInk
        )
    )
}

/**
 * 8. PremiumTextField — Consistent luxury form input using centralized Design Tokens.
 */
@Composable
fun PremiumTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    enabled: Boolean = true,
    /** Champ mot de passe : texte masqué par défaut, avec un œil pour l'afficher. */
    isPassword: Boolean = false
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val shape = RoundedCornerShape(tokens.radius.input)
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val effectiveKeyboard = if (isPassword) {
        keyboardOptions.copy(keyboardType = KeyboardType.Password)
    } else keyboardOptions

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = effectiveKeyboard,
        visualTransformation = if (isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else VisualTransformation.None,
        trailingIcon = if (isPassword) {
            {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    modifier = Modifier.testTag("password_visibility_toggle")
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (passwordVisible) "Masquer le mot de passe" else "Afficher le mot de passe",
                        tint = colors.inkSecondary
                    )
                }
            }
        } else null,
        shape = shape,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall
            )
        },
        placeholder = placeholder?.let {
            {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
            }
        },
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = colors.accentGoldInk,
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accentLightGold,
            unfocusedBorderColor = colors.borderSubtle,
            focusedLabelColor = colors.accentGoldInk,
            unfocusedLabelColor = colors.inkSecondary,
            focusedContainerColor = colors.surfaceElevated,
            unfocusedContainerColor = colors.surfaceCard,
            focusedTextColor = colors.inkPrimary,
            unfocusedTextColor = colors.inkPrimary,
            cursorColor = colors.accentGoldInk
        )
    )
}

/**
 * 9. PremiumAvatar — Circular luxury portrait with champagne-rose-peach halo ring.
 */
@Composable
fun PremiumAvatar(
    contentDescription: String,
    modifier: Modifier = Modifier,
    painter: Painter? = null,
    initials: String = "DZ",
    size: Dp = 56.dp,
    highlighted: Boolean = true
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors

    val ringModifier = when {
        !highlighted -> Modifier.border(1.dp, colors.borderSubtle, CircleShape)
        tier == DzRenderTier.LITE -> Modifier.border(1.5.dp, colors.accentGoldInk, CircleShape)
        tier == DzRenderTier.BALANCED -> Modifier.border(
            width = 2.dp,
            brush = Brush.linearGradient(listOf(colors.accentLightGold, colors.accentRoseGold)),
            shape = CircleShape
        )
        else -> Modifier.border(
            width = 2.5.dp,
            brush = Brush.sweepGradient(
                listOf(
                    colors.accentLightGold,
                    colors.accentPeachSilk,
                    colors.accentRoseGold,
                    colors.accentLightGold
                )
            ),
            shape = CircleShape
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.accentRoseContainer)
            .then(ringModifier),
        contentAlignment = Alignment.Center
    ) {
        if (painter != null) {
            Image(
                painter = painter,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (highlighted) 2.5.dp else 0.dp)
                    .clip(CircleShape)
            )
        } else {
            Text(
                text = initials.take(2).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * 10. PremiumLoading — Satin champagne shimmer placeholder (static on LITE, animated on BALANCED/REALISTIC).
 */
@Composable
fun PremiumLoading(
    modifier: Modifier = Modifier,
    height: Dp = 84.dp,
    label: String? = null
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors
    val shape = RoundedCornerShape(tokens.radius.card)

    val shimmerAlpha = if (tier == DzRenderTier.LITE) {
        0.58f
    } else {
        val transition = rememberInfiniteTransition(label = "dz_premium_shimmer")
        val anim by transition.animateFloat(
            initialValue = 0.38f,
            targetValue = 0.88f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = tokens.motion.shimmerDurationMs,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dz_shimmer_alpha"
        )
        anim
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = shape,
        color = colors.surfaceCard,
        border = null
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            colors.surfaceBeige.copy(alpha = shimmerAlpha * 0.65f),
                            colors.accentChampagne.copy(alpha = shimmerAlpha * 0.45f),
                            colors.surfaceBeige.copy(alpha = shimmerAlpha * 0.65f)
                        )
                    )
                )
                .padding(16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(tokens.radius.pill))
                        .background(colors.accentChampagne.copy(alpha = shimmerAlpha))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(tokens.radius.pill))
                        .background(colors.accentRoseGold.copy(alpha = shimmerAlpha * 0.45f))
                )
                if (!label.isNullOrBlank()) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
            }
        }
    }
}

/**
 * 11. PremiumEmptyState — Graceful luxury empty-state card with optional real action CTA.
 */
@Composable
fun PremiumEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    PremiumCard(
        modifier = modifier.fillMaxWidth(),
        elevated = true,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(colors.accentRoseContainer, colors.accentChampagne.copy(alpha = 0.65f))
                        )
                    )
                    .border(1.25.dp, colors.accentLightGold.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.inkPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(6.dp))
                PremiumButton(
                    text = actionLabel,
                    onClick = onActionClick,
                    style = PremiumButtonStyle.PRIMARY
                )
            }
        }
    }
}

/**
 * 12. PremiumFilterChip — Luxury pill chip replacing generic Material 3 FilterChips.
 * Enforces >= 48.dp interactive touch target, smooth animated selection state, and WCAG AA contrast.
 */
@Composable
fun PremiumFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors
    val shape = RoundedCornerShape(tokens.radius.pill)

    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.accentLightGold else colors.surfaceCard,
        animationSpec = tween(if (tier == DzRenderTier.LITE) 0 else tokens.motion.transitionDurationMs),
        label = "dz_chip_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onGoldCta else colors.inkPrimary,
        animationSpec = tween(if (tier == DzRenderTier.LITE) 0 else tokens.motion.transitionDurationMs),
        label = "dz_chip_fg"
    )
    val borderStroke = when {
        selected && tier == DzRenderTier.REALISTIC -> BorderStroke(0.9.dp, colors.accentGoldTrim.copy(alpha = 0.75f))
        !selected && tier == DzRenderTier.LITE -> BorderStroke(0.65.dp, colors.borderSubtle)
        else -> null
    }

    Box(
        modifier = modifier.minimumInteractiveComponentSize(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .clip(shape)
                .clickable(onClick = onClick),
            shape = shape,
            color = bgColor,
            border = borderStroke,
            shadowElevation = if (selected && tier != DzRenderTier.LITE) 2.dp else 0.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                val resolvedIcon = leadingIcon ?: if (selected) Icons.Filled.Check else null
                if (resolvedIcon != null) {
                    Icon(
                        imageVector = resolvedIcon,
                        contentDescription = null,
                        tint = if (selected) contentColor else colors.accentGoldInk,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 13. PremiumTabBar — Luxury satin segmented / scrollable pill tab strip without boxy outer borders.
 */
@Composable
fun PremiumTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tabTestTagPrefix: String? = null,
    scrollable: Boolean = true
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors
    val containerShape = RoundedCornerShape(tokens.radius.button)
    val pillShape = RoundedCornerShape(tokens.radius.input)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = containerShape,
        color = colors.surfaceBeige.copy(alpha = 0.78f),
        border = if (tier == DzRenderTier.LITE) BorderStroke(0.65.dp, colors.borderSubtle) else null
    ) {
        val rowModifier = if (scrollable) {
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(4.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(4.dp)
        }

        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = index == selectedIndex
                val bg by animateColorAsState(
                    targetValue = if (isSelected) colors.accentLightGold else Color.Transparent,
                    animationSpec = tween(if (tier == DzRenderTier.LITE) 0 else tokens.motion.transitionDurationMs),
                    label = "dz_tab_bg"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) colors.onGoldCta else colors.inkSecondary,
                    animationSpec = tween(if (tier == DzRenderTier.LITE) 0 else tokens.motion.transitionDurationMs),
                    label = "dz_tab_fg"
                )

                val itemMod = if (scrollable) {
                    Modifier
                } else {
                    Modifier.weight(1f)
                }

                Surface(
                    modifier = itemMod
                        .heightIn(min = 42.dp)
                        .clip(pillShape)
                        .then(
                            if (tabTestTagPrefix != null) Modifier.testTag("${tabTestTagPrefix}_$index")
                            else Modifier
                        )
                        .clickable { onSelect(index) },
                    shape = pillShape,
                    color = bg,
                    border = if (isSelected && tier == DzRenderTier.REALISTIC) {
                        BorderStroke(0.8.dp, colors.accentGoldTrim.copy(alpha = 0.75f))
                    } else null,
                    shadowElevation = if (isSelected && tier != DzRenderTier.LITE) 2.dp else 0.dp
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            color = fg,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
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
 * 14. CoutureDashedDivider — Delicate perforated gold-silk ticket divider for bookings, receipts & checkout summaries.
 */
@Composable
fun CoutureDashedDivider(
    modifier: Modifier = Modifier,
    color: Color = LocalDzDesignTokens.current.colors.accentGoldTrim.copy(alpha = 0.55f)
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.6f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)
        )
    }
}

/**
 * 15. CoutureStepIndicator — 3-step editorial progress ribbon for luxury booking & concierge wizards.
 */
@Composable
fun CoutureStepIndicator(
    steps: List<String>,
    activeStepIndex: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDzDesignTokens.current
    val tier = LocalDzRenderTier.current
    val colors = tokens.colors

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, label ->
            val reached = index <= activeStepIndex
            val current = index == activeStepIndex
            val pillBg by animateColorAsState(
                targetValue = when {
                    current -> colors.accentLightGold
                    reached -> colors.accentRoseContainer
                    else -> colors.surfaceBeige
                },
                animationSpec = tween(if (tier == DzRenderTier.LITE) 0 else tokens.motion.transitionDurationMs),
                label = "dz_step_pill_$index"
            )
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(tokens.radius.pill),
                color = pillBg,
                border = if (current && tier == DzRenderTier.REALISTIC) {
                    BorderStroke(0.85.dp, colors.accentGoldTrim)
                } else null
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                if (current) colors.onGoldCta.copy(alpha = 0.16f)
                                else colors.accentGoldInk.copy(alpha = 0.14f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (current) colors.onGoldCta else colors.accentGoldInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (current) colors.onGoldCta else colors.inkPrimary,
                        fontWeight = if (current) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * 16. CoutureQrPassCanvas — Deterministic 17x17 haute-couture QR matrix for VIP salon check-in passes.
 */
@Composable
fun CoutureQrPassCanvas(
    payload: String,
    modifier: Modifier = Modifier,
    darkColor: Color = LocalDzDesignTokens.current.colors.inkPrimary,
    lightColor: Color = LocalDzDesignTokens.current.colors.surfaceElevated,
    accentColor: Color = LocalDzDesignTokens.current.colors.accentGoldTrim
) {
    val gridSize = 17
    val matrix = remember(payload) {
        val cells = Array(gridSize) { BooleanArray(gridSize) }
        fun markFinder(topRow: Int, leftCol: Int) {
            for (r in 0 until 5) {
                for (c in 0 until 5) {
                    val isOuter = r == 0 || r == 4 || c == 0 || c == 4
                    val isCenter = r == 2 && c == 2
                    cells[topRow + r][leftCol + c] = isOuter || isCenter
                }
            }
        }
        markFinder(0, 0)
        markFinder(0, gridSize - 5)
        markFinder(gridSize - 5, 0)

        val seedBytes = payload.ifBlank { "BEAUTIZY-DZ-VIP" }.toByteArray(Charsets.UTF_8)
        var state = 0x9E3779B9L
        for (b in seedBytes) {
            state = (state * 31L) xor (b.toLong() and 0xFFL)
        }
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                val inTopLeft = r < 6 && c < 6
                val inTopRight = r < 6 && c >= gridSize - 6
                val inBottomLeft = r >= gridSize - 6 && c < 6
                if (inTopLeft || inTopRight || inBottomLeft) continue
                if (r == 6 || c == 6) {
                    cells[r][c] = (r + c) % 2 == 0
                } else {
                    state = (state * 1664525L + 1013904223L) and 0xFFFFFFFFL
                    val charMix = seedBytes[(r * gridSize + c) % seedBytes.size].toInt()
                    cells[r][c] = ((state ushr 16) + charMix + r * 3 + c * 5) % 2L == 0L
                }
            }
        }
        cells
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = lightColor,
        border = BorderStroke(1.25.dp, accentColor.copy(alpha = 0.72f))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            val cellSize = size.minDimension / gridSize.toFloat()
            val offsetX = (size.width - cellSize * gridSize) / 2f
            val offsetY = (size.height - cellSize * gridSize) / 2f
            for (r in 0 until gridSize) {
                for (c in 0 until gridSize) {
                    if (matrix[r][c]) {
                        val isFinderEye =
                            (r == 2 && c == 2) ||
                                (r == 2 && c == gridSize - 3) ||
                                (r == gridSize - 3 && c == 2)
                        drawRect(
                            color = if (isFinderEye) accentColor else darkColor,
                            topLeft = Offset(offsetX + c * cellSize, offsetY + r * cellSize),
                            size = androidx.compose.ui.geometry.Size(cellSize * 0.88f, cellSize * 0.88f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 17. CoutureCashflowBarChart — Financial visual comparison bar chart for Merchant POS & Finances.
 */
@Composable
fun CoutureCashflowBarChart(
    revenueDzd: Int,
    expensesDzd: Int,
    netDzd: Int,
    revenueLabel: String,
    expenseLabel: String,
    netLabel: String,
    currencySuffix: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val maxVal = maxOf(revenueDzd, expensesDzd, kotlin.math.abs(netDzd), 1).toFloat()

    val rows = listOf(
        Triple(revenueLabel, revenueDzd, colors.statusSuccess),
        Triple(expenseLabel, expensesDzd, colors.statusError),
        Triple(netLabel, netDzd, colors.accentGoldInk)
    )

    PremiumCard(
        elevated = true,
        highlighted = true,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { (label, amount, barColor) ->
                val targetRatio = (kotlin.math.abs(amount).toFloat() / maxVal).coerceIn(0.06f, 1f)
                val animatedRatio by animateFloatAsState(
                    targetValue = targetRatio,
                    animationSpec = tween(durationMillis = tokens.motion.transitionDurationMs),
                    label = "dz_cashflow_bar_$label"
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${java.text.NumberFormat.getIntegerInstance(java.util.Locale.FRANCE).format(amount)} $currencySuffix",
                            style = MaterialTheme.typography.labelLarge,
                            color = barColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(tokens.radius.pill))
                    ) {
                        drawRect(
                            color = colors.surfaceBeige,
                            size = size
                        )
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(barColor.copy(alpha = 0.72f), barColor)
                            ),
                            size = androidx.compose.ui.geometry.Size(
                                width = size.width * animatedRatio,
                                height = size.height
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * 18. CoutureOrderTrackingRibbon — Compact 4-step 58-Wilaya COD parcel tracking progress bar.
 */
@Composable
fun CoutureOrderTrackingRibbon(
    status: String,
    stepLabels: List<String>,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val activeStep = when (status.uppercase()) {
        "PENDING" -> 0
        "CONFIRMED" -> 1
        "SHIPPED" -> 2
        "DELIVERED" -> 3
        else -> -1
    }
    if (activeStep < 0) return

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stepLabels.take(4).forEachIndexed { idx, stepText ->
            val reached = idx <= activeStep
            val isCurrent = idx == activeStep
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(tokens.radius.pill),
                color = when {
                    isCurrent -> colors.accentLightGold
                    reached -> colors.statusSuccess.copy(alpha = 0.18f)
                    else -> colors.surfaceBeige
                }
            ) {
                Text(
                    text = stepText,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isCurrent -> colors.onGoldCta
                        reached -> colors.statusSuccess
                        else -> colors.inkSecondary
                    },
                    fontWeight = if (reached) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }
    }
}

