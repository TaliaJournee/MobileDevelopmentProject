package edu.ap.dakaniktochniwegsmijten.data.bag

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.util.Base64
import android.content.Context
import android.graphics.drawable.BitmapDrawable
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import coil.size.Scale

private const val JPEG_QUALITY = 70

internal suspend fun Bitmap.toBagPhotoJpeg(): ByteArray =
    withContext(Dispatchers.Default) {
        val output = ByteArrayOutputStream()
        if (!compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
            throw IOException("Could not encode the bag photo as JPEG")
        }
        output.toByteArray()
    }

internal suspend fun Bitmap.toBagPhotoBase64(): String =
    withContext(Dispatchers.Default) {
        val jpegBytes = toBagPhotoJpeg()
        Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
    }

internal fun bagPhotoRequest(context: Context, uri: String): ImageRequest =
    ImageRequest.Builder(context)
        .data(uri)
        .size(BagPhotoResize.MAX_SIDE_PX, BagPhotoResize.MAX_SIDE_PX)
        .scale(Scale.FIT)
        .precision(Precision.INEXACT)
        .allowHardware(false)
        .transformations(BagPhotoResize)
        .build()

internal suspend fun encodeSelectedBagPhoto(context: Context, uri: String): String {
    val result = context.imageLoader.execute(bagPhotoRequest(context, uri))
    val drawable = (result as? SuccessResult)?.drawable as? BitmapDrawable
        ?: throw IOException("Could not load the selected bag photo")

    val encoded = drawable.bitmap.toBagPhotoBase64()
    if (encoded.length > 900_000) {
        throw IOException("Encoded bag photo exceeds the size limit")
    }
    return encoded
}