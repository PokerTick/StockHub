package com.example.mimeproductivity.ui.common

import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.util.LruCache
import android.widget.ImageView
import androidx.core.net.toUri
import androidx.core.widget.ImageViewCompat
import com.example.mimeproductivity.R
import java.io.IOException
import kotlin.math.max

private const val MAX_SIDE = 512
private val thumbnails = LruCache<String, Bitmap>(12)

// Returns false when there is no photo or it can no longer be read, so the caller keeps its icon.
// TODO: load from the server with an image library once photos are uploaded.
fun ImageView.showPhoto(uri: String?): Boolean {
    val bitmap = uri?.let { thumbnails[it] ?: decode(it)?.also { photo -> thumbnails.put(it, photo) } }
        ?: return false
    setImageBitmap(bitmap)
    ImageViewCompat.setImageTintList(this, null)
    setPadding(0, 0, 0, 0)
    scaleType = ImageView.ScaleType.CENTER_CROP
    clipToOutline = true
    return true
}

// Restores the icon look on a recycled view.
fun ImageView.showPhotoPlaceholder(icon: Int) {
    setImageResource(icon)
    ImageViewCompat.setImageTintList(this, ColorStateList.valueOf(context.getColor(R.color.primary)))
    val padding = resources.getDimensionPixelSize(R.dimen.space_lg)
    setPadding(padding, padding, padding, padding)
    scaleType = ImageView.ScaleType.FIT_CENTER
}

// Camera photos are far larger than the thumbnail, so they are scaled down while decoding.
private fun ImageView.decode(uri: String): Bitmap? = try {
    val source = ImageDecoder.createSource(context.contentResolver, uri.toUri())
    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val longest = max(info.size.width, info.size.height)
        decoder.setTargetSampleSize(max(1, longest / MAX_SIDE))
    }
} catch (e: IOException) {
    null
} catch (e: SecurityException) {
    null
}
