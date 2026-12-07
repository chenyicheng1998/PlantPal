package com.example.plantpal.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import androidx.core.graphics.scale
import java.io.File
import java.io.FileOutputStream

/** Saves, reads and deletes plant photos in the app's private storage. */
object PhotoFileHelper {
    private const val PHOTO_DIR = "photos"
    private const val MAX_SIDE_PX = 1280
    private const val JPEG_QUALITY = 85

    /**
     * Turns a captured image into an upright, smaller JPEG file and returns its path.
     * Call this on a background thread.
     */
    fun saveCapturedPhoto(context: Context, image: ImageProxy): String {
        val upright = rotate(image.toBitmap(), image.imageInfo.rotationDegrees)
        val small = scaleDown(upright, MAX_SIDE_PX)

        val directory = File(context.filesDir, PHOTO_DIR).apply { mkdirs() }
        val file = File(directory, "plant_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { output ->
            small.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
        }
        return file.absolutePath
    }

    /** Reads a photo at a reduced size so lists do not use too much memory. */
    fun decodeSampled(path: String, targetSidePx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= targetSidePx &&
            bounds.outHeight / (sampleSize * 2) >= targetSidePx
        ) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeFile(path, options)
    }

    fun delete(path: String?) {
        if (path == null) return
        runCatching { File(path).delete() }
    }

    private fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDown(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxSide) return bitmap
        val scale = maxSide.toFloat() / longest
        return bitmap.scale(
            (bitmap.width * scale).toInt(),
            (bitmap.height * scale).toInt(),
            true
        )
    }
}