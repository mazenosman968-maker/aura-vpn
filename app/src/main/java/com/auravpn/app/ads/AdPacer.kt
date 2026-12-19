package com.auravpn.app.ads

/** Frequency cap for full-screen ads: at most one every [minIntervalMs]. */
class AdPacer(private val minIntervalMs: Long = 60_000, private val clock: () -> Long) {
    private var lastShownAt: Long? = null

    fun canShowInterstitial(): Boolean = lastShownAt?.let { clock() - it >= minIntervalMs } ?: true

    fun markShown() { lastShownAt = clock() }
}
