package com.auravpn.app.servers

import kotlin.io.encoding.Base64

/** Parses the VPN Gate CSV. Bad rows are skipped; input that is not the CSV gives an empty list. */
object VpnGateParser {
    private const val MIN_FIELDS = 15

    fun parse(csv: String): List<VpnGateServer> = csv.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("*") && !it.startsWith("#") }
        .mapNotNull(::parseRow)
        .toList()

    private fun parseRow(line: String): VpnGateServer? {
        val f = line.split(',')
        if (f.size < MIN_FIELDS) return null
        val config = runCatching { Base64.Mime.decode(f.last()).decodeToString() }.getOrNull() ?: return null
        if (!config.contains("remote ")) return null
        return VpnGateServer(
            hostName = f[0],
            ip = f[1],
            score = f[2].toLongOrNull() ?: return null,
            pingMs = f[3].toIntOrNull() ?: 0,
            speedBps = f[4].toLongOrNull() ?: 0,
            countryLong = f[5],
            countryCode = f[6],
            sessions = f[7].toIntOrNull() ?: 0,
            ovpnConfig = config,
        )
    }
}
