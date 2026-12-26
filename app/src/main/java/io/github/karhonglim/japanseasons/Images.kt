package io.github.karhonglim.japanseasons

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Photos come from the app's own files, so a small memory cache is all the image loading it needs. */
object Images {
    var io: CoroutineDispatcher = Dispatchers.IO   // tests load at once
    private val cache = object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 6 / 1024).toInt().coerceAtMost(160 * 1024)) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4 / 1024
    }

    fun cached(path: String): ImageBitmap? = cache.get(path)
    suspend fun load(assets: AssetManager, path: String): ImageBitmap? = cached(path) ?: withContext(io) {
        assets.open(path).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()?.also { cache.put(path, it) }
    }
}

/** A photo on its own main colour until it is read. [full] shows the thumbnail first, then the large copy. */
@Composable
fun PhotoImage(photo: Photo, modifier: Modifier = Modifier, full: Boolean = false, scale: ContentScale = ContentScale.Crop, description: String? = photo.describe(null)) {
    val assets = LocalContext.current.assets
    val bitmap by produceState(Images.cached(if (full) photo.full else photo.thumb) ?: Images.cached(photo.thumb), photo.id, full) {
        value = Images.load(assets, photo.thumb)
        if (full) value = Images.load(assets, photo.full)
    }
    val b = bitmap
    val back = if (scale == ContentScale.Fit) modifier else modifier.background(Color(photo.color))
    if (b == null) Box(back) else Image(b, description, back, contentScale = scale)
}

fun Photo.describe(place: Place?) = listOfNotNull(alt.ifEmpty { null }, place?.name).joinToString(", ").ifEmpty { "Photo from Japan" }
