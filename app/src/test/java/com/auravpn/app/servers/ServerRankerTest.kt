package com.auravpn.app.servers

import com.auravpn.app.servers.Fixtures.server
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServerRankerTest {
    @Test
    fun rank_ordersByScoreThenPing() {
        val ranked = ServerRanker.rank(
            listOf(server("a", "Japan", 100, 50), server("b", "Japan", 300, 90), server("c", "Japan", 300, 20))
        )
        assertEquals(listOf("c", "b", "a"), ranked.map { it.hostName })
    }

    @Test
    fun rank_zeroPingCountsAsSlow() {
        val ranked = ServerRanker.rank(listOf(server("zero", "Japan", 300, 0), server("fast", "Japan", 300, 40)))
        assertEquals("fast", ranked.first().hostName)
    }

    @Test
    fun bestPerCountry_oneEntryPerCountry() {
        val best = ServerRanker.bestPerCountry(
            listOf(server("j1", "Japan", 100, 10), server("j2", "Japan", 500, 10), server("k1", "Korea", 200, 10))
        )
        assertEquals(listOf("j2", "k1"), best.map { it.hostName })
    }

    @Test
    fun fastest_emptyList_isNull() {
        assertNull(ServerRanker.fastest(emptyList()))
    }
}

class ServerRankerCategoriesTest {
    @Test
    fun streaming_onlyStreamingCountries() {
        val list = listOf(server("u", "USA", 1, 10), server("t", "Thailand", 9, 10), server("j", "Japan", 5, 10, code = "JP"))
        org.junit.Assert.assertEquals(listOf("j", "u"), ServerRanker.streaming(list).map { it.hostName })
    }

    @Test
    fun gaming_lowestPingFirst() {
        val list = listOf(server("a", "Japan", 9, 80), server("b", "Korea", 1, 15), server("c", "USA", 5, 0))
        org.junit.Assert.assertEquals(listOf("b", "a", "c"), ServerRanker.gaming(list).map { it.hostName })
    }
}
