package com.example.mimeproductivity.ui.common

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// The system no longer grants the camera app access to the output file by itself, so ask for it.
class TakePhoto : ActivityResultContracts.TakePicture() {
    override fun createIntent(context: Context, input: Uri): Intent =
        super.createIntent(context, input).apply {
            clipData = ClipData.newRawUri(null, input)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
}

// Where the camera app should write the next photo.
// TODO: delete pictures that no product uses anymore.
fun Context.newPhotoUri(): Uri = uriOf(newPhotoFile())

// The photo picker only lends access for a while, so the chosen picture is copied into the app.
suspend fun Context.keepPhoto(source: Uri): String? = withContext(Dispatchers.IO) {
    val target = newPhotoFile()
    try {
        contentResolver.openInputStream(source)?.use { input ->
            target.outputStream().use(input::copyTo)
            uriOf(target).toString()
        }
    } catch (e: IOException) {
        target.delete()
        null
    } catch (e: SecurityException) {
        null
    }
}

private fun Context.newPhotoFile(): File {
    val folder = File(filesDir, "photos").apply { mkdirs() }
    return File(folder, "${System.currentTimeMillis()}.jpg")
}

private fun Context.uriOf(file: File) = FileProvider.getUriForFile(this, "$packageName.photos", file)
