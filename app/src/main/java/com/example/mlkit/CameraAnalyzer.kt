package com.example.mlkit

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
    private var isScanningEnabled = true
    private var lastScannedValue: String? = null
    private var lastScannedTime: Long = 0

    fun setScanningEnabled(enabled: Boolean) {
        isScanningEnabled = enabled
    }

    fun resetLastScanned() {
        lastScannedValue = null
        lastScannedTime = 0
    }

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null && isScanningEnabled) {
            try {
                val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                scanner.process(image)
                    .addOnSuccessListener { barcodes ->
                        if (barcodes.isNotEmpty()) {
                            val first = barcodes.first()
                            val rawValue = first.rawValue ?: first.displayValue ?: ""
                            val now = System.currentTimeMillis()

                            // Debounce identical scans within 1.5 seconds if continuous, or deliver first
                            if (rawValue != lastScannedValue || (now - lastScannedTime > 1500)) {
                                lastScannedValue = rawValue
                                lastScannedTime = now
                                val item = MlKitBarcodeParser.parseBarcode(first)
                                onBarcodeDetected(item)
                            }
                        }
                    }
                    .addOnFailureListener {
                        // Ignore ML Kit transient frame failure
                    }
                    .addOnCompleteListener {
                        imageProxy.close()
                    }
            } catch (e: Exception) {
                imageProxy.close()
            }
        } else {
            imageProxy.close()
        }
    }
}
