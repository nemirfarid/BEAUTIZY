package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.data.CatalogProduct
import com.example.data.CatalogService
import com.example.data.CustomerContact
import com.example.data.Remote
import com.example.data.SalonInfo
import com.example.data.SalonKind
import com.example.data.SalonRequestsUiState
import com.example.data.ServerCatalog
import com.example.data.ServerSalon
import com.example.ui.screens.SalonRequestsScreen
import com.example.ui.screens.ServerSalonOffer
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Pictures of the new states, in French and in Arabic, drawn by the real app code on a 360 dp
 * phone. Saved under app/build/reports/ux-captures/ (in the "reports" artifact of the CI run),
 * so the states can be looked at before a merge.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h740dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UxEtatsCapturesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val outDir = File("build/reports/ux-captures").apply { mkdirs() }

    private var hostView: View? = null

    /** Draws a window's views into a picture. A picture that cannot be drawn never fails the test. */
    private fun save(name: String, view: View?) {
        try {
            val v = view ?: error("no view")
            val bitmap = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(Canvas(bitmap))
            File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            // TEMPORARY: copy the picture into the log, to be looked at where the artifact cannot be opened.
            val small = Bitmap.createScaledBitmap(bitmap, bitmap.width / 2, bitmap.height / 2, true)
            val bytes = java.io.ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
            println("UXCAP $name " + java.util.Base64.getEncoder().encodeToString(bytes))
        } catch (t: Throwable) {
            println("Capture $name not saved: $t")
        }
    }

    @Composable
    private fun Host(lang: String, content: @Composable () -> Unit) {
        hostView = LocalView.current.rootView
        BeautizyTheme(darkTheme = false, isArabic = lang == "ar") {
            Box(
                Modifier
                    .size(360.dp, 740.dp)
                    .background(LocalDzDesignTokens.current.colors.canvasBackground)
                    .padding(16.dp)
            ) { content() }
        }
    }

    private val salon = ServerSalon(
        id = "salon1",
        ownerId = "p2",
        info = SalonInfo(kind = SalonKind.PROFESSIONAL, name = "Salon Yasmine", wilayaCode = 27, communeName = "Mostaganem", bookingOpen = true)
    )
    private val catalog = ServerCatalog(
        ownerId = "p2",
        salon = salon,
        services = listOf(Remote("s1", CatalogService("svc_1", "Brushing", "تسريح", 45, 1500, true))),
        products = listOf(Remote("r1", CatalogProduct("prod_1", "Huile d'argan", "زيت الأرغان", "DZ", 2500, true)))
    )

    private fun requestsFailed(lang: String) {
        composeTestRule.setContent {
            Host(lang) {
                SalonRequestsScreen(
                    strings = AppStrings.forLang(lang),
                    asOwner = false,
                    state = SalonRequestsUiState(failed = true),
                    onRefresh = {},
                    onOpenAccount = {},
                    onBookingStatus = { _, _ -> },
                    onOrderStatus = { _, _ -> }
                )
            }
        }
        composeTestRule.onNodeWithTag("server_problem_notice").assertExists()
        composeTestRule.waitForIdle()
        save("mes-demandes-serveur-muet-$lang", hostView)
    }

    @Test fun mesDemandes_serveurMuet_fr() = requestsFailed("fr")
    @Test fun mesDemandes_serveurMuet_ar() = requestsFailed("ar")

    // Only screens: under Robolectric's real drawing, a dialog that changes never settles, so the
    // booking form with its sending error is checked in SalonRequestsTest instead.
    private fun productSteppers(lang: String) {
        composeTestRule.setContent {
            Host(lang) {
                ServerSalonOffer(
                    strings = AppStrings.forLang(lang),
                    salon = salon,
                    catalog = catalog,
                    contact = CustomerContact("Amina", "0555123456", 27),
                    sending = false,
                    onSendBooking = { _, _ -> },
                    onSendOrder = { _, _ -> },
                    onOpenMyRequests = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("offer_more_prod_1").performClick()
        composeTestRule.waitForIdle()
        save("produits-boutons-48dp-$lang", hostView)
    }

    @Test fun produits_boutons48dp_fr() = productSteppers("fr")
    @Test fun produits_boutons48dp_ar() = productSteppers("ar")
}
