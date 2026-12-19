package com.auravpn.app.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.auravpn.app.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * All ad formats. Rules: an interstitial at most every 60 s. Connecting is gated by a rewarded
 * interstitial (see ConnectGate); every other ad is shown after the action it follows.
 */
class AdsManager(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val initialized = AtomicBoolean(false)
    private val pacer = AdPacer(minIntervalMs = 60_000, clock = { SystemClock.elapsedRealtime() })

    private var interstitial: InterstitialAd? = null
    private var interstitialLoading = false
    private var rewarded: RewardedInterstitialAd? = null
    private var rewardedLoading = false
    private var rewardedLoadedAt = 0L
    private var appOpen: AppOpenAd? = null
    private var appOpenLoadedAt = 0L
    private var appOpenLoading = false
    private var fullScreenShowing = false

    private val _ready = MutableStateFlow(false)
    /** True once consent allows ads and the SDK is initialized. Banner/native UI waits on this. */
    val ready: StateFlow<Boolean> = _ready

    /** Call from the first Activity. Shows the consent form where required (EU/UK), then starts ads. */
    fun gatherConsentAndInit(activity: Activity) {
        val info = UserMessagingPlatform.getConsentInformation(activity)
        info.requestConsentInfoUpdate(
            activity, ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    if (info.canRequestAds()) initSdk()
                }
            },
            { if (info.canRequestAds()) initSdk() },
        )
        if (info.canRequestAds()) initSdk()
    }

    private fun initSdk() {
        if (initialized.getAndSet(true)) return
        scope.launch {
            withContext(Dispatchers.IO) { MobileAds.initialize(appContext) {} }
            _ready.value = true
            preloadInterstitial()
            preloadRewarded()
            preloadAppOpen()
        }
    }

    fun preloadRewarded() {
        if (!_ready.value || rewardedLoading || (rewarded != null && !rewardedExpired())) return
        rewardedLoading = true
        RewardedInterstitialAd.load(appContext, BuildConfig.AD_REWARDED_INTERSTITIAL, AdRequest.Builder().build(),
            object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedInterstitialAd) { rewarded = ad; rewardedLoadedAt = SystemClock.elapsedRealtime(); rewardedLoading = false }
                override fun onAdFailedToLoad(error: LoadAdError) { rewarded = null; rewardedLoading = false }
            })
    }

    private fun rewardedExpired() = SystemClock.elapsedRealtime() - rewardedLoadedAt > 55 * 60 * 1000L

    /** A rewarded ad is loaded and can be shown now. */
    fun rewardedReady(): Boolean {
        val ready = rewarded != null && !rewardedExpired() && !fullScreenShowing
        if (!ready) preloadRewarded()
        return ready
    }

    /**
     * Shows the rewarded ad. [onReward] runs when the user has watched enough to earn it; [onClosed] runs
     * once at the end with whether they earned it and whether the ad could be shown at all.
     */
    fun showRewarded(activity: Activity, onReward: () -> Unit, onClosed: (earned: Boolean, shown: Boolean) -> Unit) {
        val ad = rewarded
        if (ad == null) { preloadRewarded(); onClosed(false, false); return }
        rewarded = null
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() { pacer.markShown() }
            override fun onAdDismissedFullScreenContent() { fullScreenShowing = false; preloadRewarded(); onClosed(earned, true) }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { fullScreenShowing = false; preloadRewarded(); onClosed(false, false) }
        }
        fullScreenShowing = true
        ad.show(activity) { earned = true; onReward() }
    }

    fun preloadInterstitial() {
        if (!_ready.value || interstitial != null || interstitialLoading) return
        interstitialLoading = true
        InterstitialAd.load(appContext, BuildConfig.AD_INTERSTITIAL, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad; interstitialLoading = false }
                override fun onAdFailedToLoad(error: LoadAdError) { interstitial = null; interstitialLoading = false }
            })
    }

    /** Shows the interstitial if one is loaded and pacing allows; otherwise calls [onDone] at once. */
    fun showInterstitialIfReady(activity: Activity, onDone: () -> Unit = {}) {
        val ad = interstitial
        if (ad == null || fullScreenShowing || !pacer.canShowInterstitial()) {
            preloadInterstitial(); onDone(); return
        }
        interstitial = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { fullScreenShowing = false; preloadInterstitial(); onDone() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { fullScreenShowing = false; preloadInterstitial(); onDone() }
            override fun onAdShowedFullScreenContent() { pacer.markShown() }
        }
        fullScreenShowing = true
        ad.show(activity)
    }

    private fun preloadAppOpen() {
        if (!_ready.value || appOpenLoading || (appOpen != null && !appOpenExpired())) return
        appOpenLoading = true
        AppOpenAd.load(appContext, BuildConfig.AD_APP_OPEN, AdRequest.Builder().build(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) { appOpen = ad; appOpenLoadedAt = SystemClock.elapsedRealtime(); appOpenLoading = false }
                override fun onAdFailedToLoad(error: LoadAdError) { appOpen = null; appOpenLoading = false }
            })
    }

    private fun appOpenExpired() = SystemClock.elapsedRealtime() - appOpenLoadedAt > 4 * 60 * 60 * 1000L

    /** App-open ad when the user returns to the app. Respects the same pacing as interstitials. */
    fun showAppOpenIfReady(activity: Activity) {
        val ad = appOpen
        if (ad == null || appOpenExpired() || fullScreenShowing || !pacer.canShowInterstitial()) { preloadAppOpen(); return }
        appOpen = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { fullScreenShowing = false; preloadAppOpen() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { fullScreenShowing = false; preloadAppOpen() }
            override fun onAdShowedFullScreenContent() { pacer.markShown() }
        }
        fullScreenShowing = true
        ad.show(activity)
    }

    /** True where the user must be able to change their ad consent (e.g. EEA/UK). */
    fun isPrivacyOptionsRequired(): Boolean =
        UserMessagingPlatform.getConsentInformation(appContext).privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(activity: Activity) = UserMessagingPlatform.showPrivacyOptionsForm(activity) { }

    fun loadNative(context: Context, onLoaded: (NativeAd) -> Unit) {
        if (!_ready.value) return
        AdLoader.Builder(context, BuildConfig.AD_NATIVE)
            .forNativeAd { onLoaded(it) }
            .build()
            .loadAd(AdRequest.Builder().build())
    }
}
