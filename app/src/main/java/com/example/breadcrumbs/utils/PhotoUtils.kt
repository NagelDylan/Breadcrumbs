package com.example.breadcrumbs.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.location.Address
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.example.breadcrumbs.domain.Photo
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlin.math.*

data class PhotoStats(
    val distanceKm: Double,
    val photoCount: Int,
    val dateRange: String
)

data class PhotoMetadata(
    val latitude: Double?,
    val longitude: Double?,
    val capturedAtEpochMillis: Long?,
)

object PhotoUtils {
    /**
     * Extract EXIF metadata (location and date) from photo URI
     */
    fun extractPhotoMetadata(context: Context, uri: Uri): PhotoMetadata {
        var latitude: Double? = null
        var longitude: Double? = null
        var capturedAtEpochMillis: Long? = null

        try {
            Log.d("PhotoUtils", "Attempting to extract EXIF from URI: $uri")

            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val exif = ExifInterface(inputStream)

                // Log EXIF tags for debugging
                val gpsLat = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE)
                val gpsLatRef = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE_REF)
                val gpsLon = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE)
                val gpsLonRef = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF)

                Log.d("PhotoUtils", "GPS Latitude: $gpsLat, Ref: $gpsLatRef")
                Log.d("PhotoUtils", "GPS Longitude: $gpsLon, Ref: $gpsLonRef")

                // standard method of extracting GPS coordinates first
                val latLong = FloatArray(2)
                if (exif.getLatLong(latLong)) {
                    latitude = latLong[0].toDouble()
                    longitude = latLong[1].toDouble()
                    Log.d("PhotoUtils", "Extracted GPS via getLatLong: lat=$latitude, lon=$longitude")
                } else if (gpsLat != null && gpsLon != null) {
                    // Manually parse GPS coordinates
                    try {
                        latitude = convertRationalLatLonToDouble(gpsLat, gpsLatRef)
                        longitude = convertRationalLatLonToDouble(gpsLon, gpsLonRef)
                        Log.d("PhotoUtils", "Manually extracted GPS: lat=$latitude, lon=$longitude")
                    } catch (e: Exception) {
                        Log.e("PhotoUtils", "Error manually parsing GPS: ${e.message}")
                    }
                } else {
                    Log.d("PhotoUtils", "No GPS data found in EXIF")
                }

                capturedAtEpochMillis = extractCapturedAtEpochMillis(exif)
            }
        } catch (e: Exception) {
            Log.e("PhotoUtils", "Error reading EXIF: ${e.message}", e)
        }

        if (capturedAtEpochMillis == null) {
            capturedAtEpochMillis = queryCapturedAtEpochMillis(context, uri)
        }

        return PhotoMetadata(latitude, longitude, capturedAtEpochMillis)
    }

    fun createThumbnailBytes(
        context: Context,
        uri: Uri,
        maxEdge: Int = 640,
        quality: Int = 72,
    ): ByteArray {
        val bitmap = decodeScaledBitmap(context, uri, maxEdge)
            ?: throw IllegalStateException("Unable to decode photo for thumbnail: $uri")

        return ByteArrayOutputStream().use { output ->
            val compressed = bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
            bitmap.recycle()

            check(compressed) { "Failed to encode thumbnail for $uri" }
            output.toByteArray()
        }
    }

    fun createMediumBytes(
        context: Context,
        uri: Uri,
        maxEdge: Int = 1500,
        quality: Int = 80,
    ): ByteArray {
        val bitmap = decodeScaledBitmap(context, uri, maxEdge)
            ?: throw IllegalStateException("Unable to decode photo for medium size: $uri")

        return ByteArrayOutputStream().use { output ->
            val compressed = bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
            bitmap.recycle()

            check(compressed) { "Failed to encode medium image for $uri" }
            output.toByteArray()
        }
    }

    suspend fun resolveCountryCode(
        context: Context,
        latitude: Double,
        longitude: Double,
    ): String? {
        if (!Geocoder.isPresent()) return null

        return try {
            val geocoder = Geocoder(context, Locale.US)
            val countryCode =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { continuation ->
                        geocoder.getFromLocation(
                            latitude,
                            longitude,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (continuation.isActive) {
                                        continuation.resume(addresses.firstOrNull()?.countryCode)
                                    }
                                }

                                override fun onError(errorMessage: String?) {
                                    if (continuation.isActive) {
                                        continuation.resume(null)
                                    }
                                }
                            },
                        )
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)
                        ?.firstOrNull()
                        ?.countryCode
                }

            countryCode
                ?.trim()
                ?.uppercase(Locale.US)
                ?.takeIf { it.length == 2 }
        } catch (e: Exception) {
            Log.e("PhotoUtils", "Reverse geocoding failed: ${e.message}", e)
            null
        }
    }

    fun formatCapturedAt(epochMillis: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone("UTC")
        return formatter.format(Date(epochMillis))
    }

    /**
     * Convert GPS coordinate from EXIF format to decimal degrees
     * EXIF format: "41/1,53/1,2874/100" (degrees/1, minutes/1, seconds/100)
     */
    private fun convertRationalLatLonToDouble(rationalString: String, ref: String?): Double {
        val parts = rationalString.split(",")

        val degrees = parts[0].split("/").let { it[0].toDouble() / it[1].toDouble() }
        val minutes = if (parts.size > 1) parts[1].split("/").let { it[0].toDouble() / it[1].toDouble() } else 0.0
        val seconds = if (parts.size > 2) parts[2].split("/").let { it[0].toDouble() / it[1].toDouble() } else 0.0

        var result = degrees + (minutes / 60.0) + (seconds / 3600.0)

        // Apply reference (N/S for latitude, E/W for longitude)
        if (ref == "S" || ref == "W") {
            result = -result
        }

        return result
    }

    private fun extractCapturedAtEpochMillis(exif: ExifInterface): Long? {
        val dateTimeOriginal =
            exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME)

        val offset =
            exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_DIGITIZED)
                ?: exif.getAttribute(ExifInterface.TAG_OFFSET_TIME)

        if (dateTimeOriginal == null) {
            Log.d("PhotoUtils", "No date found in EXIF")
            return null
        }

        return try {
            if (!offset.isNullOrBlank()) {
                SimpleDateFormat("yyyy:MM:dd HH:mm:ssXXX", Locale.US)
                    .parse("$dateTimeOriginal$offset")
                    ?.time
            } else {
                SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US)
                    .apply { timeZone = TimeZone.getDefault() }
                    .parse(dateTimeOriginal)
                    ?.time
            }
        } catch (e: Exception) {
            Log.e("PhotoUtils", "Error parsing EXIF date: ${e.message}", e)
            null
        }
    }

    private fun queryCapturedAtEpochMillis(context: Context, uri: Uri): Long? {
        val projection = arrayOf(
            MediaStore.Images.ImageColumns.DATE_TAKEN,
            MediaStore.MediaColumns.DATE_MODIFIED,
        )

        return try {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return null

                val takenIndex = cursor.getColumnIndex(MediaStore.Images.ImageColumns.DATE_TAKEN)
                if (takenIndex >= 0 && !cursor.isNull(takenIndex)) {
                    return cursor.getLong(takenIndex)
                }

                val modifiedIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                if (modifiedIndex >= 0 && !cursor.isNull(modifiedIndex)) {
                    return cursor.getLong(modifiedIndex) * 1000L
                }

                null
            }
        } catch (e: Exception) {
            Log.e("PhotoUtils", "Error querying timestamp: ${e.message}", e)
            null
        }
    }

    private fun decodeScaledBitmap(
        context: Context,
        uri: Uri,
        maxEdge: Int,
    ): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE

                val width = info.size.width.coerceAtLeast(1)
                val height = info.size.height.coerceAtLeast(1)
                val longestEdge = max(width, height)

                if (longestEdge > maxEdge) {
                    val scale = maxEdge.toDouble() / longestEdge.toDouble()
                    decoder.setTargetSize(
                        max(1, (width * scale).roundToInt()),
                        max(1, (height * scale).roundToInt()),
                    )
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val decodedBitmap =
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, options)
                } ?: return null

            val orientation =
                context.contentResolver.openInputStream(uri)?.use { input ->
                    ExifInterface(input).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL

            applyExifOrientation(decodedBitmap, orientation)
        }
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        maxEdge: Int,
    ): Int {
        var sampleSize = 1
        var currentWidth = width
        var currentHeight = height

        while (max(currentWidth, currentHeight) > maxEdge && currentWidth > 1 && currentHeight > 1) {
            currentWidth /= 2
            currentHeight /= 2
            sampleSize *= 2
        }

        return sampleSize.coerceAtLeast(1)
    }

    private fun applyExifOrientation(
        bitmap: Bitmap,
        orientation: Int,
    ): Bitmap {
        val matrix =
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> Matrix().apply { postRotate(90f) }
                ExifInterface.ORIENTATION_ROTATE_180 -> Matrix().apply { postRotate(180f) }
                ExifInterface.ORIENTATION_ROTATE_270 -> Matrix().apply { postRotate(270f) }
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> Matrix().apply { preScale(-1f, 1f) }
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> Matrix().apply { preScale(1f, -1f) }
                ExifInterface.ORIENTATION_TRANSPOSE -> Matrix().apply {
                    preScale(-1f, 1f)
                    postRotate(270f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> Matrix().apply {
                    preScale(-1f, 1f)
                    postRotate(90f)
                }
                else -> return bitmap
            }

        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
                if (it != bitmap) {
                    bitmap.recycle()
                }
            }
        } catch (e: Exception) {
            Log.e("PhotoUtils", "Error rotating bitmap: ${e.message}", e)
            bitmap
        }
    }

    /**
     * Get current date in yyyy-MM-dd format
     */
    private fun getCurrentDate(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return dateFormat.format(Date())
    }

    /**
     * Calculate distance between two coordinates
     * Returns distance in kilometers
     */
    fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        
        return earthRadiusKm * c
    }
    
    /**
     * Calculate total distance traveled, photo count, and date range for a list of photos
     */
    fun calculatePhotoStats(photos: List<Photo>): PhotoStats {
        if (photos.isEmpty()) {
            return PhotoStats(0.0, 0, "")
        }
        
        // Sort photos by date
        val sortedPhotos = photos.sortedBy { it.takenDate }
        
        // Calculate total distance
        var totalDistance = 0.0
        for (i in 0 until sortedPhotos.size - 1) {
            val current = sortedPhotos[i]
            val next = sortedPhotos[i + 1]
            
            if (current.latitude != null && current.longitude != null &&
                next.latitude != null && next.longitude != null) {
                totalDistance += calculateDistance(
                    current.latitude, current.longitude,
                    next.latitude, next.longitude
                )
            }
        }
        
        // Calculate date range
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val displayFormat = SimpleDateFormat("MMM d", Locale.getDefault())
        
        val firstDate = dateFormat.parse(sortedPhotos.first().takenDate)
        val lastDate = dateFormat.parse(sortedPhotos.last().takenDate)
        
        val dateRange = if (firstDate != null && lastDate != null) {
            if (firstDate == lastDate) {
                displayFormat.format(firstDate)
            } else {
                "${displayFormat.format(firstDate)} - ${displayFormat.format(lastDate)}"
            }
        } else {
            ""
        }
        
        return PhotoStats(
            distanceKm = totalDistance,
            photoCount = photos.size,
            dateRange = dateRange
        )
    }
}