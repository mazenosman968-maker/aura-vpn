package com.auravpn.app.ads

/**
 * Connect is paid for with a rewarded ad: the user watches it to the end, then the VPN connects.
 * Watching one buys [passMs] of free retries, so a failed attempt doesn't cost another ad.
 * When no ad is available the app connects anyway: an ad outage must never break the VPN.
 */
class ConnectGate(private val passMs: Long = 10 * 60_000L, private val clock: () -> Long) {
    enum class Step { Connect, ShowRewardedAd }

    private var paidUntil: Long? = null

    fun next(adReady: Boolean): Step = when {
        paidUntil?.let { clock() < it } == true -> Step.Connect
        adReady -> Step.ShowRewardedAd
        else -> Step.Connect
    }

    fun rewarded() { paidUntil = clock() + passMs }
}
