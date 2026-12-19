package com.auravpn.app.servers

import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import java.net.InetAddress
import java.net.UnknownHostException

/**
 * Looks a host up with the phone's DNS, and asks DNS over HTTPS instead when that answer is a
 * block (0.0.0.0, a loopback address) or fails: some networks block vpngate.net that way.
 */
class BlockAwareDns(
    private val system: (String) -> List<InetAddress>,
    private val fallback: (String) -> List<InetAddress>,
) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        val answer = try { system(hostname) } catch (_: UnknownHostException) { emptyList() }
        val usable = answer.filterNot { it.isAnyLocalAddress || it.isLoopbackAddress }
        if (usable.isNotEmpty()) return usable
        return fallback(hostname).ifEmpty { throw UnknownHostException(hostname) }
    }

    companion object {
        /** Phone DNS first, then Cloudflare, then Google, each over HTTPS. */
        fun create(bootstrap: OkHttpClient): BlockAwareDns {
            fun doh(url: String, vararg ips: String) = DnsOverHttps.Builder().client(bootstrap).url(url.toHttpUrl())
                .bootstrapDnsHosts(ips.map { InetAddress.getByName(it) }).build()
            val providers = listOf(
                doh("https://cloudflare-dns.com/dns-query", "1.1.1.1", "1.0.0.1"),
                doh("https://dns.google/dns-query", "8.8.8.8", "8.8.4.4"),
            )
            return BlockAwareDns(
                system = { Dns.SYSTEM.lookup(it) },
                fallback = { host ->
                    providers.firstNotNullOfOrNull { p -> try { p.lookup(host) } catch (_: UnknownHostException) { null } }
                        ?: throw UnknownHostException(host)
                },
            )
        }
    }
}
