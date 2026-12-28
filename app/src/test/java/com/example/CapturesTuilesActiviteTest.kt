package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.BeautizyCatalog
import com.example.ui.factory.PremiumCategoryTile
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import com.example.data.UserPreferencesState
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.screens.HomeScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the home screen's activity tiles (Coiffure, Onglerie, Mariée) to PNG files in
 * build/reports/captures-direction-artistique, which the CI prints, so the tile photos can be
 * looked at without a phone. It checks nothing else.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class CapturesTuilesActiviteTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File("build/reports/captures-direction-artistique").apply { mkdirs() }

    private fun save(name: String) {
        composeTestRule.waitForIdle()
        val view = composeTestRule.activity.findViewById<android.view.View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        composeTestRule.runOnUiThread { view.draw(Canvas(bitmap)) }
        FileOutputStream(File(outDir, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun Themed(lang: String, content: @Composable () -> Unit) {
        BeautizyTheme(
            darkTheme = false,
            isArabic = lang == "ar",
            themePreset = DzThemePreset.BEAUTY_LUXURY,
            renderTier = DzRenderTier.BALANCED,
            content = content
        )
    }

    private fun tiles(lang: String) {
        composeTestRule.setContent {
            Themed(lang) {
                HomeScreen(
                    strings = AppStrings.forLang(lang),
                    userPrefs = UserPreferencesState(languageCode = lang, userFullName = "Nadia Mansouri", loyaltyPoints = 240),
                    favorites = emptyList(),
                    onOpenWilayaPicker = {},
                    onSearchTriggered = {},
                    onSelectCategory = {},
                    onOpenEstablishment = {},
                    onOpenProfessional = {},
                    onOpenGallery = {},
                    onToggleFavorite = { _, _ -> },
                    onSwitchRole = {},
                    onOpenOnboarding = {},
                    onOpenBeautyMap = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("home_screen_list")
            .performScrollToNode(hasTestTag("category_card_cat_coiffure"))
        save("tuiles-activite-1-$lang")
    }

    /** The three tiles that carry the new photos, side by side, as the home row shows them. */
    private fun threeTiles(lang: String) {
        val strings = AppStrings.forLang(lang)
        val ids = listOf("cat_coiffure", "cat_onglerie", "cat_mariage")
        val cats = ids.map { id -> BeautizyCatalog.beautyCategories.first { it.id == id } }
        composeTestRule.setContent {
            Themed(lang) {
                Column(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        PremiumCategoryTile(category = cats[0], strings = strings, onClick = {})
                        PremiumCategoryTile(category = cats[1], strings = strings, onClick = {})
                    }
                    PremiumCategoryTile(category = cats[2], strings = strings, onClick = {})
                }
            }
        }
        save("tuiles-activite-2-$lang")
    }

    @Test fun tileKeysRoundTrip() {
        for (res in listOf(
            com.example.R.drawable.img_tuile_coiffure_prune,
            com.example.R.drawable.img_tuile_ongles_prune,
            com.example.R.drawable.img_tuile_maquillage_prune
        )) {
            org.junit.Assert.assertEquals(res, com.example.data.BeautizyCatalog.resolveDrawable(com.example.data.BeautizyCatalog.resolveDrawableKey(res)))
        }
    }

    @Test fun tuilesFr() = tiles("fr")
    @Test fun tuilesAr() = tiles("ar")
    @Test fun troisTuilesFr() = threeTiles("fr")
    @Test fun troisTuilesAr() = threeTiles("ar")
}
