package com.auravpn.app.vpn

import com.auravpn.app.servers.VpnGateServer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Connects to the first server that answers: each attempt gets [timeoutMs], at most [maxAttempts]
 * servers are tried in the order given, then the state becomes [VpnState.Error].
 */
class ConnectionManager(
    private val engine: VpnEngine,
    private val scope: CoroutineScope,
    private val timeoutMs: Long = 10_000,
    private val maxAttempts: Int = 3,
    private val clock: () -> Long = System::currentTimeMillis,
    private val store: ConnectionStore = ConnectionStore.None,
) {
    private val _state = MutableStateFlow<VpnState>(VpnState.Disconnected)
    val state: StateFlow<VpnState> = _state

    private var job: Job? = null
    private var attempt: CompletableDeferred<Boolean>? = null

    init {
        scope.launch { engine.events.collect(::onEvent) }
    }

    fun connect(servers: List<VpnGateServer>) {
        if (_state.value is VpnState.Connecting || _state.value is VpnState.Connected) return
        val candidates = servers.distinct().take(maxAttempts)
        if (candidates.isEmpty()) { _state.value = VpnState.Error(VpnState.Reason.NoServers); return }
        job = scope.launch {
            for ((i, server) in candidates.withIndex()) {
                val result = CompletableDeferred<Boolean>().also { attempt = it }
                _state.value = VpnState.Connecting(server, i + 1, candidates.size)
                engine.start(server)
                if (withTimeoutOrNull(timeoutMs) { result.await() } == true) return@launch
            }
            attempt = null
            engine.stop()
            store.clear()
            _state.value = VpnState.Error(VpnState.Reason.AllAttemptsFailed)
        }
    }

    fun disconnect() {
        job?.cancel()
        job = null
        attempt = null
        engine.stop()
        store.clear()
        _state.value = VpnState.Disconnected
    }

    private fun onEvent(e: EngineEvent) {
        val s = _state.value
        when (e) {
            EngineEvent.Connected -> when (s) {
                is VpnState.Connecting -> {
                    val since = clock()
                    _state.value = VpnState.Connected(s.server, since)
                    store.save(s.server, since)
                    attempt?.complete(true)
                }
                is VpnState.Connected -> if (s.reconnecting) _state.value = s.copy(reconnecting = false)
                // A new app process: the tunnel kept running in the VPN service while the app was gone.
                else -> store.load()?.let { (server, since) -> _state.value = VpnState.Connected(server, since) }
            }
            EngineEvent.Failed -> if (s is VpnState.Connecting) attempt?.complete(false)
            EngineEvent.Reconnecting -> if (s is VpnState.Connected && !s.reconnecting) _state.value = s.copy(reconnecting = true)
            EngineEvent.Disconnected -> if (s is VpnState.Connected) { store.clear(); _state.value = VpnState.Disconnected }
            is EngineEvent.Bytes -> if (s is VpnState.Connected) _state.value = s.copy(bytesIn = e.inBytes, bytesOut = e.outBytes)
        }
    }
}
