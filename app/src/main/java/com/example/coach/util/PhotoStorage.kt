package com.example.coach.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File

object PhotoStorage {

    private const val TAG = "PhotoStorage"

    fun createPhotoFile(context: Context): File {
        val dir = File(context.filesDir, "photos")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "photo_${System.currentTimeMillis()}.jpg")
    }

    fun getUriForFile(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Копирует содержимое content:// Uri в файл.
     * Возвращает true только если файл реально получил данные.
     */
    fun copyUriToFile(context: Context, uri: Uri, dest: File): Boolean {
        return try {
            val input = context.contentResolver.openInputStream(uri)
            if (input == null) {
                Log.w(TAG, "openInputStream returned null for $uri")
                return false
            }
            input.use { inp ->
                dest.outputStream().use { out ->
                    inp.copyTo(out)
                }
            }
            val ok = dest.length() > 0
            if (!ok) {
                Log.w(TAG, "copied file is empty: ${dest.absolutePath}")
                dest.delete()
            }
            ok
        } catch (e: Exception) {
            Log.e(TAG, "copyUriToFile failed", e)
            runCatching { dest.delete() }
            false
        }
    }

    /**
     * Декодирует Bitmap с downsampling (inSampleSize).
     * Без этого фото с камеры 4000×3000 вызывает OOM и decodeFile возвращает null.
     */
    fun decodeSampledBitmap(path: String, maxDim: Int = 1024): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            var w = bounds.outWidth
            var h = bounds.outHeight
            while (w / 2 >= maxDim && h / 2 >= maxDim) {
                sample *= 2
                w /= 2
                h /= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "OOM decoding $path", e)
            null
        } catch (e: Exception) {
            Log.e(TAG, "decode failed: $path", e)
            null
        }
    }
}
