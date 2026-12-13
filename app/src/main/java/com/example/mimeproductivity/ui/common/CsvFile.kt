package com.example.mimeproductivity.ui.common

import android.content.Context
import android.net.Uri
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Returns false when the chosen location cannot be written.
suspend fun Context.writeCsv(uri: Uri, csv: String): Boolean = withContext(Dispatchers.IO) {
    try {
        contentResolver.openOutputStream(uri, "wt")?.use { it.write(csv.toByteArray()) } != null
    } catch (e: IOException) {
        false
    }
}
