package com.auravpn.app.servers

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

class LoadProblemTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun classifiesNetworkErrors() {
        assertEquals(LoadProblem.Blocked, LoadProblem.of(UnknownHostException("www.vpngate.net")))
        assertEquals(LoadProblem.Blocked, LoadProblem.of(ConnectException("refused")))
        assertEquals(LoadProblem.Timeout, LoadProblem.of(SocketTimeoutException()))
        assertEquals(LoadProblem.Secure, LoadProblem.of(SSLHandshakeException("bad cert")))
        assertEquals(LoadProblem.NotTheList, LoadProblem.of(NotTheListException("http://x", 200)))
        assertEquals(LoadProblem.Other, LoadProblem.of(IllegalStateException()))
    }

    @Test fun repository_reportsWhyItFailed() = runTest {
        val repo = ServerRepository(fetch = { throw SocketTimeoutException() }, cacheFile = tmp.root.resolve("none.csv"))
        assertEquals(LoadProblem.Timeout, (repo.load().exceptionOrNull() as ServerLoadException).problem)
    }

    @Test fun repository_blockPageInsteadOfList_isNotTheList() = runTest {
        val repo = ServerRepository(fetch = { "<html>This site is blocked</html>" }, cacheFile = tmp.root.resolve("none.csv"))
        assertEquals(LoadProblem.NotTheList, (repo.load().exceptionOrNull() as ServerLoadException).problem)
    }
}
