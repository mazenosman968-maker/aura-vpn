package com.auravpn.app.servers

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class ServerRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test
    fun load_success_writesCache() = runTest {
        val cache = tmp.root.resolve("servers.csv")
        val repo = ServerRepository(fetch = { Fixtures.CSV }, cacheFile = cache)
        val result = repo.load()
        assertEquals(3, result.getOrThrow().size)
        assertTrue(cache.readText().contains("public-vpn-1"))
    }

    @Test
    fun load_fetchFails_returnsCache() = runTest {
        val cache = tmp.root.resolve("servers.csv").apply { writeText(Fixtures.CSV) }
        val repo = ServerRepository(fetch = { throw IOException("blocked") }, cacheFile = cache)
        assertEquals(3, repo.load().getOrThrow().size)
    }

    @Test
    fun load_fetchReturnsGarbage_returnsCacheAndKeepsIt() = runTest {
        val cache = tmp.root.resolve("servers.csv").apply { writeText(Fixtures.CSV) }
        val repo = ServerRepository(fetch = { "<html>captive portal</html>" }, cacheFile = cache)
        assertEquals(3, repo.load().getOrThrow().size)
        assertTrue(cache.readText().contains("public-vpn-1"))
    }

    @Test
    fun load_fetchAndCacheFail_returnsFailure() = runTest {
        val repo = ServerRepository(fetch = { throw IOException("blocked") }, cacheFile = tmp.root.resolve("none.csv"))
        assertTrue(repo.load().isFailure)
    }
}
