package com.auravpn.app.servers

/** One VPN Gate relay, as listed by http://www.vpngate.net/api/iphone/ */
data class VpnGateServer(
    val hostName: String,
    val ip: String,
    val score: Long,
    val pingMs: Int,
    val speedBps: Long,
    val countryLong: String,
    val countryCode: String,
    val sessions: Int,
    val ovpnConfig: String,
)
