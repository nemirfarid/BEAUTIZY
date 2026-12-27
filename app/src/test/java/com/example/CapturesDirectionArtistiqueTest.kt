package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.example.data.AppointmentEntity
import com.example.data.UserPreferencesState
import com.example.ui.components.ReceiptAppointmentCard
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileSettingsScreen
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
 * Renders a few real BEAUTIZY screens to PNG files (build/reports/captures-direction-artistique)
 * so the visual changes can be looked at without a phone. It checks nothing else: a render that
 * fails to draw makes the test fail.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class CapturesDirectionArtistiqueTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File("build/reports/captures-direction-artistique").apply { mkdirs() }

    private fun save(name: String) {
        composeTestRule.waitForIdle()
        // Software draw of the content view: captureToImage() waits for a hardware frame that
        // Robolectric never produces, so the view is drawn on a bitmap canvas instead.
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

    private fun appointment(id: Int, status: String, fr: String, ar: String, price: Int) = AppointmentEntity(
        id = id,
        ticketCode = "VRO-${2840 + id}",
        establishmentId = "est_oran_vero_akid",
        establishmentNameFr = "Maison Vero Luxe — Akid Lotfi",
        establishmentNameAr = "ميزون فيرو لوكس — العقيد لطفي",
        serviceId = "srv_$id",
        serviceNameFr = fr,
        serviceNameAr = ar,
        stylistNameFr = "Yasmine Khelifi",
        stylistNameAr = "ياسمين خليفي",
        dateLabel = "Sam 30 Nov",
        timeSlot = "14:00",
        priceDzd = price,
        status = status,
        customerPhone = "+213 551 00 11 22",
        notes = "Nuance miel doré"
    )

    private fun tickets(lang: String) {
        composeTestRule.setContent {
            Themed(lang) {
                val colors = LocalDzDesignTokens.current.colors
                val strings = AppStrings.forLang(lang)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.canvasBackground)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    listOf(
                        appointment(1, "UPCOMING", "Balayage Signature Or & Brushing Wavy", "بالياج ذهبي خاص مع سيشوار مموج", 8500),
                        appointment(2, "COMPLETED", "Rituel Hammam Sultane d'Oran (90 min)", "طقوس حمام سلطانة وهران الملكي (90 دقيقة)", 5500),
                        appointment(3, "CANCELLED", "Manucure gel", "مانيكير جل", 2500)
                    ).forEach {
                        ReceiptAppointmentCard(
                            appointment = it,
                            strings = strings,
                            onCancelClick = {},
                            onRebookClick = {},
                            onModifyClick = {}
                        )
                    }
                }
            }
        }
        save("rendez-vous-$lang")
    }

    private fun profile(lang: String) {
        composeTestRule.setContent {
            Themed(lang) {
                ProfileSettingsScreen(
                    userPrefs = UserPreferencesState(languageCode = lang, userFullName = "Nadia Mansouri", loyaltyPoints = 240),
                    strings = AppStrings.forLang(lang),
                    favoritesCount = 0,
                    onLanguageChange = {},
                    onThemeChange = {},
                    onOfflineModeChange = {},
                    onRoleChange = {},
                    onOpenAuthAccount = {},
                    onOpenFavorites = {},
                    onOpenWilayaPicker = {},
                    onOpenProDashboard = {},
                    onOpenMerchantDashboard = {},
                    onOpenAdminModeration = {},
                    onOpenOnboarding = {}
                )
            }
        }
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("open_firestore_salons_card"))
        save("profil-raccourcis-fidelite-$lang")
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("profile_activity_cart_card"))
        save("profil-activite-$lang")
    }

    private fun home(lang: String) {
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
        save("accueil-haut-$lang")
        composeTestRule.onNodeWithTag("home_screen_list").performScrollToNode(hasTestTag("home_hero_card"))
        save("accueil-vedette-$lang")
    }

    @Test fun rendezVousFr() = tickets("fr")
    @Test fun rendezVousAr() = tickets("ar")
    @Test fun profilFr() = profile("fr")
    @Test fun profilAr() = profile("ar")
    @Test fun accueilFr() = home("fr")
    @Test fun accueilAr() = home("ar")
}
