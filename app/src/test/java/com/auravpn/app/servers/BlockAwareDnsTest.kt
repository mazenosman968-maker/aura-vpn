package com.auravpn.app.servers

import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.InetAddress
import java.net.UnknownHostException

class BlockAwareDnsTest {
    private fun ip(vararg b: Int) = InetAddress.getByAddress(b.map { it.toByte() }.toByteArray())
    private val real = listOf(ip(219, 100, 37, 10))

    @Test fun keepsNormalSystemAnswer() {
        val dns = BlockAwareDns(system = { listOf(ip(1, 2, 3, 4)) }, fallback = { error("not used") })
        assertEquals(listOf(ip(1, 2, 3, 4)), dns.lookup("www.vpngate.net"))
    }

    @Test fun usesFallbackWhenSystemAnswersBlockedAddress() {
        val dns = BlockAwareDns(system = { listOf(ip(0, 0, 0, 0)) }, fallback = { real })
        assertEquals(real, dns.lookup("www.vpngate.net"))
    }

    @Test fun usesFallbackWhenSystemAnswersLoopback() {
        val dns = BlockAwareDns(system = { listOf(ip(127, 0, 0, 1)) }, fallback = { real })
        assertEquals(real, dns.lookup("www.vpngate.net"))
    }

    @Test fun usesFallbackWhenSystemFails() {
        val dns = BlockAwareDns(system = { throw UnknownHostException("blocked") }, fallback = { real })
        assertEquals(real, dns.lookup("www.vpngate.net"))
    }

    @Test(expected = UnknownHostException::class)
    fun failsWhenBothFail() {
        BlockAwareDns(system = { throw UnknownHostException("a") }, fallback = { throw UnknownHostException("b") }).lookup("x")
    }
}
