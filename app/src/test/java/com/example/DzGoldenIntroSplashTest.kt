package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.example.ui.factory.DzRenderTier
import com.example.ui.screens.BeautizyGoldenIntroScreen
import com.example.ui.theme.BeautizyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DzGoldenIntroSplashTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun test01_exactNocturnalPhotographIsBundledLocallyWithoutScalingDistortion() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val rawBytes = context.resources.openRawResource(R.drawable.img_beautizy_golden_intro).use { it.readBytes() }

        // Verify RIFF/WEBP VP8 local asset header and exact original 941x1672 portrait dimensions
        assertTrue(rawBytes.size in 50_000..600_000)
        assertEquals("RIFF", String(rawBytes.copyOfRange(0, 4)))
        assertEquals("WEBP", String(rawBytes.copyOfRange(8, 12)))
        assertEquals("VP8 ", String(rawBytes.copyOfRange(12, 16)))

        val width = ((rawBytes[26].toInt() and 0xFF) or ((rawBytes[27].toInt() and 0x3F) shl 8))
        val height = ((rawBytes[28].toInt() and 0xFF) or ((rawBytes[29].toInt() and 0x3F) shl 8))
        assertEquals(941, width)
        assertEquals(1672, height)

        assertEquals("BEAUTIZY", context.getString(R.string.beautizy_brand_mark))
        assertEquals(0xFF050404.toInt(), ContextCompat.getColor(context, R.color.beautizy_splash_obsidian))
    }

    @Test
    fun test02_goldenIntroDisplaysExactPhotoAndOnlyBeautizyWordmarkAcrossSequence() {
        var completed = false

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = true, isArabic = false, renderTier = DzRenderTier.BALANCED) {
                BeautizyGoldenIntroScreen(
                    renderTier = DzRenderTier.BALANCED,
                    onIntroComplete = { completed = true }
                )
            }
        }

        // Photo is composed immediately on launch
        composeTestRule.onNodeWithTag("beautizy_golden_intro_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("golden_intro_photo", useUnmergedTree = true).assertExists()

        // Advance through photograph reveal, pin highlight, BEAUTIZY reveal, and shimmer sweep
        composeTestRule.mainClock.advanceTimeBy(1450L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("golden_intro_brand_text", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextEquals("BEAUTIZY")
        composeTestRule.onNodeWithTag("beautizy_golden_intro_root")
            .assertTextContains("BEAUTIZY")
        composeTestRule.onNodeWithText("BEAUTIZY").assertIsDisplayed()
        assertTrue(!completed)

        // Complete sequence triggers smooth transition to Home
        composeTestRule.mainClock.advanceTimeBy(600L)
        composeTestRule.waitForIdle()
        assertTrue(completed)
    }

    @Test
    fun test03_goldenIntroSupportsArabicLocaleWithoutAlteringBrandAndDismissesOnTap() {
        var completed = false

        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = true, renderTier = DzRenderTier.LITE) {
                BeautizyGoldenIntroScreen(
                    renderTier = DzRenderTier.LITE,
                    onIntroComplete = { completed = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("golden_intro_brand_text", useUnmergedTree = true)
            .assertTextEquals("BEAUTIZY")
        composeTestRule.onNodeWithTag("beautizy_golden_intro_root").performClick()
        composeTestRule.waitForIdle()

        assertTrue(completed)
    }

    @Test
    fun test04_beautizyAppRootWithIntroEnabledTransitionsToUntouchedHomeScreen() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            BeautizyAppRoot(showIntroOnLaunch = true)
        }

        composeTestRule.onNodeWithTag("beautizy_golden_intro_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("beautizy_golden_intro_root").performClick()
        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("beautizy_golden_intro_root").assertDoesNotExist()
        composeTestRule.onNodeWithTag("language_switcher_pill").assertIsDisplayed()
    }
}
