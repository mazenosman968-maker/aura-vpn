package com.auravpn.app.servers

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

/** Downloads the server list, falling back to the last good copy on disk. */
class ServerRepository(
    private val fetch: suspend () -> String,
    private val cacheFile: File,
) {
    suspend fun load(): Result<List<VpnGateServer>> {
        val csv = try { fetch() } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; null }
        val fresh = csv?.let { VpnGateParser.parse(it) }.orEmpty()
        if (fresh.isNotEmpty()) {
            withContext(Dispatchers.IO) { runCatching { writeCache(csv!!) } }
            return Result.success(fresh)
        }
        val cached = withContext(Dispatchers.IO) {
            runCatching { VpnGateParser.parse(cacheFile.readText()) }.getOrNull().orEmpty()
        }
        return if (cached.isNotEmpty()) Result.success(cached) else Result.failure(IOException("No servers available"))
    }

    private fun writeCache(csv: String) {
        val tmp = File(cacheFile.parentFile, cacheFile.name + ".tmp")
        tmp.writeText(csv)
        if (!tmp.renameTo(cacheFile)) { cacheFile.delete(); tmp.renameTo(cacheFile) }
    }

    companion object {
        const val VPNGATE_URL = "http://www.vpngate.net/api/iphone/"
        const val VPNGATE_HTTPS_URL = "https://www.vpngate.net/api/iphone/"

        /** Tries each URL in order and returns the first response that looks like the VPN Gate CSV. */
        fun httpFetcher(client: OkHttpClient, urls: List<String>): suspend () -> String = {
            withContext(Dispatchers.IO) {
                var last: Exception = IOException("No server list source")
                for (url in urls) {
                    try {
                        client.newCall(Request.Builder().url(url).build()).execute().use { r ->
                            val body = r.body.string()
                            if (r.isSuccessful && body.startsWith("*vpn_servers")) return@withContext body
                            last = IOException("Bad response from $url: ${r.code}")
                        }
                    } catch (e: IOException) { last = e }
                }
                throw last
            }
        }
    }
}
