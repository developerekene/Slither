package com.devekene.neonsnake.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * Manages preloading and Families-compliant display of Interstitial ads strictly between
 * completed game rounds when the player chooses to replay, paired with an explicit
 * "Advertisement" transition notice and conservative frequency/cooldown caps.
 */
class InterstitialAdManager(
    private val canShowAd: () -> Boolean = { true }
) {
    private var interstitialAd: InterstitialAd? = null
    private var isLoadingAd: Boolean = false
    @Volatile
    var isShowingAd: Boolean = false
        private set

    private var completedRunsSinceLastAd: Int = 0
    private var lastShownElapsedMs: Long = 0L

    fun loadAd(context: Context) {
        if (isLoadingAd || interstitialAd != null) {
            return
        }
        isLoadingAd = true
        val request = AdRequest.Builder().build()
        try {
            InterstitialAd.load(
                context.applicationContext,
                AdConfig.INTERSTITIAL_AD_UNIT_ID,
                request,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoadingAd = false
                        Log.d(TAG, "Interstitial ad loaded.")
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        interstitialAd = null
                        isLoadingAd = false
                        Log.d(TAG, "Interstitial ad failed to load: ${adError.message}")
                    }
                }
            )
        } catch (t: Throwable) {
            isLoadingAd = false
            Log.w(TAG, "Unable to request Interstitial ad: ${t.message}")
        }
    }

    /**
     * Records a completed round and returns true if an interstitial ad is loaded and eligible
     * to be shown after an explicit advertisement transition notice.
     */
    fun recordRunAndCheckEligibility(activity: Activity?): Boolean {
        completedRunsSinceLastAd += 1
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            return false
        }

        val now = SystemClock.elapsedRealtime()
        val cooldownSatisfied = lastShownElapsedMs == 0L || (now - lastShownElapsedMs) >= MIN_COOLDOWN_MS
        val runThresholdMet = completedRunsSinceLastAd >= RUNS_BETWEEN_INTERSTITIALS

        if (!runThresholdMet || !cooldownSatisfied || isShowingAd || !canShowAd()) {
            if (interstitialAd == null) {
                loadAd(activity)
            }
            return false
        }

        if (interstitialAd == null) {
            loadAd(activity)
            return false
        }

        return true
    }

    /**
     * Displays the preloaded interstitial ad if still ready; always invokes [onContinue].
     */
    fun showLoadedAd(
        activity: Activity?,
        onContinue: () -> Unit
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed || isShowingAd || !canShowAd()) {
            onContinue()
            return
        }

        val adToShow = interstitialAd
        if (adToShow == null) {
            loadAd(activity)
            onContinue()
            return
        }

        adToShow.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                isShowingAd = false
                loadAd(activity)
                onContinue()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                isShowingAd = false
                Log.d(TAG, "Interstitial ad failed to show: ${adError.message}")
                loadAd(activity)
                onContinue()
            }

            override fun onAdShowedFullScreenContent() {
                completedRunsSinceLastAd = 0
                lastShownElapsedMs = SystemClock.elapsedRealtime()
                Log.d(TAG, "Interstitial ad showed fullscreen content.")
            }
        }

        isShowingAd = true
        adToShow.show(activity)
    }

    companion object {
        private const val TAG = "InterstitialAdManager"
        private const val RUNS_BETWEEN_INTERSTITIALS = 3
        private const val MIN_COOLDOWN_MS = 90_000L
    }
}
