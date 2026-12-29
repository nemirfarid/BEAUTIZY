package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.HotTub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.data.AlgeriaGeoData
import com.example.data.FreeSlots
import com.example.data.GeoMath
import com.example.data.MapActivity
import com.example.data.MapFilter
import com.example.data.MapFilters
import com.example.data.MapGeoJson
import com.example.data.MapPlace
import com.example.data.NearbyPlace
import com.example.data.BookingRequest
import com.example.data.CustomerContact
import com.example.data.OrderRequest
import com.example.data.SalonOfferUiState
import com.example.data.ServiceOffering
import com.example.ui.components.formatDzd
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumCard
import com.example.ui.factory.PremiumFilterChip
import com.example.ui.strings.BilingualStrings
import com.example.ui.viewmodel.BeautizyViewModel.BeautyMapUiState
import com.example.ui.viewmodel.BeautizyViewModel.MapSource
import okhttp3.OkHttpClient
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.module.http.HttpRequestUtil
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet

/**
 * Map tiles. Both are free and need no account; their servers are outside Algeria and only see
 * which area of the map is viewed (never the list of salons, never the phone's position).
 * For the published app, the same tiles can be served from a server in Algeria.
 */
private object MapTiles {
    /** Plan: OpenFreeMap (OpenStreetMap data), free, no key. */
    const val PLAN_STYLE = "https://tiles.openfreemap.org/styles/liberty"

    /** Satellite: Sentinel-2 cloudless 2025 by EOX (CC BY-NC-SA 4.0, about 10 m per pixel). */
    const val SATELLITE_TILES =
        "https://tiles.maps.eox.at/wmts/1.0.0/s2cloudless-2025_3857/default/g/{z}/{y}/{x}.jpg"

    const val PLAN_CREDIT = "© OpenFreeMap © OpenStreetMap"

    /** Plan installed on the owner's own server in Algeria (Protomaps build of OpenStreetMap). */
    const val SERVER_PLAN_CREDIT = "© Protomaps © OpenStreetMap"
    const val SATELLITE_CREDIT = "Sentinel-2 cloudless 2025 © EOX (Copernicus) · © OpenStreetMap"

    @Volatile
    private var httpReady = false

    /** OpenFreeMap asks each app to say who it is in its requests. */
    fun prepare(context: Context) {
        MapLibre.getInstance(context.applicationContext)
        if (httpReady) return
        synchronized(this) {
            if (httpReady) return
            val agent = "BEAUTIZY-DZ/${BuildConfig.VERSION_NAME} (Android ${Build.VERSION.RELEASE})"
            HttpRequestUtil.setOkHttpClient(
                OkHttpClient.Builder()
                    .addNetworkInterceptor { chain ->
                        chain.proceed(chain.request().newBuilder().header("User-Agent", agent).build())
                    }
                    .build()
            )
            httpReady = true
        }
    }
}

/** Icon of each activity, on the map and in the filters. */
fun MapActivity.icon(): ImageVector = when (this) {
    MapActivity.COIFFURE -> Icons.Filled.ContentCut
    MapActivity.BARBIER -> Icons.Filled.Face
    MapActivity.ESTHETIQUE -> Icons.Filled.Spa
    MapActivity.ONGLERIE -> Icons.Filled.Brush
    MapActivity.HAMMAM_SPA -> Icons.Filled.HotTub
    MapActivity.MAQUILLAGE -> Icons.Filled.AutoAwesome
    MapActivity.COSMETIQUES -> Icons.Filled.ShoppingBag
    MapActivity.AUTRE -> Icons.Filled.Place
}

fun MapActivity.label(strings: BilingualStrings): String = strings.pick(labelFr, labelAr, labelEn)

@Composable
fun BeautyMapEntryCard(strings: BilingualStrings, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDzDesignTokens.current.colors
    PremiumCard(
        highlighted = true,
        onClick = onOpen,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.testTag("home_beauty_map_card")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Map, contentDescription = null, tint = colors.accentGoldInk)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.pick("Carte des salons", "خريطة الصالونات", "Salon map"),
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.pick(
                        "Les salons près de chez vous, par wilaya, commune et activité.",
                        "الصالونات القريبة منك، حسب الولاية والبلدية والنشاط.",
                        "Salons near you, by wilaya, commune and activity."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            }
        }
    }
}

@Composable
fun BeautyMapScreen(
    state: BeautyMapUiState,
    strings: BilingualStrings,
    canSeeContacts: Boolean,
    onFilterChange: (MapFilter) -> Unit,
    onSatelliteChange: (Boolean) -> Unit,
    onShowListChange: (Boolean) -> Unit,
    onSelect: (String?) -> Unit,
    onLocating: (Boolean) -> Unit,
    onPosition: (Double, Double) -> Unit,
    onClearNearMe: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDetail: (MapPlace) -> Unit,
    onFeedback: (String) -> Unit,
    /** Services, products, booking and buying on the card; null: visitor view for everyone. */
    offerFor: (MapPlace) -> PlaceCardOffer
) {
    val context = LocalContext.current
    val filtered = remember(state.places, state.filter) { MapFilters.apply(state.places, state.filter) }
    val nearby: List<NearbyPlace> = remember(filtered, state.userLatitude, state.userLongitude) {
        val lat = state.userLatitude
        val lon = state.userLongitude
        if (lat == null || lon == null) emptyList() else MapFilters.nearest(filtered, lat, lon, limit = 50)
    }
    val selected = remember(state.selectedId, state.places) { state.places.firstOrNull { it.id == state.selectedId } }

    val currentOnPosition by rememberUpdatedState(onPosition)
    val currentOnLocating by rememberUpdatedState(onLocating)
    val currentOnFeedback by rememberUpdatedState(onFeedback)
    val locationOffMessage = strings.pick(
        "Activez la localisation du téléphone, puis réessayez.",
        "فعّل خاصية تحديد الموقع في الهاتف ثم أعد المحاولة.",
        "Turn on the phone's location, then try again."
    )
    val noPositionMessage = strings.pick(
        "Position introuvable pour l'instant. Réessayez dehors ou près d'une fenêtre.",
        "تعذّر تحديد الموقع الآن. أعد المحاولة في الخارج أو قرب نافذة.",
        "Position not found yet. Try again outdoors or near a window."
    )
    val locate: () -> Unit = {
        currentOnLocating(true)
        val started = requestPhonePosition(context) { location ->
            if (location != null) currentOnPosition(location.latitude, location.longitude)
            else {
                currentOnLocating(false)
                currentOnFeedback(noPositionMessage)
            }
        }
        if (!started) {
            currentOnLocating(false)
            currentOnFeedback(locationOffMessage)
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) locate()
        else onFeedback(
            strings.pick(
                "Sans la position, la carte ne peut pas trier les salons par distance.",
                "بدون الموقع لا يمكن ترتيب الصالونات حسب المسافة.",
                "Without the position, the map cannot sort salons by distance."
            )
        )
    }
    val onNearMe: () -> Unit = {
        if (hasLocationPermission(context)) locate()
        else permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    Column(modifier = Modifier.fillMaxSize().testTag("beauty_map_screen")) {
        MapFiltersBar(state = state, strings = strings, onFilterChange = onFilterChange)
        MapSourceBanner(state = state, strings = strings, shown = filtered.size, onRefresh = onRefresh)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (state.showList) {
                PlaceList(
                    places = filtered,
                    nearby = if (state.nearMe) nearby else emptyList(),
                    strings = strings,
                    onPick = { place ->
                        onSelect(place.id)
                        onShowListChange(false)
                    }
                )
            } else {
                BeautyMapView(
                    planStyleJson = state.planStyleJson,
                    styleReady = !state.loading,
                    places = filtered,
                    satellite = state.satellite,
                    selected = selected,
                    userLatitude = state.userLatitude,
                    userLongitude = state.userLongitude,
                    focusNearby = if (state.nearMe) nearby.take(5) else emptyList(),
                    onSelect = onSelect
                )
                Text(
                    text = when {
                        state.satellite -> MapTiles.SATELLITE_CREDIT
                        state.planStyleJson != null -> MapTiles.SERVER_PLAN_CREDIT
                        else -> MapTiles.PLAN_CREDIT
                    },
                    fontSize = 10.sp,
                    color = Color(0xFF333333),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(4.dp)
                        .background(Color(0xCCFFFFFF), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
                Column(
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    MapRoundButton(
                        icon = if (state.satellite) Icons.Filled.Map else Icons.Filled.Layers,
                        label = if (state.satellite) strings.pick("Plan", "خريطة", "Map")
                        else strings.pick("Satellite", "قمر صناعي", "Satellite"),
                        tag = "map_mode_toggle",
                        onClick = { onSatelliteChange(!state.satellite) }
                    )
                }
            }

            Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selected != null && !state.showList) {
                    PlaceCard(
                        place = selected,
                        strings = strings,
                        canSeeContacts = canSeeContacts,
                        serverContacts = state.serverContacts || selected.isDemo,
                        distanceKm = state.userLatitude?.let { lat ->
                            state.userLongitude?.let { lon -> GeoMath.distanceKm(lat, lon, selected.latitude, selected.longitude) }
                        },
                        offer = offerFor(selected),
                        onClose = { onSelect(null) },
                        onCall = { dial(context, selected.phone) },
                        onDirections = { openDirections(context, selected) },
                        onOpenDetail = if (selected.catalogEstablishmentId != null || selected.serverSalon != null) {
                            { onOpenDetail(selected) }
                        } else null
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MapPillButton(
                        icon = Icons.Filled.MyLocation,
                        label = if (state.locating) strings.pick("Recherche…", "جارٍ البحث…", "Locating…")
                        else strings.pick("Près de chez moi", "بالقرب مني", "Near me"),
                        primary = true,
                        tag = "map_near_me",
                        modifier = Modifier.weight(1f),
                        onClick = { if (!state.locating) onNearMe() }
                    )
                    MapPillButton(
                        icon = if (state.showList) Icons.Filled.Map else Icons.AutoMirrored.Filled.List,
                        label = if (state.showList) strings.pick("Carte", "الخريطة", "Map")
                        else strings.pick("Liste", "القائمة", "List"),
                        primary = false,
                        tag = "map_list_toggle",
                        onClick = { onShowListChange(!state.showList) }
                    )
                    if (state.nearMe) {
                        MapPillButton(
                            icon = Icons.Filled.Close,
                            label = strings.pick("Toute la carte", "كل الخريطة", "Whole map"),
                            primary = false,
                            tag = "map_clear_near_me",
                            onClick = onClearNearMe
                        )
                    }
                }
            }
        }
    }
}

// ---------- Filters ----------

@Composable
private fun MapFiltersBar(state: BeautyMapUiState, strings: BilingualStrings, onFilterChange: (MapFilter) -> Unit) {
    val filter = state.filter
    val wilayaCounts = remember(state.places) { MapFilters.wilayaCounts(state.places) }
    val communes = remember(state.places, filter.wilayaCode) {
        filter.wilayaCode?.let { MapFilters.communesOf(state.places, it) } ?: emptyList()
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                PremiumFilterChip(
                    selected = filter.activities.isEmpty(),
                    onClick = { onFilterChange(filter.copy(activities = emptySet())) },
                    label = strings.pick("Tout", "الكل", "All"),
                    modifier = Modifier.testTag("map_activity_all")
                )
            }
            items(MapActivity.entries.filter { it != MapActivity.AUTRE }, key = { it.code }) { activity ->
                val isOn = activity in filter.activities
                PremiumFilterChip(
                    selected = isOn,
                    onClick = {
                        val next = if (isOn) filter.activities - activity else filter.activities + activity
                        onFilterChange(filter.copy(activities = next))
                    },
                    label = activity.label(strings),
                    leadingIcon = activity.icon(),
                    modifier = Modifier.testTag("map_activity_${activity.code}")
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            val wilayaName = filter.wilayaCode?.let { code ->
                wilayaInfo(code)?.let { "${it.codeStr} ${strings.pick(it.nameFr, it.nameAr, it.nameEn)}" }
            }
            ChoiceButton(
                label = wilayaName ?: strings.pick("Toutes les wilayas", "كل الولايات", "All wilayas"),
                tag = "map_wilaya",
                modifier = Modifier.weight(1f),
                options = listOf<Pair<Int?, String>>(null to strings.pick("Toutes les wilayas", "كل الولايات", "All wilayas")) +
                    AlgeriaGeoData.allWilayas.filter { wilayaCounts.containsKey(it.code) }.map {
                        it.code to "${it.codeStr} ${strings.pick(it.nameFr, it.nameAr, it.nameEn)} (${wilayaCounts[it.code]})"
                    },
                onPick = { code -> onFilterChange(filter.copy(wilayaCode = code, commune = null)) }
            )
            ChoiceButton(
                label = filter.commune?.let { key -> communes.firstOrNull { it.first == key }?.second }
                    ?: strings.pick("Toutes les communes", "كل البلديات", "All communes"),
                tag = "map_commune",
                enabled = filter.wilayaCode != null && communes.isNotEmpty(),
                modifier = Modifier.weight(1f),
                options = listOf<Pair<String?, String>>(null to strings.pick("Toutes les communes", "كل البلديات", "All communes")) +
                    communes.map { it.first to it.second },
                onPick = { key -> onFilterChange(filter.copy(commune = key)) }
            )
        }
    }
}

@Composable
private fun <T> ChoiceButton(
    label: String,
    tag: String,
    options: List<Pair<T, String>>,
    onPick: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalDzDesignTokens.current.colors
    var open by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.surfaceCard,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag)
                .clickable(enabled = enabled) { open = true }
        ) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (enabled) colors.inkPrimary else colors.inkSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        open = false
                        onPick(value)
                    }
                )
            }
        }
    }
}

@Composable
private fun MapSourceBanner(state: BeautyMapUiState, strings: BilingualStrings, shown: Int, onRefresh: () -> Unit) {
    val colors = LocalDzDesignTokens.current.colors
    val text = when {
        state.loading -> strings.pick("Chargement des établissements…", "جارٍ تحميل المؤسسات…", "Loading establishments…")
        state.source == MapSource.SERVER -> strings.pick(
            "$shown établissement(s) affiché(s) sur ${state.places.size}.",
            "$shown مؤسسة معروضة من أصل ${state.places.size}.",
            "$shown of ${state.places.size} establishment(s) shown."
        ) + if (state.truncated) strings.pick(" Liste trop longue : coupée.", " القائمة طويلة جدًا: تم اقتطاعها.", " List too long: cut.") else ""
        state.serverFailed -> strings.pick(
            "Le serveur de test ne répond pas : salons de démonstration (positions approximatives).",
            "خادم الاختبار لا يستجيب: صالونات تجريبية (مواقع تقريبية).",
            "The test server is not answering: demo salons (approximate positions)."
        )
        state.serverEmpty -> strings.pick(
            "Aucun établissement importé sur le serveur de test : salons de démonstration (positions approximatives).",
            "لا توجد مؤسسات مستوردة في خادم الاختبار: صالونات تجريبية (مواقع تقريبية).",
            "No establishment imported on the test server yet: demo salons (approximate positions)."
        )
        else -> strings.pick(
            "Salons de démonstration (positions approximatives).",
            "صالونات تجريبية (مواقع تقريبية).",
            "Demo salons (approximate positions)."
        )
    }
    val planNote = if (state.planMissingOnServer && !state.loading) strings.pick(
        " Plan de l'Algérie pas encore installé sur le serveur de test.",
        " خريطة الجزائر غير مثبتة بعد على خادم الاختبار.",
        " The street map of Algeria is not installed on the test server yet."
    ) else ""
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).testTag("map_source_banner")
    ) {
        Icon(Icons.Filled.Info, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text + planNote, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary, modifier = Modifier.weight(1f))
        IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp).testTag("map_refresh")) {
            Icon(Icons.Filled.Refresh, contentDescription = strings.pick("Actualiser", "تحديث", "Refresh"), tint = colors.inkSecondary)
        }
    }
}

// ---------- List ----------

@Composable
private fun PlaceList(places: List<MapPlace>, nearby: List<NearbyPlace>, strings: BilingualStrings, onPick: (MapPlace) -> Unit) {
    val colors = LocalDzDesignTokens.current.colors
    val rows: List<Pair<MapPlace, Double?>> = if (nearby.isNotEmpty()) nearby.map { it.place to it.distanceKm }
    else places.sortedBy { it.name.lowercase() }.take(500).map { it to null }
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("map_place_list"),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (nearby.isNotEmpty()) {
            item {
                Text(
                    strings.pick("Les plus proches de vous", "الأقرب إليك", "Nearest to you"),
                    fontWeight = FontWeight.Bold,
                    color = colors.inkPrimary
                )
            }
        }
        if (rows.isEmpty()) {
            item {
                Text(
                    strings.pick("Aucun établissement pour ces filtres.", "لا توجد مؤسسات لهذه الاختيارات.", "No establishment for these filters."),
                    color = colors.inkSecondary
                )
            }
        }
        items(rows, key = { it.first.id }) { (place, km) ->
            PremiumCard(onClick = { onPick(place) }, contentPadding = PaddingValues(12.dp), modifier = Modifier.testTag("map_row_${place.id}")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ActivityBadge(place.activity)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(place.name, fontWeight = FontWeight.SemiBold, color = colors.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            placeSubtitle(place, strings),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (km != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(GeoMath.formatDistance(km, strings.isArabic), fontWeight = FontWeight.Bold, color = colors.accentGoldInk)
                    }
                }
            }
        }
    }
}

private fun wilayaInfo(code: Int) = AlgeriaGeoData.allWilayas.firstOrNull { it.code == code }

private fun placeSubtitle(place: MapPlace, strings: BilingualStrings): String {
    val wilaya = place.wilayaCode?.let { wilayaInfo(it) }?.let { strings.pick(it.nameFr, it.nameAr, it.nameEn) }
    val activity = place.activityLabel.ifBlank { place.activity.label(strings) }
    return listOfNotNull(activity, place.commune.ifBlank { null }, wilaya).joinToString(" · ")
}

@Composable
private fun ActivityBadge(activity: MapActivity) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(36.dp).background(Color(activity.color), CircleShape)
    ) {
        Icon(activity.icon(), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

// ---------- Card of the selected place ----------

/** What the card of the selected place needs beyond the place itself. */
class PlaceCardOffer(
    val canSeeDetails: Boolean,
    val serverSignedIn: Boolean,
    val demoServices: List<ServiceOffering>,
    val salonOffer: SalonOfferUiState?,
    val contact: CustomerContact,
    val sending: Boolean,
    val onRegister: () -> Unit,
    val onSignIn: () -> Unit,
    val onBookDemoService: (establishmentId: String, serviceId: String) -> Unit,
    val onSendBooking: (BookingRequest, () -> Unit) -> Unit,
    val onSendOrder: (OrderRequest, () -> Unit) -> Unit,
    val onOpenMyRequests: () -> Unit,
    val onRetryOffer: () -> Unit,
    val sendError: String? = null,
    val onClearSendError: () -> Unit = {},
    /** Free times of a salon for one service and one day (null: preferred time only). */
    val loadSlots: (suspend (salonId: String, day: String, serviceKey: String) -> Result<FreeSlots>)? = null
)

@Composable
private fun PlaceCard(
    place: MapPlace,
    strings: BilingualStrings,
    canSeeContacts: Boolean,
    serverContacts: Boolean,
    distanceKm: Double?,
    offer: PlaceCardOffer,
    onClose: () -> Unit,
    onCall: () -> Unit,
    onDirections: () -> Unit,
    onOpenDetail: (() -> Unit)?
) {
    val colors = LocalDzDesignTokens.current.colors
    PremiumCard(
        elevated = true,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).testTag("map_place_card")
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.Top) {
            ActivityBadge(place.activity)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(place.name, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
                Text(placeSubtitle(place, strings), style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                if (distanceKm != null) {
                    Text(
                        strings.pick("À ", "على بعد ", "") + GeoMath.formatDistance(distanceKm, strings.isArabic) +
                            strings.pick(" de vous", " منك", " away"),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accentGoldInk
                    )
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.Close, contentDescription = strings.pick("Fermer", "إغلاق", "Close"), tint = colors.inkSecondary)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (!offer.canSeeDetails) {
            // Visitors without an account: the name and the activity only, and how to get the rest.
            Text(
                strings.pick(
                    "Créez votre compte gratuit pour voir l'adresse, le téléphone, les prestations et les produits, et pour réserver ou acheter directement.",
                    "أنشئي حسابك المجاني لرؤية العنوان والهاتف والخدمات والمنتجات، وللحجز أو الشراء مباشرة.",
                    "Create your free account to see the address, phone, services and products, and to book or buy directly."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                modifier = Modifier.testTag("map_members_only_text")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MapPillButton(Icons.Filled.PersonAdd, strings.pick("Créer mon compte", "إنشاء حسابي", "Create account"), primary = true, tag = "map_register", onClick = offer.onRegister)
                MapPillButton(Icons.AutoMirrored.Filled.Login, strings.pick("Se connecter", "تسجيل الدخول", "Sign in"), primary = false, tag = "map_sign_in", onClick = offer.onSignIn)
            }
        } else {
        when {
            !canSeeContacts -> Unit
            !serverContacts -> Text(
                strings.pick(
                    "Connectez-vous au serveur de test (Profil) pour voir l'adresse et le téléphone.",
                    "سجّل الدخول إلى خادم الاختبار (الملف الشخصي) لرؤية العنوان والهاتف.",
                    "Sign in to the test server (Profile) to see the address and phone number."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
            else -> {
                if (place.address.isNotBlank()) {
                    Text(place.address, style = MaterialTheme.typography.bodySmall, color = colors.inkPrimary)
                }
                if (place.phone.isNotBlank()) {
                    Text(place.phone, style = MaterialTheme.typography.bodySmall, color = colors.inkPrimary)
                }
                val hours = place.serverSalon?.info?.openingHours.orEmpty()
                if (hours.isNotBlank()) {
                    Text(strings.pick("Horaires : ", "أوقات العمل: ", "Hours: ") + hours, style = MaterialTheme.typography.bodySmall, color = colors.inkPrimary)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (canSeeContacts && serverContacts && place.phone.isNotBlank()) {
                MapPillButton(Icons.Filled.Phone, strings.pick("Appeler", "اتصال", "Call"), primary = true, tag = "map_call", onClick = onCall)
            }
            MapPillButton(Icons.Filled.Directions, strings.pick("Itinéraire", "الاتجاهات", "Directions"), primary = false, tag = "map_directions", onClick = onDirections)
            if (onOpenDetail != null) {
                MapPillButton(Icons.Filled.Info, strings.pick("Voir le salon", "عرض الصالون", "See salon"), primary = false, tag = "map_open_detail", onClick = onOpenDetail)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        PlaceOffer(place = place, strings = strings, offer = offer)
        }
        }
    }
}

/** Services and products of the selected place, with booking and buying (registered customers). */
@Composable
private fun PlaceOffer(place: MapPlace, strings: BilingualStrings, offer: PlaceCardOffer) {
    val colors = LocalDzDesignTokens.current.colors
    val note: @Composable (String) -> Unit = { text ->
        Text(text, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary, modifier = Modifier.testTag("map_offer_note"))
    }
    val salon = place.serverSalon
    val estId = place.catalogEstablishmentId
    when {
        salon != null && !offer.serverSignedIn -> note(
            strings.pick(
                "Connectez-vous à votre compte pour voir les prestations et les produits de ce salon.",
                "سجّلي الدخول إلى حسابك لرؤية خدمات ومنتجات هذا الصالون.",
                "Sign in to your account to see this salon's services and products."
            )
        )
        salon != null -> {
            val state = offer.salonOffer?.takeIf { it.salonId == salon.id }
            val catalog = state?.catalog
            when {
                state == null || state.loading -> note(strings.pick("Chargement des prestations…", "جارٍ تحميل الخدمات…", "Loading services…"))
                state.failed || catalog == null -> {
                    note(strings.pick("Le serveur ne répond pas.", "الخادم لا يستجيب.", "The server is not answering."))
                    Spacer(modifier = Modifier.height(6.dp))
                    MapPillButton(Icons.Filled.Refresh, strings.pick("Réessayer", "إعادة المحاولة", "Retry"), primary = false, tag = "map_offer_retry", onClick = offer.onRetryOffer)
                }
                else -> ServerSalonOffer(
                    strings = strings,
                    salon = salon,
                    catalog = catalog,
                    contact = offer.contact,
                    sending = offer.sending,
                    onSendBooking = offer.onSendBooking,
                    onSendOrder = offer.onSendOrder,
                    onOpenMyRequests = offer.onOpenMyRequests,
                    sendError = offer.sendError,
                    onClearSendError = offer.onClearSendError,
                    loadSlots = offer.loadSlots
                )
            }
        }
        estId != null -> {
            if (offer.demoServices.isEmpty()) {
                note(strings.pick("Ce salon n'a pas encore publié de prestations.", "لم ينشر هذا الصالون خدمات بعد.", "This salon has not published services yet."))
            } else {
                Text(strings.pick("Prestations", "الخدمات", "Services"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
                offer.demoServices.forEach { service ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.pick(service.nameFr, service.nameAr, service.nameEn), color = colors.inkPrimary, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${service.durationMinutes} ${strings.durationMinSuffix} · " + formatDzd(service.priceDzd, strings.currencySuffix),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentGoldInk
                            )
                        }
                        MapPillButton(Icons.Filled.CalendarMonth, strings.pick("Réserver", "احجزي", "Book"), primary = true, tag = "map_book_${service.id}") {
                            offer.onBookDemoService(estId, service.id)
                        }
                    }
                }
            }
            note(strings.pick("Ce salon ne vend pas encore de produits dans l'appli.", "هذا الصالون لا يبيع منتجات في التطبيق بعد.", "This salon does not sell products in the app yet."))
        }
        else -> note(
            strings.pick(
                "Cet établissement n'est pas encore inscrit sur BEAUTIZY : ses prestations et produits ne sont pas en ligne. Vous pouvez l'appeler.",
                "هذا المحل غير مسجل في BEAUTIZY بعد: خدماته ومنتجاته غير متوفرة على الإنترنت. يمكنك الاتصال به.",
                "This place is not on BEAUTIZY yet: its services and products are not online. You can call it."
            )
        )
    }
}

@Composable
private fun MapPillButton(
    icon: ImageVector,
    label: String,
    primary: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalDzDesignTokens.current.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (primary) colors.accentGoldInk else colors.surfaceCard,
        shadowElevation = 3.dp,
        modifier = modifier.testTag(tag).clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val tint = if (primary) colors.onGoldCta else colors.inkPrimary
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, color = tint, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MapRoundButton(icon: ImageVector, label: String, tag: String, onClick: () -> Unit) {
    MapPillButton(icon = icon, label = label, primary = false, tag = tag, onClick = onClick)
}

// ---------- The map itself (MapLibre) ----------

private const val SOURCE_PLACES = "places"
private const val SOURCE_SELECTED = "selected"
private const val SOURCE_ME = "me"
private const val SOURCE_SATELLITE = "satellite"
private const val LAYER_SATELLITE = "satellite-layer"
private const val LAYER_CLUSTERS = "place-clusters"
private const val LAYER_CLUSTER_COUNT = "place-cluster-count"
private const val LAYER_PLACES = "place-icons"
private const val LAYER_NAMES = "place-names"

/** Street level: the plan's data stops at zoom 15 and is drawn sharp (vector) beyond it. */
private const val MAX_MAP_ZOOM = 19.0

/** Satellite images are about 10 m per pixel: past this zoom they are blurry. */
private const val SATELLITE_SHARP_UNTIL_ZOOM = 15.0

/** Layers of the plan that draw its own points of interest (shops, restaurants, bus stops, airports…). */
private val BASE_POINT_SOURCE_LAYERS = setOf("poi", "pois", "aerodrome_label")
private const val LAYER_SELECTED = "place-selected"
private const val LAYER_ME = "me-dot"
private const val LAYER_ME_HALO = "me-halo"

/** Centre of northern Algeria, where most people live. */
private val ALGERIA_CENTRE = LatLng(35.2, 2.6)

@Composable
private fun BeautyMapView(
    planStyleJson: String?,
    styleReady: Boolean,
    places: List<MapPlace>,
    satellite: Boolean,
    selected: MapPlace?,
    userLatitude: Double?,
    userLongitude: Double?,
    focusNearby: List<NearbyPlace>,
    onSelect: (String?) -> Unit
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val currentOnSelect by rememberUpdatedState(onSelect)

    val painters = MapActivity.entries.associateWith { rememberVectorPainter(it.icon()) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var failed by remember { mutableStateOf(false) }
    var zoom by remember { mutableStateOf(5.0) }

    val mapView = remember {
        MapTiles.prepare(context)
        val options = MapLibreMapOptions.createFromAttributes(context)
            .logoEnabled(false)
            .attributionEnabled(false)
            .camera(org.maplibre.android.camera.CameraPosition.Builder().target(ALGERIA_CENTRE).zoom(4.8).build())
            .minZoomPreference(4.0)
            .maxZoomPreference(MAX_MAP_ZOOM)
        MapView(context, options).apply { onCreate(Bundle()) }
    }

    DisposableEffect(lifecycle, mapView) {
        var started = false
        var resumed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> { mapView.onStart(); started = true }
                Lifecycle.Event.ON_RESUME -> { mapView.onResume(); resumed = true }
                Lifecycle.Event.ON_PAUSE -> { mapView.onPause(); resumed = false }
                Lifecycle.Event.ON_STOP -> { mapView.onStop(); started = false }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (resumed) mapView.onPause()
            if (started) mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapView) {
        mapView.addOnDidFailLoadingMapListener { failed = true }
        mapView.getMapAsync { m ->
            m.uiSettings.isRotateGesturesEnabled = true
            m.uiSettings.isCompassEnabled = true
            m.addOnCameraIdleListener { zoom = m.cameraPosition.zoom }
            m.addOnMapClickListener { point ->
                val screen = m.projection.toScreenLocation(point)
                val hit = m.queryRenderedFeatures(screen, LAYER_PLACES).firstOrNull()
                val id = hit?.getStringProperty("id")
                if (id != null) {
                    currentOnSelect(id)
                } else if (m.queryRenderedFeatures(screen, LAYER_CLUSTERS).isNotEmpty()) {
                    m.animateCamera(CameraUpdateFactory.newLatLngZoom(point, m.cameraPosition.zoom + 2.0))
                } else {
                    currentOnSelect(null)
                }
                true
            }
            map = m
        }
    }

    // The plan: the one installed on the test server in Algeria when there is one, else OpenFreeMap.
    // Waits for the server's answer so the map does not load a plan it will drop.
    LaunchedEffect(map, styleReady, planStyleJson) {
        val m = map ?: return@LaunchedEffect
        if (!styleReady) return@LaunchedEffect
        style = null
        val builder = if (planStyleJson != null) Style.Builder().fromJson(planStyleJson)
        else Style.Builder().fromUri(MapTiles.PLAN_STYLE)
        m.setStyle(builder) { loaded ->
            failed = false
            addMapLayers(loaded, painters, density, layoutDirection)
            style = loaded
        }
    }

    // Points of the current filters.
    LaunchedEffect(style, places) {
        val s = style ?: return@LaunchedEffect
        s.getSourceAs<GeoJsonSource>(SOURCE_PLACES)?.setGeoJson(MapGeoJson.featureCollection(places))
    }
    // Frame the places of the filters (not while "near me" or a selection drives the camera).
    LaunchedEffect(map, style, places) {
        val m = map ?: return@LaunchedEffect
        if (style == null || focusNearby.isNotEmpty() || selected != null) return@LaunchedEffect
        frame(m, places.map { LatLng(it.latitude, it.longitude) })
    }
    LaunchedEffect(style, satellite) {
        style?.getLayer(LAYER_SATELLITE)?.setProperties(PropertyFactory.visibility(if (satellite) Property.VISIBLE else Property.NONE))
    }
    LaunchedEffect(style, selected) {
        val s = style ?: return@LaunchedEffect
        val json = selected?.let { MapGeoJson.point(it.latitude, it.longitude) } ?: MapGeoJson.EMPTY
        s.getSourceAs<GeoJsonSource>(SOURCE_SELECTED)?.setGeoJson(json)
        val m = map ?: return@LaunchedEffect
        if (selected != null) {
            val zoom = maxOf(m.cameraPosition.zoom, 16.0)
            m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(selected.latitude, selected.longitude), zoom), 600)
        }
    }
    LaunchedEffect(style, userLatitude, userLongitude, focusNearby) {
        val s = style ?: return@LaunchedEffect
        val lat = userLatitude
        val lon = userLongitude
        s.getSourceAs<GeoJsonSource>(SOURCE_ME)?.setGeoJson(if (lat != null && lon != null) MapGeoJson.point(lat, lon) else MapGeoJson.EMPTY)
        val m = map ?: return@LaunchedEffect
        if (lat != null && lon != null && focusNearby.isNotEmpty()) {
            frame(m, listOf(LatLng(lat, lon)) + focusNearby.map { LatLng(it.place.latitude, it.place.longitude) })
        } else if (lat != null && lon != null && focusNearby.isEmpty() && selected == null) {
            m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), 13.0), 600)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize().testTag("beauty_map_view"))
        if (satellite && zoom > SATELLITE_SHARP_UNTIL_ZOOM && !failed) {
            Text(
                "Vue satellite floue de près : passez en Plan pour voir la rue.",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                    .background(Color(0xCC000000), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("beauty_map_satellite_blur_note")
            )
        }
        if (failed) {
            Text(
                "La carte ne se charge pas : vérifiez la connexion Internet du téléphone.",
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .background(Color(0xCC000000), RoundedCornerShape(8.dp))
                    .padding(12.dp)
            )
        }
    }
}

/** Only beauty establishments on the map: the plan's own shops, restaurants, bus stops… are hidden. */
private fun hideBaseMapPoints(style: Style) {
    style.layers.forEach { layer ->
        val sourceLayer = (layer as? SymbolLayer)?.sourceLayer
        if (sourceLayer in BASE_POINT_SOURCE_LAYERS || layer.id.startsWith("poi")) {
            layer.setProperties(PropertyFactory.visibility(Property.NONE))
        }
    }
}

private fun frame(map: MapLibreMap, points: List<LatLng>) {
    when {
        points.isEmpty() -> map.animateCamera(CameraUpdateFactory.newLatLngZoom(ALGERIA_CENTRE, 4.8), 600)
        points.size == 1 -> map.animateCamera(CameraUpdateFactory.newLatLngZoom(points[0], 13.0), 600)
        else -> {
            val bounds = LatLngBounds.Builder().includes(points).build()
            map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 90), 600)
        }
    }
}

/** Satellite (hidden at first), clusters, activity pins, the selected pin and the phone's position. */
private fun addMapLayers(
    style: Style,
    painters: Map<MapActivity, Painter>,
    density: Density,
    layoutDirection: LayoutDirection
) {
    hideBaseMapPoints(style)
    MapActivity.entries.forEach { activity ->
        style.addImage("act-${activity.code}", pinBitmap(activity, painters.getValue(activity), density, layoutDirection))
    }

    // Satellite under the labels and place names of the plan, like a "hybrid" map.
    val satellite = RasterSource(
        SOURCE_SATELLITE,
        TileSet("2.2.0", MapTiles.SATELLITE_TILES).apply {
            setMinZoom(0f)
            setMaxZoom(17f)
            attribution = MapTiles.SATELLITE_CREDIT
        },
        256
    )
    style.addSource(satellite)
    val satelliteLayer = RasterLayer(LAYER_SATELLITE, SOURCE_SATELLITE).withProperties(PropertyFactory.visibility(Property.NONE))
    val firstLabel = style.layers.firstOrNull { it is SymbolLayer }?.id
    if (firstLabel != null) style.addLayerBelow(satelliteLayer, firstLabel) else style.addLayer(satelliteLayer)

    style.addSource(
        GeoJsonSource(
            SOURCE_PLACES,
            MapGeoJson.EMPTY,
            GeoJsonOptions().withCluster(true).withClusterMaxZoom(12).withClusterRadius(48)
        )
    )
    style.addSource(GeoJsonSource(SOURCE_SELECTED, MapGeoJson.EMPTY))
    style.addSource(GeoJsonSource(SOURCE_ME, MapGeoJson.EMPTY))

    style.addLayer(
        CircleLayer(LAYER_CLUSTERS, SOURCE_PLACES)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.circleColor("#B8924A"),
                PropertyFactory.circleOpacity(0.9f),
                PropertyFactory.circleStrokeColor("#FFFFFF"),
                PropertyFactory.circleStrokeWidth(2f),
                PropertyFactory.circleRadius(
                    Expression.step(
                        Expression.get("point_count"),
                        Expression.literal(16f),
                        Expression.stop(10, 20f),
                        Expression.stop(100, 26f),
                        Expression.stop(1000, 32f)
                    )
                )
            )
    )
    style.addLayer(
        SymbolLayer(LAYER_CLUSTER_COUNT, SOURCE_PLACES)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.textField(Expression.get("point_count_abbreviated")),
                PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
                PropertyFactory.textSize(13f),
                PropertyFactory.textColor("#FFFFFF"),
                PropertyFactory.textAllowOverlap(true),
                PropertyFactory.textIgnorePlacement(true)
            )
    )
    style.addLayer(
        CircleLayer(LAYER_SELECTED, SOURCE_SELECTED).withProperties(
            PropertyFactory.circleRadius(26f),
            PropertyFactory.circleColor("#B8924A"),
            PropertyFactory.circleOpacity(0.25f),
            PropertyFactory.circleStrokeColor("#B8924A"),
            PropertyFactory.circleStrokeWidth(2f)
        )
    )
    style.addLayer(
        SymbolLayer(LAYER_PLACES, SOURCE_PLACES)
            .withFilter(Expression.not(Expression.has("point_count")))
            .withProperties(
                PropertyFactory.iconImage(Expression.concat(Expression.literal("act-"), Expression.get("a"))),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
    )
    // Salon names under the pins once the map is close enough to read them.
    style.addLayer(
        SymbolLayer(LAYER_NAMES, SOURCE_PLACES)
            .withFilter(Expression.not(Expression.has("point_count")))
            .withProperties(
                PropertyFactory.textField(Expression.get("n")),
                PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
                PropertyFactory.textSize(12f),
                PropertyFactory.textColor("#4A3A22"),
                PropertyFactory.textHaloColor("#FFFFFF"),
                PropertyFactory.textHaloWidth(1.6f),
                PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                PropertyFactory.textOffset(arrayOf(0f, 0.3f)),
                PropertyFactory.textMaxWidth(9f),
                PropertyFactory.textOptional(true)
            )
            .apply { minZoom = 14f }
    )
    style.addLayer(
        CircleLayer(LAYER_ME_HALO, SOURCE_ME).withProperties(
            PropertyFactory.circleRadius(18f),
            PropertyFactory.circleColor("#1A73E8"),
            PropertyFactory.circleOpacity(0.18f)
        )
    )
    style.addLayer(
        CircleLayer(LAYER_ME, SOURCE_ME).withProperties(
            PropertyFactory.circleRadius(7f),
            PropertyFactory.circleColor("#1A73E8"),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(2.5f)
        )
    )
}

/** A pin of the activity's colour with its white icon. */
private fun pinBitmap(activity: MapActivity, painter: Painter, density: Density, layoutDirection: LayoutDirection): android.graphics.Bitmap {
    val width = with(density) { 40.dp.toPx() }
    val height = with(density) { 51.dp.toPx() }
    val image = ImageBitmap(width.toInt(), height.toInt())
    val canvas = androidx.compose.ui.graphics.Canvas(image)
    val radius = width / 2f
    val border = with(density) { 2.dp.toPx() }
    val iconSize = with(density) { 22.dp.toPx() }
    CanvasDrawScope().draw(density, layoutDirection, canvas, Size(width, height)) {
        val tip = Path().apply {
            moveTo(width * 0.28f, radius * 1.6f)
            lineTo(width / 2f, height)
            lineTo(width * 0.72f, radius * 1.6f)
            close()
        }
        drawPath(tip, Color.White)
        drawCircle(Color.White, radius = radius, center = Offset(radius, radius))
        drawCircle(Color(activity.color), radius = radius - border, center = Offset(radius, radius))
        translate(left = radius - iconSize / 2f, top = radius - iconSize / 2f) {
            with(painter) { draw(Size(iconSize, iconSize), colorFilter = ColorFilter.tint(Color.White)) }
        }
    }
    return image.asAndroidBitmap()
}

// ---------- Phone position, calls and directions ----------

internal fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/**
 * Asks the phone for its position once, with Android's own location (no Google service in the
 * app). The position stays on the phone. Returns false when location is turned off.
 */
@SuppressLint("MissingPermission")
internal fun requestPhonePosition(context: Context, onResult: (Location?) -> Unit): Boolean {
    if (!hasLocationPermission(context)) return false
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).filter {
        try { manager.isProviderEnabled(it) } catch (_: Exception) { false }
    }
    if (providers.isEmpty()) return false

    val last = providers.mapNotNull { p -> try { manager.getLastKnownLocation(p) } catch (_: Exception) { null } }
        .maxByOrNull { it.time }
    if (last != null && System.currentTimeMillis() - last.time < 2 * 60_000L) {
        onResult(last)
        return true
    }

    val handler = Handler(Looper.getMainLooper())
    var done = false
    val listeners = mutableListOf<LocationListener>()
    fun finish(location: Location?) {
        if (done) return
        done = true
        listeners.forEach { l -> try { manager.removeUpdates(l) } catch (_: Exception) {} }
        onResult(location ?: last)
    }
    // Both providers at once: the first answer wins (network indoors, GPS outdoors).
    providers.forEach { provider ->
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) = finish(location)
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
            @Deprecated("Kept for Android versions before 10")
            @Suppress("DEPRECATION")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }
        listeners += listener
        try {
            manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
        } catch (_: Exception) {
        }
    }
    handler.postDelayed({ finish(null) }, 25_000L)
    return true
}

private fun dial(context: Context, phone: String) {
    val digits = phone.filter { it.isDigit() || it == '+' }
    if (digits.isEmpty()) return
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}

/** Opens the phone's own maps app on the place (the app chosen by the person). */
private fun openDirections(context: Context, place: MapPlace) {
    val label = Uri.encode(place.name)
    val uri = Uri.parse("geo:${place.latitude},${place.longitude}?q=${place.latitude},${place.longitude}($label)")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}
