package com.auravpn.app.servers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnGateParserTest {
    @Test
    fun parse_skipsHeaderAndBrokenRows() {
        val servers = VpnGateParser.parse(Fixtures.CSV)
        assertEquals(3, servers.size)
        assertEquals("JP", servers[0].countryCode)
        assertEquals("219.100.37.13", servers[0].ip)
        assertEquals(12, servers[0].pingMs)
        assertTrue(servers[0].ovpnConfig.contains("remote 219.100.37.13 443"))
    }

    @Test
    fun parse_garbageInput_returnsEmpty() {
        assertTrue(VpnGateParser.parse("<html>blocked</html>").isEmpty())
        assertTrue(VpnGateParser.parse("").isEmpty())
    }
}
