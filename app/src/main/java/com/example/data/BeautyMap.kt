package com.example.data

import java.text.Normalizer
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Map of beauty establishments (« Carte des salons »).
 *
 * Everything here is plain Kotlin so it can be tested on the JVM: activities and their icons,
 * the places shown on the map, filters by wilaya / commune / activity, the nearest places to the
 * phone's position, and the GeoJSON handed to the map. The phone's position is only used here,
 * on the phone: it is never sent anywhere.
 */

/** Activity of an establishment: one icon and one colour on the map. */
enum class MapActivity(
    val code: String,
    val labelFr: String,
    val labelAr: String,
    val labelEn: String,
    /** Pin colour (ARGB). */
    val color: Long
) {
    COIFFURE("coiffure", "Coiffure", "حلاقة نسائية", "Hair salon", 0xFFC9A24DL),
    BARBIER("barbier", "Barbier", "حلاق رجالي", "Barber", 0xFF4F6D8AL),
    ESTHETIQUE("esthetique", "Esthétique", "تجميل وعناية", "Beauty institute", 0xFFB76E79L),
    ONGLERIE("onglerie", "Onglerie", "عناية بالأظافر", "Nails", 0xFFD0567DL),
    HAMMAM_SPA("hammam_spa", "Hammam & spa", "حمام وسبا", "Hammam & spa", 0xFF3E8E7EL),
    MAQUILLAGE("maquillage", "Maquillage & mariée", "مكياج وعرائس", "Make-up & bridal", 0xFF8E5BB5L),
    COSMETIQUES("cosmetiques", "Cosmétiques & parfums", "مستحضرات وعطور", "Cosmetics & perfume", 0xFFE08A3CL),
    AUTRE("autre", "Autre", "أخرى", "Other", 0xFF7A7A7AL);

    companion object {
        fun fromCode(code: String?): MapActivity = entries.firstOrNull { it.code == code } ?: AUTRE

        /** Activity of a validated request (ProActivityType code) → map activity. */
        fun fromProActivity(code: String?, kind: SalonKind = SalonKind.PROFESSIONAL): MapActivity =
            when (ProActivityType.fromCode(code)) {
                ProActivityType.HAIR_SALON -> COIFFURE
                ProActivityType.BARBER -> BARBIER
                ProActivityType.BEAUTY_INSTITUTE, ProActivityType.HOME_BEAUTICIAN -> ESTHETIQUE
                ProActivityType.NAIL_BAR -> ONGLERIE
                ProActivityType.SPA_HAMMAM -> HAMMAM_SPA
                ProActivityType.MAKEUP_ARTIST -> MAQUILLAGE
                ProActivityType.COSMETICS_SHOP, ProActivityType.PERFUMERY, ProActivityType.BEAUTY_WHOLESALER -> COSMETIQUES
                null -> if (kind == SalonKind.MERCHANT) COSMETIQUES else AUTRE
            }

        /** Category of the demo catalogue → activity. */
        fun fromCategoryId(categoryId: String?): MapActivity = when (categoryId) {
            "cat_coiffure" -> COIFFURE
            "cat_barbier" -> BARBIER
            "cat_visage" -> ESTHETIQUE
            "cat_onglerie" -> ONGLERIE
            "cat_hammam" -> HAMMAM_SPA
            "cat_mariage" -> MAQUILLAGE
            else -> AUTRE
        }

        // Checked in this order: "salon de coiffure homme" is a barber, "spa ongles" is nails.
        private val keywords: List<Pair<MapActivity, List<String>>> = listOf(
            BARBIER to listOf("barbier", "barber", "coiffeur homme", "coiffure homme", "homme", "حلاق رجال", "رجالي"),
            ONGLERIE to listOf("onglerie", "ongle", "manucure", "pedicure", "nail", "اظافر", "أظافر", "مانيكير"),
            HAMMAM_SPA to listOf("hammam", "spa", "sauna", "massage", "حمام", "سبا", "تدليك"),
            MAQUILLAGE to listOf("maquill", "make up", "makeup", "mariee", "mariage", "bridal", "henne", "مكياج", "عروس", "عرائس", "حنة"),
            COSMETIQUES to listOf("cosmet", "parfum", "parfumerie", "boutique", "magasin", "produit", "مستحضرات", "عطور", "عطر", "متجر"),
            ESTHETIQUE to listOf("esthet", "institut", "beaute", "soin", "visage", "epilation", "laser", "تجميل", "عناية", "بشرة"),
            COIFFURE to listOf("coiff", "hair", "salon", "brushing", "تصفيف", "كوافير", "حلاقة")
        )

        // Keywords normalised once (normalising them for every establishment made a list of
        // 20 000 slow to read on a phone).
        private val normalizedKeywords: List<Pair<MapActivity, List<String>>> by lazy {
            keywords.map { (activity, words) -> activity to words.map { MapText.normalize(it) } }
        }

        // A file has only a few different activity texts: each is worked out once.
        private val byText = java.util.concurrent.ConcurrentHashMap<String, MapActivity>()

        /** Free text of the owner's file ("Salon de coiffure dame", "حمام", "Onglerie"…) → activity. */
        fun fromText(raw: String?): MapActivity {
            val key = raw?.trim().orEmpty()
            if (key.isEmpty()) return AUTRE
            byText[key]?.let { return it }
            val found = compute(key)
            if (byText.size < 1_000) byText[key] = found
            return found
        }

        private fun compute(raw: String): MapActivity {
            val text = MapText.normalize(raw)
            if (text.isEmpty()) return AUTRE
            entries.firstOrNull { it.code == text.replace(' ', '_') }?.let { return it }
            for ((activity, words) in normalizedKeywords) {
                if (words.any { text.contains(it) }) return activity
            }
            return AUTRE
        }
    }
}

/** One establishment on the map. [phone] and [address] are empty when the viewer may not see them. */
data class MapPlace(
    val id: String,
    val name: String,
    val activity: MapActivity,
    /** The activity as written in the owner's file, shown in the card. */
    val activityLabel: String,
    val wilayaCode: Int?,
    val commune: String,
    val address: String,
    val phone: String,
    val latitude: Double,
    val longitude: Double,
    val isDemo: Boolean = false,
    /** Id of the demo catalogue's establishment, to open its full page. */
    val catalogEstablishmentId: String? = null,
    /** A validated professional's salon of the test server, to open its page. */
    val serverSalon: ServerSalon? = null,
    /** Added from the owner's list and not yet confirmed by the establishment itself. */
    val toConfirm: Boolean = false
)

/** Text helpers: accents, case and spacing do not matter when comparing names. */
object MapText {
    fun normalize(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        val noMarks = decomposed.replace(MARKS, "")
        return noMarks.lowercase(Locale.ROOT)
            .replace('’', ' ').replace('\'', ' ').replace('-', ' ').replace('_', ' ')
            .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
            .replace(SPACES, " ")
            .trim()
    }

    // Compiled once, not for every name.
    private val MARKS = Regex("\\p{M}+")
    private val SPACES = Regex("\\s+")
}

object GeoMath {
    private const val EARTH_RADIUS_KM = 6371.0088

    /** Great-circle distance in kilometres. */
    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /** Rough box around Algeria: a point outside it is a typing mistake (swapped columns, missing minus…). */
    fun isInAlgeria(lat: Double, lon: Double): Boolean = lat in 18.9..37.3 && lon in -8.8..12.1

    /** "1,2 km", "350 m", "12 km". */
    fun formatDistance(km: Double, arabic: Boolean = false): String {
        val text = when {
            km < 1.0 -> "${(km * 1000).toInt().coerceAtLeast(10) / 10 * 10} " + if (arabic) "م" else "m"
            km < 10.0 -> String.format(Locale.FRANCE, "%.1f", km) + " " + if (arabic) "كم" else "km"
            else -> "${km.toInt()} " + if (arabic) "كم" else "km"
        }
        return text
    }
}

/** Wilaya written in the owner's file ("31", "Oran", "وهران", "31 - Oran") → its code. */
object WilayaResolver {
    private val byName: Map<String, Int> by lazy {
        val map = HashMap<String, Int>()
        AlgeriaGeoData.allWilayas.forEach { w ->
            listOf(w.nameFr, w.nameAr, w.nameEn).forEach { map[MapText.normalize(it)] = w.code }
        }
        // Common spellings of the files people keep.
        map["alger centre"] = 16
        map["algiers"] = 16
        map["el djazair"] = 16
        map["bejaia"] = 6
        map["tizi ouzou"] = 15
        map["sidi bel abbes"] = 22
        map["msila"] = 28
        map
    }

    fun resolve(raw: String?): Int? {
        val text = MapText.normalize(raw)
        if (text.isEmpty()) return null
        val leadingNumber = Regex("^(\\d{1,2})\\b").find(text)?.groupValues?.get(1)?.toIntOrNull()
        if (leadingNumber != null && leadingNumber in 1..58) return leadingNumber
        byName[text]?.let { return it }
        val withoutCode = text.replace(Regex("^\\d+\\s*"), "").trim()
        byName[withoutCode]?.let { return it }
        return null
    }
}

/** What the person chose to see on the map. */
data class MapFilter(
    val wilayaCode: Int? = null,
    /** Normalised commune name ([MapText.normalize]). */
    val commune: String? = null,
    val activities: Set<MapActivity> = emptySet(),
    val query: String = ""
) {
    val isEmpty: Boolean get() = wilayaCode == null && commune == null && activities.isEmpty() && query.isBlank()
}

data class NearbyPlace(val place: MapPlace, val distanceKm: Double)

object MapFilters {
    fun apply(places: List<MapPlace>, filter: MapFilter): List<MapPlace> {
        val query = MapText.normalize(filter.query)
        return places.filter { p ->
            (filter.wilayaCode == null || p.wilayaCode == filter.wilayaCode) &&
                (filter.commune == null || MapText.normalize(p.commune) == filter.commune) &&
                (filter.activities.isEmpty() || p.activity in filter.activities) &&
                (query.isEmpty() || MapText.normalize(p.name).contains(query) ||
                    MapText.normalize(p.commune).contains(query) ||
                    MapText.normalize(p.activityLabel).contains(query))
        }
    }

    /** Communes that have at least one establishment in this wilaya: (normalised key, name as written). */
    fun communesOf(places: List<MapPlace>, wilayaCode: Int): List<Pair<String, String>> =
        places.asSequence()
            .filter { it.wilayaCode == wilayaCode && it.commune.isNotBlank() }
            .groupBy { MapText.normalize(it.commune) }
            .map { (key, group) -> key to group.groupingBy { it.commune.trim() }.eachCount().maxByOrNull { it.value }!!.key }
            .sortedBy { it.first }
            .toList()

    /** Wilayas that have at least one establishment, with how many. */
    fun wilayaCounts(places: List<MapPlace>): Map<Int, Int> =
        places.mapNotNull { it.wilayaCode }.groupingBy { it }.eachCount()

    /** Nearest places first. [maxKm] drops what is too far for "near me". */
    fun nearest(places: List<MapPlace>, lat: Double, lon: Double, limit: Int = 20, maxKm: Double? = null): List<NearbyPlace> =
        places.asSequence()
            .map { NearbyPlace(it, GeoMath.distanceKm(lat, lon, it.latitude, it.longitude)) }
            .filter { maxKm == null || it.distanceKm <= maxKm }
            .sortedBy { it.distanceKm }
            .take(limit)
            .toList()
}

/** GeoJSON for the map's source: only what the map draws (id, activity, name). */
object MapGeoJson {
    fun featureCollection(places: List<MapPlace>): String {
        val sb = StringBuilder(places.size * 140 + 40)
        sb.append("{\"type\":\"FeatureCollection\",\"features\":[")
        places.forEachIndexed { i, p ->
            if (i > 0) sb.append(',')
            sb.append("{\"type\":\"Feature\",\"geometry\":{\"type\":\"Point\",\"coordinates\":[")
                .append(p.longitude).append(',').append(p.latitude).append("]},\"properties\":{\"id\":")
            appendString(sb, p.id)
            sb.append(",\"a\":")
            appendString(sb, p.activity.code)
            sb.append(",\"n\":")
            appendString(sb, p.name)
            sb.append("}}")
        }
        sb.append("]}")
        return sb.toString()
    }

    fun point(lat: Double, lon: Double): String =
        "{\"type\":\"FeatureCollection\",\"features\":[{\"type\":\"Feature\",\"geometry\":{\"type\":\"Point\",\"coordinates\":[$lon,$lat]},\"properties\":{}}]}"

    const val EMPTY = "{\"type\":\"FeatureCollection\",\"features\":[]}"

    private fun appendString(sb: StringBuilder, value: String) {
        sb.append('"')
        for (c in value) {
            when {
                c == '"' -> sb.append("\\\"")
                c == '\\' -> sb.append("\\\\")
                c == '\n' -> sb.append("\\n")
                c == '\r' -> sb.append("\\r")
                c == '\t' -> sb.append("\\t")
                c < ' ' -> sb.append(String.format(Locale.ROOT, "\\u%04x", c.code))
                else -> sb.append(c)
            }
        }
        sb.append('"')
    }
}

/**
 * Demo establishments of the catalogue, placed at the centre of their commune (approximate,
 * marked [DÉMO]). They are shown only when no real list is available.
 */
object DemoMapPlaces {
    // Approximate centre of each demo salon's commune.
    private val communeCentres: Map<String, Pair<Double, Double>> = mapOf(
        "bir el djir" to (35.7206 to -0.5480),
        "oran" to (35.6976 to -0.6337),
        "ain el turk" to (35.7436 to -0.7697),
        "es senia" to (35.6480 to -0.6230),
        "hydra" to (36.7446 to 3.0326),
        "tlemcen" to (34.8828 to -1.3167),
        "constantine" to (36.3650 to 6.6147)
    )

    /** Same order as the catalogue; a salon whose commune centre is unknown is left out. */
    fun all(): List<MapPlace> = BeautizyCatalog.establishments.mapNotNull { est ->
        val centre = communeCentres[MapText.normalize(est.communeNameFr)] ?: return@mapNotNull null
        val activity = MapActivity.fromCategoryId(est.categoryIds.firstOrNull())
        MapPlace(
            id = "demo_${est.id}",
            name = est.nameFr,
            activity = activity,
            activityLabel = activity.labelFr,
            wilayaCode = est.wilayaCode,
            commune = est.communeNameFr,
            address = est.addressFr,
            phone = est.phone,
            latitude = centre.first,
            longitude = centre.second,
            isDemo = true,
            catalogEstablishmentId = est.id
        )
    }
}
