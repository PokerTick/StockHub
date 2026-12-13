package com.example.mimeproductivity.ui.common

import android.app.Activity
import android.view.View
import com.example.mimeproductivity.R
import com.google.android.material.snackbar.Snackbar
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

fun View.showScanFailed() {
    Snackbar.make(this, R.string.scan_failed, Snackbar.LENGTH_LONG).show()
}

// Play services shows the camera and returns only the code, so the app needs no camera permission.
// Give a callback that survives rotation: this activity may be recreated while scanning.
fun Activity.scanBarcode(onScanned: (String) -> Unit, onFailed: () -> Unit) {
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(
            Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A,
            Barcode.FORMAT_UPC_E, Barcode.FORMAT_CODE_128,
        )
        .enableAutoZoom()
        .build()
    GmsBarcodeScanning.getClient(this, options).startScan()
        .addOnSuccessListener { barcode -> barcode.rawValue?.let(onScanned) }
        .addOnFailureListener { onFailed() }
}
