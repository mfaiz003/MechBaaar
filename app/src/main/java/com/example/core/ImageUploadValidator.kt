package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Validates selected image files (type & size) and compresses them into lightweight JPEG data URIs
 * safe for Firestore documents without requiring broad storage permissions.
 */
object ImageUploadValidator {
    private val ALLOWED_MIME_TYPES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
    const val MAX_RAW_BYTES = 5 * 1024 * 1024 // 5 MB source limit
    const val MAX_ENCODED_DATA_URI_CHARS = 120_000 // ~90 KB JPEG binary after Base64
    private const val MAX_DIMENSION_PX = 720

    fun validateMimeAndSize(mimeType: String?, byteSize: Long): Result<Unit> {
        val normalized = mimeType?.lowercase()?.trim()
        if (normalized == null || normalized !in ALLOWED_MIME_TYPES) {
            return Result.failure(IllegalArgumentException("Only JPEG, PNG, or WebP images are allowed."))
        }
        if (byteSize <= 0L) {
            return Result.failure(IllegalArgumentException("Selected image file is empty."))
        }
        if (byteSize > MAX_RAW_BYTES) {
            return Result.failure(IllegalArgumentException("Image exceeds maximum 5 MB limit."))
        }
        return Result.success(Unit)
    }

    fun validateAndCompressToDataUri(context: Context, uri: Uri): Result<String> {
        return try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)
            val rawBytes = resolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = stream.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_RAW_BYTES) {
                        return Result.failure(IllegalArgumentException("Image exceeds maximum 5 MB limit."))
                    }
                    buffer.write(chunk, 0, read)
                }
                buffer.toByteArray()
            } ?: return Result.failure(IllegalArgumentException("Unable to read selected image."))

            val metaCheck = validateMimeAndSize(mimeType, rawBytes.size.toLong())
            if (metaCheck.isFailure) return Result.failure(metaCheck.exceptionOrNull()!!)

            val original = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                ?: return Result.failure(IllegalArgumentException("Invalid or corrupted image file."))

            val maxSide = max(original.width, original.height)
            val scaled = if (maxSide > MAX_DIMENSION_PX) {
                val ratio = MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
                val w = (original.width * ratio).roundToInt().coerceAtLeast(1)
                val h = (original.height * ratio).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(original, w, h, true).also {
                    if (it != original) original.recycle()
                }
            } else {
                original
            }

            var quality = 76
            var encoded = ""
            while (quality >= 28) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                encoded = "data:image/jpeg;base64,$b64"
                if (encoded.length <= MAX_ENCODED_DATA_URI_CHARS) break
                quality -= 12
            }
            scaled.recycle()

            if (encoded.length > MAX_ENCODED_DATA_URI_CHARS) {
                return Result.failure(IllegalArgumentException("Compressed photo still exceeds allowed size."))
            }
            Result.success(encoded)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.localizedMessage ?: "Failed to process image."))
        }
    }

    fun decodeDataUriToBytes(dataUri: String): ByteArray? {
        if (!dataUri.startsWith("data:image/")) return null
        val commaIndex = dataUri.indexOf(',')
        if (commaIndex < 0) return null
        return try {
            Base64.decode(dataUri.substring(commaIndex + 1), Base64.DEFAULT)
        } catch (_: Exception) {
            null
        }
    }
}
