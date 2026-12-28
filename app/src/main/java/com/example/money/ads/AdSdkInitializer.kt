package com.example.money.ads

import android.content.Context
import android.os.Build
import android.util.Log
import com.google.android.gms.ads.MobileAds as GoogleMobileAds
import com.yandex.mobile.ads.common.MobileAds as YandexMobileAds
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lazy, thread-safe SDK initializer for Google Mobile Ads & Yandex Mobile Ads.
 * No-ops safely under Robolectric unit tests.
 */
object AdSdkInitializer {
    private const val TAG = "AdSdkInitializer"
    private val admobInitialized = AtomicBoolean(false)
    private val yandexInitialized = AtomicBoolean(false)

    fun isUnitTestEnvironment(): Boolean {
        val fingerprint = Build.FINGERPRINT.orEmpty()
        return fingerprint.contains("robolectric", ignoreCase = true)
    }

    fun ensureInitialized(context: Context, network: AdNetwork) {
        if (isUnitTestEnvironment()) return
        val appContext = context.applicationContext
        when (network) {
            AdNetwork.ADMOB -> {
                if (admobInitialized.compareAndSet(false, true)) {
                    runCatching {
                        GoogleMobileAds.initialize(appContext) {}
                    }.onFailure { err ->
                        admobInitialized.set(false)
                        Log.w(TAG, "AdMob initialization failed", err)
                    }
                }
            }
            AdNetwork.YANDEX -> {
                if (yandexInitialized.compareAndSet(false, true)) {
                    runCatching {
                        YandexMobileAds.initialize(appContext) {}
                    }.onFailure { err ->
                        yandexInitialized.set(false)
                        Log.w(TAG, "Yandex Mobile Ads initialization failed", err)
                    }
                }
            }
        }
    }
}
