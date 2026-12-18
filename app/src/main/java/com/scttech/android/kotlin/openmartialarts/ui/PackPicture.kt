package com.scttech.android.kotlin.openmartialarts.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.scttech.android.kotlin.openmartialarts.data.CardImage
import com.scttech.android.kotlin.openmartialarts.data.CardImages

/** A picture from the school pack. A plain block holds the space while loading, or if there's none. */
@Composable
fun PackPicture(image: CardImage?, images: CardImages, modifier: Modifier = Modifier) {
    val bitmap by produceState(image?.let(images::cached), image) {
        value = image?.let { images.load(it) }
    }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        bitmap?.let {
            Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}
