package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.AdMobManager
import com.example.ads.AdMobNativeAdCard
import com.example.ads.findActivity
import com.example.data.model.BarcodeItem
import com.example.data.model.BarcodeTypeCategory
import com.example.mlkit.UrlDetector
import com.example.ui.components.BarcodeDetailSheet
import com.example.ui.components.LinkPreviewChip
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent
import com.example.ui.viewmodel.HistoryViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val historyList by viewModel.historyList.collectAsStateWithLifecycle()
    val rewardedUntil by AdMobManager.rewardedUnlockedUntil.collectAsStateWithLifecycle()
    val isPremiumActive = remember(rewardedUntil) { System.currentTimeMillis() < rewardedUntil }

    var showClearDialog by remember { mutableStateOf(false) }
    var showRewardedExportDialog by remember { mutableStateOf(false) }
    val isRewardedInterstitialLoaded by AdMobManager.isRewardedInterstitialLoaded.collectAsStateWithLifecycle()

    val categories = remember {
        listOf("All", "Favorites", "URL", "WIFI", "CONTACT", "PHONE", "SMS", "EMAIL", "TEXT")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Top Bar with Actions (Export CSV, Clear)
        TopAppBar(
            title = {
                Text(
                    text = "Scan History",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            actions = {
                if (historyList.isNotEmpty()) {
                    IconButton(onClick = {
                        viewModel.exportHistoryAsCsv()
                        if (!isPremiumActive && isRewardedInterstitialLoaded && activity != null) {
                            showRewardedExportDialog = true
                        }
                    }) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Export CSV")
                    }
                    IconButton(onClick = { showClearDialog = true }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear all history")
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        // Search Field
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            placeholder = { Text("Search scanned codes, URLs, notes...") },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyanPrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            ),
            singleLine = true
        )

        // Filter Chips Row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                val isSelected = when (cat) {
                    "All" -> !uiState.onlyFavorites && uiState.selectedCategoryFilter == null
                    "Favorites" -> uiState.onlyFavorites
                    else -> uiState.selectedCategoryFilter.equals(cat, ignoreCase = true)
                }

                FilterChip(
                    selected = isSelected,
                    onClick = {
                        when (cat) {
                            "All" -> {
                                if (uiState.onlyFavorites) viewModel.toggleOnlyFavorites()
                                viewModel.setCategoryFilter(null)
                            }
                            "Favorites" -> {
                                viewModel.toggleOnlyFavorites()
                                viewModel.setCategoryFilter(null)
                            }
                            else -> {
                                if (uiState.onlyFavorites) viewModel.toggleOnlyFavorites()
                                viewModel.setCategoryFilter(cat)
                            }
                        }
                    },
                    label = { Text(cat, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanPrimary,
                        selectedLabelColor = Color(0xFF00363D)
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        // List or Empty View
        if (historyList.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape,
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (uiState.searchQuery.isNotEmpty()) "No results found" else "No Scanned Codes Yet",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (uiState.searchQuery.isNotEmpty()) "Try a different search keyword" else "Use the live camera or gallery image scanner to scan QR codes and barcodes. They will appear here automatically.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (!isPremiumActive) {
                    Spacer(modifier = Modifier.height(24.dp))
                    AdMobNativeAdCard()
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(historyList, key = { it.id }) { item ->
                    HistoryItemCard(
                        item = item,
                        onClick = { viewModel.selectItem(item) },
                        onToggleFavorite = { viewModel.toggleFavorite(item) },
                        onDelete = { viewModel.deleteItem(item) }
                    )
                }

                if (!isPremiumActive) {
                    item(key = "native_ad_card") {
                        AdMobNativeAdCard()
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }

        // Clear Confirmation Dialog
        if (showClearDialog) {
            AlertDialog(
                onDismissRequest = { showClearDialog = false },
                title = { Text("Clear All History?") },
                text = { Text("This will permanently delete all saved scan records. Are you sure?") },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.clearAllHistory()
                        showClearDialog = false
                    }) {
                        Text("Clear All", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Rewarded Interstitial Opt-In Dialog (per Google AdMob policy)
        if (showRewardedExportDialog) {
            AlertDialog(
                onDismissRequest = { showRewardedExportDialog = false },
                title = { Text("Export Complete — Bonus Reward") },
                text = {
                    Text("Watch a short ad to unlock 30 minutes of ad-free scanning, or skip to continue.")
                },
                confirmButton = {
                    TextButton(onClick = {
                        showRewardedExportDialog = false
                        activity?.let { act -> AdMobManager.showRewardedInterstitial(act) }
                    }) {
                        Text("Watch Ad", color = CyanPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRewardedExportDialog = false }) {
                        Text("Skip")
                    }
                }
            )
        }

        // Detail Bottom Sheet
        uiState.selectedItem?.let { item ->
            BarcodeDetailSheet(
                item = item,
                onDismiss = { viewModel.selectItem(null) },
                onToggleFavorite = { viewModel.toggleFavorite(it) },
                onSaveNote = { itm, note -> viewModel.saveNote(itm, note) }
            )
        }
    }
}

@Composable
fun HistoryItemCard(
    item: BarcodeItem,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val typeColor = when (item.typeCategory) {
        BarcodeTypeCategory.URL -> CyanPrimary
        BarcodeTypeCategory.WIFI -> EmeraldSuccess
        BarcodeTypeCategory.CONTACT -> IndigoAccent
        BarcodeTypeCategory.PHONE -> Color(0xFFF59E0B)
        BarcodeTypeCategory.SMS -> Color(0xFFEC4899)
        BarcodeTypeCategory.EMAIL -> Color(0xFF3B82F6)
        else -> CyanPrimary
    }

    val dateFormatted = remember(item.timestamp) {
        val sdf = SimpleDateFormat("MMM dd • hh:mm a", Locale.getDefault())
        sdf.format(Date(item.timestamp))
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Type Icon
            Surface(
                color = typeColor.copy(alpha = 0.15f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (item.typeCategory) {
                            BarcodeTypeCategory.URL -> Icons.Default.Language
                            BarcodeTypeCategory.WIFI -> Icons.Default.Wifi
                            else -> Icons.Default.QrCode
                        },
                        contentDescription = null,
                        tint = typeColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Text Info
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.formatName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = typeColor
                    )
                    Text(
                        text = "• $dateFormatted",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                val detectedUrl = remember(item) {
                    if (item.typeCategory == BarcodeTypeCategory.URL) item.url ?: item.rawValue
                    else UrlDetector.extractUrls(item.rawValue).firstOrNull()
                }

                if (detectedUrl != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    LinkPreviewChip(url = detectedUrl, compact = true)
                } else {
                    Text(
                        text = item.displayValue.ifEmpty { item.rawValue },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (item.note.isNotBlank()) {
                    Text(
                        text = "Note: ${item.note}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Actions (Star & Delete)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (item.isFavorite) Color(0xFFFBBF24) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
