package com.auravpn.app.servers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectOrderTest {
    private fun s(host: String, score: Long, proto: String, port: Int) =
        Fixtures.server(host, "Japan", score, 10).copy(ovpnConfig = "client\nproto $proto\nremote 1.2.3.4 $port\n")

    @Test fun firewallFriendlyServersComeFirst_thenScoreOrder() {
        val order = ServerRanker.forConnecting(listOf(
            s("udp-high", 900, "udp", 1300), s("tcp-odd", 800, "tcp", 1450),
            s("tcp-443", 100, "tcp", 443), s("tcp-995", 200, "tcp", 995),
        )).map { it.hostName }
        assertEquals(listOf("tcp-995", "tcp-443", "udp-high", "tcp-odd"), order)
    }

    @Test fun portAndProtoAreReadFromTheConfig() {
        assertTrue(ServerRanker.isFirewallFriendly(s("a", 1, "tcp", 443)))
        assertTrue(!ServerRanker.isFirewallFriendly(s("b", 1, "udp", 443)))
        assertTrue(!ServerRanker.isFirewallFriendly(s("c", 1, "tcp", 1194)))
    }
}
