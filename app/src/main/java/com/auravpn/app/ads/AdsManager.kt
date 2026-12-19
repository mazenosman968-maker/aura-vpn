package com.auravpn.app.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.auravpn.app.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The app's one ad: a rewarded ad the user opts into by tapping Connect, which is labelled
 * "شاهد إعلان" (see ConnectGate).
 * There is no banner, list, app-open or disconnect ad.
 */
class AdsManager(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val initialized = AtomicBoolean(false)
    private var ready = false

    private var rewarded: RewardedAd? = null
    private var rewardedLoading = false
    private var rewardedLoadedAt = 0L
    private var showing = false
    private val main = Handler(Looper.getMainLooper())
    private val waiters = mutableListOf<(Boolean) -> Unit>()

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
            ready = true
            preloadRewarded()
        }
    }

    fun preloadRewarded() {
        if (!ready || rewardedLoading || (rewarded != null && !rewardedExpired())) return
        rewardedLoading = true
        RewardedAd.load(appContext, BuildConfig.AD_REWARDED, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) { rewarded = ad; rewardedLoadedAt = SystemClock.elapsedRealtime(); rewardedLoading = false; notifyWaiters(true) }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    android.util.Log.w("AuraAds", "rewarded ad failed to load: ${error.code} ${error.message}")
                    rewarded = null; rewardedLoading = false; notifyWaiters(false)
                    main.postDelayed({ preloadRewarded() }, 30_000)   // try again later, so the next Connect has one
                }
            })
    }

    private fun notifyWaiters(loaded: Boolean) {
        val now = waiters.toList(); waiters.clear(); now.forEach { it(loaded) }
    }

    /**
     * Calls [onResult] once: true as soon as a rewarded ad is ready, false if loading fails or [timeoutMs]
     * passes first. Returns a function that cancels the wait (then [onResult] is never called).
     */
    fun whenRewardedReady(timeoutMs: Long, onResult: (Boolean) -> Unit): () -> Unit {
        if (rewardedReady()) { onResult(true); return {} }
        var done = false
        val once: (Boolean) -> Unit = { ok -> if (!done) { done = true; onResult(ok) } }
        waiters += once
        val timeout = Runnable { waiters.remove(once); once(false) }
        main.postDelayed(timeout, timeoutMs)
        preloadRewarded()
        return { done = true; waiters.remove(once); main.removeCallbacks(timeout) }
    }

    private fun rewardedExpired() = SystemClock.elapsedRealtime() - rewardedLoadedAt > 55 * 60 * 1000L

    /** A rewarded ad is loaded and can be shown now. */
    fun rewardedReady(): Boolean {
        val ok = rewarded != null && !rewardedExpired() && !showing
        if (!ok) preloadRewarded()
        return ok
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
            override fun onAdDismissedFullScreenContent() { showing = false; preloadRewarded(); onClosed(earned, true) }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { showing = false; preloadRewarded(); onClosed(false, false) }
        }
        showing = true
        ad.show(activity) { earned = true; onReward() }
    }

    /** True where the user must be able to change their ad consent (e.g. EEA/UK). */
    fun isPrivacyOptionsRequired(): Boolean =
        UserMessagingPlatform.getConsentInformation(appContext).privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(activity: Activity) = UserMessagingPlatform.showPrivacyOptionsForm(activity) { }
}
