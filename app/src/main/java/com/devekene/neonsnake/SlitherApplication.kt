package com.devekene.neonsnake

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.util.Log
import com.devekene.neonsnake.ads.InterstitialAdManager
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SlitherApplication : Application(), Application.ActivityLifecycleCallbacks {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var currentActivity: Activity? = null

    private val _isAdsInitialized = MutableStateFlow(false)
    val isAdsInitialized: StateFlow<Boolean> = _isAdsInitialized.asStateFlow()

    lateinit var interstitialAdManager: InterstitialAdManager
        private set

    override fun onCreate() {
        super.onCreate()

        interstitialAdManager = InterstitialAdManager()
        registerActivityLifecycleCallbacks(this)

        // Apply Google Play Families Policy configuration (G-rated, child-directed, non-personalized)
        // strictly BEFORE initializing Google Mobile Ads SDK.
        try {
            val familiesConfig = MobileAds.getRequestConfiguration()
                .toBuilder()
                .setTagForChildDirectedTreatment(
                    RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE
                )
                .setTagForUnderAgeOfConsent(
                    RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE
                )
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
                .build()
            MobileAds.setRequestConfiguration(familiesConfig)
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to apply Families RequestConfiguration: ${t.message}")
        }

        // Initialize Google Mobile Ads SDK off the main thread before any UI ad requests fire
        appScope.launch {
            try {
                MobileAds.initialize(this@SlitherApplication) {
                    launch(Dispatchers.Main) {
                        _isAdsInitialized.value = true
                        interstitialAdManager.loadAd(this@SlitherApplication)
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "MobileAds initialization skipped: ${t.message}")
            }
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) {
        currentActivity = activity
    }

    override fun onActivityResumed(activity: Activity) {
        currentActivity = activity
    }

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivity === activity) {
            currentActivity = null
        }
    }

    companion object {
        private const val TAG = "SlitherApplication"
    }
}
