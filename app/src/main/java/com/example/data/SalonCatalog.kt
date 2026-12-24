package com.example.data

/**
 * What a validated professional (or merchant) shows to customers on the test server: the salon
 * (or shop) card, its services, its products and its photos.
 *
 * The phone is the source: what the professional adds in their space is copied to the server
 * (server/pocketbase/pb_migrations/1766100000_beautizy_salon_catalog.js). Each item keeps the
 * identifier it has on the phone ([localKey]) so the server copy can be updated or removed.
 * A merchant's purchase price, supplier and exact stock never leave the phone.
 */
enum class SalonKind(val code: String) {
    PROFESSIONAL("PROFESSIONAL"),
    MERCHANT("MERCHANT");

    companion object {
        fun fromCode(code: String?): SalonKind = entries.find { it.code == code } ?: PROFESSIONAL
    }
}

data class SalonInfo(
    val kind: SalonKind,
    val name: String,
    val wilayaCode: Int,
    val communeName: String = "",
    val address: String = "",
    val phone: String = "",
    val openingHours: String = "",
    val workingDays: String = "",
    val bookingOpen: Boolean = false,
    /** Activity of the validated request (ProActivityType code, "HAIR_SALON"…): the map icon. */
    val activity: String = "",
    /** Where the salon is, set by the professional; null: not on the map. */
    val position: SalonPosition? = null
)

/** GPS position of a salon or shop, in decimal degrees. */
data class SalonPosition(val latitude: Double, val longitude: Double) {
    companion object {
        private val NUMBER = Regex("-?\\d{1,3}(?:[.,]\\d+)?")

        /** Rounded to 6 decimals (about 10 cm) and inside Algeria, or null. */
        fun of(latitude: Double, longitude: Double): SalonPosition? {
            if (latitude.isNaN() || longitude.isNaN()) return null
            if (!GeoMath.isInAlgeria(latitude, longitude)) return null
            return SalonPosition(round6(latitude), round6(longitude))
        }

        /**
         * Coordinates typed or pasted by the professional: "35.6971, -0.6308", "35,6971 -0,6308",
         * or a map link that holds them. Latitude and longitude typed the wrong way round are put
         * back in order. Null when no point in Algeria is found.
         */
        fun parse(text: String?): SalonPosition? {
            if (text.isNullOrBlank()) return null
            val numbers = NUMBER.findAll(text).mapNotNull { it.value.replace(',', '.').toDoubleOrNull() }.toList()
            for (i in 0 until numbers.size - 1) {
                val a = numbers[i]
                val b = numbers[i + 1]
                (of(a, b) ?: of(b, a))?.let { return it }
            }
            return null
        }

        private fun round6(value: Double): Double = Math.round(value * 1_000_000.0) / 1_000_000.0
    }
}

data class CatalogService(
    val localKey: String,
    val nameFr: String,
    val nameAr: String,
    val durationMinutes: Int,
    val priceDzd: Int,
    val available: Boolean
)

data class CatalogProduct(
    val localKey: String,
    val nameFr: String,
    val nameAr: String,
    val brand: String,
    val salePriceDzd: Int,
    val inStock: Boolean
)

/** A photo. [localKey] also names the picture file on the phone ("<localKey>.jpg"). */
data class CatalogPhoto(
    val localKey: String,
    val caption: String,
    val tag: String
)

/** Everything one professional shows, as it is on their phone. */
data class LocalCatalog(
    val salon: SalonInfo,
    val services: List<CatalogService> = emptyList(),
    val products: List<CatalogProduct> = emptyList(),
    val photos: List<CatalogPhoto> = emptyList()
)

/** A server record: its id on the server and its content. */
data class Remote<T>(val id: String, val value: T)

/** A photo on the server, with the name of its picture file there. */
data class RemotePhoto(
    val id: String,
    val photo: CatalogPhoto,
    val fileName: String,
    /** The small copy made by the phone ("" for photos sent before it existed). */
    val previewName: String = ""
)

/** A photo ready to send: the picture, its small copy for lists, and their format. */
class PhotoUpload(
    val bytes: ByteArray,
    val mimeType: String,
    val extension: String,
    val preview: ByteArray? = null
)

/** One file of a multipart request. */
class MultipartFile(val field: String, val fileName: String, val mimeType: String, val bytes: ByteArray)

/** A salon as customers see it on the test server. [loyalty]: its loyalty card, null when it offers none. */
data class ServerSalon(val id: String, val ownerId: String, val info: SalonInfo, val loyalty: LoyaltySettings? = null)

/** One professional's salon and what it offers, as kept on the server. */
data class ServerCatalog(
    val ownerId: String,
    val salon: ServerSalon?,
    val services: List<Remote<CatalogService>> = emptyList(),
    val products: List<Remote<CatalogProduct>> = emptyList(),
    val photos: List<RemotePhoto> = emptyList()
) {
    val isEmpty: Boolean get() = services.isEmpty() && products.isEmpty() && photos.isEmpty()
}

data class CatalogPublishSummary(val created: Int = 0, val updated: Int = 0, val deleted: Int = 0)

/** What has to change on the server so that it matches the phone. */
data class CatalogPlan<T>(
    val creates: List<T>,
    val updates: List<Pair<String, T>>,
    val deletes: List<String>
) {
    val isEmpty: Boolean get() = creates.isEmpty() && updates.isEmpty() && deletes.isEmpty()
}

object SalonCatalog {
    private val KEY_PATTERN = Regex("^[A-Za-z0-9_-]{1,60}$")
    private const val SERVICE_PREFIX = "svc_"
    const val PHOTO_FILE_PREFIX = "file:"
    const val PHOTO_EXTENSION = ".jpg"

    fun isValidKey(key: String): Boolean = KEY_PATTERN.matches(key)

    private val ACTIVITY_PATTERN = Regex("^[A-Z_]{1,40}$")

    /** An activity code as the server keeps it ("HAIR_SALON"). */
    fun isActivityCode(code: String): Boolean = ACTIVITY_PATTERN.matches(code)

    /**
     * Items only on the phone are created, items that differ are updated, items only on the
     * server are deleted. When the server holds the same key twice, the extra copies are deleted.
     */
    fun <T> plan(
        local: List<T>,
        remote: List<Remote<T>>,
        keyOf: (T) -> String,
        same: (T, T) -> Boolean = { a, b -> a == b }
    ): CatalogPlan<T> {
        val localByKey = LinkedHashMap<String, T>()
        local.forEach { localByKey.putIfAbsent(keyOf(it), it) }
        val remoteByKey = LinkedHashMap<String, Remote<T>>()
        val deletes = mutableListOf<String>()
        remote.forEach { r ->
            val key = keyOf(r.value)
            if (remoteByKey.containsKey(key) || !localByKey.containsKey(key)) deletes += r.id else remoteByKey[key] = r
        }
        val creates = mutableListOf<T>()
        val updates = mutableListOf<Pair<String, T>>()
        localByKey.forEach { (key, item) ->
            val existing = remoteByKey[key]
            when {
                existing == null -> creates += item
                !same(existing.value, item) -> updates += existing.id to item
            }
        }
        return CatalogPlan(creates, updates, deletes)
    }

    /** Photo pictures never change once sent: only the caption and the tag are compared. */
    fun samePhoto(a: CatalogPhoto, b: CatalogPhoto): Boolean = a.caption == b.caption && a.tag == b.tag

    // ---------- From the phone's tables ----------

    fun serviceKey(id: Int): String = "$SERVICE_PREFIX$id"

    fun serviceIdFromKey(key: String): Int? =
        key.takeIf { it.startsWith(SERVICE_PREFIX) }?.removePrefix(SERVICE_PREFIX)?.toIntOrNull()?.takeIf { it > 0 }

    fun salonFromProfile(
        profile: ProProfileEntity,
        activity: String = "",
        position: SalonPosition? = null
    ): SalonInfo = SalonInfo(
        kind = SalonKind.PROFESSIONAL,
        activity = activity,
        position = position,
        name = profile.nameFr.trim().take(120),
        wilayaCode = profile.wilayaCode.coerceIn(1, 58),
        communeName = profile.communeName.trim().take(80),
        address = profile.address.trim().take(240),
        phone = profile.phone.trim().take(40),
        openingHours = profile.openingHours.trim().take(60),
        workingDays = profile.workingDaysCsv.trim().take(60),
        bookingOpen = profile.isBookingOpen
    )

    fun shopFromRecord(
        record: ProApplicationRecord,
        communeName: String,
        position: SalonPosition? = null
    ): SalonInfo = SalonInfo(
        kind = SalonKind.MERCHANT,
        activity = record.draft.activityType?.code.orEmpty(),
        position = position,
        name = record.draft.businessName.trim().take(120),
        wilayaCode = record.draft.wilayaCode.coerceIn(1, 58),
        communeName = communeName.trim().take(80),
        address = record.draft.address.trim().take(240),
        phone = record.draft.phone.trim().take(40)
    )

    fun servicesFrom(rows: List<CustomServiceEntity>): List<CatalogService> = rows.map {
        CatalogService(
            localKey = serviceKey(it.id),
            nameFr = it.nameFr.trim().take(120),
            nameAr = it.nameAr.trim().take(120),
            durationMinutes = it.durationMinutes.coerceIn(5, 600),
            priceDzd = it.priceDzd.coerceIn(0, 10_000_000),
            available = it.isAvailable
        )
    }

    /** Only the merchant's own active products; their purchase price and supplier stay on the phone. */
    fun productsFrom(rows: List<MerchantProductEntity>): List<CatalogProduct> = rows
        .filter { it.isActive && !it.isDemoRecord && isValidKey(it.productId) }
        .map {
            CatalogProduct(
                localKey = it.productId,
                nameFr = it.nameFr.trim().take(120),
                nameAr = it.nameAr.trim().take(120),
                brand = it.brand.trim().take(80),
                salePriceDzd = it.salePriceDzd.coerceIn(0, 10_000_000),
                inStock = it.stockQuantity > 0
            )
        }

    /** Only real photos taken or chosen on the phone; the app's own pictures are not sent. */
    fun photosFrom(rows: List<ProGalleryEntity>): List<CatalogPhoto> = rows.mapNotNull { row ->
        val key = photoKeyOf(row.drawableKey) ?: return@mapNotNull null
        CatalogPhoto(localKey = key, caption = row.captionFr.trim().take(120), tag = row.tag.trim().take(40))
    }

    /** "file:<key>.jpg" -> "<key>", or null for one of the app's own pictures. */
    fun photoKeyOf(drawableKey: String): String? {
        if (!drawableKey.startsWith(PHOTO_FILE_PREFIX)) return null
        val name = drawableKey.removePrefix(PHOTO_FILE_PREFIX)
        if (!name.endsWith(PHOTO_EXTENSION)) return null
        return name.removeSuffix(PHOTO_EXTENSION).takeIf { isValidKey(it) }
    }

    fun photoDrawableKey(localKey: String): String = "$PHOTO_FILE_PREFIX$localKey$PHOTO_EXTENSION"

    // ---------- Back to the phone (new install) ----------

    fun serviceRow(item: CatalogService, establishmentId: String): CustomServiceEntity = CustomServiceEntity(
        id = serviceIdFromKey(item.localKey) ?: 0,
        establishmentId = establishmentId,
        nameFr = item.nameFr,
        nameAr = item.nameAr,
        categoryId = "cat_coiffure",
        durationMinutes = item.durationMinutes,
        priceDzd = item.priceDzd,
        isAvailable = item.available
    )

    /**
     * The server does not keep the purchase price, supplier or exact stock: a product brought
     * back shows a stock of 1 (in stock) or 0, to be corrected by the merchant.
     */
    fun productRow(item: CatalogProduct, ownerUid: String, shopId: String): MerchantProductEntity = MerchantProductEntity(
        productId = item.localKey,
        sku = "DZ-PRD-" + item.localKey.takeLast(3).uppercase(),
        categoryId = "pcat_serums",
        nameFr = item.nameFr,
        nameAr = item.nameAr,
        nameEn = item.nameFr,
        brand = item.brand,
        supplierName = "",
        costPriceDzd = 0,
        salePriceDzd = item.salePriceDzd,
        stockQuantity = if (item.inStock) 1 else 0,
        minStockAlert = 5,
        drawableKey = "elixir",
        isActive = true,
        isDemoRecord = false,
        ownerUid = ownerUid,
        shopId = shopId
    )

    fun photoRow(item: CatalogPhoto, ownerUid: String, establishmentId: String): ProGalleryEntity = ProGalleryEntity(
        captionFr = item.caption,
        captionAr = item.caption,
        captionEn = item.caption,
        tag = item.tag,
        drawableKey = photoDrawableKey(item.localKey),
        ownerUid = ownerUid,
        establishmentId = establishmentId
    )

    // ---------- Upload ----------

    /** multipart/form-data body with text fields and one picture. */
    fun multipartBody(
        boundary: String,
        fields: Map<String, String>,
        fileField: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): ByteArray = multipartBody(boundary, fields, listOf(MultipartFile(fileField, fileName, mimeType, bytes)))

    fun multipartBody(boundary: String, fields: Map<String, String>, files: List<MultipartFile>): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        fun line(text: String) = out.write((text + "\r\n").toByteArray(Charsets.UTF_8))
        fields.forEach { (name, value) ->
            line("--$boundary")
            line("Content-Disposition: form-data; name=\"$name\"")
            line("")
            line(value)
        }
        files.forEach { file ->
            line("--$boundary")
            line("Content-Disposition: form-data; name=\"${file.field}\"; filename=\"${file.fileName}\"")
            line("Content-Type: ${file.mimeType}")
            line("")
            out.write(file.bytes)
            line("")
        }
        line("--$boundary--")
        return out.toByteArray()
    }
}
