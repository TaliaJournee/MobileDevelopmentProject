package edu.ap.dakaniktochniwegsmijten.data.bag

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class BagPhotoJpegTest {
    @Test
    fun encodesResizedBitmapAsJpegWithSameDimensions() = runBlocking {
        val source = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888)
        source.eraseColor(Color.GREEN)

        val bytes = source.toBagPhotoJpeg()

        val options = BitmapFactory.Options()
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)

        assertNotNull(decoded)
        assertEquals("image/jpeg", options.outMimeType)
        assertEquals(800, options.outWidth)
        assertEquals(600, options.outHeight)
    }
}