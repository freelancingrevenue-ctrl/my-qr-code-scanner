package com.example.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.AdMobManager
import com.example.ads.findActivity
import com.example.mlkit.ContextActionHelper
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent
import com.example.ui.viewmodel.GeneratorType
import com.example.ui.viewmodel.QrGeneratorViewModel

data class ColorPreset(
    val name: String,
    val fg: Int,
    val bg: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenerateQrScreen(
    viewModel: QrGeneratorViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val rewardedUntil by AdMobManager.rewardedUnlockedUntil.collectAsStateWithLifecycle()
    val isPremiumActive = remember(rewardedUntil) { System.currentTimeMillis() < rewardedUntil }

    val colorPresets = remember {
        listOf(
            ColorPreset("Classic", AndroidColor.BLACK, AndroidColor.WHITE),
            ColorPreset("Cyber", AndroidColor.parseColor("#00E5FF"), AndroidColor.parseColor("#090D16")),
            ColorPreset("Indigo", AndroidColor.parseColor("#6366F1"), AndroidColor.WHITE),
            ColorPreset("Emerald", AndroidColor.parseColor("#10B981"), AndroidColor.WHITE),
            ColorPreset("Amber", AndroidColor.parseColor("#F59E0B"), AndroidColor.parseColor("#1E293B"))
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "QR Code Creator",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Type Selector Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                items(GeneratorType.values()) { type ->
                    val isSelected = state.selectedType == type
                    val icon: ImageVector = when (type) {
                        GeneratorType.TEXT -> Icons.Default.TextFields
                        GeneratorType.URL -> Icons.Default.Language
                        GeneratorType.WIFI -> Icons.Default.Wifi
                        GeneratorType.CONTACT -> Icons.Default.Person
                        GeneratorType.PHONE -> Icons.Default.Call
                        GeneratorType.SMS -> Icons.Default.Send
                        GeneratorType.EMAIL -> Icons.Default.Email
                        GeneratorType.LOCATION -> Icons.Default.LocationOn
                    }

                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setType(type) },
                        label = { Text(type.title, fontSize = 13.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                        leadingIcon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanPrimary,
                            selectedLabelColor = Color(0xFF00363D),
                            selectedLeadingIconColor = Color(0xFF00363D)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic Inputs Form Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (state.selectedType) {
                        GeneratorType.TEXT -> {
                            OutlinedTextField(
                                value = state.textContent,
                                onValueChange = { viewModel.updateText(it) },
                                label = { Text("Text Content") },
                                placeholder = { Text("Enter plain text or message...") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CyanPrimary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                )
                            )
                        }
                        GeneratorType.URL -> {
                            OutlinedTextField(
                                value = state.urlContent,
                                onValueChange = { viewModel.updateUrl(it) },
                                label = { Text("Website URL") },
                                placeholder = { Text("https://example.com") },
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CyanPrimary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                )
                            )
                        }
                        GeneratorType.WIFI -> {
                            OutlinedTextField(
                                value = state.wifiSsid,
                                onValueChange = { viewModel.updateWifi(it, state.wifiPassword, state.wifiEncryption, state.wifiIsHidden) },
                                label = { Text("Network Name (SSID)") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = state.wifiPassword,
                                onValueChange = { viewModel.updateWifi(state.wifiSsid, it, state.wifiEncryption, state.wifiIsHidden) },
                                label = { Text("Password") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            // Encryption Selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf("WPA", "WEP", "OPEN").forEach { enc ->
                                    FilterChip(
                                        selected = state.wifiEncryption == enc,
                                        onClick = { viewModel.updateWifi(state.wifiSsid, state.wifiPassword, enc, state.wifiIsHidden) },
                                        label = { Text(enc) }
                                    )
                                }
                            }
                        }
                        GeneratorType.CONTACT -> {
                            OutlinedTextField(
                                value = state.contactName,
                                onValueChange = { viewModel.updateContact(it, state.contactPhone, state.contactEmail, state.contactOrg, state.contactTitle, state.contactUrl) },
                                label = { Text("Full Name") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = state.contactPhone,
                                onValueChange = { viewModel.updateContact(state.contactName, it, state.contactEmail, state.contactOrg, state.contactTitle, state.contactUrl) },
                                label = { Text("Phone Number") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = state.contactEmail,
                                onValueChange = { viewModel.updateContact(state.contactName, state.contactPhone, it, state.contactOrg, state.contactTitle, state.contactUrl) },
                                label = { Text("Email Address") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = state.contactOrg,
                                onValueChange = { viewModel.updateContact(state.contactName, state.contactPhone, state.contactEmail, it, state.contactTitle, state.contactUrl) },
                                label = { Text("Company / Organization") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                        GeneratorType.PHONE -> {
                            OutlinedTextField(
                                value = state.phone,
                                onValueChange = { viewModel.updatePhone(it) },
                                label = { Text("Phone Number") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                        GeneratorType.SMS -> {
                            OutlinedTextField(
                                value = state.smsPhone,
                                onValueChange = { viewModel.updateSms(it, state.smsMessage) },
                                label = { Text("Recipient Phone Number") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = state.smsMessage,
                                onValueChange = { viewModel.updateSms(state.smsPhone, it) },
                                label = { Text("Pre-filled Message") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                        GeneratorType.EMAIL -> {
                            OutlinedTextField(
                                value = state.emailTo,
                                onValueChange = { viewModel.updateEmail(it, state.emailSubject, state.emailBody) },
                                label = { Text("Recipient Email") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = state.emailSubject,
                                onValueChange = { viewModel.updateEmail(state.emailTo, it, state.emailBody) },
                                label = { Text("Subject") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = state.emailBody,
                                onValueChange = { viewModel.updateEmail(state.emailTo, state.emailSubject, it) },
                                label = { Text("Email Body") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                        GeneratorType.LOCATION -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.geoLat,
                                    onValueChange = { viewModel.updateLocation(it, state.geoLng) },
                                    label = { Text("Latitude") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                OutlinedTextField(
                                    value = state.geoLng,
                                    onValueChange = { viewModel.updateLocation(state.geoLat, it) },
                                    label = { Text("Longitude") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Color Themes Selector
            Text(
                text = "QR Color Style",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(colorPresets) { preset ->
                    val isSelected = state.foregroundColor == preset.fg && state.backgroundColor == preset.bg
                    Surface(
                        color = Color(preset.bg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.setColors(preset.fg, preset.bg) }
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) CyanPrimary else Color(0x33888888),
                                shape = RoundedCornerShape(12.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.fg))
                            )
                            Text(
                                text = preset.name,
                                color = if (preset.bg == AndroidColor.WHITE) Color.Black else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // QR Preview Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (state.qrBitmap != null) {
                        Surface(
                            color = Color(state.backgroundColor),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .size(240.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, Color(0x22888888), RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            Image(
                                bitmap = state.qrBitmap!!.asImageBitmap(),
                                contentDescription = "Generated QR Code",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(240.dp)
                                .background(Color.DarkGray.copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = CyanPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = state.rawPayload,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Action Buttons (Save to Gallery, Share, Copy)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.saveImageToGallery()
                                activity?.let { act ->
                                    if (!isPremiumActive) {
                                        AdMobManager.showInterstitial(act)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = Color(0xFF00363D))
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Image", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                ContextActionHelper.shareText(context, state.rawPayload, "Share QR Code Content")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share", fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { viewModel.saveQrToHistory() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save to History & Copy", fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Rewarded Ad Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isPremiumActive) EmeraldSuccess.copy(alpha = 0.15f) else IndigoAccent.copy(alpha = 0.15f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPremiumActive) "VIP Ad-Free Active" else "Rewarded Ad: 1 Hr Ad-Free",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isPremiumActive) EmeraldSuccess else IndigoAccent
                                )
                                Text(
                                    text = if (isPremiumActive) "Ad-free experience unlocked" else "Watch a quick ad to unlock ad-free mode",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!isPremiumActive) {
                                Button(
                                    onClick = {
                                        activity?.let { act ->
                                            AdMobManager.showRewarded(
                                                activity = act,
                                                onRewardEarned = {}
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent)
                                ) {
                                    Text("Watch Ad", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
