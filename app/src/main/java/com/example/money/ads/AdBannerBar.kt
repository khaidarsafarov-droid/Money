package com.example.money.ads

import android.content.Context
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.money.BuildConfig
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.yandex.mobile.ads.banner.BannerAdEventListener
import com.yandex.mobile.ads.banner.BannerAdSize
import com.yandex.mobile.ads.banner.BannerAdView
import com.yandex.mobile.ads.common.AdRequest as YandexAdRequest
import com.yandex.mobile.ads.common.AdRequestError
import com.yandex.mobile.ads.common.ImpressionData

/**
 * Non-intrusive adaptive bottom banner placed inside the Scaffold bottomBar
 * (above PhoneDockBar, never overlapping FAB or debt amounts).
 * Disappears immediately when [isAdFree] is true, and safely no-ops in Robolectric.
 */
@Composable
fun AdBannerBar(
    isAdFree: Boolean,
    modifier: Modifier = Modifier,
) {
    if (isAdFree || AdSdkInitializer.isUnitTestEnvironment()) return

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp.coerceAtLeast(320)
    val order = remember(context) { AdNetworkRouter.detectOrder(context) }

    var activeNetwork by remember(order) { mutableStateOf<AdNetwork?>(order.primary) }
    var adLoaded by remember(order) { mutableStateOf(false) }

    val network = activeNetwork ?: return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        contentAlignment = Alignment.Center,
    ) {
        when (network) {
            AdNetwork.ADMOB -> {
                AdMobAdaptiveBanner(
                    context = context,
                    widthDp = widthDp,
                    onLoaded = { adLoaded = true },
                    onFailed = {
                        adLoaded = false
                        activeNetwork = if (network == order.primary) order.fallback else null
                    },
                )
            }
            AdNetwork.YANDEX -> {
                YandexAdaptiveBanner(
                    context = context,
                    widthDp = widthDp,
                    onLoaded = { adLoaded = true },
                    onFailed = {
                        adLoaded = false
                        activeNetwork = if (network == order.primary) order.fallback else null
                    },
                )
            }
        }
    }
}

@Composable
private fun AdMobAdaptiveBanner(
    context: Context,
    widthDp: Int,
    onLoaded: () -> Unit,
    onFailed: () -> Unit,
) {
    val adView = remember(widthDp) {
        AdSdkInitializer.ensureInitialized(context, AdNetwork.ADMOB)
        AdView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            adUnitId = BuildConfig.ADMOB_BANNER_ID
            setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp))
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    onLoaded()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    onFailed()
                }
            }
            runCatching { loadAd(AdRequest.Builder().build()) }.onFailure { onFailed() }
        }
    }

    DisposableEffect(adView) {
        onDispose {
            runCatching { adView.destroy() }
        }
    }

    AndroidView(
        factory = { adView },
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight(),
    )
}

@Composable
private fun YandexAdaptiveBanner(
    context: Context,
    widthDp: Int,
    onLoaded: () -> Unit,
    onFailed: () -> Unit,
) {
    val bannerView = remember(widthDp) {
        AdSdkInitializer.ensureInitialized(context, AdNetwork.YANDEX)
        BannerAdView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            setAdUnitId(BuildConfig.YANDEX_BANNER_ID)
            setAdSize(BannerAdSize.stickySize(context, widthDp))
            setBannerAdEventListener(object : BannerAdEventListener {
                override fun onAdLoaded() {
                    onLoaded()
                }

                override fun onAdFailedToLoad(error: AdRequestError) {
                    onFailed()
                }

                override fun onAdClicked() = Unit
                override fun onLeftApplication() = Unit
                override fun onReturnedToApplication() = Unit
                override fun onImpression(impressionData: ImpressionData?) = Unit
            })
            runCatching { loadAd(YandexAdRequest.Builder().build()) }.onFailure { onFailed() }
        }
    }

    DisposableEffect(bannerView) {
        onDispose {
            runCatching { bannerView.destroy() }
        }
    }

    AndroidView(
        factory = { bannerView },
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight(),
    )
}
