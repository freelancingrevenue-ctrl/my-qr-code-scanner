package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mlkit.ContextActionHelper
import com.example.mlkit.UrlDetector
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldSuccess

/**
 * A small, clickable link preview chip designed for displaying detected URLs in scan results.
 * Instead of displaying raw unformatted text, this displays the domain, URL preview, security badge,
 * and launches the link directly when tapped.
 */
@Composable
fun LinkPreviewChip(
    url: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showCopyButton: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val formattedUrl = remember(url) { UrlDetector.formatUrl(url) }
    val domain = remember(url) { UrlDetector.extractDomain(url) }
    val pathPreview = remember(url) { UrlDetector.extractPathPreview(url) }
    val isSecure = remember(formattedUrl) { formattedUrl.startsWith("https://", ignoreCase = true) }

    val handleClick = {
        if (onClick != null) {
            onClick()
        } else {
            ContextActionHelper.openUrl(context, formattedUrl)
        }
    }

    if (compact) {
        // Compact Pill Variant (useful for in-camera overlay or tight lists)
        Surface(
            modifier = modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable(
                    role = Role.Button,
                    onClick = handleClick
                )
                .testTag("compact_link_preview_chip"),
            shape = RoundedCornerShape(20.dp),
            color = CyanPrimary.copy(alpha = 0.15f),
            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = CyanPrimary,
                    modifier = Modifier.size(16.dp)
                )

                Text(
                    text = domain,
                    color = CyanPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open link in browser",
                    tint = CyanPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    } else {
        // Full Preview Chip Variant with rich domain, path, security indicator, and quick actions
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(
                    role = Role.Button,
                    onClick = handleClick
                )
                .testTag("link_preview_chip"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Leading Web / Globe Badge
                Surface(
                    color = CyanPrimary.copy(alpha = 0.18f),
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = CyanPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Domain + Path Information
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = domain,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (isSecure) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Secure Link (HTTPS)",
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = if (pathPreview.isNotBlank()) pathPreview else formattedUrl,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Tap to open in browser ↗",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CyanPrimary
                    )
                }

                // Quick Action Buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (showCopyButton) {
                        IconButton(
                            onClick = {
                                ContextActionHelper.copyToClipboard(context, formattedUrl, "Link copied to clipboard")
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Link",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = handleClick,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open Link",
                            tint = CyanPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Displays detected URLs as small preview chips. If raw text contains both narrative and URLs,
 * this shows both the narrative text and the interactive link chips.
 */
@Composable
fun DetectedUrlsSection(
    rawText: String,
    modifier: Modifier = Modifier,
    isExplicitUrlType: Boolean = false
) {
    val detectedUrls = remember(rawText) {
        val urls = UrlDetector.extractUrls(rawText)
        if (urls.isEmpty() && isExplicitUrlType && rawText.isNotBlank()) {
            listOf(rawText.trim())
        } else {
            urls
        }
    }
    val isSoleUrl = remember(rawText, detectedUrls) {
        isExplicitUrlType || (detectedUrls.size == 1 && UrlDetector.isSolelyUrl(rawText))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (detectedUrls.isNotEmpty()) {
            // Label
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = CyanPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (detectedUrls.size > 1) "DETECTED LINKS (${detectedUrls.size})" else "DETECTED LINK",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyanPrimary,
                    letterSpacing = 0.5.sp
                )
            }

            // Display Link Preview Chips
            detectedUrls.forEach { url ->
                LinkPreviewChip(url = url)
            }

            // If the raw text is not solely the URL itself, display the full raw text context below
            if (!isSoleUrl && rawText.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "RAW MESSAGE CONTENT",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = rawText,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        } else {
            // Fallback for non-URL raw text
            Text(
                text = rawText,
                fontSize = 14.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
