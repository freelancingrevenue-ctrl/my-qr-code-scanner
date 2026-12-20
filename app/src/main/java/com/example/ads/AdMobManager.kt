package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import java.lang.ref.WeakReference
import java.util.Date
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object AdMobManager {
    private const val TAG = "AdMobManager"

    // Private Google AdMob Account — referenced internally by category from AdMobUnits
    internal const val BANNER_AD_UNIT_ID = AdMobUnits.BANNER_AD_UNIT_ID
    internal const val INTERSTITIAL_AD_UNIT_ID = AdMobUnits.INTERSTITIAL_AD_UNIT_ID
    internal const val REWARDED_AD_UNIT_ID = AdMobUnits.REWARDED_AD_UNIT_ID
    internal const val REWARDED_INTERSTITIAL_AD_UNIT_ID = AdMobUnits.REWARDED_INTERSTITIAL_AD_UNIT_ID
    internal const val NATIVE_AD_UNIT_ID = AdMobUnits.NATIVE_AD_UNIT_ID
    internal const val APP_OPEN_AD_UNIT_ID = AdMobUnits.APP_OPEN_AD_UNIT_ID

    // User-comfortable Google AdMob pacing / cooldown intervals (no excessive ads)
    private const val INTERSTITIAL_SCANS_THRESHOLD = 5
    private const val INTERSTITIAL_COOLDOWN_MS = 120_000L
    private const val APP_OPEN_COOLDOWN_MS = 240_000L
    private const val APP_OPEN_EXPIRY_HOURS = 4L

    // Exponential retry backoff for transient load failures / pending fill
    private const val INITIAL_RETRY_MS = 15_000L
    private const val MAX_RETRY_MS = 120_000L

    // Official Google AdMob Sample Test Ad Unit IDs (used only if Test Mode is toggled ON)
    private const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/9214589741"
    private const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    private const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    private const val TEST_REWARDED_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/5354046379"
    private const val TEST_NATIVE_ID = "ca-app-pub-3940256099942544/2247696110"
    private const val TEST_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _useTestAdUnits = MutableStateFlow(false)
    val useTestAdUnits: StateFlow<Boolean> = _useTestAdUnits.asStateFlow()

    private val _isInterstitialLoaded = MutableStateFlow(false)
    val isInterstitialLoaded: StateFlow<Boolean> = _isInterstitialLoaded.asStateFlow()

    private val _isRewardedLoaded = MutableStateFlow(false)
    val isRewardedLoaded: StateFlow<Boolean> = _isRewardedLoaded.asStateFlow()

    private val _isRewardedInterstitialLoaded = MutableStateFlow(false)
    val isRewardedInterstitialLoaded: StateFlow<Boolean> = _isRewardedInterstitialLoaded.asStateFlow()

    private val _isAppOpenLoaded = MutableStateFlow(false)
    val isAppOpenLoaded: StateFlow<Boolean> = _isAppOpenLoaded.asStateFlow()

    private val _isBannerLoaded = MutableStateFlow(false)
    val isBannerLoaded: StateFlow<Boolean> = _isBannerLoaded.asStateFlow()

    private val _isNativeLoaded = MutableStateFlow(false)
    val isNativeLoaded: StateFlow<Boolean> = _isNativeLoaded.asStateFlow()

    private val _lastMessage = MutableStateFlow("AdMob initializing...")
    val lastMessage: StateFlow<String> = _lastMessage.asStateFlow()

    private val _rewardedUnlockedUntil = MutableStateFlow(0L)
    val rewardedUnlockedUntil: StateFlow<Long> = _rewardedUnlockedUntil.asStateFlow()

    private val _startupRewardedInterstitialHandled = MutableStateFlow(false)
    val startupRewardedInterstitialHandled: StateFlow<Boolean> = _startupRewardedInterstitialHandled.asStateFlow()

    @Volatile
    private var isStartupDialogVisible = false

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var appOpenAd: AppOpenAd? = null

    private var isInitializing = false
    private var isLoadingInterstitial = false
    private var isLoadingRewarded = false
    private var isLoadingRewardedInterstitial = false
    private var isLoadingAppOpen = false
    private var isShowingFullScreenAd = false

    private var appOpenLoadTime: Long = 0L
    private var lastAppOpenShownTime: Long = 0L
    private var lastInterstitialShownTime: Long = 0L
    private var scanCount = 0
    private var appContext: Context? = null
    private var activeActivityRef: WeakReference<Activity>? = null
    private var isAppInForeground = false

    // Backoff state per format
    private var interstitialRetryMs = INITIAL_RETRY_MS
    private var rewardedRetryMs = INITIAL_RETRY_MS
    private var rewardedInterstitialRetryMs = INITIAL_RETRY_MS
    private var appOpenRetryMs = INITIAL_RETRY_MS

    private val retryInterstitialRunnable = Runnable { if (isAppInForeground) loadInterstitial() }
    private val retryRewardedRunnable = Runnable { if (isAppInForeground) loadRewarded() }
    private val retryRewardedInterstitialRunnable = Runnable { if (isAppInForeground) loadRewardedInterstitial() }
    private val retryAppOpenRunnable = Runnable { if (isAppInForeground) loadAppOpenAd() }

    fun activeBannerUnitId(): String =
        if (_useTestAdUnits.value) TEST_BANNER_ID else BANNER_AD_UNIT_ID

    fun activeInterstitialUnitId(): String =
        if (_useTestAdUnits.value) TEST_INTERSTITIAL_ID else INTERSTITIAL_AD_UNIT_ID

    fun activeRewardedUnitId(): String =
        if (_useTestAdUnits.value) TEST_REWARDED_ID else REWARDED_AD_UNIT_ID

    fun activeRewardedInterstitialUnitId(): String =
        if (_useTestAdUnits.value) TEST_REWARDED_INTERSTITIAL_ID else REWARDED_INTERSTITIAL_AD_UNIT_ID

    fun activeNativeUnitId(): String =
        if (_useTestAdUnits.value) TEST_NATIVE_ID else NATIVE_AD_UNIT_ID

    fun activeAppOpenUnitId(): String =
        if (_useTestAdUnits.value) TEST_APP_OPEN_ID else APP_OPEN_AD_UNIT_ID

    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        if (context is Activity) {
            updateActiveActivity(context)
        }
        if (_isInitialized.value) {
            preloadAll(appCtx)
            return
        }
        if (isInitializing) return
        isInitializing = true

        initScope.launch {
            try {
                MobileAds.initialize(appCtx) { initializationStatus ->
                    Log.d(TAG, "AdMob initialized: ${initializationStatus.adapterStatusMap.keys}")
                    mainHandler.post {
                        isInitializing = false
                        _isInitialized.value = true
                        _lastMessage.value = statusReadyMessage()
                        preloadAll(appCtx)
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "AdMob initialization failed: ${t.message}", t)
                mainHandler.post {
                    isInitializing = false
                    _lastMessage.value = "AdMob unavailable. Retrying on next launch."
                }
            }
        }
    }

    fun updateActiveActivity(activity: Activity?) {
        activeActivityRef = activity?.let { WeakReference(it) }
    }

    fun setAppInForeground(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (inForeground) {
            appContext?.let { ctx ->
                if (_isInitialized.value) {
                    preloadAll(ctx)
                }
            }
        } else {
            cancelAllRetries()
        }
    }

    fun setUseTestAdUnits(enabled: Boolean) {
        if (_useTestAdUnits.value == enabled) return
        _useTestAdUnits.value = enabled
        cancelAllRetries()
        resetRetryBackoff()
        interstitialAd = null
        rewardedAd = null
        rewardedInterstitialAd = null
        appOpenAd = null
        isLoadingInterstitial = false
        isLoadingRewarded = false
        isLoadingRewardedInterstitial = false
        isLoadingAppOpen = false
        _isInterstitialLoaded.value = false
        _isRewardedLoaded.value = false
        _isRewardedInterstitialLoaded.value = false
        _isAppOpenLoaded.value = false
        _lastMessage.value = statusReadyMessage()
        appContext?.let { ctx ->
            if (_isInitialized.value) {
                preloadAll(ctx)
            }
        }
    }

    fun reloadAllAds(context: Context? = appContext) {
        val ctx = context?.applicationContext ?: return
        resetRetryBackoff()
        if (!_isInitialized.value) {
            initialize(ctx)
            return
        }
        _lastMessage.value = "Requesting live ads from AdMob..."
        preloadAll(ctx)
    }

    fun setBannerLoaded(loaded: Boolean) {
        _isBannerLoaded.value = loaded
    }

    fun setNativeLoaded(loaded: Boolean) {
        _isNativeLoaded.value = loaded
    }

    private fun statusReadyMessage(): String =
        if (_useTestAdUnits.value) {
            "Google sample test ad units active"
        } else {
            "Live AdMob ad units active"
        }

    private fun formatLoadFailureMessage(error: LoadAdError): String =
        when (error.code) {
            AdRequest.ERROR_CODE_NO_FILL -> "Waiting for live ad fill (auto-retrying)"
            AdRequest.ERROR_CODE_NETWORK_ERROR -> "Network unavailable for ads (auto-retrying)"
            else -> statusReadyMessage()
        }

    private fun logLoadError(format: String, error: LoadAdError) {
        Log.w(
            TAG,
            "$format failed to load: code=${error.code}, domain=${error.domain}, " +
                "message=${error.message}, responseInfo=${error.responseInfo}"
        )
    }

    private fun resetRetryBackoff() {
        interstitialRetryMs = INITIAL_RETRY_MS
        rewardedRetryMs = INITIAL_RETRY_MS
        rewardedInterstitialRetryMs = INITIAL_RETRY_MS
        appOpenRetryMs = INITIAL_RETRY_MS
    }

    private fun cancelAllRetries() {
        mainHandler.removeCallbacks(retryInterstitialRunnable)
        mainHandler.removeCallbacks(retryRewardedRunnable)
        mainHandler.removeCallbacks(retryRewardedInterstitialRunnable)
        mainHandler.removeCallbacks(retryAppOpenRunnable)
    }

    private fun preloadAll(context: Context) {
        loadAppOpenAd(context)
        loadInterstitial(context)
        loadRewarded(context)
        loadRewardedInterstitial(context)
    }

    // ---- Interstitial Ad (natural transition points with cooldown) ----

    fun loadInterstitial(context: Context? = appContext) {
        val ctx = context?.applicationContext ?: return
        if (!_isInitialized.value || isLoadingInterstitial || interstitialAd != null) return
        isLoadingInterstitial = true
        mainHandler.removeCallbacks(retryInterstitialRunnable)

        mainHandler.post {
            InterstitialAd.load(
                ctx,
                activeInterstitialUnitId(),
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        Log.d(TAG, "Interstitial ad loaded")
                        interstitialAd = ad
                        isLoadingInterstitial = false
                        interstitialRetryMs = INITIAL_RETRY_MS
                        _isInterstitialLoaded.value = true
                        _lastMessage.value = statusReadyMessage()
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        logLoadError("Interstitial", loadAdError)
                        interstitialAd = null
                        isLoadingInterstitial = false
                        _isInterstitialLoaded.value = false
                        _lastMessage.value = formatLoadFailureMessage(loadAdError)
                        if (isAppInForeground) {
                            mainHandler.postDelayed(retryInterstitialRunnable, interstitialRetryMs)
                            interstitialRetryMs = (interstitialRetryMs * 2).coerceAtMost(MAX_RETRY_MS)
                        }
                    }
                }
            )
        }
    }

    fun showInterstitial(activity: Activity, onClosed: (() -> Unit)? = null) {
        if (isPremiumActive() || isShowingFullScreenAd) {
            onClosed?.invoke()
            return
        }

        val ad = interstitialAd
        if (ad == null) {
            loadInterstitial(activity)
            onClosed?.invoke()
            return
        }

        mainHandler.post {
            if (activity.isFinishing || activity.isDestroyed) {
                onClosed?.invoke()
                return@post
            }
            isShowingFullScreenAd = true
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    isShowingFullScreenAd = false
                    lastInterstitialShownTime = System.currentTimeMillis()
                    interstitialAd = null
                    _isInterstitialLoaded.value = false
                    loadInterstitial(activity)
                    onClosed?.invoke()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "Interstitial failed to show: code=${adError.code}, message=${adError.message}")
                    isShowingFullScreenAd = false
                    interstitialAd = null
                    _isInterstitialLoaded.value = false
                    loadInterstitial(activity)
                    onClosed?.invoke()
                }

                override fun onAdShowedFullScreenContent() {
                    Log.d(TAG, "Interstitial showed")
                }
            }
            ad.show(activity)
        }
    }

    // ---- Rewarded Ad (strictly user opt-in per AdMob policy) ----

    fun loadRewarded(context: Context? = appContext) {
        val ctx = context?.applicationContext ?: return
        if (!_isInitialized.value || isLoadingRewarded || rewardedAd != null) return
        isLoadingRewarded = true
        mainHandler.removeCallbacks(retryRewardedRunnable)

        mainHandler.post {
            RewardedAd.load(
                ctx,
                activeRewardedUnitId(),
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        Log.d(TAG, "Rewarded ad loaded")
                        rewardedAd = ad
                        isLoadingRewarded = false
                        rewardedRetryMs = INITIAL_RETRY_MS
                        _isRewardedLoaded.value = true
                        _lastMessage.value = statusReadyMessage()
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        logLoadError("Rewarded", loadAdError)
                        rewardedAd = null
                        isLoadingRewarded = false
                        _isRewardedLoaded.value = false
                        _lastMessage.value = formatLoadFailureMessage(loadAdError)
                        if (isAppInForeground) {
                            mainHandler.postDelayed(retryRewardedRunnable, rewardedRetryMs)
                            rewardedRetryMs = (rewardedRetryMs * 2).coerceAtMost(MAX_RETRY_MS)
                        }
                    }
                }
            )
        }
    }

    fun showRewarded(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onAdClosed: (() -> Unit)? = null
    ) {
        if (isShowingFullScreenAd) {
            onAdClosed?.invoke()
            return
        }

        val ad = rewardedAd
        if (ad == null) {
            loadRewarded(activity)
            onAdClosed?.invoke()
            return
        }

        mainHandler.post {
            if (activity.isFinishing || activity.isDestroyed) {
                onAdClosed?.invoke()
                return@post
            }
            isShowingFullScreenAd = true
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    isShowingFullScreenAd = false
                    rewardedAd = null
                    _isRewardedLoaded.value = false
                    loadRewarded(activity)
                    onAdClosed?.invoke()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "Rewarded failed to show: code=${adError.code}, message=${adError.message}")
                    isShowingFullScreenAd = false
                    rewardedAd = null
                    _isRewardedLoaded.value = false
                    loadRewarded(activity)
                    onAdClosed?.invoke()
                }
            }
            ad.show(activity) {
                grantAdFreeReward(minutes = 60)
                onRewardEarned()
            }
        }
    }

    // ---- Rewarded Interstitial Ad (show only after opt-in intro dialog) ----

    fun loadRewardedInterstitial(context: Context? = appContext) {
        val ctx = context?.applicationContext ?: return
        if (!_isInitialized.value || isLoadingRewardedInterstitial || rewardedInterstitialAd != null) return
        isLoadingRewardedInterstitial = true
        mainHandler.removeCallbacks(retryRewardedInterstitialRunnable)

        mainHandler.post {
            RewardedInterstitialAd.load(
                ctx,
                activeRewardedInterstitialUnitId(),
                AdRequest.Builder().build(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        Log.d(TAG, "Rewarded Interstitial ad loaded")
                        rewardedInterstitialAd = ad
                        isLoadingRewardedInterstitial = false
                        rewardedInterstitialRetryMs = INITIAL_RETRY_MS
                        _isRewardedInterstitialLoaded.value = true
                        _lastMessage.value = statusReadyMessage()
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        logLoadError("Rewarded Interstitial", loadAdError)
                        rewardedInterstitialAd = null
                        isLoadingRewardedInterstitial = false
                        _isRewardedInterstitialLoaded.value = false
                        _lastMessage.value = formatLoadFailureMessage(loadAdError)
                        if (isAppInForeground) {
                            mainHandler.postDelayed(retryRewardedInterstitialRunnable, rewardedInterstitialRetryMs)
                            rewardedInterstitialRetryMs = (rewardedInterstitialRetryMs * 2).coerceAtMost(MAX_RETRY_MS)
                        }
                    }
                }
            )
        }
    }

    fun showRewardedInterstitial(
        activity: Activity,
        onRewardEarned: () -> Unit = {},
        onAdClosed: (() -> Unit)? = null
    ) {
        if (isShowingFullScreenAd) {
            onAdClosed?.invoke()
            return
        }

        val ad = rewardedInterstitialAd
        if (ad == null) {
            loadRewardedInterstitial(activity)
            onAdClosed?.invoke()
            return
        }

        mainHandler.post {
            if (activity.isFinishing || activity.isDestroyed) {
                onAdClosed?.invoke()
                return@post
            }
            isShowingFullScreenAd = true
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    isShowingFullScreenAd = false
                    rewardedInterstitialAd = null
                    _isRewardedInterstitialLoaded.value = false
                    loadRewardedInterstitial(activity)
                    onAdClosed?.invoke()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "Rewarded Interstitial failed to show: code=${adError.code}, message=${adError.message}")
                    isShowingFullScreenAd = false
                    rewardedInterstitialAd = null
                    _isRewardedInterstitialLoaded.value = false
                    loadRewardedInterstitial(activity)
                    onAdClosed?.invoke()
                }
            }
            ad.show(activity) {
                grantAdFreeReward(minutes = 30)
                onRewardEarned()
            }
        }
    }

    // ---- App Open Ad (launch / resume from background only, with cooldown) ----

    private fun wasLoadTimeLessThanNHoursAgo(numHours: Long = APP_OPEN_EXPIRY_HOURS): Boolean {
        val dateDifference = Date().time - appOpenLoadTime
        val numMillisPerHour = 3_600_000L
        return dateDifference < numMillisPerHour * numHours
    }

    private fun isAppOpenAdAvailable(): Boolean {
        return appOpenAd != null && wasLoadTimeLessThanNHoursAgo(APP_OPEN_EXPIRY_HOURS)
    }

    fun loadAppOpenAd(context: Context? = appContext) {
        val ctx = context?.applicationContext ?: return
        if (!_isInitialized.value || isLoadingAppOpen || isAppOpenAdAvailable()) return
        isLoadingAppOpen = true
        mainHandler.removeCallbacks(retryAppOpenRunnable)

        mainHandler.post {
            AppOpenAd.load(
                ctx,
                activeAppOpenUnitId(),
                AdRequest.Builder().build(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        Log.d(TAG, "App Open ad loaded")
                        appOpenAd = ad
                        appOpenLoadTime = Date().time
                        isLoadingAppOpen = false
                        appOpenRetryMs = INITIAL_RETRY_MS
                        _isAppOpenLoaded.value = true
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        logLoadError("App Open", loadAdError)
                        appOpenAd = null
                        isLoadingAppOpen = false
                        _isAppOpenLoaded.value = false
                        if (isAppInForeground) {
                            mainHandler.postDelayed(retryAppOpenRunnable, appOpenRetryMs)
                            appOpenRetryMs = (appOpenRetryMs * 2).coerceAtMost(MAX_RETRY_MS)
                        }
                    }
                }
            )
        }
    }

    fun markStartupRewardedInterstitialHandled() {
        _startupRewardedInterstitialHandled.value = true
    }

    fun setStartupDialogVisible(visible: Boolean) {
        isStartupDialogVisible = visible
    }

    fun showAppOpenAdIfAvailable(activity: Activity, onComplete: () -> Unit = {}) {
        if (isPremiumActive() || isShowingFullScreenAd || isStartupDialogVisible) {
            onComplete()
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastAppOpenShownTime < APP_OPEN_COOLDOWN_MS) {
            onComplete()
            return
        }

        if (!isAppOpenAdAvailable()) {
            loadAppOpenAd(activity)
            onComplete()
            return
        }

        mainHandler.post {
            if (activity.isFinishing || activity.isDestroyed) {
                onComplete()
                return@post
            }
            val ad = appOpenAd ?: run {
                onComplete()
                return@post
            }
            isShowingFullScreenAd = true
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    isShowingFullScreenAd = false
                    lastAppOpenShownTime = System.currentTimeMillis()
                    appOpenAd = null
                    _isAppOpenLoaded.value = false
                    loadAppOpenAd(activity)
                    onComplete()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "App Open failed to show: code=${adError.code}, message=${adError.message}")
                    isShowingFullScreenAd = false
                    appOpenAd = null
                    _isAppOpenLoaded.value = false
                    loadAppOpenAd(activity)
                    onComplete()
                }
            }
            ad.show(activity)
        }
    }

    // ---- Helpers ----

    private fun grantAdFreeReward(minutes: Int) {
        val until = System.currentTimeMillis() + (minutes * 60_000L)
        if (until > _rewardedUnlockedUntil.value) {
            _rewardedUnlockedUntil.value = until
        }
        _lastMessage.value = "Reward earned! Ad-free active for $minutes min."
    }

    fun onScanPerformed(activity: Activity) {
        if (isPremiumActive() || isShowingFullScreenAd) return
        scanCount++
        val elapsedSinceLast = System.currentTimeMillis() - lastInterstitialShownTime
        if (scanCount >= INTERSTITIAL_SCANS_THRESHOLD && elapsedSinceLast >= INTERSTITIAL_COOLDOWN_MS) {
            scanCount = 0
            showInterstitial(activity)
        }
    }

    fun isPremiumActive(): Boolean {
        return System.currentTimeMillis() < _rewardedUnlockedUntil.value
    }
}
