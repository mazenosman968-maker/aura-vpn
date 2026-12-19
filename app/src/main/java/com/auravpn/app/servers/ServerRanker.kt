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

    /** Ports that networks almost never block (HTTPS and secure mail), over TCP. */
    private val OPEN_PORTS = setOf(443, 995, 992)
    private val PROTO = Regex("^proto\\s+(\\S+)", RegexOption.MULTILINE)
    private val PORT = Regex("^remote\\s+\\S+\\s+(\\d+)", RegexOption.MULTILINE)

    fun isFirewallFriendly(s: VpnGateServer): Boolean =
        PROTO.find(s.ovpnConfig)?.groupValues?.get(1)?.startsWith("tcp") == true &&
            PORT.find(s.ovpnConfig)?.groupValues?.get(1)?.toIntOrNull() in OPEN_PORTS

    /**
     * The order to try servers in when connecting: ones a filtered or mobile network is likely to let through
     * first, best score first within each group.
     */
    fun forConnecting(servers: List<VpnGateServer>): List<VpnGateServer> =
        rank(servers).sortedBy { if (isFirewallFriendly(it)) 0 else 1 }

    fun gaming(servers: List<VpnGateServer>): List<VpnGateServer> =
        servers.sortedWith(compareBy<VpnGateServer> { effectivePing(it) }.thenByDescending { it.score })
}
