package com.example.myapplication.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import kotlin.math.min

/**
 * Keeps one profile photo in the app's private storage, as a 512px square JPEG.
 * Call from a background thread: these read and write files.
 */
class ProfilePhotoStore(private val context: Context) {
    private val file get() = File(context.filesDir, "profile.jpg")

    fun load(): Bitmap? = if (file.exists()) BitmapFactory.decodeFile(file.path) else null

    /** Copies the picked image in: fixes rotation, centre-crops to a square, downsizes. */
    fun save(uri: Uri): Bitmap? = runCatching {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val shortSide = min(bounds.outWidth, bounds.outHeight)
        if (shortSide <= 0) return null
        var sample = 1
        while (shortSide / (sample * 2) >= SIZE) sample *= 2

        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        val degrees = resolver.openInputStream(uri)?.use { stream ->
            when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f

        val side = min(decoded.width, decoded.height)
        val scale = min(1f, SIZE.toFloat() / side)
        val matrix = Matrix().apply { postScale(scale, scale); postRotate(degrees) }
        val square = Bitmap.createBitmap(
            decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side, matrix, true,
        )
        // Write to a temp file, then rename: readers see the old photo or the new one, never half of one.
        val tmp = File(context.filesDir, "profile.jpg.tmp")
        tmp.outputStream().use { square.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        if (!tmp.renameTo(file)) {
            tmp.delete()
            return null
        }
        square
    }.getOrNull()

    fun delete() {
        file.delete()
    }

    private companion object {
        const val SIZE = 512
    }
}
