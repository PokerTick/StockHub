package com.example.mimeproductivity.ui.common

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File

// The system no longer grants the camera app access to the output file by itself, so ask for it.
class TakePhoto : ActivityResultContracts.TakePicture() {
    override fun createIntent(context: Context, input: Uri): Intent =
        super.createIntent(context, input).apply {
            clipData = ClipData.newRawUri(null, input)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
}

// Where the camera app should write the next photo. Cache is enough while products live in memory.
// TODO: move to filesDir once products are stored, or the system may remove the pictures.
fun Context.newPhotoUri(): Uri {
    val folder = File(cacheDir, "photos").apply { mkdirs() }
    val file = File(folder, "${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(this, "$packageName.photos", file)
}
