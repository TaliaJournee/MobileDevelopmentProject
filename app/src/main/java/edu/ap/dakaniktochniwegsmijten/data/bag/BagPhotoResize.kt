package edu.ap.dakaniktochniwegsmijten.data.bag

import android.graphics.Bitmap
import coil.size.Size
import coil.transform.Transformation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal object BagPhotoResize : Transformation {
    const val MAX_SIDE_PX = 800

    override val cacheKey = "BagPhotoResize-$MAX_SIDE_PX"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap =
        withContext(Dispatchers.Default) {
            val longestSide = maxOf(input.width, input.height)
            if (longestSide <= MAX_SIDE_PX) return@withContext input

            val factor = MAX_SIDE_PX.toDouble() / longestSide
            val width = (input.width * factor).roundToInt().coerceAtLeast(1)
            val height = (input.height * factor).roundToInt().coerceAtLeast(1)

            Bitmap.createScaledBitmap(input, width, height, true)
        }
}