package com.example.mlkit

import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.data.model.BarcodeItem
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

class CameraAnalyzer(
    private val onBarcodeDetected: (BarcodeItem) -> Unit
) : ImageAnalysis.Analyzer {

    private val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
        .build()

    private val scanner = BarcodeScanning.getClient(options)

    @Volatile
    private var isScanningEnabled = true

    @Volatile
    private var isClosed = false

    @Volatile
    private var lastScannedValue: String? = null

    @Volatile
    private var lastScannedTime: Long = 0

    fun setScanningEnabled(enabled: Boolean) {
        isScanningEnabled = enabled
    }

    fun resetLastScanned() {
        lastScannedValue = null
        lastScannedTime = 0
    }

    fun close() {
        if (!isClosed) {
            isClosed = true
            try {
                scanner.close()
            } catch (e: Exception) {
                Log.w("CameraAnalyzer", "Error closing ML Kit scanner", e)
            }
        }
    }

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null || !isScanningEnabled || isClosed) {
            imageProxy.close()
            return
        }

        try {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    if (!isScanningEnabled || isClosed || barcodes.isEmpty()) return@addOnSuccessListener
                    val detected = barcodes.firstOrNull {
                        !(it.rawValue ?: it.displayValue).isNullOrBlank()
                    } ?: return@addOnSuccessListener

                    val rawValue = (detected.rawValue ?: detected.displayValue).orEmpty()
                    val now = System.currentTimeMillis()

                    // Debounce identical scans within 1.5 seconds in continuous/batch mode
                    if (rawValue != lastScannedValue || (now - lastScannedTime > 1500L)) {
                        lastScannedValue = rawValue
                        lastScannedTime = now
                        val item = MlKitBarcodeParser.parseBarcode(detected)
                        onBarcodeDetected(item)
                    }
                }
                .addOnFailureListener { e ->
                    Log.w("CameraAnalyzer", "Barcode frame processing failed: ${e.message}")
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } catch (e: Exception) {
            Log.w("CameraAnalyzer", "Failed to build InputImage: ${e.message}")
            imageProxy.close()
        }
    }
}
