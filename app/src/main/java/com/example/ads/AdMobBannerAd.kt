package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

private const val BANNER_INITIAL_RETRY_MS = 15_000L
private const val BANNER_MAX_RETRY_MS = 120_000L

fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
fun AdMobBannerAd(
    modifier: Modifier = Modifier
) {
    val isInitialized by AdMobManager.isInitialized.collectAsStateWithLifecycle()
    val useTestAdUnits by AdMobManager.useTestAdUnits.collectAsStateWithLifecycle()
    val adUnitId = remember(useTestAdUnits) { AdMobManager.activeBannerUnitId() }
    val lifecycleOwner = LocalLifecycleOwner.current

    if (!isInitialized) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("ad_banner_anchor")
    ) {
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            contentAlignment = Alignment.Center
        ) {
            val widthDp = maxWidth.value.toInt().coerceAtLeast(320)

            key(adUnitId, widthDp) {
                var adViewRef by remember { mutableStateOf<AdView?>(null) }
                val retryHandler = remember { Handler(Looper.getMainLooper()) }
                val retryRunnable = remember {
                    Runnable {
                        adViewRef?.loadAd(AdRequest.Builder().build())
                    }
                }

                DisposableEffect(adUnitId, widthDp, lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> adViewRef?.resume()
                            Lifecycle.Event.ON_PAUSE -> adViewRef?.pause()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)

                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        retryHandler.removeCallbacks(retryRunnable)
                        adViewRef?.destroy()
                        adViewRef = null
                        AdMobManager.setBannerLoaded(false)
                    }
                }

                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    factory = { ctx ->
                        var retryDelayMs = BANNER_INITIAL_RETRY_MS
                        val container = FrameLayout(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            )
                        }
                        val adView = AdView(ctx).apply {
                            this.adUnitId = adUnitId
                            setAdSize(
                                AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, widthDp)
                            )
                            adListener = object : AdListener() {
                                override fun onAdLoaded() {
                                    Log.d("AdMobBannerAd", "Anchored banner loaded: $adUnitId")
                                    retryDelayMs = BANNER_INITIAL_RETRY_MS
                                    retryHandler.removeCallbacks(retryRunnable)
                                    AdMobManager.setBannerLoaded(true)
                                }

                                override fun onAdFailedToLoad(error: LoadAdError) {
                                    Log.w(
                                        "AdMobBannerAd",
                                        "Anchored banner failed to load: code=${error.code}, " +
                                            "domain=${error.domain}, message=${error.message}, " +
                                            "responseInfo=${error.responseInfo}"
                                    )
                                    AdMobManager.setBannerLoaded(false)
                                    retryHandler.removeCallbacks(retryRunnable)
                                    retryHandler.postDelayed(retryRunnable, retryDelayMs)
                                    retryDelayMs = (retryDelayMs * 2).coerceAtMost(BANNER_MAX_RETRY_MS)
                                }
                            }
                            loadAd(AdRequest.Builder().build())
                        }
                        adViewRef = adView
                        container.addView(adView)
                        container
                    }
                )
            }
        }
        // Subtle clearance above bottom NavigationBar to prevent accidental clicks
        Spacer(modifier = Modifier.height(4.dp))
    }
}
