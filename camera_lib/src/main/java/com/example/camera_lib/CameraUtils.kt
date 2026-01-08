package com.example.camera_lib

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object CameraUtils {

    suspend fun prepareImage(context: Context, uri: Uri, isFront: Boolean): Uri {
        return try {
            val rotation = getRotation(context, uri)
            
            val options = BitmapFactory.Options().apply { inMutable = true }
            val stream = context.contentResolver.openInputStream(uri)
            var bitmap = BitmapFactory.decodeStream(stream, null, options)
            stream?.close()

            if (bitmap == null) return uri

            val matrix = Matrix()
            if (rotation != 0) matrix.postRotate(rotation.toFloat())
            if (isFront) matrix.postScale(-1f, 1f, bitmap.width / 2f, bitmap.height / 2f)

            if (rotation != 0 || isFront) {
                val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                bitmap.recycle()
                bitmap = rotated
            }

            val file = File(context.cacheDir, "prepared_${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
            }
            bitmap.recycle()
            Uri.fromFile(file)
        } catch (e: Exception) {
            Log.e("CameraUtils", "Prepare image failed", e)
            uri
        }
    }

    fun getRotation(context: Context, uri: Uri): Int {
        return try {
            if (uri.scheme == "file") {
                val exif = ExifInterface(uri.path!!)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { 
                    val exif = ExifInterface(it)
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270
                        else -> 0
                    }
                } ?: 0
            }
        } catch (e: Exception) { 0 }
    }

    fun getFileSize(context: Context, uri: Uri): Long {
        var fileSize: Long = 0
        try {
            if (uri.scheme == "file") {
                fileSize = File(uri.path!!).length()
            } else {
                val cursor = context.contentResolver.query(uri, null, null, null, null)
                cursor?.use {
                    if (it.moveToFirst()) {
                        val sizeIndex = it.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIndex != -1) fileSize = it.getLong(sizeIndex)
                    }
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
        return fileSize
    }

    fun compressImage(context: Context, uri: Uri, quality: Int = 50): File? {
        return try {
            val rotation = getRotation(context, uri)
            val inputStream = context.contentResolver.openInputStream(uri)
            var bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap == null) return null

            if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                bitmap.recycle()
                bitmap = transformed
            }

            val compressedFile = File(context.cacheDir, "compressed_${UUID.randomUUID()}.jpg")
            FileOutputStream(compressedFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            bitmap.recycle()
            compressedFile
        } catch (e: Exception) {
            Log.e("CameraUtils", "Compress error", e)
            null
        }
    }
}

