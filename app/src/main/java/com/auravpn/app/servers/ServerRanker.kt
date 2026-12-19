package com.auravpn.app.servers

object ServerRanker {
    private val STREAMING = setOf("US", "CA", "GB", "JP", "KR")

    private fun effectivePing(s: VpnGateServer) = if (s.pingMs <= 0) Int.MAX_VALUE else s.pingMs

    /** Best first: highest VPN Gate score, then lowest ping (0 = unknown = slowest). */
    fun rank(servers: List<VpnGateServer>): List<VpnGateServer> =
        servers.sortedWith(compareByDescending<VpnGateServer> { it.score }.thenBy { effectivePing(it) })

    fun bestPerCountry(servers: List<VpnGateServer>): List<VpnGateServer> =
        rank(servers).distinctBy { it.countryCode }

    fun fastest(servers: List<VpnGateServer>): VpnGateServer? = rank(servers).firstOrNull()

    fun streaming(servers: List<VpnGateServer>): List<VpnGateServer> =
        rank(servers).filter { it.countryCode.uppercase() in STREAMING }

    fun gaming(servers: List<VpnGateServer>): List<VpnGateServer> =
        servers.sortedWith(compareBy<VpnGateServer> { effectivePing(it) }.thenByDescending { it.score })
}
