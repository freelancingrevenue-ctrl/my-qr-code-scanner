package com.example.ads

import android.content.res.ColorStateList
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView

@Composable
fun AdMobNativeAdCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isInitialized by AdMobManager.isInitialized.collectAsStateWithLifecycle()
    val useTestAdUnits by AdMobManager.useTestAdUnits.collectAsStateWithLifecycle()
    val adUnitId = remember(useTestAdUnits) { AdMobManager.activeNativeUnitId() }

    val onSurfaceColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary.toArgb()

    var loadedNativeAd by remember { mutableStateOf<NativeAd?>(null) }

    DisposableEffect(isInitialized, adUnitId) {
        if (!isInitialized) {
            onDispose { }
        } else {
            var isDisposed = false
            val adLoader = AdLoader.Builder(context, adUnitId)
                .forNativeAd { nativeAd ->
                    if (isDisposed) {
                        nativeAd.destroy()
                        return@forNativeAd
                    }
                    loadedNativeAd?.destroy()
                    loadedNativeAd = nativeAd
                    AdMobManager.setNativeLoaded(true)
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w(
                            "AdMobNativeAdCard",
                            "Native ad failed to load: code=${error.code}, " +
                                "domain=${error.domain}, message=${error.message}, " +
                                "responseInfo=${error.responseInfo}"
                        )
                        AdMobManager.setNativeLoaded(false)
                    }
                })
                .withNativeAdOptions(
                    NativeAdOptions.Builder()
                        .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                        .build()
                )
                .build()

            adLoader.loadAd(AdRequest.Builder().build())

            onDispose {
                isDisposed = true
                loadedNativeAd?.destroy()
                loadedNativeAd = null
                AdMobManager.setNativeLoaded(false)
            }
        }
    }

    val nativeAd = loadedNativeAd ?: return

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        )
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                LayoutInflater.from(ctx).inflate(R.layout.ad_native_card, null) as NativeAdView
            },
            update = { adView ->
                populateNativeAdView(
                    nativeAd = nativeAd,
                    adView = adView,
                    onSurfaceColor = onSurfaceColor,
                    onSurfaceVariantColor = onSurfaceVariantColor,
                    primaryColor = primaryColor,
                    onPrimaryColor = onPrimaryColor
                )
            }
        )
    }
}

private fun populateNativeAdView(
    nativeAd: NativeAd,
    adView: NativeAdView,
    onSurfaceColor: Int,
    onSurfaceVariantColor: Int,
    primaryColor: Int,
    onPrimaryColor: Int
) {
    val headlineView = adView.findViewById<TextView>(R.id.ad_headline)
    val bodyView = adView.findViewById<TextView>(R.id.ad_body)
    val ctaView = adView.findViewById<Button>(R.id.ad_call_to_action)
    val iconView = adView.findViewById<ImageView>(R.id.ad_app_icon)
    val advertiserView = adView.findViewById<TextView>(R.id.ad_advertiser)
    val mediaView = adView.findViewById<MediaView>(R.id.ad_media)

    adView.headlineView = headlineView
    adView.bodyView = bodyView
    adView.callToActionView = ctaView
    adView.iconView = iconView
    adView.advertiserView = advertiserView
    adView.mediaView = mediaView

    headlineView.text = nativeAd.headline.orEmpty()
    headlineView.setTextColor(onSurfaceColor)

    val bodyText = nativeAd.body
    if (bodyText != null) {
        bodyView.text = bodyText
        bodyView.setTextColor(onSurfaceVariantColor)
        bodyView.visibility = View.VISIBLE
    } else {
        bodyView.visibility = View.GONE
    }

    val ctaText = nativeAd.callToAction
    if (ctaText != null) {
        ctaView.text = ctaText
        ctaView.backgroundTintList = ColorStateList.valueOf(primaryColor)
        ctaView.setTextColor(onPrimaryColor)
        ctaView.visibility = View.VISIBLE
    } else {
        ctaView.visibility = View.GONE
    }

    val icon = nativeAd.icon
    if (icon != null) {
        iconView.setImageDrawable(icon.drawable)
        iconView.visibility = View.VISIBLE
    } else {
        iconView.visibility = View.GONE
    }

    val advertiser = nativeAd.advertiser
    if (advertiser != null) {
        advertiserView.text = advertiser
        advertiserView.setTextColor(onSurfaceVariantColor)
        advertiserView.visibility = View.VISIBLE
    } else {
        advertiserView.visibility = View.GONE
    }

    val mediaContent = nativeAd.mediaContent
    if (mediaContent != null && (mediaContent.hasVideoContent() || nativeAd.images.isNotEmpty())) {
        mediaView.mediaContent = mediaContent
        mediaView.visibility = View.VISIBLE
    } else {
        mediaView.visibility = View.GONE
    }

    adView.setNativeAd(nativeAd)
}
