package edu.ap.dakaniktochniwegsmijten.ui.discover

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun BagThumbnail(
    photoBase64: String,
    modifier: Modifier = Modifier.size(80.dp)
) {
    if (photoBase64.isBlank()) return

    var image by remember(photoBase64) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(photoBase64) {
        image = withContext(Dispatchers.Default) {
            val bytes = try {
                Base64.decode(photoBase64, Base64.NO_WRAP)
            } catch (_: IllegalArgumentException) {
                return@withContext null
            }

            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }
    }

    image?.let { bitmap ->
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(MaterialTheme.shapes.small)
        )
    }
}