package com.scttech.android.kotlin.openmartialarts.data

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.util.LruCache
import androidx.core.graphics.scale
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val IMAGE_DIR = "images"
private const val VIDEO_DIR = "videos"
private const val TARGET_WIDTH = 480
private const val CACHE_BYTES = 16 * 1024 * 1024

/** Where a card's picture comes from. */
sealed interface CardImage {
    /** A file in the pack's images/ folder. */
    data class Picture(val file: String) : CardImage

    /** A frame of a file in the pack's videos/ folder. */
    data class VideoFrame(val video: String) : CardImage
}

/** Loads card pictures from the school pack, scaled down and cached. */
class CardImages(
    private val assets: AssetManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val cache = object : LruCache<CardImage, Bitmap>(CACHE_BYTES) {
        override fun sizeOf(key: CardImage, value: Bitmap): Int = value.allocationByteCount
    }

    fun cached(image: CardImage): Bitmap? = cache[image]

    /** Null if the file can't be read as a picture. */
    suspend fun load(image: CardImage): Bitmap? = cached(image) ?: withContext(ioDispatcher) {
        val bitmap = when (image) {
            is CardImage.Picture -> picture("$IMAGE_DIR/${image.file}")
            is CardImage.VideoFrame -> frame("$VIDEO_DIR/${image.video}")
        }
        bitmap?.also { cache.put(image, it) }
    }

    private fun picture(path: String): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = (bounds.outWidth / TARGET_WIDTH).coerceAtLeast(1)
        }
        assets.open(path).use { BitmapFactory.decodeStream(it, null, options) }
    } catch (_: IOException) {
        null
    }

    private fun frame(path: String): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            assets.openFd(path).use { retriever.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            retriever.frameAtTime?.scaledDown()
        } catch (_: IOException) {
            null
        } catch (_: RuntimeException) {
            // The retriever reports unreadable videos this way.
            null
        } finally {
            retriever.release()
        }
    }

    private fun Bitmap.scaledDown(): Bitmap =
        if (width <= TARGET_WIDTH) this else scale(TARGET_WIDTH, height * TARGET_WIDTH / width)
}
