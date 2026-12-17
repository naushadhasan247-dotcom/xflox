package com.arshfaris.xflox.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import android.view.Gravity
import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.arshfaris.xflox.config.AppConfig
import com.arshfaris.xflox.model.AdNetworkType
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.startapp.sdk.ads.banner.Banner
import com.startapp.sdk.adsbase.Ad
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK
import com.startapp.sdk.adsbase.adlisteners.AdEventListener
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsShowOptions
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize

object AdManager {
    private const val TAG = "AdManager"

    @Volatile
    private var admobInitialized = false

    @Volatile
    private var unityInitialized = false

    @Volatile
    private var startioInitialized = false

    fun ensureAdMobInitialized(context: Context) {
        if (admobInitialized) return
        admobInitialized = true
        try {
            MobileAds.initialize(context.applicationContext) {
                Log.d(TAG, "AdMob initialized")
            }
        } catch (e: Throwable) {
            Log.w(TAG, "AdMob init notice: ${e.message}")
        }
    }

    fun ensureUnityInitialized(context: Context) {
        if (unityInitialized) return
        unityInitialized = true
        try {
            UnityAds.initialize(
                context.applicationContext,
                AppConfig.UNITY_GAME_ID,
                AppConfig.UNITY_TEST_MODE,
                object : IUnityAdsInitializationListener {
                    override fun onInitializationComplete() {
                        Log.d(TAG, "Unity Ads initialized")
                    }

                    override fun onInitializationFailed(
                        error: UnityAds.UnityAdsInitializationError?,
                        message: String?
                    ) {
                        Log.w(TAG, "Unity Ads init failed: $message")
                    }
                }
            )
        } catch (e: Throwable) {
            Log.w(TAG, "Unity init notice: ${e.message}")
        }
    }

    fun ensureStartIoInitialized(context: Context) {
        if (startioInitialized) return
        startioInitialized = true
        try {
            StartAppSDK.setTestAdsEnabled(AppConfig.STARTIO_TEST_ADS)
            StartAppSDK.initParams(context.applicationContext, AppConfig.STARTIO_APP_ID)
                .init()
            Log.d(TAG, "Start.io initialized")
        } catch (e: Throwable) {
            Log.w(TAG, "Start.io init notice: ${e.message}")
        }
    }

    fun showInterstitial(
        activity: Activity,
        network: AdNetworkType,
        onStatus: (String) -> Unit
    ) {
        when (network) {
            AdNetworkType.ADMOB -> {
                ensureAdMobInitialized(activity)
                onStatus("Loading AdMob interstitial...")
                InterstitialAd.load(
                    activity,
                    AppConfig.ADMOB_INTERSTITIAL_ID,
                    AdRequest.Builder().build(),
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            ad.show(activity)
                            onStatus("AdMob interstitial shown")
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            onStatus("AdMob interstitial: ${error.message}")
                        }
                    }
                )
            }

            AdNetworkType.UNITY -> {
                ensureUnityInitialized(activity)
                onStatus("Loading Unity interstitial...")
                UnityAds.load(
                    AppConfig.UNITY_INTERSTITIAL_PLACEMENT,
                    object : IUnityAdsLoadListener {
                        override fun onUnityAdsAdLoaded(placementId: String) {
                            UnityAds.show(
                                activity,
                                placementId,
                                UnityAdsShowOptions(),
                                object : IUnityAdsShowListener {
                                    override fun onUnityAdsShowFailure(
                                        placementId: String,
                                        error: UnityAds.UnityAdsShowError,
                                        message: String
                                    ) {
                                        onStatus("Unity show error: $message")
                                    }

                                    override fun onUnityAdsShowStart(placementId: String) {
                                        onStatus("Unity interstitial started")
                                    }

                                    override fun onUnityAdsShowClick(placementId: String) {}
                                    override fun onUnityAdsShowComplete(
                                        placementId: String,
                                        state: UnityAds.UnityAdsShowCompletionState
                                    ) {
                                        onStatus("Unity interstitial completed")
                                    }
                                }
                            )
                        }

                        override fun onUnityAdsFailedToLoad(
                            placementId: String,
                            error: UnityAds.UnityAdsLoadError,
                            message: String
                        ) {
                            onStatus("Unity interstitial load: $message")
                        }
                    }
                )
            }

            AdNetworkType.STARTIO -> {
                ensureStartIoInitialized(activity)
                onStatus("Loading Start.io interstitial...")
                val startAppAd = StartAppAd(activity)
                startAppAd.loadAd(object : AdEventListener {
                    override fun onReceiveAd(ad: Ad) {
                        startAppAd.showAd()
                        onStatus("Start.io interstitial shown")
                    }

                    override fun onFailedToReceiveAd(ad: Ad?) {
                        onStatus("Start.io interstitial: ${ad?.errorMessage ?: "Unavailable"}")
                    }
                })
            }
        }
    }

    fun showRewarded(
        activity: Activity,
        network: AdNetworkType,
        onReward: (String) -> Unit,
        onStatus: (String) -> Unit
    ) {
        when (network) {
            AdNetworkType.ADMOB -> {
                ensureAdMobInitialized(activity)
                onStatus("Loading AdMob rewarded...")
                RewardedAd.load(
                    activity,
                    AppConfig.ADMOB_REWARDED_ID,
                    AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            ad.show(activity) { rewardItem ->
                                onReward("Earned ${rewardItem.amount} ${rewardItem.type} (AdMob)")
                            }
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            onStatus("AdMob rewarded: ${error.message}")
                        }
                    }
                )
            }

            AdNetworkType.UNITY -> {
                ensureUnityInitialized(activity)
                onStatus("Loading Unity rewarded...")
                UnityAds.load(
                    AppConfig.UNITY_REWARDED_PLACEMENT,
                    object : IUnityAdsLoadListener {
                        override fun onUnityAdsAdLoaded(placementId: String) {
                            UnityAds.show(
                                activity,
                                placementId,
                                UnityAdsShowOptions(),
                                object : IUnityAdsShowListener {
                                    override fun onUnityAdsShowFailure(
                                        placementId: String,
                                        error: UnityAds.UnityAdsShowError,
                                        message: String
                                    ) {
                                        onStatus("Unity rewarded error: $message")
                                    }

                                    override fun onUnityAdsShowStart(placementId: String) {}
                                    override fun onUnityAdsShowClick(placementId: String) {}
                                    override fun onUnityAdsShowComplete(
                                        placementId: String,
                                        state: UnityAds.UnityAdsShowCompletionState
                                    ) {
                                        if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                                            onReward("Unity Ads reward unlocked")
                                        } else {
                                            onStatus("Unity rewarded skipped")
                                        }
                                    }
                                }
                            )
                        }

                        override fun onUnityAdsFailedToLoad(
                            placementId: String,
                            error: UnityAds.UnityAdsLoadError,
                            message: String
                        ) {
                            onStatus("Unity rewarded load: $message")
                        }
                    }
                )
            }

            AdNetworkType.STARTIO -> {
                ensureStartIoInitialized(activity)
                onStatus("Loading Start.io rewarded...")
                val rewardedAd = StartAppAd(activity)
                rewardedAd.loadAd(StartAppAd.AdMode.REWARDED_VIDEO, object : AdEventListener {
                    override fun onReceiveAd(ad: Ad) {
                        rewardedAd.setVideoListener {
                            onReward("Start.io rewarded video completed")
                        }
                        rewardedAd.showAd()
                    }

                    override fun onFailedToReceiveAd(ad: Ad?) {
                        onStatus("Start.io rewarded: ${ad?.errorMessage ?: "Unavailable"}")
                    }
                })
            }
        }
    }
}

@Composable
fun MultiNetworkBannerAd(
    network: AdNetworkType,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var unityBanner by remember(network) { mutableStateOf<BannerView?>(null) }

    DisposableEffect(network) {
        onDispose {
            unityBanner?.destroy()
            unityBanner = null
        }
    }

    when (network) {
        AdNetworkType.ADMOB -> {
            AndroidView(
                modifier = modifier
                    .fillMaxWidth()
                    .height(54.dp),
                factory = { ctx ->
                    AdManager.ensureAdMobInitialized(ctx)
                    AdView(ctx).apply {
                        setAdSize(AdSize.BANNER)
                        adUnitId = AppConfig.ADMOB_BANNER_ID
                        loadAd(AdRequest.Builder().build())
                    }
                }
            )
        }

        AdNetworkType.UNITY -> {
            val activity = context as? Activity
            AndroidView(
                modifier = modifier
                    .fillMaxWidth()
                    .height(54.dp),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        AdManager.ensureUnityInitialized(ctx)
                        if (activity != null) {
                            val banner = BannerView(
                                activity,
                                AppConfig.UNITY_BANNER_PLACEMENT,
                                UnityBannerSize(320, 50)
                            ).apply {
                                listener = object : BannerView.IListener {
                                    override fun onBannerLoaded(bannerAdView: BannerView?) {}
                                    override fun onBannerClick(bannerAdView: BannerView?) {}
                                    override fun onBannerFailedToLoad(
                                        bannerAdView: BannerView?,
                                        errorInfo: BannerErrorInfo?
                                    ) {
                                        Log.w("AdManager", "Unity banner: ${errorInfo?.errorMessage}")
                                    }

                                    override fun onBannerLeftApplication(bannerView: BannerView?) {}
                                    override fun onBannerShown(bannerAdView: BannerView?) {}
                                }
                                load()
                            }
                            unityBanner = banner
                            addView(
                                banner,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.WRAP_CONTENT,
                                    FrameLayout.LayoutParams.WRAP_CONTENT,
                                    Gravity.CENTER
                                )
                            )
                        }
                    }
                }
            )
        }

        AdNetworkType.STARTIO -> {
            AndroidView(
                modifier = modifier
                    .fillMaxWidth()
                    .height(54.dp),
                factory = { ctx ->
                    AdManager.ensureStartIoInitialized(ctx)
                    FrameLayout(ctx).apply {
                        val banner = Banner(ctx)
                        addView(
                            banner,
                            FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.WRAP_CONTENT,
                                FrameLayout.LayoutParams.WRAP_CONTENT,
                                Gravity.CENTER
                            )
                        )
                    }
                }
            )
        }
    }
}
