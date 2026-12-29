package com.example.birthdayreminder.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object AvatarStorage {
    private const val AVATARS_DIR = "avatars"
    private const val MAX_SIZE_PX = 512

    private fun getAvatarsDir(context: Context): File {
        val dir = File(context.filesDir, AVATARS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun saveAvatarFromUri(context: Context, personId: String, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver

                val orientation = resolver.openInputStream(uri)?.use { stream ->
                    runCatching {
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                var sampleSize = 1
                while (bounds.outWidth / sampleSize > MAX_SIZE_PX * 2 ||
                    bounds.outHeight / sampleSize > MAX_SIZE_PX * 2
                ) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext null

                val rotated = rotateBitmapIfNeeded(decoded, orientation)
                if (rotated !== decoded) decoded.recycle()

                val scaled = scaleDownIfNeeded(rotated, MAX_SIZE_PX)
                if (scaled !== rotated) rotated.recycle()

                val outFile = File(getAvatarsDir(context), "$personId.jpg")
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos)
                }
                scaled.recycle()

                outFile.absolutePath
            } catch (e: Exception) {
                null
            }
        }

    fun deleteAvatar(photoPath: String?) {
        if (photoPath.isNullOrBlank()) return
        runCatching {
            val file = File(photoPath)
            if (file.exists()) file.delete()
        }
    }

    private fun rotateBitmapIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
