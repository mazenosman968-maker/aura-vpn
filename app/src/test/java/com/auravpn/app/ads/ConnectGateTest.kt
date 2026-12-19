package com.auravpn.app.ads

import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectGateTest {
    private var now = 0L
    private val gate = ConnectGate(passMs = 10 * 60_000L, clock = { now })

    @Test fun adReady_showsIt() =
        assertEquals(ConnectGate.Step.ShowRewardedAd, gate.next(adReady = true))

    @Test fun adNotLoadedYet_waitsForIt() =
        assertEquals(ConnectGate.Step.WaitForAd, gate.next(adReady = false))

    @Test fun afterWatchingTheAd_aFailedConnectionCanBeRetriedWithoutAnotherAd() {
        gate.rewarded()
        now += 9 * 60_000L
        assertEquals(ConnectGate.Step.Connect, gate.next(adReady = true))
    }

    @Test fun tenMinutesAfterTheAd_theNextConnectShowsAnAdAgain() {
        gate.rewarded()
        now += 10 * 60_000L
        assertEquals(ConnectGate.Step.ShowRewardedAd, gate.next(adReady = true))
    }

    @Test fun onceConnected_theNextConnectShowsAnAdAgain() {
        gate.rewarded()
        gate.connected()
        now += 60_000L
        assertEquals(ConnectGate.Step.ShowRewardedAd, gate.next(adReady = true))
    }
}
