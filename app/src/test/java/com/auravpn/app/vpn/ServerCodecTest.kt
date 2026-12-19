package com.auravpn.app.vpn

import com.auravpn.app.servers.VpnGateServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServerCodecTest {
    @Test fun roundTrip_keepsFieldsTheScreenShows() {
        val s = VpnGateServer("public-vpn-1", "219.100.37.10", 123, 12, 900_000, "Japan", "JP", 40, "client\nremote x 443\n")
        val back = ServerCodec.decode(ServerCodec.encode(s))!!
        assertEquals(s.copy(ovpnConfig = ""), back)
    }

    @Test fun garbage_decodesToNull() {
        assertNull(ServerCodec.decode("nonsense"))
        assertNull(ServerCodec.decode(""))
    }
}
