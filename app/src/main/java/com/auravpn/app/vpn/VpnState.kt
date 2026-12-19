package com.auravpn.app.vpn

import com.auravpn.app.servers.VpnGateServer
import kotlinx.coroutines.flow.Flow

sealed interface VpnState {
    data object Disconnected : VpnState
    /** Trying [server], attempt [attempt] of [total]. */
    data class Connecting(val server: VpnGateServer, val attempt: Int, val total: Int = attempt) : VpnState
    data class Connected(
        val server: VpnGateServer, val since: Long, val bytesIn: Long = 0, val bytesOut: Long = 0,
        /** The tunnel lost its link (network change, server hiccup) and OpenVPN is bringing it back. */
        val reconnecting: Boolean = false,
    ) : VpnState
    data class Error(val reason: Reason) : VpnState
    enum class Reason { NoServers, AllAttemptsFailed }
}

sealed interface EngineEvent {
    data object Connected : EngineEvent
    data object Failed : EngineEvent
    data object Disconnected : EngineEvent
    /** A connected tunnel is re-establishing its link. */
    data object Reconnecting : EngineEvent
    data class Bytes(val inBytes: Long, val outBytes: Long) : EngineEvent
}

/** The tunnel itself. [start] replaces any running tunnel. */
interface VpnEngine {
    val events: Flow<EngineEvent>
    fun start(server: VpnGateServer)
    fun stop()
}
