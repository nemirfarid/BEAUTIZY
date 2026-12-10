package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.factory.DzRenderTier
import com.example.ui.theme.PlayfairFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max

private val IntroObsidian = Color(0xFF050404)
private val ChampagneGold = Color(0xFFD6B779)
private val ChampagneHighlight = Color(0xFFF5E2B3)
private val SpecularIvoryGold = Color(0xFFFFF6DD)
private val BurnishedAmber = Color(0xFFA8833D)

private const val PHOTO_PIXEL_WIDTH = 941f
private const val PHOTO_PIXEL_HEIGHT = 1672f

/**
 * BEAUTIZY — Ultra-Premium Golden Intro / Splash Screen.
 *
 * Uses the exact locally bundled nocturnal photograph (`R.drawable.img_beautizy_golden_intro`)
 * with zero network dependency and GPU-light animations optimized for 4 GB RAM devices (OPPO A18).
 *
 * 5-step sequence:
 * 1. Progressive photograph reveal (scale + fade)
 * 2. Subtle champagne-gold illumination behind the location pin
 * 3. Elegant wordmark reveal ("BEAUTIZY" only)
 * 4. Soft champagne light sweep across the wordmark
 * 5. Smooth transition to the existing Home screen
 */
@Composable
fun BeautizyGoldenIntroScreen(
    renderTier: DzRenderTier,
    onIntroComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiteTier = renderTier == DzRenderTier.LITE
    val photoAlpha = remember { Animatable(0f) }
    val photoScale = remember { Animatable(if (isLiteTier) 1.0f else 1.035f) }
    val pinGlowIntensity = remember { Animatable(0f) }
    val brandAlpha = remember { Animatable(0f) }
    val brandTranslationDp = remember { Animatable(if (isLiteTier) 0f else 12f) }
    val shimmerProgress = remember { Animatable(0f) }

    LaunchedEffect(renderTier) {
        if (isLiteTier) {
            // Memory & CPU conservative sequence for low-RAM / LITE mode
            launch {
                photoAlpha.animateTo(1f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
            }
            delay(180L)
            launch {
                pinGlowIntensity.animateTo(0.28f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
            }
            delay(140L)
            brandAlpha.animateTo(1f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
            delay(520L)
            onIntroComplete()
        } else {
            // Step 1: Progressive appearance of the photograph
            launch {
                photoAlpha.animateTo(1f, tween(durationMillis = 460, easing = FastOutSlowInEasing))
            }
            launch {
                photoScale.animateTo(1.0f, tween(durationMillis = 1600, easing = FastOutSlowInEasing))
            }

            // Step 2: Subtle illumination of the golden location pin
            delay(280L)
            launch {
                pinGlowIntensity.animateTo(0.62f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
                pinGlowIntensity.animateTo(0.26f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
            }

            // Step 3: Elegant reveal of BEAUTIZY
            delay(340L)
            launch {
                brandAlpha.animateTo(1f, tween(durationMillis = 540, easing = FastOutSlowInEasing))
            }
            launch {
                brandTranslationDp.animateTo(0f, tween(durationMillis = 540, easing = FastOutSlowInEasing))
            }

            // Step 4: Gentle champagne-gold shimmer sweep
            delay(320L)
            shimmerProgress.animateTo(1f, tween(durationMillis = 620, easing = LinearOutSlowInEasing))

            // Step 5: Brief hold for elegance, then smooth crossfade into Home
            delay(220L)
            onIntroComplete()
        }
    }

    val brandText = stringResource(R.string.beautizy_brand_mark)
    val accessibilityDesc = stringResource(R.string.golden_intro_content_description)
    val interactionSource = remember { MutableInteractionSource() }

    // Keep brand wordmark & golden sweep left-to-right regardless of active app locale (FR/AR/EN)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(IntroObsidian)
                .testTag("beautizy_golden_intro_root")
                .semantics { contentDescription = accessibilityDesc }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onIntroComplete
                )
        ) {
            // Exact nocturnal photograph — bundled locally in drawable-nodpi
            Image(
                painter = painterResource(id = R.drawable.img_beautizy_golden_intro),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("golden_intro_photo")
                    .graphicsLayer {
                        alpha = photoAlpha.value
                        val scale = photoScale.value
                        scaleX = scale
                        scaleY = scale
                    }
            )

            // Minimal obsidian feather only at extreme top/bottom edges for seamless edge-to-edge framing
            val edgeVignetteBrush = remember {
                Brush.verticalGradient(
                    0.00f to IntroObsidian.copy(alpha = 0.35f),
                    0.10f to Color.Transparent,
                    0.84f to Color.Transparent,
                    0.94f to IntroObsidian.copy(alpha = 0.58f),
                    1.00f to IntroObsidian.copy(alpha = 0.90f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(edgeVignetteBrush)
            )

            // Lightweight 2D Canvas radial highlight aligned with the golden pin coordinates
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = photoScale.value
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                val glowAlpha = pinGlowIntensity.value
                if (glowAlpha > 0.01f && size.width > 0f && size.height > 0f) {
                    val cropScale = max(size.width / PHOTO_PIXEL_WIDTH, size.height / PHOTO_PIXEL_HEIGHT)
                    val renderedWidth = PHOTO_PIXEL_WIDTH * cropScale
                    val renderedHeight = PHOTO_PIXEL_HEIGHT * cropScale
                    val originX = (size.width - renderedWidth) * 0.5f
                    val originY = (size.height - renderedHeight) * 0.5f

                    val pinCoreCenter = Offset(
                        x = originX + renderedWidth * 0.502f,
                        y = originY + renderedHeight * 0.272f
                    )
                    val pinTipCenter = Offset(
                        x = originX + renderedWidth * 0.506f,
                        y = originY + renderedHeight * 0.383f
                    )

                    val coreRadius = renderedWidth * 0.30f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ChampagneHighlight.copy(alpha = glowAlpha * 0.24f),
                                ChampagneGold.copy(alpha = glowAlpha * 0.09f),
                                Color.Transparent
                            ),
                            center = pinCoreCenter,
                            radius = coreRadius
                        ),
                        radius = coreRadius,
                        center = pinCoreCenter
                    )

                    val tipRadius = renderedWidth * 0.22f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                SpecularIvoryGold.copy(alpha = glowAlpha * 0.32f),
                                ChampagneGold.copy(alpha = glowAlpha * 0.12f),
                                Color.Transparent
                            ),
                            center = pinTipCenter,
                            radius = tipRadius
                        ),
                        radius = tipRadius,
                        center = pinTipCenter
                    )
                }
            }

            // Exclusive brand identity in the bottom obsidian negative space (below the golden waves)
            val settledWordmarkBrush = remember {
                Brush.verticalGradient(
                    colors = listOf(
                        SpecularIvoryGold,
                        ChampagneHighlight,
                        ChampagneGold,
                        BurnishedAmber
                    )
                )
            }
            val shimmerColors = remember {
                listOf(
                    ChampagneGold,
                    ChampagneHighlight,
                    SpecularIvoryGold,
                    ChampagneHighlight,
                    ChampagneGold
                )
            }
            val sweep = shimmerProgress.value
            val settled = sweep >= 0.99f || isLiteTier
            val wordmarkBrush = if (settled) {
                settledWordmarkBrush
            } else {
                val sweepStart = (sweep * 1.4f - 0.35f) * 420f
                val sweepEnd = sweepStart + 220f
                Brush.linearGradient(
                    colors = shimmerColors,
                    start = Offset(sweepStart, 0f),
                    end = Offset(sweepEnd, 80f)
                )
            }

            Text(
                text = brandText,
                style = TextStyle(
                    fontFamily = PlayfairFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 33.sp,
                    letterSpacing = 6.5.sp,
                    brush = wordmarkBrush
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 34.dp, start = 24.dp, end = 24.dp)
                    .testTag("golden_intro_brand_text")
                    .graphicsLayer {
                        alpha = brandAlpha.value
                        translationY = brandTranslationDp.value.dp.toPx()
                    }
            )
        }
    }
}
