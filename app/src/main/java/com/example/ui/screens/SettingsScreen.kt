package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.ads.AdCategory
import com.example.ads.AdMobManager
import com.example.ads.findActivity
import com.example.mlkit.ContextActionHelper
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent
import com.example.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isAdsInitialized by AdMobManager.isInitialized.collectAsStateWithLifecycle()
    val isInterstitialLoaded by AdMobManager.isInterstitialLoaded.collectAsStateWithLifecycle()
    val isRewardedLoaded by AdMobManager.isRewardedLoaded.collectAsStateWithLifecycle()
    val isRewardedInterstitialLoaded by AdMobManager.isRewardedInterstitialLoaded.collectAsStateWithLifecycle()
    val isAppOpenLoaded by AdMobManager.isAppOpenLoaded.collectAsStateWithLifecycle()
    val isBannerLoaded by AdMobManager.isBannerLoaded.collectAsStateWithLifecycle()
    val isNativeLoaded by AdMobManager.isNativeLoaded.collectAsStateWithLifecycle()
    val useTestAdUnits by AdMobManager.useTestAdUnits.collectAsStateWithLifecycle()
    val lastAdMessage by AdMobManager.lastMessage.collectAsStateWithLifecycle()
    val rewardedUntil by AdMobManager.rewardedUnlockedUntil.collectAsStateWithLifecycle()
    val isPremiumActive = remember(rewardedUntil) { System.currentTimeMillis() < rewardedUntil }
    var showRewardedInterstitialPrompt by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Settings",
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Scanner Preferences Card
            Text(
                text = "SCANNER BEHAVIOR",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = CyanPrimary,
                letterSpacing = 1.sp
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SettingSwitchRow(
                        icon = Icons.Default.Vibration,
                        title = "Vibrate on Scan",
                        subtitle = "Provide tactile feedback upon detecting a code",
                        checked = state.vibrateOnScan,
                        onCheckedChange = { viewModel.setVibrateOnScan(it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp))

                    SettingSwitchRow(
                        icon = Icons.Default.VolumeUp,
                        title = "Beep Sound on Scan",
                        subtitle = "Play confirmation tone upon detecting a code",
                        checked = state.beepOnScan,
                        onCheckedChange = { viewModel.setBeepOnScan(it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp))

                    SettingSwitchRow(
                        icon = Icons.Default.ContentCopy,
                        title = "Auto-Copy to Clipboard",
                        subtitle = "Automatically copy scanned QR code content to the system clipboard upon a successful scan",
                        checked = state.autoCopy,
                        onCheckedChange = { viewModel.setAutoCopy(it) },
                        switchTestTag = "auto_copy_switch"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp))

                    SettingSwitchRow(
                        icon = Icons.Default.OpenInBrowser,
                        title = "Auto Open Web Links",
                        subtitle = "Directly open URL barcodes in browser",
                        checked = state.autoOpenUrl,
                        onCheckedChange = { viewModel.setAutoOpenUrl(it) }
                    )
                }
            }

            // Engine & Privacy Card
            Text(
                text = "ENGINE & PRIVACY",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = CyanPrimary,
                letterSpacing = 1.sp
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = EmeraldSuccess.copy(alpha = 0.15f),
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(22.dp))
                            }
                        }

                        Column {
                            Text("100% On-Device Processing", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Powered by Google ML Kit Barcode API", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Text(
                        text = "Camera frames and images are processed completely on your device without sending any visual data or barcode contents to external servers.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            }

            // Supported Formats
            Text(
                text = "SUPPORTED CODE FORMATS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = CyanPrimary,
                letterSpacing = 1.sp
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• 2D Formats: QR Code, Aztec, Data Matrix, PDF417", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text("• 1D Retail & Products: EAN-13, EAN-8, UPC-A, UPC-E", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text("• 1D Industrial: Code 128, Code 39, Code 93, Codabar, ITF", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            // Google AdMob Monetization Section
            Text(
                text = "GOOGLE ADMOB MONETIZATION",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = CyanPrimary,
                letterSpacing = 1.sp
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header with App ID and Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App ID",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = AdMobManager.APP_ID,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = lastAdMessage,
                                fontSize = 12.sp,
                                color = if (isAdsInitialized) EmeraldSuccess else CyanPrimary
                            )
                        }

                        Surface(
                            color = if (isAdsInitialized) EmeraldSuccess.copy(alpha = 0.2f) else CyanPrimary.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isAdsInitialized) "Online" else "Connecting",
                                color = if (isAdsInitialized) EmeraldSuccess else CyanPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // 1. Banner
                    AdUnitStatusRow(
                        title = "${AdCategory.BANNER.title} Ad",
                        unitId = "${AdCategory.BANNER.unitId}\n${AdCategory.BANNER.placementSummary}",
                        badgeText = when {
                            isPremiumActive -> "VIP Off"
                            isBannerLoaded -> "Loaded"
                            else -> "Active"
                        },
                        isPositive = isBannerLoaded || isPremiumActive
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // 2. Native Advanced
                    AdUnitStatusRow(
                        title = "${AdCategory.NATIVE_ADVANCED.title} Ad",
                        unitId = "${AdCategory.NATIVE_ADVANCED.unitId}\n${AdCategory.NATIVE_ADVANCED.placementSummary}",
                        badgeText = when {
                            isPremiumActive -> "VIP Off"
                            isNativeLoaded -> "Loaded"
                            else -> "Active"
                        },
                        isPositive = isNativeLoaded || isPremiumActive
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // 3. Interstitial
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Interstitial Ad",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${AdCategory.INTERSTITIAL.unitId}\n${AdCategory.INTERSTITIAL.placementSummary}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (!isInterstitialLoaded) {
                                    AdMobManager.loadInterstitial(context)
                                } else {
                                    activity?.let { act -> AdMobManager.showInterstitial(act) }
                                }
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (isInterstitialLoaded) "Show" else "Load",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // 4. Rewarded
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Rewarded Ad",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isPremiumActive) "VIP Ad-Free Active" else "${AdCategory.REWARDED.unitId}\n${AdCategory.REWARDED.placementSummary}",
                                fontSize = 11.sp,
                                color = if (isPremiumActive) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (!isRewardedLoaded) {
                                    AdMobManager.loadRewarded(context)
                                } else {
                                    activity?.let { act ->
                                        AdMobManager.showRewarded(activity = act, onRewardEarned = {})
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRewardedLoaded) IndigoAccent else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Text(
                                text = if (isRewardedLoaded) "Watch Ad" else "Load",
                                color = if (isRewardedLoaded) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // 5. Rewarded Interstitial
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Rewarded Interstitial",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${AdCategory.REWARDED_INTERSTITIAL.unitId}\n${AdCategory.REWARDED_INTERSTITIAL.placementSummary}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (!isRewardedInterstitialLoaded) {
                                    AdMobManager.loadRewardedInterstitial(context)
                                } else {
                                    showRewardedInterstitialPrompt = true
                                }
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (isRewardedInterstitialLoaded) "Watch" else "Load",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // 6. App Open
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App Open Ad",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${AdCategory.APP_OPEN.unitId}\n${AdCategory.APP_OPEN.placementSummary}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (!isAppOpenLoaded) {
                                    AdMobManager.loadAppOpenAd(context)
                                } else {
                                    activity?.let { act -> AdMobManager.showAppOpenAdIfAvailable(act) }
                                }
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (isAppOpenLoaded) "Show" else "Load",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // Compliant AdMob Live Placement Summary + Manual Reload
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AdMob Compliant Placements",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Balanced live ads for all users: bottom banner, one native card in History, app open (4 min cooldown), interstitial (every 5 scans / 2 min cooldown), and opt-in rewarded ads.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { AdMobManager.reloadAllAds(context) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("reload_all_ads_button")
                        ) {
                            Text(
                                text = "Reload",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // Sample Test Ad Units Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Use Google Test Ad Units",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (useTestAdUnits) {
                                    "Serving Google sample test ads"
                                } else {
                                    "Serving your live AdMob ad units"
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = useTestAdUnits,
                            onCheckedChange = { AdMobManager.setUseTestAdUnits(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF00363D),
                                checkedTrackColor = CyanPrimary
                            )
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // app-ads.txt Verification Note
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "app-ads.txt Verification",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanPrimary
                                )
                                OutlinedButton(
                                    onClick = {
                                        ContextActionHelper.copyToClipboard(
                                            context = context,
                                            text = AdMobManager.APP_ADS_TXT_RECORD,
                                            toastMessage = "app-ads.txt copied"
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Copy", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                text = AdMobManager.APP_ADS_TXT_RECORD,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Publish app-ads.txt at the root of your Google Play developer website (e.g. yourdomain.com/app-ads.txt) and allow 24h for AdMob to crawl and verify.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showRewardedInterstitialPrompt) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showRewardedInterstitialPrompt = false },
            title = { Text("Unlock 30 Min Ad-Free") },
            text = {
                Text("Watch a short rewarded interstitial ad to enjoy 30 minutes without banner or interstitial ads.")
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showRewardedInterstitialPrompt = false
                    activity?.let { act -> AdMobManager.showRewardedInterstitial(act) }
                }) {
                    Text("Watch Ad", color = CyanPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showRewardedInterstitialPrompt = false }) {
                    Text("Skip")
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    switchTestTag: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = CyanPrimary.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(20.dp))
                }
            }

            Column {
                Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(text = subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        val switchModifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = switchModifier,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF00363D),
                checkedTrackColor = CyanPrimary
            )
        )
    }
}

@Composable
private fun AdUnitStatusRow(
    title: String,
    unitId: String,
    badgeText: String,
    isPositive: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = unitId,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            color = (if (isPositive) EmeraldSuccess else CyanPrimary).copy(alpha = 0.15f),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = badgeText,
                color = if (isPositive) EmeraldSuccess else CyanPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

