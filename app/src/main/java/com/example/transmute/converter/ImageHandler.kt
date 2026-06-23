package com.example.transmute.converter

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import java.io.OutputStream

object ImageHandler {

    fun cropBitmap(bitmap: Bitmap, left: Float, top: Float, right: Float, bottom: Float): Bitmap {
        val x = (left * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val y = (top * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
        val width = ((right - left) * bitmap.width).toInt().coerceIn(1, bitmap.width - x)
        val height = ((bottom - top) * bitmap.height).toInt().coerceIn(1, bitmap.height - y)
        return Bitmap.createBitmap(bitmap, x, y, width, height)
    }

    fun compressImage(
        bitmap: Bitmap,
        formatStr: String,
        targetKb: Int,
        outputStream: OutputStream
    ) {
        val compressFormat = when (formatStr.uppercase()) {
            "PNG" -> Bitmap.CompressFormat.PNG
            "WEBP" -> Bitmap.CompressFormat.WEBP
            else -> Bitmap.CompressFormat.JPEG
        }

        if (targetKb <= 0) {
            bitmap.compress(compressFormat, 100, outputStream)
            return
        }

        val targetBytes = targetKb * 1024
        var resultBytes: ByteArray? = null

        if (compressFormat == Bitmap.CompressFormat.PNG) {
            // PNG is lossless, so we can only shrink dimensions to reduce file size
            var scale = 1.0f
            while (scale > 0.05f) {
                val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
                val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
                val bos = ByteArrayOutputStream()
                scaled.compress(compressFormat, 100, bos)
                val bytes = bos.toByteArray()
                if (bytes.size <= targetBytes) {
                    resultBytes = bytes
                    break
                }
                scale -= 0.1f
            }
        } else {
            // JPEG / WEBP supports quality loss. Try binary search on quality first, scale down if quality 1 is still too large
            var scale = 1.0f
            while (scale > 0.05f) {
                val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
                val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
                val scaled = if (scale == 1.0f) bitmap else Bitmap.createScaledBitmap(bitmap, w, h, true)

                var low = 1
                var high = 100
                var bestQualityBytes: ByteArray? = null

                while (low <= high) {
                    val mid = (low + high) / 2
                    val bos = ByteArrayOutputStream()
                    scaled.compress(compressFormat, mid, bos)
                    val bytes = bos.toByteArray()
                    if (bytes.size <= targetBytes) {
                        bestQualityBytes = bytes
                        low = mid + 1 // try higher quality
                    } else {
                        high = mid - 1 // quality too high
                    }
                }

                if (bestQualityBytes != null) {
                    resultBytes = bestQualityBytes
                    break
                }
                scale -= 0.1f
            }
        }

        val finalBytes = resultBytes ?: run {
            val bos = ByteArrayOutputStream()
            bitmap.compress(compressFormat, 1, bos)
            bos.toByteArray()
        }
        outputStream.write(finalBytes)
    }
}
