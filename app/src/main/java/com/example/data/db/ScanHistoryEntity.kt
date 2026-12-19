package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.BarcodeItem
import com.example.data.model.BarcodeTypeCategory

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val rawValue: String,
    val displayValue: String,
    val format: Int,
    val formatName: String,
    val valueType: Int,
    val typeCategoryName: String,
    val timestamp: Long,
    val isFavorite: Boolean = false,
    val note: String = "",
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
) {
    fun toBarcodeItem(): BarcodeItem {
        val category = try {
            BarcodeTypeCategory.valueOf(typeCategoryName)
        } catch (e: Exception) {
            BarcodeTypeCategory.TEXT
        }
        return BarcodeItem(
            id = id,
            rawValue = rawValue,
            displayValue = displayValue,
            format = format,
            formatName = formatName,
            valueType = valueType,
            typeCategory = category,
            timestamp = timestamp,
            isFavorite = isFavorite,
            note = note,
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

    companion object {
        fun fromBarcodeItem(item: BarcodeItem): ScanHistoryEntity {
            return ScanHistoryEntity(
                id = item.id,
                rawValue = item.rawValue,
                displayValue = item.displayValue,
                format = item.format,
                formatName = item.formatName,
                valueType = item.valueType,
                typeCategoryName = item.typeCategory.name,
                timestamp = item.timestamp,
                isFavorite = item.isFavorite,
                note = item.note,
                url = item.url,
                wifiSsid = item.wifiSsid,
                wifiPassword = item.wifiPassword,
                wifiEncryption = item.wifiEncryption,
                wifiIsHidden = item.wifiIsHidden,
                phone = item.phone,
                smsPhone = item.smsPhone,
                smsMessage = item.smsMessage,
                emailTo = item.emailTo,
                emailSubject = item.emailSubject,
                emailBody = item.emailBody,
                contactName = item.contactName,
                contactPhone = item.contactPhone,
                contactEmail = item.contactEmail,
                contactOrg = item.contactOrg,
                geoLat = item.geoLat,
                geoLng = item.geoLng,
                calendarSummary = item.calendarSummary,
                calendarStart = item.calendarStart,
                calendarEnd = item.calendarEnd
            )
        }
    }
}
