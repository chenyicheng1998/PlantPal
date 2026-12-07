package com.example.plantpal.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream

/** Turns a photo into a small base64 JPEG for the AI request. Call on a background thread. */
object ImageEncoder {
    private const val MAX_SIDE_PX = 1024
    private const val JPEG_QUALITY = 80

    fun fromFile(path: String): String? =
        runCatching {
            val bitmap = PhotoFileHelper.decodeSampled(path, MAX_SIDE_PX) ?: return null
            encode(scaleDown(bitmap))
        }.getOrNull()

    fun fromUri(context: Context, uri: Uri): String? =
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= MAX_SIDE_PX &&
                bounds.outHeight / (sampleSize * 2) >= MAX_SIDE_PX
            ) {
                sampleSize *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return null
            encode(scaleDown(bitmap))
        }.getOrNull()

    private fun scaleDown(bitmap: Bitmap): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= MAX_SIDE_PX) return bitmap
        val scale = MAX_SIDE_PX.toFloat() / longest
        return bitmap.scale(
            (bitmap.width * scale).toInt(),
            (bitmap.height * scale).toInt(),
            true
        )
    }

    private fun encode(bitmap: Bitmap): String {
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }
}