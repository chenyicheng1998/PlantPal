package com.example.plantpal.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.example.plantpal.util.PhotoFileHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Shows the plant's photo, or a plain placeholder when there is none. */
@Composable
fun PlantPhoto(
    path: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    targetSidePx: Int = 400
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path, targetSidePx) {
        value = if (path == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                PhotoFileHelper.decodeSampled(path, targetSidePx)?.asImageBitmap()
            }
        }
    }

    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            // Decorative emoji, hidden from screen readers.
            Text(
                text = "🌿",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.clearAndSetSemantics { }
            )
        }
    }
}