package com.example.mlkit

import com.example.data.model.BarcodeItem
import com.example.data.model.BarcodeTypeCategory
import com.google.mlkit.vision.barcode.common.Barcode

object MlKitBarcodeParser {

    fun parseBarcode(barcode: Barcode): BarcodeItem {
        val raw = barcode.rawValue ?: barcode.displayValue ?: ""
        val display = barcode.displayValue ?: raw
        val format = barcode.format
        val formatName = getFormatName(format)
        val valueType = barcode.valueType

        var typeCategory = BarcodeTypeCategory.TEXT
        var url: String? = null
        var wifiSsid: String? = null
        var wifiPassword: String? = null
        var wifiEncryption: String? = null
        var wifiIsHidden = false
        var phone: String? = null
        var smsPhone: String? = null
        var smsMessage: String? = null
        var emailTo: String? = null
        var emailSubject: String? = null
        var emailBody: String? = null
        var contactName: String? = null
        var contactPhone: String? = null
        var contactEmail: String? = null
        var contactOrg: String? = null
        var geoLat: Double? = null
        var geoLng: Double? = null
        var calendarSummary: String? = null
        var calendarStart: Long? = null
        var calendarEnd: Long? = null

        when (valueType) {
            Barcode.TYPE_URL -> {
                typeCategory = BarcodeTypeCategory.URL
                url = barcode.url?.url ?: raw
            }
            Barcode.TYPE_WIFI -> {
                typeCategory = BarcodeTypeCategory.WIFI
                val wifi = barcode.wifi
                wifiSsid = wifi?.ssid
                wifiPassword = wifi?.password
                wifiEncryption = when (wifi?.encryptionType) {
                    Barcode.WiFi.TYPE_WPA -> "WPA/WPA2"
                    Barcode.WiFi.TYPE_WEP -> "WEP"
                    Barcode.WiFi.TYPE_OPEN -> "OPEN"
                    else -> "WPA"
                }
            }
            Barcode.TYPE_PHONE -> {
                typeCategory = BarcodeTypeCategory.PHONE
                phone = barcode.phone?.number ?: raw
            }
            Barcode.TYPE_SMS -> {
                typeCategory = BarcodeTypeCategory.SMS
                val sms = barcode.sms
                smsPhone = sms?.phoneNumber
                smsMessage = sms?.message
            }
            Barcode.TYPE_EMAIL -> {
                typeCategory = BarcodeTypeCategory.EMAIL
                val email = barcode.email
                emailTo = email?.address
                emailSubject = email?.subject
                emailBody = email?.body
            }
            Barcode.TYPE_CONTACT_INFO -> {
                typeCategory = BarcodeTypeCategory.CONTACT
                val contact = barcode.contactInfo
                contactName = contact?.name?.formattedName ?: contact?.name?.first
                contactPhone = contact?.phones?.firstOrNull()?.number
                contactEmail = contact?.emails?.firstOrNull()?.address
                contactOrg = contact?.organization
            }
            Barcode.TYPE_GEO -> {
                typeCategory = BarcodeTypeCategory.GEO
                val geo = barcode.geoPoint
                geoLat = geo?.lat
                geoLng = geo?.lng
            }
            Barcode.TYPE_CALENDAR_EVENT -> {
                typeCategory = BarcodeTypeCategory.CALENDAR
                val cal = barcode.calendarEvent
                calendarSummary = cal?.summary
                calendarStart = cal?.start?.rawValue?.toLongOrNull()
                calendarEnd = cal?.end?.rawValue?.toLongOrNull()
            }
            Barcode.TYPE_PRODUCT -> {
                typeCategory = BarcodeTypeCategory.PRODUCT
            }
            Barcode.TYPE_ISBN -> {
                typeCategory = BarcodeTypeCategory.ISBN
            }
            else -> {
                // Fallback detection by prefix regex if raw text has standard schemes
                val lower = raw.lowercase()
                if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("www.")) {
                    typeCategory = BarcodeTypeCategory.URL
                    url = if (lower.startsWith("www.")) "https://$raw" else raw
                } else if (raw.startsWith("WIFI:", ignoreCase = true)) {
                    typeCategory = BarcodeTypeCategory.WIFI
                    val parsedWifi = parseWifiString(raw)
                    wifiSsid = parsedWifi.ssid
                    wifiPassword = parsedWifi.password
                    wifiEncryption = parsedWifi.encryption
                } else if (lower.startsWith("tel:")) {
                    typeCategory = BarcodeTypeCategory.PHONE
                    phone = raw.substring(4)
                } else if (lower.startsWith("smsto:") || lower.startsWith("sms:")) {
                    typeCategory = BarcodeTypeCategory.SMS
                    val parts = raw.split(":", limit = 3)
                    smsPhone = parts.getOrNull(1)
                    smsMessage = parts.getOrNull(2)
                } else if (lower.startsWith("mailto:")) {
                    typeCategory = BarcodeTypeCategory.EMAIL
                    emailTo = raw.substring(7)
                } else if (raw.contains("BEGIN:VCARD", ignoreCase = true)) {
                    typeCategory = BarcodeTypeCategory.CONTACT
                }
            }
        }

        return BarcodeItem(
            rawValue = raw,
            displayValue = display,
            format = format,
            formatName = formatName,
            valueType = valueType,
            typeCategory = typeCategory,
            url = url,
            wifiSsid = wifiSsid,
            wifiPassword = wifiPassword,
            wifiEncryption = wifiEncryption,
            wifiIsHidden = wifiIsHidden,
            phone = phone,
            smsPhone = smsPhone,
            smsMessage = smsMessage,
            emailTo = emailTo,
            emailSubject = emailSubject,
            emailBody = emailBody,
            contactName = contactName,
            contactPhone = contactPhone,
            contactEmail = contactEmail,
            contactOrg = contactOrg,
            geoLat = geoLat,
            geoLng = geoLng,
            calendarSummary = calendarSummary,
            calendarStart = calendarStart,
            calendarEnd = calendarEnd
        )
    }

    fun getFormatName(format: Int): String {
        return when (format) {
            Barcode.FORMAT_QR_CODE -> "QR Code"
            Barcode.FORMAT_AZTEC -> "Aztec"
            Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
            Barcode.FORMAT_PDF417 -> "PDF417"
            Barcode.FORMAT_CODE_128 -> "Code 128"
            Barcode.FORMAT_CODE_39 -> "Code 39"
            Barcode.FORMAT_CODE_93 -> "Code 93"
            Barcode.FORMAT_CODABAR -> "Codabar"
            Barcode.FORMAT_EAN_13 -> "EAN-13"
            Barcode.FORMAT_EAN_8 -> "EAN-8"
            Barcode.FORMAT_ITF -> "ITF"
            Barcode.FORMAT_UPC_A -> "UPC-A"
            Barcode.FORMAT_UPC_E -> "UPC-E"
            else -> "Barcode"
        }
    }

    data class ParsedWifi(val ssid: String, val password: String?, val encryption: String)

    private fun parseWifiString(raw: String): ParsedWifi {
        // format: WIFI:S:MySSID;T:WPA;P:MyPassword;H:false;;
        var ssid = ""
        var password: String? = null
        var encryption = "WPA"

        val regexSsid = "S:([^;]+);".toRegex()
        val regexPass = "P:([^;]*);".toRegex()
        val regexType = "T:([^;]+);".toRegex()

        regexSsid.find(raw)?.let { ssid = it.groupValues[1] }
        regexPass.find(raw)?.let { password = it.groupValues[1] }
        regexType.find(raw)?.let { encryption = it.groupValues[1] }

        return ParsedWifi(ssid, password, encryption)
    }
}
