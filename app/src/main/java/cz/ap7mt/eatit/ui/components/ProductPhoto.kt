package cz.ap7mt.eatit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import cz.ap7mt.eatit.R

/** The image loader from Hilt; MainActivity provides it to every screen. */
val LocalImageLoader = staticCompositionLocalOf<ImageLoader> { error("No ImageLoader provided") }

object ProductPhotoTags {
    const val PHOTO = "product_photo"
    const val ICON = "product_photo_icon"
}

/**
 * A square photo of a product: an empty tile while it loads, a jar when there is no photo or it
 * cannot be loaded. The tile has its [size] from the start, so nothing around it moves.
 * The name of the product is always next to it, so a screen reader skips the photo.
 */
@Composable
fun ProductPhoto(url: String?, size: Dp, modifier: Modifier = Modifier) {
    var hasFailed by remember(url) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .testTag(ProductPhotoTags.PHOTO)
            .size(size)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (url == null || hasFailed) {
            Icon(
                painter = painterResource(R.drawable.ic_product),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .testTag(ProductPhotoTags.ICON)
                    .size(size / 2),
            )
        } else {
            AsyncImage(
                model = url,
                contentDescription = null,
                imageLoader = LocalImageLoader.current,
                contentScale = ContentScale.Crop,
                onError = { hasFailed = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
