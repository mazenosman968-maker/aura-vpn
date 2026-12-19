package com.auravpn.app.vpn

import com.auravpn.app.servers.Fixtures.server
import com.auravpn.app.servers.VpnGateServer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeEngine : VpnEngine {
    val started = mutableListOf<String>()
    var stops = 0
    override val events = MutableSharedFlow<EngineEvent>(extraBufferCapacity = 16)
    override fun start(server: VpnGateServer) { started += server.hostName }
    override fun stop() { stops++ }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionManagerTest {
    private val servers = listOf(server("s1", "Japan", 3, 10), server("s2", "Korea", 2, 10), server("s3", "France", 1, 10))

    private fun TestScope.manager(engine: FakeEngine) =
        ConnectionManager(engine, backgroundScope, timeoutMs = 10_000, maxAttempts = 3, clock = { currentTime })

    @Test
    fun connect_success_goesConnecting_thenConnected() = runTest {
        val engine = FakeEngine(); val m = manager(engine); runCurrent()
        m.connect(servers); runCurrent()
        assertTrue(m.state.value is VpnState.Connecting)
        assertEquals(listOf("s1"), engine.started)
        engine.events.emit(EngineEvent.Connected); runCurrent()
        val s = m.state.value
        assertTrue(s is VpnState.Connected && s.server.hostName == "s1")
    }

    @Test
    fun connect_timeout_triesNextServer() = runTest {
        val engine = FakeEngine(); val m = manager(engine); runCurrent()
        m.connect(servers); runCurrent()
        advanceTimeBy(10_001); runCurrent()
        assertEquals(listOf("s1", "s2"), engine.started)
        assertTrue(m.state.value is VpnState.Connecting)
    }

    @Test
    fun connect_engineFailure_triesNextServerImmediately() = runTest {
        val engine = FakeEngine(); val m = manager(engine); runCurrent()
        m.connect(servers); runCurrent()
        engine.events.emit(EngineEvent.Failed); runCurrent()
        assertEquals(listOf("s1", "s2"), engine.started)
    }

    @Test
    fun connect_threeFailures_errorState() = runTest {
        val engine = FakeEngine(); val m = manager(engine); runCurrent()
        m.connect(servers + server("s4", "Italy", 0, 10)); runCurrent()
        repeat(3) { advanceTimeBy(10_001); runCurrent() }
        assertEquals(listOf("s1", "s2", "s3"), engine.started)
        assertTrue(m.state.value is VpnState.Error)
    }

    @Test
    fun disconnect_whileConnecting_endsDisconnected_andStopsRetries() = runTest {
        val engine = FakeEngine(); val m = manager(engine); runCurrent()
        m.connect(servers); runCurrent()
        m.disconnect(); runCurrent()
        advanceTimeBy(30_000); runCurrent()
        assertEquals(VpnState.Disconnected, m.state.value)
        assertEquals(listOf("s1"), engine.started)
        assertTrue(engine.stops >= 1)
    }

    @Test
    fun connect_whileConnecting_isIgnored() = runTest {
        val engine = FakeEngine(); val m = manager(engine); runCurrent()
        m.connect(servers); runCurrent()
        m.connect(servers); runCurrent()
        assertEquals(listOf("s1"), engine.started)
    }

    @Test
    fun connected_thenEngineDisconnects_becomesDisconnected() = runTest {
        val engine = FakeEngine(); val m = manager(engine); runCurrent()
        m.connect(servers); runCurrent()
        engine.events.emit(EngineEvent.Connected); runCurrent()
        engine.events.emit(EngineEvent.Disconnected); runCurrent()
        assertEquals(VpnState.Disconnected, m.state.value)
    }

    @Test
    fun bytes_updateConnectedState() = runTest {
        val engine = FakeEngine(); val m = manager(engine); runCurrent()
        m.connect(servers); runCurrent()
        engine.events.emit(EngineEvent.Connected)
        engine.events.emit(EngineEvent.Bytes(500, 200)); runCurrent()
        val s = m.state.value as VpnState.Connected
        assertEquals(500L, s.bytesIn); assertEquals(200L, s.bytesOut)
    }

    @Test
    fun connect_emptyList_errorState() = runTest {
        val engine = FakeEngine(); val m = manager(engine); runCurrent()
        m.connect(emptyList()); runCurrent()
        assertTrue(m.state.value is VpnState.Error)
        assertTrue(engine.started.isEmpty())
    }

    @Test
    fun connecting_reportsHowManyServersWillBeTried() = runTest {
        val engine = FakeEngine(); val m = manager(engine); runCurrent()
        m.connect(servers.take(2)); runCurrent()
        val s = m.state.value as VpnState.Connecting
        assertEquals(1, s.attempt); assertEquals(2, s.total)
    }
}
