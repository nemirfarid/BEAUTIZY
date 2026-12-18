package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.LocalDzRenderTier
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.factory.PremiumCard
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * End-of-journey "victory" screen (peak-end rule): an animated green check, a short
 * confetti burst, a title, an optional recap and one clear next step.
 *
 * Used at the end of the customer sign-up, of a booking and of the first-launch
 * presentation. On the LITE render tier the check appears directly, without confetti.
 */
@Composable
fun VictoryCelebration(
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    recap: List<Pair<String, String>> = emptyList(),
    primaryTestTag: String = "victory_primary_btn",
    primaryIcon: ImageVector? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    secondaryTestTag: String = "victory_secondary_btn"
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val isLite = LocalDzRenderTier.current == DzRenderTier.LITE

    val checkScale = remember { Animatable(if (isLite) 1f else 0f) }
    val burst = remember { Animatable(if (isLite) 1f else 0f) }

    LaunchedEffect(isLite) {
        if (!isLite) {
            checkScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
    }
    LaunchedEffect(isLite) {
        if (!isLite) {
            burst.animateTo(1f, tween(durationMillis = 1800, easing = LinearOutSlowInEasing))
        }
    }

    val confettiColors = listOf(
        colors.accentGoldTrim,
        colors.statusSuccess,
        colors.accentRoseGold,
        Color(0xFFF5E2B3),
        Color(0xFF4FC3F7),
        Color(0xFFE57373)
    )
    val particles = remember {
        val random = Random(2026)
        List(42) {
            val angle = random.nextDouble(0.0, 2 * PI)
            val speed = random.nextDouble(0.35, 1.0).toFloat()
            ConfettiParticle(
                dx = (cos(angle) * speed).toFloat(),
                dy = (sin(angle) * speed).toFloat() - 0.35f,
                colorIndex = random.nextInt(6),
                spin = random.nextDouble(-540.0, 540.0).toFloat(),
                widthDp = random.nextDouble(5.0, 9.0).toFloat()
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .testTag("victory_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        // Celebration and recap scroll if needed; the next step stays pinned at the bottom.
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(180.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!isLite) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val t = burst.value
                        if (t in 0.01f..0.995f) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val reach = size.minDimension * 0.55f
                            val alpha = (1f - t).coerceIn(0f, 1f)
                            particles.forEach { p ->
                                val x = center.x + p.dx * reach * t
                                val y = center.y + p.dy * reach * t + reach * 0.9f * t * t
                                val w = p.widthDp * density
                                rotate(degrees = p.spin * t, pivot = Offset(x, y)) {
                                    drawRect(
                                        color = confettiColors[p.colorIndex].copy(alpha = alpha),
                                        topLeft = Offset(x - w / 2f, y - w / 4f),
                                        size = Size(w, w / 2f)
                                    )
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .graphicsLayer {
                            scaleX = checkScale.value
                            scaleY = checkScale.value
                        }
                        .clip(CircleShape)
                        .background(colors.statusSuccess)
                        .testTag("victory_check"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.accentGoldInk,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("victory_title")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center
            )

            if (recap.isNotEmpty()) {
                Spacer(modifier = Modifier.height(20.dp))
                PremiumCard(
                    highlighted = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("victory_recap")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recap.forEach { (label, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkSecondary
                                )
                                Spacer(modifier = Modifier.size(12.dp))
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                    }
                }
            }

        }
            Spacer(modifier = Modifier.height(16.dp))
            PremiumButton(
                text = primaryLabel,
                onClick = onPrimary,
                style = PremiumButtonStyle.PRIMARY,
                leadingIcon = primaryIcon,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag(primaryTestTag)
            )
            if (secondaryLabel != null && onSecondary != null) {
                Spacer(modifier = Modifier.height(10.dp))
                PremiumButton(
                    text = secondaryLabel,
                    onClick = onSecondary,
                    style = PremiumButtonStyle.OUTLINED,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(secondaryTestTag)
                )
            }
        }
    }
}

private class ConfettiParticle(
    val dx: Float,
    val dy: Float,
    val colorIndex: Int,
    val spin: Float,
    val widthDp: Float
)
