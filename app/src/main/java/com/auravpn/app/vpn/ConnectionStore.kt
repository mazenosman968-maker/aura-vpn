package com.auravpn.app.vpn

import android.content.SharedPreferences
import com.auravpn.app.servers.VpnGateServer

/** Remembers the connected server, so a new app process can show a tunnel that is still running. */
interface ConnectionStore {
    fun save(server: VpnGateServer, since: Long)
    fun load(): Pair<VpnGateServer, Long>?
    fun clear()

    object None : ConnectionStore {
        override fun save(server: VpnGateServer, since: Long) = Unit
        override fun load(): Pair<VpnGateServer, Long>? = null
        override fun clear() = Unit
    }
}

/** The server's fields the screen shows, one line; the config is not kept (the tunnel already has it). */
object ServerCodec {
    private const val SEP = "\u001F"
    fun encode(s: VpnGateServer) =
        listOf(s.hostName, s.ip, s.score, s.pingMs, s.speedBps, s.countryLong, s.countryCode, s.sessions).joinToString(SEP)

    fun decode(text: String): VpnGateServer? {
        val f = text.split(SEP)
        if (f.size != 8) return null
        return runCatching {
            VpnGateServer(f[0], f[1], f[2].toLong(), f[3].toInt(), f[4].toLong(), f[5], f[6], f[7].toInt(), ovpnConfig = "")
        }.getOrNull()
    }
}

/** `since` is SystemClock.elapsedRealtime(), which keeps counting across app restarts (not reboots). */
class PrefsConnectionStore(private val prefs: SharedPreferences) : ConnectionStore {
    override fun save(server: VpnGateServer, since: Long) {
        prefs.edit().putString("conn_server", ServerCodec.encode(server)).putLong("conn_since", since).apply()
    }
    override fun load(): Pair<VpnGateServer, Long>? {
        val server = prefs.getString("conn_server", null)?.let(ServerCodec::decode) ?: return null
        return server to prefs.getLong("conn_since", 0L)
    }
    override fun clear() { prefs.edit().remove("conn_server").remove("conn_since").apply() }
}
