package com.example

import com.example.data.DemoMapPlaces
import com.example.data.GeoMath
import com.example.data.MapActivity
import com.example.data.MapFilter
import com.example.data.MapFilters
import com.example.data.MapGeoJson
import com.example.data.MapPlace
import com.example.data.MapText
import com.example.data.PocketBaseTestServer
import com.example.data.WilayaResolver
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Map of establishments: activities, filters, "near me", GeoJSON and what the app reads from the test server. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BeautyMapTest {

    private fun place(
        id: String,
        name: String,
        activity: MapActivity,
        wilaya: Int?,
        commune: String,
        lat: Double,
        lon: Double
    ) = MapPlace(id, name, activity, activity.labelFr, wilaya, commune, "", "", lat, lon)

    private val places = listOf(
        place("a", "[TEST] Salon A", MapActivity.COIFFURE, 31, "Oran", 35.6976, -0.6337),
        place("b", "[TEST] Barbier B", MapActivity.BARBIER, 31, "Bir El Djir", 35.7206, -0.5480),
        place("c", "[TEST] Hammam C", MapActivity.HAMMAM_SPA, 16, "Hydra", 36.7446, 3.0326),
        place("d", "[TEST] Onglerie D", MapActivity.ONGLERIE, 31, "ORAN ", 35.70, -0.64)
    )

    @Test
    fun activityIsReadFromTheOwnersWords() {
        assertEquals(MapActivity.BARBIER, MapActivity.fromText("Salon de coiffure homme"))
        assertEquals(MapActivity.COIFFURE, MapActivity.fromText("Coiffure dame"))
        assertEquals(MapActivity.ONGLERIE, MapActivity.fromText("Onglerie & manucure"))
        assertEquals(MapActivity.HAMMAM_SPA, MapActivity.fromText("Hammam"))
        assertEquals(MapActivity.HAMMAM_SPA, MapActivity.fromText("حمام"))
        assertEquals(MapActivity.COIFFURE, MapActivity.fromText("حلاقة نسائية"))
        assertEquals(MapActivity.BARBIER, MapActivity.fromText("حلاق رجالي"))
        assertEquals(MapActivity.MAQUILLAGE, MapActivity.fromText("Maquillage mariée"))
        assertEquals(MapActivity.COSMETIQUES, MapActivity.fromText("Parfumerie"))
        assertEquals(MapActivity.ESTHETIQUE, MapActivity.fromText("Institut de beauté"))
        assertEquals(MapActivity.HAMMAM_SPA, MapActivity.fromText("hammam_spa"))
        assertEquals(MapActivity.AUTRE, MapActivity.fromText(""))
        assertEquals(MapActivity.AUTRE, MapActivity.fromText("Pharmacie"))
    }

    @Test
    fun distanceAndAlgeriaBounds() {
        val km = GeoMath.distanceKm(35.6976, -0.6337, 36.7538, 3.0588)
        assertTrue("Oran-Alger ≈ 355 km, got $km", km in 340.0..370.0)
        assertEquals(0.0, GeoMath.distanceKm(35.0, 1.0, 35.0, 1.0), 1e-9)
        assertTrue(GeoMath.isInAlgeria(35.69, -0.63))
        assertFalse(GeoMath.isInAlgeria(48.85, 2.35))
        assertFalse(GeoMath.isInAlgeria(-0.63, 35.69))
    }

    @Test
    fun filtersByWilayaCommuneActivityAndText() {
        assertEquals(listOf("a", "b", "d"), MapFilters.apply(places, MapFilter(wilayaCode = 31)).map { it.id })
        assertEquals(
            listOf("a", "d"),
            MapFilters.apply(places, MapFilter(wilayaCode = 31, commune = MapText.normalize("oran"))).map { it.id }
        )
        assertEquals(
            listOf("b", "c"),
            MapFilters.apply(places, MapFilter(activities = setOf(MapActivity.BARBIER, MapActivity.HAMMAM_SPA))).map { it.id }
        )
        assertEquals(listOf("c"), MapFilters.apply(places, MapFilter(query = "hydra")).map { it.id })
        assertEquals(places, MapFilters.apply(places, MapFilter()))
        assertTrue(MapFilter().isEmpty)
    }

    @Test
    fun communesAndWilayaCounts() {
        val communes = MapFilters.communesOf(places, 31)
        assertEquals(listOf("bir el djir", "oran"), communes.map { it.first })
        assertEquals(mapOf(31 to 3, 16 to 1), MapFilters.wilayaCounts(places))
    }

    @Test
    fun nearestComesFirstAndFarOnesAreDropped() {
        val near = MapFilters.nearest(places, 35.6976, -0.6337, limit = 10, maxKm = 50.0)
        assertEquals("a", near.first().place.id)
        assertFalse(near.any { it.place.id == "c" })
        assertTrue(near.zipWithNext().all { (x, y) -> x.distanceKm <= y.distanceKm })
        assertEquals(2, MapFilters.nearest(places, 35.6976, -0.6337, limit = 2).size)
    }

    @Test
    fun geoJsonCarriesOnlyWhatTheMapDrawsAndEscapesText() {
        val tricky = place("x\"1", "Salon \"Lina\"\n\\ test", MapActivity.COIFFURE, 31, "Oran", 35.7, -0.6)
            .copy(phone = "0555000000", address = "1 rue secrète")
        val json = JSONObject(MapGeoJson.featureCollection(listOf(tricky)))
        val feature = json.getJSONArray("features").getJSONObject(0)
        val props = feature.getJSONObject("properties")
        assertEquals("x\"1", props.getString("id"))
        assertEquals("Salon \"Lina\"\n\\ test", props.getString("n"))
        assertEquals("coiffure", props.getString("a"))
        assertFalse(props.has("phone"))
        assertFalse(json.toString().contains("0555000000"))
        val coords = feature.getJSONObject("geometry").getJSONArray("coordinates")
        assertEquals(-0.6, coords.getDouble(0), 1e-9)
        assertEquals(35.7, coords.getDouble(1), 1e-9)
        assertEquals(0, JSONObject(MapGeoJson.EMPTY).getJSONArray("features").length())
    }

    @Test
    fun wilayaIsReadFromCodeOrName() {
        assertEquals(16, WilayaResolver.resolve("16 - Alger"))
        assertEquals(31, WilayaResolver.resolve("Oran"))
        assertEquals(31, WilayaResolver.resolve("31"))
        assertEquals(16, WilayaResolver.resolve("الجزائر"))
        assertNull(WilayaResolver.resolve(""))
        assertNull(WilayaResolver.resolve("99"))
    }

    @Test
    fun demoPlacesAreMarkedAndInAlgeria() {
        val demo = DemoMapPlaces.all()
        assertEquals(7, demo.size)
        assertTrue(demo.all { it.isDemo && it.catalogEstablishmentId != null })
        assertTrue(demo.all { GeoMath.isInAlgeria(it.latitude, it.longitude) })
        assertEquals(demo.size, demo.map { it.id }.toSet().size)
    }

    @Test
    fun serverRowsOutsideAlgeriaOrWithoutNameAreSkipped() {
        val ok = PocketBaseTestServer.parseEstablishment(
            JSONObject("""{"id":"r1","nom":" [TEST] Salon ","activite":"Barbier","wilaya":31,"commune":"Oran","latitude":35.7,"longitude":-0.63}""")
        )!!
        assertEquals("[TEST] Salon", ok.name)
        assertEquals(MapActivity.BARBIER, ok.activity)
        assertEquals(31, ok.wilayaCode)
        assertEquals("", ok.phone)
        assertNull(PocketBaseTestServer.parseEstablishment(JSONObject("""{"id":"r2","nom":"X","latitude":48.8,"longitude":2.3}""")))
        assertNull(PocketBaseTestServer.parseEstablishment(JSONObject("""{"id":"r3","nom":"","latitude":35.7,"longitude":-0.6}""")))
        assertNull(PocketBaseTestServer.parseEstablishment(JSONObject("""{"id":"r4","nom":"Y"}""")))
        val noWilaya = PocketBaseTestServer.parseEstablishment(
            JSONObject("""{"id":"r5","nom":"Z","wilaya":0,"latitude":35.7,"longitude":-0.6}""")
        )!!
        assertNull(noWilaya.wilayaCode)
        assertFalse(noWilaya.toConfirm)
    }

    @Test
    fun newWilayaFallsBackToFormerOneAndToConfirmIsRead() {
        val p = PocketBaseTestServer.parseEstablishment(
            JSONObject("""{"id":"r6","nom":"Salon","wilaya":68,"wilaya58":28,"latitude":35.21,"longitude":4.17,"aConfirmer":true}""")
        )!!
        assertEquals(28, p.wilayaCode)
        assertTrue(p.toConfirm)
        val old = PocketBaseTestServer.parseEstablishment(
            JSONObject("""{"id":"r7","nom":"Salon","wilaya":31,"wilaya58":31,"latitude":35.7,"longitude":-0.6}""")
        )!!
        assertEquals(31, old.wilayaCode)
    }
}
