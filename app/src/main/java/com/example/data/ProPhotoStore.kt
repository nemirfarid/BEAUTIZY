package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

/**
 * Photos the professional takes or picks for their salon gallery. Each one is resized
 * (longest side [MAX_SIDE] px), turned the right way up and kept as a JPEG in the app's private
 * folder, named after its key: the gallery row stores "file:<key>.jpg" (see [SalonCatalog]).
 */
class ProPhotoStore(private val context: Context) {
    companion object {
        const val MAX_SIDE = 1600
        /** Side of the small copy sent with each photo, for the lists. */
        const val PREVIEW_SIDE = 400
        private const val PREVIEW_MAX_BYTES = 300 * 1024
        private const val WEBP_QUALITY = 80
        private const val JPEG_QUALITY = 85
        private const val DIR = "pro_photos"
        private const val CAMERA_DIR = "camera"

        /** Small copies already decoded for the screen, so lists scroll smoothly. */
        private val previews = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
            override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
        }

        fun newKey(): String = UUID.randomUUID().toString().replace("-", "")

        /** Largest power of two that keeps the decoded picture at least [target] px on its longest side. */
        fun sampleSizeFor(width: Int, height: Int, target: Int): Int {
            var sample = 1
            val longest = maxOf(width, height)
            while (longest / (sample * 2) >= target) sample *= 2
            return sample
        }
    }

    private val dir: File get() = File(context.filesDir, DIR).apply { mkdirs() }

    fun fileFor(localKey: String): File? =
        if (SalonCatalog.isValidKey(localKey)) File(dir, localKey + SalonCatalog.PHOTO_EXTENSION) else null

    /** Address the camera app writes a new photo to (shared with it for that one photo only). */
    fun newCameraUri(): Uri {
        val cameraDir = File(context.cacheDir, CAMERA_DIR).apply { mkdirs() }
        cameraDir.listFiles()?.forEach { it.delete() }
        val file = File(cameraDir, "photo_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, context.packageName + ".photos", file)
    }

    /** Copies a photo from the gallery or the camera into the app. Returns its key, or null if unreadable. */
    fun importFrom(uri: Uri): String? {
        val resolver = context.contentResolver
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, MAX_SIDE)
            }
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
            val orientation = try {
                resolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }
            val ready = upright(fitWithin(decoded, MAX_SIDE), orientation)
            val key = newKey()
            val file = fileFor(key) ?: return null
            file.outputStream().use { ready.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            key
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    /** Keeps a picture brought back from the server. Refuses anything that is not a picture. */
    fun save(localKey: String, bytes: ByteArray): Boolean {
        val file = fileFor(localKey) ?: return false
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
        file.writeBytes(bytes)
        return true
    }

    fun read(localKey: String): ByteArray? = fileFor(localKey)?.takeIf { it.isFile }?.readBytes()

    /**
     * The photo as it is sent to the server: WebP (about half the weight of the same JPEG) and a
     * small WebP copy, [PREVIEW_SIDE] px, for the lists. Falls back to the JPEG kept on the phone
     * if the picture cannot be re-encoded.
     */
    fun forUpload(localKey: String): PhotoUpload? {
        val file = fileFor(localKey)?.takeIf { it.isFile } ?: return null
        return try {
            val bitmap = BitmapFactory.decodeFile(file.path) ?: return null
            val full = encodeWebp(bitmap, WEBP_QUALITY)
            val small = encodeWebp(fitWithin(bitmap, PREVIEW_SIDE), WEBP_QUALITY)
            PhotoUpload(full, "image/webp", ".webp", small.takeIf { it.size <= PREVIEW_MAX_BYTES })
        } catch (_: Exception) {
            PhotoUpload(file.readBytes(), "image/jpeg", ".jpg")
        } catch (_: OutOfMemoryError) {
            PhotoUpload(file.readBytes(), "image/jpeg", ".jpg")
        }
    }

    private fun encodeWebp(bitmap: Bitmap, quality: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val format = if (android.os.Build.VERSION.SDK_INT >= 30) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        if (!bitmap.compress(format, quality, out)) throw IllegalStateException("webp")
        return out.toByteArray()
    }

    fun delete(localKey: String) {
        fileFor(localKey)?.delete()
        synchronized(previews) { previews.snapshot().keys.filter { it.startsWith("$localKey@") }.forEach { previews.remove(it) } }
    }

    /** A copy of the photo about [side] px wide, for the screen. */
    fun preview(localKey: String, side: Int): Bitmap? {
        val cacheKey = "$localKey@$side"
        synchronized(previews) { previews.get(cacheKey) }?.let { return it }
        val file = fileFor(localKey)?.takeIf { it.isFile } ?: return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, side)
            }
            BitmapFactory.decodeFile(file.path, options)?.also { bitmap ->
                synchronized(previews) { previews.put(cacheKey, bitmap) }
            }
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private fun fitWithin(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxSide) return bitmap
        val scale = maxSide.toFloat() / longest
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun upright(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(270f); matrix.postScale(-1f, 1f) }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

/** Remembers, per server and account, that this phone has already taken back what the server kept. */
class CatalogDeviceFlags(context: Context) {
    private val prefs = context.getSharedPreferences("beautizy_catalog_sync", Context.MODE_PRIVATE)

    fun isReady(serverUrl: String, uid: String): Boolean = prefs.getBoolean(key(serverUrl, uid), false)

    fun markReady(serverUrl: String, uid: String) {
        prefs.edit().putBoolean(key(serverUrl, uid), true).apply()
    }

    private fun key(serverUrl: String, uid: String) = "ready|$serverUrl|$uid"
}

/**
 * The GPS position of the professional's salon (or shop), kept on the phone for each account and
 * sent to the test server with the salon. Nothing is kept for an account that never set one.
 */
class SalonPositionStore(context: Context) {
    private val prefs = context.getSharedPreferences("beautizy_salon_position", Context.MODE_PRIVATE)

    fun get(uid: String): SalonPosition? {
        if (uid.isBlank()) return null
        val lat = prefs.getString("lat|$uid", null)?.toDoubleOrNull() ?: return null
        val lon = prefs.getString("lon|$uid", null)?.toDoubleOrNull() ?: return null
        return SalonPosition.of(lat, lon)
    }

    fun set(uid: String, position: SalonPosition?) {
        if (uid.isBlank()) return
        val edit = prefs.edit()
        if (position == null) {
            edit.remove("lat|$uid").remove("lon|$uid")
        } else {
            edit.putString("lat|$uid", position.latitude.toString()).putString("lon|$uid", position.longitude.toString())
        }
        edit.apply()
    }
}
