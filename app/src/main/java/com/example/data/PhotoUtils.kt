package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min

private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"
private const val MAX_DIMENSION = 180
private const val MAX_URI_LENGTH = 44000

/**
 * Compresses a photo picked via the zero-permission Android Photo Picker into a compact
 * JPEG data URI (< 44 KB) suitable for storing directly in Firestore profile metadata.
 */
suspend fun encodePhotoToDataUri(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > MAX_DIMENSION * 2 &&
                bounds.outHeight / sampleSize > MAX_DIMENSION * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext null

            // Center-crop square thumbnail
            val side = min(decoded.width, decoded.height)
            val x = (decoded.width - side) / 2
            val y = (decoded.height - side) / 2
            val square = Bitmap.createBitmap(decoded, x, y, side, side)
            val scaled = Bitmap.createScaledBitmap(square, MAX_DIMENSION, MAX_DIMENSION, true)

            if (square !== decoded) decoded.recycle()
            if (scaled !== square) square.recycle()

            var quality = 78
            var result: String? = null
            while (quality >= 25) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                val candidate = DATA_URI_PREFIX + b64
                if (candidate.length <= MAX_URI_LENGTH) {
                    result = candidate
                    break
                }
                quality -= 12
            }
            scaled.recycle()
            result
        } catch (_: Exception) {
            null
        }
    }

fun decodePhotoDataUri(dataUri: String): ImageBitmap? {
    if (!dataUri.startsWith(DATA_URI_PREFIX)) return null
    return try {
        val raw = dataUri.removePrefix(DATA_URI_PREFIX)
        val bytes = Base64.decode(raw, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}
