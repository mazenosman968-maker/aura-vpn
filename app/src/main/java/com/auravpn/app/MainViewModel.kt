package com.auravpn.app

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.auravpn.app.servers.ServerRanker
import com.auravpn.app.servers.VpnGateServer
import com.auravpn.app.vpn.VpnState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUi(
    val servers: List<VpnGateServer> = emptyList(),
    val loading: Boolean = true,
    /** null = let the app pick the fastest server */
    val selected: VpnGateServer? = null,
    val vpn: VpnState = VpnState.Disconnected,
    val elapsedSec: Long = 0,
    val downBps: Long = 0,
    val upBps: Long = 0,
) {
    val activeServer: VpnGateServer?
        get() = when (vpn) { is VpnState.Connected -> vpn.server; is VpnState.Connecting -> vpn.server; else -> null }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val graph = (app as AuraApp).graph
    private val _ui = MutableStateFlow(MainUi())
    val ui: StateFlow<MainUi> = _ui

    private var lastIn = 0L
    private var lastOut = 0L
    private var lastAt = 0L

    init {
        refreshServers()
        viewModelScope.launch { graph.connection.state.collect(::onVpn) }
        viewModelScope.launch {
            while (true) {
                val s = _ui.value.vpn
                if (s is VpnState.Connected) _ui.update { it.copy(elapsedSec = (SystemClock.elapsedRealtime() - s.since) / 1000) }
                delay(1000)
            }
        }
    }

    fun refreshServers() {
        if (_ui.value.loading && _ui.value.servers.isNotEmpty()) return
        _ui.update { it.copy(loading = true) }
        viewModelScope.launch {
            val list = graph.repository.load().getOrDefault(emptyList())
            _ui.update { u ->
                u.copy(
                    servers = if (list.isNotEmpty()) list else u.servers,
                    loading = false,
                    // Keep the user's country; swap in that country's fresh best server if the old one is gone.
                    selected = u.selected?.let { sel ->
                        if (list.isEmpty()) sel
                        else list.firstOrNull { it.hostName == sel.hostName }
                            ?: ServerRanker.bestPerCountry(list).firstOrNull { it.countryCode == sel.countryCode }
                    },
                )
            }
        }
    }

    fun selectFastest() = _ui.update { it.copy(selected = null) }

    fun select(server: VpnGateServer) = _ui.update { it.copy(selected = server) }

    fun selectCountry(code: String) {
        val best = ServerRanker.bestPerCountry(_ui.value.servers).firstOrNull { it.countryCode == code } ?: return
        _ui.update { it.copy(selected = if (it.selected?.countryCode == code) null else best) }
    }

    /** Servers to try, best first. A chosen country is tried first; others fill the remaining attempts. */
    fun candidates(): List<VpnGateServer> {
        val u = _ui.value
        val ranked = ServerRanker.rank(u.servers)
        val sel = u.selected ?: return ranked
        return (listOf(sel) + ranked.filter { it.countryCode == sel.countryCode } + ranked).distinct()
    }

    fun connect() = graph.connection.connect(candidates())

    fun disconnect() = graph.connection.disconnect()

    private fun onVpn(s: VpnState) {
        if (s is VpnState.Connected) {
            val now = SystemClock.elapsedRealtime()
            val dt = now - lastAt
            if (lastAt != 0L && dt >= 500 && s.bytesIn >= lastIn) {
                val down = (s.bytesIn - lastIn) * 1000 / dt
                val up = (s.bytesOut - lastOut) * 1000 / dt
                _ui.update { it.copy(vpn = s, downBps = down, upBps = up) }
            } else {
                _ui.update { it.copy(vpn = s) }
            }
            if (lastAt == 0L || dt >= 500) { lastIn = s.bytesIn; lastOut = s.bytesOut; lastAt = now }
        } else {
            lastIn = 0; lastOut = 0; lastAt = 0
            _ui.update { it.copy(vpn = s, downBps = 0, upBps = 0, elapsedSec = 0) }
        }
    }
}
