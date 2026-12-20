package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.QrCode
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ads.AdMobBannerAd
import com.example.ads.AdMobManager
import com.example.ads.findActivity
import com.example.ui.screens.GalleryScanScreen
import com.example.ui.screens.GenerateQrScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CyanPrimary
import com.example.ui.viewmodel.HistoryViewModel
import com.example.ui.viewmodel.ImageScanViewModel
import com.example.ui.viewmodel.QrGeneratorViewModel
import com.example.ui.viewmodel.ScannerViewModel
import com.example.ui.viewmodel.SettingsViewModel

enum class MainTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SCANNER("Scan", Icons.Filled.QrCodeScanner, Icons.Outlined.QrCodeScanner),
    GALLERY("Image", Icons.Filled.Image, Icons.Outlined.Image),
    GENERATE("Create", Icons.Filled.AddBox, Icons.Outlined.AddBox),
    HISTORY("History", Icons.Filled.History, Icons.Outlined.History),
    SETTINGS("Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun MainScreen() {
    var currentTab by remember { mutableStateOf(MainTab.SCANNER) }

    val scannerViewModel: ScannerViewModel = viewModel()
    val imageScanViewModel: ImageScanViewModel = viewModel()
    val qrGeneratorViewModel: QrGeneratorViewModel = viewModel()
    val historyViewModel: HistoryViewModel = viewModel()
    val settingsViewModel: SettingsViewModel = viewModel()

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val rewardedUntil by AdMobManager.rewardedUnlockedUntil.collectAsStateWithLifecycle()
    val isPremiumActive = remember(rewardedUntil) { System.currentTimeMillis() < rewardedUntil }
    val isRewardedInterstitialLoaded by AdMobManager.isRewardedInterstitialLoaded.collectAsStateWithLifecycle()
    val startupAdHandled by AdMobManager.startupRewardedInterstitialHandled.collectAsStateWithLifecycle()
    val launchTimeMs = remember { System.currentTimeMillis() }
    var showStartupRewardedDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isRewardedInterstitialLoaded, startupAdHandled, isPremiumActive) {
        val withinLaunchWindow = (System.currentTimeMillis() - launchTimeMs) <= 20_000L
        if (!startupAdHandled && !isPremiumActive && isRewardedInterstitialLoaded && withinLaunchWindow && activity != null) {
            AdMobManager.markStartupRewardedInterstitialHandled()
            AdMobManager.setStartupDialogVisible(true)
            showStartupRewardedDialog = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        bottomBar = {
            Column {
                if (!isPremiumActive) {
                    AdMobBannerAd()
                }

                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 8.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                MainTab.values().forEach { tab ->
                    val isSelected = currentTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { currentTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.title
                            )
                        },
                        label = {
                            Text(
                                text = tab.title,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF00363D),
                            selectedTextColor = CyanPrimary,
                            indicatorColor = CyanPrimary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            Crossfade(targetState = currentTab, label = "tab_fade") { tab ->
                when (tab) {
                    MainTab.SCANNER -> {
                        ScannerScreen(
                            scannerViewModel = scannerViewModel,
                            settingsViewModel = settingsViewModel,
                            onNavigateToGalleryScan = { currentTab = MainTab.GALLERY }
                        )
                    }
                    MainTab.GALLERY -> {
                        GalleryScanScreen(
                            viewModel = imageScanViewModel,
                            onNavigateBack = { currentTab = MainTab.SCANNER }
                        )
                    }
                    MainTab.GENERATE -> {
                        GenerateQrScreen(viewModel = qrGeneratorViewModel)
                    }
                    MainTab.HISTORY -> {
                        HistoryScreen(viewModel = historyViewModel)
                    }
                    MainTab.SETTINGS -> {
                        SettingsScreen(viewModel = settingsViewModel)
                    }
                }
            }
        }
    }

    // Startup Rewarded Interstitial Ad opt-in prompt (per Google AdMob policy)
    if (showStartupRewardedDialog) {
        AlertDialog(
            onDismissRequest = {
                showStartupRewardedDialog = false
                AdMobManager.setStartupDialogVisible(false)
            },
            title = { Text("Start Ad-Free for 30 Min") },
            text = {
                Text("Watch a short rewarded interstitial ad now to enjoy 30 minutes without banner or pop-up ads, or skip to start scanning right away.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showStartupRewardedDialog = false
                    AdMobManager.setStartupDialogVisible(false)
                    activity?.let { act -> AdMobManager.showRewardedInterstitial(act) }
                }) {
                    Text("Watch Ad", color = CyanPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showStartupRewardedDialog = false
                    AdMobManager.setStartupDialogVisible(false)
                }) {
                    Text("Skip")
                }
            }
        )
    }
}
