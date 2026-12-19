package com.example.mlkit

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.EnumMap

object QrCodeGenerator {

    fun generateQrBitmap(
        content: String,
        size: Int = 512,
        foregroundColor: Int = Color.BLACK,
        backgroundColor: Int = Color.WHITE,
        errorCorrection: ErrorCorrectionLevel = ErrorCorrectionLevel.M
    ): Bitmap? {
        if (content.isEmpty()) return null
        return try {
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(EncodeHintType.ERROR_CORRECTION, errorCorrection)
                put(EncodeHintType.MARGIN, 2)
                put(EncodeHintType.CHARACTER_SET, "UTF-8")
            }

            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)

            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix.get(x, y)) foregroundColor else backgroundColor
                }
            }

            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun buildWifiPayload(ssid: String, password: String, encryption: String, isHidden: Boolean): String {
        val enc = when (encryption.uppercase()) {
            "WEP" -> "WEP"
            "NONE", "OPEN" -> "nopass"
            else -> "WPA"
        }
        val hiddenStr = if (isHidden) "H:true;" else ""
        return "WIFI:T:$enc;S:$ssid;P:$password;$hiddenStr;"
    }

    fun buildVCardPayload(
        name: String,
        phone: String,
        email: String,
        org: String,
        title: String,
        url: String
    ): String {
        val sb = StringBuilder()
        sb.append("BEGIN:VCARD\n")
        sb.append("VERSION:3.0\n")
        if (name.isNotBlank()) sb.append("FN:$name\n")
        if (org.isNotBlank()) sb.append("ORG:$org\n")
        if (title.isNotBlank()) sb.append("TITLE:$title\n")
        if (phone.isNotBlank()) sb.append("TEL:$phone\n")
        if (email.isNotBlank()) sb.append("EMAIL:$email\n")
        if (url.isNotBlank()) sb.append("URL:$url\n")
        sb.append("END:VCARD")
        return sb.toString()
    }

    fun buildEmailPayload(to: String, subject: String, body: String): String {
        return "mailto:$to?subject=${android.net.Uri.encode(subject)}&body=${android.net.Uri.encode(body)}"
    }

    fun buildSmsPayload(phone: String, message: String): String {
        return "smsto:$phone:$message"
    }

    fun buildGeoPayload(lat: String, lng: String): String {
        return "geo:$lat,$lng"
    }
}
