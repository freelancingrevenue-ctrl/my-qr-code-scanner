package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BarcodeItem
import com.example.data.model.BarcodeTypeCategory
import com.example.mlkit.ContextActionHelper
import com.example.mlkit.UrlDetector
import com.example.ui.components.DetectedUrlsSection
import com.example.ui.components.LinkPreviewChip
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BarcodeDetailSheet(
    item: BarcodeItem,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    onDismiss: () -> Unit,
    onToggleFavorite: (BarcodeItem) -> Unit = {},
    onSaveNote: (BarcodeItem, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var isEditingNote by remember { mutableStateOf(false) }
    var noteText by remember(item) { mutableStateOf(item.note) }

    val typeColor = when (item.typeCategory) {
        BarcodeTypeCategory.URL -> CyanPrimary
        BarcodeTypeCategory.WIFI -> EmeraldSuccess
        BarcodeTypeCategory.CONTACT -> IndigoAccent
        BarcodeTypeCategory.PHONE -> Color(0xFFF59E0B)
        BarcodeTypeCategory.SMS -> Color(0xFFEC4899)
        BarcodeTypeCategory.EMAIL -> Color(0xFF3B82F6)
        BarcodeTypeCategory.GEO -> Color(0xFF10B981)
        BarcodeTypeCategory.PRODUCT, BarcodeTypeCategory.ISBN -> Color(0xFF8B5CF6)
        else -> CyanPrimary
    }

    val typeIcon: ImageVector = when (item.typeCategory) {
        BarcodeTypeCategory.URL -> Icons.Default.Language
        BarcodeTypeCategory.WIFI -> Icons.Default.Wifi
        BarcodeTypeCategory.CONTACT -> Icons.Default.Person
        BarcodeTypeCategory.PHONE -> Icons.Default.Call
        BarcodeTypeCategory.SMS -> Icons.Default.Send
        BarcodeTypeCategory.EMAIL -> Icons.Default.Email
        BarcodeTypeCategory.GEO -> Icons.Default.LocationOn
        BarcodeTypeCategory.PRODUCT, BarcodeTypeCategory.ISBN -> Icons.Default.QrCode
        else -> Icons.Default.QrCode
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header Row: Type Badge + Format + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = typeColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = typeIcon,
                                contentDescription = null,
                                tint = typeColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = item.typeCategory.name,
                                color = typeColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = item.formatName,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onToggleFavorite(item) }) {
                        Icon(
                            imageVector = if (item.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (item.isFavorite) Color(0xFFFBBF24) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Action Button based on Type
            when (item.typeCategory) {
                BarcodeTypeCategory.URL -> {
                    Button(
                        onClick = { ContextActionHelper.openUrl(context, item.url ?: item.rawValue) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = Color(0xFF00363D))
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open in Browser", fontWeight = FontWeight.Bold)
                    }
                }
                BarcodeTypeCategory.WIFI -> {
                    Button(
                        onClick = {
                            val copyInfo = "SSID: ${item.wifiSsid ?: ""}\nPassword: ${item.wifiPassword ?: ""}\nSecurity: ${item.wifiEncryption ?: "WPA"}"
                            ContextActionHelper.copyToClipboard(context, item.wifiPassword ?: item.rawValue, "Wi-Fi Password copied!")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Wifi, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Copy Wi-Fi Password", fontWeight = FontWeight.Bold)
                    }
                }
                BarcodeTypeCategory.PHONE -> {
                    Button(
                        onClick = { ContextActionHelper.dialPhone(context, item.phone ?: item.rawValue) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Call ${item.phone ?: ""}", fontWeight = FontWeight.Bold)
                    }
                }
                BarcodeTypeCategory.SMS -> {
                    Button(
                        onClick = { ContextActionHelper.sendSms(context, item.smsPhone ?: item.rawValue, item.smsMessage) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send SMS", fontWeight = FontWeight.Bold)
                    }
                }
                BarcodeTypeCategory.EMAIL -> {
                    Button(
                        onClick = { ContextActionHelper.sendEmail(context, item.emailTo ?: item.rawValue, item.emailSubject, item.emailBody) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = Color(0xFF00363D))
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Email", fontWeight = FontWeight.Bold)
                    }
                }
                BarcodeTypeCategory.CONTACT -> {
                    Button(
                        onClick = { ContextActionHelper.addContact(context, item) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add to Contacts", fontWeight = FontWeight.Bold)
                    }
                }
                BarcodeTypeCategory.GEO -> {
                    Button(
                        onClick = {
                            if (item.geoLat != null && item.geoLng != null) {
                                ContextActionHelper.openMapLocation(context, item.geoLat, item.geoLng)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View on Google Maps", fontWeight = FontWeight.Bold)
                    }
                }
                BarcodeTypeCategory.PRODUCT, BarcodeTypeCategory.ISBN -> {
                    Button(
                        onClick = { ContextActionHelper.searchWeb(context, item.rawValue) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = Color(0xFF00363D))
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Search Product Online", fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    val detectedUrls = UrlDetector.extractUrls(item.rawValue)
                    if (detectedUrls.isNotEmpty()) {
                        Button(
                            onClick = { ContextActionHelper.openUrl(context, detectedUrls.first()) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = Color(0xFF00363D))
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Link in Browser", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = { ContextActionHelper.copyToClipboard(context, item.rawValue) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = Color(0xFF00363D))
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Copy Content", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Secondary Quick Actions (Copy, Share, Web Search)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { ContextActionHelper.copyToClipboard(context, item.rawValue) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy", fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = { ContextActionHelper.shareText(context, item.rawValue) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = { ContextActionHelper.searchWeb(context, item.rawValue) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Search", fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Structured Information Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "CONTENT DETAILS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )

                    // Specific breakdown
                    when (item.typeCategory) {
                        BarcodeTypeCategory.WIFI -> {
                            DetailItemRow("Network (SSID)", item.wifiSsid ?: "Unknown")
                            item.wifiPassword?.let { DetailItemRow("Password", it, isSecret = true) }
                            item.wifiEncryption?.let { DetailItemRow("Security", it) }
                        }
                        BarcodeTypeCategory.CONTACT -> {
                            item.contactName?.let { DetailItemRow("Name", it) }
                            item.contactPhone?.let { DetailItemRow("Phone", it) }
                            item.contactEmail?.let { DetailItemRow("Email", it) }
                            item.contactOrg?.let { DetailItemRow("Organization", it) }
                        }
                        BarcodeTypeCategory.SMS -> {
                            item.smsPhone?.let { DetailItemRow("To", it) }
                            item.smsMessage?.let { DetailItemRow("Message", it) }
                        }
                        BarcodeTypeCategory.EMAIL -> {
                            item.emailTo?.let { DetailItemRow("To", it) }
                            item.emailSubject?.let { DetailItemRow("Subject", it) }
                            item.emailBody?.let { DetailItemRow("Body", it) }
                        }
                        BarcodeTypeCategory.URL -> {
                            LinkPreviewChip(url = item.url ?: item.rawValue)
                        }
                        BarcodeTypeCategory.GEO -> {
                            DetailItemRow("Coordinates", "${item.geoLat}, ${item.geoLng}")
                        }
                        else -> {
                            val raw = item.displayValue.ifEmpty { item.rawValue }
                            DetectedUrlsSection(
                                rawText = raw,
                                isExplicitUrlType = false
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 0.5.dp)

                    // Timestamp
                    val dateFormatted = remember(item.timestamp) {
                        val sdf = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault())
                        sdf.format(Date(item.timestamp))
                    }
                    Text(
                        text = "Scanned: $dateFormatted",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // User Note Section
            if (isEditingNote) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Personal Note") },
                    placeholder = { Text("Add reference note for this QR code...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanPrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { isEditingNote = false },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSaveNote(item, noteText)
                            isEditingNote = false
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = Color(0xFF00363D))
                    ) {
                        Text("Save Note")
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { isEditingNote = true }
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (item.note.isNotBlank()) item.note else "Add a personal note...",
                            fontSize = 13.sp,
                            color = if (item.note.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (item.note.isNotBlank()) FontWeight.Medium else FontWeight.Normal
                        )
                    }
                    Text(
                        text = "Edit",
                        fontSize = 12.sp,
                        color = CyanPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailItemRow(label: String, value: String, isSecret: Boolean = false) {
    val context = LocalContext.current
    var isRevealed by remember { mutableStateOf(!isSecret) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable {
                ContextActionHelper.copyToClipboard(context, value, "$label copied")
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (isRevealed) value else "••••••••••••",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (isSecret) {
            Text(
                text = if (isRevealed) "Hide" else "Show",
                fontSize = 12.sp,
                color = CyanPrimary,
                modifier = Modifier
                    .clickable { isRevealed = !isRevealed }
                    .padding(4.dp)
            )
        }
    }
}
