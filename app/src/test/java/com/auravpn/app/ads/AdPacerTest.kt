package com.auravpn.app.ads

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPacerTest {
    private var now = 1_000_000L
    private val pacer = AdPacer(minIntervalMs = 60_000, clock = { now })

    @Test
    fun firstShow_allowed() = assertTrue(pacer.canShowInterstitial())

    @Test
    fun secondShowWithin60s_blocked() {
        pacer.markShown(); now += 59_999
        assertFalse(pacer.canShowInterstitial())
    }

    @Test
    fun showAfter60s_allowed() {
        pacer.markShown(); now += 60_000
        assertTrue(pacer.canShowInterstitial())
    }
}
