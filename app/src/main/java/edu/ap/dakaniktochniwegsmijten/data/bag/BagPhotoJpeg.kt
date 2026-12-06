package edu.ap.dakaniktochniwegsmijten.data.bag

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val JPEG_QUALITY = 70

internal suspend fun Bitmap.toBagPhotoJpeg(): ByteArray =
    withContext(Dispatchers.Default) {
        val output = ByteArrayOutputStream()
        if (!compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
            throw IOException("Could not encode the bag photo as JPEG")
        }
        output.toByteArray()
    }