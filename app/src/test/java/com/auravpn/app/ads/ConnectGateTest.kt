package com.auravpn.app.ads

import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectGateTest {
    private var now = 0L
    private val gate = ConnectGate(passMs = 10 * 60_000L, clock = { now })

    @Test fun adReady_showsIntroFirst() =
        assertEquals(ConnectGate.Step.ShowRewardedAd, gate.next(adReady = true))

    @Test fun noAdAvailable_connectsAnyway() =
        assertEquals(ConnectGate.Step.Connect, gate.next(adReady = false))

    @Test fun afterWatchingTheAd_retriesWithinTenMinutesNeedNoAd() {
        gate.rewarded()
        now += 9 * 60_000L
        assertEquals(ConnectGate.Step.Connect, gate.next(adReady = true))
    }

    @Test fun tenMinutesAfterTheAd_theNextConnectShowsAnAdAgain() {
        gate.rewarded()
        now += 10 * 60_000L
        assertEquals(ConnectGate.Step.ShowRewardedAd, gate.next(adReady = true))
    }
}
