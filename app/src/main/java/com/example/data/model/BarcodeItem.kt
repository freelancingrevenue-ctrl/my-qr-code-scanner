package com.example.data.model

import com.google.mlkit.vision.barcode.common.Barcode

enum class BarcodeTypeCategory {
    URL,
    WIFI,
    CONTACT,
    PHONE,
    SMS,
    EMAIL,
    GEO,
    CALENDAR,
    PRODUCT,
    ISBN,
    TEXT,
    UNKNOWN
}

data class BarcodeItem(
    val id: Long = 0,
    val rawValue: String,
    val displayValue: String,
    val format: Int = Barcode.FORMAT_QR_CODE,
    val formatName: String = "QR Code",
    val valueType: Int = Barcode.TYPE_TEXT,
    val typeCategory: BarcodeTypeCategory = BarcodeTypeCategory.TEXT,
    val timestamp: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val note: String = "",
    // Parsed fields
    val url: String? = null,
    val wifiSsid: String? = null,
    val wifiPassword: String? = null,
    val wifiEncryption: String? = null,
    val wifiIsHidden: Boolean = false,
    val phone: String? = null,
    val smsPhone: String? = null,
    val smsMessage: String? = null,
    val emailTo: String? = null,
    val emailSubject: String? = null,
    val emailBody: String? = null,
    val contactName: String? = null,
    val contactPhone: String? = null,
    val contactEmail: String? = null,
    val contactOrg: String? = null,
    val geoLat: Double? = null,
    val geoLng: Double? = null,
    val calendarSummary: String? = null,
    val calendarStart: Long? = null,
    val calendarEnd: Long? = null
)
