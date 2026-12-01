package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import kotlin.math.max

data class ProcessedPhoto(
    val analysisBitmap: Bitmap,
    val compressedBase64: String
)

object ImageUtils {
    private const val MAX_ANALYSIS_DIMENSION = 1024
    private const val MAX_THUMBNAIL_DIMENSION = 640
    private const val MAX_BASE64_LENGTH = 220_000

    fun processPickedImage(context: Context, uri: Uri): ProcessedPhoto? {
        return try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val srcWidth = boundsOptions.outWidth
            val srcHeight = boundsOptions.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) return null

            var sampleSize = 1
            while (max(srcWidth / sampleSize, srcHeight / sampleSize) > MAX_ANALYSIS_DIMENSION * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            val analysisBitmap = scaleDownIfNeeded(decoded, MAX_ANALYSIS_DIMENSION)
            val thumbBitmap = scaleDownIfNeeded(analysisBitmap, MAX_THUMBNAIL_DIMENSION)

            var quality = 78
            var encoded: String
            do {
                val out = ByteArrayOutputStream()
                thumbBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                quality -= 12
            } while (encoded.length > MAX_BASE64_LENGTH && quality >= 30)

            if (encoded.length > MAX_BASE64_LENGTH) {
                val smaller = scaleDownIfNeeded(thumbBitmap, 400)
                val out = ByteArrayOutputStream()
                smaller.compress(Bitmap.CompressFormat.JPEG, 55, out)
                encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }

            ProcessedPhoto(
                analysisBitmap = analysisBitmap,
                compressedBase64 = encoded.take(MAX_BASE64_LENGTH)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64ToBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
