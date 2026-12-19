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
                _state.value = VpnState.Connecting(server, i + 1)
                engine.start(server)
                if (withTimeoutOrNull(timeoutMs) { result.await() } == true) return@launch
            }
            attempt = null
            engine.stop()
            _state.value = VpnState.Error(VpnState.Reason.AllAttemptsFailed)
        }
    }

    fun disconnect() {
        job?.cancel()
        job = null
        attempt = null
        engine.stop()
        _state.value = VpnState.Disconnected
    }

    private fun onEvent(e: EngineEvent) {
        val s = _state.value
        when (e) {
            EngineEvent.Connected -> if (s is VpnState.Connecting) {
                _state.value = VpnState.Connected(s.server, since = clock())
                attempt?.complete(true)
            }
            EngineEvent.Failed -> if (s is VpnState.Connecting) attempt?.complete(false)
            EngineEvent.Disconnected -> if (s is VpnState.Connected) _state.value = VpnState.Disconnected
            is EngineEvent.Bytes -> if (s is VpnState.Connected) _state.value = s.copy(bytesIn = e.inBytes, bytesOut = e.outBytes)
        }
    }
}
