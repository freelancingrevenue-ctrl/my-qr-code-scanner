package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.ScanHistoryRepository
import com.example.data.model.BarcodeItem
import com.example.data.model.BarcodeTypeCategory
import com.example.mlkit.ContextActionHelper
import com.example.mlkit.QrCodeGenerator
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class GeneratorType(val title: String) {
    TEXT("Text"),
    URL("Website URL"),
    WIFI("Wi-Fi"),
    CONTACT("Contact Card"),
    PHONE("Phone"),
    SMS("SMS"),
    EMAIL("Email"),
    LOCATION("Location")
}

data class QrGeneratorState(
    val selectedType: GeneratorType = GeneratorType.TEXT,
    // Text / URL
    val textContent: String = "https://example.com",
    val urlContent: String = "https://",
    // Wi-Fi
    val wifiSsid: String = "",
    val wifiPassword: String = "",
    val wifiEncryption: String = "WPA",
    val wifiIsHidden: Boolean = false,
    // Contact
    val contactName: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val contactOrg: String = "",
    val contactTitle: String = "",
    val contactUrl: String = "",
    // Phone / SMS / Email
    val phone: String = "",
    val smsPhone: String = "",
    val smsMessage: String = "",
    val emailTo: String = "",
    val emailSubject: String = "",
    val emailBody: String = "",
    // Location
    val geoLat: String = "",
    val geoLng: String = "",
    // Styling
    val foregroundColor: Int = Color.BLACK,
    val backgroundColor: Int = Color.WHITE,
    // Computed output
    val rawPayload: String = "https://example.com",
    val qrBitmap: Bitmap? = null,
    val isGenerating: Boolean = false
)

class QrGeneratorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ScanHistoryRepository = ScanHistoryRepository(
        AppDatabase.getDatabase(application).scanHistoryDao()
    )

    private val _state = MutableStateFlow(QrGeneratorState())
    val state: StateFlow<QrGeneratorState> = _state.asStateFlow()

    init {
        regenerateQr()
    }

    fun setType(type: GeneratorType) {
        _state.update { it.copy(selectedType = type) }
        regenerateQr()
    }

    fun updateText(content: String) {
        _state.update { it.copy(textContent = content) }
        regenerateQr()
    }

    fun updateUrl(url: String) {
        _state.update { it.copy(urlContent = url) }
        regenerateQr()
    }

    fun updateWifi(ssid: String, pass: String, enc: String, hidden: Boolean) {
        _state.update {
            it.copy(wifiSsid = ssid, wifiPassword = pass, wifiEncryption = enc, wifiIsHidden = hidden)
        }
        regenerateQr()
    }

    fun updateContact(name: String, phone: String, email: String, org: String, title: String, url: String) {
        _state.update {
            it.copy(contactName = name, contactPhone = phone, contactEmail = email, contactOrg = org, contactTitle = title, contactUrl = url)
        }
        regenerateQr()
    }

    fun updatePhone(phone: String) {
        _state.update { it.copy(phone = phone) }
        regenerateQr()
    }

    fun updateSms(phone: String, msg: String) {
        _state.update { it.copy(smsPhone = phone, smsMessage = msg) }
        regenerateQr()
    }

    fun updateEmail(to: String, subject: String, body: String) {
        _state.update { it.copy(emailTo = to, emailSubject = subject, emailBody = body) }
        regenerateQr()
    }

    fun updateLocation(lat: String, lng: String) {
        _state.update { it.copy(geoLat = lat, geoLng = lng) }
        regenerateQr()
    }

    fun setColors(foreground: Int, background: Int) {
        _state.update { it.copy(foregroundColor = foreground, backgroundColor = background) }
        regenerateQr()
    }

    private fun computePayload(): String {
        val s = _state.value
        return when (s.selectedType) {
            GeneratorType.TEXT -> s.textContent
            GeneratorType.URL -> s.urlContent
            GeneratorType.WIFI -> QrCodeGenerator.buildWifiPayload(s.wifiSsid, s.wifiPassword, s.wifiEncryption, s.wifiIsHidden)
            GeneratorType.CONTACT -> QrCodeGenerator.buildVCardPayload(s.contactName, s.contactPhone, s.contactEmail, s.contactOrg, s.contactTitle, s.contactUrl)
            GeneratorType.PHONE -> "tel:${s.phone}"
            GeneratorType.SMS -> QrCodeGenerator.buildSmsPayload(s.smsPhone, s.smsMessage)
            GeneratorType.EMAIL -> QrCodeGenerator.buildEmailPayload(s.emailTo, s.emailSubject, s.emailBody)
            GeneratorType.LOCATION -> QrCodeGenerator.buildGeoPayload(s.geoLat, s.geoLng)
        }
    }

    fun regenerateQr() {
        val payload = computePayload()
        if (payload.isBlank()) {
            _state.update { it.copy(rawPayload = "", qrBitmap = null) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isGenerating = true, rawPayload = payload) }
            val bitmap = withContext(Dispatchers.Default) {
                QrCodeGenerator.generateQrBitmap(
                    content = payload,
                    size = 640,
                    foregroundColor = _state.value.foregroundColor,
                    backgroundColor = _state.value.backgroundColor
                )
            }
            _state.update { it.copy(qrBitmap = bitmap, isGenerating = false) }
        }
    }

    fun saveQrToHistory() {
        val s = _state.value
        if (s.rawPayload.isBlank()) return

        val category = when (s.selectedType) {
            GeneratorType.TEXT -> BarcodeTypeCategory.TEXT
            GeneratorType.URL -> BarcodeTypeCategory.URL
            GeneratorType.WIFI -> BarcodeTypeCategory.WIFI
            GeneratorType.CONTACT -> BarcodeTypeCategory.CONTACT
            GeneratorType.PHONE -> BarcodeTypeCategory.PHONE
            GeneratorType.SMS -> BarcodeTypeCategory.SMS
            GeneratorType.EMAIL -> BarcodeTypeCategory.EMAIL
            GeneratorType.LOCATION -> BarcodeTypeCategory.GEO
        }

        val item = BarcodeItem(
            rawValue = s.rawPayload,
            displayValue = s.rawPayload,
            format = Barcode.FORMAT_QR_CODE,
            formatName = "QR Code (Created)",
            valueType = Barcode.TYPE_TEXT,
            typeCategory = category,
            note = "Created with QR Generator"
        )

        viewModelScope.launch {
            repository.insert(item)
            ContextActionHelper.copyToClipboard(getApplication(), s.rawPayload, "Saved & Copied QR payload")
        }
    }

    fun saveImageToGallery() {
        val bitmap = _state.value.qrBitmap ?: return
        ContextActionHelper.saveBitmapToGallery(getApplication(), bitmap, "Created_QR_${System.currentTimeMillis()}")
    }
}
