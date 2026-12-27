package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.data.AppointmentEntity
import com.example.data.CatalogProduct
import com.example.data.CatalogService
import com.example.data.CustomerContact
import com.example.data.DeliveryMode
import com.example.data.LoyaltyCard
import com.example.data.LoyaltyCardsUiState
import com.example.data.Remote
import com.example.data.RequestStatus
import com.example.data.SalonInfo
import com.example.data.SalonKind
import com.example.data.SalonRequestsList
import com.example.data.SalonRequestsUiState
import com.example.data.ServerBooking
import com.example.data.ServerCatalog
import com.example.data.ServerOrder
import com.example.data.ServerOrderLine
import com.example.data.ServerSalon
import com.example.data.UserPreferencesState
import com.example.ui.components.ReceiptAppointmentCard
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyLoyaltyCardsScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SalonRequestsScreen
import com.example.ui.screens.ServerSalonOffer
import com.example.ui.screens.ServerSalonsScreen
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
 * Second visual check (27 Dec 2026): the cases the first check could not see. Large system font
 * (1.3x), long names, dark mode, English, and the loading / empty / error / sending states of the
 * request, loyalty and salon screens. Saved next to the first check's pictures so CI prints them.
 * It checks nothing else: a render that fails to draw makes the test fail.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class CapturesControleVisuel2Test {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File("build/reports/captures-direction-artistique").apply { mkdirs() }

    private fun save(name: String) {
        composeTestRule.waitForIdle()
        val view = composeTestRule.activity.findViewById<android.view.View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        composeTestRule.runOnUiThread { view.draw(Canvas(bitmap)) }
        FileOutputStream(File(outDir, "qa2-$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun Themed(lang: String, dark: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) {
        BeautizyTheme(darkTheme = dark, isArabic = lang == "ar") {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale)) { content() }
        }
    }

    // ---------- tickets with long names ----------

    private fun longTicket(id: Int, status: String) = AppointmentEntity(
        id = id,
        ticketCode = "VRO-${2900 + id}",
        establishmentId = "est_long",
        establishmentNameFr = "Institut de beauté et spa Les Jardins de Sidi El Houari — Haï Es-Salam",
        establishmentNameAr = "معهد التجميل والسبا حدائق سيدي الهواري — حي السلام",
        serviceId = "srv_$id",
        serviceNameFr = "Lissage brésilien à la kératine, soin profond et brushing (180 min)",
        serviceNameAr = "تمليس برازيلي بالكيراتين مع علاج عميق وسيشوار (180 دقيقة)",
        stylistNameFr = "Fatima-Zohra Benabdallah",
        stylistNameAr = "فاطمة الزهراء بن عبد الله",
        dateLabel = "Sam 30 Nov",
        timeSlot = "09:30",
        priceDzd = 18500,
        status = status,
        customerPhone = "+213 551 00 11 22",
        notes = ""
    )

    private fun tickets(lang: String, fontScale: Float = 1f, dark: Boolean = false, name: String) {
        composeTestRule.setContent {
            Themed(lang, dark, fontScale) {
                val colors = LocalDzDesignTokens.current.colors
                Column(
                    Modifier.fillMaxSize().background(colors.canvasBackground)
                        .verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    listOf(longTicket(1, "UPCOMING"), longTicket(2, "COMPLETED")).forEach {
                        ReceiptAppointmentCard(appointment = it, strings = AppStrings.forLang(lang),
                            onCancelClick = {}, onRebookClick = {}, onModifyClick = {})
                    }
                }
            }
        }
        save(name)
    }

    @Test fun ticketsLongFr13() = tickets("fr", 1.3f, name = "tickets-long-fr-police130")
    @Test fun ticketsLongAr13() = tickets("ar", 1.3f, name = "tickets-long-ar-police130")
    @Test fun ticketsLongEn() = tickets("en", name = "tickets-long-en")
    /** English upcoming ticket: is the QR pass there? Prints the bounds of each button. */
    private fun ticketButtons(lang: String, long: Boolean, name: String) {
        val t = if (long) longTicket(1, "UPCOMING") else longTicket(1, "UPCOMING").copy(
            establishmentNameFr = "Maison Vero Luxe", serviceNameFr = "Manucure gel", stylistNameFr = "Yasmine")
        composeTestRule.setContent {
            Themed(lang) {
                val colors = LocalDzDesignTokens.current.colors
                Column(Modifier.fillMaxSize().background(colors.canvasBackground).padding(16.dp)) {
                    ReceiptAppointmentCard(appointment = t, strings = AppStrings.forLang(lang),
                        onCancelClick = {}, onRebookClick = {}, onModifyClick = {})
                }
            }
        }
        composeTestRule.waitForIdle()
        listOf("cancel_booking_btn_1", "modify_booking_btn_1", "qr_pass_btn_1").forEach { tag ->
            val n = composeTestRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()
            val b = n.firstOrNull()?.boundsInRoot
            // CI shows no test output: the result goes in the name of a 1-pixel picture it prints.
            val info = "qa2-diag-$name-$tag-n${n.size}-l${b?.left?.toInt()}-t${b?.top?.toInt()}-r${b?.right?.toInt()}-b${b?.bottom?.toInt()}"
            FileOutputStream(File(outDir, "$info.png")).use { Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        save(name)
    }

    @Test fun boutonsEnLong() = ticketButtons("en", true, "boutons-en-long")
    @Test fun boutonsEnCourt() = ticketButtons("en", false, "boutons-en-court")
    @Test fun boutonsFrLong() = ticketButtons("fr", true, "boutons-fr-long")

    @Test fun ticketsDarkFr() = tickets("fr", dark = true, name = "tickets-long-fr-sombre")

    // ---------- profile and home ----------

    private fun profile(lang: String, fontScale: Float, name: String) {
        composeTestRule.setContent {
            Themed(lang, fontScale = fontScale) {
                ProfileSettingsScreen(
                    userPrefs = UserPreferencesState(languageCode = lang, userFullName = "Nadia Mansouri-Belkacem", loyaltyPoints = 240),
                    strings = AppStrings.forLang(lang), favoritesCount = 0,
                    onLanguageChange = {}, onThemeChange = {}, onOfflineModeChange = {}, onRoleChange = {},
                    onOpenAuthAccount = {}, onOpenFavorites = {}, onOpenWilayaPicker = {}, onOpenProDashboard = {},
                    onOpenMerchantDashboard = {}, onOpenAdminModeration = {}, onOpenOnboarding = {}
                )
            }
        }
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("profile_activity_cart_card"))
        save(name)
    }

    @Test fun profilFr13() = profile("fr", 1.3f, "profil-activite-fr-police130")
    @Test fun profilAr13() = profile("ar", 1.3f, "profil-activite-ar-police130")
    @Test fun profilEn() = profile("en", 1f, "profil-activite-en")

    private fun home(lang: String, dark: Boolean, fontScale: Float, name: String) {
        composeTestRule.setContent {
            Themed(lang, dark, fontScale) {
                HomeScreen(
                    strings = AppStrings.forLang(lang),
                    userPrefs = UserPreferencesState(languageCode = lang, userFullName = "Nadia Mansouri", loyaltyPoints = 240),
                    favorites = emptyList(), onOpenWilayaPicker = {}, onSearchTriggered = {}, onSelectCategory = {},
                    onOpenEstablishment = {}, onOpenProfessional = {}, onOpenGallery = {}, onToggleFavorite = { _, _ -> },
                    onSwitchRole = {}, onOpenOnboarding = {}, onOpenBeautyMap = {}
                )
            }
        }
        save(name)
    }

    @Test fun accueilEn() = home("en", false, 1f, "accueil-haut-en")
    @Test fun accueilSombreFr() = home("fr", true, 1f, "accueil-haut-fr-sombre")
    @Test fun accueilFr13() = home("fr", false, 1.3f, "accueil-haut-fr-police130")
    @Test fun accueilAr13() = home("ar", false, 1.3f, "accueil-haut-ar-police130")

    // ---------- my requests: loading, empty, filled ----------

    private fun booking(id: String, status: RequestStatus) = ServerBooking(
        id = id, salonId = "s1", salonName = "Institut de beauté Les Jardins de Sidi El Houari",
        customerId = "c1", ownerId = "p1", customerName = "Nadia", customerPhone = "0555123456",
        serviceName = "Lissage brésilien à la kératine et soin profond", durationMinutes = 180, priceDzd = 18500,
        day = "2027-01-09", time = "09:30", notes = "", status = status, createdAtMillis = 0L
    )

    private val order = ServerOrder(
        id = "o1", salonId = "s1", salonName = "Salon Yasmine", customerId = "c1", ownerId = "p1",
        customerName = "Nadia", customerPhone = "0555123456",
        lines = listOf(ServerOrderLine("prod_1", "Huile d'argan bio pressée à froid", "زيت الأرغان", 2500, 2)),
        totalDzd = 5000, deliveryMode = DeliveryMode.RETRAIT, wilayaCode = 27, commune = "Mostaganem",
        address = "", notes = "", status = RequestStatus.PENDING, createdAtMillis = 0L
    )

    private fun requests(lang: String, state: SalonRequestsUiState, name: String, fontScale: Float = 1f) {
        composeTestRule.setContent {
            Themed(lang, fontScale = fontScale) {
                SalonRequestsScreen(strings = AppStrings.forLang(lang), asOwner = false, state = state,
                    onRefresh = {}, onOpenAccount = {}, onBookingStatus = { _, _ -> }, onOrderStatus = { _, _ -> },
                    onOpenMap = {})
            }
        }
        save(name)
    }

    private val filled = SalonRequestsUiState(list = SalonRequestsList(
        bookings = listOf(booking("b1", RequestStatus.PENDING), booking("b2", RequestStatus.CONFIRMED)),
        orders = listOf(order)
    ))

    @Test fun demandesChargementFr() = requests("fr", SalonRequestsUiState(loading = true), "demandes-chargement-fr")
    @Test fun demandesVideFr() = requests("fr", SalonRequestsUiState(), "demandes-vide-fr")
    @Test fun demandesVideAr() = requests("ar", SalonRequestsUiState(), "demandes-vide-ar")
    @Test fun demandesNonConnecteFr() = requests("fr", SalonRequestsUiState(signedIn = false), "demandes-non-connecte-fr")
    @Test fun demandesListeFr13() = requests("fr", filled, "demandes-liste-fr-police130", 1.3f)
    @Test fun demandesListeAr() = requests("ar", filled, "demandes-liste-ar")

    // ---------- loyalty cards ----------

    private val card = LoyaltyCard(
        id = "l1", salonId = "s1", salonName = "Institut de beauté Les Jardins de Sidi El Houari",
        customerId = "c1", ownerId = "p1", customerName = "Nadia", stamps = 4, goal = 6,
        reward = "Un brushing offert", rewardsReady = 1, rewardsUsed = 0, totalStamps = 10, lastStampMillis = 0L
    )

    private fun loyalty(lang: String, state: LoyaltyCardsUiState, name: String) {
        composeTestRule.setContent {
            Themed(lang) {
                MyLoyaltyCardsScreen(strings = AppStrings.forLang(lang), state = state, onRefresh = {}, onOpenAccount = {})
            }
        }
        save(name)
    }

    @Test fun fideliteCartesFr() = loyalty("fr", LoyaltyCardsUiState(cards = listOf(card)), "fidelite-cartes-fr")
    @Test fun fideliteCartesAr() = loyalty("ar", LoyaltyCardsUiState(cards = listOf(card)), "fidelite-cartes-ar")
    @Test fun fideliteVideFr() = loyalty("fr", LoyaltyCardsUiState(), "fidelite-vide-fr")
    @Test fun fideliteErreurAr() = loyalty("ar", LoyaltyCardsUiState(failed = true), "fidelite-erreur-ar")

    // ---------- salons list and offer ----------

    private fun salon(id: String, nameText: String) = ServerSalon(
        id = id, ownerId = "p$id",
        info = SalonInfo(kind = SalonKind.PROFESSIONAL, name = nameText, wilayaCode = 27, communeName = "Mostaganem", bookingOpen = true)
    )

    private fun salons(lang: String, loading: Boolean, failed: Boolean, list: List<ServerSalon>, name: String) {
        composeTestRule.setContent {
            Themed(lang) {
                ServerSalonsScreen(strings = AppStrings.forLang(lang), signedIn = true, loading = loading, failed = failed,
                    salons = list, onRefresh = {}, onOpenSalon = {}, onOpenAccount = {})
            }
        }
        save(name)
    }

    @Test fun salonsChargementFr() = salons("fr", true, false, emptyList(), "salons-chargement-fr")
    @Test fun salonsErreurFr() = salons("fr", false, true, emptyList(), "salons-erreur-fr")
    @Test fun salonsErreurAr() = salons("ar", false, true, emptyList(), "salons-erreur-ar")
    @Test fun salonsErreurEn() = salons("en", false, true, emptyList(), "salons-erreur-en")
    @Test fun demandesListeEn() = requests("en", filled, "demandes-liste-en")
    @Test fun ticketsLongAr() = tickets("ar", name = "tickets-long-ar")
    @Test fun ticketsLongFr() = tickets("fr", name = "tickets-long-fr")
    @Test fun salonsVideAr() = salons("ar", false, false, emptyList(), "salons-vide-ar")
    @Test fun salonsListeAr() = salons("ar", false, false,
        listOf(salon("1", "Institut de beauté Les Jardins de Sidi El Houari"), salon("2", "صالون ياسمين للتجميل والحلاقة النسائية")),
        "salons-liste-ar")

    private fun offerSending(lang: String) {
        val s = salon("1", "Salon Yasmine")
        composeTestRule.setContent {
            Themed(lang) {
                val colors = LocalDzDesignTokens.current.colors
                Column(Modifier.fillMaxSize().background(colors.canvasBackground).padding(16.dp)) {
                    ServerSalonOffer(
                        strings = AppStrings.forLang(lang), salon = s,
                        catalog = ServerCatalog(ownerId = "p1", salon = s,
                            services = listOf(Remote("s1", CatalogService("svc_1", "Brushing", "تسريح", 45, 1500, true))),
                            products = listOf(Remote("r1", CatalogProduct("prod_1", "Huile d'argan", "زيت الأرغان", "DZ", 2500, true)))),
                        contact = CustomerContact("Amina", "0555123456", 27), sending = true,
                        onSendBooking = { _, _ -> }, onSendOrder = { _, _ -> }, onOpenMyRequests = {}
                    )
                }
            }
        }
        save("offre-envoi-en-cours-$lang")
    }

    @Test fun offreEnvoiFr() = offerSending("fr")
}
