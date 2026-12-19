package com.example

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.ads.AdMobManager

class QrScannerApp : Application(), Application.ActivityLifecycleCallbacks {

    private var currentActivity: Activity? = null
    private var hasHandledInitialLaunch = false

    private val appLifecycleObserver = object : DefaultLifecycleObserver {
        override fun onStart(owner: LifecycleOwner) {
            AdMobManager.setAppInForeground(true)
            if (!hasHandledInitialLaunch) {
                hasHandledInitialLaunch = true
                currentActivity?.let { AdMobManager.loadAppOpenAd(it) }
                return
            }
            currentActivity?.let { activity ->
                if (AdMobManager.isInitialized.value) {
                    AdMobManager.showAppOpenAdIfAvailable(activity)
                }
            }
        }

        override fun onStop(owner: LifecycleOwner) {
            AdMobManager.setAppInForeground(false)
        }
    }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(appLifecycleObserver)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        currentActivity = activity
        AdMobManager.updateActiveActivity(activity)
    }

    override fun onActivityStarted(activity: Activity) {
        currentActivity = activity
        AdMobManager.updateActiveActivity(activity)
    }

    override fun onActivityResumed(activity: Activity) {
        currentActivity = activity
        AdMobManager.updateActiveActivity(activity)
    }

    override fun onActivityPaused(activity: Activity) {}

    override fun onActivityStopped(activity: Activity) {}

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivity === activity) {
            currentActivity = null
            AdMobManager.updateActiveActivity(null)
        }
    }
}
