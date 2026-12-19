package com.auravpn.app.vpn

import com.auravpn.app.servers.Fixtures.server
import com.auravpn.app.servers.VpnGateServer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class Engine : VpnEngine {
    override val events = MutableSharedFlow<EngineEvent>(extraBufferCapacity = 16)
    override fun start(server: VpnGateServer) = Unit
    override fun stop() = Unit
}

private class MemoryStore(var saved: Pair<VpnGateServer, Long>? = null) : ConnectionStore {
    override fun save(server: VpnGateServer, since: Long) { saved = server to since }
    override fun load() = saved
    override fun clear() { saved = null }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionRestoreTest {
    private val jp = server("s1", "Japan", 3, 10)

    private fun TestScope.manager(engine: Engine, store: ConnectionStore) =
        ConnectionManager(engine, backgroundScope, clock = { currentTime }, store = store)

    @Test
    fun connected_savesServerAndStart() = runTest {
        val e = Engine(); val store = MemoryStore(); val m = manager(e, store); runCurrent()
        m.connect(listOf(jp)); runCurrent()
        e.events.emit(EngineEvent.Connected); runCurrent()
        assertEquals("s1", store.saved?.first?.hostName)
    }

    @Test
    fun afterAppRestart_runningTunnelShowsConnectedWithOriginalStart() = runTest {
        val e = Engine(); val m = manager(e, MemoryStore(jp to 1234L)); runCurrent()
        // The service replays its state to the new app process.
        e.events.emit(EngineEvent.Connected); runCurrent()
        val s = m.state.value
        assertTrue(s is VpnState.Connected && s.server.hostName == "s1" && s.since == 1234L)
    }

    @Test
    fun connectedEventWithNothingSaved_staysDisconnected() = runTest {
        val e = Engine(); val m = manager(e, MemoryStore()); runCurrent()
        e.events.emit(EngineEvent.Connected); runCurrent()
        assertEquals(VpnState.Disconnected, m.state.value)
    }

    @Test
    fun disconnect_clearsSaved() = runTest {
        val e = Engine(); val store = MemoryStore(jp to 1L); val m = manager(e, store); runCurrent()
        e.events.emit(EngineEvent.Connected); runCurrent()
        m.disconnect(); runCurrent()
        assertNull(store.saved)
    }

    @Test
    fun tunnelDropping_clearsSaved() = runTest {
        val e = Engine(); val store = MemoryStore(jp to 1L); val m = manager(e, store); runCurrent()
        e.events.emit(EngineEvent.Connected); runCurrent()
        e.events.emit(EngineEvent.Disconnected); runCurrent()
        assertEquals(VpnState.Disconnected, m.state.value)
        assertNull(store.saved)
    }

    @Test
    fun reconnecting_isShown_thenClearedWhenBack() = runTest {
        val e = Engine(); val m = manager(e, MemoryStore()); runCurrent()
        m.connect(listOf(jp)); runCurrent()
        e.events.emit(EngineEvent.Connected); runCurrent()
        e.events.emit(EngineEvent.Reconnecting); runCurrent()
        assertTrue((m.state.value as VpnState.Connected).reconnecting)
        e.events.emit(EngineEvent.Connected); runCurrent()
        val s = m.state.value as VpnState.Connected
        assertTrue(!s.reconnecting && s.server.hostName == "s1")
    }

    @Test
    fun reconnectingWhileFirstConnecting_isIgnored() = runTest {
        val e = Engine(); val m = manager(e, MemoryStore()); runCurrent()
        m.connect(listOf(jp)); runCurrent()
        e.events.emit(EngineEvent.Reconnecting); runCurrent()
        assertTrue(m.state.value is VpnState.Connecting)
    }
}
