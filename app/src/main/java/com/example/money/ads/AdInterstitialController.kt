package com.example.money.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.money.BuildConfig
import com.google.android.gms.ads.AdError as GoogleAdError
import com.google.android.gms.ads.AdRequest as GoogleAdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd as GoogleInterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.yandex.mobile.ads.common.AdError as YandexAdError
import com.yandex.mobile.ads.common.AdRequestConfiguration
import com.yandex.mobile.ads.common.AdRequestError
import com.yandex.mobile.ads.common.ImpressionData
import com.yandex.mobile.ads.interstitial.InterstitialAd as YandexInterstitialAd
import com.yandex.mobile.ads.interstitial.InterstitialAdEventListener
import com.yandex.mobile.ads.interstitial.InterstitialAdLoadListener
import com.yandex.mobile.ads.interstitial.InterstitialAdLoader

/**
 * Frequency-capped interstitial ad controller with automatic AdMob <-> Yandex fallback.
 * Preloads in background when not ad-free; shows only after natural completed actions.
 */
class AdInterstitialController(
    context: Context,
    private val policy: InterstitialFrequencyPolicy = InterstitialFrequencyPolicy(),
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val appContext = context.applicationContext
    private var googleInterstitial: GoogleInterstitialAd? = null
    private var yandexInterstitial: YandexInterstitialAd? = null
    private var yandexLoader: InterstitialAdLoader? = null
    private var isLoading: Boolean = false

    fun preloadIfNeeded(isAdFree: Boolean) {
        if (isAdFree || AdSdkInitializer.isUnitTestEnvironment()) return
        if (googleInterstitial != null || yandexInterstitial != null || isLoading) return
        val order = AdNetworkRouter.detectOrder(appContext)
        loadFrom(order.primary, fallback = order.fallback)
    }

    fun onCompletedAction(
        activity: Activity?,
        isAdFree: Boolean,
        isOnboardingCompleted: Boolean,
        isEditing: Boolean = false,
    ) {
        if (isAdFree) {
            clearLoadedAds()
            return
        }
        val now = clock()
        val shouldShow = policy.recordCompletedAction(
            isAdFree = false,
            isOnboardingCompleted = isOnboardingCompleted,
            isEditing = isEditing,
            nowEpochMillis = now,
        )
        if (!shouldShow) {
            preloadIfNeeded(isAdFree = false)
            return
        }
        if (activity == null || activity.isFinishing || activity.isDestroyed || AdSdkInitializer.isUnitTestEnvironment()) {
            return
        }
        val shown = showPreloaded(activity)
        if (shown) {
            policy.markShown(now)
        } else {
            preloadIfNeeded(isAdFree = false)
        }
    }

    fun clearLoadedAds() {
        googleInterstitial = null
        yandexInterstitial?.setAdEventListener(null)
        yandexInterstitial = null
        yandexLoader?.setAdLoadListener(null)
        isLoading = false
    }

    private fun loadFrom(network: AdNetwork, fallback: AdNetwork?) {
        isLoading = true
        AdSdkInitializer.ensureInitialized(appContext, network)
        when (network) {
            AdNetwork.ADMOB -> loadGoogle(fallback)
            AdNetwork.YANDEX -> loadYandex(fallback)
        }
    }

    private fun loadGoogle(fallback: AdNetwork?) {
        runCatching {
            GoogleInterstitialAd.load(
                appContext,
                BuildConfig.ADMOB_INTERSTITIAL_ID,
                GoogleAdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: GoogleInterstitialAd) {
                        isLoading = false
                        googleInterstitial = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoading = false
                        googleInterstitial = null
                        if (fallback != null) {
                            loadFrom(fallback, fallback = null)
                        }
                    }
                },
            )
        }.onFailure { err ->
            isLoading = false
            Log.w(TAG, "AdMob interstitial load failed", err)
            if (fallback != null) loadFrom(fallback, fallback = null)
        }
    }

    private fun loadYandex(fallback: AdNetwork?) {
        runCatching {
            val loader = yandexLoader ?: InterstitialAdLoader(appContext).also { yandexLoader = it }
            loader.setAdLoadListener(object : InterstitialAdLoadListener {
                override fun onAdLoaded(interstitialAd: YandexInterstitialAd) {
                    isLoading = false
                    yandexInterstitial = interstitialAd
                }

                override fun onAdFailedToLoad(error: AdRequestError) {
                    isLoading = false
                    yandexInterstitial = null
                    if (fallback != null) {
                        loadFrom(fallback, fallback = null)
                    }
                }
            })
            val config = AdRequestConfiguration.Builder(BuildConfig.YANDEX_INTERSTITIAL_ID).build()
            loader.loadAd(config)
        }.onFailure { err ->
            isLoading = false
            Log.w(TAG, "Yandex interstitial load failed", err)
            if (fallback != null) loadFrom(fallback, fallback = null)
        }
    }

    private fun showPreloaded(activity: Activity): Boolean {
        val gAd = googleInterstitial
        if (gAd != null) {
            googleInterstitial = null
            gAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadIfNeeded(isAdFree = false)
                }

                override fun onAdFailedToShowFullScreenContent(adError: GoogleAdError) {
                    preloadIfNeeded(isAdFree = false)
                }
            }
            return runCatching {
                gAd.show(activity)
                true
            }.getOrDefault(false)
        }

        val yAd = yandexInterstitial
        if (yAd != null) {
            yandexInterstitial = null
            yAd.setAdEventListener(object : InterstitialAdEventListener {
                override fun onAdShown() = Unit
                override fun onAdFailedToShow(adError: YandexAdError) {
                    yAd.setAdEventListener(null)
                    preloadIfNeeded(isAdFree = false)
                }

                override fun onAdDismissed() {
                    yAd.setAdEventListener(null)
                    preloadIfNeeded(isAdFree = false)
                }

                override fun onAdClicked() = Unit
                override fun onAdImpression(impressionData: ImpressionData?) = Unit
            })
            return runCatching {
                yAd.show(activity)
                true
            }.getOrDefault(false)
        }

        return false
    }

    private companion object {
        const val TAG = "AdInterstitialController"
    }
}
